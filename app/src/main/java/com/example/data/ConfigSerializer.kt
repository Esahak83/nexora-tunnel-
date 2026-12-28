package com.example.data

import android.net.Uri
import android.util.Base64
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class RemoteFeedPayload(
  val announcementTitle: String?,
  val announcementBody: String?,
  val telegramUrl: String?,
  val announcementIntervalHours: Int? = null,
  val approvedHardwareIds: Set<String>? = null,
  val configs: List<TunnelConfig>,
)

data class RemoteUpdatePlan(
  val configsChanged: Boolean,
  val latestConfigId: String?,
  val latestConfigName: String?,
)

data class RemoteFeedSyncResult(
  val payload: RemoteFeedPayload,
  val configsChanged: Boolean,
  val latestConfigId: String?,
  val latestConfigName: String?,
)

object ConfigSerializer {

  fun configToJson(config: TunnelConfig): JSONObject {
    return JSONObject().apply {
      put("id", config.id)
      put("name", config.name)
      put("description", config.description)
      put("countryCode", config.countryCode)
      put("countryGroup", config.countryGroup)
      put("category", config.category)
      put("protocolEngine", config.protocolEngine)
      put("subProtocol", config.subProtocol)
      put("host", config.host)
      put("port", config.port)
      put("uuid", config.uuid)
      put("sshUsername", config.sshUsername)
      put("sshPassword", config.sshPassword)
      put("sshCompression", config.sshCompression)
      put("ovpnProfileText", config.ovpnProfileText)
      put("ovpnRequiresAuth", config.ovpnRequiresAuth)
      put("network", config.network)
      put("security", config.security)
      put("sni", config.sni)
      put("flow", config.flow)
      put("useOfficialServer", config.useOfficialServer)
      put("officialServerId", config.officialServerId)
      put("tweakType", config.tweakType)
      put("useSni", config.useSni)
      put("useCustomPayload", config.useCustomPayload)
      put("customPayload", config.customPayload)
      put("enhancedPayload", config.enhancedPayload)
      put("useProxy", config.useProxy)
      put("proxyHost", config.proxyHost)
      put("proxyPort", config.proxyPort)
      put("proxyHeadersJson", config.proxyHeadersJson)
      put("alpn", config.alpn)
      put("tlsFingerprint", config.tlsFingerprint)
      put("allowInsecure", config.allowInsecure)
      put("tunnelOverDns", config.tunnelOverDns)
      put("slowDnsNameserver", config.slowDnsNameserver)
      put("slowDnsPublicKey", config.slowDnsPublicKey)
      put("dnsResolver", config.dnsResolver)
      put("expiresAtMillis", config.expiresAtMillis)
    }
  }

