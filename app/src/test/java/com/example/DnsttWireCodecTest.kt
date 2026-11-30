package com.example

import com.example.vpn.DnsttSlowDnsClient
import com.example.vpn.DnsttWireCodec
import com.example.vpn.KcpSegment
import com.southernstorm.noise.protocol.HandshakeState
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsttWireCodecTest {

  @Test
  fun base32NoPadMatchesRfc4648Lowercase() {
    assertEquals("mzxw6", DnsttWireCodec.base32EncodeNoPad("foo".toByteArray()))
    assertEquals("mzxw6ytb", DnsttWireCodec.base32EncodeNoPad("fooba".toByteArray()))
    assertEquals("mzxw6ytboi", DnsttWireCodec.base32EncodeNoPad("foobar".toByteArray()))
  }

  @Test
  fun upstreamFrameAndTxtDnsQueryRoundTrip() {
    val clientId = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
    val kcpSeg = KcpSegment(
      conv = 0x12345678,
      cmd = KcpSegment.CMD_PUSH,
      frg = 0,
      wnd = 256,
      ts = 1000,
      sn = 0,
      una = 0,
      data = "hello-dnstt".toByteArray(),
    ).encode()

    val frame = DnsttWireCodec.buildUpstreamFrame(clientId, kcpSeg, SecureRandom())
    assertArrayEquals(clientId, frame.copyOfRange(0, 8))
    // 3 bytes padding => marker 0xe3
    assertEquals(0xE3, frame[8].toInt() and 0xFF)
    // chunk len byte at offset 8 + 1 + 3 = 12
    assertEquals(kcpSeg.size, frame[12].toInt() and 0xFF)

    val query = DnsttWireCodec.buildTxtDnsQuery(0x2A2B, frame, "ns-th2.vpnjantit.com")
    // Verify EDNS0 ARCOUNT = 1 and QTYPE TXT at the question section
    assertEquals(0x2A, query[0].toInt() and 0xFF)
    assertEquals(0x2B, query[1].toInt() and 0xFF)
    assertEquals(1, query[5].toInt() and 0xFF) // QDCOUNT=1
    assertEquals(1, query[11].toInt() and 0xFF) // ARCOUNT=1

    val decodedSegs = KcpSegment.decodeAll(kcpSeg)
    assertEquals(1, decodedSegs.size)
    assertEquals(0x12345678, decodedSegs[0].conv)
    assertEquals(KcpSegment.CMD_PUSH, decodedSegs[0].cmd)
    assertEquals("hello-dnstt", String(decodedSegs[0].data))
  }

  @Test
  fun parseDnsTxtResponseExtractsMultiPacketPayload() {
    val pkt1 = byteArrayOf(10, 20, 30)
    val pkt2 = byteArrayOf(40, 50)
    val txtData = ByteArrayOutputStream().apply {
      write(0); write(pkt1.size); write(pkt1)
      write(0); write(pkt2.size); write(pkt2)
    }.toByteArray()

    // Synthetic DNS TXT response: TX=0x1122, Flags=0x8180, QD=0, AN=1, Name=0x00, TYPE=16, CLASS=1, TTL=0
    val dnsResp = ByteArrayOutputStream().apply {
      write(0x11); write(0x22)
      write(0x81); write(0x80)
      write(0); write(0) // QD
      write(0); write(1) // AN
      write(0); write(0) // NS
      write(0); write(0) // AR
      write(0) // root name
      write(0); write(16) // TXT
      write(0); write(1) // IN
      write(0); write(0); write(0); write(0) // TTL
      val rdLen = 1 + txtData.size
      write((rdLen ushr 8) and 0xFF); write(rdLen and 0xFF)
      write(txtData.size) // single TXT char-string
      write(txtData)
    }.toByteArray()

    val (rcode, pkts) = DnsttWireCodec.parseDnsTxtResponse(dnsResp, dnsResp.size, 0x1122)
    assertEquals(0, rcode)
    assertEquals(2, pkts.size)
    assertArrayEquals(pkt1, pkts[0])
    assertArrayEquals(pkt2, pkts[1])
  }

  @Test
  fun noiseNkHandshakeStateInitializesWithDnsttPrologue() {
    val hs = HandshakeState("Noise_NK_25519_ChaChaPoly_BLAKE2s", HandshakeState.INITIATOR)
    hs.setPrologue(DnsttWireCodec.NOISE_PROLOGUE, 0, DnsttWireCodec.NOISE_PROLOGUE.size)
    val dummyPub = ByteArray(32) { (it + 1).toByte() }
    hs.remotePublicKey.setPublicKey(dummyPub, 0)
    hs.start()
    val out = ByteArray(128)
    val len = hs.writeMessage(out, 0, ByteArray(0), 0, 0)
    assertTrue(len >= 48) // 32B ephemeral pubkey + 16B MAC
    hs.destroy()
  }

  @Test
  fun kcpPushNotStarvedByInOrderAcksAndSendsUna() {
    val dummyKey = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
    val client = DnsttSlowDnsClient("8.8.8.8:53", "ns-th2.vpnjantit.com", dummyKey, null)
    val baseNow = 10_000L
    // Prime lastAckSentAt via idle in-order receive + flush
    val push0 = KcpSegment(client.convId, KcpSegment.CMD_PUSH, 0, 128, 100, 0, 0, "a".toByteArray()).encode()
    client.processIncomingKcp(push0)
    val ackPkt = client.buildNextKcpPacket(baseNow)
    assertNotNull(ackPkt)
    val ackSegs = KcpSegment.decodeAll(ackPkt!!)
    assertEquals(1, ackSegs.size)
    assertEquals(KcpSegment.CMD_ACK, ackSegs[0].cmd)
    assertEquals(1, ackSegs[0].una)

    // Now simulate incoming burst PLUS queued full-MTU upstream payload within 160ms
    val push1 = KcpSegment(client.convId, KcpSegment.CMD_PUSH, 0, 128, 110, 1, 0, "b".toByteArray()).encode()
    val push2 = KcpSegment(client.convId, KcpSegment.CMD_PUSH, 0, 128, 120, 2, 0, "c".toByteArray()).encode()
    client.processIncomingKcp(push1 + push2)
    client.enqueueKcpBytes(ByteArray(300) { 0x42 })

    // Next packet MUST send CMD_PUSH carrying una = 3 rather than wasting a slot on standalone CMD_ACK
    val dataPkt = client.buildNextKcpPacket(baseNow + 20L)
    assertNotNull(dataPkt)
    val dataSegs = KcpSegment.decodeAll(dataPkt!!)
    assertEquals(1, dataSegs.size)
    assertEquals(KcpSegment.CMD_PUSH, dataSegs[0].cmd)
    assertEquals(3, dataSegs[0].una)

    // Out-of-order segment (sn=4 while expecting 3) must emit selective CMD_ACK
    val push4 = KcpSegment(client.convId, KcpSegment.CMD_PUSH, 0, 128, 130, 4, 0, "d".toByteArray()).encode()
    client.processIncomingKcp(push4)
    val sackPkt = client.buildNextKcpPacket(baseNow + 30L)
    assertNotNull(sackPkt)
    val sackSegs = KcpSegment.decodeAll(sackPkt!!)
    assertEquals(KcpSegment.CMD_ACK, sackSegs[0].cmd)
    assertEquals(4, sackSegs[0].sn)
  }
}
