package com.example.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import com.example.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConnectionSession
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import com.example.ui.components.formatBytesTotal
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vpn.HandshakeDiagnosticResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NexoraDrawerContent(
  onSettingsClick: () -> Unit,
  onSpeedTestClick: () -> Unit,
  onHotspotShareClick: () -> Unit,
  onDiagnosticsClick: () -> Unit,
  onHistoryClick: () -> Unit,
  onMyAccessClick: () -> Unit,
  onApnSettingsClick: () -> Unit,
  onNetworkSwitcherClick: () -> Unit,
  onBatteryOptClick: () -> Unit,
  onReloadConfigsClick: () -> Unit,
  onHelpCenterClick: () -> Unit,
  onAboutClick: () -> Unit,
  onDeveloperInfoClick: () -> Unit,
  onPreviewSplashClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.card)
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 18.dp, vertical = 16.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_nexora_logo),
        contentDescription = "NEXORA TUNNEL Logo",
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(12.dp)),
      )
      Column {
        Text(
          text = "NEXORA TUNNEL",
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
        )
        Text(
          text = "v${BuildConfig.VERSION_NAME} • multi-protocol",
          color = colors.textMuted,
          fontSize = 12.sp,
        )
      }
    }

    Spacer(Modifier.height(22.dp))
    DrawerSectionLabel("QUICK")
    DrawerRow(Icons.Filled.Tune, "Settings", onSettingsClick)
    DrawerRow(Icons.Filled.Speed, "Speed Test", onSpeedTestClick)

    Spacer(Modifier.height(16.dp))
    DrawerSectionLabel("ADVANCED")
    DrawerRow(Icons.Filled.WifiTethering, "Hotspot Share", onHotspotShareClick)
    DrawerRow(Icons.Filled.MonitorHeart, "Diagnostics", onDiagnosticsClick)
    DrawerRow(Icons.Filled.History, "Connection History", onHistoryClick)
    DrawerRow(Icons.Filled.Key, "My Access", onMyAccessClick)

    Spacer(Modifier.height(16.dp))
    DrawerSectionLabel("SYSTEM")
    DrawerRow(Icons.Filled.SimCard, "APN Settings", onApnSettingsClick)
    DrawerRow(Icons.Filled.SignalCellularAlt, "4G/5G Switcher", onNetworkSwitcherClick)
    DrawerRow(Icons.Filled.BatteryChargingFull, "Battery Optimization", onBatteryOptClick)
    DrawerRow(Icons.Filled.Refresh, "Reload Configs", onReloadConfigsClick)
    DrawerRow(Icons.AutoMirrored.Filled.HelpOutline, "Help Center", onHelpCenterClick)
    DrawerRow(Icons.Filled.Info, "About", onAboutClick)
    DrawerRow(Icons.Filled.PlayArrow, "Preview Intro Animation", onPreviewSplashClick)
    DrawerRow(
      icon = Icons.Filled.Person,
      title = "Developer Info",
      onClick = onDeveloperInfoClick,
      modifier = Modifier.testTag("drawer_developer_info"),
    )
  }
}

@Composable
private fun DrawerSectionLabel(label: String) {
  val colors = LocalNexoraColors.current
  Text(
    text = label,
    color = colors.textDim,
    style = MaterialTheme.typography.labelMedium,
    modifier = Modifier.padding(bottom = 6.dp),
  )
}

@Composable
private fun DrawerRow(
  icon: ImageVector,
  title: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(icon, contentDescription = title, tint = colors.textMuted, modifier = Modifier.size(20.dp))
    Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
  }
}