  fun jsonToConfig(obj: JSONObject, defaultCategory: String = TunnelCategory.TUNNELS.name): TunnelConfig {
    return TunnelConfig(
      id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
      name = obj.optString("name", "Imported Tunnel").ifBlank { "Imported Tunnel" },
      description = obj.optString("description", ""),
      countryCode = obj.optString("countryCode", "BD").ifBlank { "BD" },
      countryGroup = obj.optString("countryGroup", "IMPORTED CONFIGS").ifBlank { "IMPORTED CONFIGS" },
      category = obj.optString("category", defaultCategory).ifBlank { defaultCategory },
      protocolEngine = obj.optString("protocolEngine", ProtocolEngine.SSH.name),
      subProtocol = obj.optString("subProtocol", "SSH"),
      host = obj.optString("host", ""),
      port = obj.optInt("port", 443),
      uuid = obj.optString("uuid", ""),
      sshUsername = obj.optString("sshUsername", ""),
      sshPassword = obj.optString("sshPassword").ifBlank { obj.optString("password", "") },
      sshCompression = obj.optBoolean("sshCompression", false),
      ovpnProfileText = obj.optString("ovpnProfileText", ""),
      ovpnRequiresAuth = obj.optBoolean("ovpnRequiresAuth", false),
      network = obj.optString("network", "TCP"),
      security = obj.optString("security", "None"),
      sni = obj.optString("sni", ""),
      flow = obj.optString("flow", ""),
      useOfficialServer = obj.optBoolean("useOfficialServer", false),
      officialServerId = obj.optString("officialServerId", ""),
      tweakType = obj.optString("tweakType", OfficialTweakType.CLOUDFRONT.label)
        .ifBlank { OfficialTweakType.CLOUDFRONT.label },
      useSni = obj.optBoolean("useSni", false),
      useCustomPayload = obj.optBoolean("useCustomPayload", false),
      customPayload = obj.optString(
        "customPayload",
        "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
      ),
      enhancedPayload = obj.optBoolean("enhancedPayload", false),
      useProxy = obj.optBoolean("useProxy", false),
      proxyHost = obj.optString("proxyHost", ""),
      proxyPort = obj.optInt("proxyPort", 8080),
      proxyHeadersJson = run {
        val rawObj = obj.optJSONObject("proxyHeaders")
        if (rawObj != null) rawObj.toString()
        else obj.optString("proxyHeadersJson", "")
      },
      alpn = obj.optString("alpn", ""),
      tlsFingerprint = obj.optString("tlsFingerprint", "chrome").ifBlank { "chrome" },
      allowInsecure = obj.optBoolean("allowInsecure", false),
      tunnelOverDns = obj.optBoolean("tunnelOverDns", false),
      slowDnsNameserver = obj.optString("slowDnsNameserver", ""),
      slowDnsPublicKey = obj.optString("slowDnsPublicKey", ""),
      dnsResolver = obj.optString("dnsResolver", "1.1.1.1:53"),
      expiresAtMillis = obj.optLong(
        "expiresAtMillis",
        System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
      ),
      isLocked = obj.optBoolean("isLocked", false),
    )
  }

  fun exportFeedJson(configs: List<TunnelConfig>, settings: TunnelSettings): String {
    val root = JSONObject()
    root.put("app", "NEXORA TUNNEL")
    root.put("version", 1)
    root.put("announcementTitle", settings.announcementTitle)
    root.put("announcementBody", settings.announcementBody)
    root.put("announcementIntervalHours", settings.announcementIntervalHours.coerceAtLeast(1))
    root.put("telegramUrl", settings.telegramUrl)
    val approvedArr = JSONArray()
    settings.approvedHardwareIds
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .sorted()
      .forEach { approvedArr.put(it) }
    root.put("approvedHardwareIds", approvedArr)
    val array = JSONArray()
    configs.forEach { array.put(configToJson(it)) }
    root.put("configs", array)
    return root.toString(2)
  }

  fun exportSingleShareLink(config: TunnelConfig): String {
    val raw = configToJson(config).toString().toByteArray(Charsets.UTF_8)
    val encoded = Base64.encodeToString(raw, Base64.NO_WRAP or Base64.URL_SAFE)
    return "nexora://v1/$encoded"
  }

