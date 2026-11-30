package com.example.vpn

import android.net.VpnService
import com.southernstorm.noise.protocol.CipherState
import com.southernstorm.noise.protocol.HandshakeState
import java.io.ByteArrayOutputStream
import java.io.Closeable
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
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.min

/**
 * Wire-format encoders/decoders for the DNSTT (SlowDNS) protocol stack:
 * DNS TXT Base32 transport -> KCP ARQ -> Noise_NK_25519_ChaChaPoly_BLAKE2s -> smux v2.
 */
object DnsttWireCodec {
  private const val BASE32_ALPHABET = "abcdefghijklmnopqrstuvwxyz234567"
  val NOISE_PROLOGUE: ByteArray = "dnstt 2020-04-13".toByteArray(Charsets.US_ASCII)

  fun base32EncodeNoPad(data: ByteArray): String {
    if (data.isEmpty()) return ""
    val out = StringBuilder((data.size * 8 + 4) / 5)
    var buffer = 0
    var bitsLeft = 0
    for (b in data) {
      buffer = (buffer shl 8) or (b.toInt() and 0xFF)
      bitsLeft += 8
      while (bitsLeft >= 5) {
        val index = (buffer ushr (bitsLeft - 5)) and 0x1F
        out.append(BASE32_ALPHABET[index])
        bitsLeft -= 5
      }
    }
    if (bitsLeft > 0) {
      val index = (buffer shl (5 - bitsLeft)) and 0x1F
      out.append(BASE32_ALPHABET[index])
    }
    return out.toString()
  }

  fun decodeHexKey32(hex: String): ByteArray {
    val clean = hex.trim().replace(" ", "")
    require(clean.length == 64 && clean.matches(Regex("^[0-9a-fA-F]{64}$"))) {
      "SlowDNS public key must be 64 hex characters (32 bytes)"
    }
    return ByteArray(32) { idx ->
      clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
    }
  }

  /**
   * Computes max raw upstream payload capacity (excluding 8-byte ClientID and 4-byte padding)
   * such that the Base32-encoded QNAME + tunnelDomain fits safely inside the 255-octet DNS limit.
   */
  fun maxKcpMtuForDomain(tunnelDomain: String): Int {
    val domainLabels = tunnelDomain.trim().trimEnd('.').split(".").filter { it.isNotEmpty() }
    val domainWireLen = domainLabels.sumOf { 1 + it.length } + 1
    var bestRawBytes = 48
    for (raw in 32..200) {
      val b32Len = (raw * 8 + 4) / 5
      val numLabels = (b32Len + 62) / 63
      val qnameWireLen = b32Len + numLabels + domainWireLen
      if (qnameWireLen <= 253) {
        bestRawBytes = raw
      } else {
        break
      }
    }
    // Subtract: 8B ClientID + 1B padding header + 3B random padding + 1B chunk length
    return (bestRawBytes - 8 - 1 - 3 - 1).coerceIn(40, 180)
  }

  /**
   * Encodes upstream DNSTT query payload:
   * [8B ClientID][1B padding marker (0xe0 + padLen)][padLen random bytes][optional 1B len + data]
   */
  fun buildUpstreamFrame(
    clientId: ByteArray,
    kcpPacket: ByteArray?,
    random: SecureRandom,
  ): ByteArray {
    val padLen = if (kcpPacket == null || kcpPacket.isEmpty()) 8 else 3
    val padBytes = ByteArray(padLen)
    random.nextBytes(padBytes)

    val out = ByteArrayOutputStream(8 + 1 + padLen + (kcpPacket?.size ?: 0) + 4)
    out.write(clientId, 0, 8)
    out.write(0xE0 + padLen)
    out.write(padBytes)

    if (kcpPacket != null && kcpPacket.isNotEmpty()) {
      var offset = 0
      while (offset < kcpPacket.size) {
        val chunkLen = min(223, kcpPacket.size - offset)
        out.write(chunkLen)
        out.write(kcpPacket, offset, chunkLen)
        offset += chunkLen
      }
    }
    return out.toByteArray()
  }

  /**
   * Builds a DNS TXT query packet with EDNS0 (4096-byte UDP payload).
   */
  fun buildTxtDnsQuery(
    txId: Int,
    encodedPayload: ByteArray,
    tunnelDomain: String,
  ): ByteArray {
    val b32 = base32EncodeNoPad(encodedPayload)
    val labels = mutableListOf<String>()
    var i = 0
    while (i < b32.length) {
      val end = min(b32.length, i + 63)
      labels += b32.substring(i, end)
      i = end
    }
    tunnelDomain.trim().trimEnd('.').split(".").filter { it.isNotEmpty() }.forEach {
      labels += it
    }

    val out = ByteArrayOutputStream(512)
    // Header: ID, Flags (RD=1), QD=1, AN=0, NS=0, AR=1 (EDNS0)
    out.write((txId ushr 8) and 0xFF)
    out.write(txId and 0xFF)
    out.write(0x01)
    out.write(0x00)
    out.write(0x00); out.write(0x01)
    out.write(0x00); out.write(0x00)
    out.write(0x00); out.write(0x00)
    out.write(0x00); out.write(0x01)

    for (label in labels) {
      val ascii = label.toByteArray(Charsets.US_ASCII)
      out.write(ascii.size and 0xFF)
      out.write(ascii)
    }
    out.write(0x00) // Root label
    // QTYPE = 16 (TXT), QCLASS = 1 (IN)
    out.write(0x00); out.write(16)
    out.write(0x00); out.write(1)

    // EDNS0 OPT RR: NAME=0, TYPE=41, UDP payload=4096, extRCODE/ver=0, RDLEN=0
    out.write(0x00)
    out.write(0x00); out.write(41)
    out.write(0x10); out.write(0x00)
    out.write(0x00); out.write(0x00); out.write(0x00); out.write(0x00)
    out.write(0x00); out.write(0x00)
    return out.toByteArray()
  }