@Composable
fun SplitTunnelScreen(
  settings: TunnelSettings,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val context = LocalContext.current
  var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

  LaunchedEffect(Unit) {
    apps = withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .distinctBy { it.first }
        .filter { it.first != context.packageName }
        .sortedBy { it.second }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SubScreenHeader("Split Tunnel", onBack)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Bypass Selected Apps", color = colors.textPrimary, fontWeight = FontWeight.Bold)
        Text("Checked apps will skip the VPN tunnel directly.", color = colors.textMuted, fontSize = 12.sp)
      }
      Switch(
        checked = settings.splitTunnelEnabled,
        onCheckedChange = { enabled -> onUpdateSettings { it.copy(splitTunnelEnabled = enabled) } },
        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041209), checkedTrackColor = colors.emerald),
      )
    }
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(apps, key = { it.first }) { (pkg, label) ->
        val checked = pkg in settings.splitTunnelPackages
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
              onUpdateSettings { cur ->
                val next = cur.splitTunnelPackages.toMutableSet()
                if (checked) next.remove(pkg) else next.add(pkg)
                cur.copy(splitTunnelPackages = next)
              }
            },
          color = colors.card,
          border = BorderStroke(1.dp, if (checked) colors.emerald else colors.cardBorder),
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = null,
              colors = CheckboxDefaults.colors(checkedColor = colors.emerald),
            )
            Spacer(Modifier.width(8.dp))
            Column {
              Text(label, color = colors.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
              Text(pkg, color = colors.textMuted, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
fun DiagnosticsScreen(
  activeConfig: TunnelConfig?,
  running: Boolean,
  result: HandshakeDiagnosticResult?,
  onRunDiagnostics: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SubScreenHeader("Protocol Diagnostics", onBack)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Target Profile", color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
          Text(activeConfig?.name ?: "None selected", color = colors.textPrimary, fontWeight = FontWeight.Bold)
          Text(
            text = if (activeConfig != null) {
              "Mode: ${activeConfig.primarySummaryLabel()} • Host: ${activeConfig.host}:${activeConfig.port}" +
                if (activeConfig.tunnelOverDns) "\nSlowDNS NS: ${activeConfig.slowDnsNameserver}" else ""
            } else {
              "Select a server first"
            },
            color = colors.textMuted,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
          )
        }
      }

      Button(
        onClick = onRunDiagnostics,
        enabled = !running,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        if (running) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF041209), strokeWidth = 2.dp)
        } else {
          Text("Run SlowDNS / SNI / SSH Probe", fontWeight = FontWeight.Bold)
        }
      }

      result?.let { res ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, if (res.success) colors.emerald else colors.amber),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = res.summary,
              color = if (res.success) colors.emerald else colors.amber,
              fontWeight = FontWeight.Bold,
            )
            res.steps.forEach { step ->
              Text(
                text = step,
                color = colors.textPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun HistoryScreen(
  sessions: List<ConnectionSession>,
  onClearHistory: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val formatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      SubScreenHeader("Connection History", onBack, modifier = Modifier.weight(1f))
      IconButton(onClick = onClearHistory) {
        Icon(Icons.Filled.DeleteOutline, "Clear History", tint = colors.emerald)
      }
    }

    if (sessions.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No VPN sessions recorded yet", color = colors.textMuted)
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(sessions, key = { it.id }) { session ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(session.configName, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Text(session.protocolLabel, color = colors.emerald, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
              }
              Text(
                text = "${formatter.format(Date(session.startedAtMillis))} • Duration ${formatDuration(session.durationSeconds)}",
                color = colors.textMuted,
                fontSize = 12.sp,
              )
              Text(
                text = "↓ ${formatBytesTotal(session.bytesIn)}  ↑ ${formatBytesTotal(session.bytesOut)} • Avg Ping ${session.avgPingMs}ms",
                color = colors.textPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun MyAccessScreen(
  settings: TunnelSettings,
  isUnlocked: Boolean,
  onUnlock: (String) -> Boolean,
  onLock: () -> Unit,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onExportFeedJson: suspend () -> String,
  onReloadNow: () -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var pinInput by remember { mutableStateOf("") }
  var feedUrl by remember(settings.remoteFeedUrl) { mutableStateOf(settings.remoteFeedUrl) }
  var telegramUrl by remember(settings.telegramUrl) { mutableStateOf(settings.telegramUrl) }
  var announcementBody by remember(settings.announcementBody) { mutableStateOf(settings.announcementBody) }
  var newPin by remember(settings.adminPin) { mutableStateOf(settings.adminPin) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SubScreenHeader("My Access (Admin Studio)", onBack)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (!isUnlocked) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Enter Admin PIN", color = colors.textPrimary, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Default PIN is 2026 (you can change it after unlocking).", color = colors.textMuted, fontSize = 12.sp)
            OutlinedTextField(
              value = pinInput,
              onValueChange = { pinInput = it },
              label = { Text("Admin PIN") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_pin_input"),
            )
            Button(
              onClick = { onUnlock(pinInput) },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("unlock_admin_button"),
              colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
            ) {
              Text("Unlock Admin Controls", fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("GitHub Raw / Remote Config Feed", color = colors.emerald, fontWeight = FontWeight.Bold)
            Text(
              text = "Paste your GitHub Gist/Raw JSON URL here. Whenever you renew servers and update the Gist, users tap Reload to auto-update.",
              color = colors.textMuted,
              fontSize = 12.sp,
            )
            OutlinedTextField(
              value = feedUrl,
              onValueChange = { feedUrl = it },
              label = { Text("Remote JSON Feed URL") },
              placeholder = { Text("https://gist.githubusercontent.com/.../raw/configs.json") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = telegramUrl,
              onValueChange = { telegramUrl = it },
              label = { Text("Telegram Channel URL") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = announcementBody,
              onValueChange = { announcementBody = it },
              label = { Text("Announcement Message") },
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = newPin,
              onValueChange = { newPin = it.trim() },
              label = { Text("Change Admin PIN") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Auto-hide expired servers", color = colors.textPrimary, fontSize = 13.sp)
              Switch(
                checked = settings.autoHideExpired,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideExpired = v) } },
                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041209), checkedTrackColor = colors.emerald),
              )
            }

            Button(
              onClick = {
                onUpdateSettings {
                  it.copy(
                    remoteFeedUrl = feedUrl.trim(),
                    telegramUrl = telegramUrl.trim().ifBlank { "https://t.me/NexoraZone45" },
                    announcementBody = announcementBody,
                    adminPin = newPin.ifBlank { it.adminPin },
                  )
                }
                onShowToast("Admin configuration saved")
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
            ) {
              Text("Save Admin Settings", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = {
                scope.launch {
                  val json = onExportFeedJson()
                  clipboard.setText(AnnotatedString(json))
                  onShowToast("Copied full Feed JSON! Paste into your GitHub Gist.")
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              border = BorderStroke(1.dp, colors.emerald),
            ) {
              Icon(Icons.Filled.ContentCopy, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Copy Feed JSON for GitHub Gist", color = colors.emerald, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(onClick = onReloadNow, modifier = Modifier.weight(1f)) {
                Text("Test Sync Now", color = colors.textPrimary)
              }
              OutlinedButton(onClick = onLock, modifier = Modifier.weight(1f)) {
                Text("Lock Admin", color = colors.amber)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack) {
      Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.textPrimary)
    }
    Spacer(Modifier.width(4.dp))
    Text(
      text = title,
      color = colors.textPrimary,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
    )
  }
}

@Composable
fun SpeedTestDialog(
  running: Boolean,
  result: Pair<Int, String>?,
  onRunAgain: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = { Text("Speed Test", color = colors.textPrimary, fontFamily = SpaceGroteskFontFamily) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (running) {
          CircularProgressIndicator(color = colors.emerald)
          Text("Measuring ping & download throughput...", color = colors.textMuted, fontSize = 13.sp)
        } else if (result != null) {
          Text(
            text = result.second,
            color = colors.emerald,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
          )
          Text(
            text = "Latency: ${if (result.first > 0) "${result.first} ms" else "Unreachable"}",
            color = colors.textMuted,
            fontFamily = JetBrainsMonoFontFamily,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onRunAgain,
        enabled = !running,
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        Text("Run Again", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = colors.textMuted) }
    },
  )
}

@Composable
fun InfoToolDialog(
  title: String,
  body: String,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
    title = { Text(title, color = colors.textPrimary, fontFamily = SpaceGroteskFontFamily) },
    text = { Text(body, color = colors.textMuted, fontSize = 13.sp, lineHeight = 19.sp) },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        Text("OK", fontWeight = FontWeight.Bold)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperInfoScreen(
  onOpenTelegram: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val telegramHandleUrl = "https://t.me/esahak87"
  val techInterests = remember {
    listOf(
      "Termux",
      "Kali Linux",
      "VPS Server",
      "Free Internet",
      "Root Android",
      "App Development",
      "Web Development",
      "Cyber Security",
      "Tg Bot",
      "Mini Web Develop",
      "Everything",
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SubScreenHeader("Developer Info", onBack)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Developer Profile Card matching reference biodata layout
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Text(
            text = "\uD83D\uDC68\u200D\uD83D\uDCBB  Developer Profile",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_developer_avatar),
              contentDescription = "ESAHAKツ Profile Picture",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .border(2.5.dp, colors.emerald, CircleShape),
            )

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(
                text = "ESAHAKツ",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
              )
              Text(
                text = "Magura Polytechnic Institute",
                color = colors.textMuted,
                fontSize = 13.sp,
              )
              Text(
                text = "Mechanical Technology",
                color = colors.textMuted,
                fontSize = 13.sp,
              )
              Text(
                text = "6th Semester",
                color = colors.textMuted,
                fontSize = 13.sp,
              )
              Text(
                text = "Interest: Mechatronics",
                color = colors.textMuted,
                fontSize = 13.sp,
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Technology Interests",
              color = colors.textMuted,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              techInterests.forEach { tag ->
                Surface(
                  shape = RoundedCornerShape(50),
                  color = colors.cardElevated,
                  border = BorderStroke(1.dp, colors.cardBorder),
                ) {
                  Text(
                    text = tag,
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }

          // Bottom bar: Developed By ESAHAKツ + Telegram Icon (@esahak87)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Text(
              text = "Developed By ESAHAKツ",
              color = colors.textPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
            )
            Spacer(Modifier.width(12.dp))
            Surface(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable { onOpenTelegram(telegramHandleUrl) }
                .testTag("dev_telegram_cta_button"),
              shape = CircleShape,
              color = colors.telegramBlue,
            ) {
              Box(contentAlignment = Alignment.Center) {
                TelegramPlaneIcon(tint = Color.White, modifier = Modifier.size(20.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TelegramPlaneIcon(tint: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val outer = Path().apply {
      moveTo(w * 0.94f, h * 0.14f)
      lineTo(w * 0.06f, h * 0.48f)
      lineTo(w * 0.34f, h * 0.59f)
      lineTo(w * 0.78f, h * 0.30f)
      lineTo(w * 0.44f, h * 0.64f)
      lineTo(w * 0.42f, h * 0.88f)
      lineTo(w * 0.56f, h * 0.73f)
      lineTo(w * 0.78f, h * 0.89f)
      close()
    }
    drawPath(path = outer, color = tint)
  }
}

