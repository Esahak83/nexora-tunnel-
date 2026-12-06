package com.example.ui.screens

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings as AndroidSettings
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConnectionSession
import com.example.data.ConnectionStatus
import com.example.data.DeviceIdentity
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.formatBytesSpeed
import com.example.ui.components.formatBytesTotal
import com.example.ui.components.formatDuration
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vpn.HandshakeDiagnosticResult
import com.example.vpn.HotspotBridgeState
import com.example.vpn.TunnelRuntimeState
import java.security.MessageDigest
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

private data class InstalledAppEntry(
  val packageName: String,
  val label: String,
  val isSystemOnly: Boolean,
)

private fun Drawable.toScaledBitmap(sizePx: Int = 84): Bitmap {
  if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
    return Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
  }
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  setBounds(0, 0, sizePx, sizePx)
  draw(canvas)
  return bmp
}

@Composable
private fun AppPackageIcon(
  packageName: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = LocalNexoraColors.current
  val iconBitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        context.packageManager.getApplicationIcon(packageName).toScaledBitmap().asImageBitmap()
      }.getOrNull()
    }
  }

  Surface(
    modifier = modifier.size(36.dp),
    shape = RoundedCornerShape(10.dp),
    color = colors.cardElevated,
  ) {
    Box(contentAlignment = Alignment.Center) {
      val bmp = iconBitmap
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = null,
          modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(7.dp)),
          contentScale = ContentScale.Fit,
        )
      } else {
        Icon(Icons.Filled.Apps, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(18.dp))
      }
    }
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
  var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
  var showSystemApps by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }

  LaunchedEffect(Unit) {
    apps = withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val launcherPkgs = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        .mapTo(HashSet()) { it.activityInfo.packageName }

      pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .asSequence()
        .filter { it.packageName != context.packageName }
        .map { appInfo ->
          val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
            .getOrDefault(appInfo.packageName)
          val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            appInfo.packageName !in launcherPkgs
          InstalledAppEntry(
            packageName = appInfo.packageName,
            label = label.ifBlank { appInfo.packageName },
            isSystemOnly = isSystem,
          )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
        .toList()
    }
  }

  val mode = settings.splitTunnelMode.takeIf { it in listOf("Off", "Exclude", "Only these") } ?: "Off"
  val filteredApps = remember(apps, showSystemApps, searchQuery) {
    val q = searchQuery.trim()
    apps.filter { entry ->
      (showSystemApps || !entry.isSystemOnly) &&
        (q.isEmpty() || entry.label.contains(q, ignoreCase = true) || entry.packageName.contains(q, ignoreCase = true))
    }
  }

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
        .padding(end = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      SubScreenHeader("Split Tunnel", onBack, modifier = Modifier.weight(1f))
      IconButton(
        onClick = { showSystemApps = !showSystemApps },
        modifier = Modifier.testTag("split_tunnel_system_toggle"),
      ) {
        Icon(
          imageVector = if (showSystemApps) Icons.Filled.Android else Icons.Filled.Apps,
          contentDescription = if (showSystemApps) "Hide system apps" else "Show Android system apps",
          tint = colors.emerald,
        )
      }
    }

    // 3-tab segmented selector: Off | Exclude | Only these
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
      shape = RoundedCornerShape(14.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(
          Triple("Off", Icons.Filled.AllInclusive, "split_mode_off"),
          Triple("Exclude", Icons.Filled.Block, "split_mode_exclude"),
          Triple("Only these", Icons.Filled.CheckCircleOutline, "split_mode_only"),
        ).forEach { (tabMode, tabIcon, tag) ->
          val selected = mode == tabMode
          Surface(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                onUpdateSettings {
                  it.copy(
                    splitTunnelMode = tabMode,
                    splitTunnelEnabled = tabMode != "Off",
                  )
                }
              }
              .testTag(tag),
            shape = RoundedCornerShape(10.dp),
            color = if (selected) colors.emeraldContainer else Color.Transparent,
            border = if (selected) BorderStroke(1.dp, colors.emerald.copy(alpha = 0.7f)) else null,
          ) {
            Row(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = tabIcon,
                contentDescription = null,
                tint = if (selected) colors.emerald else colors.textMuted,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = tabMode,
                color = if (selected) colors.emerald else colors.textMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    if (mode == "Off") {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.emeraldContainer.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.Info, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(18.dp))
          Text(
            text = "Every app uses the tunnel. Switch mode to carve out exceptions.",
            color = colors.textPrimary,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = colors.emeraldContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Filled.AllInclusive, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(28.dp))
            }
          }
          Text(
            text = "Split tunneling is off",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          )
          Text(
            text = "All apps route through the VPN.",
            color = colors.textMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      if (settings.splitTunnelPackages.isEmpty()) {
        val listWord = if (mode == "Exclude") "exclude" else "include"
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          shape = RoundedCornerShape(14.dp),
          color = colors.amber.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
            Text(
              text = "Pick at least one app — the tunnel will not start with an empty $listWord list.",
              color = colors.textPrimary,
              fontSize = 12.sp,
              lineHeight = 16.sp,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
      } else {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          shape = RoundedCornerShape(14.dp),
          color = colors.emeraldContainer.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${settings.splitTunnelPackages.size} app${if (settings.splitTunnelPackages.size == 1) "" else "s"} ${if (mode == "Exclude") "bypassing VPN" else "using VPN"}",
              color = colors.textPrimary,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "Clear",
              color = colors.emerald,
              fontWeight = FontWeight.Bold,
              fontSize = 12.5.sp,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onUpdateSettings { it.copy(splitTunnelPackages = emptySet()) } }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Spacer(Modifier.height(10.dp))
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search apps...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textMuted) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = colors.textMuted)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      )

      Spacer(Modifier.height(10.dp))

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredApps, key = { it.packageName }) { app ->
          val checked = app.packageName in settings.splitTunnelPackages
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(13.dp))
              .clickable {
                onUpdateSettings { cur ->
                  val next = cur.splitTunnelPackages.toMutableSet()
                  if (checked) next.remove(app.packageName) else next.add(app.packageName)
                  cur.copy(splitTunnelPackages = next)
                }
              },
            color = colors.card,
            border = BorderStroke(1.dp, if (checked) colors.emerald else colors.cardBorder),
            shape = RoundedCornerShape(13.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppPackageIcon(packageName = app.packageName)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.label,
                  color = colors.textPrimary,
                  fontWeight = FontWeight.Medium,
                  fontSize = 14.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = app.packageName,
                  color = colors.textMuted,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.width(6.dp))
              Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                  checkedColor = colors.emerald,
                  checkmarkColor = Color(0xFF041209),
                ),
              )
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
  runtimeState: TunnelRuntimeState,
  settings: TunnelSettings,
  configs: List<TunnelConfig>,
  hotspotState: HotspotBridgeState,
  running: Boolean,
  result: HandshakeDiagnosticResult?,
  onRunDiagnostics: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val isConnected = runtimeState.status == ConnectionStatus.CONNECTED
  val isConnecting = runtimeState.status == ConnectionStatus.CONNECTING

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
      SubScreenHeader("Diagnostics", onBack, modifier = Modifier.weight(1f))
      IconButton(
        onClick = onRunDiagnostics,
        enabled = !running,
        modifier = Modifier.testTag("diagnostics_run_probe_button"),
      ) {
        if (running) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = colors.emerald, strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = "Run probe", tint = colors.emerald)
        }
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isConnected) colors.emeraldContainer.copy(alpha = 0.72f) else colors.card,
        border = BorderStroke(
          1.dp,
          if (isConnected) colors.emerald.copy(alpha = 0.55f) else colors.cardBorder,
        ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = if (isConnected) colors.emerald else colors.textMuted,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isConnected) {
              "Tunnel is up. Traffic counters below come from the native engine, and the state was confirmed via a real round-trip through the local SOCKS port."
            } else {
              "Tunnel is currently ${if (isConnecting) "connecting" else "disconnected"}. Connect to view live engine counters, or tap Refresh to run a handshake probe."
            },
            color = colors.textPrimary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
          )
        }
      }

      DiagnosticSectionCard("SESSION") {
        DiagnosticKvRow(
          label = "State",
          value = when (runtimeState.status) {
            ConnectionStatus.CONNECTED -> "Connected"
            ConnectionStatus.CONNECTING -> "Connecting"
            ConnectionStatus.ERROR -> "Error"
            ConnectionStatus.DISCONNECTED -> "Disconnected"
          },
          valueColor = if (isConnected) colors.emerald else if (isConnecting) colors.amber else colors.textMuted,
        )
        DiagnosticKvRow("Tunnel", activeConfig?.name ?: "None selected")
        DiagnosticKvRow("Uptime", formatDuration(runtimeState.elapsedSeconds), mono = true)
        DiagnosticKvRow(
          label = "ENDPOINT",
          value = activeConfig?.let {
            when {
              it.isLocked -> "Protected"
              it.useOfficialServer -> "Official Feed (${it.tweakType})"
              it.category != TunnelCategory.MY_CONFIGS.name -> "Protected"
              else -> {
                val h = it.host.ifBlank { it.slowDnsNameserver }.ifBlank { "-" }
                "$h:${it.port}"
              }
            }
          } ?: "-",
          mono = true,
        )
      }

      DiagnosticSectionCard("TRAFFIC") {
        DiagnosticKvRow("Download", formatBytesSpeed(runtimeState.downloadBps), valueColor = colors.emerald, mono = true)
        DiagnosticKvRow("Upload", formatBytesSpeed(runtimeState.uploadBps), valueColor = colors.emerald, mono = true)
        DiagnosticKvRow("Total down", formatBytesTotal(runtimeState.totalBytesIn), mono = true)
        DiagnosticKvRow("Total up", formatBytesTotal(runtimeState.totalBytesOut), mono = true)
      }

      DiagnosticSectionCard("TRANSPORT") {
        DiagnosticKvRow("Protocol", activeConfig?.protocolEngine ?: "-")
        DiagnosticKvRow("Network", activeConfig?.network ?: "-")
        DiagnosticKvRow("Security", activeConfig?.security?.uppercase(Locale.US) ?: "NONE")
        DiagnosticKvRow(
          label = "Inject",
          value = when {
            activeConfig == null -> "-"
            activeConfig.tunnelOverDns -> "SLOWDNS"
            activeConfig.useCustomPayload && activeConfig.enhancedPayload -> "PAYLOAD (SPLIT)"
            activeConfig.useCustomPayload -> "PAYLOAD"
            activeConfig.useProxy -> "PROXY"
            activeConfig.useOfficialServer -> activeConfig.tweakType
            else -> "DIRECT"
          },
        )
        DiagnosticKvRow(
          label = "SNI",
          value = activeConfig?.let {
            when {
              it.isLocked && it.sni.isNotBlank() -> "Protected"
              else -> it.sni.ifBlank { "-" }
            }
          } ?: "-",
        )
      }

      DiagnosticSectionCard("LOCAL PORTS") {
        DiagnosticKvRow(
          label = "SOCKS5",
          value = when {
            hotspotState.running -> "0.0.0.0:${hotspotState.socksSharePort}"
            runtimeState.socksPort > 0 -> "127.0.0.1:${runtimeState.socksPort}"
            else -> "0.0.0.0:10808"
          },
          mono = true,
        )
        DiagnosticKvRow(
          label = "DNS-over-TCP",
          value = if (runtimeState.socksPort > 0) "127.0.0.1:7353" else "Idle",
          mono = true,
        )
      }

      DiagnosticSectionCard("ENGINE & SOURCE") {
        DiagnosticKvRow("MTU", settings.mtu.toString(), mono = true)
        DiagnosticKvRow("DNS", settings.dnsServers.replace(",", " /").trim(), mono = true)
        DiagnosticKvRow(
          label = "Split mode",
          value = when (settings.splitTunnelMode) {
            "Exclude" -> "exclude (${settings.splitTunnelPackages.size})"
            "Only these" -> "include (${settings.splitTunnelPackages.size})"
            else -> "off"
          },
        )
        DiagnosticKvRow("Route rules", settings.routeRules.size.toString(), mono = true)
        DiagnosticKvRow("Official", "${configs.count { it.category != TunnelCategory.MY_CONFIGS.name }} tunnels")
        DiagnosticKvRow("Custom", "${configs.count { it.category == TunnelCategory.MY_CONFIGS.name }} tunnels")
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

      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun DiagnosticSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = title,
      color = colors.textDim,
      style = MaterialTheme.typography.labelMedium,
    )
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        content()
      }
    }
  }
}

