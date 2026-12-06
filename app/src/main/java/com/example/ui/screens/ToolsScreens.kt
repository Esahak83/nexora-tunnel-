package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.TunnelRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vpn.HotspotBridgeState
import com.example.vpn.ShareNetworkInterface
import com.example.vpn.TunnelRuntimeState
import java.io.ByteArrayInputStream
import java.util.Locale
import kotlinx.coroutines.launch
import okhttp3.Request

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HotspotShareScreen(
  runtimeState: TunnelRuntimeState,
  bridgeState: HotspotBridgeState,
  onToggleShare: (Boolean) -> Unit,
  onRefreshInterfaces: () -> Unit,
  onSelectInterface: (ShareNetworkInterface) -> Unit,
  onShowToast: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  var showIpPickerSheet by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    onRefreshInterfaces()
  }

  val isConnected = runtimeState.status == ConnectionStatus.CONNECTED
  val ipLabel = bridgeState.selectedIp.ifBlank { "0.0.0.0" }
  val socksEndpoint = "$ipLabel:${bridgeState.socksSharePort}"
  val httpEndpoint = "$ipLabel:${bridgeState.httpSharePort}"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SubScreenHeader("Hotspot Share", onBack)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Status Banner
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isConnected) colors.emeraldContainer.copy(alpha = 0.72f) else colors.amber.copy(alpha = 0.14f),
        border = BorderStroke(
          1.dp,
          if (isConnected) colors.emerald.copy(alpha = 0.55f) else colors.amber.copy(alpha = 0.6f),
        ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (isConnected) Icons.Filled.Info else Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = if (isConnected) colors.emerald else colors.amber,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isConnected) {
              "Tunnel is up. Turn on your phone hotspot, then set the proxy below on each client."
            } else {
              "Tunnel is offline. Connect the VPN tunnel first, then switch on Hotspot Share."
            },
            color = colors.textPrimary,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
          )
        }
      }

      // Main Hotspot Share Toggle Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, if (bridgeState.running) colors.emerald else colors.cardBorder),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WifiTethering,
              contentDescription = null,
              tint = if (bridgeState.running) colors.emerald else colors.textMuted,
              modifier = Modifier.size(22.dp),
            )
            Column {
              Text(
                text = "Hotspot Share",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              )
              if (bridgeState.running) {
                Text(
                  text = "Proxy bridge listening on LAN",
                  color = colors.emerald,
                  fontSize = 11.sp,
                )
              }
            }
          }
          Switch(
            checked = bridgeState.running,
            onCheckedChange = onToggleShare,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color(0xFF041209),
              checkedTrackColor = colors.emerald,
            ),
            modifier = Modifier.testTag("hotspot_share_switch"),
          )
        }
      }

      // LIVE ACTIVITY
      Text(
        text = "LIVE ACTIVITY",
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
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lan,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Active devices",
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
              )
            }
            Surface(
              shape = CircleShape,
              color = colors.emeraldContainer,
              border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "${bridgeState.activeDevices}",
                color = colors.emerald,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = if (bridgeState.activeConnections == 0) {
              "No clients connected right now • 0 active connections"
            } else {
              "${bridgeState.activeDevices} device(s) connected • ${bridgeState.activeConnections} active connection(s)"
            },
            color = colors.textMuted,
            fontSize = 12.sp,
          )
        }
      }

      // THIS PHONE
      Text(
        text = "THIS PHONE",
        color = colors.textDim,
        style = MaterialTheme.typography.labelMedium,
      )
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .clickable {
            onRefreshInterfaces()
            showIpPickerSheet = true
          }
          .testTag("hotspot_this_phone_card"),
        shape = RoundedCornerShape(16.dp),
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
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = ipLabel,
              color = colors.textPrimary,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 21.sp,
            )
            Text(
              text = "Interface: ${bridgeState.selectedInterface}",
              color = colors.textMuted,
              fontSize = 12.sp,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            IconButton(
              onClick = {
                onRefreshInterfaces()
                onShowToast("Refreshed local network interfaces")
              },
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Refresh interfaces",
                tint = colors.emerald,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = {
                onRefreshInterfaces()
                showIpPickerSheet = true
              },
            ) {
              Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = "Select Share IP",
                tint = colors.emerald,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }

      // PROXY ENDPOINTS
      Text(
        text = "PROXY ENDPOINTS",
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
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "OpenVPN exposes SOCKS5 only; V2Ray and SSH also expose HTTP on ${bridgeState.httpSharePort}",
            color = colors.textMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
          )
          ProxyEndpointRow(
            label = "SOCKS5",
            endpoint = socksEndpoint,
            active = bridgeState.running,
            onCopy = {
              clipboard.setText(AnnotatedString(socksEndpoint))
              onShowToast("Copied SOCKS5 endpoint: $socksEndpoint")
            },
          )
          ProxyEndpointRow(
            label = "HTTP",
            endpoint = httpEndpoint,
            active = bridgeState.running,
            onCopy = {
              clipboard.setText(AnnotatedString(httpEndpoint))
              onShowToast("Copied HTTP endpoint: $httpEndpoint")
            },
          )
        }
      }

      // HOW TO
      Text(
        text = "HOW TO",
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
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          listOf(
            "1" to "Connect the tunnel on this phone.",
            "2" to "Turn on your Wi-Fi hotspot in Android settings.",
            "3" to "Join that hotspot from the other device.",
            "4" to "Set its Wi-Fi proxy to the IP and port above. SOCKS5 carries UDP; HTTP does not.",
          ).forEach { (num, text) ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                modifier = Modifier.size(22.dp),
                shape = CircleShape,
                color = colors.emeraldContainer,
                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.55f)),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = num,
                    color = colors.emerald,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                  )
                }
              }
              Text(
                text = text,
                color = colors.textPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
              )
            }
          }
        }
      }

      Text(
        text = "SSH tunnels carry TCP only — UDP traffic on client devices (for example QUIC or voice calls) may fall back to TCP.",
        color = colors.textMuted,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
      )

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.amber.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.65f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = colors.amber,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Anyone on this hotspot can use your tunnel through the proxy above — there is no password. Share only with devices you trust.",
            color = colors.textPrimary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
          )
        }
      }

      Spacer(Modifier.height(10.dp))
    }
  }

  if (showIpPickerSheet) {
    ModalBottomSheet(
      onDismissRequest = { showIpPickerSheet = false },
      containerColor = colors.card,
      contentColor = colors.textPrimary,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 8.dp)
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Select Share IP",
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
        )
        Text(
          text = "Choose the hotspot, Wi-Fi, USB tether, Ethernet, or modem IP clients should use for the proxy.",
          color = colors.textMuted,
          fontSize = 12.5.sp,
          lineHeight = 17.sp,
        )
        if (bridgeState.availableInterfaces.isEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Text(
              text = "No LAN or hotspot interface detected yet. Turn on Wi-Fi or Hotspot and tap Refresh.",
              color = colors.textMuted,
              fontSize = 12.5.sp,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          bridgeState.availableInterfaces.forEach { entry ->
            val selected = entry.ipAddress == bridgeState.selectedIp
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSelectInterface(entry)
                  showIpPickerSheet = false
                },
              shape = RoundedCornerShape(14.dp),
              color = if (selected) colors.emeraldContainer.copy(alpha = 0.65f) else colors.cardElevated,
              border = BorderStroke(1.dp, if (selected) colors.emerald else colors.cardBorder),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = colors.emeraldContainer,
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  Column {
                    Text(
                      text = entry.ipAddress,
                      color = colors.textPrimary,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.sp,
                    )
                    Text(
                      text = entry.categoryLabel,
                      color = colors.emerald,
                      fontSize = 11.5.sp,
                    )
                  }
                }
                Icon(
                  imageVector = Icons.Filled.KeyboardArrowRight,
                  contentDescription = null,
                  tint = colors.textMuted,
                )
              }
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun ProxyEndpointRow(
  label: String,
  endpoint: String,
  active: Boolean,
  onCopy: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(13.dp),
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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.size(34.dp),
          shape = CircleShape,
          color = if (active) colors.emeraldContainer else colors.card,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Lan,
              contentDescription = null,
              tint = if (active) colors.emerald else colors.textMuted,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Column {
          Text(
            text = label,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
          )
          Text(
            text = endpoint,
            color = colors.textMuted,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
          )
        }
      }
      IconButton(onClick = onCopy) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label endpoint",
          tint = colors.emerald,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InternetSpeedTestDialog(
  socksPort: Int,
  onOpenExternalBrowser: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val speedTestUrl = "https://fast.com/"
  var loadProgress by remember { mutableIntStateOf(15) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val tunnelClient = remember(socksPort) {
    if (socksPort > 0) {
      TunnelRepository.buildTunnelAwareClient(
        socksPort = socksPort,
        connectSec = 10L,
        readSec = 20L,
      )
    } else {
      null
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching {
        webViewRef?.stopLoading()
        webViewRef?.destroy()
      }
      webViewRef = null
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.55f)),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.86f)
          .testTag("speed_test_sheet"),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
      ) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = colors.emeraldContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = colors.emerald,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Column {
                Text(
                  text = "Internet Speed Test",
                  color = colors.textPrimary,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.5.sp,
                )
                Text(
                  text = "measured through your tunnel • fast.com",
                  color = colors.textMuted,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onOpenExternalBrowser(speedTestUrl) }) {
                Icon(
                  imageVector = Icons.Filled.CallMade,
                  contentDescription = "Open in browser",
                  tint = colors.textMuted,
                  modifier = Modifier.size(19.dp),
                )
              }
              IconButton(onClick = { webViewRef?.reload() }) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = "Reload speed test",
                  tint = colors.textMuted,
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(onClick = onDismiss) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Close speed test",
                  tint = colors.textMuted,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          if (loadProgress in 1..99) {
            LinearProgressIndicator(
              progress = { loadProgress / 100f },
              modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp),
              color = colors.emerald,
              trackColor = colors.cardBorder,
              gapSize = 0.dp,
              drawStopIndicator = {},
            )
          } else {
            HorizontalDivider(color = colors.cardBorder)
          }

          AndroidView(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            factory = { ctx ->
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webChromeClient = object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                  }
                }
                webViewClient = object : WebViewClient() {
                  override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): WebResourceResponse? {
                    val client = tunnelClient ?: return null
                    val req = request ?: return null
                    if (!req.method.equals("GET", ignoreCase = true)) return null
                    val scheme = req.url?.scheme?.lowercase(Locale.US) ?: return null
                    if (scheme != "http" && scheme != "https") return null
                    return try {
                      val okBuilder = Request.Builder().url(req.url.toString()).get()
                      req.requestHeaders.forEach { (k, v) ->
                        if (!k.equals("Accept-Encoding", ignoreCase = true)) {
                          okBuilder.header(k, v)
                        }
                      }
                      val resp = client.newCall(okBuilder.build()).execute()
                      val bodyBytes = resp.body?.bytes() ?: ByteArray(0)
                      val contentType = resp.header("Content-Type") ?: "application/octet-stream"
                      val mimeType = contentType.substringBefore(";").trim().ifBlank { "text/html" }
                      val charset = if (contentType.contains("charset=", ignoreCase = true)) {
                        contentType.substringAfter("charset=").substringBefore(";").trim()
                      } else {
                        "UTF-8"
                      }
                      val headers = mutableMapOf<String, String>()
                      resp.headers.names().forEach { name ->
                        if (!name.equals("Content-Encoding", ignoreCase = true) &&
                          !name.equals("Transfer-Encoding", ignoreCase = true)
                        ) {
                          headers[name] = resp.header(name).orEmpty()
                        }
                      }
                      WebResourceResponse(
                        mimeType,
                        charset,
                        resp.code,
                        resp.message.ifBlank { "OK" },
                        headers,
                        ByteArrayInputStream(bodyBytes),
                      )
                    } catch (_: Exception) {
                      null
                    }
                  }
                }
                webViewRef = this
                loadUrl(speedTestUrl)
              }
            },
          )
        }
      }
    }
  }
}

