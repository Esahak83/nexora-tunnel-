package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TunnelCategory {
  TUNNELS,
  VIP,
}

enum class ProtocolEngine(val displayName: String) {
  V2RAY("V2Ray"),
  SSH("SSH"),
  OPENVPN("OpenVPN"),
}

@Entity(tableName = "tunnel_configs")
data class TunnelConfig(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String,
  val description: String = "",
  val countryCode: String = "BD",
  val countryGroup: String = "BD CONFIGS",
  val category: String = TunnelCategory.TUNNELS.name,
  val protocolEngine: String = ProtocolEngine.SSH.name,
  val subProtocol: String = "SSH",
  val host: String = "",
  val port: Int = 443,
  val uuid: String = "",
  val sshUsername: String = "",
  val sshPassword: String = "",
  val network: String = "TCP",
  val security: String = "None",
  val sni: String = "",
  val flow: String = "",
  val useOfficialServer: Boolean = false,
  val useCustomPayload: Boolean = false,
  val customPayload: String = "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
  val useProxy: Boolean = false,
  val proxyHost: String = "",
  val proxyPort: Int = 8080,
  val tunnelOverDns: Boolean = false,
  val slowDnsNameserver: String = "",
  val slowDnsPublicKey: String = "",
  val dnsResolver: String = "1.1.1.1",
  val expiresAtMillis: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
  val lastPingMs: Int? = null,
  val isDefault: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return expiresAtMillis in 1 until nowMillis
  }

  fun remainingMillis(nowMillis: Long = System.currentTimeMillis()): Long {
    return (expiresAtMillis - nowMillis).coerceAtLeast(0L)
  }

  fun protocolChips(): List<String> {
    val chips = mutableListOf<String>()
    if (tunnelOverDns) chips += "SLOWDNS" else chips += subProtocol
    chips += network
    when {
      useProxy && useCustomPayload -> chips += "Proxy+Payload"
      useCustomPayload -> chips += "Payload"
      security.equals("TLS", ignoreCase = true) || security.equals("SSL", ignoreCase = true) ->
        chips += "SSL"
      sni.isNotBlank() -> chips += "SNI"
    }
    return chips.distinct()
  }

  fun primarySummaryLabel(): String {
    return when {
      tunnelOverDns -> "SLOWDNS"
      useCustomPayload -> "HTTP"
      security.equals("TLS", true) || security.equals("SSL", true) -> "SSL"
      else -> subProtocol
    }
  }
}

@Entity(tableName = "connection_history")
data class ConnectionSession(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val configName: String,
  val protocolLabel: String,
  val startedAtMillis: Long,
  val durationSeconds: Long,
  val bytesIn: Long,
  val bytesOut: Long,
  val avgPingMs: Int,
)

data class TunnelSettings(
  val wakeLock: Boolean = true,
  val autoReconnect: Boolean = true,
  val killSwitch: Boolean = false,
  val bypassLan: Boolean = true,
  val darkTheme: Boolean = true,
  val wallpaperMode: String = "Off",
  val mtu: Int = 1500,
  val dnsServers: String = "8.8.8.8, 8.8.4.4, 1.1.1.1",
  val pingTarget: String = "Default",
  val keepalive: String = "Balanced",
  val splitTunnelEnabled: Boolean = false,
  val splitTunnelPackages: Set<String> = emptySet(),
  val directBlockRule: String = "None",
  val tlsMuxMode: String = "Custom",
  val remoteFeedUrl: String = "",
  val telegramUrl: String = "https://t.me/NexoraZone45",
  val announcementTitle: String = "Announcement",
  val announcementBody: String = "সবাই আমাদের টেলিগ্রাম এ জয়েন থাকেন।\nযে কোন আপডেট তারাতারি পাবেন।",
  val adminPin: String = "2026",
  val selectedConfigId: String = "",
  val autoHideExpired: Boolean = false,
)

enum class ConnectionStatus {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
  ERROR,
}

data class LogEntry(
  val timestamp: String,
  val message: String,
  val isError: Boolean = false,
  val isHighlight: Boolean = false,
)

data class DeviceSessionInfo(
  val appLabel: String = "NEXORA TUNNEL v1.0.57",
  val systemInfo: String = "",
  val localIps: String = "Detecting...",
  val publicIp: String = "--",
  val location: String = "--",
  val isp: String = "--",
)

data class FetchConsoleLine(
  val label: String,
  val hash: String,
)

data class FetchingModalState(
  val visible: Boolean = false,
  val lines: List<FetchConsoleLine> = emptyList(),
  val progress: Float = 0f,
  val statusMessage: String = "",
  val finished: Boolean = false,
)