@Composable
private fun DiagnosticKvRow(
  label: String,
  value: String,
  valueColor: Color? = null,
  mono: Boolean = false,
) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      color = colors.textMuted,
      fontSize = 12.5.sp,
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = value,
      color = valueColor ?: colors.textPrimary,
      fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.5.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun HistoryScreen(
  sessions: List<ConnectionSession>,
  runtimeState: TunnelRuntimeState,
  activeConfig: TunnelConfig?,
  configs: List<TunnelConfig>,
  onClearHistory: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val formatter = remember { SimpleDateFormat("HH:mm • d/M", Locale.US) }
  val isLiveConnected = runtimeState.status == ConnectionStatus.CONNECTED && activeConfig != null
  val countryByName = remember(configs) {
    configs.associate { it.name to it.countryCode.ifBlank { "BD" } }
  }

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

    if (sessions.isEmpty() && !isLiveConnected) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No VPN sessions recorded yet", color = colors.textMuted)
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isLiveConnected && activeConfig != null) {
          item(key = "live_session") {
            HistorySessionCard(
              configName = activeConfig.name,
              countryCode = activeConfig.countryCode.ifBlank { "BD" },
              timeLabel = formatter.format(Date(System.currentTimeMillis() - runtimeState.elapsedSeconds * 1000L)),
              protocolLabel = activeConfig.primarySummaryLabel(),
              durationSeconds = runtimeState.elapsedSeconds,
              bytesIn = runtimeState.totalBytesIn,
              bytesOut = runtimeState.totalBytesOut,
              isLive = true,
            )
          }
        }
        items(sessions, key = { it.id }) { session ->
          HistorySessionCard(
            configName = session.configName,
            countryCode = countryByName[session.configName] ?: "BD",
            timeLabel = formatter.format(Date(session.startedAtMillis)),
            protocolLabel = session.protocolLabel,
            durationSeconds = session.durationSeconds,
            bytesIn = session.bytesIn,
            bytesOut = session.bytesOut,
            isLive = false,
          )
        }
      }
    }
  }
}