  fun parseRemoteFeed(rawJson: String): RemoteFeedPayload {
    fun normalizeRemoteCategory(cfg: TunnelConfig, index: Int, seenIds: MutableSet<String>): TunnelConfig {
      val cat = if (cfg.category == TunnelCategory.MY_CONFIGS.name || cfg.category.isBlank()) {
        TunnelCategory.TUNNELS.name
      } else {
        cfg.category
      }
      val group = if (cfg.countryGroup.equals("MY CONFIGS", ignoreCase = true) || cfg.countryGroup.isBlank()) {
        "SLOWDNS SERVERS"
      } else {
        cfg.countryGroup
      }
      var uniqueId = cfg.id.trim().ifBlank { "remote_${index + 1}" }
      if (!seenIds.add(uniqueId)) {
        var suffix = index + 1
        while (!seenIds.add("${uniqueId}_$suffix")) {
          suffix++
        }
        uniqueId = "${uniqueId}_$suffix"
      }
      return cfg.copy(id = uniqueId, category = cat, countryGroup = group)
    }

    val seenIds = mutableSetOf<String>()
    val trimmed = rawJson.trim()
    if (trimmed.startsWith("[")) {
      val arr = JSONArray(trimmed)
      val list = (0 until arr.length()).mapNotNull { idx ->
        arr.optJSONObject(idx)?.let { normalizeRemoteCategory(jsonToConfig(it, TunnelCategory.TUNNELS.name), idx, seenIds) }
      }
      return RemoteFeedPayload(null, null, null, null, null, list)
    }
    val obj = JSONObject(trimmed)
    val arr = obj.optJSONArray("configs") ?: JSONArray()
    val list = (0 until arr.length()).mapNotNull { idx ->
      arr.optJSONObject(idx)?.let { normalizeRemoteCategory(jsonToConfig(it, TunnelCategory.TUNNELS.name), idx, seenIds) }
    }
    val intervalHours = obj.optInt("announcementIntervalHours", 0).takeIf { it > 0 }
    val approvedIds: Set<String>? = when {
      obj.has("approvedHardwareIds") -> parseApprovedIdsArray(obj.optJSONArray("approvedHardwareIds"))
      obj.has("approvedDevices") -> parseApprovedIdsArray(obj.optJSONArray("approvedDevices"))
      else -> null
    }
    return RemoteFeedPayload(
      announcementTitle = obj.optString("announcementTitle").ifBlank { null },
      announcementBody = obj.optString("announcementBody").ifBlank { null },
      telegramUrl = obj.optString("telegramUrl").ifBlank { null },
      announcementIntervalHours = intervalHours,
      approvedHardwareIds = approvedIds,
      configs = list,
    )
  }

  private fun parseApprovedIdsArray(arr: JSONArray?): Set<String> {
    if (arr == null) return emptySet()
    val now = System.currentTimeMillis()
    val out = linkedSetOf<String>()
    for (i in 0 until arr.length()) {
      val item = arr.opt(i) ?: continue
      when (item) {
        is String -> {
          val id = item.trim()
          if (id.isNotEmpty()) out += id
        }
        is JSONObject -> {
          val expiresAt = item.optLong("expiresAtMillis", 0L)
          if (expiresAt > 0L && expiresAt < now) continue
          val hw = item.optString("hardwareId").ifBlank { item.optString("id") }.trim()
          val key = item.optString("deviceKey").trim()
          if (hw.isNotEmpty()) out += hw
          if (key.isNotEmpty()) out += key
        }
      }
    }
    return out
  }

  fun syncSignature(config: TunnelConfig): String {
    return listOf(
      config.id,
      config.name,
      config.description,
      config.countryCode,
      config.countryGroup,
      config.category,
      config.protocolEngine,
      config.subProtocol,
      config.host,
      config.port.toString(),
      config.uuid,
      config.sshUsername,
      config.sshPassword,
      config.sshCompression.toString(),
      config.ovpnProfileText,
      config.ovpnRequiresAuth.toString(),
      config.network,
      config.security,
      config.sni,
      config.flow,
      config.useOfficialServer.toString(),
      config.officialServerId,
      config.tweakType,
      config.useSni.toString(),
      config.useCustomPayload.toString(),
      config.customPayload,
      config.enhancedPayload.toString(),
      config.useProxy.toString(),
      config.proxyHost,
      config.proxyPort.toString(),
      config.proxyHeadersJson,
      config.alpn,
      config.tlsFingerprint,
      config.allowInsecure.toString(),
      config.tunnelOverDns.toString(),
      config.slowDnsNameserver,
      config.slowDnsPublicKey,
      config.dnsResolver,
      config.expiresAtMillis.toString(),
    ).joinToString("|")
  }

