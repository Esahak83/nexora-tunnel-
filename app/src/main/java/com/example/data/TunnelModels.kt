package com.example.data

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

enum class OfficialTweakType(val label: String, val description: String) {
  CLOUDFRONT("CLOUDFRONT", "Cloudfront proxy payloads"),
  DIRECT("DIRECT", "Direct connection without inject payload"),
  DROPBEAR("DROPBEAR", "Dropbear SSH tunneling payload"),
  HTTP("HTTP", "Custom HTTP header injection payload"),
  INJECTED("INJECTED", "Multi-stage HTTP request injection"),
  SSL("SSL", "TLS / SNI handshake spoofing"),
}

data class TunnelConfig(
  val id: String = UUID.randomUUID().toString(),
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
  val officialServerId: String = "",
  val tweakType: String = OfficialTweakType.CLOUDFRONT.label,
  val useSni: Boolean = false,
  val useCustomPayload: Boolean = false,
  val customPayload: String = "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
  val enhancedPayload: Boolean = false,
  val useProxy: Boolean = false,
  val proxyHost: String = "",
  val proxyPort: Int = 8080,
  val proxyHeadersJson: String = "",
  val alpn: String = "",
  val tlsFingerprint: String = "chrome",
  val allowInsecure: Boolean = false,
  val tunnelOverDns: Boolean = false,
  val slowDnsNameserver: String = "",
  val slowDnsPublicKey: String = "",
  val dnsResolver: String = "1.1.1.1:53",
  val expiresAtMillis: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
  val lastPingMs: Int? = null,
  val isDefault: Boolean = false,
  val isLocked: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return expiresAtMillis in 1 until nowMillis
  }

  fun remainingMillis(nowMillis: Long = System.currentTimeMillis()): Long {
    return (expiresAtMillis - nowMillis).coerceAtLeast(0L)
  }

  fun findOfficialTarget(allConfigs: List<TunnelConfig>): TunnelConfig? {
    if (!useOfficialServer) return null
    val pool = allConfigs.filter { it.category != TunnelCategory.MY_CONFIGS.name }
    if (pool.isEmpty()) return null
    return pool.firstOrNull { officialServerId.isNotBlank() && it.id == officialServerId }
      ?: pool.firstOrNull { !it.isExpired() }
      ?: pool.firstOrNull()
  }

  fun requiresVipAccess(allConfigs: List<TunnelConfig>): Boolean {
    if (category == TunnelCategory.VIP.name) return true
    if (useOfficialServer) {
      val official = findOfficialTarget(allConfigs)
      if (official?.category == TunnelCategory.VIP.name) return true
    }
    return false
  }

  fun resolveOfficialServer(allConfigs: List<TunnelConfig>): TunnelConfig {
    if (!useOfficialServer) return this
    val target = findOfficialTarget(allConfigs) ?: return this
    val cleanTweak = tweakType.ifBlank { OfficialTweakType.CLOUDFRONT.label }
    val wantsSsl = useSni || cleanTweak.equals(OfficialTweakType.SSL.label, ignoreCase = true)
    val resolvedSni = when {
      useSni && sni.trim().isNotBlank() -> sni.trim()
      wantsSsl -> sni.trim().ifBlank { target.sni.ifBlank { target.host } }
      else -> target.sni
    }
    val resolvedSecurity = when {
      wantsSsl && target.protocolEngine == ProtocolEngine.V2RAY.name ->
        if (target.security.equals("None", ignoreCase = true)) "TLS" else target.security
      wantsSsl -> "SSL"
      else -> target.security
    }
    val effectiveProxyHost = if (useProxy) {
      val raw = proxyHost.trim()
      if (raw.isBlank() || raw.equals("[Default]", ignoreCase = true)) {
        target.proxyHost.ifBlank { target.host }
      } else {
        raw
      }
    } else {
      target.proxyHost
    }
    val effectiveProxyPort = if (useProxy) {
      proxyPort.coerceIn(1, 65535)
    } else {
      target.proxyPort
    }
    val effectiveUseProxy = if (useProxy) effectiveProxyHost.isNotBlank() else target.useProxy
    val effectiveUsePayload = when {
      useCustomPayload -> true
      cleanTweak.equals(OfficialTweakType.DIRECT.label, ignoreCase = true) -> false
      else -> target.useCustomPayload
    }
    val effectivePayload = if (useCustomPayload) customPayload else target.customPayload
    val hasExplicitTcpTweak = useSni || useCustomPayload ||
      (useProxy && proxyHost.trim().isNotBlank() && !proxyHost.trim().equals("[Default]", ignoreCase = true))
    val resolvedTunnelOverDns = if (target.tunnelOverDns && hasExplicitTcpTweak) false else target.tunnelOverDns

    return target.copy(
      id = id,
      name = name,
      description = description.ifBlank { target.description },
      category = category,
      countryGroup = countryGroup,
      security = resolvedSecurity,
      sni = resolvedSni,
      useOfficialServer = true,
      officialServerId = target.id,
      tweakType = cleanTweak,
      useSni = useSni,
      useCustomPayload = effectiveUsePayload,
      customPayload = effectivePayload,
      enhancedPayload = enhancedPayload,
      useProxy = effectiveUseProxy,
      proxyHost = effectiveProxyHost,
      proxyPort = effectiveProxyPort,
      tunnelOverDns = resolvedTunnelOverDns,
      isLocked = isLocked,
      createdAtMillis = createdAtMillis,
    )
  }

  fun validateForConnect(allConfigs: List<TunnelConfig> = emptyList()): String? {
    if (isExpired()) return "Selected configuration has expired"
    if (useOfficialServer) {
      if (useProxy && proxyHost.trim().isNotBlank() &&
        !proxyHost.trim().equals("[Default]", ignoreCase = true) && proxyPort !in 1..65535
      ) {
        return "Proxy Port must be 1–65535"
      }
      if (allConfigs.isNotEmpty()) {
        val target = findOfficialTarget(allConfigs)
          ?: return "Selected official server is unavailable — reload feed"
        return resolveOfficialServer(allConfigs).validateDirectFields()
      }
      if (officialServerId.isBlank()) {
        return "Select an official server to ride"
      }
      return null
    }
    return validateDirectFields()
  }

  private fun validateDirectFields(): String? {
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
      val cleanProxy = proxyHost.trim()
      if (cleanProxy.isBlank()) return "Proxy IP / Host is required"
      if (cleanProxy.count { it == ':' } == 1 && cleanProxy.substringAfter(':').all(Char::isDigit)) {
        return "Remove ':${cleanProxy.substringAfter(':')}' from Proxy Host — put the port in Proxy Port"
      }
      if (proxyPort !in 1..65535) return "Proxy Port must be 1–65535"
    }
    return when (protocolEngine) {
      ProtocolEngine.V2RAY.name -> {
        val isTrojan = subProtocol.equals("TROJAN", ignoreCase = true)
        val cleanHost = host.trim()
        when {
          !tunnelOverDns && cleanHost.isBlank() ->
            if (isTrojan) "Trojan Server Address is required" else "V2Ray Server Address is required"
          !tunnelOverDns && cleanHost.count { it == ':' } == 1 && cleanHost.substringAfter(':').all(Char::isDigit) ->
            "Remove ':${cleanHost.substringAfter(':')}' from Address — enter server domain (e.g. www.setabganj.info) here and put proxy IP:Port under Use Proxy"
          !tunnelOverDns && port !in 1..65535 ->
            if (isTrojan) "Trojan Port must be 1–65535" else "V2Ray Port must be 1–65535"
          isTrojan && sshPassword.trim().isBlank() && uuid.trim().isBlank() ->
            "Trojan Password is required"
          !isTrojan && uuid.trim().length < 8 -> "Valid V2Ray UUID is required"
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
    if (useOfficialServer) {
      val mode = tweakType.ifBlank { OfficialTweakType.CLOUDFRONT.label }
      return "Official Feed • $mode"
    }
    if (tunnelOverDns) {
      val ns = slowDnsNameserver.ifBlank { host }.ifBlank { "not configured" }
      val res = dnsResolver.ifBlank { "8.8.8.8:53" }
      return "$ns via $res"
    }
    val effectiveHost = host.ifBlank { "not configured" }
    return "$effectiveHost:$port"
  }

  fun protocolChips(): List<String> {
    if (useOfficialServer) {
      return buildList {
        add("OFFICIAL")
        add(tweakType.ifBlank { OfficialTweakType.CLOUDFRONT.label })
        when {
          useSni -> add("SNI")
          useCustomPayload -> add(if (enhancedPayload) "DPI+" else "PAYLOAD")
          useProxy -> add("PROXY")
        }
      }.distinct()
    }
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
        useProxy && (security.equals("TLS", ignoreCase = true) || security.equals("SSL", ignoreCase = true)) ->
          chips += "${security.uppercase()}+Proxy"
        useProxy -> chips += "Proxy"
        useCustomPayload -> chips += "Payload"
        security.equals("TLS", ignoreCase = true) || security.equals("SSL", ignoreCase = true) ->
          chips += security.uppercase()
        sni.isNotBlank() -> chips += "SNI"
      }
    }
    return chips.distinct()
  }

  fun primarySummaryLabel(): String {
    if (useOfficialServer) {
      return tweakType.ifBlank { OfficialTweakType.CLOUDFRONT.label }
    }
    return when {
      tunnelOverDns -> "DNSTT"
      useCustomPayload -> "HTTP"
      security.equals("TLS", true) || security.equals("SSL", true) -> security.uppercase()
      else -> subProtocol.ifBlank { protocolEngine }
    }
  }
}

