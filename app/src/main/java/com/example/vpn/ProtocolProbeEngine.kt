package com.example.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import com.example.data.ProtocolEngine
import com.example.data.TunnelConfig
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class HandshakeDiagnosticResult(
  val success: Boolean,
  val latencyMs: Int,
  val summary: String,
  val steps: List<String>,
)

object ProtocolProbeEngine {

  fun hasActiveInternetConnection(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    fun NetworkCapabilities.isPhysicalDataOrWifi(): Boolean {
      val hasTransport = hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
        hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
        hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
      if (!hasTransport || hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return false
      return hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
        hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    cm.activeNetwork?.let { net ->
      cm.getNetworkCapabilities(net)?.let { caps ->
        if (caps.isPhysicalDataOrWifi()) return true
      }
    }
    @Suppress("DEPRECATION")
    return cm.allNetworks.any { net ->
      cm.getNetworkCapabilities(net)?.isPhysicalDataOrWifi() == true
    }
  }

  suspend fun measureTcpLatency(
    host: String,
    port: Int,
    vpnService: VpnService? = null,
    timeoutMs: Int = 2500,
  ): Int = withContext(Dispatchers.IO) {
    if (host.isBlank()) return@withContext -1
    val safePort = port.coerceIn(1, 65535)
    val start = System.currentTimeMillis()
    var socket: Socket? = null
    try {
      socket = Socket()
      vpnService?.protect(socket)
      socket.connect(InetSocketAddress(host.trim(), safePort), timeoutMs)
      (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
      -1
    } finally {
      try {
        socket?.close()
      } catch (_: Exception) {
      }
    }
  }

  suspend fun probeSlowDnsUdp(
    resolverIp: String,
    tunnelDomain: String,
    vpnService: VpnService? = null,
    timeoutMs: Int = 4500,
  ): Pair<Boolean, Int> = withContext(Dispatchers.IO) {
    val rawResolver = resolverIp.ifBlank { "1.1.1.1:53" }.trim()
    val dnsHost = rawResolver.substringBefore(":").ifBlank { "1.1.1.1" }
    val dnsPort = rawResolver.substringAfter(":", "53").toIntOrNull()?.coerceIn(1, 65535) ?: 53
    val domain = tunnelDomain.trim()
    if (domain.isBlank() || !domain.contains(".")) return@withContext false to -1
    var udp: DatagramSocket? = null
    val start = System.currentTimeMillis()
    try {
      udp = DatagramSocket()
      vpnService?.protect(udp)
      udp.soTimeout = timeoutMs
      val query = buildDnsQueryPacket(domain)
      val addr = InetAddress.getByName(dnsHost)
      udp.send(DatagramPacket(query, query.size, addr, dnsPort))
      val rxBuf = ByteArray(512)
      val rxPacket = DatagramPacket(rxBuf, rxBuf.size)
      udp.receive(rxPacket)
      val rtt = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
      val rcode = if (rxPacket.length >= 4) (rxBuf[3].toInt() and 0x0F) else -1
      // RCODE 0 = NOERROR (domain resolved / active NS). NXDOMAIN(3) or SERVFAIL(2) means invalid/unreachable NS.
      val valid = rcode == 0
      valid to if (valid) rtt else -1
    } catch (_: Exception) {
      false to -1
    } finally {
      try {
        udp?.close()
      } catch (_: Exception) {
      }
    }
  }

  suspend fun probeSniTlsHandshake(
    host: String,
    port: Int,
    sniHost: String,
    vpnService: VpnService? = null,
    timeoutMs: Int = 3500,
  ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    val targetHost = host.trim()
    if (targetHost.isBlank()) return@withContext false to "Target host is empty"
    val safePort = port.coerceIn(1, 65535)
    var rawSocket: Socket? = null
    var sslSocket: SSLSocket? = null
    try {
      rawSocket = Socket()
      vpnService?.protect(rawSocket)
      rawSocket.connect(InetSocketAddress(targetHost, safePort), timeoutMs)
      val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
      val effectiveSni = sniHost.ifBlank { targetHost }.trim()
      sslSocket = factory.createSocket(rawSocket, effectiveSni, safePort, true) as SSLSocket
      val params = sslSocket.sslParameters
      params.serverNames = listOf(SNIHostName(effectiveSni))
      sslSocket.sslParameters = params
      sslSocket.soTimeout = timeoutMs
      sslSocket.startHandshake()
      val session = sslSocket.session
      true to "TLS ${session.protocol} (${session.cipherSuite}) SNI=$effectiveSni"
    } catch (e: Exception) {
      false to (e.localizedMessage ?: "TLS handshake failed")
    } finally {
      try {
        sslSocket?.close()
      } catch (_: Exception) {
      }
      try {
        rawSocket?.close()
      } catch (_: Exception) {
      }
    }
  }

  suspend fun runConfigHandshake(
    config: TunnelConfig,
    vpnService: VpnService? = null,
  ): HandshakeDiagnosticResult = withContext(Dispatchers.IO) {
    val validationError = config.validateForConnect()
    if (validationError != null) {
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = validationError,
        steps = listOf("[ERR] $validationError"),
      )
    }

    val steps = mutableListOf<String>()
    var bestLatency = -1

    if (config.tunnelOverDns) {
      val resolver = config.dnsResolver.ifBlank { "1.1.1.1:53" }
      val ns = config.slowDnsNameserver.trim()
      val keyClean = config.slowDnsPublicKey.trim()
      steps += "[DNSTT] Public Key loaded (${keyClean.take(12)}...) -> NS $ns"
      steps += "[DNS] Probing SlowDNS resolver $resolver -> NS $ns"
      val (dnsOk, dnsRtt) = probeSlowDnsUdp(resolver, ns, vpnService)
      if (dnsOk && dnsRtt > 0) {
        bestLatency = dnsRtt
        steps += "[DNS] SlowDNS UDP tunnel channel verified in ${dnsRtt}ms"
        return@withContext HandshakeDiagnosticResult(
          success = true,
          latencyMs = dnsRtt,
          summary = "SlowDNS ready (${dnsRtt}ms)",
          steps = steps,
        )
      } else {
        steps += "[DNS] SlowDNS failed: $resolver returned no valid response for $ns"
        return@withContext HandshakeDiagnosticResult(
          success = false,
          latencyMs = -1,
          summary = "SlowDNS handshake failed — check data connection, NS & resolver",
          steps = steps,
        )
      }
    }

    val parsedOvpnRemote = if (config.protocolEngine == ProtocolEngine.OPENVPN.name && config.host.isBlank()) {
      extractOvpnRemote(config.ovpnProfileText)
    } else {
      null
    }

    val effectiveHost = parsedOvpnRemote?.first ?: config.host.trim()
    val effectivePort = parsedOvpnRemote?.second ?: config.port
    val targetHost = if (config.useProxy && config.proxyHost.isNotBlank()) config.proxyHost.trim() else effectiveHost
    val targetPort = if (config.useProxy && config.proxyHost.isNotBlank()) config.proxyPort else effectivePort

    if (targetHost.isBlank()) {
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = "Server host is missing",
        steps = listOf("[ERR] Server host is missing"),
      )
    }

    val tcpMs = measureTcpLatency(targetHost, targetPort, vpnService)
    if (tcpMs > 0) {
      bestLatency = tcpMs
      steps += "[TCP] Connected to $targetHost:$targetPort in ${tcpMs}ms"
    } else {
      steps += "[TCP] Unreachable: $targetHost:$targetPort"
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = "Cannot reach $targetHost:$targetPort — check data & config",
        steps = steps,
      )
    }

    val requiresTls = config.security.equals("TLS", true) || config.security.equals("SSL", true)
    if (requiresTls) {
      val (tlsOk, tlsDetail) = probeSniTlsHandshake(targetHost, targetPort, config.sni.ifBlank { effectiveHost }, vpnService)
      steps += "[TLS] $tlsDetail"
      if (!tlsOk) {
        return@withContext HandshakeDiagnosticResult(
          success = false,
          latencyMs = -1,
          summary = "TLS/SSL handshake failed: $tlsDetail",
          steps = steps,
        )
      }
    }

    if (config.useCustomPayload && config.customPayload.isNotBlank()) {
      val (payloadOk, payloadReply) = sendHttpPayloadProbe(
        host = targetHost,
        port = targetPort,
        targetHostPort = "$effectiveHost:$effectivePort",
        template = config.customPayload,
        vpnService = vpnService,
      )
      steps += "[HTTP] Payload response: $payloadReply"
      if (!payloadOk) {
        return@withContext HandshakeDiagnosticResult(
          success = false,
          latencyMs = -1,
          summary = "HTTP payload rejected: $payloadReply",
          steps = steps,
        )
      }
    } else if (config.protocolEngine == ProtocolEngine.SSH.name && !requiresTls && !config.useProxy) {
      val banner = readSshBanner(effectiveHost, effectivePort, vpnService)
      steps += "[SSH] $banner"
      if (!banner.startsWith("SSH-", ignoreCase = true)) {
        return@withContext HandshakeDiagnosticResult(
          success = false,
          latencyMs = -1,
          summary = "Not a valid SSH server ($banner)",
          steps = steps,
        )
      }
    }

    HandshakeDiagnosticResult(
      success = true,
      latencyMs = bestLatency,
      summary = "Handshake verified (${bestLatency}ms)",
      steps = steps,
    )
  }