  fun evaluateRemoteFeedUpdate(
    prevRemote: List<TunnelConfig>,
    newRemote: List<TunnelConfig>,
    nowMillis: Long = System.currentTimeMillis(),
  ): RemoteUpdatePlan {
    if (newRemote.isEmpty()) {
      return RemoteUpdatePlan(configsChanged = false, latestConfigId = null, latestConfigName = null)
    }
    val prevIds = prevRemote.map { it.id }.toSet()
    val prevById = prevRemote.associateBy { it.id }
    val prevSignatures = prevRemote.map(::syncSignature)
    val newSignatures = newRemote.map(::syncSignature)
    val configsChanged = prevSignatures != newSignatures

    val candidates = newRemote.filter { !it.isExpired(nowMillis) }.ifEmpty { newRemote }
    val added = candidates.filter { it.id !in prevIds }
    val latest = when {
      added.isNotEmpty() -> {
        if (candidates.first().id !in prevIds) candidates.first() else added.last()
      }
      configsChanged -> {
        candidates.firstOrNull { cfg ->
          val old = prevById[cfg.id]
          old == null || syncSignature(old) != syncSignature(cfg)
        } ?: candidates.first()
      }
      else -> candidates.first()
    }
    return RemoteUpdatePlan(
      configsChanged = configsChanged,
      latestConfigId = latest.id,
      latestConfigName = latest.name,
    )
  }

  fun sanitizeImportInput(raw: String): String {
    return raw
      .replace("\uFEFF", "")
      .replace("\u200B", "")
      .replace("\u200C", "")
      .replace("\u200D", "")
      .replace("\u2060", "")
      .replace('\u00A0', ' ')
      .trim()
  }

  fun parseAnyImportedInput(input: String): List<TunnelConfig> {
    val text = sanitizeImportInput(input)
    if (text.isBlank()) return emptyList()

    if (text.startsWith("nexora://", ignoreCase = true)) {
      val payload = text.substringAfter("nexora://v1/", text.substringAfter("nexora://"))
      val decoded = String(
        Base64.decode(payload.trim(), Base64.URL_SAFE or Base64.DEFAULT),
        Charsets.UTF_8,
      )
      return parseAnyImportedInput(decoded)
    }

    val jsonBlocks = extractTopLevelJsonBlocks(text)
    if (jsonBlocks.isNotEmpty()) {
      val parsedAll = mutableListOf<TunnelConfig>()
      val seenSignatures = mutableSetOf<String>()
      var lastError: Exception? = null
      for (block in jsonBlocks) {
        val normalizedJson = block
          .replace('\u201C', '"')
          .replace('\u201D', '"')
        try {
          val configs = if (normalizedJson.startsWith("{")) {
            val rootObj = JSONObject(normalizedJson)
            when {
              rootObj.has("configs") ->
                parseRemoteFeed(normalizedJson).configs.map { it.copy(category = TunnelCategory.MY_CONFIGS.name) }
              isXrayOrNetModJson(rootObj) ->
                listOf(parseXrayOrNetModJson(rootObj))
              else -> {
                val generic = jsonToConfig(rootObj, TunnelCategory.MY_CONFIGS.name)
                if (generic.host.isBlank() && generic.slowDnsNameserver.isBlank() && generic.ovpnProfileText.isBlank()) {
                  throw IllegalArgumentException("Unrecognized JSON config: missing server host or Xray outbounds")
                }
                listOf(generic.copy(category = TunnelCategory.MY_CONFIGS.name))
              }
            }
          } else {
            parseRemoteFeed(normalizedJson).configs.map { it.copy(category = TunnelCategory.MY_CONFIGS.name) }
          }
          for (cfg in configs) {
            val sig = syncSignature(cfg.copy(id = ""))
            if (seenSignatures.add(sig)) {
              parsedAll += cfg
            }
          }
        } catch (err: Exception) {
          lastError = err
        }
      }
      if (parsedAll.isNotEmpty()) return parsedAll
      throw IllegalArgumentException(
        "Invalid JSON format: ${lastError?.localizedMessage ?: "syntax error"}",
      )
    }

    if (text.startsWith("trojan://", ignoreCase = true)) {
      return listOf(parseTrojanUri(text))
    }

    if (text.startsWith("vless://", ignoreCase = true)) {
      return listOf(parseVlessUri(text))
    }

    if (text.startsWith("vmess://", ignoreCase = true)) {
      return listOf(parseVmessUri(text))
    }

    if (text.contains("remote ", ignoreCase = true) || text.contains("<ca>", ignoreCase = true)) {
      return listOf(parseOvpnText(text))
    }

    throw IllegalArgumentException("Unsupported config format. Use nexora://, JSON, Xray/NetMod JSON, trojan://, vless://, vmess://, or .ovpn")
  }

