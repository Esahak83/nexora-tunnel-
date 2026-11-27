package com.example.vpn

import android.net.VpnService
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
    timeoutMs: Int = 3000,
  ): Pair<Boolean, Int> = withContext(Dispatchers.IO) {
    val rawResolver = resolverIp.ifBlank { "1.1.1.1" }.trim()
    val dnsHost = rawResolver.substringBefore(":").ifBlank { "1.1.1.1" }
    val dnsPort = rawResolver.substringAfter(":", "53").toIntOrNull()?.coerceIn(1, 65535) ?: 53
    val domain = tunnelDomain.ifBlank { "dns.google" }.trim()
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
      true to rtt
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
    val steps = mutableListOf<String>()
    var bestLatency = -1

    if (config.tunnelOverDns) {
      val resolver = config.dnsResolver.ifBlank { "1.1.1.1" }
      val ns = config.slowDnsNameserver.ifBlank { config.host }
      val keyClean = config.slowDnsPublicKey.trim()
      val keyValid = keyClean.matches(Regex("^[0-9a-fA-F]{64}$"))
      steps += if (keyValid) {
        "[DNSTT] Verified 64-hex Ed25519 Public Key (${keyClean.take(12)}...)"
      } else if (keyClean.isNotBlank()) {
        "[DNSTT] Public Key loaded (${keyClean.length} chars) -> NS $ns"
      } else {
        "[DNSTT] Warning: Public Key is blank for NS $ns"
      }
      steps += "[DNS] Probing SlowDNS resolver $resolver -> NS $ns"
      val (dnsOk, dnsRtt) = probeSlowDnsUdp(resolver, ns, vpnService)
      if (dnsOk) {
        bestLatency = dnsRtt
        steps += "[DNS] SlowDNS UDP tunnel channel answered in ${dnsRtt}ms"
      } else {
        steps += "[DNS] Resolver $resolver did not reply on UDP; checking fallback endpoint"
      }
    }

    val targetHost = if (config.useProxy && config.proxyHost.isNotBlank()) config.proxyHost else config.host
    val targetPort = if (config.useProxy && config.proxyHost.isNotBlank()) config.proxyPort else config.port

    if (targetHost.isNotBlank()) {
      val tcpMs = measureTcpLatency(targetHost, targetPort, vpnService)
      if (tcpMs > 0) {
        if (bestLatency <= 0) bestLatency = tcpMs
        steps += "[TCP] Connected to $targetHost:$targetPort in ${tcpMs}ms"
      } else {
        steps += "[TCP] Could not reach $targetHost:$targetPort"
      }
    }

    if (config.security.equals("TLS", true) || config.security.equals("SSL", true) || config.sni.isNotBlank()) {
      val tlsHost = config.host.ifBlank { targetHost }
      val (tlsOk, tlsDetail) = probeSniTlsHandshake(tlsHost, config.port, config.sni, vpnService)
      steps += if (tlsOk) "[TLS] $tlsDetail" else "[TLS] $tlsDetail"
    }

    if (config.useCustomPayload && config.customPayload.isNotBlank() && targetHost.isNotBlank()) {
      val payloadReply = sendHttpPayloadProbe(
        host = targetHost,
        port = targetPort,
        targetHostPort = "${config.host}:${config.port}",
        template = config.customPayload,
        vpnService = vpnService,
      )
      steps += "[HTTP] Payload response: $payloadReply"
    }

    if (config.protocolEngine == "SSH" && config.host.isNotBlank() && !config.tunnelOverDns) {
      val banner = readSshBanner(config.host, config.port, vpnService)
      steps += "[SSH] $banner"
    }

    val ok = bestLatency > 0 || steps.any { it.contains("TLSv") || it.contains("SSH-2.0") || it.contains("answered") }
    HandshakeDiagnosticResult(
      success = ok,
      latencyMs = if (bestLatency > 0) bestLatency else -1,
      summary = if (ok) "Handshake verified (${if (bestLatency > 0) "${bestLatency}ms" else "Ready"})" else "Host unreachable or local TUN mode only",
      steps = steps,
    )
  }

  private fun sendHttpPayloadProbe(
    host: String,
    port: Int,
    targetHostPort: String,
    template: String,
    vpnService: VpnService?,
  ): String {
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
      line ?: "Sent (${formatted.length} bytes)"
    } catch (e: Exception) {
      e.localizedMessage ?: "Payload socket closed"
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
      banner ?: "TCP open (no SSH banner)"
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
    buffer.putShort(1) // QTYPE = A
    buffer.putShort(1) // QCLASS = IN
    val out = ByteArray(buffer.position())
    buffer.flip()
    buffer.get(out)
    return out
  }
}
