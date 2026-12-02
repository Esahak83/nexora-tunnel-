package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TunnelCategory {
  MY_CONFIGS,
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
  val category: String = TunnelCategory.MY_CONFIGS.name,
  val protocolEngine: String = ProtocolEngine.SSH.name,
  val subProtocol: String = "SSH",
  val host: String = "",
  val port: Int = 443,
  val uuid: String = "",
  val sshUsername: String = "",
  val sshPassword: String = "",
  val sshCompression: Boolean = false,
  val ovpnProfileText: String = "",
  val ovpnRequiresAuth: Boolean = false,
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
  val dnsResolver: String = "1.1.1.1:53",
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

  fun validateForConnect(): String? {
    if (isExpired()) return "Selected configuration has expired"
    if (tunnelOverDns) {
      val ns = slowDnsNameserver.trim().trimEnd('.')
      if (ns.isBlank() || !ns.contains(".")) {
        return "Invalid SlowDNS Nameserver (NS)"
      }
      val key = slowDnsPublicKey.replace(Regex("[\\s:]+"), "")
      if (key.length != 64 || !key.matches(Regex("^[0-9a-fA-F]{64}$"))) {
        return "SlowDNS Public Key must be 64 hex characters"
      }
      val rawResolver = dnsResolver.trim()
      val resolverIp = rawResolver.substringBefore(":").trim()
      if (resolverIp.isBlank()) {
        return "DNS Resolver is required for SlowDNS"
      }
      if (rawResolver.contains(":")) {
        val rPort = rawResolver.substringAfter(":").trim().toIntOrNull()
        if (rPort == null || rPort !in 1..65535) {
          return "DNS Resolver port must be 1–65535"
        }
      }
    }
    if (!tunnelOverDns && useProxy) {
      if (proxyHost.trim().isBlank()) return "Proxy IP / Host is required"
      if (proxyPort !in 1..65535) return "Proxy Port must be 1–65535"
    }
    return when (protocolEngine) {
      ProtocolEngine.V2RAY.name -> {
        when {
          !tunnelOverDns && host.trim().isBlank() -> "V2Ray Server Address is required"
          !tunnelOverDns && port !in 1..65535 -> "V2Ray Port must be 1–65535"
          uuid.trim().length < 8 -> "Valid V2Ray UUID is required"
          else -> null
        }
      }
      ProtocolEngine.OPENVPN.name -> {
        val hasProfileRemote = ovpnProfileText.contains("remote ", ignoreCase = true)
        when {
          !hasProfileRemote && !tunnelOverDns && host.trim().isBlank() -> "Valid .ovpn profile or remote host is required"
          ovpnRequiresAuth && sshUsername.trim().isBlank() -> "OpenVPN username is required"
          else -> null
        }
      }
      else -> {
        when {
          !tunnelOverDns && host.trim().isBlank() -> "SSH Host / IP is required"
          !tunnelOverDns && port !in 1..65535 -> "SSH Port must be 1–65535"
          sshUsername.trim().isBlank() -> "SSH Username is required"
          else -> null
        }
      }
    }
  }

  fun displayEndpoint(): String {
    if (tunnelOverDns) {
      val ns = slowDnsNameserver.ifBlank { host }.ifBlank { "not configured" }
      val res = dnsResolver.ifBlank { "8.8.8.8:53" }
      return "$ns via $res"
    }
    val effectiveHost = host.ifBlank { "not configured" }
    return "$effectiveHost:$port"
  }

  fun protocolChips(): List<String> {
    val chips = mutableListOf<String>()
    val baseProto = when (protocolEngine) {
      ProtocolEngine.V2RAY.name -> subProtocol.ifBlank { "VLESS" }
      ProtocolEngine.OPENVPN.name -> "OVPN"
      else -> "SSH"
    }
    chips += baseProto
    chips += if (tunnelOverDns && network.equals("TCP", ignoreCase = true)) "UDP" else network
    if (tunnelOverDns) {
      chips += "DNSTT"
    } else {
      when {
        useProxy && useCustomPayload -> chips += "Proxy+HTTP"
        useCustomPayload -> chips += "Payload"
        security.equals("TLS", ignoreCase = true) || security.equals("SSL", ignoreCase = true) ->
          chips += security.uppercase()
        sni.isNotBlank() -> chips += "SNI"
      }
    }
    return chips.distinct()
  }

  fun primarySummaryLabel(): String {
    return when {
      tunnelOverDns -> "DNSTT"
      useCustomPayload -> "HTTP"
      security.equals("TLS", true) || security.equals("SSL", true) -> security.uppercase()
      else -> subProtocol.ifBlank { protocolEngine }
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

enum class RouteAction(val label: String) {
  DIRECT("Direct"),
  BLOCK("Block"),
}

data class RouteRule(
  val id: String = UUID.randomUUID().toString(),
  val match: String,
  val action: RouteAction = RouteAction.DIRECT,
)

data class TunnelSettings(
  val wakeLock: Boolean = true,
  val autoReconnect: Boolean = true,
  val killSwitch: Boolean = false,
  val bypassLan: Boolean = true,
  val darkTheme: Boolean = true,
  val wallpaperMode: String = "Off",
  val wallpaperUri: String = "",
  val wallpaperDim: Float = 0.35f,
  val wallpaperBlur: Float = 0f,
  val wallpaperCardOpacity: Float = 0.55f,
  val mtu: Int = 1500,
  val dnsServers: String = "8.8.8.8, 8.8.4.4, 1.1.1.1",
  val pingTarget: String = "Default",
  val pingProbeEnabled: Boolean = true,
  val pingProbeHttps: Boolean = false,
  val pingWriteToLogs: Boolean = true,
  val keepalive: String = "Balanced",
  val splitTunnelEnabled: Boolean = false,
  val splitTunnelMode: String = "Off",
  val splitTunnelPackages: Set<String> = emptySet(),
  val directBlockRule: String = "None",
  val routeRules: List<RouteRule> = emptyList(),
  val tlsMuxMode: String = "Custom",
  val tlsFragmentation: Boolean = true,
  val connectionMux: Boolean = true,
  val legacyOvpn3: Boolean = false,
  val remoteFeedUrl: String = DEFAULT_REMOTE_FEED_URL,
  val telegramUrl: String = "https://t.me/NexoraZone45",
  val announcementTitle: String = "Announcement",
  val announcementBody: String = "সবাই আমাদের টেলিগ্রাম এ জয়েন থাকেন।\nযে কোন আপডেট তারাতারি পাবেন।",
  val hideAnnouncement: Boolean = false,
  val adminPin: String = "2026",
  val selectedConfigId: String = "",
  val autoHideExpired: Boolean = false,
) {
  companion object {
    const val DEFAULT_REMOTE_FEED_URL =
      "https://raw.githubusercontent.com/Esahak83/nexora-servers/main/configs.json"
  }
}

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
  val appLabel: String = "NEXORA TUNNEL v${com.example.BuildConfig.VERSION_NAME}",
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