  private fun extractOvpnRemote(ovpn: String): Pair<String, Int>? {
    val line = ovpn.lineSequence().firstOrNull { it.trim().startsWith("remote ") }?.trim() ?: return null
    val parts = line.split(Regex("\\s+"))
    val h = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
    val p = parts.getOrNull(2)?.toIntOrNull() ?: 1194
    return h to p
  }

  private fun sendHttpPayloadProbe(
    host: String,
    port: Int,
    targetHostPort: String,
    template: String,
    vpnService: VpnService?,
  ): Pair<Boolean, String> {
    var socket: Socket? = null
    return try {
      socket = Socket()
      vpnService?.protect(socket)
      socket.soTimeout = 2500
      socket.connect(InetSocketAddress(host.trim(), port.coerceIn(1, 65535)), 2500)
      val formatted = template
        .replace("[host_port]", targetHostPort)
        .replace("[host]", targetHostPort.substringBefore(":"))
        .replace("[port]", targetHostPort.substringAfter(":", "443"))
        .replace("[crlf]", "\r\n")
        .replace("[cr]", "\r")
        .replace("[lf]", "\n")
      socket.getOutputStream().write(formatted.toByteArray(Charsets.UTF_8))
      socket.getOutputStream().flush()
      val line = BufferedReader(InputStreamReader(socket.getInputStream())).readLine()
      true to (line ?: "Sent (${formatted.length} bytes)")
    } catch (e: Exception) {
      false to (e.localizedMessage ?: "Payload socket closed")
    } finally {
      try {
        socket?.close()
      } catch (_: Exception) {
      }
    }
  }

