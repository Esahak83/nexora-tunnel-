package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TunnelSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily

private enum class EngineDialogType {
  MTU,
  DNS,
  PING_TARGET,
  KEEPALIVE,
  DIRECT_BLOCK,
  TLS_MUX,
  WALLPAPER,
}

@Composable
fun SettingsScreen(
  settings: TunnelSettings,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onOpenSplitTunnel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  var activeDialog by remember { mutableStateOf<EngineDialogType?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp)
      .padding(top = 8.dp, bottom = 108.dp),
  ) {
    Text(
      text = "Settings",
      color = colors.textPrimary,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
    )

    Spacer(Modifier.height(16.dp))

    // CONNECTION section
    SectionHeader(Icons.Filled.Link, "CONNECTION")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ConnectionToggleCard(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Bolt,
        title = "Wake Lock",
        subtitle = "Keep the CPU awake while connected",
        checked = settings.wakeLock,
        onCheckedChange = { v -> onUpdateSettings { it.copy(wakeLock = v) } },
        testTag = "setting_wake_lock",
      )
      ConnectionToggleCard(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Sync,
        title = "Auto Reconnect",
        subtitle = "Reconnect automatically if the tunnel drops",
        checked = settings.autoReconnect,
        onCheckedChange = { v -> onUpdateSettings { it.copy(autoReconnect = v) } },
        testTag = "setting_auto_reconnect",
      )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ConnectionToggleCard(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Block,
        title = "Kill Switch",
        subtitle = "Block all traffic if the VPN drops",
        checked = settings.killSwitch,
        onCheckedChange = { v -> onUpdateSettings { it.copy(killSwitch = v) } },
        testTag = "setting_kill_switch",
      )
      ConnectionToggleCard(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Lan,
        title = "Bypass LAN",
        subtitle = "Keep local network traffic outside the tunnel",
        checked = settings.bypassLan,
        onCheckedChange = { v -> onUpdateSettings { it.copy(bypassLan = v) } },
        testTag = "setting_bypass_lan",
      )
    }

    Spacer(Modifier.height(20.dp))

    // APPEARANCE section
    SectionHeader(Icons.Filled.Palette, "APPEARANCE")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              IconBadge(Icons.Filled.DarkMode)
              Text("Theme", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Switch(
              checked = settings.darkTheme,
              onCheckedChange = { dark -> onUpdateSettings { it.copy(darkTheme = dark) } },
              colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041209), checkedTrackColor = colors.emerald),
            )
          }
          Spacer(Modifier.height(8.dp))
          Text("Switch between the dark and light palettes", color = colors.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
        }
      }

      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Image,
        title = "Wallpaper Mode",
        subtitle = "Device wallpaper behind a glass UI",
        value = settings.wallpaperMode,
        onClick = { activeDialog = EngineDialogType.WALLPAPER },
      )
    }

    Spacer(Modifier.height(20.dp))

    // ENGINE section
    SectionHeader(Icons.Filled.Memory, "ENGINE")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Code,
        title = "MTU",
        subtitle = "Lower it if pages stall on mobile data",
        value = settings.mtu.toString(),
        onClick = { activeDialog = EngineDialogType.MTU },
      )
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Dns,
        title = "DNS Servers",
        subtitle = "Resolvers used inside the tunnel, in order",
        value = settings.dnsServers,
        onClick = { activeDialog = EngineDialogType.DNS },
      )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Speed,
        title = "Ping Target",
        subtitle = "What the latency probe actually requests",
        value = settings.pingTarget,
        onClick = { activeDialog = EngineDialogType.PING_TARGET },
      )
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Security,
        title = "Keepalive",
        subtitle = "Balance battery drain and idle tunnel drops",
        value = settings.keepalive,
        onClick = { activeDialog = EngineDialogType.KEEPALIVE },
      )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.AutoMirrored.Filled.CallSplit,
        title = "Split Tunnel",
        subtitle = "Choose which apps use the tunnel",
        value = if (settings.splitTunnelEnabled) "${settings.splitTunnelPackages.size} bypassed" else "Off",
        onClick = onOpenSplitTunnel,
      )
      EngineTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.AltRoute,
        title = "Direct / Block",
        subtitle = "Send domains around the tunnel or drop them",
        value = settings.directBlockRule,
        onClick = { activeDialog = EngineDialogType.DIRECT_BLOCK },
      )
    }
    Spacer(Modifier.height(10.dp))
    EngineTile(
      modifier = Modifier.fillMaxWidth(),
      icon = Icons.Filled.Hub,
      title = "TLS & Mux",
      subtitle = "Fragment the ClientHello, reuse connections",
      value = settings.tlsMuxMode,
      onClick = { activeDialog = EngineDialogType.TLS_MUX },
    )
  }

  activeDialog?.let { dlg ->
    EngineEditorDialog(
      type = dlg,
      settings = settings,
      onDismiss = { activeDialog = null },
      onSave = { transform ->
        onUpdateSettings(transform)
        activeDialog = null
      },
    )
  }
}

