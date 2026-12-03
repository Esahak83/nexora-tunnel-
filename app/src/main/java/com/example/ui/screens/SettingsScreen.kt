package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TunnelSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import java.io.File

internal enum class SettingsModalType {
  MTU,
  DNS,
  PING_PROBE,
  KEEPALIVE,
  ENGINE_TUNABLES,
}

val BoyWallpaperPresets = listOf("Boy 1", "Boy 2", "Boy 3", "Boy 4")
val GirlWallpaperPresets = listOf("Girl 1", "Girl 2", "Girl 3", "Girl 4")
val BoyGirlWallpaperPresets = listOf("Boy & Girl 1", "Boy & Girl 2", "Boy & Girl 3")
val NatureWallpaperPresets = listOf("Nature 1", "Nature 2")
val SolarSystemWallpaperPresets = listOf("Solar System 1", "Solar System 2")
val AdminWallpaperPresets =
  BoyWallpaperPresets + GirlWallpaperPresets + BoyGirlWallpaperPresets + NatureWallpaperPresets + SolarSystemWallpaperPresets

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
    val presetDrawable = when (wallpaperMode) {
      "Boy", "Boy 1" -> R.drawable.img_wp_boy_1
      "Boy 2" -> R.drawable.img_wp_boy_2
      "Boy 3" -> R.drawable.img_wp_boy_3
      "Boy 4" -> R.drawable.img_wp_boy_4
      "Girl", "Girl 1" -> R.drawable.img_wp_girl_1
      "Girl 2" -> R.drawable.img_wp_girl_2
      "Girl 3" -> R.drawable.img_wp_girl_3
      "Girl 4" -> R.drawable.img_wp_girl_4
      "Boy & Girl", "Boy & Girl 1" -> R.drawable.img_wp_boy_girl
      "Boy & Girl 2" -> R.drawable.img_wp_boy_girl_2
      "Boy & Girl 3" -> R.drawable.img_wp_boy_girl_3
      "Nature", "Nature 1" -> R.drawable.img_wp_nature_1
      "Nature 2" -> R.drawable.img_wp_nature_2
      "Solar System", "Solar System 1" -> R.drawable.img_wp_solar_1
      "Solar System 2" -> R.drawable.img_wp_solar_2
      else -> null
    }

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
    } else if (presetDrawable != null) {
      Image(
        painter = painterResource(id = presetDrawable),
        contentDescription = "$wallpaperMode Wallpaper",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .then(blurModifier),
      )
    } else if (wallpaperMode != "Off") {
      ProceduralWallpaperArtwork(
        mode = wallpaperMode,
        modifier = Modifier
          .fillMaxSize()
          .then(blurModifier),
      )
    }

    if (wallpaperMode != "Off") {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.95f))),
      )
    }
  }
}