  private fun extractTopLevelJsonBlocks(text: String): List<String> {
    val trimmed = sanitizeImportInput(text)
    if (trimmed.startsWith("[")) return listOf(trimmed)

    val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    val match = fenceRegex.find(trimmed)
    val candidate = match?.groupValues?.getOrNull(1)?.let(::sanitizeImportInput) ?: trimmed
    if (candidate.startsWith("[")) return listOf(candidate)

    val blocks = mutableListOf<String>()
    var i = 0
    while (i < candidate.length) {
      val startIdx = candidate.indexOf('{', i)
      if (startIdx < 0) break
      var depth = 0
      var inString = false
      var escaped = false
      var endIdx = -1
      for (j in startIdx until candidate.length) {
        val ch = candidate[j]
        if (escaped) {
          escaped = false
          continue
        }
        if (inString) {
          if (ch == '\\') escaped = true
          else if (ch == '"') inString = false
          continue
        }
        when (ch) {
          '"' -> inString = true
          '{' -> depth++
          '}' -> {
            depth--
            if (depth == 0) {
              endIdx = j
              break
            }
          }
        }
      }
      if (endIdx > startIdx) {
        blocks += candidate.substring(startIdx, endIdx + 1)
        i = endIdx + 1
      } else {
        // Unclosed JSON object: pass remainder so the caller reports a clear syntax error.
        blocks += candidate.substring(startIdx)
        break
      }
    }
    return blocks
  }

