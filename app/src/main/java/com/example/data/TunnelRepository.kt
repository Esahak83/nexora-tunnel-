package com.example.data

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.vpn.ProtocolProbeEngine
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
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
    val ping = ProtocolProbeEngine.measureTcpLatency("1.1.1.1", 443, timeoutMs = 4000)
      .takeIf { it > 0 }
      ?: com.example.vpn.TunnelEngineState.state.value.latencyMs
      ?: -1
    val start = System.currentTimeMillis()
    var bytes = 0L
    try {
      val speedClient = httpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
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

  suspend fun getDeviceSessionInfo(): DeviceSessionInfo = withContext(Dispatchers.IO) {
    val localIps = collectLocalIps()
    var publicIp = "--"
    var location = "--"
    var isp = "--"

    val infoClient = httpClient.newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()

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
            isp = json.optString("org", "--").ifBlank { "--" }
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

  suspend fun exportAllAsJson(): String {
    val configs = configDao.getAllConfigsOnce()
    val settings = settingsFlow.first()
    return ConfigSerializer.exportFeedJson(configs, settings)
  }

  private fun collectLocalIps(): String {
    return try {
      val list = mutableListOf<String>()
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces.hasMoreElements()) {
        val intf = interfaces.nextElement()
        if (!intf.isUp || intf.isLoopback) continue
        val addrs = intf.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address) {
            list += "${addr.hostAddress} (${intf.name})"
          }
        }
      }
      if (list.isEmpty()) "No active interface" else list.joinToString("\n")
    } catch (_: Exception) {
      "Unavailable"
    }
  }
}
