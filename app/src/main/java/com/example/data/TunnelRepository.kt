package com.example.data

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.vpn.ProtocolProbeEngine
import com.example.vpn.TunnelEngineState
import java.io.DataInputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.SocketAddress
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class TunnelRepository(
  private val context: Context,
  private val db: NexoraDatabase = NexoraDatabase.getInstance(context),
  private val settingsStore: SettingsDataStore = SettingsDataStore(context),
) {
  private val configDao = db.configDao()
  private val historyDao = db.historyDao()

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .build()

  val configsFlow: Flow<List<TunnelConfig>> = configDao.observeAllConfigs()
  val historyFlow: Flow<List<ConnectionSession>> = historyDao.observeHistory()
  val settingsFlow: Flow<TunnelSettings> = settingsStore.settingsFlow

  suspend fun ensureSeeded() {
    val existing = configDao.getAllConfigsOnce()
    if (existing.isNotEmpty()) {
      // Only clean legacy labels on pre-seeded starter items; never overwrite user-created servers.
      // Also heal any user-created vpnjantit config whose NS was previously rewritten to nexoratunnel.net.
      val migrated = existing.mapNotNull { cfg ->
        if (!cfg.isDefault) {
          val isVpnJantitUserConfig = cfg.host.contains("vpnjantit.com", ignoreCase = true) ||
            cfg.sshUsername.contains("vpnjantit.com", ignoreCase = true)
          if (isVpnJantitUserConfig && cfg.slowDnsNameserver.contains("nexoratunnel.net", ignoreCase = true)) {
            cfg.copy(
              slowDnsNameserver = cfg.slowDnsNameserver.replace("nexoratunnel.net", "vpnjantit.com", ignoreCase = true),
            )
          } else {
            null
          }
        } else {
          val needsCleanup = cfg.name.contains("vpnjantit", ignoreCase = true) ||
            cfg.slowDnsNameserver.contains("vpnjantit", ignoreCase = true) ||
            cfg.sshUsername.contains("vpnjantit", ignoreCase = true)
          if (needsCleanup) {
            cfg.copy(
              name = cfg.name.replace(" (Vpnjantit)", " Direct", ignoreCase = true)
                .replace("Vpnjantit", "NEXORA", ignoreCase = true),
              slowDnsNameserver = cfg.slowDnsNameserver.replace("vpnjantit.com", "nexoratunnel.net", ignoreCase = true),
              sshUsername = if (cfg.sshUsername.equals("vpnjantit-user", ignoreCase = true)) "nexora-user" else cfg.sshUsername,
            )
          } else {
            null
          }
        }
      }
      if (migrated.isNotEmpty()) configDao.upsertAll(migrated)
      return
    }
    val now = System.currentTimeMillis()
    val threeDays = 3L * 24 * 60 * 60 * 1000
    val fiveDays = 5L * 24 * 60 * 60 * 1000
    val sevenDays = 7L * 24 * 60 * 60 * 1000

    val starters = listOf(
      TunnelConfig(
        id = "starter-bd-slowdns-1",
        name = "BD SlowDNS Direct",
        description = "DNSTT • Nameserver + Public Key SSH Tunnel",
        countryCode = "BD",
        countryGroup = "BD CONFIGS",
        category = TunnelCategory.TUNNELS.name,
        protocolEngine = ProtocolEngine.SSH.name,
        subProtocol = "SLOWDNS",
        host = "1.1.1.1",
        port = 22,
        sshUsername = "nexora-user",
        sshPassword = "",
        network = "UDP",
        security = "None",
        tunnelOverDns = true,
        slowDnsNameserver = "ns1.nexoratunnel.net",
        slowDnsPublicKey = "7d3e9f84a21c0b5e4c1a9f2d8e3b7a6c5d4e3f2a1b0c9d8e7f6a5b4c3d2e1f0a",
        dnsResolver = "1.1.1.1",
        expiresAtMillis = now + threeDays,
        lastPingMs = 64,
        isDefault = true,
        createdAtMillis = now,
      ),
      TunnelConfig(
        id = "starter-bd-http-1",
        name = "Server-1 (BDIX)",
        description = "SSH + Custom HTTP Payload • High Speed",
        countryCode = "BD",
        countryGroup = "BD CONFIGS",
        category = TunnelCategory.TUNNELS.name,
        protocolEngine = ProtocolEngine.SSH.name,
        subProtocol = "HTTP",
        host = "104.16.132.229",
        port = 80,
        sshUsername = "nexora-user",
        network = "TCP",
        security = "None",
        useCustomPayload = true,
        customPayload = "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
        expiresAtMillis = now + fiveDays,
        lastPingMs = 67,
        isDefault = true,
        createdAtMillis = now - 1000,
      ),
      TunnelConfig(
        id = "starter-bd-sni-1",
        name = "SSL / SNI Direct Tunnel",
        description = "TLS + SNI Handshake • Zero Payload Mode",
        countryCode = "BD",
        countryGroup = "BD CONFIGS",
        category = TunnelCategory.TUNNELS.name,
        protocolEngine = ProtocolEngine.SSH.name,
        subProtocol = "SSH",
        host = "1.1.1.1",
        port = 443,
        network = "TCP",
        security = "SSL",
        sni = "cloudflare.com",
        expiresAtMillis = now + sevenDays,
        lastPingMs = 70,
        isDefault = true,
        createdAtMillis = now - 2000,
      ),
      TunnelConfig(
        id = "starter-sg-vip-1",
        name = "SG VIP SlowDNS Pro",
        description = "Singapore DNSTT + TLS Mux Tunnel",
        countryCode = "SG",
        countryGroup = "SG CONFIGS",
        category = TunnelCategory.VIP.name,
        protocolEngine = ProtocolEngine.V2RAY.name,
        subProtocol = "VLESS",
        host = "1.0.0.1",
        port = 443,
        network = "WS",
        security = "TLS",
        sni = "one.one.one.one",
        tunnelOverDns = true,
        slowDnsNameserver = "sg-dns.nexoratunnel.net",
        slowDnsPublicKey = "a4b5c6d7e8f90123456789abcdef0123456789abcdef0123456789abcdef0123",
        dnsResolver = "8.8.8.8",
        expiresAtMillis = now + sevenDays,
        lastPingMs = 88,
        isDefault = true,
        createdAtMillis = now - 3000,
      ),
    )
    configDao.upsertAll(starters)
    settingsStore.update { current ->
      if (current.selectedConfigId.isBlank()) current.copy(selectedConfigId = starters.first().id)
      else current
    }
  }

  suspend fun saveConfig(config: TunnelConfig) {
    configDao.upsertConfig(config)
  }

  suspend fun saveAllConfigs(configs: List<TunnelConfig>) {
    configDao.upsertAll(configs)
  }

  suspend fun deleteConfig(id: String) {
    configDao.deleteById(id)
  }

  suspend fun renewConfig(configId: String, extraDays: Int, newUser: String, newPass: String, newKey: String) {
    val existing = configDao.getConfigById(configId) ?: return
    val baseTime = maxOf(System.currentTimeMillis(), existing.expiresAtMillis)
    val updated = existing.copy(
      expiresAtMillis = baseTime + extraDays.toLong() * 24 * 60 * 60 * 1000,
      sshUsername = newUser.ifBlank { existing.sshUsername },
      sshPassword = newPass.ifBlank { existing.sshPassword },
      slowDnsPublicKey = newKey.ifBlank { existing.slowDnsPublicKey },
    )
    configDao.upsertConfig(updated)
  }

  suspend fun updateSettings(transform: (TunnelSettings) -> TunnelSettings) {
    settingsStore.update(transform)
  }

  suspend fun clearHistory() {
    historyDao.clearHistory()
  }

  suspend fun fetchRemoteFeed(feedUrl: String): Result<RemoteFeedPayload> = withContext(Dispatchers.IO) {
    val trimmed = feedUrl.trim()
    if (trimmed.isBlank()) {
      return@withContext Result.failure(IllegalStateException("No Remote Config URL configured"))
    }
    return@withContext try {
      val request = Request.Builder().url(trimmed).get().build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
        }
        val body = response.body?.string().orEmpty()
        val parsed = ConfigSerializer.parseRemoteFeed(body)
        if (parsed.configs.isNotEmpty()) {
          configDao.upsertAll(parsed.configs)
        }
        if (parsed.announcementBody != null || parsed.telegramUrl != null || parsed.announcementTitle != null) {
          settingsStore.update { cur ->
            cur.copy(
              announcementTitle = parsed.announcementTitle ?: cur.announcementTitle,
              announcementBody = parsed.announcementBody ?: cur.announcementBody,
              telegramUrl = parsed.telegramUrl ?: cur.telegramUrl,
            )
          }
        }
        Result.success(parsed)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun pingAllConfigs(): List<TunnelConfig> = withContext(Dispatchers.IO) {
    val configs = configDao.getAllConfigsOnce()
    configs.map { config ->
      val ping = if (config.tunnelOverDns) {
        ProtocolProbeEngine.probeSlowDnsUdp(config.dnsResolver, config.slowDnsNameserver).second
      } else {
        ProtocolProbeEngine.measureTcpLatency(config.host, config.port)
      }
      configDao.updatePing(config.id, ping)
      config.copy(lastPingMs = ping)
    }
  }

  suspend fun runSpeedTest(): Pair<Int, String> = withContext(Dispatchers.IO) {
    val activeSocksPort = TunnelEngineState.state.value.socksPort
    val ping = if (activeSocksPort > 0) {
      measureHostViaSocks5("1.1.1.1", 443, activeSocksPort, timeoutMs = 6000)
        .takeIf { it > 0 }
        ?: TunnelEngineState.state.value.latencyMs
        ?: -1
    } else {
      ProtocolProbeEngine.measureTcpLatency("1.1.1.1", 443, timeoutMs = 4000)
        .takeIf { it > 0 }
        ?: TunnelEngineState.state.value.latencyMs
        ?: -1
    }
    val start = System.currentTimeMillis()
    var bytes = 0L
    try {
      val speedClient = buildTunnelAwareClient(
        socksPort = activeSocksPort,
        connectSec = 14,
        readSec = 25,
      )
      val req = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=100000").get().build()
      speedClient.newCall(req).execute().use { resp ->
        bytes = resp.body?.bytes()?.size?.toLong() ?: 0L
      }
    } catch (_: Exception) {
    }
    val elapsedMs = (System.currentTimeMillis() - start).coerceAtLeast(1L)
    val mbps = if (bytes > 0L) (bytes * 8.0 / 1_000_000.0) / (elapsedMs / 1000.0) else 0.0
    val label = if (bytes > 0L) String.format("%.2f Mbps", mbps) else "Offline / Timeout"
    ping to label
  }

  fun getLocalDeviceSnapshot(previous: DeviceSessionInfo = DeviceSessionInfo()): DeviceSessionInfo {
    val localIps = collectLocalIps()
    return previous.copy(
      appLabel = "NEXORA TUNNEL v${BuildConfig.VERSION_NAME}",
      systemInfo = "android ${Build.MODEL} (${Build.VERSION.RELEASE})",
      localIps = localIps,
    )
  }

  suspend fun getDeviceSessionInfo(
    socksPort: Int = TunnelEngineState.state.value.socksPort,
  ): DeviceSessionInfo = withContext(Dispatchers.IO) {
    val localIps = collectLocalIps()
    var publicIp = "--"
    var location = "--"
    var isp = "--"

    val timeoutSec = if (socksPort > 0) 12L else 5L
    val infoClient = buildTunnelAwareClient(
      socksPort = socksPort,
      connectSec = timeoutSec,
      readSec = timeoutSec,
    )

    try {
      val req = Request.Builder().url("https://ipwho.is/").get().build()
      infoClient.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          if (json.optBoolean("success", true)) {
            publicIp = json.optString("ip", "--").ifBlank { "--" }
            val city = json.optString("city", "")
            val country = json.optString("country", "")
            location = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "--" }
            val conn = json.optJSONObject("connection")
            isp = conn?.optString("isp", "--")?.ifBlank { "--" } ?: "--"
          }
        }
      }
    } catch (_: Exception) {
    }

    if (publicIp == "--") {
      try {
        val req = Request.Builder().url("https://ipinfo.io/json").get().build()
        infoClient.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) {
            val json = JSONObject(resp.body?.string().orEmpty())
            publicIp = json.optString("ip", "--").ifBlank { "--" }
            val city = json.optString("city", "")
            val country = json.optString("country", "")
            location = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "--" }
            val rawOrg = json.optString("org", "--").replaceFirst(Regex("^AS\\d+\\s+"), "")
            isp = rawOrg.ifBlank { "--" }
          }
        }
      } catch (_: Exception) {
      }
    }

    DeviceSessionInfo(
      appLabel = "NEXORA TUNNEL v${BuildConfig.VERSION_NAME}",
      systemInfo = "android ${Build.MODEL} (${Build.VERSION.RELEASE})",
      localIps = localIps,
      publicIp = publicIp,
      location = location,
      isp = isp,
    )
  }

  internal fun buildTunnelAwareClient(socksPort: Int, connectSec: Long, readSec: Long): OkHttpClient =
    Companion.buildTunnelAwareClient(socksPort, connectSec, readSec, httpClient)

  private fun measureHostViaSocks5(host: String, port: Int, socksPort: Int, timeoutMs: Int): Int {
    val sock = Socks5TunnelSocket(socksPort)
    return try {
      val t0 = System.currentTimeMillis()
      sock.connect(InetSocketAddress.createUnresolved(host, port), timeoutMs)
      (System.currentTimeMillis() - t0).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
      -1
    } finally {
      runCatching { sock.close() }
    }
  }

  suspend fun exportAllAsJson(): String {
    val configs = configDao.getAllConfigsOnce()
    val settings = settingsFlow.first()
    return ConfigSerializer.exportFeedJson(configs, settings)
  }

  private fun collectLocalIps(): String {
    return try {
      val physical = mutableListOf<String>()
      val tun = mutableListOf<String>()
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces.hasMoreElements()) {
        val intf = interfaces.nextElement()
        if (!intf.isUp || intf.isLoopback) continue
        val addrs = intf.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address) {
            val label = "${addr.hostAddress} (${intf.name})"
            if (intf.name.startsWith("tun", ignoreCase = true)) tun += label else physical += label
          }
        }
      }
      val list = physical.ifEmpty { tun }
      if (list.isEmpty()) "No active interface" else list.joinToString("\n")
    } catch (_: Exception) {
      "Unavailable"
    }
  }

  companion object {
    internal fun buildTunnelAwareClient(
      socksPort: Int,
      connectSec: Long,
      readSec: Long,
      baseClient: OkHttpClient = OkHttpClient(),
    ): OkHttpClient {
      val builder = baseClient.newBuilder()
        .connectTimeout(connectSec, TimeUnit.SECONDS)
        .readTimeout(readSec, TimeUnit.SECONDS)
      if (socksPort > 0) {
        builder.dns(object : Dns {
          override fun lookup(hostname: String): List<InetAddress> =
            listOf(InetAddress.getByAddress(hostname, byteArrayOf(10, 0, 0, 99)))
        })
        builder.socketFactory(Socks5SocketFactory(socksPort))
      }
      return builder.build()
    }
  }

  private class Socks5SocketFactory(private val socksPort: Int) : SocketFactory() {
    override fun createSocket(): Socket = Socks5TunnelSocket(socksPort)

    override fun createSocket(host: String, port: Int): Socket {
      return Socks5TunnelSocket(socksPort).apply {
        connect(InetSocketAddress.createUnresolved(host, port), 12_000)
      }
    }

    override fun createSocket(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket {
      return createSocket(host, port)
    }

    override fun createSocket(address: InetAddress, port: Int): Socket {
      return Socks5TunnelSocket(socksPort).apply {
        connect(InetSocketAddress(address, port), 12_000)
      }
    }

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress?, localPort: Int): Socket {
      return createSocket(address, port)
    }
  }

  private class Socks5TunnelSocket(private val socksPort: Int) : Socket() {
    override fun connect(endpoint: SocketAddress) {
      connect(endpoint, 12_000)
    }

    override fun connect(endpoint: SocketAddress, timeout: Int) {
      val isa = endpoint as? InetSocketAddress
        ?: throw IOException("Unsupported SocketAddress: $endpoint")
      val targetHost = isa.hostString?.takeIf { it.isNotBlank() }
        ?: isa.address?.hostName?.takeIf { it.isNotBlank() }
        ?: isa.address?.hostAddress
        ?: throw IOException("Missing target host")
      val targetPort = isa.port
      val effectiveTimeout = if (timeout > 0) timeout else 12_000

      super.connect(InetSocketAddress("127.0.0.1", socksPort), effectiveTimeout)
      val savedTimeout = runCatching { soTimeout }.getOrDefault(0)
      try {
        soTimeout = effectiveTimeout.coerceAtLeast(8_000)
        val out = getOutputStream()
        val inp = DataInputStream(getInputStream())

        out.write(byteArrayOf(0x05, 0x01, 0x00))
        out.flush()
        val greet = ByteArray(2)
        inp.readFully(greet)
        if (greet[0] != 0x05.toByte() || greet[1] != 0x00.toByte()) {
          throw IOException("SOCKS5 greeting rejected")
        }

        val hostBytes = targetHost.toByteArray(Charsets.US_ASCII)
        if (hostBytes.isEmpty() || hostBytes.size > 255) {
          throw IOException("Invalid SOCKS5 hostname: $targetHost")
        }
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
        if (hdr[0] != 0x05.toByte() || hdr[1] != 0x00.toByte()) {
          throw IOException("SOCKS5 CONNECT failed (rep=${hdr[1].toInt() and 0xFF})")
        }
        when (hdr[3].toInt() and 0xFF) {
          0x01 -> inp.readFully(ByteArray(6))
          0x03 -> {
            val len = inp.readUnsignedByte()
            inp.readFully(ByteArray(len + 2))
          }
          0x04 -> inp.readFully(ByteArray(18))
          else -> throw IOException("Unsupported SOCKS5 ATYP=${hdr[3].toInt() and 0xFF}")
        }
      } finally {
        runCatching { soTimeout = savedTimeout }
      }
    }
  }
}