  private fun findNestedXrayObject(root: JSONObject): JSONObject? {
    if (root.has("outbounds")) return root
    val candidateKeys = listOf("Alpn", "alpn", "xray", "Xray", "config", "Config")
    val keyIterator = root.keys()
    val actualKeys = mutableListOf<String>()
    while (keyIterator.hasNext()) actualKeys += keyIterator.next()

    val orderedKeys = candidateKeys.filter { it in actualKeys } +
      actualKeys.filter { it !in candidateKeys }

    for (key in orderedKeys) {
      val value = root.opt(key) ?: continue
      when (value) {
        is JSONObject -> if (value.has("outbounds")) return value
        is String -> {
          val raw = sanitizeImportInput(value)
          if (raw.startsWith("{") && raw.contains("outbounds", ignoreCase = true)) {
            val parsed = runCatching { JSONObject(raw) }.getOrNull()
              ?: runCatching {
                JSONObject(raw.replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n"))
              }.getOrNull()
            if (parsed != null && parsed.has("outbounds")) return parsed
          }
        }
      }
    }
    return null
  }

  private fun isXrayOrNetModJson(obj: JSONObject): Boolean {
    return findNestedXrayObject(obj) != null
  }

  private fun parseXrayOrNetModJson(root: JSONObject): TunnelConfig {
    val xrayObj = findNestedXrayObject(root)
      ?: throw IllegalArgumentException("Xray/NetMod config is missing outbounds")
    val outbounds = xrayObj.optJSONArray("outbounds")
      ?: throw IllegalArgumentException("Xray config is missing outbounds")

    val outboundByTag = linkedMapOf<String, JSONObject>()
    var primaryOutbound: JSONObject? = null
    for (i in 0 until outbounds.length()) {
      val ob = outbounds.optJSONObject(i) ?: continue
      val tag = ob.optString("tag", "").trim()
      if (tag.isNotBlank()) outboundByTag[tag.lowercase()] = ob
      val proto = ob.optString("protocol", "").lowercase()
      if (proto == "trojan" || proto == "vless" || proto == "vmess") {
        if (tag.equals("proxy", ignoreCase = true) || primaryOutbound == null) {
          primaryOutbound = ob
        }
      }
    }
    val proxyOb = primaryOutbound
      ?: throw IllegalArgumentException("No supported trojan/vless/vmess outbound found in Xray config")

    val proto = proxyOb.optString("protocol", "trojan").uppercase()
    val settings = proxyOb.optJSONObject("settings") ?: JSONObject()
    val serverHost: String
    val serverPort: Int
    val trojanPass: String
    val uuidVal: String
    val flowVal: String

    when (proto) {
      "TROJAN" -> {
        val srv = settings.optJSONArray("servers")?.optJSONObject(0) ?: JSONObject()
        serverHost = srv.optString("address", "").trim()
        serverPort = srv.optInt("port", 443)
        trojanPass = srv.optString("password", "")
        uuidVal = ""
        flowVal = ""
      }
      else -> {
        val vnext = settings.optJSONArray("vnext")?.optJSONObject(0) ?: JSONObject()
        val user = vnext.optJSONArray("users")?.optJSONObject(0) ?: JSONObject()
        serverHost = vnext.optString("address", "").trim()
        serverPort = vnext.optInt("port", 443)
        trojanPass = ""
        uuidVal = user.optString("id", "")
        flowVal = user.optString("flow", "")
      }
    }

    if (serverHost.isBlank()) {
      throw IllegalArgumentException("Xray $proto server address is missing")
    }

    val stream = proxyOb.optJSONObject("streamSettings") ?: JSONObject()
    val network = stream.optString("network", "tcp").uppercase().ifBlank { "TCP" }
    val rawSecurity = stream.optString("security", "none").uppercase().ifBlank { "NONE" }
    val security = if (rawSecurity == "NONE") "None" else rawSecurity
    val tlsSettings = stream.optJSONObject("tlsSettings") ?: stream.optJSONObject("realitySettings")
    val sni = tlsSettings?.optString("serverName", "").orEmpty().ifBlank { serverHost }
    val alpn = when (val rawAlpn = tlsSettings?.opt("alpn")) {
      is JSONArray -> (0 until rawAlpn.length())
        .mapNotNull { rawAlpn.optString(it).trim().takeIf(String::isNotEmpty) }
        .joinToString(",")
      is String -> rawAlpn.trim()
      else -> ""
    }
    val fingerprint = tlsSettings?.optString("fingerprint", "chrome").orEmpty().ifBlank { "chrome" }
    val allowInsecure = tlsSettings?.optBoolean("allowInsecure", false) ?: false

    var useProxy = false
    var proxyHost = ""
    var proxyPort = 8080
    var proxyHeadersJson = ""
    val chainTag = proxyOb.optJSONObject("proxySettings")?.optString("tag", "").orEmpty().trim()
    if (chainTag.isNotBlank()) {
      val chainOb = outboundByTag[chainTag.lowercase()]
      if (chainOb != null && chainOb.optString("protocol", "").equals("http", ignoreCase = true)) {
        val chainSettings = chainOb.optJSONObject("settings") ?: JSONObject()
        val httpSrv = chainSettings.optJSONArray("servers")?.optJSONObject(0)
        val pHost = httpSrv?.optString("address", "").orEmpty().trim()
        if (pHost.isNotBlank()) {
          useProxy = true
          proxyHost = pHost
          proxyPort = httpSrv?.optInt("port", 8080) ?: 8080
          val headersObj = chainSettings.optJSONObject("headers")
          if (headersObj != null && headersObj.length() > 0) {
            proxyHeadersJson = headersObj.toString()
          }
        }
      }
    }

    val remarks = xrayObj.optString("remarks", "").trim()
      .ifBlank { root.optString("remarks", "").trim() }
      .ifBlank { root.optString("name", "").trim() }
    val displayName = remarks.ifBlank {
      val label = if (proto == "TROJAN") "Trojan" else proto
      if (useProxy) "$label Proxy ${serverHost.ifBlank { "Server" }}" else "$label ${serverHost.ifBlank { "Server" }}"
    }

    return TunnelConfig(
      name = displayName,
      description = buildString {
        append("Xray • $proto • $network")
        if (useProxy) append(" + Proxy")
      },
      countryCode = "SG",
      countryGroup = "MY CONFIGS",
      category = TunnelCategory.MY_CONFIGS.name,
      protocolEngine = ProtocolEngine.V2RAY.name,
      subProtocol = proto,
      host = serverHost,
      port = serverPort,
      uuid = uuidVal,
      sshPassword = trojanPass,
      network = network,
      security = security,
      sni = sni,
      flow = flowVal,
      useSni = security != "None",
      useProxy = useProxy,
      proxyHost = proxyHost,
      proxyPort = proxyPort,
      proxyHeadersJson = proxyHeadersJson,
      alpn = alpn,
      tlsFingerprint = fingerprint,
      allowInsecure = allowInsecure,
    )
  }

  private fun parseTrojanUri(uriText: String): TunnelConfig {
    val uri = Uri.parse(uriText)
    val password = Uri.decode(uri.userInfo.orEmpty())
    val host = uri.host.orEmpty()
    val port = if (uri.port > 0) uri.port else 443
    val rawSec = uri.getQueryParameter("security")?.uppercase() ?: "TLS"
    val security = if (rawSec == "NONE") "None" else rawSec
    val network = uri.getQueryParameter("type")?.uppercase() ?: "TCP"
    val sni = uri.getQueryParameter("sni")?.ifBlank { null }
      ?: uri.getQueryParameter("peer")?.ifBlank { null }
      ?: host
    val alpn = uri.getQueryParameter("alpn").orEmpty()
    val fp = uri.getQueryParameter("fp").orEmpty().ifBlank { "chrome" }
    val allowInsecureRaw = uri.getQueryParameter("allowInsecure").orEmpty().lowercase()
    val allowInsecure = allowInsecureRaw == "1" || allowInsecureRaw == "true"
    val name = uri.fragment?.let { Uri.decode(it) }?.takeIf { it.isNotBlank() }
      ?: "Trojan ${host.ifBlank { "Server" }}"
    return TunnelConfig(
      name = name,
      description = "Trojan • $network${if (security != "None") " • $security" else ""}",
      countryCode = "SG",
      countryGroup = "MY CONFIGS",
      category = TunnelCategory.MY_CONFIGS.name,
      protocolEngine = ProtocolEngine.V2RAY.name,
      subProtocol = "TROJAN",
      host = host,
      port = port,
      sshPassword = password,
      network = network,
      security = security,
      sni = sni,
      useSni = security != "None",
      alpn = alpn,
      tlsFingerprint = fp,
      allowInsecure = allowInsecure,
    )
  }

  fun formatProxyHeadersForEditor(headersJson: String): String {
    val raw = headersJson.trim()
    if (raw.isBlank()) return ""
    return runCatching {
      val obj = JSONObject(raw)
      val lines = mutableListOf<String>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        lines += "$k: ${obj.optString(k, "")}"
      }
      lines.joinToString("\n")
    }.getOrDefault(raw)
  }

