package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProtocolEngine
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.UUID

@Composable
fun AddConfigScreen(
  existingConfig: TunnelConfig?,
  onBack: () -> Unit,
  onSaveConfig: (TunnelConfig) -> Unit,
  onImportRawText: (String) -> Unit,
  onPickConfigFile: () -> Unit,
  onShowToast: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current

  var isManualTab by remember(existingConfig) { mutableStateOf(existingConfig != null) }
  var useOfficialServer by remember(existingConfig) { mutableStateOf(existingConfig?.useOfficialServer ?: false) }
  var selectedEngine by remember(existingConfig) {
    mutableStateOf(
      ProtocolEngine.entries.firstOrNull { it.name == existingConfig?.protocolEngine } ?: ProtocolEngine.SSH
    )
  }
  var configName by remember(existingConfig) { mutableStateOf(existingConfig?.name ?: "") }
  var description by remember(existingConfig) { mutableStateOf(existingConfig?.description ?: "") }
  var countryCode by remember(existingConfig) { mutableStateOf(existingConfig?.countryCode ?: "BD") }
  var category by remember(existingConfig) {
    mutableStateOf(
      TunnelCategory.entries.firstOrNull { it.name == existingConfig?.category } ?: TunnelCategory.TUNNELS
    )
  }
  var subProtocol by remember(existingConfig) { mutableStateOf(existingConfig?.subProtocol ?: "SSH") }
  var host by remember(existingConfig) { mutableStateOf(existingConfig?.host ?: "") }
  var portText by remember(existingConfig) { mutableStateOf((existingConfig?.port ?: 443).toString()) }
  var uuid by remember(existingConfig) { mutableStateOf(existingConfig?.uuid ?: "") }
  var sshUser by remember(existingConfig) { mutableStateOf(existingConfig?.sshUsername ?: "") }
  var sshPass by remember(existingConfig) { mutableStateOf(existingConfig?.sshPassword ?: "") }
  var network by remember(existingConfig) { mutableStateOf(existingConfig?.network ?: "TCP") }
  var security by remember(existingConfig) { mutableStateOf(existingConfig?.security ?: "None") }
  var sni by remember(existingConfig) { mutableStateOf(existingConfig?.sni ?: "") }
  var flow by remember(existingConfig) { mutableStateOf(existingConfig?.flow ?: "") }
  var useCustomPayload by remember(existingConfig) { mutableStateOf(existingConfig?.useCustomPayload ?: false) }
  var customPayload by remember(existingConfig) {
    mutableStateOf(
      existingConfig?.customPayload
        ?: "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]"
    )
  }
  var useProxy by remember(existingConfig) { mutableStateOf(existingConfig?.useProxy ?: false) }
  var proxyHost by remember(existingConfig) { mutableStateOf(existingConfig?.proxyHost ?: "") }
  var proxyPortText by remember(existingConfig) { mutableStateOf((existingConfig?.proxyPort ?: 8080).toString()) }
  var tunnelOverDns by remember(existingConfig) { mutableStateOf(existingConfig?.tunnelOverDns ?: true) }
  var slowDnsNameserver by remember(existingConfig) { mutableStateOf(existingConfig?.slowDnsNameserver ?: "") }
  var slowDnsPublicKey by remember(existingConfig) { mutableStateOf(existingConfig?.slowDnsPublicKey ?: "") }
  var dnsResolver by remember(existingConfig) { mutableStateOf(existingConfig?.dnsResolver ?: "1.1.1.1") }
  var expiryDays by remember { mutableIntStateOf(7) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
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
        // Import Tab matching screenshot 6 (4ad18f8a)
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
              text = "Copy a config anywhere — then tap Import from Clipboard. Supports nexora:// shares (incl. locked), vless/vmess links, JSON feeds, and .nxt / .ovpn files.",
              color = colors.textMuted,
              fontSize = 13.sp,
              lineHeight = 18.sp,
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = {
            val clip = clipboard.getText()?.text.orEmpty()
            if (clip.isBlank()) {
              onShowToast("Clipboard is empty")
            } else {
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
          Text("Pick .nxt / .ovpn file", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
      } else {
        // Manual Tab matching screenshots 2 & 3 (a6d415c0, cd62e393)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Use an official server",
              color = colors.textPrimary,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
            )
            Text(
              text = "Pick a tweak type — it rides every server supporting it (SlowDNS, SSH, V2Ray).",
              color = colors.textMuted,
              fontSize = 12.sp,
            )
          }
          Switch(
            checked = useOfficialServer,
            onCheckedChange = { useOfficialServer = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.emerald),
          )
        }

        Spacer(Modifier.height(14.dp))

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
                    subProtocol = when (eng) {
                      ProtocolEngine.V2RAY -> "VLESS"
                      ProtocolEngine.SSH -> if (tunnelOverDns) "SLOWDNS" else "SSH"
                      ProtocolEngine.OPENVPN -> "OVPN"
                    }
                  }
                  .padding(vertical = 10.dp),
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
          onValueChange = { configName = it },
          placeholder = "My SlowDNS Server",
          testTag = "config_name_input",
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Column(modifier = Modifier.weight(1.4f)) {
            Text("Description (optional)", color = colors.textMuted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            NexoraField(
              value = description,
              onValueChange = { description = it },
              placeholder = "All SIM / SlowDNS + SSH",
            )
          }
          Column(modifier = Modifier.weight(0.6f)) {
            Text("Country", color = colors.textMuted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            NexoraField(
              value = countryCode,
              onValueChange = { countryCode = it.uppercase().take(2) },
              placeholder = "BD",
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        // Quick Import Card
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.Bolt, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
          Text("QUICK IMPORT", color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(6.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Paste a nexora://, vless://, or vmess:// link to auto-fill fields.",
              color = colors.textMuted,
              fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = {
                val clip = clipboard.getText()?.text.orEmpty()
                if (clip.isBlank()) onShowToast("Clipboard is empty") else onImportRawText(clip)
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
        SectionLabel(Icons.Filled.Terminal, "CORE DETAILS")
        Spacer(Modifier.height(8.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Protocol", color = colors.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                SimpleDropdownField(
                  selected = subProtocol,
                  options = listOf("SLOWDNS", "SSH", "HTTP", "VLESS", "VMESS", "OVPN"),
                  onSelect = { subProtocol = it },
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Category", color = colors.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                SimpleDropdownField(
                  selected = if (category == TunnelCategory.VIP) "VIP" else "Tunnels",
                  options = listOf("Tunnels", "VIP"),
                  onSelect = { category = if (it == "VIP") TunnelCategory.VIP else TunnelCategory.TUNNELS },
                )
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Column(modifier = Modifier.weight(1.7f)) {
                Text("Host / Address", color = colors.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                NexoraField(
                  value = host,
                  onValueChange = { host = it },
                  placeholder = "sg1.example.com / 1.2.3.4",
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

            if (selectedEngine == ProtocolEngine.V2RAY) {
              Text("UUID", color = colors.textMuted, fontSize = 12.sp)
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                  NexoraField(value = uuid, onValueChange = { uuid = it }, placeholder = "xxxxxxxx-xxxx-...")
                }
                IconButton(onClick = { uuid = UUID.randomUUID().toString() }) {
                  Icon(Icons.Filled.Casino, "Generate UUID", tint = colors.emerald)
                }
              }
            } else {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("SSH Username", color = colors.textMuted, fontSize = 12.sp)
                  Spacer(Modifier.height(4.dp))
                  NexoraField(value = sshUser, onValueChange = { sshUser = it }, placeholder = "nexora-user")
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("SSH Password", color = colors.textMuted, fontSize = 12.sp)
                  Spacer(Modifier.height(4.dp))
                  NexoraField(value = sshPass, onValueChange = { sshPass = it }, placeholder = "••••••")
                }
              }
            }

            Text("Server Expiry Duration", color = colors.textMuted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(3, 5, 7, 30).forEach { days ->
                val active = expiryDays == days
                Surface(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expiryDays = days },
                  color = if (active) colors.emerald else colors.cardElevated,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = "+$days Days",
                    color = if (active) Color(0xFF041209) else colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        // TRANSPORT & SECURITY
        SectionLabel(Icons.Filled.Hub, "TRANSPORT & SECURITY")
        Spacer(Modifier.height(8.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Network", color = colors.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                SimpleDropdownField(
                  selected = network,
                  options = listOf("TCP", "UDP", "WS", "GRPC"),
                  onSelect = { network = it },
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Security", color = colors.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                SimpleDropdownField(
                  selected = security,
                  options = listOf("None", "TLS", "SSL"),
                  onSelect = { security = it },
                )
              }
            }
            Text("SNI Host / Bug Host", color = colors.textMuted, fontSize = 12.sp)
            NexoraField(value = sni, onValueChange = { sni = it }, placeholder = "e.g. cdn.example.com")
            Text("Flow (XTLS)", color = colors.textMuted, fontSize = 12.sp)
            NexoraField(value = flow, onValueChange = { flow = it }, placeholder = "xtls-rprx-vision — or leave empty")
          }
        }

        Spacer(Modifier.height(16.dp))

        // DPI BYPASS / INJECT
        SectionLabel(Icons.Filled.Http, "DPI BYPASS / INJECT")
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
              subtitle = "Send an HTTP header request before the tunnel handshake.",
              checked = useCustomPayload,
              onCheckedChange = { useCustomPayload = it },
            )
            if (useCustomPayload) {
              NexoraField(
                value = customPayload,
                onValueChange = { customPayload = it },
                placeholder = "GET / HTTP/1.1[crlf]Host: [host_port][crlf][crlf]",
                singleLine = false,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                  "WS Upgrade" to "GET / HTTP/1.1[crlf]Host: [host_port][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
                  "CONNECT" to "CONNECT [host_port] HTTP/1.1[crlf]Host: [host_port][crlf][crlf]",
                ).forEach { (label, tpl) ->
                  Surface(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { customPayload = tpl },
                    color = colors.emeraldContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = label,
                      color = colors.emerald,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }

            ToggleFeatureRow(
              icon = Icons.Filled.Hub,
              title = "Use Proxy",
              subtitle = "Route through an HTTP proxy (host:port).",
              checked = useProxy,
              onCheckedChange = { useProxy = it },
            )
            if (useProxy) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1.7f)) {
                  NexoraField(value = proxyHost, onValueChange = { proxyHost = it }, placeholder = "Proxy IP / Host")
                }
                Box(modifier = Modifier.weight(0.7f)) {
                  NexoraField(
                    value = proxyPortText,
                    onValueChange = { proxyPortText = it.filter(Char::isDigit).take(5) },
                    placeholder = "8080",
                    keyboardType = KeyboardType.Number,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        // SLOWDNS (DNSTT)
        SectionLabel(Icons.Filled.Waves, "SLOWDNS (DNSTT)")
        Spacer(Modifier.height(8.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(1.dp, if (tunnelOverDns) colors.emerald else colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToggleFeatureRow(
              icon = Icons.Filled.Waves,
              title = "Tunnel over DNS",
              subtitle = "Tunnel traffic over DNSTT using Nameserver & Public Key.",
              checked = tunnelOverDns,
              onCheckedChange = {
                tunnelOverDns = it
                if (it) {
                  if (network == "TCP") network = "UDP"
                  if (subProtocol == "SSH") subProtocol = "SLOWDNS"
                }
              },
            )
            if (tunnelOverDns) {
              Text("SlowDNS Nameserver (NS)", color = colors.textMuted, fontSize = 12.sp)
              NexoraField(
                value = slowDnsNameserver,
                onValueChange = { slowDnsNameserver = it },
                placeholder = "ns1.yourdomain.com",
                testTag = "slowdns_ns_input",
              )
              Text("SlowDNS Public Key (Hex)", color = colors.textMuted, fontSize = 12.sp)
              NexoraField(
                value = slowDnsPublicKey,
                onValueChange = { slowDnsPublicKey = it },
                placeholder = "64-char hex public key",
                testTag = "slowdns_key_input",
              )
              Text("DNS Resolver IP", color = colors.textMuted, fontSize = 12.sp)
              NexoraField(
                value = dnsResolver,
                onValueChange = { dnsResolver = it },
                placeholder = "1.1.1.1 or 8.8.8.8",
              )
            }
          }
        }

        Spacer(Modifier.height(20.dp))

        Button(
          onClick = {
            val cleanName = configName.trim().ifBlank {
              if (tunnelOverDns) "SlowDNS ${slowDnsNameserver.ifBlank { "Server" }}" else "Server ${host.ifBlank { "1" }}"
            }
            val now = System.currentTimeMillis()
            val expiresAt = now + expiryDays.toLong() * 24 * 60 * 60 * 1000
            val saved = TunnelConfig(
              id = existingConfig?.id ?: UUID.randomUUID().toString(),
              name = cleanName,
              description = description.trim().ifBlank {
                if (tunnelOverDns) "SlowDNS • $slowDnsNameserver" else "$subProtocol • $network"
              },
              countryCode = countryCode.ifBlank { "BD" },
              countryGroup = "${countryCode.ifBlank { "BD" }} CONFIGS",
              category = category.name,
              protocolEngine = selectedEngine.name,
              subProtocol = if (tunnelOverDns) "SLOWDNS" else subProtocol,
              host = host.trim().ifBlank { slowDnsNameserver.trim() },
              port = portText.toIntOrNull() ?: 443,
              uuid = uuid.trim(),
              sshUsername = sshUser.trim(),
              sshPassword = sshPass.trim(),
              network = network,
              security = security,
              sni = sni.trim(),
              flow = flow.trim(),
              useOfficialServer = useOfficialServer,
              useCustomPayload = useCustomPayload,
              customPayload = customPayload,
              useProxy = useProxy,
              proxyHost = proxyHost.trim(),
              proxyPort = proxyPortText.toIntOrNull() ?: 8080,
              tunnelOverDns = tunnelOverDns,
              slowDnsNameserver = slowDnsNameserver.trim(),
              slowDnsPublicKey = slowDnsPublicKey.trim(),
              dnsResolver = dnsResolver.trim().ifBlank { "1.1.1.1" },
              expiresAtMillis = expiresAt,
              lastPingMs = existingConfig?.lastPingMs,
              createdAtMillis = existingConfig?.createdAtMillis ?: now,
            )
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
}

@Composable
private fun SectionLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
  val colors = LocalNexoraColors.current
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
    Text(label, color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun ToggleFeatureRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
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
    )
  }
}

@Composable
private fun NexoraField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  singleLine: Boolean = true,
  keyboardType: KeyboardType = KeyboardType.Text,
  testTag: String? = null,
) {
  val colors = LocalNexoraColors.current
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = { Text(placeholder, color = colors.textDim, fontSize = 13.sp) },
    singleLine = singleLine,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
        Text("▾", color = colors.textMuted)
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
