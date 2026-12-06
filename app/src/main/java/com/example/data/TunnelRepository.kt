package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.TelephonyManager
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import okhttp3.CacheControl
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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
      val hasVipTabServer = remaining.any { it.category == TunnelCategory.VIP.name }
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
      if (!hasVipTabServer) {
        configDao.upsertConfig(createWorkingVipStarterConfig())
      }
      return
    }

    val starter = createWorkingStarterConfig()
    val vipStarter = createWorkingVipStarterConfig()
    configDao.upsertConfig(starter)
    configDao.upsertConfig(vipStarter)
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

  private fun createWorkingVipStarterConfig(): TunnelConfig {
    return TunnelConfig(
      id = "vip-bd-slowdns-1",
      name = "Slow Dns Premium Server",
      description = "VIP • SlowDNS (DNSTT)",
      countryCode = "BD",
      countryGroup = "BANGLADESH VIP",
      category = TunnelCategory.VIP.name,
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
      createdAtMillis = System.currentTimeMillis() - 5L,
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

        val hardwareId = DeviceIdentity.getHardwareId(context)
        val effectiveApprovedIds = parsed.approvedHardwareIds ?: settingsStore.settingsFlow.first().approvedHardwareIds
        val deviceVipApproved = DeviceIdentity.isVipApproved(effectiveApprovedIds, hardwareId)

        var plan = RemoteUpdatePlan(configsChanged = false, latestConfigId = null, latestConfigName = null)
        if (stampedConfigs.isNotEmpty()) {
          val selectableConfigs = if (deviceVipApproved) {
            stampedConfigs
          } else {
            stampedConfigs.filter { it.category != TunnelCategory.VIP.name }.ifEmpty { stampedConfigs }
          }
          plan = ConfigSerializer.evaluateRemoteFeedUpdate(prevRemote, stampedConfigs, nowMillis = baseNow)
          configDao.deleteNonCustomConfigs(TunnelCategory.MY_CONFIGS.name)
          configDao.upsertAll(stampedConfigs)
          if (stampedConfigs.none { it.category == TunnelCategory.VIP.name }) {
            configDao.upsertConfig(createWorkingVipStarterConfig())
          }
          val allAfter = configDao.getAllConfigsOnce()
          val remainingById = allAfter.associateBy { it.id }
          val prevSelectedCategory = prevAll.firstOrNull { it.id == settingsStore.settingsFlow.first().selectedConfigId }?.category
          val sameCatFallbackId = selectableConfigs
            .firstOrNull { it.category == prevSelectedCategory && !it.isExpired(baseNow) }?.id
          val fallbackId = sameCatFallbackId
            ?: selectableConfigs.firstOrNull { it.id == plan.latestConfigId && !it.isExpired(baseNow) }?.id
            ?: selectableConfigs.firstOrNull { !it.isExpired(baseNow) }?.id
            ?: selectableConfigs.first().id
          settingsStore.update { cur ->
            val currentCfg = remainingById[cur.selectedConfigId]
            val lockedVipSelected = !deviceVipApproved && currentCfg?.category == TunnelCategory.VIP.name
            val shouldSwitchToLatest = cur.selectedConfigId.isBlank() ||
              currentCfg == null ||
              currentCfg.isExpired(baseNow) ||
              lockedVipSelected
            if (shouldSwitchToLatest) {
              cur.copy(selectedConfigId = fallbackId)
            } else {
              cur
            }
          }
        }
        if (
          parsed.announcementBody != null ||
          parsed.telegramUrl != null ||
          parsed.announcementTitle != null ||
          parsed.announcementIntervalHours != null ||
          parsed.approvedHardwareIds != null
        ) {
          settingsStore.update { cur ->
            cur.copy(
              announcementTitle = parsed.announcementTitle ?: cur.announcementTitle,
              announcementBody = parsed.announcementBody ?: cur.announcementBody,
              telegramUrl = parsed.telegramUrl ?: cur.telegramUrl,
              announcementIntervalHours = parsed.announcementIntervalHours ?: cur.announcementIntervalHours,
              approvedHardwareIds = parsed.approvedHardwareIds ?: cur.approvedHardwareIds,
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

  suspend fun sendTelegramVipRequest(
    hardwareId: String,
    deviceKey: String,
    serverName: String,
    requesterNote: String,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val botToken = BuildConfig.TELEGRAM_BOT_TOKEN.trim()
      .takeIf { it.isNotBlank() && it != "MY_TELEGRAM_BOT_TOKEN" }
      ?: return@withContext Result.failure(
        IllegalStateException("Telegram Bot Token is not configured in app Secrets")
      )
    val chatId = BuildConfig.TELEGRAM_CHAT_ID.trim()
      .takeIf { it.isNotBlank() && it != "MY_TELEGRAM_CHAT_ID" }
      ?: return@withContext Result.failure(
        IllegalStateException("Telegram Chat ID is not configured in app Secrets")
      )

    if (!ProtocolProbeEngine.hasActiveInternetConnection(context)) {
      return@withContext Result.failure(
        IllegalStateException("No internet connection. Connect Mobile Data, Wi-Fi, or a Tunnel first.")
      )
    }

    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
    val activeSocksPort = TunnelEngineState.state.value.socksPort

    val brand = Build.BRAND.orEmpty().trim().replaceFirstChar { it.uppercase() }.ifBlank { "Unknown" }
    val manufacturer = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase() }.ifBlank { brand }
    val model = Build.MODEL.orEmpty().trim().ifBlank { "Android Device" }
    val deviceCode = Build.DEVICE.orEmpty().trim()
    val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm" }
    val androidVer = "${Build.VERSION.RELEASE ?: "?"} (API ${Build.VERSION.SDK_INT})"

    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val transports = buildList {
      if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) add("VPN")
      if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) add("Wi-Fi")
      if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) add("Mobile Data")
      if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) add("Ethernet")
    }
    val connectionType = if (transports.isEmpty()) "Online" else transports.joinToString(" + ")

    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    val netOp = runCatching { tm?.networkOperatorName.orEmpty().trim() }.getOrDefault("")
    val simOp = runCatching { tm?.simOperatorName.orEmpty().trim() }.getOrDefault("")
    val countryIso = runCatching { tm?.networkCountryIso.orEmpty().trim().uppercase(Locale.US) }.getOrDefault("")
    val carrierDisplay = buildString {
      val primary = netOp.ifBlank { simOp }.ifBlank { "Not detected" }
      append(primary)
      if (simOp.isNotBlank() && netOp.isNotBlank() && !simOp.equals(netOp, ignoreCase = true)) {
        append(" / SIM: $simOp")
      }
      if (countryIso.isNotBlank()) {
        append(" ($countryIso)")
      }
    }

    val localIpLine = collectLocalIps().replace("\n", ", ")
    var publicIp = "--"
    var isp = "--"
    var location = "--"
    runCatching {
      val ipClient = buildTunnelAwareClient(
        socksPort = activeSocksPort,
        connectSec = 3L,
        readSec = 3L,
      )
      val ipReq = Request.Builder().url("https://ipwho.is/").get().build()
      ipClient.newCall(ipReq).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          if (json.optBoolean("success", true)) {
            publicIp = json.optString("ip", "--").ifBlank { "--" }
            val city = json.optString("city", "")
            val country = json.optString("country", "")
            location = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "--" }
            isp = json.optJSONObject("connection")?.optString("isp", "--")?.ifBlank { "--" } ?: "--"
          }
        }
      }
    }

    val noteLine = requesterNote.trim().takeIf { it.isNotEmpty() }?.let { "\n👤 User / Note: $it" } ?: ""
    val messageText = buildString {
      append("🔐 NEXORA VIP ACCESS REQUEST\n\n")
      append("📱 Device Details:\n")
      append("• Brand: $brand\n")
      append("• Manufacturer: $manufacturer\n")
      append("• Model: $model${if (deviceCode.isNotBlank()) " ($deviceCode)" else ""}\n")
      append("• Architecture: $abi\n")
      append("• Android: $androidVer\n")
      append("• App: NEXORA TUNNEL v${BuildConfig.VERSION_NAME}\n\n")
      append("📡 Network Details:\n")
      append("• Connected via: $connectionType\n")
      append("• Network / SIM: $carrierDisplay\n")
      append("• Public IP: $publicIp\n")
      append("• ISP: $isp\n")
      append("• Location: $location\n")
      append("• Local IP: $localIpLine\n\n")
      append("🆔 Hardware ID:\n$hardwareId\n")
      append("🔑 Device Key: $deviceKey\n")
      append("🌐 Server: ${serverName.ifBlank { "VIP Tunnel" }}")
      append(noteLine)
      append("\n🕒 Time: $timestamp\n\n")
      append("✅ Approve করতে আপনার GitHub configs.json এর \"approvedHardwareIds\" তালিকায় এই Hardware ID বা Device Key যোগ করুন।")
    }

    return@withContext try {
      val payload = JSONObject().apply {
        put("chat_id", chatId)
        put("text", messageText)
      }
      val client = buildTunnelAwareClient(
        socksPort = activeSocksPort,
        connectSec = 10L,
        readSec = 12L,
      )
      val req = Request.Builder()
        .url("https://api.telegram.org/bot$botToken/sendMessage")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

      client.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val desc = runCatching { JSONObject(bodyStr).optString("description") }.getOrNull().orEmpty()
          return@withContext Result.failure(
            IllegalStateException(desc.ifBlank { "Telegram API rejected request (HTTP ${resp.code})" })
          )
        }
        val ok = runCatching { JSONObject(bodyStr).optBoolean("ok", true) }.getOrDefault(true)
        if (!ok) {
          val desc = runCatching { JSONObject(bodyStr).optString("description") }.getOrNull().orEmpty()
          return@withContext Result.failure(
            IllegalStateException(desc.ifBlank { "Telegram Bot could not deliver message" })
          )
        }
        TunnelEngineState.appendLog("[VIP] Access request sent for $deviceKey", isHighlight = true)
        Result.success(Unit)
      }
    } catch (e: Exception) {
      val safeMsg = e.localizedMessage?.takeUnless { it.contains(botToken) } ?: "Failed to reach Telegram Bot"
      Result.failure(IllegalStateException(safeMsg))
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
      val resolved = config.resolveOfficialServer(configs)
      val ping = if (resolved.tunnelOverDns) {
        ProtocolProbeEngine.probeSlowDnsUdp(resolved.dnsResolver, resolved.slowDnsNameserver).second
      } else {
        ProtocolProbeEngine.measureTcpLatency(resolved.host, resolved.port)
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