  /**
   * Parses TXT answer records from a DNS response packet, returning (rcode, listOfKcpPackets).
   */
  fun parseDnsTxtResponse(packet: ByteArray, length: Int, expectedTxId: Int = -1): Pair<Int, List<ByteArray>> {
    if (length < 12) return -1 to emptyList()
    val txId = ((packet[0].toInt() and 0xFF) shl 8) or (packet[1].toInt() and 0xFF)
    if (expectedTxId >= 0 && txId != (expectedTxId and 0xFFFF)) return -1 to emptyList()

    val flags = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
    val isResponse = (flags and 0x8000) != 0
    if (!isResponse) return -1 to emptyList()
    val rcode = flags and 0x0F
    if (rcode != 0) return rcode to emptyList()

    val qdCount = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)
    val anCount = ((packet[6].toInt() and 0xFF) shl 8) or (packet[7].toInt() and 0xFF)
    var pos = 12

    // Skip Questions
    repeat(qdCount) {
      pos = skipDnsName(packet, length, pos)
      if (pos < 0 || pos + 4 > length) return 0 to emptyList()
      pos += 4 // QTYPE + QCLASS
    }

    val kcpPackets = mutableListOf<ByteArray>()
    repeat(anCount) {
      pos = skipDnsName(packet, length, pos)
      if (pos < 0 || pos + 10 > length) return 0 to kcpPackets
      val type = ((packet[pos].toInt() and 0xFF) shl 8) or (packet[pos + 1].toInt() and 0xFF)
      val rdLen = ((packet[pos + 8].toInt() and 0xFF) shl 8) or (packet[pos + 9].toInt() and 0xFF)
      pos += 10
      if (pos + rdLen > length) return 0 to kcpPackets

      if (type == 16 && rdLen > 0) { // TXT
        val txtStream = ByteArrayOutputStream(rdLen)
        var rPos = pos
        val rEnd = pos + rdLen
        while (rPos < rEnd) {
          val strLen = packet[rPos].toInt() and 0xFF
          rPos++
          val avail = min(strLen, rEnd - rPos)
          if (avail > 0) {
            txtStream.write(packet, rPos, avail)
            rPos += avail
          }
        }
        val combined = txtStream.toByteArray()
        var pOff = 0
        while (pOff + 2 <= combined.size) {
          val pktLen = ((combined[pOff].toInt() and 0xFF) shl 8) or (combined[pOff + 1].toInt() and 0xFF)
          pOff += 2
          if (pktLen == 0) continue
          if (pOff + pktLen > combined.size) break
          kcpPackets += combined.copyOfRange(pOff, pOff + pktLen)
          pOff += pktLen
        }
      }
      pos += rdLen
    }
    return 0 to kcpPackets
  }

  private fun skipDnsName(buf: ByteArray, limit: Int, start: Int): Int {
    var pos = start
    var hops = 0
    while (pos < limit && hops++ < 64) {
      val len = buf[pos].toInt() and 0xFF
      if (len == 0) return pos + 1
      if ((len and 0xC0) == 0xC0) {
        return if (pos + 2 <= limit) pos + 2 else -1
      }
      pos += 1 + len
    }
    return -1
  }
}

data class KcpSegment(
  val conv: Int,
  val cmd: Int,
  val frg: Int,
  val wnd: Int,
  val ts: Int,
  val sn: Int,
  val una: Int,
  val data: ByteArray,
) {
  fun encode(): ByteArray {
    val bb = ByteBuffer.allocate(24 + data.size).order(ByteOrder.LITTLE_ENDIAN)
    bb.putInt(conv)
    bb.put(cmd.toByte())
    bb.put(frg.toByte())
    bb.putShort(wnd.toShort())
    bb.putInt(ts)
    bb.putInt(sn)
    bb.putInt(una)
    bb.putInt(data.size)
    if (data.isNotEmpty()) bb.put(data)
    return bb.array()
  }

  companion object {
    const val CMD_PUSH = 81
    const val CMD_ACK = 82
    const val CMD_WASK = 83
    const val CMD_WINS = 84

    fun decodeAll(raw: ByteArray): List<KcpSegment> {
      val list = mutableListOf<KcpSegment>()
      var offset = 0
      while (offset + 24 <= raw.size) {
        val bb = ByteBuffer.wrap(raw, offset, raw.size - offset).order(ByteOrder.LITTLE_ENDIAN)
        val conv = bb.int
        val cmd = bb.get().toInt() and 0xFF
        val frg = bb.get().toInt() and 0xFF
        val wnd = bb.short.toInt() and 0xFFFF
        val ts = bb.int
        val sn = bb.int
        val una = bb.int
        val len = bb.int
        offset += 24
        if (len < 0 || offset + len > raw.size) break
        val payload = if (len > 0) raw.copyOfRange(offset, offset + len) else ByteArray(0)
        offset += len
        list += KcpSegment(conv, cmd, frg, wnd, ts, sn, una, payload)
      }
      return list
    }
  }
}