private data class HelpChatEntry(
  val id: Long,
  val text: String,
  val isUser: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpCenterScreen(
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val colors = LocalNexoraColors.current
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()

  val initialMessages = remember {
    listOf(
      HelpChatEntry(
        id = 1L,
        text = "Ask me anything about NEXORA TUNNEL",
        isUser = false,
      ),
      HelpChatEntry(
        id = 2L,
        text = "Ask me about connecting, importing configs, payloads, SNI, split tunnel, route rules, hotspot sharing, DNS, MTU or errors.",
        isUser = false,
      ),
    )
  }

  val messages = remember { mutableStateListOf<HelpChatEntry>().apply { addAll(initialMessages) } }
  var inputText by remember { mutableStateOf("") }

  fun sendQuestion(rawQuestion: String) {
    val q = rawQuestion.trim()
    if (q.isBlank()) return
    val baseId = System.currentTimeMillis()
    messages += HelpChatEntry(id = baseId, text = q, isUser = true)
    messages += HelpChatEntry(id = baseId + 1L, text = resolveHelpAnswer(q), isUser = false)
    inputText = ""
    scope.launch {
      listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
    }
  }

  val quickTopics = remember {
    listOf(
      "How do I connect?",
      "Import a config",
      "Payload & SNI",
      "Split tunnel",
      "Route rules",
      "Share over hotspot",
      "DNS & MTU",
      "It says error",
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      SubScreenHeader("Help Center", onBack, modifier = Modifier.weight(1f))
      IconButton(
        onClick = {
          messages.clear()
          messages.addAll(initialMessages)
        },
        modifier = Modifier.testTag("help_center_reset_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = "Reset chat", tint = colors.emerald)
      }
    }

    LazyColumn(
      state = listState,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(vertical = 8.dp),
    ) {
      items(messages, key = { it.id }) { msg ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
        ) {
          Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
              topStart = 16.dp,
              topEnd = 16.dp,
              bottomStart = if (msg.isUser) 16.dp else 4.dp,
              bottomEnd = if (msg.isUser) 4.dp else 16.dp,
            ),
            color = if (msg.isUser) colors.emerald else colors.card,
            border = if (msg.isUser) null else BorderStroke(1.dp, colors.cardBorder),
          ) {
            Text(
              text = msg.text,
              color = if (msg.isUser) Color(0xFF041209) else colors.textPrimary,
              fontWeight = if (msg.isUser) FontWeight.SemiBold else FontWeight.Normal,
              fontSize = 13.5.sp,
              lineHeight = 19.sp,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            )
          }
        }
      }
    }

    FlowRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      quickTopics.forEach { topic ->
        Surface(
          onClick = { sendQuestion(topic) },
          shape = RoundedCornerShape(50),
          color = colors.emeraldContainer.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
        ) {
          Text(
            text = topic,
            color = colors.emerald,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = inputText,
        onValueChange = { inputText = it },
        placeholder = { Text("Type your question...", fontSize = 13.sp) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("help_center_input"),
      )
      Surface(
        onClick = { sendQuestion(inputText) },
        modifier = Modifier
          .size(48.dp)
          .testTag("help_center_send"),
        shape = RoundedCornerShape(14.dp),
        color = colors.emerald,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Send question",
            tint = Color(0xFF041209),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

private fun resolveHelpAnswer(question: String): String {
  val q = question.lowercase(Locale.US)
  return when {
    q.contains("connect") || q.contains("start") ->
      "Pick a tunnel on the dashboard card or Configs tab, then tap the big power button. 'CONNECTED' only appears after a real round-trip through the local SOCKS5 tunnel, so it is a genuine check."
    q.contains("import") || q.contains("config") || q.contains("file") ->
      "Open the Configs tab and tap '+' or the Reload icon to sync remote servers, or choose Import from File to load .nxt, .json, vless://, vmess://, or nexora:// links."
    q.contains("payload") || q.contains("sni") || q.contains("inject") ->
      "Payload is an HTTP request sent before the real handshake. Leave it blank when using plain TLS/SNI. Only Proxy or Custom Payload modes inject an HTTP CONNECT or Upgrade header."
    q.contains("split") ->
      "Settings → Split Tunnel lets you pick 'Exclude' (apps bypass the VPN) or 'Only these' (only selected apps use the VPN). Tap the top-right icon to include Android system apps."
    q.contains("route") || q.contains("direct") || q.contains("block") ->
      "Settings → Direct / Block lets you add domains, IPs, or CIDRs to route directly outside the tunnel or drop completely."
    q.contains("hotspot") || q.contains("share") || q.contains("proxy") ->
      "Drawer → Hotspot Share. Connect first, enable phone Hotspot, turn on Hotspot Share, then point each client device's Wi-Fi proxy to your phone IP on port 10808 (SOCKS5) or 10809 (HTTP)."
    q.contains("dns") || q.contains("mtu") ->
      "Settings → Engine lets you tune MTU (default 1500, try 1280–1400 on unstable mobile data) and custom DNS resolvers such as 8.8.8.8, 1.1.1.1."
    q.contains("error") || q.contains("fail") || q.contains("slow") ->
      "Check Logs or Drawer → Diagnostics to inspect handshake steps, local ports, and endpoint reachability. If a server expired, tap Reload Configs or renew it."
    q.contains("admin") || q.contains("pin") || q.contains("access") ->
      "Open Drawer → My Access. Your Device ID and Device Key appear at the top, and admins can unlock remote feed, Telegram URL, and popup interval controls under Admin Access (default PIN: 2026)."
    else ->
      "You can ask about connecting, importing configs, payloads & SNI, split tunneling, route rules, hotspot sharing, DNS/MTU, or troubleshooting connection errors."
  }
}

@Composable
fun AboutNexoraDialog(
  onOpenTelegram: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val ownerUrl = "https://t.me/esahak87"

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      shape = RoundedCornerShape(24.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
      tonalElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_nexora_logo),
          contentDescription = "NEXORA TUNNEL Logo",
          modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = "NEXORA TUNNEL",
          color = colors.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        )
        Text(
          text = "v${BuildConfig.VERSION_NAME}",
          color = colors.textMuted,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
          text = "Native Xray / SSH / DNSTT / OpenVPN engine bridge with an encrypted config feed, payload injection and admin controls.",
          color = colors.textMuted,
          fontSize = 12.5.sp,
          lineHeight = 18.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("App owner", color = colors.textMuted, fontSize = 12.5.sp)
          Text(
            text = "@esahak87",
            color = colors.emerald,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable { onOpenTelegram(ownerUrl) }
              .padding(horizontal = 3.dp, vertical = 1.dp),
          )
        }
        Spacer(Modifier.height(4.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Contributing friend", color = colors.textMuted, fontSize = 12.5.sp)
          Text(
            text = "@esahak87",
            color = colors.emerald,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable { onOpenTelegram(ownerUrl) }
              .padding(horizontal = 3.dp, vertical = 1.dp),
          )
        }

        Spacer(Modifier.height(14.dp))
        AboutDetailRow(label = "Developer", value = "ESAHAKツ", highlight = true)
        Spacer(Modifier.height(8.dp))
        AboutDetailRow(
          label = "Contact",
          value = ownerUrl,
          highlight = true,
          onClick = { onOpenTelegram(ownerUrl) },
        )
        Spacer(Modifier.height(8.dp))
        AboutDetailRow(label = "Engines", value = "Xray • SSH • DNSTT • OpenVPN")
        Spacer(Modifier.height(8.dp))
        AboutDetailRow(label = "Package", value = "com.nexora.tunnel")

        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .testTag("about_dialog_close"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.emerald,
            contentColor = Color(0xFF041209),
          ),
        ) {
          Text("Close", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
private fun AboutDetailRow(
  label: String,
  value: String,
  highlight: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  val colors = LocalNexoraColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(12.dp),
    color = colors.cardElevated,
    border = BorderStroke(1.dp, colors.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, color = colors.textMuted, fontSize = 12.5.sp)
      Spacer(Modifier.width(12.dp))
      Text(
        text = value,
        color = if (highlight) colors.emerald else colors.textPrimary,
        fontFamily = if (label == "Package") JetBrainsMonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun VipAccessRequestDialog(
  serverName: String,
  hardwareId: String,
  deviceKey: String,
  sending: Boolean,
  sentSuccess: Boolean,
  errorMessage: String?,
  onSendRequest: (String) -> Unit,
  onRefreshApproval: () -> Unit,
  onOpenTelegramChannel: () -> Unit,
  onOpenAdminTelegram: () -> Unit,
  onShowToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  val clipboard = LocalClipboardManager.current
  var requesterNote by remember { mutableStateOf("") }
  val backdropInteraction = remember { MutableInteractionSource() }
  val cardInteraction = remember { MutableInteractionSource() }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF040805).copy(alpha = 0.56f))
        .clickable(
          interactionSource = backdropInteraction,
          indication = null,
          onClick = onDismiss,
        )
        .padding(horizontal = 20.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 400.dp)
          .clickable(
            interactionSource = cardInteraction,
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(26.dp),
        color = colors.card.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
              modifier = Modifier
                .size(46.dp)
                .align(Alignment.Center),
              shape = CircleShape,
              color = colors.emerald.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Lock,
                  contentDescription = null,
                  tint = colors.emerald,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .size(34.dp)
                .align(Alignment.TopEnd)
                .testTag("vip_dialog_close_x"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close",
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Hardware Locked",
              color = colors.textPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 19.sp,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "$serverName • VIP Server Access",
              color = colors.amber,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Send your Hardware ID to the Admin Bot or contact the owner on Telegram to unlock VIP access.",
              color = colors.textMuted,
              fontSize = 12.sp,
              lineHeight = 17.sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(top = 2.dp),
            )
          }

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Device Key", color = colors.textMuted, fontSize = 10.5.sp)
                  Text(
                    text = deviceKey,
                    color = colors.emerald,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                }
                IconButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(deviceKey))
                    onShowToast("Copied Device Key")
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Filled.ContentCopy, "Copy Device Key", tint = colors.emerald, modifier = Modifier.size(16.dp))
                }
              }
              HorizontalDivider(color = colors.cardBorder)
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Hardware ID", color = colors.textMuted, fontSize = 10.5.sp)
                  Text(
                    text = hardwareId,
                    color = colors.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                  )
                }
                IconButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(hardwareId))
                    onShowToast("Copied Hardware ID")
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Filled.ContentCopy, "Copy Hardware ID", tint = colors.emerald, modifier = Modifier.size(16.dp))
                }
              }
            }
          }

          OutlinedTextField(
            value = requesterNote,
            onValueChange = { requesterNote = it },
            label = { Text("Your Name or Telegram @username (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("vip_requester_note_input"),
          )

          if (sentSuccess) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = colors.emeraldContainer,
              border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.Verified, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
                Text(
                  text = "Request sent to Admin Bot! After admin approves your ID, tap Check Approval.",
                  color = colors.textPrimary,
                  fontSize = 12.sp,
                  lineHeight = 16.sp,
                )
              }
            }
          }

          if (!errorMessage.isNullOrBlank()) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = colors.amber.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.WarningAmber, null, tint = colors.amber, modifier = Modifier.size(17.dp))
                Text(
                  text = errorMessage,
                  color = colors.textPrimary,
                  fontSize = 11.5.sp,
                  lineHeight = 15.5.sp,
                )
              }
            }
          }

          Button(
            onClick = { onSendRequest(requesterNote) },
            enabled = !sending,
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("vip_send_request_button"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.emerald,
              contentColor = Color(0xFF041209),
            ),
          ) {
            if (sending) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color(0xFF041209),
              )
              Spacer(Modifier.width(8.dp))
            }
            Text(
              text = if (sentSuccess) "Resend Request to Bot" else "Send Request to Admin Bot",
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
            )
          }

          OutlinedButton(
            onClick = onRefreshApproval,
            enabled = !sending,
            modifier = Modifier
              .fillMaxWidth()
              .height(42.dp)
              .testTag("vip_check_approval_button"),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.55f)),
          ) {
            Text("Check Approval", color = colors.emerald, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
          }

          Text(
            text = "Contact",
            color = colors.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
          )

          Surface(
            onClick = onOpenAdminTelegram,
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("vip_contact_admin_button"),
            shape = RoundedCornerShape(50),
            color = Color(0xFF202723),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Telegram",
                tint = colors.emerald,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = "DM @esahak87",
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
              )
            }
          }

          Surface(
            onClick = onOpenTelegramChannel,
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("vip_request_channel_button"),
            shape = RoundedCornerShape(50),
            color = Color(0xFF202723),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Telegram Channel",
                tint = colors.emerald,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = "Request to Channel",
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