data class ConnectionSession(
  val id: Long = 0,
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
  val announcementIntervalHours: Int = 24,
  val lastAnnouncementShownAtMs: Long = 0L,
  val hideAnnouncement: Boolean = false,
  val adminPin: String = "2026",
  val selectedConfigId: String = "",
  val autoHideExpired: Boolean = false,
  val approvedHardwareIds: Set<String> = emptySet(),
) {
  companion object {
    const val DEFAULT_REMOTE_FEED_URL =
      "https://raw.githubusercontent.com/Esahak83/nexora-servers/main/configs.json"
  }
}

object DeviceIdentity {
  fun getHardwareId(context: android.content.Context): String {
    val raw = runCatching {
      android.provider.Settings.Secure.getString(
        context.contentResolver,
        android.provider.Settings.Secure.ANDROID_ID,
      )
    }.getOrNull().orEmpty()
    val source = "nexora:${raw.ifBlank { "device" }}"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
      .digest(source.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(32)
  }

  fun getDeviceKey(hardwareId: String): String {
    return "NEXORA-${hardwareId.take(7).uppercase(java.util.Locale.US)}"
  }

  fun getDeviceSummary(): String {
    val brand = android.os.Build.MANUFACTURER.orEmpty().trim()
    val model = android.os.Build.MODEL.orEmpty().trim()
    val fullName = if (model.startsWith(brand, ignoreCase = true)) {
      model
    } else {
      "$brand $model".trim()
    }
    return "${fullName.ifBlank { "Android Device" }} (Android ${android.os.Build.VERSION.RELEASE ?: "?"})"
  }

  fun isVipApproved(approvedIds: Set<String>, hardwareId: String): Boolean {
    if (approvedIds.isEmpty()) return false
    val key = getDeviceKey(hardwareId)
    val normalizedApproved = approvedIds
      .map { it.trim().lowercase(java.util.Locale.US) }
      .filter { it.isNotEmpty() }
      .toSet()
    return hardwareId.trim().lowercase(java.util.Locale.US) in normalizedApproved ||
      key.lowercase(java.util.Locale.US) in normalizedApproved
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