@Composable
private fun ProceduralWallpaperArtwork(
  mode: String,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    when (mode) {
      "A Boy In The Night" -> {
        drawRect(
          brush = Brush.verticalGradient(
            listOf(Color(0xFF040814), Color(0xFF0B1C2E), Color(0xFF062C22), Color(0xFF03070A)),
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF3EF2B6).copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.72f, size.height * 0.22f),
            radius = size.minDimension * 0.52f,
          ),
        )
        drawCircle(
          color = Color(0xFFD6FFF0).copy(alpha = 0.85f),
          radius = size.minDimension * 0.08f,
          center = Offset(size.width * 0.72f, size.height * 0.22f),
        )
        val hill = Path().apply {
          moveTo(0f, size.height * 0.78f)
          quadraticTo(size.width * 0.28f, size.height * 0.64f, size.width * 0.56f, size.height * 0.76f)
          quadraticTo(size.width * 0.82f, size.height * 0.84f, size.width, size.height * 0.70f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(hill, Color(0xFF03080E))
        // Minimal silhouette standing on hill
        drawCircle(Color(0xFF020408), radius = size.minDimension * 0.025f, center = Offset(size.width * 0.34f, size.height * 0.61f))
        drawLine(
          color = Color(0xFF020408),
          start = Offset(size.width * 0.34f, size.height * 0.63f),
          end = Offset(size.width * 0.34f, size.height * 0.73f),
          strokeWidth = size.minDimension * 0.036f,
        )
      }
      "Animated Nature" -> {
        drawRect(
          brush = Brush.linearGradient(
            listOf(Color(0xFF031812), Color(0xFF0A4730), Color(0xFF0A2438), Color(0xFF020B07)),
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00F076).copy(alpha = 0.34f), Color.Transparent),
            center = Offset(size.width * 0.3f, size.height * 0.28f),
            radius = size.maxDimension * 0.55f,
          ),
        )
        val ridge1 = Path().apply {
          moveTo(0f, size.height * 0.62f)
          quadraticTo(size.width * 0.45f, size.height * 0.52f, size.width, size.height * 0.66f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(ridge1, Color(0xFF052218))
        val ridge2 = Path().apply {
          moveTo(0f, size.height * 0.76f)
          quadraticTo(size.width * 0.55f, size.height * 0.68f, size.width, size.height * 0.80f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(ridge2, Color(0xFF02100B))
      }
      "Dusk" -> {
        drawRect(
          brush = Brush.verticalGradient(
            listOf(Color(0xFF150B24), Color(0xFF3E1C4A), Color(0xFFB44C4A), Color(0xFF140D1B)),
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFB26B).copy(alpha = 0.65f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.56f),
            radius = size.minDimension * 0.45f,
          ),
        )
        val mountain = Path().apply {
          moveTo(0f, size.height * 0.72f)
          lineTo(size.width * 0.25f, size.height * 0.58f)
          lineTo(size.width * 0.52f, size.height * 0.69f)
          lineTo(size.width * 0.80f, size.height * 0.55f)
          lineTo(size.width, size.height * 0.68f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(mountain, Color(0xFF0E0816))
      }
      else -> {
        drawRect(
          brush = Brush.linearGradient(listOf(Color(0xFF041C10), Color(0xFF083E24), Color(0xFF020B06))),
        )
      }
    }
  }
}

@Composable
fun SettingsScreen(
  settings: TunnelSettings,
  onUpdateSettings: ((TunnelSettings) -> TunnelSettings) -> Unit,
  onOpenSplitTunnel: () -> Unit,
  onOpenRouteRules: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  var activeModal by remember { mutableStateOf<SettingsModalType?>(null) }
  var showWallpaperSheet by remember { mutableStateOf(false) }

  val splitSummary = when (settings.splitTunnelMode) {
    "Exclude" -> "Exclude (${settings.splitTunnelPackages.size})"
    "Only these" -> "Only these (${settings.splitTunnelPackages.size})"
    else -> "Off"
  }
  val routeSummary = if (settings.routeRules.isEmpty()) {
    "None"
  } else {
    "${settings.routeRules.size} rule${if (settings.routeRules.size == 1) "" else "s"}"
  }
  val pingSummary = when {
    !settings.pingProbeEnabled -> "Disabled"
    settings.pingTarget.isBlank() || settings.pingTarget.equals("Default", ignoreCase = true) -> "Default"
    else -> settings.pingTarget
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val fontScale = LocalDensity.current.fontScale
    val fitSinglePage = maxHeight >= 630.dp && fontScale <= 1.15f
    val compactSinglePage = fitSinglePage && maxHeight < 680.dp
    val heightT = ((maxHeight - 630.dp) / 110.dp).coerceIn(0f, 1f)
    val cardPadV = if (fitSinglePage) {
      (6.5f + heightT * 6.5f).dp
    } else {
      11.dp
    }
    val rowGap = if (fitSinglePage) (6f + heightT * 3f).dp else 8.dp
    val sectionGap = if (fitSinglePage) (7f + heightT * 4f).dp else 9.dp
    val headerGap = if (fitSinglePage) (5f + heightT * 2f).dp else 6.dp
    val colGap = 10.dp
    val subtitleSize = if (compactSinglePage) 9.8.sp else 10.5.sp
    val subtitleLineHeight = if (compactSinglePage) 11.5.sp else 13.sp

    val scrollModifier = if (fitSinglePage) {
      Modifier.fillMaxSize()
    } else {
      Modifier
        .fillMaxWidth()
        .heightIn(min = maxHeight)
        .verticalScroll(rememberScrollState())
    }

    Column(
      modifier = scrollModifier
        .padding(horizontal = 16.dp)
        .padding(top = if (fitSinglePage && maxHeight < 680.dp) 6.dp else 8.dp, bottom = 8.dp),
    ) {
      fun Modifier.rowSizing(weight: Float, fallbackMinHeight: Dp): Modifier = if (fitSinglePage) {
        this.weight(weight)
      } else {
        this
          .heightIn(min = fallbackMinHeight)
          .height(IntrinsicSize.Max)
      }

      Text(
        text = "Settings",
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
      )

      Spacer(Modifier.height(sectionGap))

      // CONNECTION section (2x2 uniform cards)
      SectionHeader(Icons.Filled.Link, "CONNECTION")
      Spacer(Modifier.height(headerGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 0.88f, fallbackMinHeight = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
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
          compact = compactSinglePage,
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
          compact = compactSinglePage,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 0.88f, fallbackMinHeight = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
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
          compact = compactSinglePage,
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
          compact = compactSinglePage,
        )
      }

      Spacer(Modifier.height(sectionGap))

      // APPEARANCE section (1x2)
      SectionHeader(Icons.Filled.Palette, "APPEARANCE")
      Spacer(Modifier.height(headerGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 0.85f, fallbackMinHeight = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onUpdateSettings { it.copy(darkTheme = !it.darkTheme) } },
          shape = RoundedCornerShape(16.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 13.dp, vertical = cardPadV),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconBadge(Icons.Filled.DarkMode, circle = true, compact = compactSinglePage)
                Text("Theme", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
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
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(if (settings.darkTheme) colors.emerald else Color.Transparent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DarkMode,
                      contentDescription = "Dark",
                      tint = if (settings.darkTheme) Color(0xFF041209) else colors.textMuted,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(if (!settings.darkTheme) colors.emerald else Color.Transparent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LightMode,
                      contentDescription = "Light",
                      tint = if (!settings.darkTheme) Color(0xFF041209) else colors.textMuted,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                }
              }
            }
            Spacer(Modifier.height(3.dp))
            Text(
              text = "Switch between the dark and light palettes",
              color = colors.textMuted,
              fontSize = subtitleSize,
              lineHeight = subtitleLineHeight,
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
          compact = compactSinglePage,
        )
      }

      Spacer(Modifier.height(sectionGap))

      // ENGINE section
      SectionHeader(Icons.Filled.Memory, "ENGINE")
      Spacer(Modifier.height(headerGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 1.14f, fallbackMinHeight = 92.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Code,
          title = "MTU",
          subtitle = "Lower it if pages stall on mobile data",
          value = settings.mtu.toString(),
          onClick = { activeModal = SettingsModalType.MTU },
          testTag = "setting_mtu",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Dns,
          title = "DNS Servers",
          subtitle = "Resolvers used inside the tunnel, in order",
          value = settings.dnsServers,
          onClick = { activeModal = SettingsModalType.DNS },
          testTag = "setting_dns_servers",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 1.14f, fallbackMinHeight = 92.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Speed,
          title = "Ping Target",
          subtitle = "What the latency probe actually requests",
          value = pingSummary,
          onClick = { activeModal = SettingsModalType.PING_PROBE },
          testTag = "setting_ping_target",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.Security,
          title = "Keepalive",
          subtitle = "Balance battery drain and idle tunnel drops",
          value = settings.keepalive,
          onClick = { activeModal = SettingsModalType.KEEPALIVE },
          testTag = "setting_keepalive",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
      }
      Spacer(Modifier.height(rowGap))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 1.14f, fallbackMinHeight = 92.dp),
        horizontalArrangement = Arrangement.spacedBy(colGap),
      ) {
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.AutoMirrored.Filled.CallSplit,
          title = "Split Tunnel",
          subtitle = "Choose which apps use the tunnel",
          value = splitSummary,
          onClick = onOpenSplitTunnel,
          testTag = "setting_split_tunnel",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
        EngineTile(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          icon = Icons.Filled.AltRoute,
          title = "Direct / Block",
          subtitle = "Send domains around the tunnel or drop them",
          value = routeSummary,
          onClick = onOpenRouteRules,
          testTag = "setting_direct_block",
          verticalPadding = cardPadV,
          compact = compactSinglePage,
        )
      }
      Spacer(Modifier.height(rowGap))
      EngineTile(
        modifier = Modifier
          .fillMaxWidth()
          .rowSizing(weight = 0.97f, fallbackMinHeight = 84.dp),
        icon = Icons.Filled.Memory,
        title = "TLS & Mux",
        subtitle = "Fragment the ClientHello, reuse connections",
        value = settings.tlsMuxMode,
        onClick = { activeModal = SettingsModalType.ENGINE_TUNABLES },
        testTag = "setting_tls_mux",
        verticalPadding = cardPadV,
        compact = compactSinglePage,
      )
    }
  }

  when (activeModal) {
    SettingsModalType.MTU -> MtuEditorModal(
      currentMtu = settings.mtu,
      onDismiss = { activeModal = null },
      onSave = { nextMtu ->
        onUpdateSettings { it.copy(mtu = nextMtu) }
        activeModal = null
        onShowToast("MTU updated")
      },
    )

    SettingsModalType.DNS -> DnsServersEditorModal(
      currentDns = settings.dnsServers,
      onDismiss = { activeModal = null },
      onSave = { nextDns, count ->
        onUpdateSettings { it.copy(dnsServers = nextDns) }
        activeModal = null
        onShowToast("DNS updated — $count resolver${if (count == 1) "" else "s"}")
      },
    )

    SettingsModalType.PING_PROBE -> PingProbeEditorModal(
      settings = settings,
      onDismiss = { activeModal = null },
      onSave = { enabled, hostOrUrl, overHttps, writeToLogs ->
        onUpdateSettings {
          it.copy(
            pingProbeEnabled = enabled,
            pingTarget = hostOrUrl,
            pingProbeHttps = overHttps,
            pingWriteToLogs = writeToLogs,
          )
        }
        activeModal = null
        onShowToast("Ping probe updated")
      },
    )

    SettingsModalType.KEEPALIVE -> KeepaliveModeBottomSheet(
      currentMode = settings.keepalive,
      onDismiss = { activeModal = null },
      onSelect = { selected ->
        onUpdateSettings { it.copy(keepalive = selected) }
        activeModal = null
      },
    )

    SettingsModalType.ENGINE_TUNABLES -> EngineTunablesModal(
      settings = settings,
      onDismiss = { activeModal = null },
      onSave = { mtu, tlsFrag, mux, legacyOvpn ->
        val modeLabel = when {
          legacyOvpn -> "Custom"
          tlsFrag && mux -> "Fragment + Mux"
          tlsFrag -> "TLS Fragment"
          mux -> "Mux Only"
          else -> "Standard TLS"
        }
        onUpdateSettings {
          it.copy(
            mtu = mtu,
            tlsFragmentation = tlsFrag,
            connectionMux = mux,
            legacyOvpn3 = legacyOvpn,
            tlsMuxMode = modeLabel,
          )
        }
        activeModal = null
        onShowToast("Engine updated")
      },
    )

    null -> Unit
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
  compact: Boolean = false,
) {
  val colors = LocalNexoraColors.current
  val shape = if (circle) CircleShape else RoundedCornerShape(8.dp)
  Surface(
    modifier = Modifier.size(if (compact) 24.dp else 27.dp),
    shape = shape,
    color = colors.emeraldContainer,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, null, tint = colors.emerald, modifier = Modifier.size(if (compact) 14.dp else 15.dp))
    }
  }
}