  private fun readSshBanner(host: String, port: Int, vpnService: VpnService?): String {
    var socket: Socket? = null
    return try {
      socket = Socket()
      vpnService?.protect(socket)
      socket.soTimeout = 2500
      socket.connect(InetSocketAddress(host.trim(), port.coerceIn(1, 65535)), 2500)
      val banner = BufferedReader(InputStreamReader(socket.getInputStream())).readLine()
      banner ?: "No SSH banner received"
    } catch (e: Exception) {
      e.localizedMessage ?: "SSH port closed"
    } finally {
      try {
        socket?.close()
      } catch (_: Exception) {
      }
    }
  }

  private fun buildDnsQueryPacket(domain: String): ByteArray {
    val buffer = ByteBuffer.allocate(512)
    buffer.putShort(0x4E58.toShort()) // Transaction ID: NX
    buffer.putShort(0x0100.toShort()) // Standard query, recursion desired
    buffer.putShort(1) // QDCOUNT
    buffer.putShort(0) // ANCOUNT
    buffer.putShort(0) // NSCOUNT
    buffer.putShort(0) // ARCOUNT
    for (label in domain.split(".")) {
      val clean = label.trim()
      if (clean.isNotEmpty() && clean.length <= 63) {
        buffer.put(clean.length.toByte())
        buffer.put(clean.toByteArray(Charsets.US_ASCII))
      }
    }
    buffer.put(0.toByte()) // End of QNAME
    buffer.putShort(16) // QTYPE = TXT (or A) — TXT/NS checks SlowDNS zone delegation
    buffer.putShort(1) // QCLASS = IN
    val out = ByteArray(buffer.position())
    buffer.flip()
    buffer.get(out)
    return out
  }
}
