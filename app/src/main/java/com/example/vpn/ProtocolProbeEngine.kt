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
import java.security.SecureRandom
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
      val clientId = ByteArray(8).also { probeRandom.nextBytes(it) }
      val frame = DnsttWireCodec.buildUpstreamFrame(clientId, null, probeRandom)
      val query = DnsttWireCodec.buildTxtDnsQuery(0x4E58, frame, domain)
      val addr = InetAddress.getByName(dnsHost)
      udp.send(DatagramPacket(query, query.size, addr, dnsPort))
      val rxBuf = ByteArray(1024)
      val rxPacket = DatagramPacket(rxBuf, rxBuf.size)
      udp.receive(rxPacket)
      val rtt = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
      val rcode = if (rxPacket.length >= 4) (rxBuf[3].toInt() and 0x0F) else -1
      // RCODE 0 = NOERROR from DNSTT server through the DNS resolver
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
    allConfigs: List<TunnelConfig> = emptyList(),
  ): HandshakeDiagnosticResult = withContext(Dispatchers.IO) {
    val validationError = config.validateForConnect(allConfigs)
    if (validationError != null) {
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = validationError,
        steps = listOf("[ERR] $validationError"),
      )
    }
    val resolvedConfig = config.resolveOfficialServer(allConfigs)

    val steps = mutableListOf<String>()
    var bestLatency = -1

    if (resolvedConfig.tunnelOverDns) {
      val resolver = resolvedConfig.dnsResolver.ifBlank { "1.1.1.1:53" }
      val ns = resolvedConfig.slowDnsNameserver.trim()
      val keyClean = resolvedConfig.slowDnsPublicKey.trim()
      steps += "[DNSTT] Public Key loaded (${keyClean.take(12)}...) -> NS ${if (resolvedConfig.useOfficialServer) "Official Server" else ns}"
      steps += "[DNS] Probing SlowDNS resolver $resolver"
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
        steps += "[DNS] SlowDNS failed: $resolver returned no valid response"
        return@withContext HandshakeDiagnosticResult(
          success = false,
          latencyMs = -1,
          summary = "SlowDNS handshake failed — check data connection, NS & resolver",
          steps = steps,
        )
      }
    }

    val parsedOvpnRemote = if (resolvedConfig.protocolEngine == ProtocolEngine.OPENVPN.name && resolvedConfig.host.isBlank()) {
      extractOvpnRemote(resolvedConfig.ovpnProfileText)
    } else {
      null
    }

    val effectiveHost = parsedOvpnRemote?.first ?: resolvedConfig.host.trim()
    val effectivePort = parsedOvpnRemote?.second ?: resolvedConfig.port
    val cleanProxyHost = resolvedConfig.proxyHost.trim().let { raw ->
      if (raw.equals("[Default]", ignoreCase = true)) effectiveHost else raw
    }
    val targetHost = if (resolvedConfig.useProxy && cleanProxyHost.isNotBlank()) cleanProxyHost else effectiveHost
    val targetPort = if (resolvedConfig.useProxy && cleanProxyHost.isNotBlank()) resolvedConfig.proxyPort else effectivePort

    if (targetHost.isBlank()) {
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = "Server host is missing",
        steps = listOf("[ERR] Server host is missing"),
      )
    }

    val displayTarget = if (resolvedConfig.useOfficialServer) "Official Server" else "$targetHost:$targetPort"
    val tcpMs = measureTcpLatency(targetHost, targetPort, vpnService)
    if (tcpMs > 0) {
      bestLatency = tcpMs
      steps += "[TCP] Connected to $displayTarget in ${tcpMs}ms"
    } else {
      steps += "[TCP] Unreachable: $displayTarget"
      return@withContext HandshakeDiagnosticResult(
        success = false,
        latencyMs = -1,
        summary = "Cannot reach $displayTarget — check data & config",
        steps = steps,
      )
    }

    val isChainedV2RayProxy = resolvedConfig.protocolEngine == ProtocolEngine.V2RAY.name &&
      resolvedConfig.useProxy &&
      cleanProxyHost.isNotBlank()
    val requiresTls = resolvedConfig.security.equals("TLS", true) || resolvedConfig.security.equals("SSL", true)
    if (isChainedV2RayProxy && requiresTls) {
      steps += "[TLS] Chained via HTTP CONNECT proxy — TLS runs after tunnel setup"
    } else if (requiresTls) {
      val (tlsOk, tlsDetail) = probeSniTlsHandshake(targetHost, targetPort, resolvedConfig.sni.ifBlank { effectiveHost }, vpnService)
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

    if (resolvedConfig.useCustomPayload && resolvedConfig.customPayload.isNotBlank()) {
      val (payloadOk, payloadReply) = sendHttpPayloadProbe(
        host = targetHost,
        port = targetPort,
        targetHostPort = "$effectiveHost:$effectivePort",
        template = resolvedConfig.customPayload,
        vpnService = vpnService,
        enhancedSplit = resolvedConfig.enhancedPayload,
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
    } else if (resolvedConfig.protocolEngine == ProtocolEngine.SSH.name && !requiresTls && !resolvedConfig.useProxy) {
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
    enhancedSplit: Boolean = false,
  ): Pair<Boolean, String> {
    var socket: Socket? = null
    return try {
      socket = Socket()
      vpnService?.protect(socket)
      socket.soTimeout = 2500
      socket.tcpNoDelay = true
      socket.connect(InetSocketAddress(host.trim(), port.coerceIn(1, 65535)), 2500)
      val trimmedTpl = template.trim()
      val formatted = if (trimmedTpl.equals("[raw]", ignoreCase = true)) {
        "CONNECT $targetHostPort HTTP/1.1\r\nHost: $targetHostPort\r\n\r\n"
      } else {
        val targetHostOnly = targetHostPort.substringBefore(":")
        val withRotate = trimmedTpl.replace(Regex("\\[rotate=([^\\]]+)]")) { match ->
          val rawVal = match.groupValues.getOrNull(1).orEmpty()
          if (rawVal.contains(";") && !rawVal.startsWith("http", ignoreCase = true)) {
            rawVal.split(";").map { it.trim() }.firstOrNull { it.isNotBlank() } ?: targetHostOnly
          } else {
            targetHostOnly
          }
        }
        withRotate
          .replace("[method]", "CONNECT")
          .replace("[host_port]", targetHostPort)
          .replace("[ssh]", targetHostPort)
          .replace("[host]", targetHostOnly)
          .replace("[port]", targetHostPort.substringAfter(":", "443"))
          .replace("[protocol]", "HTTP/1.1")
          .replace("[ua]", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36")
          .replace("[crlf]", "\r\n")
          .replace("[lfcr]", "\n\r")
          .replace("[cr]", "\r")
          .replace("[lf]", "\n")
      }
      val out = socket.getOutputStream()
      val segments = formatted
        .replace("[delay_split]", "[split]")
        .replace("[instant_split]", "[split]")
        .split("[split]")
      for (seg in segments) {
        if (seg.isEmpty()) continue
        val bytes = seg.toByteArray(Charsets.UTF_8)
        if (enhancedSplit && bytes.size > 24) {
          var offset = 0
          while (offset < bytes.size) {
            val end = (offset + 24).coerceAtMost(bytes.size)
            out.write(bytes, offset, end - offset)
            out.flush()
            offset = end
            if (offset < bytes.size) Thread.sleep(25)
          }
        } else {
          out.write(bytes)
          out.flush()
        }
        if (segments.size > 1) Thread.sleep(100)
      }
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

  private val probeRandom = SecureRandom()
}
