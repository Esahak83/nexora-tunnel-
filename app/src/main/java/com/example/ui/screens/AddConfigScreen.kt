package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConfigSerializer
import com.example.data.OfficialTweakType
import com.example.data.PayloadTemplates
import com.example.data.ProtocolEngine
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vpn.HandshakeDiagnosticResult
import com.example.vpn.ProtocolProbeEngine
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddConfigScreen(
  existingConfig: TunnelConfig?,
  officialServers: List<TunnelConfig> = emptyList(),
  allConfigs: List<TunnelConfig> = officialServers,
  onBack: () -> Unit,
  onSaveConfig: (TunnelConfig) -> Unit,
  onImportRawText: (String) -> Unit,
  onPickConfigFile: () -> Unit,
  onShowToast: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  fun readClipboardTextReliable(): String {
    val composeText = runCatching { clipboard.getText()?.text.orEmpty() }.getOrDefault("")
    if (composeText.isNotBlank()) return composeText
    return runCatching {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      val clipData = cm?.primaryClip
      if (clipData != null && clipData.itemCount > 0) {
        clipData.getItemAt(0).coerceToText(context)?.toString().orEmpty()
      } else {
        ""
      }
    }.getOrDefault("")
  }

  var isManualTab by remember(existingConfig) { mutableStateOf(existingConfig != null) }
  var pasteImportText by remember { mutableStateOf("") }
  var pasteImportError by remember { mutableStateOf<String?>(null) }
  var selectedEngine by remember(existingConfig) {
    mutableStateOf(
      ProtocolEngine.entries.firstOrNull { it.name == existingConfig?.protocolEngine } ?: ProtocolEngine.SSH
    )
  }
  var configName by remember(existingConfig) { mutableStateOf(existingConfig?.name ?: "") }
  var subProtocol by remember(existingConfig) {
    mutableStateOf(
      existingConfig?.subProtocol ?: when (selectedEngine) {
        ProtocolEngine.V2RAY -> "VLESS"
        ProtocolEngine.SSH -> "SSH"
        ProtocolEngine.OPENVPN -> "OVPN"
      }
    )
  }
  var host by remember(existingConfig) { mutableStateOf(existingConfig?.host ?: "") }
  var portText by remember(existingConfig) {
    mutableStateOf(
      (existingConfig?.port ?: when (selectedEngine) {
        ProtocolEngine.V2RAY -> 443
        ProtocolEngine.SSH -> 22
        ProtocolEngine.OPENVPN -> 1194
      }).toString()
    )
  }
  var uuid by remember(existingConfig) { mutableStateOf(existingConfig?.uuid ?: "") }
  var sshUser by remember(existingConfig) { mutableStateOf(existingConfig?.sshUsername ?: "") }
  var sshPass by remember(existingConfig) { mutableStateOf(existingConfig?.sshPassword ?: "") }
  var showPassword by remember { mutableStateOf(false) }
  var sshCompression by remember(existingConfig) { mutableStateOf(existingConfig?.sshCompression ?: false) }

  var ovpnProfileText by remember(existingConfig) { mutableStateOf(existingConfig?.ovpnProfileText ?: "") }
  var ovpnRequiresAuth by remember(existingConfig) { mutableStateOf(existingConfig?.ovpnRequiresAuth ?: false) }

  var network by remember(existingConfig) { mutableStateOf(existingConfig?.network ?: "TCP") }
  var security by remember(existingConfig) { mutableStateOf(existingConfig?.security ?: "None") }
  var useSslTls by remember(existingConfig) {
    mutableStateOf(
      existingConfig?.security.equals("TLS", true) || existingConfig?.security.equals("SSL", true)
    )
  }
  var sni by remember(existingConfig) { mutableStateOf(existingConfig?.sni ?: "") }
  var flow by remember(existingConfig) { mutableStateOf(existingConfig?.flow ?: "") }
  var alpn by remember(existingConfig) { mutableStateOf(existingConfig?.alpn ?: "") }
  var tlsFingerprint by remember(existingConfig) {
    mutableStateOf(existingConfig?.tlsFingerprint?.ifBlank { "chrome" } ?: "chrome")
  }
  var allowInsecure by remember(existingConfig) { mutableStateOf(existingConfig?.allowInsecure ?: false) }

  var useOfficialServer by remember(existingConfig) {
    mutableStateOf(existingConfig?.useOfficialServer ?: false)
  }
  var selectedTweakType by remember(existingConfig) {
    mutableStateOf(
      OfficialTweakType.entries.firstOrNull {
        it.label.equals(existingConfig?.tweakType, ignoreCase = true)
      } ?: OfficialTweakType.CLOUDFRONT
    )
  }
  var selectedOfficialServerId by remember(existingConfig, officialServers) {
    mutableStateOf(
      existingConfig?.officialServerId?.takeIf { id -> officialServers.any { it.id == id } }
        ?: officialServers.firstOrNull()?.id.orEmpty()
    )
  }
  var useSni by remember(existingConfig) { mutableStateOf(existingConfig?.useSni ?: false) }
  var useCustomPayload by remember(existingConfig) { mutableStateOf(existingConfig?.useCustomPayload ?: false) }
  var customPayload by remember(existingConfig) {
    mutableStateOf(
      existingConfig?.customPayload
        ?: "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]"
    )
  }
  var enhancedPayload by remember(existingConfig) { mutableStateOf(existingConfig?.enhancedPayload ?: false) }
  var showAllTemplatesDialog by remember { mutableStateOf(false) }

  var useProxy by remember(existingConfig) { mutableStateOf(existingConfig?.useProxy ?: false) }
  var proxyHost by remember(existingConfig) {
    mutableStateOf(
      existingConfig?.proxyHost?.takeUnless { it.equals("[Default]", ignoreCase = true) } ?: ""
    )
  }
  var proxyPortText by remember(existingConfig) {
    mutableStateOf(
      (existingConfig?.proxyPort ?: if (existingConfig?.useOfficialServer == true) 80 else 8080).toString()
    )
  }
  var proxyHeadersText by remember(existingConfig) {
    mutableStateOf(ConfigSerializer.formatProxyHeadersForEditor(existingConfig?.proxyHeadersJson.orEmpty()))
  }

  var tunnelOverDns by remember(existingConfig) { mutableStateOf(existingConfig?.tunnelOverDns ?: false) }
  var slowDnsNameserver by remember(existingConfig) { mutableStateOf(existingConfig?.slowDnsNameserver ?: "") }
  var slowDnsPublicKey by remember(existingConfig) { mutableStateOf(existingConfig?.slowDnsPublicKey ?: "") }
  var dnsResolver by remember(existingConfig) {
    mutableStateOf(existingConfig?.dnsResolver?.ifBlank { "8.8.8.8:53" } ?: "8.8.8.8:53")
  }
  var validationError by remember { mutableStateOf<String?>(null) }
  var testingHandshake by remember { mutableStateOf(false) }
  var handshakeResult by remember { mutableStateOf<HandshakeDiagnosticResult?>(null) }

  val selectedOfficialServer = remember(selectedOfficialServerId, officialServers) {
    officialServers.firstOrNull { it.id == selectedOfficialServerId } ?: officialServers.firstOrNull()
  }

  fun buildNormalizedConfig(): TunnelConfig {
    val now = System.currentTimeMillis()
    if (useOfficialServer) {
      val targetServer = selectedOfficialServer
      val cleanProxyHost = proxyHost.trim().replace(Regex("\\s+"), "")
      val effectiveProxyPort = proxyPortText.toIntOrNull() ?: 80
      return TunnelConfig(
        id = existingConfig?.id ?: UUID.randomUUID().toString(),
        name = configName.trim(),
        description = "Official • ${selectedTweakType.label}${targetServer?.let { " • ${it.name}" }.orEmpty()}",
        countryCode = targetServer?.countryCode ?: existingConfig?.countryCode ?: "BD",
        countryGroup = existingConfig?.countryGroup ?: "MY CONFIGS",
        category = existingConfig?.category ?: TunnelCategory.MY_CONFIGS.name,
        protocolEngine = targetServer?.protocolEngine ?: ProtocolEngine.SSH.name,
        subProtocol = targetServer?.subProtocol ?: "SSH",
        host = "",
        port = 0,
        uuid = "",
        sshUsername = "",
        sshPassword = "",
        sshCompression = false,
        ovpnProfileText = "",
        ovpnRequiresAuth = false,
        network = targetServer?.network ?: "TCP",
        security = if (useSni || selectedTweakType == OfficialTweakType.SSL) "SSL" else "None",
        sni = if (useSni) sni.trim() else "",
        flow = "",
        useOfficialServer = true,
        officialServerId = targetServer?.id ?: selectedOfficialServerId,
        tweakType = selectedTweakType.label,
        useSni = useSni,
        useCustomPayload = useCustomPayload,
        customPayload = if (useCustomPayload) customPayload else "",
        enhancedPayload = useCustomPayload && enhancedPayload,
        useProxy = useProxy,
        proxyHost = if (useProxy) cleanProxyHost.ifBlank { "[Default]" } else "",
        proxyPort = effectiveProxyPort,
        tunnelOverDns = false,
        slowDnsNameserver = "",
        slowDnsPublicKey = "",
        dnsResolver = "",
        expiresAtMillis = existingConfig?.expiresAtMillis ?: (now + 7L * 24 * 60 * 60 * 1000),
        lastPingMs = handshakeResult?.latencyMs?.takeIf { it > 0 } ?: existingConfig?.lastPingMs,
        createdAtMillis = existingConfig?.createdAtMillis ?: now,
      )
    }

    val ovpnParsed = if (selectedEngine == ProtocolEngine.OPENVPN && ovpnProfileText.isNotBlank()) {
      ConfigSerializer.parseOvpnText(ovpnProfileText)
    } else {
      null
    }
    val effectiveHost = host.trim().replace(Regex("\\s+"), "").ifBlank { ovpnParsed?.host.orEmpty() }
    val effectivePort = portText.toIntOrNull() ?: ovpnParsed?.port ?: when (selectedEngine) {
      ProtocolEngine.V2RAY -> 443
      ProtocolEngine.SSH -> 22
      ProtocolEngine.OPENVPN -> 1194
    }
    val cleanNs = slowDnsNameserver.trim().replace(Regex("\\s+"), "").trimEnd('.').lowercase()
    val cleanKey = slowDnsPublicKey.replace(Regex("[\\s:]+"), "").lowercase()
    val cleanResolver = dnsResolver.trim().replace(Regex("\\s+"), "").let { raw ->
      when {
        raw.isBlank() -> "8.8.8.8:53"
        raw.contains(":") -> raw
        else -> "$raw:53"
      }
    }
    val cleanName = configName.trim().ifBlank {
      when {
        tunnelOverDns && cleanNs.isNotBlank() -> "SlowDNS $cleanNs"
        effectiveHost.isNotBlank() -> "${selectedEngine.displayName} $effectiveHost"
        else -> "My ${selectedEngine.displayName} Server"
      }
    }
    val effectiveNetwork = when {
      selectedEngine == ProtocolEngine.OPENVPN && (useSslTls || useCustomPayload || useProxy) -> "TCP"
      selectedEngine == ProtocolEngine.OPENVPN && ovpnParsed != null -> ovpnParsed.network
      tunnelOverDns -> "UDP"
      else -> network
    }
    val effectiveSecurity = when (selectedEngine) {
      ProtocolEngine.V2RAY -> security
      else -> if (useSslTls) "SSL" else "None"
    }
    val effectiveSubProto = when (selectedEngine) {
      ProtocolEngine.V2RAY -> when (subProtocol.uppercase()) {
        "VMESS" -> "VMESS"
        "TROJAN" -> "TROJAN"
        else -> "VLESS"
      }
      ProtocolEngine.OPENVPN -> "OVPN"
      ProtocolEngine.SSH -> if (tunnelOverDns) "SLOWDNS" else "SSH"
    }
    val autoDescription = when {
      tunnelOverDns -> "${selectedEngine.displayName} • SlowDNS (DNSTT)"
      selectedEngine == ProtocolEngine.V2RAY && effectiveSubProto == "TROJAN" && useProxy -> "Trojan • TLS + Proxy"
      selectedEngine == ProtocolEngine.V2RAY && effectiveSubProto == "TROJAN" -> "Trojan • $effectiveNetwork • $effectiveSecurity"
      useSslTls && useCustomPayload -> "${selectedEngine.displayName} • SSL + Payload"
      useSslTls -> "${selectedEngine.displayName} • SSL / SNI"
      useProxy -> "${selectedEngine.displayName} • HTTP Proxy"
      useCustomPayload -> "${selectedEngine.displayName} • HTTP Payload"
      else -> "$effectiveSubProto • $effectiveNetwork"
    }
    return TunnelConfig(
      id = existingConfig?.id ?: UUID.randomUUID().toString(),
      name = cleanName,
      description = autoDescription,
      countryCode = existingConfig?.countryCode ?: "BD",
      countryGroup = existingConfig?.countryGroup ?: "MY CONFIGS",
      category = existingConfig?.category ?: TunnelCategory.MY_CONFIGS.name,
      protocolEngine = selectedEngine.name,
      subProtocol = effectiveSubProto,
      host = effectiveHost,
      port = effectivePort,
      uuid = uuid.trim(),
      sshUsername = sshUser.trim(),
      sshPassword = sshPass.trim(),
      sshCompression = sshCompression,
      ovpnProfileText = ovpnProfileText.trim(),
      ovpnRequiresAuth = ovpnRequiresAuth,
      network = effectiveNetwork,
      security = effectiveSecurity,
      sni = sni.trim(),
      flow = flow.trim(),
      useOfficialServer = false,
      officialServerId = "",
      tweakType = OfficialTweakType.CLOUDFRONT.label,
      useSni = useSslTls,
      useCustomPayload = useCustomPayload,
      customPayload = customPayload,
      enhancedPayload = useCustomPayload && enhancedPayload,
      useProxy = useProxy,
      proxyHost = proxyHost.trim().replace(Regex("\\s+"), ""),
      proxyPort = proxyPortText.toIntOrNull() ?: 8080,
      proxyHeadersJson = if (useProxy) ConfigSerializer.parseProxyHeadersToJson(proxyHeadersText) else "",
      alpn = alpn.trim(),
      tlsFingerprint = tlsFingerprint.trim().ifBlank { "chrome" },
      allowInsecure = allowInsecure,
      tunnelOverDns = tunnelOverDns,
      slowDnsNameserver = cleanNs,
      slowDnsPublicKey = cleanKey,
      dnsResolver = cleanResolver,
      expiresAtMillis = existingConfig?.expiresAtMillis ?: (now + 7L * 24 * 60 * 60 * 1000),
      lastPingMs = handshakeResult?.latencyMs?.takeIf { it > 0 } ?: existingConfig?.lastPingMs,
      createdAtMillis = existingConfig?.createdAtMillis ?: now,
    )
  }

  // Inline .ovpn document picker that fills the OpenVPN form directly
  val ovpnPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val text = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        if (text.isBlank()) {
          onShowToast("Selected .ovpn file is empty")
        } else {
          ovpnProfileText = text
          val parsed = ConfigSerializer.parseOvpnText(text)
          if (configName.isBlank()) configName = parsed.name
          if (host.isBlank() && parsed.host.isNotBlank()) host = parsed.host
          portText = parsed.port.toString()
          network = parsed.network
          ovpnRequiresAuth = parsed.ovpnRequiresAuth
          onShowToast("Loaded .ovpn profile")
        }
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .then(if (showAllTemplatesDialog) Modifier.blur(20.dp) else Modifier)
      .statusBarsPadding()
      .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("add_config_back")) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = colors.textPrimary,
        )
      }
      Spacer(Modifier.width(4.dp))
      Text(
        text = if (existingConfig != null) "Edit Configuration" else "Add Configuration",
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
      )
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp),
    ) {
      // Import | Manual Segmented Tabs
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Row(modifier = Modifier.padding(4.dp)) {
          listOf(false to Pair("Import", Icons.Filled.ContentPaste), true to Pair("Manual", Icons.Filled.Create))
            .forEach { (manual, meta) ->
              val active = isManualTab == manual
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(13.dp))
                  .background(if (active) colors.emerald else Color.Transparent)
                  .clickable { isManualTab = manual }
                  .padding(vertical = 10.dp)
                  .testTag("add_tab_${meta.first.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = meta.second,
                  contentDescription = meta.first,
                  tint = if (active) Color(0xFF041209) else colors.textMuted,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = meta.first,
                  color = if (active) Color(0xFF041209) else colors.textMuted,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                )
              }
            }
        }
      }

      Spacer(Modifier.height(16.dp))

      if (!isManualTab) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = colors.emeraldContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = colors.emerald,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Copy a config anywhere — tap Import from Clipboard, paste JSON/link below, or pick a file. Supports nexora://, trojan://, vless://, vmess://, Xray/NetMod JSON, and .nt / .dark / .json / .ovpn files.",
              color = colors.textMuted,
              fontSize = 13.sp,
              lineHeight = 18.sp,
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = {
            val clip = readClipboardTextReliable()
            if (clip.isBlank()) {
              pasteImportError = "Clipboard is empty"
              onShowToast("Clipboard is empty")
            } else {
              pasteImportError = null
              onImportRawText(clip)
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("import_clipboard_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
        ) {
          Icon(Icons.Filled.ContentPaste, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Import from Clipboard", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
          onClick = onPickConfigFile,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("pick_file_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, colors.cardBorder),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.emerald),
        ) {
          Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Pick .nt / .dark / .json / .ovpn file", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(18.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, if (pasteImportError != null) colors.crimson.copy(alpha = 0.7f) else colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Or paste JSON / Link directly",
              color = colors.textPrimary,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
            OutlinedTextField(
              value = pasteImportText,
              onValueChange = {
                pasteImportText = it
                pasteImportError = null
              },
              placeholder = {
                Text(
                  text = "Paste NetMod JSON, Xray JSON, trojan://, vless://, vmess://, or nexora:// here",
                  color = colors.textMuted,
                  fontSize = 12.sp,
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .testTag("paste_import_input"),
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.emerald,
                unfocusedBorderColor = colors.cardBorder,
                focusedContainerColor = colors.canvas,
                unfocusedContainerColor = colors.canvas,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.emerald,
              ),
              textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
            )
            if (!pasteImportError.isNullOrBlank()) {
              Text(
                text = pasteImportError.orEmpty(),
                color = colors.crimson,
                fontSize = 12.sp,
              )
            }
            Button(
              onClick = {
                val raw = pasteImportText
                if (raw.isBlank()) {
                  pasteImportError = "Please paste a config JSON or link first"
                } else {
                  val preview = runCatching { ConfigSerializer.parseAnyImportedInput(raw) }
                  if (preview.isSuccess && !preview.getOrNull().isNullOrEmpty()) {
                    pasteImportError = null
                    onImportRawText(raw)
                  } else if (raw.contains("NEXORA", ignoreCase = true) || raw.trim().startsWith("nxt://", true)) {
                    pasteImportError = null
                    onImportRawText(raw)
                  } else {
                    val msg = preview.exceptionOrNull()?.localizedMessage ?: "Failed to parse pasted configuration"
                    pasteImportError = msg
                    onShowToast(msg)
                  }
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("import_pasted_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
            ) {
              Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Import Pasted Config", fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        // Use an official server toggle card
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(
            1.dp,
            if (useOfficialServer) colors.emerald.copy(alpha = 0.55f) else colors.cardBorder,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = "Use an official server",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              )
              Text(
                text = "Pick a tweak type -> it rides every official server supporting it (V2Ray, SSH or OpenVPN failover included).",
                color = colors.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
              )
            }
            Switch(
              checked = useOfficialServer,
              onCheckedChange = { enabled ->
                useOfficialServer = enabled
                validationError = null
                handshakeResult = null
                if (enabled) {
                  if (proxyPortText == "8080" && existingConfig == null) {
                    proxyPortText = "80"
                  }
                  if (selectedOfficialServerId.isBlank() && officialServers.isNotEmpty()) {
                    selectedOfficialServerId = officialServers.first().id
                  }
                } else {
                  if (proxyPortText == "80" && existingConfig == null) {
                    proxyPortText = "8080"
                  }
                }
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.emerald,
              ),
              modifier = Modifier.testTag("use_official_server_switch"),
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        if (useOfficialServer) {
          OfficialServerFormContent(
            selectedTweakType = selectedTweakType,
            onSelectTweakType = { selectedTweakType = it },
            officialServers = officialServers,
            selectedOfficialServer = selectedOfficialServer,
            onSelectOfficialServer = { selectedOfficialServerId = it.id },
            useSni = useSni,
            onUseSniChange = { useSni = it },
            sni = sni,
            onSniChange = { sni = it },
            useCustomPayload = useCustomPayload,
            onUseCustomPayloadChange = {
              useCustomPayload = it
              if (it && customPayload.isBlank()) {
                customPayload = "GET / HTTP/1.1[crlf]Host: [host][crlf][crlf]"
              }
            },
            customPayload = customPayload,
            onCustomPayloadChange = { customPayload = it },
            enhancedPayload = enhancedPayload,
            onEnhancedPayloadChange = { enhancedPayload = it },
            onOpenAllTemplates = { showAllTemplatesDialog = true },
            useProxy = useProxy,
            onUseProxyChange = { useProxy = it },
            proxyHost = proxyHost,
            onProxyHostChange = { proxyHost = it },
            proxyPortText = proxyPortText,
            onProxyPortChange = { proxyPortText = it },
            configName = configName,
            onConfigNameChange = {
              configName = it
              validationError = null
            },
          )
        } else {
          // V2Ray | SSH | OpenVPN Protocol Selector
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Row(modifier = Modifier.padding(4.dp)) {
              listOf(
                Triple(ProtocolEngine.V2RAY, "V2Ray", Icons.Filled.Bolt),
                Triple(ProtocolEngine.SSH, "SSH", Icons.Filled.Terminal),
                Triple(ProtocolEngine.OPENVPN, "OpenVPN", Icons.Filled.Public),
              ).forEach { (eng, label, icon) ->
                val active = selectedEngine == eng
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (active) colors.emerald else Color.Transparent)
                    .clickable {
                      selectedEngine = eng
                      when (eng) {
                        ProtocolEngine.V2RAY -> {
                          subProtocol = "VLESS"
                          if (portText == "22" || portText == "1194") portText = "443"
                        }
                        ProtocolEngine.SSH -> {
                          subProtocol = "SSH"
                          if (portText == "443" || portText == "1194") portText = "22"
                        }
                        ProtocolEngine.OPENVPN -> {
                          subProtocol = "OVPN"
                          if (portText == "443" || portText == "22") portText = "1194"
                        }
                      }
                    }
                    .padding(vertical = 10.dp)
                    .testTag("engine_tab_${eng.name.lowercase()}"),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color(0xFF041209) else colors.textMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = label,
                    color = if (active) Color(0xFF041209) else colors.textMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          Text("Configuration Name", color = colors.textMuted, fontSize = 12.sp)
          Spacer(Modifier.height(6.dp))
          NexoraField(
            value = configName,
            onValueChange = {
              configName = it
              validationError = null
            },
            placeholder = "My fast server",
            testTag = "config_name_input",
          )

          Spacer(Modifier.height(14.dp))
        }

        if (!useOfficialServer) when (selectedEngine) {
          ProtocolEngine.V2RAY -> {
            val normalizedV2Proto = when (subProtocol.uppercase()) {
              "VMESS" -> "VMESS"
              "TROJAN" -> "TROJAN"
              else -> "VLESS"
            }
            // QUICK IMPORT (Screenshots 3 & 4)
            SectionLabel(Icons.Filled.Bolt, "QUICK IMPORT")
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Paste a trojan://, vless://, vmess:// link, or Xray / NetMod JSON to auto-fill the fields below.",
              color = colors.textMuted,
              fontSize = 12.sp,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Box(modifier = Modifier.padding(12.dp)) {
                Button(
                  onClick = {
                    val clip = readClipboardTextReliable().trim()
                    if (clip.isBlank()) {
                      onShowToast("Clipboard is empty")
                    } else {
                      val parsedAttempt = runCatching {
                        ConfigSerializer.parseAnyImportedInput(clip)
                      }
                      val directV2Ray = parsedAttempt.getOrNull()?.firstOrNull()
                      if (directV2Ray != null && directV2Ray.protocolEngine == ProtocolEngine.V2RAY.name) {
                        configName = directV2Ray.name
                        subProtocol = directV2Ray.subProtocol
                        host = directV2Ray.host
                        portText = directV2Ray.port.toString()
                        uuid = directV2Ray.uuid
                        if (directV2Ray.sshPassword.isNotBlank()) sshPass = directV2Ray.sshPassword
                        network = directV2Ray.network
                        security = directV2Ray.security
                        useSslTls = !directV2Ray.security.equals("None", ignoreCase = true)
                        sni = directV2Ray.sni
                        flow = directV2Ray.flow
                        alpn = directV2Ray.alpn
                        tlsFingerprint = directV2Ray.tlsFingerprint.ifBlank { "chrome" }
                        allowInsecure = directV2Ray.allowInsecure
                        useProxy = directV2Ray.useProxy
                        proxyHost = directV2Ray.proxyHost
                        proxyPortText = directV2Ray.proxyPort.toString()
                        proxyHeadersText = ConfigSerializer.formatProxyHeadersForEditor(directV2Ray.proxyHeadersJson)
                        onShowToast("Auto-filled ${directV2Ray.subProtocol} from clipboard")
                      } else if (parsedAttempt.isFailure) {
                        val err = parsedAttempt.exceptionOrNull()?.localizedMessage ?: "Invalid JSON / V2Ray config"
                        if (clip.contains("NEXORA", ignoreCase = true) || clip.startsWith("nxt://", true)) {
                          onImportRawText(clip)
                        } else {
                          onShowToast(err)
                        }
                      } else {
                        onImportRawText(clip)
                      }
                    }
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
                ) {
                  Icon(Icons.Filled.ContentPaste, null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Import from Clipboard", fontWeight = FontWeight.Bold)
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // CORE DETAILS
            SectionLabel(Icons.Filled.Dns, "CORE DETAILS")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Protocol", color = colors.textMuted, fontSize = 12.sp)
                SimpleDropdownField(
                  selected = normalizedV2Proto,
                  options = listOf("VLESS", "VMESS", "TROJAN"),
                  onSelect = { chosen ->
                    subProtocol = chosen
                    if (chosen == "TROJAN" && security.equals("None", ignoreCase = true)) {
                      security = "TLS"
                      useSslTls = true
                    }
                  },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Column(modifier = Modifier.weight(1.7f)) {
                    Text("Address", color = colors.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    NexoraField(
                      value = host,
                      onValueChange = { host = it },
                      placeholder = "server.com / 1.2.3.4",
                      testTag = "config_host_input",
                    )
                  }
                  Column(modifier = Modifier.weight(0.7f)) {
                    Text("Port", color = colors.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    NexoraField(
                      value = portText,
                      onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                      placeholder = "443",
                      keyboardType = KeyboardType.Number,
                    )
                  }
                }

                if (normalizedV2Proto == "TROJAN") {
                  Text("Trojan Password", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(
                    value = sshPass,
                    onValueChange = { sshPass = it },
                    placeholder = "Enter Trojan password",
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    testTag = "trojan_password_input",
                    trailingContent = {
                      IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                          imageVector = if (showPassword) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                          contentDescription = if (showPassword) "Hide password" else "Show password",
                          tint = colors.textMuted,
                        )
                      }
                    },
                  )
                } else {
                  Text("UUID", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(
                    value = uuid,
                    onValueChange = { uuid = it },
                    placeholder = "xxxxxxxx-xxxx-...",
                    trailingContent = {
                      IconButton(onClick = { uuid = UUID.randomUUID().toString() }) {
                        Icon(Icons.Filled.Casino, "Generate UUID", tint = colors.emerald)
                      }
                    },
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // TRANSPORT & SECURITY
            SectionLabel(Icons.Filled.SwapHoriz, "TRANSPORT & SECURITY")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Network", color = colors.textMuted, fontSize = 12.sp)
                SimpleDropdownField(
                  selected = network,
                  options = listOf("TCP", "WS", "GRPC", "HTTP", "UDP"),
                  onSelect = { network = it },
                )

                Text("Security", color = colors.textMuted, fontSize = 12.sp)
                SimpleDropdownField(
                  selected = security,
                  options = listOf("None", "TLS", "REALITY"),
                  onSelect = {
                    security = it
                    useSslTls = !it.equals("None", ignoreCase = true)
                  },
                )

                if (!security.equals("None", ignoreCase = true)) {
                  Text("SNI", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(value = sni, onValueChange = { sni = it }, placeholder = "cdn.example.com")

                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("ALPN (optional)", color = colors.textMuted, fontSize = 12.sp)
                      Spacer(Modifier.height(4.dp))
                      NexoraField(
                        value = alpn,
                        onValueChange = { alpn = it },
                        placeholder = "h2,http/1.1",
                        testTag = "v2ray_alpn_input",
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text("Fingerprint", color = colors.textMuted, fontSize = 12.sp)
                      Spacer(Modifier.height(4.dp))
                      SimpleDropdownField(
                        selected = tlsFingerprint.ifBlank { "chrome" },
                        options = listOf("chrome", "firefox", "safari", "edge", "randomized", "none"),
                        onSelect = { tlsFingerprint = it },
                      )
                    }
                  }

                  ToggleFeatureRow(
                    icon = Icons.Filled.Lock,
                    title = "Allow Insecure TLS",
                    subtitle = "Skip TLS certificate verification if needed.",
                    checked = allowInsecure,
                    onCheckedChange = { allowInsecure = it },
                  )
                }

                if (normalizedV2Proto != "TROJAN") {
                  Text("Flow (XTLS)", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(value = flow, onValueChange = { flow = it }, placeholder = "xtls-rprx-vision — or leave empty")
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // DPI BYPASS / INJECT
            SectionLabel(Icons.Filled.Security, "DPI BYPASS / INJECT")
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Front the V2Ray stream with an HTTP payload or bug-host proxy. TLS & SNI are still handled above.",
              color = colors.textMuted,
              fontSize = 11.sp,
              lineHeight = 15.sp,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleFeatureRow(
                  icon = Icons.Filled.Http,
                  title = "Use Custom Payload",
                  subtitle = "Send an HTTP request before the V2Ray handshake.",
                  checked = useCustomPayload,
                  onCheckedChange = { useCustomPayload = it },
                )
                if (useCustomPayload) {
                  PayloadInputBlock(
                    payload = customPayload,
                    onPayloadChange = { customPayload = it },
                    enhancedPayload = enhancedPayload,
                    onEnhancedPayloadChange = { enhancedPayload = it },
                    onOpenAllTemplates = { showAllTemplatesDialog = true },
                    fieldTestTag = "v2ray_payload_input",
                    enhancedSwitchTestTag = "v2ray_enhanced_payload_switch",
                  )
                }

                if (useCustomPayload && !useProxy && customPayload.trimStart().startsWith("CONNECT", ignoreCase = true)) {
                  Text(
                    text = "Tip: CONNECT payloads need Use Proxy turned ON (put the proxy IP & port below, and only the server domain in Address above).",
                    color = colors.amber,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                  )
                }

                ToggleFeatureRow(
                  icon = Icons.Filled.Hub,
                  title = "Use Proxy",
                  subtitle = "Route through an HTTP proxy (bug host).",
                  checked = useProxy,
                  onCheckedChange = { useProxy = it },
                )
                if (useProxy) {
                  ProxyFieldsRow(
                    proxyHost = proxyHost,
                    onProxyHostChange = { proxyHost = it },
                    proxyPortText = proxyPortText,
                    onProxyPortChange = { proxyPortText = it },
                  )
                  Text("Proxy Headers (optional, one Key: Value per line)", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(
                    value = proxyHeadersText,
                    onValueChange = { proxyHeadersText = it },
                    placeholder = "Host: server.com:443\nProxy-Connection: keep-alive\nUser-Agent: [FBAN/InternetOrgApp;...]",
                    singleLine = false,
                    minLines = 3,
                    testTag = "v2ray_proxy_headers_input",
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // SLOWDNS (DNSTT)
            SlowDnsSectionCard(
              subtitle = "Point the V2Ray outbound at the DNS tunnel — TLS/SNI/WS ride inside it.",
              tunnelOverDns = tunnelOverDns,
              onTunnelOverDnsChange = { tunnelOverDns = it },
              nameserver = slowDnsNameserver,
              onNameserverChange = { slowDnsNameserver = it },
              publicKey = slowDnsPublicKey,
              onPublicKeyChange = { slowDnsPublicKey = it },
              dnsResolver = dnsResolver,
              onDnsResolverChange = { dnsResolver = it },
            )
          }

          ProtocolEngine.SSH -> {
            // SSH SERVER (Screenshots 5 & 6)
            SectionLabel(Icons.Filled.Terminal, "SSH SERVER")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tunnelOverDns) {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colors.emeraldContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = "SlowDNS Mode: Host/Port below are optional — SSH logs in through your SlowDNS Nameserver using Username & Password.",
                      color = colors.emerald,
                      fontSize = 11.sp,
                      lineHeight = 15.sp,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Column(modifier = Modifier.weight(1.7f)) {
                    Text(if (tunnelOverDns) "Host / IP (optional)" else "Host / IP", color = colors.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    NexoraField(
                      value = host,
                      onValueChange = { host = it; validationError = null },
                      placeholder = "ssh.server.com",
                      testTag = "config_host_input",
                    )
                  }
                  Column(modifier = Modifier.weight(0.7f)) {
                    Text("Port", color = colors.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    NexoraField(
                      value = portText,
                      onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                      placeholder = "22",
                      keyboardType = KeyboardType.Number,
                    )
                  }
                }

                Text("Username", color = colors.textMuted, fontSize = 12.sp)
                NexoraField(
                  value = sshUser,
                  onValueChange = { sshUser = it },
                  placeholder = "username",
                )

                Text("Password", color = colors.textMuted, fontSize = 12.sp)
                NexoraField(
                  value = sshPass,
                  onValueChange = { sshPass = it },
                  placeholder = "••••••••",
                  visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                  trailingContent = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                      Icon(
                        imageVector = if (showPassword) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = colors.textMuted,
                      )
                    }
                  },
                )
              }
            }

            Spacer(Modifier.height(16.dp))

            // DPI BYPASS
            SectionLabel(Icons.Filled.Security, "DPI BYPASS")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tunnelOverDns) {
                  Text(
                    text = "SlowDNS is active below — SSL, Custom Payload, and Proxy are skipped automatically.",
                    color = colors.amber,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                  )
                }
                ToggleFeatureRow(
                  icon = Icons.Filled.Lock,
                  title = "Use SSL / TLS",
                  subtitle = "Wrap the SSH stream in a TLS tunnel.",
                  checked = useSslTls,
                  onCheckedChange = {
                    useSslTls = it
                    security = if (it) "SSL" else "None"
                  },
                )
                if (useSslTls) {
                  NexoraField(value = sni, onValueChange = { sni = it }, placeholder = "SNI / Bug Host (e.g. m.facebook.com)")
                }

                ToggleFeatureRow(
                  icon = Icons.Filled.Http,
                  title = "Use Custom Payload",
                  subtitle = "Inject a custom HTTP request before connecting.",
                  checked = useCustomPayload,
                  onCheckedChange = { useCustomPayload = it },
                )
                if (useCustomPayload) {
                  PayloadInputBlock(
                    payload = customPayload,
                    onPayloadChange = { customPayload = it },
                    enhancedPayload = enhancedPayload,
                    onEnhancedPayloadChange = { enhancedPayload = it },
                    onOpenAllTemplates = { showAllTemplatesDialog = true },
                    fieldTestTag = "ssh_payload_input",
                    enhancedSwitchTestTag = "ssh_enhanced_payload_switch",
                  )
                }

                ToggleFeatureRow(
                  icon = Icons.Filled.Hub,
                  title = "Use Proxy",
                  subtitle = "Route through an HTTP proxy (bug host).",
                  checked = useProxy,
                  onCheckedChange = { useProxy = it },
                )
                if (useProxy) {
                  ProxyFieldsRow(
                    proxyHost = proxyHost,
                    onProxyHostChange = { proxyHost = it },
                    proxyPortText = proxyPortText,
                    onProxyPortChange = { proxyPortText = it },
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // ENHANCE
            SectionLabel(Icons.Filled.Create, "ENHANCE")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Box(modifier = Modifier.padding(14.dp)) {
                ToggleFeatureRow(
                  icon = Icons.Filled.Compress,
                  title = "SSH Compression",
                  subtitle = "zlib compression — helps on slow links.",
                  checked = sshCompression,
                  onCheckedChange = { sshCompression = it },
                )
              }
            }

            Spacer(Modifier.height(16.dp))

            // SLOWDNS (DNSTT)
            SlowDnsSectionCard(
              subtitle = "Carry the whole tunnel inside DNS queries.",
              tunnelOverDns = tunnelOverDns,
              onTunnelOverDnsChange = { tunnelOverDns = it },
              nameserver = slowDnsNameserver,
              onNameserverChange = { slowDnsNameserver = it },
              publicKey = slowDnsPublicKey,
              onPublicKeyChange = { slowDnsPublicKey = it },
              dnsResolver = dnsResolver,
              onDnsResolverChange = { dnsResolver = it },
            )
          }

          ProtocolEngine.OPENVPN -> {
            // OPENVPN PROFILE (Screenshots 7 & 8)
            SectionLabel(Icons.Filled.Public, "OPENVPN PROFILE")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { ovpnPickerLauncher.launch(arrayOf("*/*")) }
                    .testTag("pick_ovpn_dropzone"),
                  shape = RoundedCornerShape(14.dp),
                  color = colors.cardElevated,
                  border = BorderStroke(1.dp, colors.cardBorder),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.UploadFile,
                      contentDescription = "Pick .ovpn file",
                      tint = colors.emerald,
                      modifier = Modifier.size(32.dp),
                    )
                    Text(
                      text = "Tap to pick a .ovpn file",
                      color = colors.textPrimary,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 14.sp,
                    )
                    Text(
                      text = "or paste the profile contents below",
                      color = colors.textMuted,
                      fontSize = 12.sp,
                      textAlign = TextAlign.Center,
                    )
                  }
                }

                Text(".ovpn Contents", color = colors.textMuted, fontSize = 12.sp)
                OutlinedTextField(
                  value = ovpnProfileText,
                  onValueChange = { ovpnProfileText = it },
                  placeholder = {
                    Text(
                      text = "client\nremote vpn.server.com 1194 udp\n...",
                      color = colors.textDim,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 12.sp,
                    )
                  },
                  minLines = 5,
                  maxLines = 8,
                  textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                  ),
                  shape = RoundedCornerShape(12.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emerald,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = colors.cardElevated,
                    unfocusedContainerColor = colors.cardElevated,
                  ),
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }

            Spacer(Modifier.height(16.dp))

            // AUTHENTICATION
            SectionLabel(Icons.Filled.Password, "AUTHENTICATION")
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleFeatureRow(
                  icon = Icons.Filled.Key,
                  title = "Profile requires username / password",
                  subtitle = "Enable if the .ovpn has a bare auth-user-pass line.",
                  checked = ovpnRequiresAuth,
                  onCheckedChange = { ovpnRequiresAuth = it },
                )
                if (ovpnRequiresAuth) {
                  Text("Username", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(value = sshUser, onValueChange = { sshUser = it }, placeholder = "username")
                  Text("Password", color = colors.textMuted, fontSize = 12.sp)
                  NexoraField(
                    value = sshPass,
                    onValueChange = { sshPass = it },
                    placeholder = "••••••••",
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingContent = {
                      IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                          imageVector = if (showPassword) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                          contentDescription = null,
                          tint = colors.textMuted,
                        )
                      }
                    },
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // DPI BYPASS (OVER TCP)
            SectionLabel(Icons.Filled.Security, "DPI BYPASS (OVER TCP)")
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Front the OpenVPN connection with SNI/TLS, an HTTP payload, or a bug-host proxy. Enabling any of these forces proto TCP.",
              color = colors.textMuted,
              fontSize = 11.sp,
              lineHeight = 15.sp,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = colors.card,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleFeatureRow(
                  icon = Icons.Filled.Lock,
                  title = "Use SSL / SNI",
                  subtitle = "Wrap the OpenVPN stream in TLS with a spoofed SNI.",
                  checked = useSslTls,
                  onCheckedChange = {
                    useSslTls = it
                    security = if (it) "SSL" else "None"
                    if (it) network = "TCP"
                  },
                )
                if (useSslTls) {
                  NexoraField(value = sni, onValueChange = { sni = it }, placeholder = "SNI host (e.g. m.youtube.com)")
                }

                ToggleFeatureRow(
                  icon = Icons.Filled.Http,
                  title = "Use Custom Payload",
                  subtitle = "Send an HTTP request before the OpenVPN handshake.",
                  checked = useCustomPayload,
                  onCheckedChange = {
                    useCustomPayload = it
                    if (it) network = "TCP"
                  },
                )
                if (useCustomPayload) {
                  PayloadInputBlock(
                    payload = customPayload,
                    onPayloadChange = { customPayload = it },
                    enhancedPayload = enhancedPayload,
                    onEnhancedPayloadChange = { enhancedPayload = it },
                    onOpenAllTemplates = { showAllTemplatesDialog = true },
                    fieldTestTag = "ovpn_payload_input",
                    enhancedSwitchTestTag = "ovpn_enhanced_payload_switch",
                  )
                }

                ToggleFeatureRow(
                  icon = Icons.Filled.Hub,
                  title = "Use Proxy",
                  subtitle = "Route through an HTTP proxy (bug host).",
                  checked = useProxy,
                  onCheckedChange = {
                    useProxy = it
                    if (it) network = "TCP"
                  },
                )
                if (useProxy) {
                  ProxyFieldsRow(
                    proxyHost = proxyHost,
                    onProxyHostChange = { proxyHost = it },
                    proxyPortText = proxyPortText,
                    onProxyPortChange = { proxyPortText = it },
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            // SLOWDNS (DNSTT)
            SlowDnsSectionCard(
              subtitle = "Profile remotes are pointed at the DNS tunnel — the dnstt server reaches the real OpenVPN port.",
              tunnelOverDns = tunnelOverDns,
              onTunnelOverDnsChange = { tunnelOverDns = it },
              nameserver = slowDnsNameserver,
              onNameserverChange = { slowDnsNameserver = it },
              publicKey = slowDnsPublicKey,
              onPublicKeyChange = { slowDnsPublicKey = it },
              dnsResolver = dnsResolver,
              onDnsResolverChange = { dnsResolver = it },
            )
          }
        }

        Spacer(Modifier.height(16.dp))

        if (validationError != null) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF451218),
            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.ErrorOutline, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
              Text(validationError.orEmpty(), color = Color(0xFFFECACA), fontSize = 12.sp)
            }
          }
          Spacer(Modifier.height(10.dp))
        }

        handshakeResult?.let { res ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (res.success) colors.emeraldContainer.copy(alpha = 0.45f) else Color(0xFF3F2A10),
            border = BorderStroke(1.dp, if (res.success) colors.emerald else colors.amber),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (res.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = if (res.success) colors.emerald else colors.amber,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = res.summary,
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
        }

        OutlinedButton(
          onClick = {
            if (testingHandshake) return@OutlinedButton
            val draft = buildNormalizedConfig()
            val err = draft.validateForConnect(allConfigs)
            if (err != null) {
              validationError = err
              handshakeResult = null
              onShowToast(err)
              return@OutlinedButton
            }
            validationError = null
            testingHandshake = true
            scope.launch {
              val res = withContext(Dispatchers.IO) {
                ProtocolProbeEngine.runConfigHandshake(draft, allConfigs = allConfigs)
              }
              handshakeResult = res
              testingHandshake = false
              onShowToast(res.summary)
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("test_config_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.emerald),
        ) {
          if (testingHandshake) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = colors.emerald,
              strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text("Testing Connection...", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
          } else {
            Icon(Icons.Filled.NetworkCheck, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Test Connection", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
          }
        }

        Spacer(Modifier.height(10.dp))

        Button(
          onClick = {
            if (configName.trim().isBlank()) {
              validationError = "Name is required."
              onShowToast("Name is required.")
              return@Button
            }
            val saved = buildNormalizedConfig()
            val err = saved.validateForConnect(allConfigs)
            if (err != null) {
              validationError = err
              onShowToast(err)
              return@Button
            }
            validationError = null
            onSaveConfig(saved)
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("save_config_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
        ) {
          Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Save Configuration", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(28.dp))
      }
    }
  }

  if (showAllTemplatesDialog) {
    AllPayloadTemplatesDialog(
      onSelectTemplate = { entry ->
        customPayload = entry.template
        onShowToast("Inserted ${entry.name}")
      },
      onDismiss = { showAllTemplatesDialog = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficialServerFormContent(
  selectedTweakType: OfficialTweakType,
  onSelectTweakType: (OfficialTweakType) -> Unit,
  officialServers: List<TunnelConfig>,
  selectedOfficialServer: TunnelConfig?,
  onSelectOfficialServer: (TunnelConfig) -> Unit,
  useSni: Boolean,
  onUseSniChange: (Boolean) -> Unit,
  sni: String,
  onSniChange: (String) -> Unit,
  useCustomPayload: Boolean,
  onUseCustomPayloadChange: (Boolean) -> Unit,
  customPayload: String,
  onCustomPayloadChange: (String) -> Unit,
  enhancedPayload: Boolean,
  onEnhancedPayloadChange: (Boolean) -> Unit,
  onOpenAllTemplates: () -> Unit,
  useProxy: Boolean,
  onUseProxyChange: (Boolean) -> Unit,
  proxyHost: String,
  onProxyHostChange: (String) -> Unit,
  proxyPortText: String,
  onProxyPortChange: (String) -> Unit,
  configName: String,
  onConfigNameChange: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  var tweakMenuExpanded by remember { mutableStateOf(false) }
  var serverMenuExpanded by remember { mutableStateOf(false) }

  Text("Tweak type", color = colors.textMuted, fontSize = 12.sp)
  Spacer(Modifier.height(6.dp))
  Box {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable { tweakMenuExpanded = true }
        .testTag("tweak_type_dropdown"),
      shape = RoundedCornerShape(14.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "[${selectedTweakType.label}]",
          color = colors.textPrimary,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 14.sp,
        )
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Select Tweak type",
          tint = colors.textMuted,
        )
      }
    }
    DropdownMenu(
      expanded = tweakMenuExpanded,
      onDismissRequest = { tweakMenuExpanded = false },
    ) {
      OfficialTweakType.entries.forEach { entry ->
        DropdownMenuItem(
          text = {
            Column {
              Text(
                text = "[${entry.label}]",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
              )
              Text(
                text = entry.description,
                color = colors.textMuted,
                fontSize = 11.5.sp,
              )
            }
          },
          onClick = {
            onSelectTweakType(entry)
            tweakMenuExpanded = false
          },
        )
      }
    }
  }
  Spacer(Modifier.height(6.dp))
  Text(
    text = "Description: ${selectedTweakType.description}",
    color = colors.textMuted,
    fontSize = 12.sp,
  )

  Spacer(Modifier.height(14.dp))

  Text("Server to ride", color = colors.textMuted, fontSize = 12.sp)
  Spacer(Modifier.height(6.dp))
  Box {
    val selectedSummary = selectedOfficialServer?.let { srv ->
      "${srv.name} (${srv.primarySummaryLabel()}/${srv.network})"
    } ?: "No official servers available"
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = officialServers.isNotEmpty()) { serverMenuExpanded = true }
        .testTag("official_server_dropdown"),
      shape = RoundedCornerShape(14.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = selectedSummary,
          color = colors.textPrimary,
          fontWeight = FontWeight.Medium,
          fontSize = 13.5.sp,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Select Server to ride",
          tint = colors.textMuted,
        )
      }
    }
    DropdownMenu(
      expanded = serverMenuExpanded,
      onDismissRequest = { serverMenuExpanded = false },
    ) {
      officialServers.forEach { srv ->
        DropdownMenuItem(
          text = {
            Column {
              Text(
                text = srv.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
              )
              Text(
                text = "${srv.primarySummaryLabel()} • ${srv.network}${if (srv.category == TunnelCategory.VIP.name) " • VIP" else ""}",
                color = colors.emerald,
                fontSize = 11.5.sp,
              )
            }
          },
          onClick = {
            onSelectOfficialServer(srv)
            serverMenuExpanded = false
          },
        )
      }
    }
  }
  Spacer(Modifier.height(6.dp))
  if (selectedOfficialServer != null) {
    Text(
      text = "Rides ${selectedOfficialServer.name} (${selectedOfficialServer.primarySummaryLabel()}/${selectedOfficialServer.network})",
      color = colors.emerald,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
    )
  }

  Spacer(Modifier.height(14.dp))

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = colors.emeraldContainer.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Info,
        contentDescription = null,
        tint = colors.emerald,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Only these fields are saved/shared. Official server address, port and credentials are resolved from the live feed at connect time.",
        color = colors.textPrimary.copy(alpha = 0.9f),
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
      )
    }
  }

  Spacer(Modifier.height(16.dp))

  SectionLabel(Icons.Filled.Security, "TWEAK FIELDS")
  Spacer(Modifier.height(8.dp))
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ToggleFeatureRow(
        icon = Icons.Filled.Lock,
        title = "Use SNI",
        subtitle = "Override the official endpoint SNI / serverName.",
        checked = useSni,
        onCheckedChange = onUseSniChange,
        testTag = "official_use_sni_switch",
      )
      if (useSni) {
        Text("SNI / Bug Host", color = colors.textMuted, fontSize = 12.sp)
        NexoraField(
          value = sni,
          onValueChange = onSniChange,
          placeholder = "sni.host.com",
          testTag = "official_sni_input",
        )
      }

      ToggleFeatureRow(
        icon = Icons.Filled.Http,
        title = "Use Payload",
        subtitle = "Inject a custom HTTP payload before the tunnel handshake.",
        checked = useCustomPayload,
        onCheckedChange = onUseCustomPayloadChange,
        testTag = "official_use_payload_switch",
      )
      if (useCustomPayload) {
        PayloadInputBlock(
          payload = customPayload,
          onPayloadChange = onCustomPayloadChange,
          enhancedPayload = enhancedPayload,
          onEnhancedPayloadChange = onEnhancedPayloadChange,
          onOpenAllTemplates = onOpenAllTemplates,
          fieldTestTag = "official_payload_input",
          enhancedSwitchTestTag = "official_enhanced_payload_switch",
        )
      }

      ToggleFeatureRow(
        icon = Icons.Filled.Hub,
        title = "Use Proxy / Front Host",
        subtitle = "Dial a bug/proxy host instead of the raw official endpoint.",
        checked = useProxy,
        onCheckedChange = onUseProxyChange,
        testTag = "official_use_proxy_switch",
      )
      if (useProxy) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Column(modifier = Modifier.weight(1.7f)) {
            Text("Proxy / Front Host", color = colors.textMuted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            NexoraField(
              value = proxyHost,
              onValueChange = onProxyHostChange,
              placeholder = "[Default]",
              testTag = "official_proxy_host_input",
            )
          }
          Column(modifier = Modifier.weight(0.7f)) {
            Text("Port", color = colors.textMuted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            NexoraField(
              value = proxyPortText,
              onValueChange = { onProxyPortChange(it.filter(Char::isDigit).take(5)) },
              placeholder = "80",
              keyboardType = KeyboardType.Number,
              testTag = "official_proxy_port_input",
            )
          }
        }
      }
    }
  }

  Spacer(Modifier.height(14.dp))

  Text("Configuration Name", color = colors.textMuted, fontSize = 12.sp)
  Spacer(Modifier.height(6.dp))
  NexoraField(
    value = configName,
    onValueChange = onConfigNameChange,
    placeholder = "My fast server",
    testTag = "config_name_input",
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlowDnsSectionCard(
  subtitle: String,
  tunnelOverDns: Boolean,
  onTunnelOverDnsChange: (Boolean) -> Unit,
  nameserver: String,
  onNameserverChange: (String) -> Unit,
  publicKey: String,
  onPublicKeyChange: (String) -> Unit,
  dnsResolver: String,
  onDnsResolverChange: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  val cleanedKey = publicKey.replace(Regex("[\\s:]+"), "")
  val keyValid = cleanedKey.length == 64 && cleanedKey.matches(Regex("^[0-9a-fA-F]{64}$"))

  SectionLabel(Icons.Filled.Dns, "SLOWDNS (DNSTT)")
  Spacer(Modifier.height(8.dp))
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = colors.card,
    border = BorderStroke(1.dp, if (tunnelOverDns) colors.emerald.copy(alpha = 0.5f) else colors.cardBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      ToggleFeatureRow(
        icon = Icons.Filled.Waves,
        title = "Tunnel over DNS",
        subtitle = subtitle,
        checked = tunnelOverDns,
        onCheckedChange = onTunnelOverDnsChange,
      )
      if (tunnelOverDns) {
        Text("Nameserver (NS)", color = colors.textMuted, fontSize = 12.sp)
        NexoraField(
          value = nameserver,
          onValueChange = { onNameserverChange(it.replace(Regex("\\s+"), "")) },
          placeholder = "ns-th2.vpnjantit.com",
          testTag = "slowdns_ns_input",
          trailingContent = {
            IconButton(onClick = {
              val clip = clipboard.getText()?.text.orEmpty().trim().replace(Regex("\\s+"), "")
              if (clip.isNotBlank()) onNameserverChange(clip)
            }) {
              Icon(Icons.Filled.ContentPaste, "Paste Nameserver", tint = colors.emerald, modifier = Modifier.size(18.dp))
            }
          },
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Public Key", color = colors.textMuted, fontSize = 12.sp)
          if (cleanedKey.isNotEmpty()) {
            Text(
              text = if (keyValid) "64/64 hex ✓" else "${cleanedKey.length}/64 hex",
              color = if (keyValid) colors.emerald else colors.amber,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        NexoraField(
          value = publicKey,
          onValueChange = { onPublicKeyChange(it.replace(Regex("[\\s:]+"), "")) },
          placeholder = "64-character hex public key",
          testTag = "slowdns_key_input",
          trailingContent = {
            IconButton(onClick = {
              val clip = clipboard.getText()?.text.orEmpty().replace(Regex("[\\s:]+"), "")
              if (clip.isNotBlank()) onPublicKeyChange(clip)
            }) {
              Icon(Icons.Filled.ContentPaste, "Paste Public Key", tint = colors.emerald, modifier = Modifier.size(18.dp))
            }
          },
        )
        Text("DNS Resolver (host:port)", color = colors.textMuted, fontSize = 12.sp)
        NexoraField(
          value = dnsResolver,
          onValueChange = onDnsResolverChange,
          placeholder = "8.8.8.8:53",
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf("8.8.8.8:53", "8.8.4.4:53", "1.1.1.1:53", "9.9.9.9:53").forEach { preset ->
            val selected = dnsResolver.trim() == preset
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onDnsResolverChange(preset) },
              color = if (selected) colors.emerald else colors.emeraldContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = preset,
                color = if (selected) Color(0xFF041209) else colors.emerald,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayloadInputBlock(
  payload: String,
  onPayloadChange: (String) -> Unit,
  enhancedPayload: Boolean,
  onEnhancedPayloadChange: (Boolean) -> Unit,
  onOpenAllTemplates: () -> Unit,
  fieldTestTag: String? = null,
  enhancedSwitchTestTag: String? = null,
) {
  val colors = LocalNexoraColors.current
  Text("Payload", color = colors.textMuted, fontSize = 12.sp)
  NexoraField(
    value = payload,
    onValueChange = onPayloadChange,
    placeholder = "GET / HTTP/1.1[crlf]Host: [host][crlf][crlf]",
    singleLine = false,
    minLines = 3,
    testTag = fieldTestTag,
  )

  Text("Templates", color = colors.textMuted, fontSize = 12.sp)
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    PayloadTemplates.quickChips.forEach { chip ->
      val isSelected = payload == chip.template
      Surface(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable { onPayloadChange(chip.template) }
          .testTag("tpl_chip_${chip.id}"),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) colors.emerald else colors.emeraldContainer,
        border = BorderStroke(
          1.dp,
          if (isSelected) colors.emerald else colors.emerald.copy(alpha = 0.55f),
        ),
      ) {
        Text(
          text = chip.name,
          color = if (isSelected) Color(0xFF041209) else colors.emerald,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }
    Surface(
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onOpenAllTemplates)
        .testTag("all_templates_button"),
      shape = RoundedCornerShape(8.dp),
      color = colors.emerald,
      border = BorderStroke(1.dp, colors.emerald),
    ) {
      Text(
        text = "All templates (${PayloadTemplates.all.size})",
        color = Color(0xFF041209),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      )
    }
  }

  ToggleFeatureRow(
    icon = Icons.Filled.Bolt,
    title = "Enhanced Payload",
    subtitle = "Split the payload across packets to dodge inline DPI.",
    checked = enhancedPayload,
    onCheckedChange = onEnhancedPayloadChange,
    testTag = enhancedSwitchTestTag,
  )
}

@Composable
private fun ProxyFieldsRow(
  proxyHost: String,
  onProxyHostChange: (String) -> Unit,
  proxyPortText: String,
  onProxyPortChange: (String) -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(modifier = Modifier.weight(1.7f)) {
      NexoraField(value = proxyHost, onValueChange = onProxyHostChange, placeholder = "Proxy IP / Host")
    }
    Box(modifier = Modifier.weight(0.7f)) {
      NexoraField(
        value = proxyPortText,
        onValueChange = { onProxyPortChange(it.filter(Char::isDigit).take(5)) },
        placeholder = "8080",
        keyboardType = KeyboardType.Number,
      )
    }
  }
}

@Composable
private fun SectionLabel(icon: ImageVector, label: String) {
  val colors = LocalNexoraColors.current
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
    Text(label, color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun ToggleFeatureRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String? = null,
) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      modifier = Modifier.size(38.dp),
      shape = RoundedCornerShape(10.dp),
      color = colors.emeraldContainer,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
      Text(subtitle, color = colors.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.emerald),
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NexoraField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  singleLine: Boolean = true,
  minLines: Int = 1,
  keyboardType: KeyboardType = KeyboardType.Text,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  trailingContent: (@Composable () -> Unit)? = null,
  testTag: String? = null,
) {
  val colors = LocalNexoraColors.current
  val bringIntoViewRequester = remember { BringIntoViewRequester() }
  var isFocused by remember { mutableStateOf(false) }
  val density = LocalDensity.current
  val imeBottom = WindowInsets.ime.getBottom(density)
  LaunchedEffect(isFocused, imeBottom) {
    if (isFocused) {
      bringIntoViewRequester.bringIntoView()
    }
  }
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = { Text(placeholder, color = colors.textDim, fontSize = 13.sp) },
    singleLine = singleLine,
    minLines = minLines,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    visualTransformation = visualTransformation,
    trailingIcon = trailingContent,
    textStyle = MaterialTheme.typography.bodyLarge.copy(
      color = colors.textPrimary,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 13.sp,
    ),
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = colors.emerald,
      unfocusedBorderColor = colors.cardBorder,
      focusedContainerColor = colors.cardElevated,
      unfocusedContainerColor = colors.cardElevated,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .bringIntoViewRequester(bringIntoViewRequester)
      .onFocusChanged { isFocused = it.isFocused }
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  )
}

@Composable
private fun SimpleDropdownField(
  selected: String,
  options: List<String>,
  onSelect: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  var expanded by remember { mutableStateOf(false) }
  Box {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable { expanded = true },
      shape = RoundedCornerShape(12.dp),
      color = colors.cardElevated,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(selected, color = colors.textPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
      }
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(option) },
          onClick = {
            onSelect(option)
            expanded = false
          },
        )
      }
    }
  }
}