@Composable
private fun HistorySessionCard(
  configName: String,
  countryCode: String,
  timeLabel: String,
  protocolLabel: String,
  durationSeconds: Long,
  bytesIn: Long,
  bytesOut: Long,
  isLive: Boolean,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = colors.card,
    border = BorderStroke(1.dp, if (isLive) colors.emerald.copy(alpha = 0.7f) else colors.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CountryFlagBadge(countryCode = countryCode, fontSize = 20.sp)
          Column {
            Text(
              text = configName,
              color = colors.textPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = timeLabel,
              color = colors.textMuted,
              fontSize = 11.5.sp,
            )
          }
        }

        if (isLive) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.emeraldContainer,
            border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
          ) {
            Text(
              text = "LIVE",
              color = colors.emerald,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(7.dp),
          color = colors.cardElevated,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Text(
            text = protocolLabel,
            color = colors.emerald,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(13.dp))
          Text(
            text = formatDuration(durationSeconds),
            color = colors.textPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(13.dp))
          Text(
            text = formatBytesTotal(bytesIn),
            color = colors.textPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(13.dp))
          Text(
            text = formatBytesTotal(bytesOut),
            color = colors.textPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyAccessScreen(
  settings: TunnelSettings,
  isUnlocked: Boolean,
  onUnlock: (String) -> Boolean,
  onLock: () -> Unit,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onResetPopupTimer: () -> Unit,
  onExportFeedJson: suspend () -> String,
  onReloadNow: () -> Unit,
  onRequestVipAccess: () -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  val deviceId = remember { DeviceIdentity.getHardwareId(context) }
  val deviceKey = remember(deviceId) { DeviceIdentity.getDeviceKey(deviceId) }
  val isVipApproved = remember(settings.approvedHardwareIds, deviceId) {
    DeviceIdentity.isVipApproved(settings.approvedHardwareIds, deviceId)
  }

  var showAdminPinBox by remember(isUnlocked) { mutableStateOf(isUnlocked) }
  var pinInput by remember { mutableStateOf("") }
  var feedUrl by remember(settings.remoteFeedUrl) { mutableStateOf(settings.remoteFeedUrl) }
  var telegramUrl by remember(settings.telegramUrl) { mutableStateOf(settings.telegramUrl) }
  var announcementBody by remember(settings.announcementBody) { mutableStateOf(settings.announcementBody) }
  var intervalHoursInput by remember(settings.announcementIntervalHours) {
    mutableStateOf(settings.announcementIntervalHours.coerceAtLeast(1).toString())
  }
  var approvedIdsInput by remember(settings.approvedHardwareIds) {
    mutableStateOf(settings.approvedHardwareIds.sorted().joinToString("\n"))
  }
  var newPin by remember(settings.adminPin) { mutableStateOf(settings.adminPin) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
  ) {
    SubScreenHeader("My Access", onBack)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Public VIP ACCESS Section
      Text(
        text = "VIP ACCESS",
        color = colors.textDim,
        style = MaterialTheme.typography.labelMedium,
      )
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(
          1.dp,
          if (isVipApproved) colors.emerald.copy(alpha = 0.55f) else colors.amber.copy(alpha = 0.55f),
        ),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (isVipApproved) Icons.Filled.Verified else Icons.Filled.Lock,
                contentDescription = null,
                tint = if (isVipApproved) colors.emerald else colors.amber,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isVipApproved) "VIP Active • Verified Device" else "Standard Device • VIP Locked",
                color = if (isVipApproved) colors.emerald else colors.amber,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
              )
            }
            IconButton(
              onClick = onReloadNow,
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Refresh access",
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Text(
            text = if (isVipApproved) {
              "Your Hardware ID is approved for all VIP tunnels. Sync anytime to keep servers up to date."
            } else {
              "Send your Hardware ID to the Admin Telegram Bot to unlock VIP tunnels. No customer login is needed."
            },
            color = colors.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
          )
          if (!isVipApproved) {
            Button(
              onClick = onRequestVipAccess,
              modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .testTag("my_access_request_vip_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emerald,
                contentColor = Color(0xFF041209),
              ),
            ) {
              Text("Request VIP Access via Telegram", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
          }
        }
      }

      // Public DEVICE Section
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.PhoneAndroid,
          contentDescription = "Device",
          tint = colors.emerald,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "DEVICE",
          color = colors.textDim,
          style = MaterialTheme.typography.labelMedium,
        )
      }
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Device ID", color = colors.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                  text = deviceId,
                  color = colors.textPrimary,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.5.sp,
                )
              }
              IconButton(
                onClick = {
                  clipboard.setText(AnnotatedString(deviceId))
                  onShowToast("Copied Device ID")
                },
              ) {
                Icon(Icons.Filled.ContentCopy, "Copy Device ID", tint = colors.emerald, modifier = Modifier.size(18.dp))
              }
            }
          }

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Device Key", color = colors.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                  text = deviceKey,
                  color = colors.textPrimary,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                )
              }
              IconButton(
                onClick = {
                  clipboard.setText(AnnotatedString(deviceKey))
                  onShowToast("Copied Device Key")
                },
              ) {
                Icon(Icons.Filled.ContentCopy, "Copy Device Key", tint = colors.emerald, modifier = Modifier.size(18.dp))
              }
            }
          }

          Text(
            text = "Tap the copy icon to share your Device ID privately with the admin or reseller; no customer login is needed.",
            color = colors.textMuted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
          )
        }
      }

      // Public LICENSE KEYS Section
      Text(
        text = "LICENSE KEYS",
        color = colors.textDim,
        style = MaterialTheme.typography.labelMedium,
      )
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Text(
          text = if (isVipApproved) {
            "VIP Hardware Access approved for $deviceKey. Synced automatically from the remote feed."
          } else {
            "No VIP approval on this device yet. Tap Request VIP Access above or tap any VIP server to notify the admin."
          },
          color = colors.textMuted,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          modifier = Modifier.padding(14.dp),
        )
      }

      // Separate ADMIN ACCESS Box at the bottom
      Text(
        text = "ADMIN ACCESS",
        color = colors.textDim,
        style = MaterialTheme.typography.labelMedium,
      )

      if (!isUnlocked) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { showAdminPinBox = !showAdminPinBox }
            .testTag("admin_access_entry_card"),
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  modifier = Modifier.size(34.dp),
                  shape = CircleShape,
                  color = colors.emeraldContainer,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(17.dp))
                  }
                }
                Column {
                  Text(
                    text = "Admin Key",
                    color = colors.textPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                  )
                  Text(
                    text = "Unlock Admin Studio with PIN",
                    color = colors.textMuted,
                    fontSize = 11.5.sp,
                  )
                }
              }
              Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Expand Admin Key",
                tint = colors.emerald,
              )
            }

            if (showAdminPinBox) {
              OutlinedTextField(
                value = pinInput,
                onValueChange = { pinInput = it },
                label = { Text("Enter Admin PIN") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_pin_input"),
              )
              Button(
                onClick = { onUnlock(pinInput) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .testTag("unlock_admin_button"),
                colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
              ) {
                Text("Unlock Admin Controls", fontWeight = FontWeight.Bold)
              }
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
              textStyle = TextStyle(fontFamily = HindSiliguriFontFamily, fontSize = 14.sp),
              modifier = Modifier.fillMaxWidth(),
            )

            // Telegram Popup Repeat Interval Controls
            val parsedHours = intervalHoursInput.toIntOrNull()?.coerceAtLeast(1) ?: settings.announcementIntervalHours
            val intervalMs = parsedHours.toLong() * 3_600_000L
            val nowMs = System.currentTimeMillis()
            val remainingMs = if (settings.lastAnnouncementShownAtMs <= 0L) {
              0L
            } else {
              (settings.lastAnnouncementShownAtMs + intervalMs - nowMs).coerceAtLeast(0L)
            }
            val remHours = (remainingMs / 3_600_000L).toInt()
            val remMins = ((remainingMs % 3_600_000L) / 60_000L).toInt()
            val timerStatusText = when {
              settings.hideAnnouncement -> "Popup disabled by user • Turn switch on to re-enable"
              settings.lastAnnouncementShownAtMs <= 0L -> "Shows on first install • Then every ${parsedHours}h"
              remainingMs <= 0L -> "Interval reached • Will show on next open (every ${parsedHours}h)"
              else -> "Every ${parsedHours}h • Next popup in ${remHours}h ${remMins}m"
            }

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = colors.cardElevated,
              border = BorderStroke(1.dp, colors.cardBorder),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Telegram Popup Counter",
                      color = colors.textPrimary,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 13.sp,
                    )
                    Text(
                      text = timerStatusText,
                      color = colors.emerald,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 11.sp,
                    )
                  }
                  Switch(
                    checked = !settings.hideAnnouncement,
                    onCheckedChange = { enabled ->
                      onUpdateSettings { it.copy(hideAnnouncement = !enabled) }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041209), checkedTrackColor = colors.emerald),
                  )
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(12, 24, 36, 48, 72).forEach { hours ->
                    val selected = intervalHoursInput == hours.toString()
                    Surface(
                      onClick = { intervalHoursInput = hours.toString() },
                      shape = RoundedCornerShape(10.dp),
                      color = if (selected) colors.emerald else colors.card,
                      border = BorderStroke(1.dp, if (selected) colors.emerald else colors.cardBorder),
                      modifier = Modifier.testTag("popup_interval_${hours}h"),
                    ) {
                      Text(
                        text = "${hours}h",
                        color = if (selected) Color(0xFF041209) else colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = intervalHoursInput,
                    onValueChange = { raw ->
                      val digits = raw.filter { it.isDigit() }.take(4)
                      intervalHoursInput = digits
                    },
                    label = { Text("Repeat Interval (Hours)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("popup_interval_hours_input"),
                  )
                  OutlinedButton(
                    onClick = onResetPopupTimer,
                    border = BorderStroke(1.dp, colors.emerald),
                    modifier = Modifier.testTag("reset_popup_timer_button"),
                  ) {
                    Text("Reset Timer", color = colors.emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }

            OutlinedTextField(
              value = newPin,
              onValueChange = { newPin = it.trim() },
              label = { Text("Change Admin PIN") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
              value = approvedIdsInput,
              onValueChange = { approvedIdsInput = it },
              label = { Text("Approved VIP Hardware IDs (one per line)") },
              placeholder = { Text("NEXORA-A1B2C3D\n32-char hardware ID...") },
              textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
              minLines = 2,
              maxLines = 4,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_approved_hardware_ids_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val currentSet = approvedIdsInput
                    .split(',', '\n', ' ')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableSet()
                  currentSet += deviceKey
                  approvedIdsInput = currentSet.sorted().joinToString("\n")
                  onShowToast("Added $deviceKey — tap Save Admin Settings")
                },
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
              ) {
                Text("Add My Device ($deviceKey)", color = colors.emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
              }
            }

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
                val validHours = intervalHoursInput.toIntOrNull()?.coerceAtLeast(1) ?: settings.announcementIntervalHours
                intervalHoursInput = validHours.toString()
                val parsedApprovedIds = approvedIdsInput
                  .split(',', '\n', ' ')
                  .map { it.trim() }
                  .filter { it.isNotEmpty() }
                  .toSet()
                onUpdateSettings {
                  it.copy(
                    remoteFeedUrl = feedUrl.trim(),
                    telegramUrl = telegramUrl.trim().ifBlank { "https://t.me/NexoraZone45" },
                    announcementBody = announcementBody,
                    announcementIntervalHours = validHours,
                    adminPin = newPin.ifBlank { it.adminPin },
                    approvedHardwareIds = parsedApprovedIds,
                  )
                }
                onShowToast("Admin configuration saved (${parsedApprovedIds.size} VIP IDs, ${validHours}h popup)")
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
internal fun SubScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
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