@Composable
private fun SectionHeader(icon: ImageVector, label: String) {
  val colors = LocalNexoraColors.current
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
    Text(label, color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun IconBadge(icon: ImageVector) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = Modifier.size(28.dp),
    shape = RoundedCornerShape(8.dp),
    color = colors.emeraldContainer,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
    }
  }
}

@Composable
private fun ConnectionToggleCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable { onCheckedChange(!checked) }
      .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = colors.card,
    border = BorderStroke(
      width = if (checked) 1.3.dp else 1.dp,
      color = if (checked) colors.emerald else colors.cardBorder,
    ),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconBadge(icon)
          Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Switch(
          checked = checked,
          onCheckedChange = onCheckedChange,
          colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041209), checkedTrackColor = colors.emerald),
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(subtitle, color = colors.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
    }
  }
}

@Composable
private fun EngineTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  value: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IconBadge(icon)
          Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textDim, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.height(8.dp))
      Text(subtitle, color = colors.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
      Spacer(Modifier.height(8.dp))
      Text(
        text = value,
        color = colors.textPrimary,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun EngineEditorDialog(
  type: EngineDialogType,
  settings: TunnelSettings,
  onDismiss: () -> Unit,
  onSave: ((TunnelSettings) -> TunnelSettings) -> Unit,
) {
  val colors = LocalNexoraColors.current
  var inputText by remember(type) {
    mutableStateOf(
      when (type) {
        EngineDialogType.MTU -> settings.mtu.toString()
        EngineDialogType.DNS -> settings.dnsServers
        EngineDialogType.PING_TARGET -> settings.pingTarget
        EngineDialogType.KEEPALIVE -> settings.keepalive
        EngineDialogType.DIRECT_BLOCK -> settings.directBlockRule
        EngineDialogType.TLS_MUX -> settings.tlsMuxMode
        EngineDialogType.WALLPAPER -> settings.wallpaperMode
      }
    )
  }

  val presets = when (type) {
    EngineDialogType.PING_TARGET -> listOf("Default", "1.1.1.1", "8.8.8.8", "google.com")
    EngineDialogType.KEEPALIVE -> listOf("Aggressive", "Balanced", "Battery Saver")
    EngineDialogType.DIRECT_BLOCK -> listOf("None", "Bypass CN/BD", "Block Ads DNS")
    EngineDialogType.TLS_MUX -> listOf("Custom", "Standard TLS", "Fragment + Mux")
    EngineDialogType.WALLPAPER -> listOf("Off", "Subtle Glow", "Matrix Tint")
    else -> emptyList()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = {
      Text(
        text = when (type) {
          EngineDialogType.MTU -> "Configure MTU"
          EngineDialogType.DNS -> "DNS Servers"
          EngineDialogType.PING_TARGET -> "Ping Target"
          EngineDialogType.KEEPALIVE -> "Keepalive Profile"
          EngineDialogType.DIRECT_BLOCK -> "Direct / Block Rules"
          EngineDialogType.TLS_MUX -> "TLS & Mux Mode"
          EngineDialogType.WALLPAPER -> "Wallpaper Mode"
        },
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (presets.isNotEmpty()) {
          presets.forEach { option ->
            val selected = inputText == option
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { inputText = option },
              color = if (selected) colors.emeraldContainer else colors.cardElevated,
              border = BorderStroke(1.dp, if (selected) colors.emerald else colors.cardBorder),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = option,
                color = if (selected) colors.emerald else colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        } else {
          OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = if (type == EngineDialogType.MTU) it.filter(Char::isDigit).take(4) else it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = if (type == EngineDialogType.MTU) KeyboardType.Number else KeyboardType.Text
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave { cur ->
            when (type) {
              EngineDialogType.MTU -> cur.copy(mtu = (inputText.toIntOrNull() ?: 1500).coerceIn(1200, 1600))
              EngineDialogType.DNS -> cur.copy(dnsServers = inputText.ifBlank { "8.8.8.8, 1.1.1.1" })
              EngineDialogType.PING_TARGET -> cur.copy(pingTarget = inputText)
              EngineDialogType.KEEPALIVE -> cur.copy(keepalive = inputText)
              EngineDialogType.DIRECT_BLOCK -> cur.copy(directBlockRule = inputText)
              EngineDialogType.TLS_MUX -> cur.copy(tlsMuxMode = inputText)
              EngineDialogType.WALLPAPER -> cur.copy(wallpaperMode = inputText)
            }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        Text("Apply", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
    },
  )
}
