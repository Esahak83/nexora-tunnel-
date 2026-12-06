package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.nexoraDataStore by preferencesDataStore(name = "nexora_settings")

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val WAKE_LOCK = booleanPreferencesKey("wake_lock")
    val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
    val KILL_SWITCH = booleanPreferencesKey("kill_switch")
    val BYPASS_LAN = booleanPreferencesKey("bypass_lan")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
    val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
    val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
    val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
    val WALLPAPER_CARD_OPACITY = floatPreferencesKey("wallpaper_card_opacity")
    val MTU = intPreferencesKey("mtu")
    val DNS_SERVERS = stringPreferencesKey("dns_servers")
    val PING_TARGET = stringPreferencesKey("ping_target")
    val PING_PROBE_ENABLED = booleanPreferencesKey("ping_probe_enabled")
    val PING_PROBE_HTTPS = booleanPreferencesKey("ping_probe_https")
    val PING_WRITE_TO_LOGS = booleanPreferencesKey("ping_write_to_logs")
    val KEEPALIVE = stringPreferencesKey("keepalive")
    val SPLIT_TUNNEL_ENABLED = booleanPreferencesKey("split_tunnel_enabled")
    val SPLIT_TUNNEL_MODE = stringPreferencesKey("split_tunnel_mode")
    val SPLIT_TUNNEL_PACKAGES = stringSetPreferencesKey("split_tunnel_packages")
    val DIRECT_BLOCK_RULE = stringPreferencesKey("direct_block_rule")
    val ROUTE_RULES_JSON = stringPreferencesKey("route_rules_json")
    val TLS_MUX_MODE = stringPreferencesKey("tls_mux_mode")
    val TLS_FRAGMENTATION = booleanPreferencesKey("tls_fragmentation")
    val CONNECTION_MUX = booleanPreferencesKey("connection_mux")
    val LEGACY_OVPN3 = booleanPreferencesKey("legacy_ovpn3")
    val REMOTE_FEED_URL = stringPreferencesKey("remote_feed_url")
    val TELEGRAM_URL = stringPreferencesKey("telegram_url")
    val ANNOUNCEMENT_TITLE = stringPreferencesKey("announcement_title")
    val ANNOUNCEMENT_BODY = stringPreferencesKey("announcement_body")
    val ANNOUNCEMENT_INTERVAL_HOURS = intPreferencesKey("announcement_interval_hours")
    val LAST_ANNOUNCEMENT_SHOWN_AT_MS = longPreferencesKey("last_announcement_shown_at_ms")
    val HIDE_ANNOUNCEMENT = booleanPreferencesKey("hide_announcement")
    val ADMIN_PIN = stringPreferencesKey("admin_pin")
    val SELECTED_CONFIG_ID = stringPreferencesKey("selected_config_id")
    val AUTO_HIDE_EXPIRED = booleanPreferencesKey("auto_hide_expired")
    val APPROVED_HARDWARE_IDS = stringSetPreferencesKey("approved_hardware_ids")
  }

  private fun parseRouteRules(raw: String?): List<RouteRule> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val match = obj.optString("match").trim()
          if (match.isBlank()) continue
          val actionName = obj.optString("action", RouteAction.DIRECT.name)
          val action = RouteAction.entries.firstOrNull { it.name == actionName } ?: RouteAction.DIRECT
          add(
            RouteRule(
              id = obj.optString("id").ifBlank { "$i-$match" },
              match = match,
              action = action,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeRouteRules(rules: List<RouteRule>): String {
    val arr = JSONArray()
    rules.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("id", r.id)
          put("match", r.match)
          put("action", r.action.name)
        }
      )
    }
    return arr.toString()
  }

  private fun mapPrefs(prefs: androidx.datastore.preferences.core.Preferences): TunnelSettings {
    val legacySplitEnabled = prefs[Keys.SPLIT_TUNNEL_ENABLED] ?: false
    val splitMode = prefs[Keys.SPLIT_TUNNEL_MODE] ?: if (legacySplitEnabled) "Exclude" else "Off"
    val parsedRules = parseRouteRules(prefs[Keys.ROUTE_RULES_JSON])
    return TunnelSettings(
      wakeLock = prefs[Keys.WAKE_LOCK] ?: true,
      autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
      killSwitch = prefs[Keys.KILL_SWITCH] ?: false,
      bypassLan = prefs[Keys.BYPASS_LAN] ?: true,
      darkTheme = prefs[Keys.DARK_THEME] ?: true,
      wallpaperMode = prefs[Keys.WALLPAPER_MODE] ?: "Off",
      wallpaperUri = prefs[Keys.WALLPAPER_URI] ?: "",
      wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.35f,
      wallpaperBlur = prefs[Keys.WALLPAPER_BLUR] ?: 0f,
      wallpaperCardOpacity = prefs[Keys.WALLPAPER_CARD_OPACITY] ?: 0.55f,
      mtu = (prefs[Keys.MTU] ?: 1500).coerceIn(576, 1500),
      dnsServers = prefs[Keys.DNS_SERVERS] ?: "8.8.8.8, 8.8.4.4, 1.1.1.1",
      pingTarget = prefs[Keys.PING_TARGET] ?: "Default",
      pingProbeEnabled = prefs[Keys.PING_PROBE_ENABLED] ?: true,
      pingProbeHttps = prefs[Keys.PING_PROBE_HTTPS] ?: false,
      pingWriteToLogs = prefs[Keys.PING_WRITE_TO_LOGS] ?: true,
      keepalive = prefs[Keys.KEEPALIVE] ?: "Balanced",
      splitTunnelEnabled = splitMode != "Off",
      splitTunnelMode = splitMode,
      splitTunnelPackages = prefs[Keys.SPLIT_TUNNEL_PACKAGES] ?: emptySet(),
      directBlockRule = prefs[Keys.DIRECT_BLOCK_RULE] ?: if (parsedRules.isEmpty()) "None" else "${parsedRules.size} rules",
      routeRules = parsedRules,
      tlsMuxMode = prefs[Keys.TLS_MUX_MODE] ?: "Custom",
      tlsFragmentation = prefs[Keys.TLS_FRAGMENTATION] ?: true,
      connectionMux = prefs[Keys.CONNECTION_MUX] ?: true,
      legacyOvpn3 = prefs[Keys.LEGACY_OVPN3] ?: false,
      remoteFeedUrl = prefs[Keys.REMOTE_FEED_URL]?.takeIf { it.isNotBlank() } ?: TunnelSettings.DEFAULT_REMOTE_FEED_URL,
      telegramUrl = prefs[Keys.TELEGRAM_URL] ?: "https://t.me/NexoraZone45",
      announcementTitle = prefs[Keys.ANNOUNCEMENT_TITLE] ?: "Announcement",
      announcementBody = prefs[Keys.ANNOUNCEMENT_BODY]
        ?: "সবাই আমাদের টেলিগ্রাম এ জয়েন থাকেন।\nযে কোন আপডেট তারাতারি পাবেন।",
      announcementIntervalHours = (prefs[Keys.ANNOUNCEMENT_INTERVAL_HOURS] ?: 24).coerceAtLeast(1),
      lastAnnouncementShownAtMs = (prefs[Keys.LAST_ANNOUNCEMENT_SHOWN_AT_MS] ?: 0L).coerceAtLeast(0L),
      hideAnnouncement = prefs[Keys.HIDE_ANNOUNCEMENT] ?: false,
      adminPin = prefs[Keys.ADMIN_PIN] ?: "2026",
      selectedConfigId = prefs[Keys.SELECTED_CONFIG_ID] ?: "",
      autoHideExpired = prefs[Keys.AUTO_HIDE_EXPIRED] ?: false,
      approvedHardwareIds = prefs[Keys.APPROVED_HARDWARE_IDS] ?: emptySet(),
    )
  }

  val settingsFlow: Flow<TunnelSettings> = context.nexoraDataStore.data.map(::mapPrefs)

  suspend fun update(transform: (TunnelSettings) -> TunnelSettings) {
    context.nexoraDataStore.edit { prefs ->
      val current = mapPrefs(prefs)
      val next = transform(current)
      val effectiveSplitMode = if (next.splitTunnelMode in listOf("Off", "Exclude", "Only these")) {
        next.splitTunnelMode
      } else {
        if (next.splitTunnelEnabled) "Exclude" else "Off"
      }
      prefs[Keys.WAKE_LOCK] = next.wakeLock
      prefs[Keys.AUTO_RECONNECT] = next.autoReconnect
      prefs[Keys.KILL_SWITCH] = next.killSwitch
      prefs[Keys.BYPASS_LAN] = next.bypassLan
      prefs[Keys.DARK_THEME] = next.darkTheme
      prefs[Keys.WALLPAPER_MODE] = next.wallpaperMode
      prefs[Keys.WALLPAPER_URI] = next.wallpaperUri
      prefs[Keys.WALLPAPER_DIM] = next.wallpaperDim
      prefs[Keys.WALLPAPER_BLUR] = next.wallpaperBlur
      prefs[Keys.WALLPAPER_CARD_OPACITY] = next.wallpaperCardOpacity
      prefs[Keys.MTU] = next.mtu.coerceIn(576, 1500)
      prefs[Keys.DNS_SERVERS] = next.dnsServers
      prefs[Keys.PING_TARGET] = next.pingTarget
      prefs[Keys.PING_PROBE_ENABLED] = next.pingProbeEnabled
      prefs[Keys.PING_PROBE_HTTPS] = next.pingProbeHttps
      prefs[Keys.PING_WRITE_TO_LOGS] = next.pingWriteToLogs
      prefs[Keys.KEEPALIVE] = next.keepalive
      prefs[Keys.SPLIT_TUNNEL_ENABLED] = effectiveSplitMode != "Off"
      prefs[Keys.SPLIT_TUNNEL_MODE] = effectiveSplitMode
      prefs[Keys.SPLIT_TUNNEL_PACKAGES] = next.splitTunnelPackages
      prefs[Keys.DIRECT_BLOCK_RULE] = next.directBlockRule
      prefs[Keys.ROUTE_RULES_JSON] = serializeRouteRules(next.routeRules)
      prefs[Keys.TLS_MUX_MODE] = next.tlsMuxMode
      prefs[Keys.TLS_FRAGMENTATION] = next.tlsFragmentation
      prefs[Keys.CONNECTION_MUX] = next.connectionMux
      prefs[Keys.LEGACY_OVPN3] = next.legacyOvpn3
      prefs[Keys.REMOTE_FEED_URL] = next.remoteFeedUrl
      prefs[Keys.TELEGRAM_URL] = next.telegramUrl
      prefs[Keys.ANNOUNCEMENT_TITLE] = next.announcementTitle
      prefs[Keys.ANNOUNCEMENT_BODY] = next.announcementBody
      prefs[Keys.ANNOUNCEMENT_INTERVAL_HOURS] = next.announcementIntervalHours.coerceAtLeast(1)
      prefs[Keys.LAST_ANNOUNCEMENT_SHOWN_AT_MS] = next.lastAnnouncementShownAtMs.coerceAtLeast(0L)
      prefs[Keys.HIDE_ANNOUNCEMENT] = next.hideAnnouncement
      prefs[Keys.ADMIN_PIN] = next.adminPin
      prefs[Keys.SELECTED_CONFIG_ID] = next.selectedConfigId
      prefs[Keys.AUTO_HIDE_EXPIRED] = next.autoHideExpired
      prefs[Keys.APPROVED_HARDWARE_IDS] = next.approvedHardwareIds
    }
  }
}
