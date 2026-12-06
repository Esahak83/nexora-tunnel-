package com.example.vpn

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ShareNetworkInterface(
  val interfaceName: String,
  val ipAddress: String,
  val categoryLabel: String,
)

data class HotspotBridgeState(
  val enabled: Boolean = false,
  val running: Boolean = false,
  val activeConnections: Int = 0,
  val activeDevices: Int = 0,
  val selectedInterface: String = "wlan0",
  val selectedIp: String = "0.0.0.0",
  val availableInterfaces: List<ShareNetworkInterface> = emptyList(),
  val socksSharePort: Int = 10808,
  val httpSharePort: Int = 10809,
  val errorMessage: String? = null,
)

object HotspotProxyBridge {
  private const val DEFAULT_SOCKS_SHARE_PORT = 10808
  private const val DEFAULT_HTTP_SHARE_PORT = 10809

  private val _state = MutableStateFlow(HotspotBridgeState())
  val state: StateFlow<HotspotBridgeState> = _state.asStateFlow()

  private val running = AtomicBoolean(false)
  private var socksServer: ServerSocket? = null
  private var httpServer: ServerSocket? = null
  private var executor: ExecutorService? = null
  private val activeSockets = ConcurrentHashMap.newKeySet<Socket>()
  private val activeConnCount = AtomicInteger(0)
  private val connectedClientIps = ConcurrentHashMap.newKeySet<String>()

  init {
    refreshInterfaces()
  }

