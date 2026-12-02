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
import okhttp3.CacheControl
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class TunnelRepository(
  private val context: Context,
  dbOverride: NexoraDatabase? = null,
  settingsStoreOverride: SettingsDataStore? = null,
) {
  private val db: NexoraDatabase by lazy { dbOverride ?: NexoraDatabase.getInstance(context) }
  private val settingsStore: SettingsDataStore by lazy { settingsStoreOverride ?: SettingsDataStore(context) }
  private val configDao by lazy { db.configDao() }
  private val historyDao by lazy { db.historyDao() }

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .build()
  }

  val configsFlow: Flow<List<TunnelConfig>> get() = configDao.observeAllConfigs()
  val historyFlow: Flow<List<ConnectionSession>> get() = historyDao.observeHistory()
  val settingsFlow: Flow<TunnelSettings> get() = settingsStore.settingsFlow

  suspend fun ensureSeeded() {
    val existing = configDao.getAllConfigsOnce()
    val legacyDummyIds = setOf(
      "starter-bd-slowdns-1",
      "starter-bd-http-1",
      "starter-bd-sni-1",
      "starter-sg-vip-1",
    )

    if (existing.isNotEmpty()) {
      // Remove legacy unworking placeholder starters while preserving user configs & synced servers
      val removedDummyIds = existing
        .filter { it.id in legacyDummyIds && it.isDefault }
        .map { it.id }
      removedDummyIds.forEach { configDao.deleteById(it) }

      val remaining = configDao.getAllConfigsOnce()
      val hasTunnelTabServer = remaining.any { it.category == TunnelCategory.TUNNELS.name }
      if (!hasTunnelTabServer) {
        val starter = createWorkingStarterConfig()
        configDao.upsertConfig(starter)
        settingsStore.update { current ->
          if (current.selectedConfigId.isBlank() || current.selectedConfigId in removedDummyIds) {
            current.copy(selectedConfigId = starter.id)
          } else {
            current
          }
        }
      }
      return
    }

    val starter = createWorkingStarterConfig()
    configDao.upsertConfig(starter)
    settingsStore.update { current ->
      if (current.selectedConfigId.isBlank()) current.copy(selectedConfigId = starter.id)
      else current
    }
  }

  private fun createWorkingStarterConfig(): TunnelConfig {
    return TunnelConfig(
      id = "slowdns-server-1",
      name = "SlowDNS Direct 1",
      description = "SSH • SlowDNS (DNSTT)",
      countryCode = "BD",
      countryGroup = "SLOWDNS SERVERS",
      category = TunnelCategory.TUNNELS.name,
      protocolEngine = ProtocolEngine.SSH.name,
      subProtocol = "SLOWDNS",
      host = "ns-th2.vpnjantit.com",
      port = 22,
      sshUsername = "esahak7857-vpnjantit.com",
      sshPassword = "228960",
      network = "UDP",
      security = "None",
      customPayload = "",
      tunnelOverDns = true,
      slowDnsNameserver = "ns-th2.vpnjantit.com",
      slowDnsPublicKey = "fe4ee13e2017d44827cf840de6269c37f918b8df8488262902d4b73e31460955",
      dnsResolver = "8.8.8.8:53",
      expiresAtMillis = 1796669574913L,
      isDefault = false,
      createdAtMillis = System.currentTimeMillis(),
    )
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

  suspend fun getAllConfigsOnce(): List<TunnelConfig> = configDao.getAllConfigsOnce()

  suspend fun clearHistory() {
    historyDao.clearHistory()
  }

  suspend fun fetchRemoteFeed(
    feedUrl: String,
    shortTimeout: Boolean = false,
  ): Result<RemoteFeedSyncResult> = withContext(Dispatchers.IO) {
    val trimmed = feedUrl.trim()
    if (trimmed.isBlank()) {
      return@withContext Result.failure(IllegalStateException("No Remote Config URL configured"))
    }
    return@withContext try {
      val activeSocksPort = TunnelEngineState.state.value.socksPort
      val connectSec = when {
        shortTimeout && activeSocksPort == 0 -> 3L
        shortTimeout -> 4L
        else -> 12L
      }
      val readSec = when {
        shortTimeout && activeSocksPort == 0 -> 4L
        shortTimeout -> 5L
        else -> 15L
      }
      val client = buildTunnelAwareClient(
        socksPort = activeSocksPort,
        connectSec = connectSec,
        readSec = readSec,
      )
      val requestUrl = buildNoCacheFeedUrl(trimmed)
      val request = Request.Builder()
        .url(requestUrl)
        .cacheControl(CacheControl.FORCE_NETWORK)
        .header("Cache-Control", "no-cache, no-store")
        .header("Pragma", "no-cache")
        .get()
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
        }
        val body = response.body?.string().orEmpty()
        val parsed = ConfigSerializer.parseRemoteFeed(body)
        val prevAll = configDao.getAllConfigsOnce()
        val prevRemote = prevAll.filter { it.category != TunnelCategory.MY_CONFIGS.name }
        val prevPingById = prevAll.associate { it.id to it.lastPingMs }
        val baseNow = System.currentTimeMillis()
        val stampedConfigs = parsed.configs.mapIndexed { idx, cfg ->
          cfg.copy(
            lastPingMs = prevPingById[cfg.id],
            createdAtMillis = baseNow - idx * 10L,
          )
        }

        var plan = RemoteUpdatePlan(configsChanged = false, latestConfigId = null, latestConfigName = null)
        if (stampedConfigs.isNotEmpty()) {
          plan = ConfigSerializer.evaluateRemoteFeedUpdate(prevRemote, stampedConfigs, nowMillis = baseNow)
          configDao.deleteNonCustomConfigs(TunnelCategory.MY_CONFIGS.name)
          configDao.upsertAll(stampedConfigs)
          val allAfter = configDao.getAllConfigsOnce()
          val remainingById = allAfter.associateBy { it.id }
          val fallbackId = plan.latestConfigId ?: stampedConfigs.first().id
          settingsStore.update { cur ->
            val currentCfg = remainingById[cur.selectedConfigId]
            val shouldSwitchToLatest = plan.configsChanged ||
              cur.selectedConfigId.isBlank() ||
              currentCfg == null ||
              currentCfg.isExpired(baseNow)
            if (shouldSwitchToLatest) {
              cur.copy(selectedConfigId = fallbackId)
            } else {
              cur
            }
          }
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
        Result.success(
          RemoteFeedSyncResult(
            payload = parsed.copy(configs = stampedConfigs),
            configsChanged = plan.configsChanged,
            latestConfigId = plan.latestConfigId,
            latestConfigName = plan.latestConfigName,
          )
        )
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun buildNoCacheFeedUrl(rawUrl: String): String {
    val parsed = rawUrl.toHttpUrlOrNull() ?: return rawUrl
    val host = parsed.host.lowercase()
    if (host == "raw.githubusercontent.com" || host == "gist.githubusercontent.com") {
      return parsed.newBuilder()
        .setQueryParameter("cb", System.currentTimeMillis().toString())
        .build()
        .toString()
    }
    return rawUrl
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
    val allConfigs = configDao.getAllConfigsOnce()
    val publishable = allConfigs.filter { !it.isDefault }.ifEmpty { allConfigs }
      .map { cfg ->
        val cat = if (cfg.category == TunnelCategory.MY_CONFIGS.name) TunnelCategory.TUNNELS.name else cfg.category
        val group = if (cfg.countryGroup.equals("MY CONFIGS", ignoreCase = true) || cfg.countryGroup.isBlank()) {
          "SLOWDNS SERVERS"
        } else {
          cfg.countryGroup
        }
        cfg.copy(category = cat, countryGroup = group)
      }
    val settings = settingsFlow.first()
    return ConfigSerializer.exportFeedJson(publishable, settings)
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