  fun parseProxyHeadersToJson(editorText: String): String {
    val raw = editorText.trim()
    if (raw.isBlank()) return ""
    if (raw.startsWith("{")) {
      return runCatching { JSONObject(raw).toString() }.getOrDefault(raw)
    }
    val obj = JSONObject()
    raw.lineSequence().forEach { line ->
      val idx = line.indexOf(':')
      if (idx > 0) {
        val key = line.substring(0, idx).trim()
        val value = line.substring(idx + 1).trim()
        if (key.isNotEmpty()) {
          obj.put(key, value)
        }
      }
    }
    return if (obj.length() > 0) obj.toString() else ""
  }

  private fun parseVlessUri(uriText: String): TunnelConfig {
    val uri = Uri.parse(uriText)
    val uuid = uri.userInfo ?: ""
    val host = uri.host ?: ""
    val port = if (uri.port > 0) uri.port else 443
    val rawSec = uri.getQueryParameter("security")?.uppercase() ?: "TLS"
    val security = if (rawSec == "NONE") "None" else rawSec
    val network = uri.getQueryParameter("type")?.uppercase() ?: "TCP"
    val sni = uri.getQueryParameter("sni") ?: host
    val flow = uri.getQueryParameter("flow") ?: ""
    val alpn = uri.getQueryParameter("alpn").orEmpty()
    val fp = uri.getQueryParameter("fp").orEmpty().ifBlank { "chrome" }
    val allowInsecureRaw = uri.getQueryParameter("allowInsecure").orEmpty().lowercase()
    val allowInsecure = allowInsecureRaw == "1" || allowInsecureRaw == "true"
    val name = uri.fragment?.let { Uri.decode(it) }?.takeIf { it.isNotBlank() }
      ?: "VLESS ${host.ifBlank { "Server" }}"
    return TunnelConfig(
      name = name,
      description = "Imported VLESS configuration",
      countryCode = "SG",
      countryGroup = "MY CONFIGS",
      category = TunnelCategory.MY_CONFIGS.name,
      protocolEngine = ProtocolEngine.V2RAY.name,
      subProtocol = "VLESS",
      host = host,
      port = port,
      uuid = uuid,
      network = network,
      security = security,
      sni = sni,
      flow = flow,
      useSni = security != "None",
      alpn = alpn,
      tlsFingerprint = fp,
      allowInsecure = allowInsecure,
    )
  }

