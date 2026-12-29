package com.example.vpn

import android.net.VpnService
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

/**
 * Local loopback TCP relay that chains sing-box (Trojan / VLESS / VMess) outbound
 * connections through an upstream HTTP CONNECT proxy with arbitrary custom headers
 * (e.g. Host, Proxy-Connection, User-Agent, X-iorg-bsid, X-Iorg-Service-Id), matching
 * Xray's `proxySettings.tag = "http"` behavior across all libbox versions.
 */
class HttpConnectProxyRelay(
  private val proxyHost: String,
  private val proxyPort: Int,
  private val targetHost: String,
  private val targetPort: Int,
  private val sniHost: String = targetHost,
  private val headersJson: String,
  private val customPayload: String = "",
  private val useCustomPayload: Boolean = false,
  private val vpnService: VpnService? = null,
  private val onLog: (String, Boolean) -> Unit = { _, _ -> },
) : Closeable {

  private val running = AtomicBoolean(false)
  private val loggedFirstClient = AtomicBoolean(false)
  private val loggedFirstRequest = AtomicBoolean(false)
  private val loggedFirstSuccess = AtomicBoolean(false)
  private var serverSocket: ServerSocket? = null
  private var executor: ExecutorService? = null

  var localPort: Int = 0
    private set

  @Throws(IOException::class)
  fun start(): Int {
    val ss = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
    serverSocket = ss
    localPort = ss.localPort
    running.set(true)
    val pool = Executors.newCachedThreadPool()
    executor = pool

    pool.execute {
      while (running.get()) {
        val client = try {
          ss.accept()
        } catch (_: Exception) {
          break
        }
        pool.execute { handleClient(client) }
      }
    }
    onLog("[ProxyRelay] Ready on 127.0.0.1:$localPort -> proxy $proxyHost:$proxyPort -> $targetHost:$targetPort", false)
    return localPort
  }

  private fun handleClient(client: Socket) {
    var upstream: Socket? = null
    try {
      if (loggedFirstClient.compareAndSet(false, true)) {
        onLog("[ProxyRelay] Client connected -> dialing $proxyHost:$proxyPort...", false)
      }
      client.tcpNoDelay = true
      runCatching {
        client.keepAlive = true
        client.receiveBufferSize = SOCKET_BUF_BYTES
        client.sendBufferSize = SOCKET_BUF_BYTES
      }
      val sock = Socket()
      vpnService?.protect(sock)
      sock.tcpNoDelay = true
      runCatching {
        sock.keepAlive = true
        sock.receiveBufferSize = SOCKET_BUF_BYTES
        sock.sendBufferSize = SOCKET_BUF_BYTES
      }
      sock.soTimeout = 15_000
      sock.connect(InetSocketAddress(proxyHost.trim(), proxyPort.coerceIn(1, 65535)), 12_000)
      upstream = sock

      val upOut = sock.getOutputStream()
      val upIn = BufferedInputStream(sock.getInputStream(), PUMP_BUF_BYTES)

      val payloadSegments = buildConnectRequestSegments()
      if (loggedFirstRequest.compareAndSet(false, true)) {
        val preview = payloadSegments.firstOrNull()
          ?.let { String(it, Charsets.ISO_8859_1) }
          ?.lineSequence()
          ?.firstOrNull()
          .orEmpty()
          .trim()
        onLog("[ProxyRelay] Sending: $preview (${if (useCustomPayload && customPayload.isNotBlank()) "custom payload" else "CONNECT headers"})", false)
      }
      payloadSegments.forEachIndexed { idx, seg ->
        if (idx > 0) {
          try {
            Thread.sleep(60L)
          } catch (_: InterruptedException) {
            return
          }
        }
        if (seg.isNotEmpty()) {
          upOut.write(seg)
          upOut.flush()
        }
      }

      val statusLine = readHttpResponseHeaders(upIn)
      if (!CONNECT_OK_REGEX.containsMatchIn(statusLine)) {
        onLog("[ProxyRelay] Proxy rejected CONNECT: ${statusLine.ifBlank { "no response" }}", true)
        return
      }
      if (loggedFirstSuccess.compareAndSet(false, true)) {
        onLog("[ProxyRelay] CONNECT accepted ($statusLine)", false)
      }
      sock.soTimeout = 0

      val clientIn = client.getInputStream()
      val clientOut = client.getOutputStream()
      val pool = executor ?: return

      val upstreamDone = pool.submit {
        pump(clientIn, upOut)
        // Do not call sock.shutdownOutput() here: many HTTP CONNECT proxies tear down
        // the entire tunnel immediately on client FIN even while video data is still downloading.
      }
      pump(upIn, clientOut)
      runCatching { client.shutdownOutput() }

      // Avoid hanging indefinitely on half-closed sockets once server stream ends.
      runCatching { upstreamDone.get(2, TimeUnit.SECONDS) }
      if (!upstreamDone.isDone) {
        upstreamDone.cancel(true)
      }
    } catch (e: Exception) {
      if (running.get()) {
        onLog("[ProxyRelay] ${e.message ?: e.javaClass.simpleName}", true)
      }
    } finally {
      runCatching { client.close() }
      runCatching { upstream?.close() }
    }
  }

  private fun buildConnectRequestSegments(): List<ByteArray> {
    val rawPayloadCandidate = when {
      useCustomPayload && customPayload.isNotBlank() -> customPayload
      headersJson.trim().startsWith("CONNECT ", ignoreCase = true) -> headersJson
      else -> null
    }
    if (rawPayloadCandidate != null) {
      val expanded = expandPayloadPlaceholders(rawPayloadCandidate)
      val splitParts = SPLIT_TAG_REGEX.split(expanded)
      val normalizedSegments = splitParts.mapIndexed { idx, part ->
        val crlf = normalizeHttpCrlf(part)
        if (idx == splitParts.lastIndex) {
          val trimmedTail = crlf.trimEnd('\r', '\n')
          "$trimmedTail\r\n\r\n"
        } else {
          crlf
        }
      }.filter { it.isNotEmpty() }
      return normalizedSegments.map { it.toByteArray(Charsets.ISO_8859_1) }
    }

    val headers = linkedMapOf<String, String>()
    val rawHeaders = headersJson.trim()
    if (rawHeaders.isNotBlank()) {
      runCatching {
        val obj = JSONObject(rawHeaders)
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next().trim()
          if (k.isNotEmpty()) {
            headers[k] = obj.optString(k, "")
          }
        }
      }.onFailure {
        rawHeaders.lineSequence().forEach { line ->
          val idx = line.indexOf(':')
          if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k.isNotEmpty()) headers[k] = v
          }
        }
      }
    }

    if (headers.keys.none { it.equals("Host", ignoreCase = true) }) {
      headers["Host"] = "$targetHost:$targetPort"
    }
    if (headers.keys.none { it.equals("Proxy-Connection", ignoreCase = true) }) {
      headers["Proxy-Connection"] = "keep-alive"
    }
    if (headers.keys.none { it.equals("Connection", ignoreCase = true) }) {
      headers["Connection"] = "keep-alive"
    }

    val sb = StringBuilder()
    sb.append("CONNECT ").append(targetHost).append(':').append(targetPort).append(" HTTP/1.1\r\n")
    headers.forEach { (k, v) ->
      val cleanK = k.replace("\r", "").replace("\n", "")
      val cleanV = v.replace("\r", "").replace("\n", "")
      sb.append(cleanK).append(": ").append(cleanV).append("\r\n")
    }
    sb.append("\r\n")
    return listOf(sb.toString().toByteArray(Charsets.ISO_8859_1))
  }

  private fun expandPayloadPlaceholders(raw: String): String {
    val safeSni = sniHost.trim().ifBlank { targetHost }
    return raw
      .replace("[host_port]", "$targetHost:$targetPort", ignoreCase = true)
      .replace("[host]", targetHost, ignoreCase = true)
      .replace("[port]", targetPort.toString(), ignoreCase = true)
      .replace("[sni]", safeSni, ignoreCase = true)
      .replace("[method]", "CONNECT", ignoreCase = true)
      .replace("[protocol]", "HTTP/1.1", ignoreCase = true)
      .replace("[crlf]", "\r\n", ignoreCase = true)
      .replace("[cr]", "\r", ignoreCase = true)
      .replace("[lf]", "\n", ignoreCase = true)
      .replace("[ua]", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/148.0.0.0 Mobile Safari/537.36", ignoreCase = true)
  }

  private fun normalizeHttpCrlf(text: String): String {
    return text
      .replace("\r\n", "\n")
      .replace("\r", "\n")
      .replace("\n", "\r\n")
  }

  private fun readHttpResponseHeaders(input: InputStream): String {
    val headerBuf = StringBuilder()
    var tail = 0
    while (headerBuf.length < 8192) {
      val b = input.read()
      if (b == -1) break
      headerBuf.append(b.toChar())
      tail = (tail shl 8) or (b and 0xFF)
      if ((tail and 0xFFFFFFFF.toInt()) == 0x0D0A0D0A || (tail and 0xFFFF) == 0x0A0A) {
        break
      }
    }
    return headerBuf.toString().lineSequence().firstOrNull().orEmpty().trim()
  }

  private fun pump(input: InputStream, output: OutputStream) {
    val buf = ByteArray(PUMP_BUF_BYTES)
    try {
      while (running.get() && !Thread.currentThread().isInterrupted) {
        val n = input.read(buf)
        if (n <= 0) break
        output.write(buf, 0, n)
        output.flush()
      }
    } catch (_: Exception) {
    } finally {
      runCatching { output.flush() }
    }
  }

  companion object {
    private const val SOCKET_BUF_BYTES = 128 * 1024
    private const val PUMP_BUF_BYTES = 32 * 1024
    private val CONNECT_OK_REGEX = Regex("^HTTP/\\d\\.\\d\\s+(200|101)\\b", RegexOption.IGNORE_CASE)
    private val SPLIT_TAG_REGEX = Regex("\\[(?:delay_split|instant_split|split)]", RegexOption.IGNORE_CASE)
  }

  override fun close() {
    running.set(false)
    runCatching { serverSocket?.close() }
    serverSocket = null
    runCatching { executor?.shutdownNow() }
    executor = null
  }
}
