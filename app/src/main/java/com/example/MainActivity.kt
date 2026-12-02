package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ConfigSerializer
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.TunnelViewModel
import com.example.ui.components.FetchingConfigsDialog
import com.example.ui.components.FloatingPillBottomNav
import com.example.ui.components.SplashProtectionScreen
import com.example.ui.components.TelegramAnnouncementDialog
import com.example.ui.screens.AddConfigScreen
import com.example.ui.screens.ConfigsScreen
import com.example.ui.screens.DeveloperInfoScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoToolDialog
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.MyAccessScreen
import com.example.ui.screens.NexoraDrawerContent
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpeedTestDialog
import com.example.ui.screens.SplitTunnelScreen
import com.example.ui.screens.WallpaperBackdrop
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.NexoraTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      NexoraRootApp()
    }
  }
}

@Composable
private fun NexoraRootApp(
  viewModel: TunnelViewModel = viewModel(),
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val configs by viewModel.configs.collectAsStateWithLifecycle()
  val history by viewModel.history.collectAsStateWithLifecycle()
  val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
  val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
  val showAnnouncement by viewModel.showAnnouncement.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
  val editingConfig by viewModel.editingConfig.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val sortByLatency by viewModel.sortByLatency.collectAsStateWithLifecycle()
  val fetchingState by viewModel.fetchingState.collectAsStateWithLifecycle()
  val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()
  val speedTestRunning by viewModel.speedTestRunning.collectAsStateWithLifecycle()
  val speedTestResult by viewModel.speedTestResult.collectAsStateWithLifecycle()
  val diagnosticRunning by viewModel.diagnosticRunning.collectAsStateWithLifecycle()
  val diagnosticResult by viewModel.diagnosticResult.collectAsStateWithLifecycle()
  val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
  val promptReconnect by viewModel.promptReconnectAfterReload.collectAsStateWithLifecycle()
  val updateAvailablePendingReconnect by viewModel.updateAvailablePendingReconnect.collectAsStateWithLifecycle()
  val pendingAutoConnect by viewModel.pendingAutoConnect.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val snackbarHostState = remember { SnackbarHostState() }

  var showSpeedTestDialog by remember { mutableStateOf(false) }
  var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }

  // Sync status bar icon contrast with active dark/light theme
  val view = LocalView.current
  SideEffect {
    val window = (view.context as? Activity)?.window ?: return@SideEffect
    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !settings.darkTheme
  }

  LaunchedEffect(toastMessage) {
    val msg = toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeToast()
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onAppForegroundResume()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // VPN system consent launcher
  val vpnPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      viewModel.launchVpnService()
    } else {
      viewModel.showToast("VPN permission denied")
    }
  }

  // Notification permission launcher (Android 13+)
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { _ ->
    viewModel.connectIfDisconnected { prepareIntent ->
      runCatching { vpnPermissionLauncher.launch(prepareIntent) }
        .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
    }
  }

  val startConnectFlow: () -> Unit = {
    if (
      runtimeState.status == com.example.data.ConnectionStatus.DISCONNECTED &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      runCatching {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }.onFailure {
        viewModel.startOrStopVpn { prepareIntent ->
          runCatching { vpnPermissionLauncher.launch(prepareIntent) }
            .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
        }
      }
    } else {
      viewModel.startOrStopVpn { prepareIntent ->
        runCatching { vpnPermissionLauncher.launch(prepareIntent) }
          .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
      }
    }
  }

  val startAutoConnectFlow: () -> Unit = {
    if (runtimeState.status == com.example.data.ConnectionStatus.DISCONNECTED) {
      if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
      ) {
        runCatching {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.onFailure {
          viewModel.connectIfDisconnected { prepareIntent ->
            runCatching { vpnPermissionLauncher.launch(prepareIntent) }
              .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
          }
        }
      } else {
        viewModel.connectIfDisconnected { prepareIntent ->
          runCatching { vpnPermissionLauncher.launch(prepareIntent) }
            .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
        }
      }
    }
  }

  LaunchedEffect(pendingAutoConnect, showSplash) {
    if (pendingAutoConnect && !showSplash) {
      viewModel.consumeAutoConnectTrigger()
      startAutoConnectFlow()
    }
  }

  // SAF Document Picker (.nxt, .json, .ovpn, .txt)
  val openConfigDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val text = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        if (text.isBlank()) {
          viewModel.showToast("Selected file is empty")
        } else {
          viewModel.importRawConfig(text)
        }
      }
    }
  }

  // SAF Export Bundle (.nxt)
  val exportConfigDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val json = viewModel.exportFeedJson()
        val ok = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
          }.isSuccess
        }
        viewModel.showToast(if (ok) "Exported configs bundle" else "Failed to export file")
      }
    }
  }

  val launchSystemSettings: (String, String?) -> Unit = { primaryAction, fallbackAction ->
    val launched = runCatching {
      context.startActivity(Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
    if (!launched && fallbackAction != null) {
      val fallbackOk = runCatching {
        context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }.isSuccess
      if (!fallbackOk) {
        viewModel.showToast("This setting is not supported by your device")
      }
    } else if (!launched) {
      viewModel.showToast("Unable to open device settings")
    }
  }

  val activeConfig = remember(configs, settings.selectedConfigId) {
    configs.firstOrNull { it.id == settings.selectedConfigId } ?: configs.firstOrNull()
  }

  val wallpaperActive = settings.wallpaperMode != "Off"

  NexoraTheme(
    darkTheme = settings.darkTheme,
    wallpaperActive = wallpaperActive,
    cardOpacity = settings.wallpaperCardOpacity,
  ) {
    val colors = LocalNexoraColors.current

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(if (settings.darkTheme) Color(0xFF070B08) else Color(0xFFF2F6F3)),
    ) {
      if (wallpaperActive) {
        WallpaperBackdrop(
          wallpaperMode = settings.wallpaperMode,
          wallpaperUri = settings.wallpaperUri,
          dim = settings.wallpaperDim,
          blur = settings.wallpaperBlur,
          modifier = Modifier.fillMaxSize(),
        )
      }
      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = subScreen == SubScreen.NONE && !showSplash,
        drawerContent = {
          ModalDrawerSheet(
            drawerContainerColor = colors.card,
            modifier = Modifier.widthIn(max = 310.dp),
          ) {
            NexoraDrawerContent(
              onSettingsClick = {
                scope.launch { drawerState.close() }
                viewModel.selectTab(MainTab.SETTINGS)
              },
              onSpeedTestClick = {
                scope.launch { drawerState.close() }
                showSpeedTestDialog = true
                viewModel.runSpeedTest()
              },
              onHotspotShareClick = {
                scope.launch { drawerState.close() }
                infoDialogContent = "Hotspot Share (Proxy Bridge)" to
                  "Enable Android Wi-Fi Hotspot on this device and point client HTTP/SOCKS proxy settings to 192.168.43.1:8080 while NEXORA TUNNEL is connected."
              },
              onDiagnosticsClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.DIAGNOSTICS)
              },
              onHistoryClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.HISTORY)
              },
              onMyAccessClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.MY_ACCESS)
              },
              onApnSettingsClick = {
                scope.launch { drawerState.close() }
                launchSystemSettings(Settings.ACTION_APN_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
              },
              onNetworkSwitcherClick = {
                scope.launch { drawerState.close() }
                launchSystemSettings(Settings.ACTION_NETWORK_OPERATOR_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
              },
              onBatteryOptClick = {
                scope.launch { drawerState.close() }
                launchSystemSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
              },
              onReloadConfigsClick = {
                scope.launch { drawerState.close() }
                viewModel.reloadConfigsWithModal()
              },
              onHelpCenterClick = {
                scope.launch { drawerState.close() }
                infoDialogContent = "Help Center" to
                  "1. Import or create a SlowDNS, SSH, V2Ray, or OpenVPN server in Configs.\n" +
                  "2. Tap the Reload icon in Configs to sync fresh configs & check server ping without reinstalling the app.\n" +
                  "3. If you are an admin, open My Access (default PIN: 2026) to configure your GitHub Raw/Gist JSON feed URL."
              },
              onAboutClick = {
                scope.launch { drawerState.close() }
                infoDialogContent = "About NEXORA TUNNEL" to
                  "NEXORA TUNNEL v${BuildConfig.VERSION_NAME}\nMulti-Protocol DPI Bypass & SlowDNS (DNSTT) Client.\nOfficial Telegram: ${settings.telegramUrl}"
              },
              onDeveloperInfoClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.DEVELOPER_INFO)
              },
            )
          }
        },
      ) {
        Scaffold(
          containerColor = colors.canvas,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = {
            SnackbarHost(
              hostState = snackbarHostState,
              modifier = Modifier.padding(bottom = 86.dp),
            )
          },
        ) { innerPadding ->
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            ) {
              when (currentTab) {
                MainTab.HOME -> HomeScreen(
                  runtimeState = runtimeState,
                  activeConfig = activeConfig,
                  settings = settings,
                  speedTestRunning = speedTestRunning,
                  updateAvailablePendingReconnect = updateAvailablePendingReconnect,
                  onOpenDrawer = { scope.launch { drawerState.open() } },
                  onToggleTheme = {
                    viewModel.toggleSetting { it.copy(darkTheme = !it.darkTheme) }
                  },
                  onPowerClick = startConnectFlow,
                  onReconnectClick = {
                    viewModel.reconnectVpn { prepareIntent ->
                      runCatching { vpnPermissionLauncher.launch(prepareIntent) }
                        .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
                    }
                  },
                  onSelectServerClick = { viewModel.selectTab(MainTab.CONFIGS) },
                  onSplitTunnelClick = { viewModel.openSubScreen(SubScreen.SPLIT_TUNNEL) },
                  onSpeedTestClick = {
                    showSpeedTestDialog = true
                    viewModel.runSpeedTest()
                  },
                )

                MainTab.CONFIGS -> ConfigsScreen(
                  configs = configs,
                  settings = settings,
                  searchQuery = searchQuery,
                  selectedCategory = selectedCategory,
                  sortByLatency = sortByLatency,
                  onSearchQueryChange = viewModel::updateSearchQuery,
                  onSelectCategory = viewModel::selectCategory,
                  onAddConfigClick = { viewModel.openSubScreen(SubScreen.ADD_CONFIG) },
                  onReloadClick = viewModel::reloadConfigsWithModal,
                  onToggleSort = viewModel::toggleSortByLatency,
                  onSelectConfig = viewModel::selectConfig,
                  onEditConfig = { cfg -> viewModel.openSubScreen(SubScreen.ADD_CONFIG, cfg) },
                  onRenewConfig = viewModel::renewConfig,
                  onShareConfig = { cfg ->
                    val shareLink = ConfigSerializer.exportSingleShareLink(cfg)
                    clipboard.setText(AnnotatedString(shareLink))
                    viewModel.showToast("Copied nexora:// link for ${cfg.name}")
                  },
                  onDeleteConfig = viewModel::deleteConfig,
                  onImportFromFileClick = {
                    openConfigDocumentLauncher.launch(arrayOf("*/*"))
                  },
                  onExportConfigsClick = {
                    exportConfigDocumentLauncher.launch("nexora_configs_backup.nxt")
                  },
                )

                MainTab.LOGS -> LogsScreen(
                  deviceInfo = deviceInfo,
                  logs = runtimeState.logs,
                  onRefreshDeviceInfo = viewModel::refreshDeviceInfo,
                  onClearLogs = viewModel::clearLogs,
                  onShowToast = viewModel::showToast,
                )

                MainTab.SETTINGS -> SettingsScreen(
                  settings = settings,
                  onUpdateSettings = viewModel::toggleSetting,
                  onOpenSplitTunnel = { viewModel.openSubScreen(SubScreen.SPLIT_TUNNEL) },
                )
              }
            }

            if (subScreen == SubScreen.NONE) {
              FloatingPillBottomNav(
                currentTab = currentTab,
                onSelectTab = viewModel::selectTab,
              )
            }
          }
        }
      }

      // Secondary Sub-Screens
      when (subScreen) {
        SubScreen.ADD_CONFIG -> AddConfigScreen(
          existingConfig = editingConfig,
          onBack = viewModel::closeSubScreen,
          onSaveConfig = viewModel::saveConfig,
          onImportRawText = { raw -> viewModel.importRawConfig(raw, openEditIfSingle = true) },
          onPickConfigFile = { openConfigDocumentLauncher.launch(arrayOf("*/*")) },
          onShowToast = viewModel::showToast,
        )

        SubScreen.SPLIT_TUNNEL -> SplitTunnelScreen(
          settings = settings,
          onUpdateSettings = viewModel::toggleSetting,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.DIAGNOSTICS -> DiagnosticsScreen(
          activeConfig = activeConfig,
          running = diagnosticRunning,
          result = diagnosticResult,
          onRunDiagnostics = viewModel::runDiagnostics,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.HISTORY -> HistoryScreen(
          sessions = history,
          onClearHistory = viewModel::clearHistory,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.MY_ACCESS -> MyAccessScreen(
          settings = settings,
          isUnlocked = isAdminUnlocked,
          onUnlock = viewModel::unlockAdmin,
          onLock = viewModel::lockAdmin,
          onUpdateSettings = viewModel::toggleSetting,
          onExportFeedJson = viewModel::exportFeedJson,
          onReloadNow = viewModel::reloadConfigsWithModal,
          onShowToast = viewModel::showToast,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.DEVELOPER_INFO -> DeveloperInfoScreen(
          onOpenTelegram = { url ->
            runCatching {
              context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
            }.onFailure {
              viewModel.showToast("Telegram: @esahak87")
            }
          },
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.NONE -> Unit
      }

      // Overlays
      FetchingConfigsDialog(state = fetchingState)

      if (showAnnouncement && !showSplash) {
        TelegramAnnouncementDialog(
          title = settings.announcementTitle,
          body = settings.announcementBody,
          onJoinTelegram = {
            viewModel.dismissAnnouncement()
            runCatching {
              context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(settings.telegramUrl))
                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
            }.onFailure {
              viewModel.showToast("Telegram link: ${settings.telegramUrl}")
            }
          },
          onDismiss = viewModel::dismissAnnouncement,
          onDoNotShowAgain = viewModel::dismissAnnouncementPermanently,
        )
      }

      if (showSpeedTestDialog) {
        SpeedTestDialog(
          running = speedTestRunning,
          result = speedTestResult,
          onRunAgain = viewModel::runSpeedTest,
          onDismiss = { showSpeedTestDialog = false },
        )
      }

      infoDialogContent?.let { (title, body) ->
        InfoToolDialog(
          title = title,
          body = body,
          onDismiss = { infoDialogContent = null },
        )
      }

      if (promptReconnect) {
        AlertDialog(
          onDismissRequest = viewModel::dismissReconnectPrompt,
          containerColor = colors.card,
          title = {
            Text(
              text = "Configs Updated",
              color = colors.textPrimary,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
            )
          },
          text = {
            Text(
              text = "You are currently connected. Reconnect now to apply the updated server configuration?",
              color = colors.textMuted,
            )
          },
          confirmButton = {
            Button(
              onClick = {
                viewModel.reconnectVpn { prepareIntent ->
                  runCatching { vpnPermissionLauncher.launch(prepareIntent) }
                    .onFailure { viewModel.showToast("Unable to open VPN permission dialog") }
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emerald,
                contentColor = Color(0xFF041209),
              ),
            ) {
              Text("Reconnect", fontWeight = FontWeight.Bold)
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::dismissReconnectPrompt) {
              Text("Later", color = colors.textMuted)
            }
          },
        )
      }

      // Startup Logo & Protection Splash Screen
      AnimatedVisibility(
        visible = showSplash,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        SplashProtectionScreen()
      }
    }
  }
}
