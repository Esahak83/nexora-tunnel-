package com.example.vpn

import android.net.VpnService
import com.example.data.TunnelConfig
import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SocketFactory
import com.jcraft.jsch.UserInfo
import java.io.Closeable
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Properties
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Full SSH VPN tunnel engine backed by JSch + optional DNSTT SlowDNS transport,
 * SSL/TLS SNI wrapping, HTTP Proxy CONNECT, and Custom HTTP Payload injection.
 * Exposes a local RFC 1928 SOCKS5 proxy fed into hev-socks5-tunnel.
 */
class SshTunnelEngine(
  private val config: TunnelConfig,
  private val vpnService: VpnService?,
  private val fallbackDns: String = "1.1.1.1",
  private val onLog: (String, Boolean) -> Unit = { _, _ -> },
) : Closeable, TunnelDialer {

  private var dnsttClient: DnsttSlowDnsClient? = null
  private var session: Session? = null
  private val slowDnsOpenLimiter = Semaphore(32)
  var socksServer: LocalSocks5Server? = null
    private set

  val socksPort: Int
    get() = socksServer?.listenPort ?: 0

  @Throws(IOException::class)
  fun start(): Int {
    val username = config.sshUsername.trim()
    if (username.isBlank()) {
      throw IOException("SSH username is required")
    }

    val connectHost: String
    val connectPort: Int

    if (config.tunnelOverDns) {
      onLog("[SSH] Starting DNSTT SlowDNS transport (${config.slowDnsNameserver})...", false)
      val dnstt = DnsttSlowDnsClient(
        resolverHostPort = config.dnsResolver.ifBlank { "1.1.1.1:53" },
        tunnelDomain = config.slowDnsNameserver.trim(),
        publicKeyHex = config.slowDnsPublicKey.trim(),
        vpnService = vpnService,
        onLog = onLog,
      )
      dnsttClient = dnstt
      connectPort = dnstt.startAndHandshake(16_000L)
      connectHost = "127.0.0.1"
      onLog("[SSH] DNSTT tunnel active on 127.0.0.1:$connectPort -> authenticating SSH", false)
    } else {
      val host = config.host.trim()
      if (host.isBlank()) throw IOException("SSH host is required")
      connectHost = host
      connectPort = config.port.coerceIn(1, 65535)
    }

    val jsch = JSch()
    val sess = jsch.getSession(username, connectHost, connectPort).apply {
      setPassword(config.sshPassword)
      setSocketFactory(NexoraSshSocketFactory())
      userInfo = object : UserInfo, com.jcraft.jsch.UIKeyboardInteractive {
        override fun getPassphrase(): String? = null
        override fun getPassword(): String = config.sshPassword
        override fun promptPassword(message: String?): Boolean = true
        override fun promptPassphrase(message: String?): Boolean = false
        override fun promptYesNo(message: String?): Boolean = true
        override fun showMessage(message: String?) {}
        override fun promptKeyboardInteractive(
          destination: String?,
          name: String?,
          instruction: String?,
          prompt: Array<out String>?,
          echo: BooleanArray?,
        ): Array<String> = Array(prompt?.size ?: 0) { config.sshPassword }
      }

      val props = Properties().apply {
        put("StrictHostKeyChecking", "no")
        put("PreferredAuthentications", "password,keyboard-interactive")
        if (config.sshCompression) {
          put("compression.s2c", "zlib@openssh.com,zlib,none")
          put("compression.c2s", "zlib@openssh.com,zlib,none")
          put("compression_level", "6")
        }
      }
      setConfig(props)
      serverAliveInterval = if (config.tunnelOverDns) 30_000 else 20_000
      serverAliveCountMax = if (config.tunnelOverDns) 5 else 3
    }

    try {
      onLog("[SSH] Authenticating $username@$connectHost:$connectPort...", false)
      sess.connect(if (config.tunnelOverDns) 25_000 else 15_000)
      session = sess
      onLog("[SSH] Authenticated (${sess.serverVersion})", false)
    } catch (t: Throwable) {
      close()
      throw IOException("SSH authentication failed: ${t.message ?: t.javaClass.simpleName}", t)
    }

    val socks = LocalSocks5Server(
      dialer = this,
      fallbackDnsServer = fallbackDns,
      onLog = onLog,
    )
    val port = socks.start(10808)
    socksServer = socks
    onLog("[SOCKS5] Local forwarder listening on 127.0.0.1:$port", false)
    return port
  }

  fun isConnected(): Boolean = session?.isConnected == true

  fun currentDnsttRttMs(): Int? = dnsttClient?.currentRttMs()

  fun hasSlowDnsBacklog(): Boolean = dnsttClient?.hasQueueBacklog() == true

  @Throws(IOException::class)
  override fun openTcpStream(host: String, port: Int): TunnelStream {
    val sess = session ?: throw IOException("SSH session is closed")
    if (!sess.isConnected) throw IOException("SSH session disconnected")

    var permitAcquired = false
    if (config.tunnelOverDns) {
      permitAcquired = slowDnsOpenLimiter.tryAcquire(12, TimeUnit.SECONDS)
      if (!permitAcquired) {
        throw IOException("SSH forward to $host:$port skipped: SlowDNS channel queue busy (${dnsttClient?.diagnosticsSummary() ?: ""})")
      }
    }

    val channel = sess.openChannel("direct-tcpip") as ChannelDirectTCPIP
    val t0 = System.currentTimeMillis()
    return try {
      channel.setHost(host)
      channel.setPort(port)
      channel.setOrgIPAddress("127.0.0.1")
      channel.setOrgPort(0)
      val inp = channel.inputStream
      val out = channel.outputStream
      channel.connect(if (config.tunnelOverDns) 22_000 else 15_000)
      object : TunnelStream {
        override val input: InputStream = inp
        override val output: OutputStream = out
        override fun close() {
          runCatching { channel.disconnect() }
        }
      }
    } catch (e: Exception) {
      val elapsed = System.currentTimeMillis() - t0
      val code = runCatching { channel.exitStatus }.getOrDefault(-1)
      val diag = dnsttClient?.diagnosticsSummary()?.let { " | $it" }.orEmpty()
      runCatching { channel.disconnect() }
      throw IOException("SSH forward to $host:$port failed (code=$code, ${elapsed}ms$diag): ${e.message}", e)
    } finally {
      if (permitAcquired) {
        slowDnsOpenLimiter.release()
      }
    }
  }

  override fun close() {
    runCatching { socksServer?.close() }
    socksServer = null
    runCatching { session?.disconnect() }
    session = null
    runCatching { dnsttClient?.close() }
    dnsttClient = null
  }

  private inner class NexoraSshSocketFactory : SocketFactory {
    private var activeInput: InputStream? = null
    private var activeOutput: OutputStream? = null

    override fun createSocket(host: String, port: Int): Socket {
      val raw = Socket()
      raw.tcpNoDelay = true
      val isLoopback = host == "127.0.0.1" || host == "localhost"
      if (!isLoopback) {
        vpnService?.protect(raw)
      }

      if (config.tunnelOverDns) {
        raw.connect(InetSocketAddress(host, port), 15_000)
        raw.soTimeout = 0
        activeInput = raw.getInputStream()
        activeOutput = raw.getOutputStream()
        return raw
      }

      val effectiveHost = config.host.trim().ifBlank { host }
      val effectivePort = config.port.coerceIn(1, 65535)
      val resolvedProxyHost = config.proxyHost.trim().let { rawProxy ->
        if (rawProxy.equals("[Default]", ignoreCase = true)) effectiveHost else rawProxy
      }
      val useProxy = config.useProxy && resolvedProxyHost.isNotBlank()
      val useSsl = config.security.equals("TLS", ignoreCase = true) ||
        config.security.equals("SSL", ignoreCase = true)

      var transportSocket: Socket = raw
      if (useProxy) {
        val pHost = resolvedProxyHost
        val pPort = config.proxyPort.coerceIn(1, 65535)
        val proxyLogTarget = if (config.useOfficialServer) "official server" else "$effectiveHost:$effectivePort"
        onLog("[HTTP] Connecting via proxy $pHost:$pPort -> $proxyLogTarget", false)
        raw.connect(InetSocketAddress(pHost, pPort), 12_000)
        raw.soTimeout = 15_000
        val out = raw.getOutputStream()
        val inp = PushbackInputStream(raw.getInputStream(), 8192)
        val reqText = if (config.useCustomPayload && config.customPayload.isNotBlank()) {
          formatPayloadTemplate(config.customPayload, effectiveHost, effectivePort)
        } else {
          "CONNECT $effectiveHost:$effectivePort HTTP/1.1\r\nHost: $effectiveHost:$effectivePort\r\nProxy-Connection: Keep-Alive\r\n\r\n"
        }
        sendPayloadAndConsumeHttpHeader(
          payload = reqText,
          out = out,
          inp = inp,
          requireHttp200 = true,
          enhancedSplit = config.enhancedPayload,
        )
        activeInput = inp
        activeOutput = out
      } else {
        raw.connect(InetSocketAddress(effectiveHost, effectivePort), 12_000)
        raw.soTimeout = 15_000
      }

      if (useSsl) {
        val sniHost = config.sni.ifBlank { effectiveHost }.trim()
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val ssl = factory.createSocket(transportSocket, sniHost, effectivePort, true) as SSLSocket
        val isIpLiteral = sniHost.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) || sniHost.contains(":")
        if (sniHost.isNotBlank() && !isIpLiteral) {
          val params = ssl.sslParameters
          params.serverNames = listOf(SNIHostName(sniHost))
          ssl.sslParameters = params
        }
        ssl.startHandshake()
        onLog("[TLS] SNI=$sniHost (${ssl.session.protocol})", false)
        transportSocket = ssl
      }

      if (!useProxy && config.useCustomPayload && config.customPayload.isNotBlank()) {
        val out = transportSocket.getOutputStream()
        val inp = PushbackInputStream(transportSocket.getInputStream(), 8192)
        val reqText = formatPayloadTemplate(config.customPayload, effectiveHost, effectivePort)
        sendPayloadAndConsumeHttpHeader(
          payload = reqText,
          out = out,
          inp = inp,
          requireHttp200 = false,
          enhancedSplit = config.enhancedPayload,
        )
        activeInput = inp
        activeOutput = out
      } else if (!useProxy) {
        activeInput = transportSocket.getInputStream()
        activeOutput = transportSocket.getOutputStream()
      }

      transportSocket.soTimeout = 0
      return transportSocket
    }

    override fun getInputStream(socket: Socket): InputStream {
      return activeInput ?: socket.getInputStream()
    }

    override fun getOutputStream(socket: Socket): OutputStream {
      return activeOutput ?: socket.getOutputStream()
    }

    private fun formatPayloadTemplate(template: String, host: String, port: Int): String {
      val trimmed = template.trim()
      if (trimmed.equals("[raw]", ignoreCase = true)) {
        return "CONNECT $host:$port HTTP/1.1\r\nHost: $host:$port\r\n\r\n"
      }
      val resolvedRotate = trimmed.replace(Regex("\\[rotate=([^\\]]+)]")) { match ->
        val rawValue = match.groupValues.getOrNull(1).orEmpty()
        if (rawValue.contains(";") && !rawValue.startsWith("http", ignoreCase = true)) {
          rawValue.split(";").map { it.trim() }.firstOrNull { it.isNotBlank() } ?: host
        } else {
          host
        }
      }
      return resolvedRotate
        .replace("[method]", "CONNECT")
        .replace("[host_port]", "$host:$port")
        .replace("[ssh]", "$host:$port")
        .replace("[host]", host)
        .replace("[port]", port.toString())
        .replace("[protocol]", "HTTP/1.1")
        .replace("[ua]", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36")
        .replace("[crlf]", "\r\n")
        .replace("[lfcr]", "\n\r")
        .replace("[cr]", "\r")
        .replace("[lf]", "\n")
    }

    private fun sendPayloadAndConsumeHttpHeader(
      payload: String,
      out: OutputStream,
      inp: PushbackInputStream,
      requireHttp200: Boolean,
      enhancedSplit: Boolean,
    ) {
      val segments = payload
        .replace("[delay_split]", "[split]")
        .replace("[instant_split]", "[split]")
        .split("[split]")
      for (seg in segments) {
        if (seg.isEmpty()) continue
        val bytes = seg.toByteArray(Charsets.UTF_8)
        if (enhancedSplit && bytes.size > 24) {
          var offset = 0
          val chunkSize = 24
          while (offset < bytes.size) {
            val end = (offset + chunkSize).coerceAtMost(bytes.size)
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

      val probe = ByteArray(5)
      val read = readUpTo(inp, probe)
      if (read > 0) {
        val head = String(probe, 0, read, Charsets.US_ASCII)
        inp.unread(probe, 0, read)
        if (head.startsWith("HTTP/", ignoreCase = true)) {
          val headerBlock = readUntilDoubleCrlf(inp)
          val statusLine = headerBlock.lineSequence().firstOrNull().orEmpty()
          onLog("[HTTP] $statusLine", false)
          if (requireHttp200 && !statusLine.contains(" 200") && !statusLine.contains(" 101")) {
            throw IOException("Proxy/Payload rejected connection: $statusLine")
          }
        }
      }
    }

    private fun readUpTo(inp: InputStream, buf: ByteArray): Int {
      var off = 0
      while (off < buf.size) {
        val n = inp.read(buf, off, buf.size - off)
        if (n < 0) break
        off += n
        if (off >= 4) break
      }
      return off
    }

    private fun readUntilDoubleCrlf(inp: InputStream): String {
      val sb = StringBuilder()
      var prev3 = 0
      var prev2 = 0
      var prev1 = 0
      while (sb.length < 16384) {
        val b = inp.read()
        if (b < 0) break
        sb.append(b.toChar())
        if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
          break
        }
        prev3 = prev2
        prev2 = prev1
        prev1 = b
      }
      return sb.toString()
    }
  }
}
