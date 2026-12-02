package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TunnelSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun CenteredEngineModal(
  icon: ImageVector,
  title: String,
  description: String,
  onDismiss: () -> Unit,
  onSave: () -> Unit,
  saveTag: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = LocalNexoraColors.current
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(24.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 22.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          modifier = Modifier.size(48.dp),
          shape = CircleShape,
          color = colors.emeraldContainer,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(22.dp))
          }
        }
        Spacer(Modifier.height(14.dp))
        Text(
          text = title,
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = description,
          color = colors.textMuted,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          content = content,
        )

        Spacer(Modifier.height(20.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Cancel", color = colors.textMuted, fontWeight = FontWeight.Medium)
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = onSave,
            modifier = Modifier.testTag(saveTag),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF041209)),
          ) {
            Text("Save", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun ModalToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      color = colors.textPrimary,
      fontSize = 13.5.sp,
      fontWeight = FontWeight.Medium,
      modifier = Modifier.weight(1f),
    )
    CompactPillSwitch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
internal fun MtuEditorModal(
  currentMtu: Int,
  onDismiss: () -> Unit,
  onSave: (Int) -> Unit,
) {
  var bytesInput by remember(currentMtu) { mutableStateOf(currentMtu.toString()) }

  CenteredEngineModal(
    icon = Icons.Filled.Code,
    title = "MTU",
    description = "Valid range 576–1500. 1500 is the default; drop to 1400 or 1280 when packets are fragmented on mobile networks.",
    onDismiss = onDismiss,
    onSave = {
      val parsed = (bytesInput.toIntOrNull() ?: 1500).coerceIn(576, 1500)
      onSave(parsed)
    },
    saveTag = "save_mtu_button",
  ) {
    OutlinedTextField(
      value = bytesInput,
      onValueChange = { bytesInput = it.filter(Char::isDigit).take(4) },
      label = { Text("Bytes") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
internal fun DnsServersEditorModal(
  currentDns: String,
  onDismiss: () -> Unit,
  onSave: (String, Int) -> Unit,
) {
  var resolversInput by remember(currentDns) { mutableStateOf(currentDns) }

  CenteredEngineModal(
    icon = Icons.Filled.Dns,
    title = "DNS Servers",
    description = "Comma-separated, tried in order. Google first is the safe default on local BDIX exits — a Cloudflare-only setup fails to resolve YouTube there.",
    onDismiss = onDismiss,
    onSave = {
      val list = resolversInput.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
      val finalList = list.ifEmpty { listOf("8.8.8.8", "8.8.4.4", "1.1.1.1") }
      onSave(finalList.joinToString(", "), finalList.size)
    },
    saveTag = "save_dns_button",
  ) {
    OutlinedTextField(
      value = resolversInput,
      onValueChange = { resolversInput = it },
      label = { Text("Resolvers") },
      singleLine = false,
      maxLines = 2,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
internal fun PingProbeEditorModal(
  settings: TunnelSettings,
  onDismiss: () -> Unit,
  onSave: (enabled: Boolean, hostOrUrl: String, overHttps: Boolean, writeToLogs: Boolean) -> Unit,
) {
  var enabled by remember(settings) { mutableStateOf(settings.pingProbeEnabled) }
  var hostInput by remember(settings) {
    mutableStateOf(
      if (settings.pingTarget.equals("Default", ignoreCase = true)) "" else settings.pingTarget,
    )
  }
  var overHttps by remember(settings) { mutableStateOf(settings.pingProbeHttps) }
  var writeToLogs by remember(settings) { mutableStateOf(settings.pingWriteToLogs) }

  CenteredEngineModal(
    icon = Icons.Filled.Speed,
    title = "Ping Probe",
    description = "The probe sends a real HTTP request here and times the response. Leave the target empty for the default (connectivitycheck.gstatic.com/generate_204).",
    onDismiss = onDismiss,
    onSave = {
      onSave(
        enabled,
        hostInput.trim().ifBlank { "Default" },
        overHttps,
        writeToLogs,
      )
    },
    saveTag = "save_ping_probe_button",
  ) {
    ModalToggleRow("Enable Ping Probe", enabled) { enabled = it }
    OutlinedTextField(
      value = hostInput,
      onValueChange = { hostInput = it },
      label = { Text("Host or URL") },
      placeholder = { Text("connectivitycheck.gstatic.com/generate_204", fontSize = 12.sp) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    ModalToggleRow("Probe over HTTPS", overHttps) { overHttps = it }
    ModalToggleRow("Write ping to Logs", writeToLogs) { writeToLogs = it }
  }
}

@Composable
internal fun EngineTunablesModal(
  settings: TunnelSettings,
  onDismiss: () -> Unit,
  onSave: (mtu: Int, tlsFrag: Boolean, mux: Boolean, legacyOvpn: Boolean) -> Unit,
) {
  var mtuInput by remember(settings) { mutableStateOf(settings.mtu.toString()) }
  var tlsFrag by remember(settings) { mutableStateOf(settings.tlsFragmentation) }
  var mux by remember(settings) { mutableStateOf(settings.connectionMux) }
  var legacyOvpn by remember(settings) { mutableStateOf(settings.legacyOvpn3) }

  CenteredEngineModal(
    icon = Icons.Filled.Memory,
    title = "Engine Tunables",
    description = "MTU 576–1500 (1500 default). TLS fragmentation splits the ClientHello to slip past inline DPI; mux reuses one connection for many streams.",
    onDismiss = onDismiss,
    onSave = {
      val parsedMtu = (mtuInput.toIntOrNull() ?: 1500).coerceIn(576, 1500)
      onSave(parsedMtu, tlsFrag, mux, legacyOvpn)
    },
    saveTag = "save_engine_tunables_button",
  ) {
    OutlinedTextField(
      value = mtuInput,
      onValueChange = { mtuInput = it.filter(Char::isDigit).take(4) },
      label = { Text("MTU") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth(),
    )
    ModalToggleRow("TLS Fragmentation", tlsFrag) { tlsFrag = it }
    ModalToggleRow("Connection Mux", mux) { mux = it }
    ModalToggleRow("OpenVPN: legacy ovpn3 engine", legacyOvpn) { legacyOvpn = it }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KeepaliveModeBottomSheet(
  currentMode: String,
  onDismiss: () -> Unit,
  onSelect: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val options = remember {
    listOf(
      "Battery Saver" to "Lowest drain, weakest idle protection",
      "Balanced" to "Recommended for most devices",
      "Aggressive" to "Best survival, higher battery use",
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.card,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(22.dp))
          Text(
            text = "Keepalive Mode",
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

      Text(
        text = "Use Aggressive only on phones where the tunnel dies while idle. Battery Saver sends fewer keepalive packets.",
        color = colors.textMuted,
        fontSize = 12.sp,
        lineHeight = 17.sp,
      )

      Spacer(Modifier.height(14.dp))

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (title, subtitle) ->
          val selected = currentMode.equals(title, ignoreCase = true)
          val container = if (selected) lerp(colors.cardElevated, colors.emeraldContainer, 0.45f) else colors.cardElevated
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelect(title) },
            shape = RoundedCornerShape(14.dp),
            color = container,
            border = BorderStroke(if (selected) 1.3.dp else 1.dp, if (selected) colors.emerald else colors.cardBorder),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(20.dp)
                  .clip(CircleShape)
                  .border(2.dp, if (selected) colors.emerald else colors.textMuted, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(colors.emerald),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title,
                  color = colors.textPrimary,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 14.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = subtitle,
                  color = colors.textMuted,
                  fontSize = 11.5.sp,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WallpaperModeBottomSheet(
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
  var showAdminPickerSheet by remember { mutableStateOf(false) }
  var variantMenuExpanded by remember { mutableStateOf(false) }

  val isBoyActive = draftMode == "Boy" || draftMode in BoyWallpaperPresets
  val isGirlActive = draftMode == "Girl" || draftMode in GirlWallpaperPresets
  val isBoyGirlActive = draftMode == "Boy & Girl" || draftMode in BoyGirlWallpaperPresets
  val isNatureActive = draftMode == "Nature" || draftMode in NatureWallpaperPresets
  val isSolarActive = draftMode == "Solar System" || draftMode in SolarSystemWallpaperPresets
  val variantList = when {
    isBoyActive -> BoyWallpaperPresets
    isGirlActive -> GirlWallpaperPresets
    isBoyGirlActive -> BoyGirlWallpaperPresets
    isNatureActive -> NatureWallpaperPresets
    isSolarActive -> SolarSystemWallpaperPresets
    else -> emptyList()
  }

  val hasChanges = draftMode != settings.wallpaperMode ||
    draftUri != settings.wallpaperUri ||
    abs(draftDim - settings.wallpaperDim) > 0.01f ||
    abs(draftBlur - settings.wallpaperBlur) > 0.01f ||
    abs(draftCards - settings.wallpaperCardOpacity) > 0.01f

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
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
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
            Surface(
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
              shape = RoundedCornerShape(50),
              color = Color.Black.copy(alpha = 0.45f),
            ) {
              Text(
                text = draftMode,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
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
            color = colors.card.copy(alpha = draftCards.coerceIn(0.10f, 1f)),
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
            .clickable { showAdminPickerSheet = true }
            .testTag("wallpaper_admin_button"),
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

      // Dropdown bar: opens Boy 1/Boy 2 or Girl 1-4 dropdown when Boy/Girl selected, or Admin bottom list
      Box {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
              if (variantList.isNotEmpty()) {
                variantMenuExpanded = true
              } else {
                showAdminPickerSheet = true
              }
            },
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
              text = when {
                draftMode == "Boy" -> "Boy 1"
                draftMode == "Girl" -> "Girl 1"
                draftMode == "Boy & Girl" -> "Boy & Girl 1"
                draftMode == "Nature" -> "Nature 1"
                draftMode == "Solar System" -> "Solar System 1"
                draftMode == "Off" || draftMode == "Gallery" -> "Admin wallpapers"
                else -> draftMode
              },
              color = if (draftMode == "Off" || draftMode == "Gallery") colors.textMuted else colors.textPrimary,
              fontSize = 13.sp,
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
          }
        }
        DropdownMenu(
          expanded = variantMenuExpanded,
          onDismissRequest = { variantMenuExpanded = false },
        ) {
          variantList.forEach { preset ->
            DropdownMenuItem(
              text = { Text(preset) },
              onClick = {
                draftMode = preset
                draftUri = ""
                variantMenuExpanded = false
              },
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      WallpaperSliderRow(
        icon = Icons.Filled.DarkMode,
        label = "Dim",
        value = draftDim,
        valueRange = 0f..0.95f,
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
        valueRange = 0.10f..1f,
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
        colors = ButtonDefaults.buttonColors(
          containerColor = if (hasChanges) colors.emerald else colors.emeraldContainer,
          contentColor = if (hasChanges) Color(0xFF041209) else colors.emerald,
        ),
      ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (hasChanges) "Apply" else "Applied",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        )
      }
    }
  }

  if (showAdminPickerSheet) {
    AdminWallpaperPickerSheet(
      selectedMode = draftMode,
      onDismiss = { showAdminPickerSheet = false },
      onSelect = { chosen ->
        draftMode = chosen
        if (chosen != "Gallery") draftUri = ""
        showAdminPickerSheet = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminWallpaperPickerSheet(
  selectedMode: String,
  onDismiss: () -> Unit,
  onSelect: (String) -> Unit,
) {
  val colors = LocalNexoraColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var boyExpanded by remember(selectedMode) { mutableStateOf(selectedMode == "Boy" || selectedMode in BoyWallpaperPresets) }
  var girlExpanded by remember(selectedMode) { mutableStateOf(selectedMode == "Girl" || selectedMode in GirlWallpaperPresets) }
  var boyGirlExpanded by remember(selectedMode) { mutableStateOf(selectedMode == "Boy & Girl" || selectedMode in BoyGirlWallpaperPresets) }
  var natureExpanded by remember(selectedMode) { mutableStateOf(selectedMode == "Nature" || selectedMode in NatureWallpaperPresets) }
  var solarExpanded by remember(selectedMode) { mutableStateOf(selectedMode == "Solar System" || selectedMode in SolarSystemWallpaperPresets) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF151715),
    dragHandle = null,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(top = 8.dp, bottom = 14.dp),
    ) {
      // 1. Boy (expandable with downward arrow -> Boy 1..Boy 4)
      AdminCategoryRow(
        title = "Boy",
        selected = selectedMode == "Boy" || selectedMode in BoyWallpaperPresets,
        expanded = boyExpanded,
        showArrow = true,
        onClick = { boyExpanded = !boyExpanded },
      )
      AnimatedVisibility(visible = boyExpanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          BoyWallpaperPresets.forEach { preset ->
            val drawableRes = when (preset) {
              "Boy 1" -> com.example.R.drawable.img_wp_boy_1
              "Boy 2" -> com.example.R.drawable.img_wp_boy_2
              "Boy 3" -> com.example.R.drawable.img_wp_boy_3
              else -> com.example.R.drawable.img_wp_boy_4
            }
            AdminSubPresetRow(
              title = preset,
              drawableRes = drawableRes,
              selected = selectedMode == preset || (selectedMode == "Boy" && preset == "Boy 1"),
              onClick = { onSelect(preset) },
            )
          }
        }
      }

      // 2. Girl (expandable with downward arrow -> Girl 1..Girl 4)
      AdminCategoryRow(
        title = "Girl",
        selected = selectedMode == "Girl" || selectedMode in GirlWallpaperPresets,
        expanded = girlExpanded,
        showArrow = true,
        onClick = { girlExpanded = !girlExpanded },
      )
      AnimatedVisibility(visible = girlExpanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          GirlWallpaperPresets.forEach { preset ->
            val drawableRes = when (preset) {
              "Girl 1" -> com.example.R.drawable.img_wp_girl_1
              "Girl 2" -> com.example.R.drawable.img_wp_girl_2
              "Girl 3" -> com.example.R.drawable.img_wp_girl_3
              else -> com.example.R.drawable.img_wp_girl_4
            }
            AdminSubPresetRow(
              title = preset,
              drawableRes = drawableRes,
              selected = selectedMode == preset || (selectedMode == "Girl" && preset == "Girl 1"),
              onClick = { onSelect(preset) },
            )
          }
        }
      }

      // 3. Boy & Girl (expandable with downward arrow -> Boy & Girl 1..Boy & Girl 3)
      AdminCategoryRow(
        title = "Boy & Girl",
        selected = selectedMode == "Boy & Girl" || selectedMode in BoyGirlWallpaperPresets,
        expanded = boyGirlExpanded,
        showArrow = true,
        onClick = { boyGirlExpanded = !boyGirlExpanded },
      )
      AnimatedVisibility(visible = boyGirlExpanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          BoyGirlWallpaperPresets.forEach { preset ->
            val drawableRes = when (preset) {
              "Boy & Girl 1" -> com.example.R.drawable.img_wp_boy_girl
              "Boy & Girl 2" -> com.example.R.drawable.img_wp_boy_girl_2
              else -> com.example.R.drawable.img_wp_boy_girl_3
            }
            AdminSubPresetRow(
              title = preset,
              drawableRes = drawableRes,
              selected = selectedMode == preset || (selectedMode == "Boy & Girl" && preset == "Boy & Girl 1"),
              onClick = { onSelect(preset) },
            )
          }
        }
      }

      // 4. Nature (separate dark nature section below Boy & Girl)
      AdminCategoryRow(
        title = "Nature",
        selected = selectedMode == "Nature" || selectedMode in NatureWallpaperPresets,
        expanded = natureExpanded,
        showArrow = true,
        onClick = { natureExpanded = !natureExpanded },
      )
      AnimatedVisibility(visible = natureExpanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          NatureWallpaperPresets.forEach { preset ->
            val drawableRes = when (preset) {
              "Nature 1" -> com.example.R.drawable.img_wp_nature_1
              else -> com.example.R.drawable.img_wp_nature_2
            }
            AdminSubPresetRow(
              title = preset,
              drawableRes = drawableRes,
              selected = selectedMode == preset || (selectedMode == "Nature" && preset == "Nature 1"),
              onClick = { onSelect(preset) },
            )
          }
        }
      }

      // 5. Solar System (dark theme space & planets section below Nature)
      AdminCategoryRow(
        title = "Solar System",
        selected = selectedMode == "Solar System" || selectedMode in SolarSystemWallpaperPresets,
        expanded = solarExpanded,
        showArrow = true,
        onClick = { solarExpanded = !solarExpanded },
      )
      AnimatedVisibility(visible = solarExpanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          SolarSystemWallpaperPresets.forEach { preset ->
            val drawableRes = when (preset) {
              "Solar System 1" -> com.example.R.drawable.img_wp_solar_1
              else -> com.example.R.drawable.img_wp_solar_2
            }
            AdminSubPresetRow(
              title = preset,
              drawableRes = drawableRes,
              selected = selectedMode == preset || (selectedMode == "Solar System" && preset == "Solar System 1"),
              onClick = { onSelect(preset) },
            )
          }
        }
      }

      // Off option
      AdminCategoryRow(
        title = "Off",
        selected = selectedMode == "Off",
        expanded = false,
        showArrow = false,
        onClick = { onSelect("Off") },
      )
    }
  }
}

@Composable
private fun AdminCategoryRow(
  title: String,
  selected: Boolean,
  expanded: Boolean,
  showArrow: Boolean,
  onClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val bg = if (selected) Color(0xFF282B28) else Color.Transparent
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(bg)
      .clickable(onClick = onClick)
      .padding(horizontal = 22.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      color = Color.White,
      fontSize = 15.5.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
    )
    if (showArrow) {
      Icon(
        imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
        tint = if (selected) colors.emerald else Color(0xFFB5BCB7),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun AdminSubPresetRow(
  title: String,
  drawableRes: Int,
  selected: Boolean,
  indented: Boolean = true,
  onClick: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val bg = if (selected) Color(0xFF282B28) else if (indented) Color(0xFF1B1E1B) else Color.Transparent
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(bg)
      .clickable(onClick = onClick)
      .padding(
        start = if (indented) 34.dp else 22.dp,
        end = 22.dp,
        top = 11.dp,
        bottom = 11.dp,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = drawableRes),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(8.dp))
          .border(
            width = if (selected) 1.5.dp else 0.7.dp,
            color = if (selected) colors.emerald else Color(0xFF343834),
            shape = RoundedCornerShape(8.dp),
          ),
      )
      Text(
        text = title,
        color = if (selected) colors.emerald else Color.White,
        fontSize = 14.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      )
    }
    if (selected) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = "Selected",
        tint = colors.emerald,
        modifier = Modifier.size(18.dp),
      )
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

      drawRoundRect(
        color = colors.cardBorder,
        topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
        size = Size(usableWidth, trackHeight),
        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
      )

      drawRoundRect(
        color = colors.emerald,
        topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
        size = Size((thumbX - thumbRadius).coerceAtLeast(0f), trackHeight),
        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
      )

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
