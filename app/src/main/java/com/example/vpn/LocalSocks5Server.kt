package com.example.vpn

import java.io.Closeable
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketAddress
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

interface TunnelStream : Closeable {
  val input: InputStream
  val output: OutputStream
}

interface TunnelDialer {
  @Throws(IOException::class)
  fun openTcpStream(host: String, port: Int): TunnelStream
}

/**
 * Local RFC 1928 SOCKS5 server (no-auth) supporting TCP CONNECT and UDP ASSOCIATE.
 * DNS queries (UDP port 53) arriving via UDP ASSOCIATE are transparently converted to
 * RFC 1035 DNS-over-TCP frames and forwarded through the active [TunnelDialer], preventing
 * DNS leaks and allowing DNS resolution inside SSH / SlowDNS tunnels.
 */
class LocalSocks5Server(
  private val dialer: TunnelDialer,
  private val fallbackDnsServer: String = "1.1.1.1",
  private val onLog: (String, Boolean) -> Unit = { _, _ -> },
) : Closeable {

  private val running = AtomicBoolean(false)
  private var serverSocket: ServerSocket? = null
  private val executor: ExecutorService = Executors.newCachedThreadPool()
  private val activeSockets = ConcurrentHashMap.newKeySet<Closeable>()
  private data class CachedDnsEntry(val response: ByteArray, val expiresAtMs: Long)
  private val dnsCache = ConcurrentHashMap<String, CachedDnsEntry>()
  private val inFlightDns = ConcurrentHashMap<String, CompletableFuture<ByteArray?>>()
  private val logLock = Any()
  private var lastConnectFailLogAt = 0L
  private var suppressedConnectFails = 0

  val bytesIn = AtomicLong(0L)
  val bytesOut = AtomicLong(0L)

  var listenPort: Int = 0
    private set

  @Throws(IOException::class)
  fun start(preferredPort: Int = 0): Int {
    if (running.get()) return listenPort
    val ss = try {
      ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), preferredPort))
      }
    } catch (_: IOException) {
      ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0))
      }
    }
    serverSocket = ss
    listenPort = ss.localPort
    running.set(true)

    executor.execute {
      while (running.get() && !ss.isClosed) {
        try {
          val client = ss.accept()
          client.tcpNoDelay = true
          activeSockets.add(client)
          executor.execute { handleClient(client) }
        } catch (_: IOException) {
          if (!running.get()) break
        }
      }
    }
    return listenPort
  }

  private fun handleClient(client: Socket) {
    try {
      client.soTimeout = 30_000
      val input = DataInputStream(client.getInputStream())
      val output = client.getOutputStream()

      // 1. Greeting: VER | NMETHODS | METHODS...
      val ver = input.read()
      if (ver != 0x05) return
      val nMethods = input.read()
      if (nMethods <= 0) return
      val methods = ByteArray(nMethods)
      input.readFully(methods)

      // Reply NO AUTH (0x00) if offered, otherwise reject
      if (!methods.contains(0x00.toByte())) {
        output.write(byteArrayOf(0x05, 0xFF.toByte()))
        output.flush()
        return
      }
      output.write(byteArrayOf(0x05, 0x00))
      output.flush()

      // 2. Request: VER | CMD | RSV | ATYP | DST.ADDR | DST.PORT
      val reqVer = input.read()
      val cmd = input.read()
      input.read() // RSV
      val atyp = input.read()
      if (reqVer != 0x05 || cmd < 0 || atyp < 0) return

      val dstHost = when (atyp) {
        0x01 -> {
          val addr = ByteArray(4)
          input.readFully(addr)
          InetAddress.getByAddress(addr).hostAddress ?: "0.0.0.0"
        }
        0x03 -> {
          val len = input.read()
          if (len <= 0) return
          val domain = ByteArray(len)
          input.readFully(domain)
          String(domain, Charsets.US_ASCII)
        }
        0x04 -> {
          val addr = ByteArray(16)
          input.readFully(addr)
          InetAddress.getByAddress(addr).hostAddress ?: "::"
        }
        else -> {
          sendSocksReply(output, 0x08) // Address type not supported
          return
        }
      }
      val dstPort = input.readUnsignedShort()

      when (cmd) {
        0x01 -> handleTcpConnect(client, input, output, dstHost, dstPort)
        0x03 -> handleUdpAssociate(client, input, output)
        else -> sendSocksReply(output, 0x07) // Command not supported
      }
    } catch (_: Exception) {
    } finally {
      activeSockets.remove(client)
      runCatching { client.close() }
    }
  }

  private fun handleTcpConnect(
    client: Socket,
    clientIn: InputStream,
    clientOut: OutputStream,
    dstHost: String,
    dstPort: Int,
  ) {
    val upstream = try {
      dialer.openTcpStream(dstHost, dstPort)
    } catch (e: Exception) {
      runCatching { sendSocksReply(clientOut, 0x04) }
      logConnectFailure(dstHost, dstPort, e.message)
      return
    }
    activeSockets.add(upstream)
    client.soTimeout = 0

    try {
      sendSocksReply(clientOut, 0x00)
      val upIn = upstream.input
      val upOut = upstream.output

      val uploadFuture = executor.submit {
        pipeBytes(clientIn, upOut, bytesOut)
        runCatching { upOut.close() }
      }
      pipeBytes(upIn, clientOut, bytesIn)
      runCatching { clientOut.flush() }
      runCatching { uploadFuture.cancel(true) }
    } finally {
      activeSockets.remove(upstream)
      runCatching { upstream.close() }
    }
  }

  private fun handleUdpAssociate(
    client: Socket,
    clientIn: InputStream,
    clientOut: OutputStream,
  ) {
    val udpSocket = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
    activeSockets.add(udpSocket)
    client.soTimeout = 0

    try {
      val port = udpSocket.localPort
      val reply = byteArrayOf(
        0x05,
        0x00,
        0x00,
        0x01,
        127,
        0,
        0,
        1,
        ((port ushr 8) and 0xFF).toByte(),
        (port and 0xFF).toByte(),
      )
      clientOut.write(reply)
      clientOut.flush()

      val udpWorker = executor.submit {
        val rxBuf = ByteArray(65535)
        while (running.get() && !udpSocket.isClosed && !client.isClosed) {
          try {
            val packet = DatagramPacket(rxBuf, rxBuf.size)
            udpSocket.receive(packet)
            val data = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
            val replyAddr = packet.socketAddress
            executor.execute { handleSocksUdpPacket(udpSocket, replyAddr, data) }
          } catch (_: IOException) {
            break
          }
        }
      }

      // Hold control TCP connection open until client closes it
      val sink = ByteArray(64)
      while (running.get() && !client.isClosed) {
        val read = try {
          clientIn.read(sink)
        } catch (_: IOException) {
          -1
        }
        if (read < 0) break
      }
      udpWorker.cancel(true)
    } finally {
      activeSockets.remove(udpSocket)
      runCatching { udpSocket.close() }
    }
  }

  private fun handleSocksUdpPacket(
    udpSocket: DatagramSocket,
    clientAddr: SocketAddress,
    packet: ByteArray,
  ) {
    if (packet.size < 10) return
    val frag = packet[2].toInt() and 0xFF
    if (frag != 0) return // Drop fragmented SOCKS5 UDP datagrams

    val atyp = packet[3].toInt() and 0xFF
    var offset = 4
    val dstHost: String
    val addrHeaderEnd: Int
    when (atyp) {
      0x01 -> {
        if (packet.size < offset + 4 + 2) return
        val addrBytes = packet.copyOfRange(offset, offset + 4)
        dstHost = InetAddress.getByAddress(addrBytes).hostAddress ?: return
        offset += 4
      }
      0x03 -> {
        val len = packet[offset].toInt() and 0xFF
        offset++
        if (packet.size < offset + len + 2) return
        dstHost = String(packet, offset, len, Charsets.US_ASCII)
        offset += len
      }
      0x04 -> {
        if (packet.size < offset + 16 + 2) return
        val addrBytes = packet.copyOfRange(offset, offset + 16)
        dstHost = InetAddress.getByAddress(addrBytes).hostAddress ?: return
        offset += 16
      }
      else -> return
    }
    val dstPort = ((packet[offset].toInt() and 0xFF) shl 8) or (packet[offset + 1].toInt() and 0xFF)
    offset += 2
    addrHeaderEnd = offset
    if (offset >= packet.size) return
    val payload = packet.copyOfRange(offset, packet.size)

    // Tunnel DNS queries (port 53) via RFC 1035 DNS-over-TCP through the encrypted tunnel.
    // Non-53 UDP (e.g. QUIC port 443) is ignored so clients fall back immediately to TCP TLS.
    if (dstPort != 53) return

    bytesOut.addAndGet(payload.size.toLong())
    val cacheKey = extractDnsQuestionKey(payload)
    // Our TUN interface is IPv4-only and SlowDNS tunnels TCP TLS reliably; reply immediately
    // with empty NOERROR for AAAA (28), SVCB (64), and HTTPS (65) so YouTube/TikTok/Cronet
    // skip IPv6 & HTTP/3 QUIC discovery round-trips and use fast TCP TLS immediately.
    if (cacheKey != null && payload.size >= 12 &&
      (cacheKey.endsWith(":28:1") || cacheKey.endsWith(":64:1") || cacheKey.endsWith(":65:1"))
    ) {
      val emptyResp = buildEmptyNoErrorDnsReply(payload)
      val outPacket = ByteArray(addrHeaderEnd + emptyResp.size)
      System.arraycopy(packet, 0, outPacket, 0, addrHeaderEnd)
      outPacket[0] = 0
      outPacket[1] = 0
      outPacket[2] = 0
      System.arraycopy(emptyResp, 0, outPacket, addrHeaderEnd, emptyResp.size)
      runCatching { udpSocket.send(DatagramPacket(outPacket, outPacket.size, clientAddr)) }
      bytesIn.addAndGet(emptyResp.size.toLong())
      return
    }
    val nowMs = System.currentTimeMillis()
    if (cacheKey != null) {
      val cached = dnsCache[cacheKey]
      if (cached != null && cached.expiresAtMs > nowMs && cached.response.size >= 12) {
        val resp = cached.response.copyOf()
        resp[0] = payload[0]
        resp[1] = payload[1]
        val outPacket = ByteArray(addrHeaderEnd + resp.size)
        System.arraycopy(packet, 0, outPacket, 0, addrHeaderEnd)
        outPacket[0] = 0
        outPacket[1] = 0
        outPacket[2] = 0
        System.arraycopy(resp, 0, outPacket, addrHeaderEnd, resp.size)
        runCatching { udpSocket.send(DatagramPacket(outPacket, outPacket.size, clientAddr)) }
        bytesIn.addAndGet(resp.size.toLong())
        return
      }
    }

    val targetDns = if (dstHost.startsWith("10.") || dstHost == "127.0.0.1") {
      fallbackDnsServer
    } else {
      dstHost
    }

    var ownFuture: CompletableFuture<ByteArray?>? = null
    if (cacheKey != null) {
      val existing = inFlightDns[cacheKey]
      if (existing != null) {
        val sharedResp = runCatching { existing.get(12, TimeUnit.SECONDS) }.getOrNull()
        if (sharedResp != null && sharedResp.size >= 12) {
          val resp = sharedResp.copyOf()
          resp[0] = payload[0]
          resp[1] = payload[1]
          val outPacket = ByteArray(addrHeaderEnd + resp.size)
          System.arraycopy(packet, 0, outPacket, 0, addrHeaderEnd)
          outPacket[0] = 0
          outPacket[1] = 0
          outPacket[2] = 0
          System.arraycopy(resp, 0, outPacket, addrHeaderEnd, resp.size)
          runCatching { udpSocket.send(DatagramPacket(outPacket, outPacket.size, clientAddr)) }
          bytesIn.addAndGet(resp.size.toLong())
          return
        }
      } else {
        val created = CompletableFuture<ByteArray?>()
        if (inFlightDns.putIfAbsent(cacheKey, created) == null) {
          ownFuture = created
        }
      }
    }

    var stream: TunnelStream? = null
    var resolvedPayload: ByteArray? = null
    try {
      stream = dialer.openTcpStream(targetDns, 53)
      val out = stream.output
      val lenPrefix = byteArrayOf(
        ((payload.size ushr 8) and 0xFF).toByte(),
        (payload.size and 0xFF).toByte(),
      )
      out.write(lenPrefix)
      out.write(payload)
      out.flush()

      val dataIn = DataInputStream(stream.input)
      val respLen = dataIn.readUnsignedShort()
      if (respLen <= 0 || respLen > 65500) return
      val respPayload = ByteArray(respLen)
      dataIn.readFully(respPayload)
      resolvedPayload = respPayload
      bytesIn.addAndGet(respPayload.size.toLong())

      if (cacheKey != null && respPayload.size >= 12) {
        val flags = ((respPayload[2].toInt() and 0xFF) shl 8) or (respPayload[3].toInt() and 0xFF)
        val rcode = flags and 0x0F
        val anCount = ((respPayload[6].toInt() and 0xFF) shl 8) or (respPayload[7].toInt() and 0xFF)
        if ((rcode == 0 && anCount > 0) || rcode == 0 || rcode == 3) {
          if (dnsCache.size > 512) dnsCache.clear()
          val ttlMs = if (rcode == 0 && anCount > 0) 120_000L else 20_000L
          dnsCache[cacheKey] = CachedDnsEntry(respPayload.copyOf(), System.currentTimeMillis() + ttlMs)
        }
      }

      // Re-use original SOCKS5 UDP header (RSV + FRAG + ATYP + ADDR + PORT)
      val outPacket = ByteArray(addrHeaderEnd + respPayload.size)
      System.arraycopy(packet, 0, outPacket, 0, addrHeaderEnd)
      outPacket[0] = 0
      outPacket[1] = 0
      outPacket[2] = 0
      System.arraycopy(respPayload, 0, outPacket, addrHeaderEnd, respPayload.size)
      udpSocket.send(DatagramPacket(outPacket, outPacket.size, clientAddr))
    } catch (_: EOFException) {
    } catch (_: Exception) {
    } finally {
      if (cacheKey != null && ownFuture != null) {
        ownFuture.complete(resolvedPayload)
        inFlightDns.remove(cacheKey, ownFuture)
      }
      runCatching { stream?.close() }
    }
  }

  private fun extractDnsQuestionKey(dnsPayload: ByteArray): String? {
    if (dnsPayload.size < 17) return null
    val qdCount = ((dnsPayload[4].toInt() and 0xFF) shl 8) or (dnsPayload[5].toInt() and 0xFF)
    if (qdCount != 1) return null
    var pos = 12
    val name = StringBuilder()
    var hops = 0
    while (pos < dnsPayload.size && hops++ < 64) {
      val len = dnsPayload[pos].toInt() and 0xFF
      pos++
      if (len == 0) break
      if ((len and 0xC0) != 0 || pos + len > dnsPayload.size) return null
      if (name.isNotEmpty()) name.append('.')
      name.append(String(dnsPayload, pos, len, Charsets.US_ASCII).lowercase())
      pos += len
    }
    if (pos + 4 > dnsPayload.size) return null
    val qType = ((dnsPayload[pos].toInt() and 0xFF) shl 8) or (dnsPayload[pos + 1].toInt() and 0xFF)
    val qClass = ((dnsPayload[pos + 2].toInt() and 0xFF) shl 8) or (dnsPayload[pos + 3].toInt() and 0xFF)
    return "$name:$qType:$qClass"
  }

  private fun buildEmptyNoErrorDnsReply(query: ByteArray): ByteArray {
    var pos = 12
    var hops = 0
    while (pos < query.size && hops++ < 64) {
      val len = query[pos].toInt() and 0xFF
      pos++
      if (len == 0) break
      if ((len and 0xC0) != 0 || pos + len > query.size) {
        pos = query.size
        break
      }
      pos += len
    }
    val qEnd = if (pos + 4 <= query.size) pos + 4 else query.size
    val resp = query.copyOfRange(0, qEnd)
    if (resp.size >= 12) {
      resp[2] = 0x81.toByte() // QR=1, RD=1
      resp[3] = 0x80.toByte() // RA=1, RCODE=0
      resp[4] = 0; resp[5] = if (qEnd > 12) 1 else 0 // QDCOUNT
      resp[6] = 0; resp[7] = 0 // ANCOUNT
      resp[8] = 0; resp[9] = 0 // NSCOUNT
      resp[10] = 0; resp[11] = 0 // ARCOUNT
    }
    return resp
  }

  private fun pipeBytes(src: InputStream, dst: OutputStream, counter: AtomicLong) {
    val buffer = ByteArray(32768)
    try {
      while (running.get()) {
        val n = src.read(buffer)
        if (n < 0) break
        if (n > 0) {
          dst.write(buffer, 0, n)
          dst.flush()
          counter.addAndGet(n.toLong())
        }
      }
    } catch (_: Exception) {
    }
  }

  private fun logConnectFailure(dstHost: String, dstPort: Int, reason: String?) {
    // Once real tunnel bytes are flowing, background app socket retries/aborts shouldn't clutter Logs
    if (bytesIn.get() > 0L) return
    val now = System.currentTimeMillis()
    val emitMsg: String? = synchronized(logLock) {
      if (now - lastConnectFailLogAt >= 10_000L) {
        val extra = if (suppressedConnectFails > 0) " (+$suppressedConnectFails retried)" else ""
        suppressedConnectFails = 0
        lastConnectFailLogAt = now
        "[SOCKS5] Forward $dstHost:$dstPort: ${reason ?: "closed"}$extra"
      } else {
        suppressedConnectFails++
        null
      }
    }
    if (emitMsg != null) {
      onLog(emitMsg, true)
    }
  }

  private fun sendSocksReply(output: OutputStream, rep: Int) {
    output.write(byteArrayOf(0x05, rep.toByte(), 0x00, 0x01, 0, 0, 0, 0, 0, 0))
    output.flush()
  }

  override fun close() {
    if (!running.getAndSet(false)) return
    runCatching { serverSocket?.close() }
    serverSocket = null
    activeSockets.forEach { runCatching { it.close() } }
    activeSockets.clear()
    executor.shutdownNow()
  }
}