/**
 * Pure-Kotlin DNSTT SlowDNS client implementing:
 * - UDP DNS TXT Base32 transport (EDNS0, adaptive continuous polling)
 * - KCP reliable ARQ stream
 * - Noise_NK_25519_ChaChaPoly_BLAKE2s authentication & AEAD encryption
 * - smux v2 stream multiplexing
 *
 * Exposes a local TCP listener on `127.0.0.1:<localPort>` whose connections map to
 * smux streams on the remote dnstt-server (forwarding straight into the remote SSH daemon).
 */
class DnsttSlowDnsClient(
  private val resolverHostPort: String,
  private val tunnelDomain: String,
  private val publicKeyHex: String,
  private val vpnService: VpnService?,
  private val onLog: (String, Boolean) -> Unit = { _, _ -> },
) : Closeable {

  private val random = SecureRandom()
  private val clientId = ByteArray(8).also { random.nextBytes(it) }
  internal val convId = (random.nextInt() or 1)
  private val mtu = DnsttWireCodec.maxKcpMtuForDomain(tunnelDomain)
  private val mss = (mtu - 24).coerceAtLeast(16)

  private val resolverHost = resolverHostPort.trim().substringBefore(":").ifBlank { "1.1.1.1" }
  private val resolverPort = resolverHostPort.trim().substringAfter(":", "53").toIntOrNull()?.coerceIn(1, 65535) ?: 53

  private val running = AtomicBoolean(false)
  private var udpSocket: DatagramSocket? = null
  private var localServerSocket: ServerSocket? = null

  var localTcpPort: Int = 0
    private set

  // KCP state
  private val kcpLock = ReentrantLock()
  private val kcpCond = kcpLock.newCondition()
  private var sndNxt = 0
  private var rcvNxt = 0
  private var remoteWnd = 64
  private var pendingWins = false
  private var srttMs = 250L
  private var rttVarMs = 80L
  private var rxRtoMs = 350L
  private val sndQueue = ArrayDeque<ByteArray>()
  private data class InFlightSeg(
    val seg: KcpSegment,
    var resendAt: Long,
    var rto: Long,
    var xmit: Int = 1,
    var fastack: Int = 0,
  )
  private val sndBuf = LinkedHashMap<Int, InFlightSeg>()
  private val rcvOutOfOrder = HashMap<Int, KcpSegment>()
  private val outOfOrderAcks = LinkedHashMap<Int, Int>() // sn -> ts for out-of-order segments >= rcvNxt
  private var latestInOrderSn = 0
  private var latestInOrderTs = 0
  private var hasPendingInOrderAck = false
  private var forceAckSoon = false
  private var lastAckSentAt = 0L
  private val kcpRecvStream = LinkedBlockingQueue<ByteArray>()
  private val txIdCounter = AtomicInteger(1 + random.nextInt(64999))

  // Noise transport cipher states (set after NK handshake succeeds)
  private val noiseSendLock = Any()
  private val noiseRecvLock = Any()
  private var sendCipher: CipherState? = null
  private var recvCipher: CipherState? = null
  private val kcpAccumBuf = ByteArrayOutputStream()

  // smux v2 streams (client initiates odd stream IDs: 1, 3, 5...)
  private val nextStreamId = AtomicInteger(1)
  private val smuxStreams = ConcurrentHashMap<Int, LocalBridgeStream>()

  private val threads = mutableListOf<Thread>()
  private val udpSentCount = AtomicInteger(0)
  private val udpRxCount = AtomicInteger(0)
  private val kcpRxCount = AtomicInteger(0)
  @Volatile
  private var lastDnsRcode = 0

  fun diagnosticsSummary(): String {
    val (qSize, bufSize) = kcpLock.withLock { sndQueue.size to sndBuf.size }
    return "tx=${udpSentCount.get()} rx=${udpRxCount.get()} kcpRx=${kcpRxCount.get()} rcode=$lastDnsRcode rtt=${srttMs}ms rto=${rxRtoMs}ms q=$qSize buf=$bufSize"
  }

  fun currentRttMs(): Int = srttMs.toInt().coerceAtLeast(1)

  fun hasQueueBacklog(): Boolean = kcpLock.withLock { sndQueue.size > 8 || sndBuf.size > 24 }

  @Throws(IOException::class)
  fun startAndHandshake(timeoutMs: Long = 14_000L): Int {
    val serverPubKey = DnsttWireCodec.decodeHexKey32(publicKeyHex)
    val resolverAddr = InetAddress.getByName(resolverHost)

    val udp = DatagramSocket().apply {
      vpnService?.protect(this)
      soTimeout = 1500
    }
    udpSocket = udp

    val ss = ServerSocket().apply {
      reuseAddress = true
      bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0))
    }
    localServerSocket = ss
    localTcpPort = ss.localPort
    running.set(true)

    onLog("[DNSTT] MTU=$mtu MSS=$mss -> $resolverHost:$resolverPort ($tunnelDomain)", false)

    // Launch full-duplex async DNS UDP receiver + KCP sender/poller
    val dnsRecvThread = Thread({ runDnsRecvLoop(udp) }, "dnstt-dns-rx").apply {
      isDaemon = true
      start()
    }
    threads += dnsRecvThread

    val dnsSendThread = Thread({ runDnsSendLoop(udp, resolverAddr, resolverPort) }, "dnstt-kcp-tx").apply {
      isDaemon = true
      start()
    }
    threads += dnsSendThread

    // Execute Noise NK handshake over KCP stream
    try {
      performNoiseHandshake(serverPubKey, timeoutMs)
    } catch (e: Exception) {
      close()
      throw IOException("DNSTT Noise handshake failed: ${e.message}", e)
    }

    onLog("[DNSTT] Noise_NK_25519_ChaChaPoly_BLAKE2s verified", false)

    // Launch Noise->smux receiver
    val smuxRecvThread = Thread({ runNoiseToSmuxLoop() }, "dnstt-smux-rx").apply {
      isDaemon = true
      start()
    }
    threads += smuxRecvThread

    // Launch local TCP acceptor -> smux stream opener
    val acceptThread = Thread({ runLocalTcpAcceptor(ss) }, "dnstt-tcp-accept").apply {
      isDaemon = true
      start()
    }
    threads += acceptThread

    return localTcpPort
  }

  private fun performNoiseHandshake(serverPubKey: ByteArray, timeoutMs: Long) {
    val deadline = System.currentTimeMillis() + timeoutMs
    val hs = HandshakeState("Noise_NK_25519_ChaChaPoly_BLAKE2s", HandshakeState.INITIATOR)
    hs.setPrologue(DnsttWireCodec.NOISE_PROLOGUE, 0, DnsttWireCodec.NOISE_PROLOGUE.size)
    hs.remotePublicKey.setPublicKey(serverPubKey, 0)
    hs.start()

    val msg1Buf = ByteArray(256)
    val msg1Len = hs.writeMessage(msg1Buf, 0, ByteArray(0), 0, 0)
    writeLengthPrefixedToKcp(msg1Buf.copyOfRange(0, msg1Len))

    val msg2 = readLengthPrefixedFromKcp(deadline)
    val outBuf = ByteArray(msg2.size)
    hs.readMessage(msg2, 0, msg2.size, outBuf, 0)

    val pair = hs.split()
    sendCipher = pair.sender
    recvCipher = pair.receiver
    hs.destroy()
  }

  private fun writeLengthPrefixedToKcp(payload: ByteArray) {
    val framed = ByteArray(2 + payload.size)
    framed[0] = ((payload.size ushr 8) and 0xFF).toByte()
    framed[1] = (payload.size and 0xFF).toByte()
    System.arraycopy(payload, 0, framed, 2, payload.size)
    enqueueKcpBytes(framed)
  }

  internal fun enqueueKcpBytes(data: ByteArray) {
    kcpLock.withLock {
      var off = 0
      while (off < data.size) {
        val take = min(mss, data.size - off)
        sndQueue.addLast(data.copyOfRange(off, off + take))
        off += take
      }
      kcpCond.signalAll()
    }
  }

  private fun readExactFromKcp(numBytes: Int, deadlineMs: Long = Long.MAX_VALUE): ByteArray {
    while (running.get()) {
      synchronized(kcpAccumBuf) {
        val current = kcpAccumBuf.toByteArray()
        if (current.size >= numBytes) {
          val result = current.copyOfRange(0, numBytes)
          kcpAccumBuf.reset()
          if (current.size > numBytes) {
            kcpAccumBuf.write(current, numBytes, current.size - numBytes)
          }
          return result
        }
      }
      val waitLeft = if (deadlineMs == Long.MAX_VALUE) 200L else (deadlineMs - System.currentTimeMillis()).coerceAtMost(200L)
      if (waitLeft <= 0) throw IOException("Timed out waiting for DNSTT server response")
      val chunk = kcpRecvStream.poll(waitLeft, TimeUnit.MILLISECONDS)
      if (chunk != null && chunk.isNotEmpty()) {
        synchronized(kcpAccumBuf) {
          kcpAccumBuf.write(chunk)
        }
      }
    }
    throw EOFException("DNSTT tunnel closed")
  }

  private fun readLengthPrefixedFromKcp(deadlineMs: Long = Long.MAX_VALUE): ByteArray {
    val lenBytes = readExactFromKcp(2, deadlineMs)
    val len = ((lenBytes[0].toInt() and 0xFF) shl 8) or (lenBytes[1].toInt() and 0xFF)
    if (len <= 0 || len > 65535) throw IOException("Invalid DNSTT frame length: $len")
    return readExactFromKcp(len, deadlineMs)
  }

  @Volatile
  private var lastDataReceivedAt = System.currentTimeMillis()
  @Volatile
  private var consecutivePollMisses = 0
  @Volatile
  private var dataInFlightLimit = 32
  @Volatile
  private var pollInFlightLimit = 28
  private var aimdSuccessStreak = 0
  private val inFlightLock = Any()
  private val inFlightTxIds = LinkedHashMap<Int, Long>() // txId -> deadlineMs

  private fun pruneExpiredInFlight(now: Long) {
    val iter = inFlightTxIds.entries.iterator()
    while (iter.hasNext()) {
      if (iter.next().value <= now) {
        iter.remove()
      }
    }
  }

  private fun activeInFlightCount(now: Long): Int = synchronized(inFlightLock) {
    pruneExpiredInFlight(now)
    inFlightTxIds.size
  }

  private fun recordQuerySent(txId: Int, now: Long) = synchronized(inFlightLock) {
    pruneExpiredInFlight(now)
    val expiry = (srttMs * 2L + 350L).coerceIn(650L, 1600L)
    inFlightTxIds[txId] = now + expiry
  }

  private fun recordQueryCompleted(txId: Int) = synchronized(inFlightLock) {
    if (txId >= 0) {
      inFlightTxIds.remove(txId)
    } else if (inFlightTxIds.isNotEmpty()) {
      val firstKey = inFlightTxIds.keys.first()
      inFlightTxIds.remove(firstKey)
    }
  }

  private fun runDnsRecvLoop(udp: DatagramSocket) {
    val rxBuf = ByteArray(4096)
    var rcodeErrorCount = 0
    while (running.get() && !udp.isClosed) {
      try {
        val rxPacket = DatagramPacket(rxBuf, rxBuf.size)
        udp.receive(rxPacket)
        udpRxCount.incrementAndGet()
        val rxTxId = if (rxPacket.length >= 2) {
          ((rxPacket.data[0].toInt() and 0xFF) shl 8) or (rxPacket.data[1].toInt() and 0xFF)
        } else {
          -1
        }
        recordQueryCompleted(rxTxId)
        val (rcode, rawKcpPackets) = DnsttWireCodec.parseDnsTxtResponse(rxPacket.data, rxPacket.length, expectedTxId = -1)
        if (rcode >= 0) lastDnsRcode = rcode
        if (rcode > 0) {
          rcodeErrorCount++
          aimdSuccessStreak = 0
          dataInFlightLimit = (dataInFlightLimit * 2 / 3).coerceAtLeast(12)
          pollInFlightLimit = (pollInFlightLimit * 2 / 3).coerceAtLeast(10)
          if (rcodeErrorCount >= 3) {
            onLog("[DNSTT] Resolver returned DNS RCODE=$rcode for $tunnelDomain (${diagnosticsSummary()})", true)
            rcodeErrorCount = 0
          }
        } else if (rcode == 0) {
          rcodeErrorCount = 0
        }
        if (rawKcpPackets.isNotEmpty()) {
          kcpRxCount.addAndGet(rawKcpPackets.size)
          lastDataReceivedAt = System.currentTimeMillis()
          consecutivePollMisses = 0
          if (rcode == 0) {
            aimdSuccessStreak++
            if (aimdSuccessStreak >= 3) {
              aimdSuccessStreak = 0
              dataInFlightLimit = (dataInFlightLimit + 2).coerceAtMost(56)
              pollInFlightLimit = (pollInFlightLimit + 2).coerceAtMost(52)
            }
          }
          rawKcpPackets.forEach { raw -> processIncomingKcp(raw) }
        } else {
          consecutivePollMisses++
          kcpLock.withLock { kcpCond.signalAll() }
        }
      } catch (_: java.net.SocketTimeoutException) {
        // Normal idle socket read timeout; keep existing AIMD limits & let pruneExpiredInFlight expire stale entries
        if (!running.get() || udp.isClosed) break
        kcpLock.withLock { kcpCond.signalAll() }
      } catch (_: IOException) {
        if (!running.get() || udp.isClosed) break
        consecutivePollMisses++
        aimdSuccessStreak = 0
        if (consecutivePollMisses >= 8) {
          pollInFlightLimit = (pollInFlightLimit - 2).coerceAtLeast(12)
        }
        kcpLock.withLock { kcpCond.signalAll() }
      }
    }
  }

  private fun runDnsSendLoop(udp: DatagramSocket, resolverAddr: InetAddress, resolverPort: Int) {
    var lastPollAt = 0L
    var lastDataSentAt = 0L

    while (running.get() && !udp.isClosed) {
      val now = System.currentTimeMillis()
      val kcpToSend: ByteArray? = buildNextKcpPacket(now)
      val activeInFlight = activeInFlightCount(now)
      val hasPendingSnd = kcpLock.withLock { sndBuf.isNotEmpty() || sndQueue.isNotEmpty() }
      val sinceLastData = now - lastDataReceivedAt
      val activeDataFlow = sinceLastData < 2500L || hasPendingSnd
      val warmFlow = sinceLastData < 8000L

      val pollIntervalMs = when {
        kcpToSend != null -> 0L
        activeDataFlow && consecutivePollMisses < 10 -> 2L
        warmFlow && consecutivePollMisses < 24 -> 10L
        consecutivePollMisses < 40 && activeInFlight < 8 -> 55L
        else -> 180L
      }

      val activePollCap = when {
        activeDataFlow && consecutivePollMisses < 12 -> pollInFlightLimit
        (activeDataFlow || warmFlow) && consecutivePollMisses < 24 -> maxOf(18, pollInFlightLimit / 2)
        consecutivePollMisses < 40 -> 8
        else -> 3
      }
      val canSendData = kcpToSend != null && activeInFlight < dataInFlightLimit
      val canSendPoll = kcpToSend == null && now - lastPollAt >= pollIntervalMs && activeInFlight < activePollCap

      if (canSendData || canSendPoll) {
        if (canSendData && activeInFlight >= dataInFlightLimit / 2 && now - lastDataSentAt < 1L) {
          try {
            Thread.sleep(1L)
          } catch (_: InterruptedException) {
            break
          }
        }
        val sendNow = System.currentTimeMillis()
        lastPollAt = sendNow
        if (canSendData) lastDataSentAt = sendNow
        val txId = txIdCounter.incrementAndGet() and 0xFFFF
        val upstreamFrame = DnsttWireCodec.buildUpstreamFrame(clientId, kcpToSend, random)
        val dnsQuery = DnsttWireCodec.buildTxtDnsQuery(txId, upstreamFrame, tunnelDomain)
        try {
          recordQuerySent(txId, sendNow)
          udpSentCount.incrementAndGet()
          udp.send(DatagramPacket(dnsQuery, dnsQuery.size, resolverAddr, resolverPort))
        } catch (_: IOException) {
          recordQueryCompleted(txId)
          if (!running.get() || udp.isClosed) break
        }
      } else {
        val waitMs = when {
          kcpToSend != null -> 1L
          activeDataFlow -> (pollIntervalMs - (now - lastPollAt)).coerceIn(1L, 2L)
          warmFlow -> (pollIntervalMs - (now - lastPollAt)).coerceIn(2L, 8L)
          else -> 12L
        }
        kcpLock.withLock {
          try {
            kcpCond.await(waitMs, TimeUnit.MILLISECONDS)
          } catch (_: InterruptedException) {
            break
          }
        }
      }
    }
  }

  internal fun buildNextKcpPacket(now: Long): ByteArray? {
    kcpLock.withLock {
      val out = ByteArrayOutputStream(mtu)
      val effectiveWnd = min(remoteWnd.coerceIn(48, 256), 160)

      val hasUrgentRetransmit = sndBuf.values.any { now >= it.resendAt || it.fastack >= 3 }
      val hasQueuedPush = sndQueue.isNotEmpty() && sndBuf.size < effectiveWnd
      val hasUpstreamData = hasUrgentRetransmit || hasQueuedPush

      // 1. Always flush out-of-order SACKs first so server fast-retransmits dropped gaps
      if (outOfOrderAcks.isNotEmpty()) {
        val acksCopy = outOfOrderAcks.entries.map { it.key to it.value }
        outOfOrderAcks.clear()
        for (idx in acksCopy.indices) {
          val (sn, ts) = acksCopy[idx]
          val seg = KcpSegment(convId, KcpSegment.CMD_ACK, 0, 256, ts, sn, rcvNxt, ByteArray(0)).encode()
          if (out.size() + seg.size <= mtu) {
            out.write(seg)
          } else {
            for (rem in idx until acksCopy.size) {
              outOfOrderAcks[acksCopy[rem].first] = acksCopy[rem].second
            }
            break
          }
        }
      }

      // 2. Emit standalone in-order CMD_ACK only when upstream queue is idle, a duplicate arrived,
      //    or >= 160ms elapsed since last ACK so CMD_PUSH is never starved (CMD_PUSH carries una = rcvNxt).
      val needInOrderAck = hasPendingInOrderAck && (!hasUpstreamData || forceAckSoon || (now - lastAckSentAt >= 160L))
      if (needInOrderAck && out.size() + 24 <= mtu) {
        out.write(KcpSegment(convId, KcpSegment.CMD_ACK, 0, 256, latestInOrderTs, latestInOrderSn, rcvNxt, ByteArray(0)).encode())
        hasPendingInOrderAck = false
        forceAckSoon = false
        lastAckSentAt = now
      }

      // 3. Respond to window probe if requested
      if (pendingWins && out.size() + 24 <= mtu) {
        out.write(KcpSegment(convId, KcpSegment.CMD_WINS, 0, 256, (now and 0xFFFFFFFFL).toInt(), 0, rcvNxt, ByteArray(0)).encode())
        pendingWins = false
      }

      // 4. Retransmit timed-out OR fast-acked (fastack >= 3) in-flight PUSH segments FIRST
      for (entry in sndBuf.values) {
        val needRto = now >= entry.resendAt
        val needFast = entry.fastack >= 3
        if (needRto || needFast) {
          val updated = entry.seg.copy(ts = (now and 0xFFFFFFFFL).toInt(), una = rcvNxt).encode()
          if (out.size() + updated.size <= mtu || out.size() == 0) {
            out.write(updated)
            entry.fastack = 0
            entry.xmit++
            if (needRto) {
              entry.rto = (entry.rto * 3L / 2L).coerceAtMost(1200L)
            }
            entry.resendAt = now + entry.rto
            if (out.size() >= mtu - 24) break
          }
        }
      }

      // 5. Move queued writes into in-flight sndBuf respecting expanded remote window
      while (sndQueue.isNotEmpty() && sndBuf.size < effectiveWnd) {
        val chunk = sndQueue.first()
        if (out.size() + 24 + chunk.size > mtu && out.size() > 0) break
        sndQueue.removeFirst()
        val sn = sndNxt++
        val seg = KcpSegment(convId, KcpSegment.CMD_PUSH, 0, 256, (now and 0xFFFFFFFFL).toInt(), sn, rcvNxt, chunk)
        val initialRto = rxRtoMs.coerceIn(220L, 1100L)
        sndBuf[sn] = InFlightSeg(seg, now + initialRto, initialRto)
        val encoded = seg.encode()
        if (out.size() + encoded.size <= mtu || out.size() == 0) {
          out.write(encoded)
        }
        // Cumulative una = rcvNxt in CMD_PUSH clears all in-order receive state on the server
        hasPendingInOrderAck = false
      }

      return if (out.size() > 0) out.toByteArray() else null
    }
  }

  private fun updateRttSample(nowTs: Int, echoedTs: Int) {
    val rtt = (nowTs - echoedTs).toLong()
    if (rtt in 10L..10_000L) {
      val delta = kotlin.math.abs(rtt - srttMs)
      rttVarMs = (3L * rttVarMs + delta) / 4L
      srttMs = (7L * srttMs + rtt) / 8L
      rxRtoMs = (srttMs + maxOf(80L, 2L * rttVarMs)).coerceIn(220L, 1100L)
    }
  }

  internal fun processIncomingKcp(raw: ByteArray) {
    val segments = KcpSegment.decodeAll(raw)
    if (segments.isEmpty()) return
    val nowTs = (System.currentTimeMillis() and 0xFFFFFFFFL).toInt()
    kcpLock.withLock {
      var hasMaxAck = false
      var maxAckSn = 0
      for (seg in segments) {
        if (seg.conv != convId) continue
        if (seg.wnd > 0) {
          remoteWnd = seg.wnd
        }
        // Remove all segments already acknowledged via UNA
        val iter = sndBuf.entries.iterator()
        while (iter.hasNext()) {
          val entry = iter.next()
          if (seqBefore(entry.key, seg.una)) {
            iter.remove()
          }
        }
        when (seg.cmd) {
          KcpSegment.CMD_ACK -> {
            val acked = sndBuf.remove(seg.sn)
            if (acked != null && acked.xmit == 1) {
              updateRttSample(nowTs, seg.ts)
            }
            if (!hasMaxAck || seqBefore(maxAckSn, seg.sn)) {
              maxAckSn = seg.sn
              hasMaxAck = true
            }
          }
          KcpSegment.CMD_PUSH -> {
            if (seg.sn == rcvNxt) {
              if (seg.data.isNotEmpty()) kcpRecvStream.offer(seg.data)
              latestInOrderSn = seg.sn
              latestInOrderTs = seg.ts
              hasPendingInOrderAck = true
              rcvNxt++
              while (true) {
                val buffered = rcvOutOfOrder.remove(rcvNxt) ?: break
                if (buffered.data.isNotEmpty()) kcpRecvStream.offer(buffered.data)
                latestInOrderSn = buffered.sn
                latestInOrderTs = buffered.ts
                hasPendingInOrderAck = true
                rcvNxt++
              }
              val ackIter = outOfOrderAcks.entries.iterator()
              while (ackIter.hasNext()) {
                if (seqBefore(ackIter.next().key, rcvNxt)) ackIter.remove()
              }
            } else if (!seqBefore(seg.sn, rcvNxt)) {
              rcvOutOfOrder.putIfAbsent(seg.sn, seg)
              outOfOrderAcks[seg.sn] = seg.ts
            } else {
              // Server retransmitted an already-received segment; prompt ACK/UNA refresh
              latestInOrderSn = seg.sn
              latestInOrderTs = seg.ts
              hasPendingInOrderAck = true
              forceAckSoon = true
            }
          }
          KcpSegment.CMD_WASK -> {
            pendingWins = true
          }
        }
      }
      if (hasMaxAck) {
        for (entry in sndBuf.values) {
          if (seqBefore(entry.seg.sn, maxAckSn)) {
            entry.fastack++
          }
        }
      }
      kcpCond.signalAll()
    }
  }

  private fun seqBefore(a: Int, b: Int): Boolean = (a - b) < 0

  private fun sendNoiseMessage(plain: ByteArray) {
    val cipher = sendCipher ?: return
    val maxPlainChunk = 8192
    var off = 0
    while (off < plain.size) {
      val len = min(maxPlainChunk, plain.size - off)
      val outBuf = ByteArray(len + cipher.macLength)
      synchronized(noiseSendLock) {
        val ctLen = cipher.encryptWithAd(null, plain, off, outBuf, 0, len)
        writeLengthPrefixedToKcp(outBuf.copyOfRange(0, ctLen))
      }
      off += len
    }
  }

  private fun runNoiseToSmuxLoop() {
    val smuxAccum = ByteArrayOutputStream()
    try {
      while (running.get()) {
        val ct = readLengthPrefixedFromKcp()
        val cipher = recvCipher ?: break
        val ptBuf = ByteArray(ct.size)
        val ptLen = synchronized(noiseRecvLock) {
          cipher.decryptWithAd(null, ct, 0, ptBuf, 0, ct.size)
        }
        if (ptLen > 0) {
          smuxAccum.write(ptBuf, 0, ptLen)
          drainSmuxFrames(smuxAccum)
        }
      }
    } catch (_: Exception) {
      if (running.get()) {
        onLog("[DNSTT] Session ended", false)
      }
    }
  }

  private fun drainSmuxFrames(accum: ByteArrayOutputStream) {
    var bytes = accum.toByteArray()
    var pos = 0
    while (pos + 8 <= bytes.size) {
      val bb = ByteBuffer.wrap(bytes, pos, 8).order(ByteOrder.LITTLE_ENDIAN)
      val version = bb.get().toInt() and 0xFF
      val cmd = bb.get().toInt() and 0xFF
      val length = bb.short.toInt() and 0xFFFF
      val sid = bb.int
      if (version != 2) {
        pos += 8
        continue
      }
      if (pos + 8 + length > bytes.size) break
      val payload = if (length > 0) bytes.copyOfRange(pos + 8, pos + 8 + length) else ByteArray(0)
      pos += 8 + length

      val stream = smuxStreams[sid]
      when (cmd) {
        SMUX_CMD_PSH -> stream?.deliverFromRemote(payload)
        SMUX_CMD_FIN -> {
          stream?.closeFromRemote()
          smuxStreams.remove(sid)
        }
        SMUX_CMD_UPD -> { /* Server updated our write window */ }
        SMUX_CMD_NOP -> { /* Keepalive */ }
      }
    }
    if (pos > 0) {
      accum.reset()
      if (pos < bytes.size) {
        accum.write(bytes, pos, bytes.size - pos)
      }
    }
  }

  private fun sendSmuxFrame(cmd: Int, sid: Int, payload: ByteArray = ByteArray(0)) {
    val frame = ByteArray(8 + payload.size)
    val bb = ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN)
    bb.put(2.toByte()) // smux v2
    bb.put(cmd.toByte())
    bb.putShort(payload.size.toShort())
    bb.putInt(sid)
    if (payload.isNotEmpty()) {
      System.arraycopy(payload, 0, frame, 8, payload.size)
    }
    sendNoiseMessage(frame)
  }

  private fun sendSmuxUpd(sid: Int, consumed: Int, window: Int) {
    val payload = ByteArray(8)
    ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN).apply {
      putInt(consumed)
      putInt(window)
    }
    sendSmuxFrame(SMUX_CMD_UPD, sid, payload)
  }

  private fun runLocalTcpAcceptor(ss: ServerSocket) {
    while (running.get() && !ss.isClosed) {
      try {
        val sock = ss.accept()
        sock.tcpNoDelay = true
        val sid = nextStreamId.getAndAdd(2) // Client uses odd stream IDs (1, 3, 5...)
        val bridge = LocalBridgeStream(sid, sock)
        smuxStreams[sid] = bridge
        sendSmuxFrame(SMUX_CMD_SYN, sid)
        sendSmuxUpd(sid, 0, SMUX_STREAM_WINDOW)
        Thread({ bridge.pumpSocketToSmux() }, "dnstt-smux-tx-$sid").apply {
          isDaemon = true
          start()
        }
      } catch (_: IOException) {
        if (!running.get()) break
      }
    }
  }

  private inner class LocalBridgeStream(
    private val sid: Int,
    private val socket: Socket,
  ) : Closeable {
    private val out: OutputStream = socket.getOutputStream()
    private val totalConsumed = AtomicLong(0L)
    private var lastReportedConsumed = 0L
    private val updLock = Any()
    private val closed = AtomicBoolean(false)

    fun pumpSocketToSmux() {
      val buf = ByteArray(8192)
      try {
        val inp: InputStream = socket.getInputStream()
        while (running.get() && !closed.get()) {
          val n = inp.read(buf)
          if (n < 0) break
          if (n > 0) {
            sendSmuxFrame(SMUX_CMD_PSH, sid, buf.copyOfRange(0, n))
          }
        }
      } catch (_: Exception) {
      } finally {
        if (closed.compareAndSet(false, true)) {
          smuxStreams.remove(sid)
          runCatching { sendSmuxFrame(SMUX_CMD_FIN, sid) }
          runCatching { socket.close() }
        }
      }
    }

    fun deliverFromRemote(data: ByteArray) {
      if (closed.get() || data.isEmpty()) return
      try {
        out.write(data)
        out.flush()
        val curTotal = totalConsumed.addAndGet(data.size.toLong())
        val cumulativeToReport: Long? = synchronized(updLock) {
          if (curTotal - lastReportedConsumed >= 16384L) {
            lastReportedConsumed = curTotal
            curTotal
          } else {
            null
          }
        }
        if (cumulativeToReport != null) {
          sendSmuxUpd(sid, (cumulativeToReport and 0xFFFFFFFFL).toInt(), SMUX_STREAM_WINDOW)
        }
      } catch (_: Exception) {
        close()
      }
    }

    fun closeFromRemote() {
      if (closed.compareAndSet(false, true)) {
        runCatching { socket.close() }
      }
    }

    override fun close() {
      if (closed.compareAndSet(false, true)) {
        runCatching { sendSmuxFrame(SMUX_CMD_FIN, sid) }
        runCatching { socket.close() }
      }
    }
  }

  override fun close() {
    if (!running.getAndSet(false)) return
    smuxStreams.values.forEach { runCatching { it.close() } }
    smuxStreams.clear()
    runCatching { localServerSocket?.close() }
    runCatching { udpSocket?.close() }
    kcpLock.withLock { kcpCond.signalAll() }
    threads.forEach { runCatching { it.interrupt() } }
    threads.clear()
  }

  companion object {
    private const val SMUX_CMD_SYN = 0
    private const val SMUX_CMD_FIN = 1
    private const val SMUX_CMD_PSH = 2
    private const val SMUX_CMD_NOP = 3
    private const val SMUX_CMD_UPD = 4
    private const val SMUX_STREAM_WINDOW = 1_048_576
  }
}