  private fun parseVmessUri(uriText: String): TunnelConfig {
    val rawB64 = uriText.removePrefix("vmess://").trim()
    val decoded = String(Base64.decode(rawB64, Base64.DEFAULT), Charsets.UTF_8)
    val obj = JSONObject(decoded)
    val host = obj.optString("add", "")
    val port = obj.optString("port", "443").toIntOrNull() ?: 443
    val name = obj.optString("ps", "VMess $host").ifBlank { "VMess ${host.ifBlank { "Server" }}" }
    val rawSec = obj.optString("tls", "none").ifBlank { "None" }.uppercase()
    val security = if (rawSec == "NONE") "None" else rawSec
    return TunnelConfig(
      name = name,
      description = "Imported VMess configuration",
      countryCode = "SG",
      countryGroup = "MY CONFIGS",
      category = TunnelCategory.MY_CONFIGS.name,
      protocolEngine = ProtocolEngine.V2RAY.name,
      subProtocol = "VMESS",
      host = host,
      port = port,
      uuid = obj.optString("id", ""),
      network = obj.optString("net", "tcp").uppercase(),
      security = security,
      sni = obj.optString("sni", obj.optString("host", "")),
      useSni = security != "None",
      alpn = obj.optString("alpn", ""),
      tlsFingerprint = obj.optString("fp", "chrome").ifBlank { "chrome" },
    )
  }

  fun parseOvpnText(ovpn: String): TunnelConfig {
    val remoteLine = ovpn.lineSequence().firstOrNull { it.trim().startsWith("remote ") }?.trim()
    val parts = remoteLine?.split(Regex("\\s+")) ?: emptyList()
    val host = parts.getOrNull(1) ?: ""
    val port = parts.getOrNull(2)?.toIntOrNull() ?: 1194
    val proto = if (ovpn.contains("proto udp", ignoreCase = true) || parts.getOrNull(3).equals("udp", true)) "UDP" else "TCP"
    val requiresAuth = ovpn.contains("auth-user-pass", ignoreCase = true)
    return TunnelConfig(
      name = "OpenVPN ${host.ifBlank { "Profile" }}",
      description = "Imported .ovpn profile",
      countryCode = "BD",
      countryGroup = "MY CONFIGS",
      category = TunnelCategory.MY_CONFIGS.name,
      protocolEngine = ProtocolEngine.OPENVPN.name,
      subProtocol = "OVPN",
      host = host,
      port = port,
      ovpnProfileText = ovpn,
      ovpnRequiresAuth = requiresAuth,
      network = proto,
      security = "SSL",
    )
  }
}
