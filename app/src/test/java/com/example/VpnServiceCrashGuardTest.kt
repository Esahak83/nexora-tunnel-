package com.example

import com.example.data.ProtocolEngine
import com.example.data.TunnelConfig
import com.example.vpn.DnsttWireCodec
import com.jcraft.jsch.JSch
import com.southernstorm.noise.protocol.CipherStatePair
import com.southernstorm.noise.protocol.HandshakeState
import com.southernstorm.noise.protocol.Noise
import java.net.ServerSocket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnServiceCrashGuardTest {

  @Test
  fun notificationVectorIconResourceIsDefined() {
    assertTrue(R.drawable.ic_vpn_notification != 0)
    assertNotEquals(R.mipmap.ic_launcher, R.drawable.ic_vpn_notification)
  }

  @Test
  fun dnsttClientInstantiatesCleanly() {
    val client = com.example.vpn.DnsttSlowDnsClient(
      resolverHostPort = "1.1.1.1:53",
      tunnelDomain = "ns-th2.vpnjantit.com",
      publicKeyHex = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      vpnService = null,
    )
    client.close()
  }

  @Test
  fun vpnjantitSlowDnsConfigValidationChecksRequiredFields() {
    val valid = TunnelConfig(
      name = "Esahak",
      protocolEngine = ProtocolEngine.SSH.name,
      host = "ns-th2.vpnjantit.com",
      port = 22,
      sshUsername = "esahak-vpnjantit.com",
      sshPassword = "pass",
      tunnelOverDns = true,
      slowDnsNameserver = "ns-th2.vpnjantit.com",
      slowDnsPublicKey = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      dnsResolver = "1.1.1.1:53",
    )
    assertNull(valid.validateForConnect())

    val shortKey = valid.copy(slowDnsPublicKey = "abcd")
    assertNotNull(shortKey.validateForConnect())

    val missingUser = valid.copy(sshUsername = "")
    assertNotNull(missingUser.validateForConnect())

    assertTrue(valid.displayEndpoint().contains("ns-th2.vpnjantit.com via 1.1.1.1:53"))

    val missingProxyHost = valid.copy(tunnelOverDns = false, useProxy = true, proxyHost = "")
    assertNotNull(missingProxyHost.validateForConnect())
  }

  @Test
  fun jschConnectFailsGracefullyWithoutLinkageError() {
    ServerSocket(0).use { server ->
      val t = Thread {
        runCatching {
          server.accept().use { sock ->
            sock.getOutputStream().write("SSH-2.0-OpenSSH_8.9p1\r\n".toByteArray())
            sock.getOutputStream().flush()
            Thread.sleep(300)
          }
        }
      }
      t.isDaemon = true
      t.start()

      val jsch = JSch()
      val sess = jsch.getSession("user", "127.0.0.1", server.localPort)
      sess.setPassword("pass")
      sess.setConfig("StrictHostKeyChecking", "no")
      try {
        sess.connect(1500)
      } catch (e: Exception) {
        // Expected because local ServerSocket closes mid-kex; verifies checkKexes/checkCiphers/checkSignatures didn't throw Error
        assertTrue(e.message != null)
      } finally {
        runCatching { sess.disconnect() }
      }
    }
  }

  @Test
  fun noiseNkFullHandshakeAndTransportRoundTrip() {
    val dh = Noise.createDH("25519")
    dh.generateKeyPair()
    val serverPub = ByteArray(32)
    dh.getPublicKey(serverPub, 0)

    val initiator = HandshakeState("Noise_NK_25519_ChaChaPoly_BLAKE2s", HandshakeState.INITIATOR)
    initiator.setPrologue(DnsttWireCodec.NOISE_PROLOGUE, 0, DnsttWireCodec.NOISE_PROLOGUE.size)
    initiator.remotePublicKey.setPublicKey(serverPub, 0)
    initiator.start()

    val responder = HandshakeState("Noise_NK_25519_ChaChaPoly_BLAKE2s", HandshakeState.RESPONDER)
    responder.setPrologue(DnsttWireCodec.NOISE_PROLOGUE, 0, DnsttWireCodec.NOISE_PROLOGUE.size)
    val serverPriv = ByteArray(32)
    dh.getPrivateKey(serverPriv, 0)
    responder.localKeyPair.setPrivateKey(serverPriv, 0)
    responder.start()

    val msg1 = ByteArray(128)
    val msg1Len = initiator.writeMessage(msg1, 0, ByteArray(0), 0, 0)
    responder.readMessage(msg1, 0, msg1Len, ByteArray(128), 0)

    val msg2 = ByteArray(128)
    val msg2Len = responder.writeMessage(msg2, 0, ByteArray(0), 0, 0)
    initiator.readMessage(msg2, 0, msg2Len, ByteArray(128), 0)

    val initPair: CipherStatePair = initiator.split()
    val respPair: CipherStatePair = responder.split()

    val plain = "smux-frame-payload".toByteArray()
    val ct = ByteArray(plain.size + initPair.sender.macLength)
    val ctLen = initPair.sender.encryptWithAd(null, plain, 0, ct, 0, plain.size)

    val pt = ByteArray(ctLen)
    val ptLen = respPair.receiver.decryptWithAd(null, ct, 0, pt, 0, ctLen)
    assertEquals(plain.size, ptLen)
    assertArrayEquals(plain, pt.copyOfRange(0, ptLen))

    initiator.destroy()
    responder.destroy()
  }

  @Test
  fun dnsttFullStackLoopbackSurvivesPacketLossAndTransfersData() {
    val dh = Noise.createDH("25519")
    dh.generateKeyPair()
    val serverPub = ByteArray(32)
    val serverPriv = ByteArray(32)
    dh.getPublicKey(serverPub, 0)
    dh.getPrivateKey(serverPriv, 0)
    val pubHex = serverPub.joinToString("") { "%02x".format(it) }

    val serverUdp = java.net.DatagramSocket(0, java.net.InetAddress.getByName("127.0.0.1"))
    serverUdp.soTimeout = 200
    val stopServer = java.util.concurrent.atomic.AtomicBoolean(false)

    val serverThread = Thread {
      val responder = HandshakeState("Noise_NK_25519_ChaChaPoly_BLAKE2s", HandshakeState.RESPONDER)
      responder.setPrologue(DnsttWireCodec.NOISE_PROLOGUE, 0, DnsttWireCodec.NOISE_PROLOGUE.size)
      responder.localKeyPair.setPrivateKey(serverPriv, 0)
      responder.start()

      var sendCipher: com.southernstorm.noise.protocol.CipherState? = null
      var recvCipher: com.southernstorm.noise.protocol.CipherState? = null
      var serverConv = 0
      var rcvNxt = 0
      var sndNxt = 0
      val rcvOutOfOrder = HashMap<Int, ByteArray>()
      val inboundKcpBuf = java.io.ByteArrayOutputStream()
      val outboundQueue = ArrayDeque<ByteArray>()
      val smuxBuf = java.io.ByteArrayOutputStream()
      var rxQueryCounter = 0

      fun enqueueServerNoise(plain: ByteArray) {
        val sc = sendCipher ?: return
        val ct = ByteArray(plain.size + sc.macLength)
        val ctLen = sc.encryptWithAd(null, plain, 0, ct, 0, plain.size)
        val framed = ByteArray(2 + ctLen)
        framed[0] = ((ctLen ushr 8) and 0xFF).toByte()
        framed[1] = (ctLen and 0xFF).toByte()
        System.arraycopy(ct, 0, framed, 2, ctLen)
        var off = 0
        while (off < framed.size) {
          val take = minOf(104, framed.size - off)
          outboundQueue.addLast(framed.copyOfRange(off, off + take))
          off += take
        }
      }

      val rxBuf = ByteArray(4096)
      while (!stopServer.get() && !serverUdp.isClosed) {
        try {
          val pkt = java.net.DatagramPacket(rxBuf, rxBuf.size)
          serverUdp.receive(pkt)
          rxQueryCounter++
          // Drop every 7th packet after handshake to verify KCP retransmit + inFlight non-leak
          if (recvCipher != null && rxQueryCounter % 7 == 0) continue

          val data = pkt.data.copyOfRange(0, pkt.length)
          val txId = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
          val rawFrame = decodeDnsttQueryPayload(data)
          val replyKcp = java.io.ByteArrayOutputStream()

          if (rawFrame != null && rawFrame.size >= 9) {
            val padMarker = rawFrame[8].toInt() and 0xFF
            val padLen = padMarker and 0x0F
            var pos = 9 + padLen
            while (pos < rawFrame.size) {
              val chunkLen = rawFrame[pos].toInt() and 0xFF
              pos++
              if (pos + chunkLen > rawFrame.size) break
              val kcpBytes = rawFrame.copyOfRange(pos, pos + chunkLen)
              pos += chunkLen
              for (seg in com.example.vpn.KcpSegment.decodeAll(kcpBytes)) {
                serverConv = seg.conv
                if (seg.cmd == com.example.vpn.KcpSegment.CMD_PUSH) {
                  if (seg.sn == rcvNxt) {
                    inboundKcpBuf.write(seg.data)
                    rcvNxt++
                    while (true) {
                      val buffered = rcvOutOfOrder.remove(rcvNxt) ?: break
                      inboundKcpBuf.write(buffered)
                      rcvNxt++
                    }
                  } else if (seg.sn > rcvNxt) {
                    rcvOutOfOrder.putIfAbsent(seg.sn, seg.data)
                  }
                  val ack = com.example.vpn.KcpSegment(serverConv, com.example.vpn.KcpSegment.CMD_ACK, 0, 128, seg.ts, seg.sn, rcvNxt, ByteArray(0)).encode()
                  replyKcp.write(byteArrayOf(((ack.size ushr 8) and 0xFF).toByte(), (ack.size and 0xFF).toByte()))
                  replyKcp.write(ack)
                }
              }
            }
          }

          // Process inbound length-prefixed Noise messages
          while (true) {
            val cur = inboundKcpBuf.toByteArray()
            if (cur.size < 2) break
            val frameLen = ((cur[0].toInt() and 0xFF) shl 8) or (cur[1].toInt() and 0xFF)
            if (cur.size < 2 + frameLen) break
            val payload = cur.copyOfRange(2, 2 + frameLen)
            inboundKcpBuf.reset()
            if (cur.size > 2 + frameLen) inboundKcpBuf.write(cur, 2 + frameLen, cur.size - 2 - frameLen)

            val activeRecvCipher = recvCipher
            if (activeRecvCipher == null) {
              responder.readMessage(payload, 0, payload.size, ByteArray(64), 0)
              val msg2 = ByteArray(128)
              val m2Len = responder.writeMessage(msg2, 0, ByteArray(0), 0, 0)
              val pair = responder.split()
              sendCipher = pair.sender
              recvCipher = pair.receiver
              val framed = ByteArray(2 + m2Len)
              framed[0] = ((m2Len ushr 8) and 0xFF).toByte()
              framed[1] = (m2Len and 0xFF).toByte()
              System.arraycopy(msg2, 0, framed, 2, m2Len)
              outboundQueue.addLast(framed)
            } else {
              val pt = ByteArray(payload.size)
              val ptLen = activeRecvCipher.decryptWithAd(null, payload, 0, pt, 0, payload.size)
              smuxBuf.write(pt, 0, ptLen)
              val sb = smuxBuf.toByteArray()
              var sPos = 0
              while (sPos + 8 <= sb.size) {
                val bb = java.nio.ByteBuffer.wrap(sb, sPos, 8).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                val ver = bb.get().toInt() and 0xFF
                val cmd = bb.get().toInt() and 0xFF
                val len = bb.short.toInt() and 0xFFFF
                val sid = bb.int
                if (ver != 2 || sPos + 8 + len > sb.size) break
                val framePayload = sb.copyOfRange(sPos + 8, sPos + 8 + len)
                sPos += 8 + len
                if (cmd == 2 && framePayload.isNotEmpty()) { // Echo SMUX_CMD_PSH
                  val echo = ByteArray(8 + framePayload.size)
                  java.nio.ByteBuffer.wrap(echo).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
                    put(2.toByte()); put(2.toByte()); putShort(framePayload.size.toShort()); putInt(sid)
                  }
                  System.arraycopy(framePayload, 0, echo, 8, framePayload.size)
                  enqueueServerNoise(echo)
                }
              }
              if (sPos > 0) {
                smuxBuf.reset()
                if (sPos < sb.size) smuxBuf.write(sb, sPos, sb.size - sPos)
              }
            }
          }

          if (outboundQueue.isNotEmpty() && serverConv != 0) {
            val chunk = outboundQueue.removeFirst()
            val pushSeg = com.example.vpn.KcpSegment(serverConv, com.example.vpn.KcpSegment.CMD_PUSH, 0, 128, 1, sndNxt++, rcvNxt, chunk).encode()
            replyKcp.write(byteArrayOf(((pushSeg.size ushr 8) and 0xFF).toByte(), (pushSeg.size and 0xFF).toByte()))
            replyKcp.write(pushSeg)
          }

          val dnsReply = buildSyntheticDnsTxtResponse(txId, replyKcp.toByteArray())
          serverUdp.send(java.net.DatagramPacket(dnsReply, dnsReply.size, pkt.address, pkt.port))
        } catch (_: java.net.SocketTimeoutException) {
        } catch (_: Exception) {
          if (stopServer.get()) break
        }
      }
      responder.destroy()
    }.apply { isDaemon = true; start() }

    val client = com.example.vpn.DnsttSlowDnsClient(
      resolverHostPort = "127.0.0.1:${serverUdp.localPort}",
      tunnelDomain = "ns-th2.vpnjantit.com",
      publicKeyHex = pubHex,
      vpnService = null,
    )
    try {
      val localPort = client.startAndHandshake(6_000L)
      assertTrue(localPort > 0)

      java.net.Socket("127.0.0.1", localPort).use { sock ->
        sock.soTimeout = 5_000
        val payload = ByteArray(1024) { (it % 251).toByte() }
        sock.getOutputStream().write(payload)
        sock.getOutputStream().flush()

        val received = ByteArray(1024)
        var off = 0
        while (off < received.size) {
          val n = sock.getInputStream().read(received, off, received.size - off)
          assertTrue("Unexpected EOF at $off", n > 0)
          off += n
        }
        assertArrayEquals(payload, received)
      }
    } finally {
      stopServer.set(true)
      client.close()
      serverUdp.close()
      serverThread.join(1000)
    }
  }

  @Test
  fun localSocks5HandlesConcurrentTcpConnectAndCachesDns() {
    val openCount = java.util.concurrent.atomic.AtomicInteger(0)
    val echoDialer = object : com.example.vpn.TunnelDialer {
      override fun openTcpStream(host: String, port: Int): com.example.vpn.TunnelStream {
        openCount.incrementAndGet()
        if (port == 53) {
          val queryHolder = java.io.ByteArrayOutputStream()
          val respBytes = buildSyntheticDnsTxtResponse(0x1234, byteArrayOf(1, 2, 3))
          val pipeIn = java.io.PipedInputStream()
          val pipeOut = java.io.PipedOutputStream(pipeIn)
          val out = object : java.io.OutputStream() {
            override fun write(b: Int) { queryHolder.write(b) }
            override fun write(b: ByteArray, off: Int, len: Int) {
              queryHolder.write(b, off, len)
              val buf = queryHolder.toByteArray()
              if (buf.size >= 2) {
                val expected = ((buf[0].toInt() and 0xFF) shl 8) or (buf[1].toInt() and 0xFF)
                if (buf.size >= 2 + expected) {
                  val resp = respBytes.copyOf()
                  resp[0] = buf[2]; resp[1] = buf[3]
                  pipeOut.write(byteArrayOf(((resp.size ushr 8) and 0xFF).toByte(), (resp.size and 0xFF).toByte()))
                  pipeOut.write(resp)
                  pipeOut.flush()
                }
              }
            }
          }
          return object : com.example.vpn.TunnelStream {
            override val input = pipeIn
            override val output = out
            override fun close() { runCatching { pipeIn.close(); pipeOut.close() } }
          }
        }
        val pipeIn = java.io.PipedInputStream()
        val pipeOut = java.io.PipedOutputStream(pipeIn)
        return object : com.example.vpn.TunnelStream {
          override val input = pipeIn
          override val output = pipeOut
          override fun close() { runCatching { pipeIn.close(); pipeOut.close() } }
        }
      }
    }

    val socks = com.example.vpn.LocalSocks5Server(dialer = echoDialer)
    val port = socks.start(0)
    try {
      val latch = java.util.concurrent.CountDownLatch(10)
      val failures = java.util.concurrent.atomic.AtomicInteger(0)
      repeat(10) { idx ->
        Thread {
          try {
            java.net.Socket("127.0.0.1", port).use { s ->
              s.soTimeout = 3000
              val out = s.getOutputStream()
              val inp = java.io.DataInputStream(s.getInputStream())
              out.write(byteArrayOf(0x05, 0x01, 0x00))
              out.flush()
              val greet = ByteArray(2)
              inp.readFully(greet)
              assertArrayEquals(byteArrayOf(0x05, 0x00), greet)

              // CONNECT 1.1.1.1:443
              out.write(byteArrayOf(0x05, 0x01, 0x00, 0x01, 1, 1, 1, 1, 0x01, 0xBB.toByte()))
              out.flush()
              val rep = ByteArray(10)
              inp.readFully(rep)
              assertEquals(0x00, rep[1].toInt())

              val msg = "ping-$idx".toByteArray()
              out.write(msg)
              out.flush()
              val echo = ByteArray(msg.size)
              inp.readFully(echo)
              assertArrayEquals(msg, echo)
            }
          } catch (_: Throwable) {
            failures.incrementAndGet()
          } finally {
            latch.countDown()
          }
        }.start()
      }
      assertTrue(latch.await(5, java.util.concurrent.TimeUnit.SECONDS))
      assertEquals(0, failures.get())
      assertEquals(10, openCount.get())
    } finally {
      socks.close()
    }
  }

  @Test
  fun localSocks5FastRepliesType65AndRoutesOkHttpThroughSocks5() {
    val tcpOpenedHosts = java.util.Collections.synchronizedList(mutableListOf<String>())
    val httpServer = ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))
    val stopHttp = java.util.concurrent.atomic.AtomicBoolean(false)
    val httpThread = Thread {
      while (!stopHttp.get() && !httpServer.isClosed) {
        try {
          httpServer.accept().use { s ->
            val reader = s.getInputStream().bufferedReader()
            while (true) {
              val line = reader.readLine() ?: break
              if (line.isEmpty()) break
            }
            val body = "{\"ok\":true}".toByteArray()
            val resp = "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray()
            s.getOutputStream().write(resp)
            s.getOutputStream().write(body)
            s.getOutputStream().flush()
          }
        } catch (_: Exception) {
          if (stopHttp.get()) break
        }
      }
    }.apply { isDaemon = true; start() }

    val localDialer = object : com.example.vpn.TunnelDialer {
      override fun openTcpStream(host: String, port: Int): com.example.vpn.TunnelStream {
        tcpOpenedHosts += "$host:$port"
        val sock = java.net.Socket("127.0.0.1", httpServer.localPort)
        val inp = sock.getInputStream()
        val out = sock.getOutputStream()
        return object : com.example.vpn.TunnelStream {
          override val input = inp
          override val output = out
          override fun close() { runCatching { sock.close() } }
        }
      }
    }

    val socks = com.example.vpn.LocalSocks5Server(dialer = localDialer)
    val socksPort = socks.start(0)
    try {
      // 1. Test UDP ASSOCIATE fast-reply for DNS TYPE 65 (HTTPS) without hitting dialer
      java.net.Socket("127.0.0.1", socksPort).use { ctrl ->
        ctrl.soTimeout = 3000
        val out = ctrl.getOutputStream()
        val inp = java.io.DataInputStream(ctrl.getInputStream())
        out.write(byteArrayOf(0x05, 0x01, 0x00))
        out.flush()
        val g = ByteArray(2); inp.readFully(g)
        out.write(byteArrayOf(0x05, 0x03, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        out.flush()
        val rep = ByteArray(10); inp.readFully(rep)
        assertEquals(0x00, rep[1].toInt())
        val udpPort = ((rep[8].toInt() and 0xFF) shl 8) or (rep[9].toInt() and 0xFF)

        val dnsQuery = java.io.ByteArrayOutputStream().apply {
          write(0x33); write(0x44) // ID
          write(0x01); write(0x00) // RD=1
          write(0); write(1) // QD=1
          write(0); write(0); write(0); write(0); write(0); write(0)
          write(7); write("youtube".toByteArray())
          write(3); write("com".toByteArray())
          write(0)
          write(0); write(65) // QTYPE=65 (HTTPS)
          write(0); write(1) // QCLASS=IN
        }.toByteArray()

        val socksUdpReq = java.io.ByteArrayOutputStream().apply {
          write(byteArrayOf(0, 0, 0, 0x01, 8, 8, 8, 8, 0, 53))
          write(dnsQuery)
        }.toByteArray()

        java.net.DatagramSocket().use { udpClient ->
          udpClient.soTimeout = 3000
          udpClient.send(java.net.DatagramPacket(socksUdpReq, socksUdpReq.size, java.net.InetAddress.getByName("127.0.0.1"), udpPort))
          val rx = ByteArray(1024)
          val rxPkt = java.net.DatagramPacket(rx, rx.size)
          udpClient.receive(rxPkt)
          val dnsRespOff = 10
          assertEquals(0x33, rx[dnsRespOff].toInt() and 0xFF)
          assertEquals(0x44, rx[dnsRespOff + 1].toInt() and 0xFF)
          assertEquals(0, rx[dnsRespOff + 7].toInt() and 0xFF) // ANCOUNT=0 NOERROR
        }
      }
      assertTrue("TYPE 65 must not open TCP dialer stream", tcpOpenedHosts.isEmpty())

      // 2. Test OkHttp tunnel-aware client sends ATYP=0x03 domain via SOCKS5
      val client = com.example.data.TunnelRepository.buildTunnelAwareClient(socksPort = socksPort, connectSec = 5, readSec = 5)
      val req = okhttp3.Request.Builder().url("http://ipwho.example:${httpServer.localPort}/").get().build()
      client.newCall(req).execute().use { resp ->
        assertTrue(resp.isSuccessful)
        assertEquals("{\"ok\":true}", resp.body?.string())
      }
      assertTrue(tcpOpenedHosts.any { it.startsWith("ipwho.example:") })
    } finally {
      stopHttp.set(true)
      socks.close()
      runCatching { httpServer.close() }
      httpThread.join(1000)
    }
  }

  @Test
  fun remoteFeedUpdateSelectsNewServerEvenWhenOldNotExpired() {
    val now = 1_750_000_000_000L
    val futureExpiry = now + 30L * 24 * 60 * 60 * 1000
    val oldServer = TunnelConfig(
      id = "slowdns-server-1",
      name = "SlowDNS Direct 1",
      category = "TUNNELS",
      host = "ns-th2.vpnjantit.com",
      port = 22,
      sshUsername = "user1",
      sshPassword = "111",
      tunnelOverDns = true,
      slowDnsNameserver = "ns-th2.vpnjantit.com",
      slowDnsPublicKey = "fe4ee13e2017d44827cf840de6269c37f918b8df8488262902d4b73e31460955",
      dnsResolver = "8.8.8.8:53",
      expiresAtMillis = futureExpiry,
    )
    val appendedServer = oldServer.copy(
      id = "slowdns-server-2",
      name = "SlowDNS Direct 2",
      sshUsername = "user2",
    )

    // 1. Appended new server while old server is still valid
    val appendPlan = com.example.data.ConfigSerializer.evaluateRemoteFeedUpdate(
      prevRemote = listOf(oldServer),
      newRemote = listOf(oldServer, appendedServer),
      nowMillis = now,
    )
    assertTrue(appendPlan.configsChanged)
    assertEquals("slowdns-server-2", appendPlan.latestConfigId)

    // 2. Prepended new server at top while old server is still valid
    val prependPlan = com.example.data.ConfigSerializer.evaluateRemoteFeedUpdate(
      prevRemote = listOf(oldServer),
      newRemote = listOf(appendedServer, oldServer),
      nowMillis = now,
    )
    assertTrue(prependPlan.configsChanged)
    assertEquals("slowdns-server-2", prependPlan.latestConfigId)

    // 3. In-place credential update on same ID while not expired
    val editedOld = oldServer.copy(sshPassword = "999")
    val editPlan = com.example.data.ConfigSerializer.evaluateRemoteFeedUpdate(
      prevRemote = listOf(oldServer),
      newRemote = listOf(editedOld),
      nowMillis = now,
    )
    assertTrue(editPlan.configsChanged)
    assertEquals("slowdns-server-1", editPlan.latestConfigId)
  }

  private fun decodeDnsttQueryPayload(dnsPacket: ByteArray): ByteArray? {
    val alphabet = "abcdefghijklmnopqrstuvwxyz234567"
    var pos = 12
    val b32 = StringBuilder()
    while (pos < dnsPacket.size) {
      val len = dnsPacket[pos].toInt() and 0xFF
      pos++
      if (len == 0) break
      val label = String(dnsPacket, pos, len, Charsets.US_ASCII)
      pos += len
      if (label == "ns-th2") break
      b32.append(label)
    }
    val out = java.io.ByteArrayOutputStream()
    var buf = 0
    var bits = 0
    for (ch in b32.toString()) {
      val v = alphabet.indexOf(ch)
      if (v < 0) continue
      buf = (buf shl 5) or v
      bits += 5
      if (bits >= 8) {
        out.write((buf ushr (bits - 8)) and 0xFF)
        bits -= 8
      }
    }
    return out.toByteArray()
  }

  private fun buildSyntheticDnsTxtResponse(txId: Int, txtRaw: ByteArray): ByteArray {
    return java.io.ByteArrayOutputStream().apply {
      write((txId ushr 8) and 0xFF); write(txId and 0xFF)
      write(0x81); write(0x80)
      write(0); write(0) // QD
      write(0); write(if (txtRaw.isNotEmpty()) 1 else 0) // AN
      write(0); write(0) // NS
      write(0); write(0) // AR
      if (txtRaw.isNotEmpty()) {
        write(0)
        write(0); write(16) // TXT
        write(0); write(1) // IN
        write(0); write(0); write(0); write(0) // TTL
        val rdLen = 1 + txtRaw.size
        write((rdLen ushr 8) and 0xFF); write(rdLen and 0xFF)
        write(txtRaw.size)
        write(txtRaw)
      }
    }.toByteArray()
  }
}