  fun refreshInterfaces(): List<ShareNetworkInterface> {
    val found = mutableListOf<ShareNetworkInterface>()
    runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces != null && interfaces.hasMoreElements()) {
        val intf = interfaces.nextElement()
        if (!intf.isUp || intf.isLoopback) continue
        val name = intf.name.orEmpty()
        if (name.startsWith("tun", ignoreCase = true) || name.startsWith("lo", ignoreCase = true)) continue
        val addrs = intf.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            val ip = addr.hostAddress ?: continue
            val label = when {
              name.startsWith("ap", true) || name.contains("hotspot", true) || name.startsWith("swlan", true) ->
                "$name — hotspot/LAN"
              name.startsWith("wlan", true) -> "$name — private/LAN"
              name.startsWith("rndis", true) || name.startsWith("usb", true) -> "$name — USB tether"
              name.startsWith("eth", true) -> "$name — Ethernet"
              else -> "$name — local/LAN"
            }
            found += ShareNetworkInterface(
              interfaceName = name,
              ipAddress = ip,
              categoryLabel = label,
            )
          }
        }
      }
    }
    val sorted = found.sortedWith(
      compareBy<ShareNetworkInterface>(
        { !(it.interfaceName.startsWith("ap", true) || it.interfaceName.startsWith("swlan", true)) },
        { !it.interfaceName.startsWith("wlan", true) },
        { it.interfaceName },
      )
    )
    _state.update { cur ->
      val keepCurrent = sorted.firstOrNull { it.ipAddress == cur.selectedIp }
      val chosen = keepCurrent ?: sorted.firstOrNull()
      cur.copy(
        availableInterfaces = sorted,
        selectedInterface = chosen?.interfaceName ?: "wlan0",
        selectedIp = chosen?.ipAddress ?: "0.0.0.0",
      )
    }
    return sorted
  }

  fun selectInterface(entry: ShareNetworkInterface) {
    _state.update {
      it.copy(
        selectedInterface = entry.interfaceName,
        selectedIp = entry.ipAddress,
      )
    }
  }

  fun start(upstreamSocksPort: Int): Boolean {
    if (upstreamSocksPort <= 0) {
      _state.update { it.copy(enabled = false, running = false, errorMessage = "Connect the tunnel first") }
      return false
    }
    stop()
    refreshInterfaces()

    val pool = Executors.newCachedThreadPool()
    executor = pool

    return try {
      val ssSocks = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), DEFAULT_SOCKS_SHARE_PORT))
      }
      val ssHttp = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), DEFAULT_HTTP_SHARE_PORT))
      }
      socksServer = ssSocks
      httpServer = ssHttp
      running.set(true)

      pool.execute { acceptLoop(ssSocks, isHttp = false, upstreamSocksPort = upstreamSocksPort, pool = pool) }
      pool.execute { acceptLoop(ssHttp, isHttp = true, upstreamSocksPort = upstreamSocksPort, pool = pool) }

      _state.update {
        it.copy(
          enabled = true,
          running = true,
          socksSharePort = ssSocks.localPort,
          httpSharePort = ssHttp.localPort,
          activeConnections = 0,
          activeDevices = 0,
          errorMessage = null,
        )
      }
      TunnelEngineState.appendLog(
        "[HOTSPOT] Proxy bridge active on ${state.value.selectedIp}:${ssSocks.localPort} (SOCKS5) & :${ssHttp.localPort} (HTTP)",
        isHighlight = true,
      )
      true
    } catch (e: Exception) {
      stop()
      _state.update {
        it.copy(
          enabled = false,
          running = false,
          errorMessage = "Failed to bind proxy ports: ${e.message}",
        )
      }
      false
    }
  }

  fun stop() {
    val wasRunning = running.getAndSet(false)
    runCatching { socksServer?.close() }
    socksServer = null
    runCatching { httpServer?.close() }
    httpServer = null
    activeSockets.forEach { runCatching { it.close() } }
    activeSockets.clear()
    connectedClientIps.clear()
    activeConnCount.set(0)
    runCatching { executor?.shutdownNow() }
    executor = null
    _state.update {
      it.copy(
        enabled = false,
        running = false,
        activeConnections = 0,
        activeDevices = 0,
      )
    }
    if (wasRunning) {
      TunnelEngineState.appendLog("[HOTSPOT] Proxy bridge stopped")
    }
  }

  private fun acceptLoop(
    server: ServerSocket,
    isHttp: Boolean,
    upstreamSocksPort: Int,
    pool: ExecutorService,
  ) {
    while (running.get() && !server.isClosed) {
      try {
        val client = server.accept()
        client.tcpNoDelay = true
        activeSockets.add(client)
        val clientIp = (client.inetAddress?.hostAddress ?: "unknown")
        connectedClientIps.add(clientIp)
        updateMetrics()
        pool.execute {
          try {
            if (isHttp) {
              handleHttpClient(client, upstreamSocksPort)
            } else {
              handleSocksRelayClient(client, upstreamSocksPort)
            }
          } finally {
            activeSockets.remove(client)
            runCatching { client.close() }
            recomputeClientMetrics()
          }
        }
      } catch (_: IOException) {
        if (!running.get()) break
      }
    }
  }

  private fun updateMetrics() {
    val conns = activeConnCount.incrementAndGet()
    val devs = activeSockets.mapNotNull { it.inetAddress?.hostAddress }.distinct().size
    _state.update { it.copy(activeConnections = conns, activeDevices = devs) }
  }

  private fun recomputeClientMetrics() {
    val conns = activeConnCount.decrementAndGet().coerceAtLeast(0)
    val devs = activeSockets.mapNotNull { it.inetAddress?.hostAddress }.distinct().size
    _state.update { it.copy(activeConnections = conns, activeDevices = devs) }
  }

  private fun handleSocksRelayClient(client: Socket, upstreamSocksPort: Int) {
    var upstream: Socket? = null
    try {
      client.soTimeout = 60_000
      upstream = Socket().apply {
        tcpNoDelay = true
        soTimeout = 60_000
        connect(InetSocketAddress("127.0.0.1", upstreamSocksPort), 8_000)
      }
      activeSockets.add(upstream)
      pipeBidirectional(client, upstream)
    } catch (_: Exception) {
    } finally {
      if (upstream != null) {
        activeSockets.remove(upstream)
        runCatching { upstream.close() }
      }
    }
  }

  private fun handleHttpClient(client: Socket, upstreamSocksPort: Int) {
    var upstream: Socket? = null
    try {
      client.soTimeout = 30_000
      val rawIn = client.getInputStream()
      val rawOut = client.getOutputStream()

      val headerBytes = readHttpHeaderBlock(rawIn) ?: return
      val headerText = String(headerBytes, Charsets.ISO_8859_1)
      val lines = headerText.split("\r\n")
      val requestLine = lines.firstOrNull().orEmpty()
      val parts = requestLine.split(" ")
      if (parts.size < 3) return

      val method = parts[0].uppercase()
      val target = parts[1]
      val version = parts[2]

      if (method == "CONNECT") {
        val hostPort = parseHostPort(target, 443) ?: return
        upstream = connectViaLocalSocks5(upstreamSocksPort, hostPort.first, hostPort.second)
        activeSockets.add(upstream)
        rawOut.write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: NEXORA\r\n\r\n".toByteArray(Charsets.US_ASCII))
        rawOut.flush()
        client.soTimeout = 60_000
        upstream.soTimeout = 60_000
        pipeBidirectional(client, upstream)
      } else {
        val uri = runCatching { URI(target) }.getOrNull()
        val hostHeader = lines.drop(1).firstOrNull { it.startsWith("Host:", ignoreCase = true) }
          ?.substringAfter(":")?.trim()
        val host = uri?.host ?: hostHeader?.substringBefore(":") ?: return
        val port = when {
          uri != null && uri.port > 0 -> uri.port
          hostHeader?.contains(":") == true -> hostHeader.substringAfter(":").toIntOrNull() ?: 80
          else -> 80
        }
        val path = buildString {
          val rawPath = uri?.rawPath?.ifBlank { "/" } ?: if (target.startsWith("/")) target else "/"
          append(rawPath)
          if (!uri?.rawQuery.isNullOrBlank()) {
            append("?").append(uri!!.rawQuery)
          }
        }
        upstream = connectViaLocalSocks5(upstreamSocksPort, host, port)
        activeSockets.add(upstream)

        val rebuilt = StringBuilder()
        rebuilt.append("$method $path $version\r\n")
        for (i in 1 until lines.size) {
          val line = lines[i]
          if (line.isBlank()) continue
          if (line.startsWith("Proxy-Connection:", ignoreCase = true)) continue
          rebuilt.append(line).append("\r\n")
        }
        rebuilt.append("\r\n")
        upstream.getOutputStream().write(rebuilt.toString().toByteArray(Charsets.ISO_8859_1))
        upstream.getOutputStream().flush()
        client.soTimeout = 60_000
        upstream.soTimeout = 60_000
        pipeBidirectional(client, upstream)
      }
    } catch (_: Exception) {
    } finally {
      if (upstream != null) {
        activeSockets.remove(upstream)
        runCatching { upstream.close() }
      }
    }
  }

  private fun readHttpHeaderBlock(input: InputStream): ByteArray? {
    val buf = ByteArrayOutputStream(512)
    var state = 0
    while (buf.size() < 32 * 1024) {
      val b = input.read()
      if (b < 0) return null
      buf.write(b)
      state = when {
        state == 0 && b == '\r'.code -> 1
        state == 1 && b == '\n'.code -> 2
        state == 2 && b == '\r'.code -> 3
        state == 3 && b == '\n'.code -> return buf.toByteArray()
        b == '\r'.code -> 1
        else -> 0
      }
    }
    return null
  }

  private fun parseHostPort(authority: String, defaultPort: Int): Pair<String, Int>? {
    val clean = authority.trim()
    if (clean.isBlank()) return null
    val idx = clean.lastIndexOf(':')
    if (idx <= 0) return clean to defaultPort
    val host = clean.substring(0, idx).removePrefix("[").removeSuffix("]")
    val port = clean.substring(idx + 1).toIntOrNull() ?: defaultPort
    return host to port
  }

  private fun connectViaLocalSocks5(socksPort: Int, targetHost: String, targetPort: Int): Socket {
    val sock = Socket().apply {
      tcpNoDelay = true
      soTimeout = 15_000
      connect(InetSocketAddress("127.0.0.1", socksPort), 10_000)
    }
    try {
      val out = sock.getOutputStream()
      val inp = DataInputStream(sock.getInputStream())
      out.write(byteArrayOf(0x05, 0x01, 0x00))
      out.flush()
      val greet = ByteArray(2)
      inp.readFully(greet)
      if (greet[0] != 0x05.toByte() || greet[1] != 0x00.toByte()) {
        throw IOException("SOCKS5 greeting rejected")
      }
      val hostBytes = targetHost.toByteArray(Charsets.US_ASCII)
      if (hostBytes.isEmpty() || hostBytes.size > 255) throw IOException("Invalid host")
      val req = ByteArray(4 + 1 + hostBytes.size + 2)
      req[0] = 0x05
      req[1] = 0x01
      req[2] = 0x00
      req[3] = 0x03
      req[4] = hostBytes.size.toByte()
      System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
      req[5 + hostBytes.size] = ((targetPort ushr 8) and 0xFF).toByte()
      req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
      out.write(req)
      out.flush()
      val hdr = ByteArray(4)
      inp.readFully(hdr)
      if (hdr[1] != 0x00.toByte()) throw IOException("SOCKS5 CONNECT failed")
      when (hdr[3].toInt() and 0xFF) {
        0x01 -> inp.readFully(ByteArray(6))
        0x03 -> {
          val len = inp.readUnsignedByte()
          inp.readFully(ByteArray(len + 2))
        }
        0x04 -> inp.readFully(ByteArray(18))
      }
      return sock
    } catch (e: Exception) {
      runCatching { sock.close() }
      throw e
    }
  }

  private fun pipeBidirectional(a: Socket, b: Socket) {
    val t = Thread {
      runCatching { copyStream(a.getInputStream(), b.getOutputStream()) }
      runCatching { b.shutdownOutput() }
    }.apply { isDaemon = true; start() }
    runCatching { copyStream(b.getInputStream(), a.getOutputStream()) }
    runCatching { a.shutdownOutput() }
    runCatching { t.join(2_000) }
  }

  private fun copyStream(inp: InputStream, out: OutputStream) {
    val buf = ByteArray(16 * 1024)
    while (running.get()) {
      val n = try {
        inp.read(buf)
      } catch (_: EOFException) {
        -1
      } catch (_: IOException) {
        -1
      }
      if (n <= 0) break
      out.write(buf, 0, n)
      out.flush()
    }
  }
}
