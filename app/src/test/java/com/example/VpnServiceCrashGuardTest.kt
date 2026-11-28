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
}
