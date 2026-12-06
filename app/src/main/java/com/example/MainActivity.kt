package com.example

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NexoraDatabase
import com.example.data.SettingsDataStore
import com.example.data.ShareExportDestination
import com.example.data.ShareProtectionOptions
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.TunnelViewModel
import com.example.ui.components.FetchingConfigsDialog
import com.example.ui.components.FloatingPillBottomNav
import com.example.ui.components.SplashProtectionScreen
import com.example.ui.components.TelegramAnnouncementDialog
import com.example.ui.screens.AboutNexoraDialog
import com.example.ui.screens.AddConfigScreen
import com.example.ui.screens.ConfigActionsBottomSheet
import com.example.ui.screens.ConfigsScreen
import com.example.ui.screens.DeleteConfigConfirmDialog
import com.example.ui.screens.DeveloperInfoScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.ExportFormatBottomSheet
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HotspotShareScreen
import com.example.ui.screens.ImportPasswordDialog
import com.example.ui.screens.ImportedHtmlNoteDialog
import com.example.ui.screens.InternetSpeedTestDialog
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.MyAccessScreen
import com.example.ui.screens.NexoraDrawerContent
import com.example.ui.screens.ProtectedShareOptionsDialog
import com.example.ui.screens.RouteRulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplitTunnelScreen
import com.example.ui.screens.VipAccessRequestDialog
import com.example.ui.screens.WallpaperBackdrop
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.NexoraTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        NexoraDatabase.getInstance(applicationContext)
        SettingsDataStore(applicationContext).settingsFlow.first()
      }
    }
    setContent {
      NexoraRootApp()
    }
  }
}

@Composable
private fun NexoraRootApp() {
  var showSplash by rememberSaveable { mutableStateOf(true) }
  var mountMainContent by rememberSaveable { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF060C1A)),
  ) {
    if (mountMainContent) {
      NexoraMainShell(
        showSplash = showSplash,
      )
    }

    AnimatedVisibility(
      visible = showSplash,
      enter = EnterTransition.None,
      exit = fadeOut(animationSpec = tween(durationMillis = 360)),
    ) {
      SplashProtectionScreen(
        onPrepareMainContent = { mountMainContent = true },
        onAnimationFinished = { showSplash = false },
      )
    }
  }
}

