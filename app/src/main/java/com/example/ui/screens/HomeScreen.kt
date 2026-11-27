package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.LatencySparkline
import com.example.ui.components.PowerCoreButton
import com.example.ui.components.ProtocolChip
import com.example.ui.components.formatBytesSpeed
import com.example.ui.components.formatBytesTotal
import com.example.ui.components.formatDuration
import com.example.ui.components.formatExpiryCountdown
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vpn.TunnelRuntimeState

@Composable
fun HomeScreen(
  runtimeState: TunnelRuntimeState,
  activeConfig: TunnelConfig?,
  settings: TunnelSettings,
  speedTestRunning: Boolean,
  onOpenDrawer: () -> Unit,
  onToggleTheme: () -> Unit,
  onPowerClick: () -> Unit,
  onSelectServerClick: () -> Unit,
  onSplitTunnelClick: () -> Unit,
  onSpeedTestClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  val isConnected = runtimeState.status == ConnectionStatus.CONNECTED
  val isConnecting = runtimeState.status == ConnectionStatus.CONNECTING

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp)
      .padding(top = 8.dp, bottom = 104.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top Header Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenDrawer)
            .testTag("open_drawer_button"),
          shape = RoundedCornerShape(14.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.cardBorder),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Menu,
              contentDescription = "Open Menu",
              tint = colors.textPrimary,
            )
          }
        }

        Column {
          Text(
            text = buildAnnotatedString {
              withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                append("NEXORA ")
              }
              withStyle(SpanStyle(color = colors.emerald, fontWeight = FontWeight.Bold)) {
                append("TUNNEL")
              }
            },
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 19.sp,
            letterSpacing = 1.sp,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isConnected -> colors.emerald
                    isConnecting -> colors.amber
                    else -> colors.textDim
                  }
                )
            )
            Text(
              text = when {
                isConnected -> "${stringResource(R.string.status_secured)} • ${activeConfig?.primarySummaryLabel() ?: "TUNNEL"}"
                isConnecting -> "Establishing tunnel..."
                else -> stringResource(R.string.status_not_protected)
              },
              color = if (isConnected) colors.textPrimary else colors.textMuted,
              fontSize = 12.sp,
            )
          }
        }
      }

      Surface(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onToggleTheme)
          .testTag("theme_toggle_button"),
        shape = RoundedCornerShape(14.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (settings.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = "Toggle Theme",
            tint = if (settings.darkTheme) colors.amber else colors.emerald,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(22.dp))

    // Center Power Core
    PowerCoreButton(
      status = runtimeState.status,
      onClick = onPowerClick,
    )

    Spacer(Modifier.height(16.dp))

    Text(
      text = when {
        isConnected -> stringResource(R.string.connected)
        isConnecting -> stringResource(R.string.connecting)
        else -> stringResource(R.string.tap_to_connect)
      },
      color = if (isConnected) colors.emerald else colors.textMuted,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      letterSpacing = 2.6.sp,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = formatDuration(runtimeState.elapsedSeconds),
      color = if (isConnected) colors.textPrimary else colors.textMuted,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 26.sp,
      letterSpacing = 3.sp,
    )
    Spacer(Modifier.height(6.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      CountryFlagBadge(activeConfig?.countryCode ?: "BD")
      Text(
        text = activeConfig?.name ?: "No server selected",
        color = colors.textMuted,
        fontSize = 13.sp,
      )
    }

    Spacer(Modifier.height(20.dp))

    // ACTIVE TUNNEL Card
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onSelectServerClick)
        .testTag("active_tunnel_card"),
      shape = RoundedCornerShape(18.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CountryFlagBadge(activeConfig?.countryCode ?: "BD")
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "ACTIVE TUNNEL",
                color = colors.textMuted,
                style = MaterialTheme.typography.labelMedium,
              )
              if (activeConfig != null) {
                val (expLabel, severity) = formatExpiryCountdown(activeConfig.expiresAtMillis)
                Text(
                  text = "• $expLabel",
                  color = when (severity) {
                    2 -> colors.crimson
                    1 -> colors.amber
                    else -> colors.emerald
                  },
                  fontSize = 11.sp,
                  fontFamily = JetBrainsMonoFontFamily,
                )
              }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = activeConfig?.name ?: "Select Config",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Change Server",
                tint = colors.emerald,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              (activeConfig?.protocolChips() ?: listOf("SLOWDNS", "UDP")).take(3).forEachIndexed { idx, chip ->
                ProtocolChip(text = chip, kind = idx)
              }
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          SignalBars(active = isConnected || (activeConfig?.lastPingMs ?: -1) > 0)
          Spacer(Modifier.height(4.dp))
          val shownPing = runtimeState.latencyMs ?: activeConfig?.lastPingMs?.takeIf { it > 0 }
          Text(
            text = if (shownPing != null && isConnected) "$shownPing ms" else if (shownPing != null) "$shownPing ms" else "-",
            color = if (isConnected) colors.emerald else colors.textMuted,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // Live Speed & Latency Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.ArrowDownward,
              contentDescription = null,
              tint = if (isConnected) colors.emerald else colors.textDim,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = formatBytesSpeed(runtimeState.downloadBps),
              color = colors.textPrimary,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
            )
            Text("Download", color = colors.textMuted, fontSize = 11.sp)
          }

          VerticalDivider(
            modifier = Modifier.height(42.dp),
            color = colors.cardBorder,
          )

          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.ArrowUpward,
              contentDescription = null,
              tint = if (isConnected) colors.emerald else colors.textDim,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = formatBytesSpeed(runtimeState.uploadBps),
              color = colors.textPrimary,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
            )
            Text("Upload", color = colors.textMuted, fontSize = 11.sp)
          }

          VerticalDivider(
            modifier = Modifier.height(42.dp),
            color = colors.cardBorder,
          )

          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = runtimeState.latencyMs?.let { "$it ms" } ?: "-",
              color = colors.textPrimary,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
            )
            Text("Latency", color = colors.textMuted, fontSize = 11.sp)
            if (isConnected) {
              Spacer(Modifier.height(3.dp))
              LatencySparkline(
                samples = runtimeState.latencyHistory,
                modifier = Modifier
                  .width(56.dp)
                  .height(14.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = colors.cardElevated,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(14.dp),
              )
              Text("Session", color = colors.textMuted, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text = "↓ ${formatBytesTotal(runtimeState.totalBytesIn)}",
                color = colors.textPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
              )
              Text(
                text = "↑ ${formatBytesTotal(runtimeState.totalBytesOut)}",
                color = colors.textPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // Quick Action Row: Split Tunnel & Speed Test
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      QuickStatusTile(
        modifier = Modifier.weight(1f),
        icon = Icons.AutoMirrored.Filled.CallSplit,
        title = "SPLIT TUNNEL",
        value = if (settings.splitTunnelEnabled) "${settings.splitTunnelPackages.size} Apps" else "Off",
        onClick = onSplitTunnelClick,
        testTag = "home_split_tunnel_card",
      )
      QuickStatusTile(
        modifier = Modifier.weight(1f),
        icon = Icons.Filled.Speed,
        title = "SPEED TEST",
        value = when {
          speedTestRunning -> "Testing..."
          isConnected -> "Live"
          else -> "Idle"
        },
        onClick = onSpeedTestClick,
        testTag = "home_speed_test_card",
      )
    }
  }
}

@Composable
private fun QuickStatusTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  value: String,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = colors.textMuted,
          modifier = Modifier.size(18.dp),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = colors.textDim,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = title,
        color = colors.textMuted,
        style = MaterialTheme.typography.labelMedium,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
      )
    }
  }
}

@Composable
private fun SignalBars(active: Boolean) {
  val colors = LocalNexoraColors.current
  Canvas(modifier = Modifier.size(width = 20.dp, height = 14.dp)) {
    val barWidth = 3.dp.toPx()
    val gap = 2.dp.toPx()
    for (i in 0 until 4) {
      val h = size.height * (0.35f + i * 0.2f)
      val x = i * (barWidth + gap)
      val barColor = if (active && i < 3) colors.emerald else colors.powerRingTrack
      drawRect(
        color = barColor,
        topLeft = Offset(x, size.height - h),
        size = Size(barWidth, h),
      )
    }
  }
}
