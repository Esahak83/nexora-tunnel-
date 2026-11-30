package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceSessionInfo
import com.example.data.LogEntry
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun LogsScreen(
  deviceInfo: DeviceSessionInfo,
  logs: List<LogEntry>,
  onRefreshDeviceInfo: () -> Unit,
  onClearLogs: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  var showDeviceCard by remember { mutableStateOf(true) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
      .padding(top = 8.dp, bottom = 8.dp),
  ) {
    // Top bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Logs",
        color = colors.textPrimary,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = { showDeviceCard = !showDeviceCard },
          modifier = Modifier.testTag("toggle_device_info_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PhoneAndroid,
            contentDescription = "Toggle Device Info",
            tint = colors.emerald,
          )
        }
        IconButton(
          onClick = {
            val allText = logs.joinToString("\n") { "[${it.timestamp}] ${it.message}" }
            clipboard.setText(AnnotatedString(allText))
            onShowToast("Logs copied to clipboard")
          },
          modifier = Modifier.testTag("copy_logs_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy Logs",
            tint = colors.emerald,
          )
        }
        IconButton(
          onClick = onClearLogs,
          modifier = Modifier.testTag("clear_logs_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Clear Logs",
            tint = colors.emerald,
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    AnimatedVisibility(visible = showDeviceCard) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                imageVector = Icons.Filled.PhoneAndroid,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "DEVICE & SESSION",
                color = colors.textMuted,
                style = MaterialTheme.typography.labelMedium,
              )
            }
            IconButton(
              onClick = onRefreshDeviceInfo,
              modifier = Modifier.size(28.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Refresh Device Info",
                tint = colors.textMuted,
                modifier = Modifier.size(16.dp),
              )
            }
          }

          HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = colors.cardBorder,
          )

          DeviceRow("App", deviceInfo.appLabel)
          DeviceRow("System", deviceInfo.systemInfo)
          DeviceRow("Local IP", deviceInfo.localIps)
          DeviceRow("Public IP", deviceInfo.publicIp)
          DeviceRow("Location", deviceInfo.location)
          DeviceRow("ISP", deviceInfo.isp)
        }
      }
    }

    // Terminal log box
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      shape = RoundedCornerShape(18.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      if (logs.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text("No logs yet", color = colors.textDim, fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp)
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(logs) { entry ->
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = when {
                  entry.isError -> Icons.Filled.ErrorOutline
                  entry.isHighlight -> Icons.Filled.CheckCircle
                  else -> Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = null,
                tint = when {
                  entry.isError -> colors.crimson
                  entry.isHighlight -> colors.emerald
                  else -> colors.textMuted
                },
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(14.dp),
              )
              Text(
                text = "[${entry.timestamp}] ${entry.message}",
                color = when {
                  entry.isError -> colors.crimson
                  entry.isHighlight -> colors.emerald
                  else -> colors.textPrimary
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DeviceRow(label: String, value: String) {
  val colors = LocalNexoraColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(label, color = colors.textMuted, fontSize = 12.sp)
    Text(
      text = value.ifBlank { "--" },
      color = colors.textPrimary,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      textAlign = TextAlign.End,
      modifier = Modifier.padding(start = 16.dp),
    )
  }
}
