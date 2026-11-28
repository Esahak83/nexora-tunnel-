package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.TunnelSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EngineDialogType {
  MTU,
  DNS,
  PING_TARGET,
  KEEPALIVE,
  DIRECT_BLOCK,
  TLS_MUX,
}

val AdminWallpaperPresets = listOf(
  "Off",
  "Emerald Matrix",
  "Obsidian Cyber",
  "Aurora Pulse",
  "Midnight Gold",
)

@Composable
fun WallpaperBackdrop(
  wallpaperMode: String,
  wallpaperUri: String,
  dim: Float,
  blur: Float,
  modifier: Modifier = Modifier,
) {
  val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blur > 0.01f) {
    Modifier.blur((blur * 22f).dp)
  } else {
    Modifier
  }

  Box(modifier = modifier) {
    if (wallpaperMode == "Gallery" && wallpaperUri.isNotBlank()) {
      val imageModel = remember(wallpaperUri) {
        val file = File(wallpaperUri)
        if (file.exists()) file else Uri.parse(wallpaperUri)
      }
      AsyncImage(
        model = imageModel,
        contentDescription = "Active Wallpaper",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .then(blurModifier),
      )
    } else if (wallpaperMode != "Off") {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .then(blurModifier),
      ) {
        val gradientColors = when (wallpaperMode) {
          "Emerald Matrix" -> listOf(Color(0xFF041C10), Color(0xFF083E24), Color(0xFF020B06))
          "Obsidian Cyber" -> listOf(Color(0xFF07131B), Color(0xFF0E3440), Color(0xFF04090D))
          "Aurora Pulse" -> listOf(Color(0xFF081D16), Color(0xFF005C3B), Color(0xFF091423))
          "Midnight Gold" -> listOf(Color(0xFF171305), Color(0xFF3A2C0A), Color(0xFF080807))
          else -> listOf(Color(0xFF070B08), Color(0xFF0D1710))
        }
        drawRect(brush = Brush.linearGradient(gradientColors))
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(gradientColors[1].copy(alpha = 0.7f), Color.Transparent),
            center = Offset(size.width * 0.25f, size.height * 0.3f),
            radius = size.maxDimension * 0.6f,
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00F076).copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.8f, size.height * 0.75f),
            radius = size.maxDimension * 0.5f,
          ),
        )
      }
    }
    if (wallpaperMode != "Off") {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.9f))),
      )
    }
  }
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
  var showWallpaperSheet by remember { mutableStateOf(false) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val compact = maxHeight < 630.dp
    val cardPadV = if (compact) 7.dp else 9.dp
    val rowGap = if (compact) 6.dp else 8.dp

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = maxHeight)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp)
        .padding(top = 6.dp, bottom = 6.dp),
    ) {
      Text(
        text = "Settings",
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
      )

      Spacer(modifier = Modifier.weight(0.45f).heightIn(min = 6.dp))

      // CONNECTION section (2x2 uniform height cards)
      SectionHeader(Icons.Filled.Link, "CONNECTION")
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ConnectionToggleCard(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Bolt,
          title = "Wake Lock",
          subtitle = "Keep the CPU awake while connected",
          checked = settings.wakeLock,
          onCheckedChange = { v -> onUpdateSettings { it.copy(wakeLock = v) } },
          testTag = "setting_wake_lock",
          verticalPadding = cardPadV,
        )
        ConnectionToggleCard(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Sync,
          title = "Auto Reconnect",
          subtitle = "Reconnect automatically if the tunnel drops",
          checked = settings.autoReconnect,
          onCheckedChange = { v -> onUpdateSettings { it.copy(autoReconnect = v) } },
          testTag = "setting_auto_reconnect",
          verticalPadding = cardPadV,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ConnectionToggleCard(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Block,
          title = "Kill Switch",
          subtitle = "Block all traffic if the VPN drops",
          checked = settings.killSwitch,
          onCheckedChange = { v -> onUpdateSettings { it.copy(killSwitch = v) } },
          testTag = "setting_kill_switch",
          verticalPadding = cardPadV,
        )
        ConnectionToggleCard(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Lan,
          title = "Bypass LAN",
          subtitle = "Keep local network traffic outside the tunnel",
          checked = settings.bypassLan,
          onCheckedChange = { v -> onUpdateSettings { it.copy(bypassLan = v) } },
          testTag = "setting_bypass_lan",
          verticalPadding = cardPadV,
        )
      }

      Spacer(modifier = Modifier.weight(0.55f).heightIn(min = 8.dp))

      // APPEARANCE section
      SectionHeader(Icons.Filled.Palette, "APPEARANCE")
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(15.dp))
            .clickable { onUpdateSettings { it.copy(darkTheme = !it.darkTheme) } },
          shape = RoundedCornerShape(15.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp, vertical = cardPadV),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                IconBadge(Icons.Filled.DarkMode, circle = true)
                Text("Theme", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = colors.cardElevated,
                border = BorderStroke(1.dp, colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier.padding(2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(21.dp)
                      .clip(CircleShape)
                      .background(if (settings.darkTheme) colors.emerald else Color.Transparent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DarkMode,
                      contentDescription = "Dark",
                      tint = if (settings.darkTheme) Color(0xFF041209) else colors.textMuted,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                  Box(
                    modifier = Modifier
                      .size(21.dp)
                      .clip(CircleShape)
                      .background(if (!settings.darkTheme) colors.emerald else Color.Transparent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LightMode,
                      contentDescription = "Light",
                      tint = if (!settings.darkTheme) Color(0xFF041209) else colors.textMuted,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                }
              }
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Switch between the dark and light palettes",
              color = colors.textMuted,
              fontSize = 10.sp,
              lineHeight = 12.5.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Image,
          title = "Wallpaper Mode",
          subtitle = "Device wallpaper behind a glass UI",
          value = settings.wallpaperMode,
          onClick = { showWallpaperSheet = true },
          testTag = "setting_wallpaper_mode",
          verticalPadding = cardPadV,
        )
      }

      Spacer(modifier = Modifier.weight(0.55f).heightIn(min = 8.dp))

      // ENGINE section
      SectionHeader(Icons.Filled.Memory, "ENGINE")
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Code,
          title = "MTU",
          subtitle = "Lower it if pages stall on mobile data",
          value = settings.mtu.toString(),
          onClick = { activeDialog = EngineDialogType.MTU },
          verticalPadding = cardPadV,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Dns,
          title = "DNS Servers",
          subtitle = "Resolvers used inside the tunnel, in order",
          value = settings.dnsServers,
          onClick = { activeDialog = EngineDialogType.DNS },
          verticalPadding = cardPadV,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Speed,
          title = "Ping Target",
          subtitle = "What the latency probe actually requests",
          value = settings.pingTarget,
          onClick = { activeDialog = EngineDialogType.PING_TARGET },
          verticalPadding = cardPadV,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Security,
          title = "Keepalive",
          subtitle = "Balance battery drain and idle tunnel drops",
          value = settings.keepalive,
          onClick = { activeDialog = EngineDialogType.KEEPALIVE },
          verticalPadding = cardPadV,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.AutoMirrored.Filled.CallSplit,
          title = "Split Tunnel",
          subtitle = "Choose which apps use the tunnel",
          value = if (settings.splitTunnelEnabled) "${settings.splitTunnelPackages.size} bypassed" else "Off",
          onClick = onOpenSplitTunnel,
          verticalPadding = cardPadV,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.AltRoute,
          title = "Direct / Block",
          subtitle = "Send domains around the tunnel or drop them",
          value = settings.directBlockRule,
          onClick = { activeDialog = EngineDialogType.DIRECT_BLOCK },
          verticalPadding = cardPadV,
        )
      }
      Spacer(Modifier.height(rowGap))
      EngineTile(
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.Filled.Memory,
        title = "TLS & Mux",
        subtitle = "Fragment the ClientHello, reuse connections",
        value = settings.tlsMuxMode,
        onClick = { activeDialog = EngineDialogType.TLS_MUX },
        verticalPadding = cardPadV,
      )

      Spacer(modifier = Modifier.weight(0.35f).heightIn(min = 4.dp))
    }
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

  if (showWallpaperSheet) {
    WallpaperModeBottomSheet(
      settings = settings,
      onDismiss = { showWallpaperSheet = false },
      onApply = { mode, uri, dim, blur, cards ->
        onUpdateSettings {
          it.copy(
            wallpaperMode = mode,
            wallpaperUri = uri,
            wallpaperDim = dim,
            wallpaperBlur = blur,
            wallpaperCardOpacity = cards,
          )
        }
        showWallpaperSheet = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WallpaperModeBottomSheet(
  settings: TunnelSettings,
  onDismiss: () -> Unit,
  onApply: (String, String, Float, Float, Float) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var draftMode by remember(settings) { mutableStateOf(settings.wallpaperMode) }
  var draftUri by remember(settings) { mutableStateOf(settings.wallpaperUri) }
  var draftDim by remember(settings) { mutableFloatStateOf(settings.wallpaperDim) }
  var draftBlur by remember(settings) { mutableFloatStateOf(settings.wallpaperBlur) }
  var draftCards by remember(settings) { mutableFloatStateOf(settings.wallpaperCardOpacity) }
  var adminMenuExpanded by remember { mutableStateOf(false) }

  val galleryPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { pickedUri ->
    if (pickedUri != null) {
      scope.launch {
        val savedPath = withContext(Dispatchers.IO) {
          runCatching {
            val dest = File(context.filesDir, "nexora_wallpaper.jpg")
            context.contentResolver.openInputStream(pickedUri)?.use { input ->
              dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
          }.getOrNull()
        }
        if (!savedPath.isNullOrBlank()) {
          draftUri = savedPath
          draftMode = "Gallery"
        }
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.card,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(
            imageVector = Icons.Filled.Image,
            contentDescription = null,
            tint = colors.emerald,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "Wallpaper Mode",
            color = colors.textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.textMuted)
        }
      }

      Spacer(Modifier.height(10.dp))

      // Live preview card
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(164.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardElevated,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          if (draftMode != "Off") {
            WallpaperBackdrop(
              wallpaperMode = draftMode,
              wallpaperUri = draftUri,
              dim = draftDim,
              blur = draftBlur,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Text(
              text = "No wallpaper selected",
              color = colors.textMuted,
              fontSize = 12.sp,
              modifier = Modifier.align(Alignment.Center),
            )
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .align(Alignment.BottomCenter)
              .padding(12.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.card.copy(alpha = draftCards.coerceIn(0.25f, 1f)),
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                  modifier = Modifier.size(32.dp),
                  shape = RoundedCornerShape(8.dp),
                  color = colors.emeraldContainer,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Shield, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                  }
                }
                Text(
                  text = "Sample tunnel card",
                  color = colors.textPrimary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      // Admin | Gallery buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable { adminMenuExpanded = true },
          shape = RoundedCornerShape(14.dp),
          color = colors.cardElevated,
          border = BorderStroke(1.dp, if (draftMode != "Off" && draftMode != "Gallery") colors.emerald else colors.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = "Admin", tint = colors.emerald, modifier = Modifier.size(20.dp))
            Text("Admin", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
          }
        }

        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            .testTag("wallpaper_gallery_button"),
          shape = RoundedCornerShape(14.dp),
          color = colors.cardElevated,
          border = BorderStroke(1.dp, if (draftMode == "Gallery") colors.emerald else colors.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Gallery", tint = colors.emerald, modifier = Modifier.size(20.dp))
            Text("Gallery", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Box {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { adminMenuExpanded = true },
          shape = RoundedCornerShape(12.dp),
          color = colors.cardElevated,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (draftMode == "Off" || draftMode == "Gallery") "Admin wallpapers" else draftMode,
              color = colors.textMuted,
              fontSize = 13.sp,
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
          }
        }
        DropdownMenu(
          expanded = adminMenuExpanded,
          onDismissRequest = { adminMenuExpanded = false },
        ) {
          AdminWallpaperPresets.forEach { preset ->
            DropdownMenuItem(
              text = { Text(preset) },
              onClick = {
                draftMode = preset
                if (preset != "Gallery") draftUri = ""
                adminMenuExpanded = false
              },
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      // Round circular thumb sliders matching Screenshot 10 (no vertical bar handle)
      WallpaperSliderRow(
        icon = Icons.Filled.DarkMode,
        label = "Dim",
        value = draftDim,
        valueRange = 0f..0.9f,
        onValueChange = { draftDim = it },
      )
      WallpaperSliderRow(
        icon = Icons.Filled.BlurOn,
        label = "Blur",
        value = draftBlur,
        valueRange = 0f..1f,
        onValueChange = { draftBlur = it },
      )
      WallpaperSliderRow(
        icon = Icons.Filled.Opacity,
        label = "Cards",
        value = draftCards,
        valueRange = 0.25f..1f,
        onValueChange = { draftCards = it },
      )

      Spacer(Modifier.height(14.dp))

      Button(
        onClick = { onApply(draftMode, draftUri, draftDim, draftBlur, draftCards) },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("wallpaper_apply_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
      ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Applied", fontWeight = FontWeight.Bold, fontSize = 15.sp)
      }
    }
  }
}

@Composable
private fun WallpaperSliderRow(
  icon: ImageVector,
  label: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(34.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(icon, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(16.dp))
    Text(
      text = label,
      color = colors.textMuted,
      fontSize = 12.sp,
      modifier = Modifier.width(42.dp),
    )

    // Custom circular thumb slider (solid emerald round circle, clean thin track)
    Canvas(
      modifier = Modifier
        .weight(1f)
        .height(30.dp)
        .pointerInput(valueRange) {
          detectTapGestures { offset ->
            val thumbPx = 8.5.dp.toPx()
            val usable = (size.width - thumbPx * 2f).coerceAtLeast(1f)
            val f = ((offset.x - thumbPx) / usable).coerceIn(0f, 1f)
            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
          }
        }
        .pointerInput(valueRange) {
          detectHorizontalDragGestures { change, _ ->
            change.consume()
            val thumbPx = 8.5.dp.toPx()
            val usable = (size.width - thumbPx * 2f).coerceAtLeast(1f)
            val f = ((change.position.x - thumbPx) / usable).coerceIn(0f, 1f)
            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
          }
        },
    ) {
      val thumbRadius = 8.5.dp.toPx()
      val trackHeight = 3.5.dp.toPx()
      val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
      val centerY = size.height / 2f
      val thumbX = thumbRadius + usableWidth * fraction

      // Inactive track
      drawRoundRect(
        color = colors.cardBorder,
        topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
        size = Size(usableWidth, trackHeight),
        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
      )

      // Active green track
      drawRoundRect(
        color = colors.emerald,
        topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
        size = Size((thumbX - thumbRadius).coerceAtLeast(0f), trackHeight),
        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
      )

      // Solid round circle thumb
      drawCircle(
        color = colors.emerald,
        radius = thumbRadius,
        center = Offset(thumbX, centerY),
      )
    }

    Text(
      text = "${(value * 100f).roundToInt()}%",
      color = colors.textMuted,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.sp,
      modifier = Modifier.width(36.dp),
    )
  }
}

@Composable
private fun SectionHeader(icon: ImageVector, label: String) {
  val colors = LocalNexoraColors.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(14.dp))
    Text(
      text = label,
      color = colors.textMuted,
      style = MaterialTheme.typography.labelMedium,
      fontSize = 10.5.sp,
      letterSpacing = 1.1.sp,
    )
  }
}

@Composable
private fun IconBadge(
  icon: ImageVector,
  circle: Boolean = false,
) {
  val colors = LocalNexoraColors.current
  val shape = if (circle) CircleShape else RoundedCornerShape(7.dp)
  Surface(
    modifier = Modifier.size(25.dp),
    shape = shape,
    color = colors.emeraldContainer,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(14.dp))
    }
  }
}

@Composable
private fun CompactPillSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = LocalNexoraColors.current
  Box(
    modifier = Modifier
      .width(42.dp)
      .height(24.dp)
      .clip(CircleShape)
      .background(if (checked) colors.emerald else colors.cardElevated)
      .clickable { onCheckedChange(!checked) }
      .padding(3.dp),
    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Box(
      modifier = Modifier
        .size(18.dp)
        .clip(CircleShape)
        .background(if (checked) Color(0xFF041209) else colors.textMuted),
    )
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
  verticalPadding: Dp,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  val cardContainer = if (checked) lerp(colors.card, colors.emeraldContainer, 0.42f) else colors.card
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(15.dp))
      .clickable { onCheckedChange(!checked) }
      .testTag(testTag),
    shape = RoundedCornerShape(15.dp),
    color = cardContainer,
    border = BorderStroke(
      width = if (checked) 1.3.dp else 1.dp,
      color = if (checked) colors.emerald else colors.cardBorder,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = verticalPadding),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          IconBadge(icon, circle = true)
          Text(
            text = title,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(4.dp))
        CompactPillSwitch(checked = checked, onCheckedChange = onCheckedChange)
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        color = colors.textMuted,
        fontSize = 9.8.sp,
        lineHeight = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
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
  verticalPadding: Dp,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(15.dp))
      .clickable(onClick = onClick)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    shape = RoundedCornerShape(15.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = verticalPadding),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          IconBadge(icon, circle = false)
          Text(
            text = title,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textDim, modifier = Modifier.size(16.dp))
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        color = colors.textMuted,
        fontSize = 9.8.sp,
        lineHeight = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(3.dp))
      Text(
        text = value,
        color = colors.textPrimary,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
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
      }
    )
  }

  val presets = when (type) {
    EngineDialogType.PING_TARGET -> listOf("Default", "1.1.1.1", "8.8.8.8", "google.com")
    EngineDialogType.KEEPALIVE -> listOf("Aggressive", "Balanced", "Battery Saver")
    EngineDialogType.DIRECT_BLOCK -> listOf("None", "Bypass CN/BD", "Block Ads DNS")
    EngineDialogType.TLS_MUX -> listOf("Custom", "Standard TLS", "Fragment + Mux")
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