@Composable
private fun NexoraMainShell(
  showSplash: Boolean,
  viewModel: TunnelViewModel = viewModel(),
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val configs by viewModel.configs.collectAsStateWithLifecycle()
  val history by viewModel.history.collectAsStateWithLifecycle()
  val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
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
  val hotspotBridgeState by viewModel.hotspotBridgeState.collectAsStateWithLifecycle()
  val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
  val promptReconnect by viewModel.promptReconnectAfterReload.collectAsStateWithLifecycle()
  val vipRequestServerName by viewModel.vipRequestServerName.collectAsStateWithLifecycle()
  val vipRequestSending by viewModel.vipRequestSending.collectAsStateWithLifecycle()
  val vipRequestSent by viewModel.vipRequestSent.collectAsStateWithLifecycle()
  val vipRequestError by viewModel.vipRequestError.collectAsStateWithLifecycle()
  val pendingPasswordImport by viewModel.pendingPasswordImport.collectAsStateWithLifecycle()
  val importedHtmlNote by viewModel.importedHtmlNote.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val drawerState = rememberDrawerState(DrawerValue.Closed)

  var showSpeedTestDialog by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }
  var actionSheetConfig by remember { mutableStateOf<TunnelConfig?>(null) }
  var deleteConfirmConfig by remember { mutableStateOf<TunnelConfig?>(null) }
  var shareOptionsConfig by remember { mutableStateOf<TunnelConfig?>(null) }
  var exportFormatPair by remember { mutableStateOf<Pair<TunnelConfig, ShareProtectionOptions>?>(null) }
  var pendingExportPayload by remember { mutableStateOf<String?>(null) }
  var pendingExportExt by remember { mutableStateOf(".nt") }

  // Sync status bar icon contrast with active dark/light theme
  val view = LocalView.current
  SideEffect {
    val window = (view.context as? Activity)?.window ?: return@SideEffect
    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !settings.darkTheme
  }

  LaunchedEffect(showSplash) {
    if (!showSplash) {
      viewModel.checkAnnouncementIfDue(forceDelayMs = 160L)
    }
  }

  LaunchedEffect(toastMessage?.id) {
    if (toastMessage != null) {
      kotlinx.coroutines.delay(1800L)
      viewModel.consumeToast()
    }
  }

  DisposableEffect(lifecycleOwner, showSplash) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onAppForegroundResume(canShowPopup = !showSplash)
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

  // SAF Export Single Protected Config (.nt or .dark)
  val exportProtectedFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
  ) { uri ->
    val payload = pendingExportPayload
    val extLabel = pendingExportExt
    pendingExportPayload = null
    if (uri != null && !payload.isNullOrBlank()) {
      scope.launch {
        val ok = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
          }.isSuccess
        }
        viewModel.showToast(if (ok) "Saved protected $extLabel file" else "Failed to save $extLabel file")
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

  val openExternalUrl: (String) -> Unit = { url ->
    runCatching {
      context.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
    }.onFailure {
      viewModel.showToast("Telegram: @esahak87")
    }
  }

  val openSpeedTestSheet: () -> Unit = {
    if (runtimeState.status != com.example.data.ConnectionStatus.CONNECTED) {
      viewModel.showToast("Connect the tunnel first — the test measures through it")
    } else {
      showSpeedTestDialog = true
    }
  }

  val open4g5gSwitcher: () -> Unit = {
    val radioTargets = listOf(
      ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo"),
      ComponentName("com.android.settings", "com.android.settings.RadioInfo"),
      ComponentName("com.android.phone", "com.android.phone.RadioInfo"),
    )
    val launchedRadioInfo = radioTargets.any { component ->
      runCatching {
        context.startActivity(
          Intent(Intent.ACTION_MAIN)
            .setComponent(component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
      }.isSuccess
    }
    if (!launchedRadioInfo) {
      launchSystemSettings(
        Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
        Settings.ACTION_WIRELESS_SETTINGS,
      )
    }
  }

  val openBatteryOptimization: () -> Unit = {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val alreadyIgnoring = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    if (alreadyIgnoring) {
      viewModel.showToast("NEXORA TUNNEL is already set to unrestricted background battery usage")
    } else {
      val promptLaunched = runCatching {
        context.startActivity(
          Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
          ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
      }.isSuccess
      if (!promptLaunched) {
        launchSystemSettings(
          Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        )
      }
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

    val hasBackdropModal = vipRequestServerName != null ||
      actionSheetConfig != null ||
      deleteConfirmConfig != null ||
      shareOptionsConfig != null ||
      exportFormatPair != null ||
      pendingPasswordImport != null ||
      importedHtmlNote != null

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          when {
            showSplash -> Color(0xFF060C1A)
            settings.darkTheme -> Color(0xFF070B08)
            else -> Color(0xFFF2F6F3)
          }
        ),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .then(if (hasBackdropModal) Modifier.blur(20.dp) else Modifier),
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
                openSpeedTestSheet()
              },
              onHotspotShareClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.HOTSPOT_SHARE)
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
                open4g5gSwitcher()
              },
              onBatteryOptClick = {
                scope.launch { drawerState.close() }
                openBatteryOptimization()
              },
              onReloadConfigsClick = {
                scope.launch { drawerState.close() }
                viewModel.reloadConfigsWithModal()
              },
              onHelpCenterClick = {
                scope.launch { drawerState.close() }
                viewModel.openSubScreen(SubScreen.HELP_CENTER)
              },
              onAboutClick = {
                scope.launch { drawerState.close() }
                showAboutDialog = true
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
                  onOpenDrawer = { scope.launch { drawerState.open() } },
                  onToggleTheme = {
                    viewModel.toggleSetting { it.copy(darkTheme = !it.darkTheme) }
                  },
                  onPowerClick = startConnectFlow,
                  onSelectServerClick = { viewModel.selectTab(MainTab.CONFIGS) },
                  onSplitTunnelClick = { viewModel.openSubScreen(SubScreen.SPLIT_TUNNEL) },
                  onSpeedTestClick = openSpeedTestSheet,
                )

                MainTab.CONFIGS -> ConfigsScreen(
                  configs = configs,
                  settings = settings,
                  searchQuery = searchQuery,
                  selectedCategory = selectedCategory,
                  sortByLatency = sortByLatency,
                  isVipApproved = viewModel.isDeviceVipApproved(settings),
                  onSearchQueryChange = viewModel::updateSearchQuery,
                  onSelectCategory = viewModel::selectCategory,
                  onAddConfigClick = { viewModel.openSubScreen(SubScreen.ADD_CONFIG) },
                  onReloadClick = viewModel::reloadConfigsWithModal,
                  onToggleSort = viewModel::toggleSortByLatency,
                  onSelectConfig = viewModel::selectConfig,
                  onOpenConfigActions = { cfg ->
                    if (cfg.category == TunnelCategory.MY_CONFIGS.name && !cfg.isLocked) {
                      actionSheetConfig = cfg
                    }
                  },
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
                  onOpenRouteRules = { viewModel.openSubScreen(SubScreen.ROUTE_RULES) },
                  onShowToast = viewModel::showToast,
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
        SubScreen.ADD_CONFIG -> {
          val vipApproved = viewModel.isDeviceVipApproved(settings)
          val officialServers = remember(configs, vipApproved) {
            configs.filter {
              it.category != TunnelCategory.MY_CONFIGS.name &&
                (vipApproved || it.category != TunnelCategory.VIP.name)
            }
          }
          AddConfigScreen(
            existingConfig = editingConfig,
            officialServers = officialServers,
            allConfigs = configs,
            onBack = viewModel::closeSubScreen,
            onSaveConfig = viewModel::saveConfig,
            onImportRawText = { raw -> viewModel.importRawConfig(raw, openEditIfSingle = true) },
            onPickConfigFile = { openConfigDocumentLauncher.launch(arrayOf("*/*")) },
            onShowToast = viewModel::showToast,
          )
        }

        SubScreen.SPLIT_TUNNEL -> SplitTunnelScreen(
          settings = settings,
          onUpdateSettings = viewModel::toggleSetting,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.ROUTE_RULES -> RouteRulesScreen(
          settings = settings,
          onUpdateSettings = viewModel::toggleSetting,
          onShowToast = viewModel::showToast,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.HOTSPOT_SHARE -> HotspotShareScreen(
          runtimeState = runtimeState,
          bridgeState = hotspotBridgeState,
          onToggleShare = viewModel::toggleHotspotShare,
          onRefreshInterfaces = viewModel::refreshHotspotInterfaces,
          onSelectInterface = viewModel::selectHotspotInterface,
          onShowToast = viewModel::showToast,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.DIAGNOSTICS -> DiagnosticsScreen(
          activeConfig = activeConfig,
          runtimeState = runtimeState,
          settings = settings,
          configs = configs,
          hotspotState = hotspotBridgeState,
          running = diagnosticRunning,
          result = diagnosticResult,
          onRunDiagnostics = viewModel::runDiagnostics,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.HISTORY -> HistoryScreen(
          sessions = history,
          runtimeState = runtimeState,
          activeConfig = activeConfig,
          configs = configs,
          onClearHistory = viewModel::clearHistory,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.MY_ACCESS -> MyAccessScreen(
          settings = settings,
          isUnlocked = isAdminUnlocked,
          onUnlock = viewModel::unlockAdmin,
          onLock = viewModel::lockAdmin,
          onUpdateSettings = viewModel::toggleSetting,
          onResetPopupTimer = viewModel::resetAnnouncementTimer,
          onExportFeedJson = viewModel::exportFeedJson,
          onReloadNow = viewModel::reloadConfigsWithModal,
          onRequestVipAccess = { viewModel.openVipRequestDialog("VIP Tunnel") },
          onShowToast = viewModel::showToast,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.HELP_CENTER -> HelpCenterScreen(
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.DEVELOPER_INFO -> DeveloperInfoScreen(
          onOpenTelegram = openExternalUrl,
          onBack = viewModel::closeSubScreen,
        )

        SubScreen.NONE -> Unit
      }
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
        InternetSpeedTestDialog(
          socksPort = runtimeState.socksPort,
          onOpenExternalBrowser = openExternalUrl,
          onDismiss = { showSpeedTestDialog = false },
        )
      }

      if (showAboutDialog) {
        AboutNexoraDialog(
          onOpenTelegram = openExternalUrl,
          onDismiss = { showAboutDialog = false },
        )
      }

      vipRequestServerName?.let { serverName ->
        VipAccessRequestDialog(
          serverName = serverName,
          hardwareId = viewModel.deviceHardwareId,
          deviceKey = viewModel.deviceKey,
          sending = vipRequestSending,
          sentSuccess = vipRequestSent,
          errorMessage = vipRequestError,
          onSendRequest = viewModel::submitVipTelegramRequest,
          onRefreshApproval = viewModel::refreshVipApprovalNow,
          onOpenTelegramChannel = {
            openExternalUrl(settings.telegramUrl.ifBlank { "https://t.me/NexoraZone45" })
          },
          onOpenAdminTelegram = { openExternalUrl("https://t.me/esahak87") },
          onShowToast = viewModel::showToast,
          onDismiss = viewModel::dismissVipRequestDialog,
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
      actionSheetConfig?.let { target ->
        ConfigActionsBottomSheet(
          config = target,
          onDismiss = { actionSheetConfig = null },
          onShareClick = {
            actionSheetConfig = null
            shareOptionsConfig = target
          },
          onEditClick = {
            actionSheetConfig = null
            viewModel.openSubScreen(SubScreen.ADD_CONFIG, target)
          },
          onDeleteClick = {
            actionSheetConfig = null
            deleteConfirmConfig = target
          },
        )
      }

      deleteConfirmConfig?.let { target ->
        DeleteConfigConfirmDialog(
          config = target,
          onDismiss = { deleteConfirmConfig = null },
          onConfirmDelete = {
            deleteConfirmConfig = null
            viewModel.deleteConfig(target)
          },
        )
      }

      shareOptionsConfig?.let { target ->
        ProtectedShareOptionsDialog(
          config = target,
          initialOptions = ShareProtectionOptions(fileName = target.name),
          onDismiss = { shareOptionsConfig = null },
          onContinue = { opts ->
            shareOptionsConfig = null
            exportFormatPair = target to opts
          },
        )
      }

      exportFormatPair?.let { (target, opts) ->
        ExportFormatBottomSheet(
          config = target,
          onDismiss = { exportFormatPair = null },
          onSelectDestination = { destination ->
            exportFormatPair = null
            scope.launch {
              val payload = viewModel.exportProtectedConfig(target, opts, destination)
              val safeBase = opts.sanitizedFileName(target.name)
              when (destination) {
                ShareExportDestination.NT_FILE -> {
                  pendingExportPayload = payload
                  pendingExportExt = ".nt"
                  exportProtectedFileLauncher.launch("$safeBase.nt")
                }
                ShareExportDestination.DARK_FILE -> {
                  pendingExportPayload = payload
                  pendingExportExt = ".dark"
                  exportProtectedFileLauncher.launch("$safeBase.dark")
                }
                ShareExportDestination.SHARE_TEXT -> {
                  clipboard.setText(AnnotatedString(payload))
                  val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, payload)
                  }
                  runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, "Share Config"))
                  }.onFailure {
                    viewModel.showToast("Copied protected share link for ${target.name}")
                  }
                }
              }
            }
          },
        )
      }

      pendingPasswordImport?.let { (_, wrongAttempt) ->
        ImportPasswordDialog(
          wrongPassword = wrongAttempt,
          onDismiss = viewModel::dismissImportPassword,
          onSubmitPassword = viewModel::submitImportPassword,
        )
      }

      importedHtmlNote?.let { (cfgName, htmlNote) ->
        ImportedHtmlNoteDialog(
          configName = cfgName,
          htmlNote = htmlNote,
          onDismiss = viewModel::dismissImportedHtmlNote,
        )
      }

      AnimatedVisibility(
        visible = toastMessage != null && !showSplash,
        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 2 },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
          .padding(
            start = 24.dp,
            end = 24.dp,
            bottom = if (subScreen == SubScreen.NONE) 92.dp else 20.dp,
          ),
      ) {
        val currentToast = toastMessage
        if (currentToast != null) {
          val msgLower = currentToast.message.lowercase()
          val isAlert = msgLower.contains("failed") ||
            msgLower.contains("error") ||
            msgLower.contains("denied") ||
            msgLower.contains("incorrect") ||
            msgLower.contains("required") ||
            msgLower.contains("expired") ||
            msgLower.contains("empty") ||
            msgLower.contains("no internet") ||
            msgLower.contains("unavailable")
          val accentColor = if (isAlert) colors.amber else colors.emerald
          Surface(
            shape = RoundedCornerShape(50),
            color = if (colors.isDark) Color(0xFF132218) else colors.card,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
            shadowElevation = 10.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .background(accentColor, CircleShape),
              )
              Text(
                text = currentToast.message,
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
              )
            }
          }
        }
      }
    }
  }
}