@Composable
internal fun CompactPillSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Box(
    modifier = modifier
      .width(44.dp)
      .height(25.dp)
      .clip(CircleShape)
      .background(if (checked) colors.emerald else colors.cardElevated)
      .clickable { onCheckedChange(!checked) }
      .padding(3.dp),
    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Box(
      modifier = Modifier
        .size(19.dp)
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
  compact: Boolean = false,
) {
  val colors = LocalNexoraColors.current
  val cardContainer = if (checked) lerp(colors.card, colors.emeraldContainer, 0.42f) else colors.card
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable { onCheckedChange(!checked) }
      .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = cardContainer,
    border = BorderStroke(
      width = if (checked) 1.3.dp else 1.dp,
      color = if (checked) colors.emerald else colors.cardBorder,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 13.dp, vertical = verticalPadding),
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
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconBadge(icon, circle = true, compact = compact)
          Text(
            text = title,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compact) 12.5.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(4.dp))
        CompactPillSwitch(checked = checked, onCheckedChange = onCheckedChange)
      }
      Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
      Text(
        text = subtitle,
        color = colors.textMuted,
        fontSize = if (compact) 9.8.sp else 10.5.sp,
        lineHeight = if (compact) 11.5.sp else 13.sp,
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
  compact: Boolean = false,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    shape = RoundedCornerShape(16.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 13.dp, vertical = verticalPadding),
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
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconBadge(icon, circle = false, compact = compact)
          Text(
            text = title,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compact) 12.5.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textDim, modifier = Modifier.size(17.dp))
      }
      Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
      Text(
        text = subtitle,
        color = colors.textMuted,
        fontSize = if (compact) 9.8.sp else 10.5.sp,
        lineHeight = if (compact) 11.5.sp else 13.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
      Text(
        text = value,
        color = colors.textPrimary,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = if (compact) 11.sp else 11.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
