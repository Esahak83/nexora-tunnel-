package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore by preferencesDataStore(name = "nexora_settings")

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val WAKE_LOCK = booleanPreferencesKey("wake_lock")
    val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
    val KILL_SWITCH = booleanPreferencesKey("kill_switch")
    val BYPASS_LAN = booleanPreferencesKey("bypass_lan")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
    val MTU = intPreferencesKey("mtu")
    val DNS_SERVERS = stringPreferencesKey("dns_servers")
    val PING_TARGET = stringPreferencesKey("ping_target")
    val KEEPALIVE = stringPreferencesKey("keepalive")
    val SPLIT_TUNNEL_ENABLED = booleanPreferencesKey("split_tunnel_enabled")
    val SPLIT_TUNNEL_PACKAGES = stringSetPreferencesKey("split_tunnel_packages")
    val DIRECT_BLOCK_RULE = stringPreferencesKey("direct_block_rule")
    val TLS_MUX_MODE = stringPreferencesKey("tls_mux_mode")
    val REMOTE_FEED_URL = stringPreferencesKey("remote_feed_url")
    val TELEGRAM_URL = stringPreferencesKey("telegram_url")
    val ANNOUNCEMENT_TITLE = stringPreferencesKey("announcement_title")
    val ANNOUNCEMENT_BODY = stringPreferencesKey("announcement_body")
    val ADMIN_PIN = stringPreferencesKey("admin_pin")
    val SELECTED_CONFIG_ID = stringPreferencesKey("selected_config_id")
    val AUTO_HIDE_EXPIRED = booleanPreferencesKey("auto_hide_expired")
  }

  val settingsFlow: Flow<TunnelSettings> = context.nexoraDataStore.data.map { prefs ->
    TunnelSettings(
      wakeLock = prefs[Keys.WAKE_LOCK] ?: true,
      autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
      killSwitch = prefs[Keys.KILL_SWITCH] ?: false,
      bypassLan = prefs[Keys.BYPASS_LAN] ?: true,
      darkTheme = prefs[Keys.DARK_THEME] ?: true,
      wallpaperMode = prefs[Keys.WALLPAPER_MODE] ?: "Off",
      mtu = prefs[Keys.MTU] ?: 1500,
      dnsServers = prefs[Keys.DNS_SERVERS] ?: "8.8.8.8, 8.8.4.4, 1.1.1.1",
      pingTarget = prefs[Keys.PING_TARGET] ?: "Default",
      keepalive = prefs[Keys.KEEPALIVE] ?: "Balanced",
      splitTunnelEnabled = prefs[Keys.SPLIT_TUNNEL_ENABLED] ?: false,
      splitTunnelPackages = prefs[Keys.SPLIT_TUNNEL_PACKAGES] ?: emptySet(),
      directBlockRule = prefs[Keys.DIRECT_BLOCK_RULE] ?: "None",
      tlsMuxMode = prefs[Keys.TLS_MUX_MODE] ?: "Custom",
      remoteFeedUrl = prefs[Keys.REMOTE_FEED_URL] ?: "",
      telegramUrl = prefs[Keys.TELEGRAM_URL] ?: "https://t.me/NexoraZone45",
      announcementTitle = prefs[Keys.ANNOUNCEMENT_TITLE] ?: "Announcement",
      announcementBody = prefs[Keys.ANNOUNCEMENT_BODY]
        ?: "সবাই আমাদের টেলিগ্রাম এ জয়েন থাকেন।\nযে কোন আপডেট তারাতারি পাবেন।",
      adminPin = prefs[Keys.ADMIN_PIN] ?: "2026",
      selectedConfigId = prefs[Keys.SELECTED_CONFIG_ID] ?: "",
      autoHideExpired = prefs[Keys.AUTO_HIDE_EXPIRED] ?: false,
    )
  }

  suspend fun update(transform: (TunnelSettings) -> TunnelSettings) {
    context.nexoraDataStore.edit { prefs ->
      val current = TunnelSettings(
        wakeLock = prefs[Keys.WAKE_LOCK] ?: true,
        autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
        killSwitch = prefs[Keys.KILL_SWITCH] ?: false,
        bypassLan = prefs[Keys.BYPASS_LAN] ?: true,
        darkTheme = prefs[Keys.DARK_THEME] ?: true,
        wallpaperMode = prefs[Keys.WALLPAPER_MODE] ?: "Off",
        mtu = prefs[Keys.MTU] ?: 1500,
        dnsServers = prefs[Keys.DNS_SERVERS] ?: "8.8.8.8, 8.8.4.4, 1.1.1.1",
        pingTarget = prefs[Keys.PING_TARGET] ?: "Default",
        keepalive = prefs[Keys.KEEPALIVE] ?: "Balanced",
        splitTunnelEnabled = prefs[Keys.SPLIT_TUNNEL_ENABLED] ?: false,
        splitTunnelPackages = prefs[Keys.SPLIT_TUNNEL_PACKAGES] ?: emptySet(),
        directBlockRule = prefs[Keys.DIRECT_BLOCK_RULE] ?: "None",
        tlsMuxMode = prefs[Keys.TLS_MUX_MODE] ?: "Custom",
        remoteFeedUrl = prefs[Keys.REMOTE_FEED_URL] ?: "",
        telegramUrl = prefs[Keys.TELEGRAM_URL] ?: "https://t.me/NexoraZone45",
        announcementTitle = prefs[Keys.ANNOUNCEMENT_TITLE] ?: "Announcement",
        announcementBody = prefs[Keys.ANNOUNCEMENT_BODY]
          ?: "সবাই আমাদের টেলিগ্রাম এ জয়েন থাকেন।\nযে কোন আপডেট তারাতারি পাবেন।",
        adminPin = prefs[Keys.ADMIN_PIN] ?: "2026",
        selectedConfigId = prefs[Keys.SELECTED_CONFIG_ID] ?: "",
        autoHideExpired = prefs[Keys.AUTO_HIDE_EXPIRED] ?: false,
      )
      val next = transform(current)
      prefs[Keys.WAKE_LOCK] = next.wakeLock
      prefs[Keys.AUTO_RECONNECT] = next.autoReconnect
      prefs[Keys.KILL_SWITCH] = next.killSwitch
      prefs[Keys.BYPASS_LAN] = next.bypassLan
      prefs[Keys.DARK_THEME] = next.darkTheme
      prefs[Keys.WALLPAPER_MODE] = next.wallpaperMode
      prefs[Keys.MTU] = next.mtu
      prefs[Keys.DNS_SERVERS] = next.dnsServers
      prefs[Keys.PING_TARGET] = next.pingTarget
      prefs[Keys.KEEPALIVE] = next.keepalive
      prefs[Keys.SPLIT_TUNNEL_ENABLED] = next.splitTunnelEnabled
      prefs[Keys.SPLIT_TUNNEL_PACKAGES] = next.splitTunnelPackages
      prefs[Keys.DIRECT_BLOCK_RULE] = next.directBlockRule
      prefs[Keys.TLS_MUX_MODE] = next.tlsMuxMode
      prefs[Keys.REMOTE_FEED_URL] = next.remoteFeedUrl
      prefs[Keys.TELEGRAM_URL] = next.telegramUrl
      prefs[Keys.ANNOUNCEMENT_TITLE] = next.announcementTitle
      prefs[Keys.ANNOUNCEMENT_BODY] = next.announcementBody
      prefs[Keys.ADMIN_PIN] = next.adminPin
      prefs[Keys.SELECTED_CONFIG_ID] = next.selectedConfigId
      prefs[Keys.AUTO_HIDE_EXPIRED] = next.autoHideExpired
    }
  }
}
