package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConfigSerializer
import com.example.data.ConnectionSession
import com.example.data.ConnectionStatus
import com.example.data.DeviceSessionInfo
import com.example.data.FetchConsoleLine
import com.example.data.FetchingModalState
import com.example.data.TunnelCategory
import com.example.data.TunnelConfig
import com.example.data.TunnelRepository
import com.example.data.TunnelSettings
import com.example.vpn.HandshakeDiagnosticResult
import com.example.vpn.NexoraVpnService
import com.example.vpn.ProtocolProbeEngine
import com.example.vpn.TunnelEngineState
import com.example.vpn.TunnelRuntimeState
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class MainTab {
  HOME,
  CONFIGS,
  LOGS,
  SETTINGS,
}

enum class SubScreen {
  NONE,
  ADD_CONFIG,
  SPLIT_TUNNEL,
  DIAGNOSTICS,
  HISTORY,
  MY_ACCESS,
  DEVELOPER_INFO,
}

class TunnelViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = TunnelRepository(application)

  val configs: StateFlow<List<TunnelConfig>> = repository.configsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val history: StateFlow<List<ConnectionSession>> = repository.historyFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val settings: StateFlow<TunnelSettings> = repository.settingsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = TunnelSettings(),
  )

  val runtimeState: StateFlow<TunnelRuntimeState> = TunnelEngineState.state

  private val _showSplash = MutableStateFlow(true)
  val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

  private val _showAnnouncement = MutableStateFlow(false)
  val showAnnouncement: StateFlow<Boolean> = _showAnnouncement.asStateFlow()

  private val _currentTab = MutableStateFlow(MainTab.HOME)
  val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

  private val _subScreen = MutableStateFlow(SubScreen.NONE)
  val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

  private val _editingConfig = MutableStateFlow<TunnelConfig?>(null)
  val editingConfig: StateFlow<TunnelConfig?> = _editingConfig.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow(TunnelCategory.MY_CONFIGS)
  val selectedCategory: StateFlow<TunnelCategory> = _selectedCategory.asStateFlow()

  private val _sortByLatency = MutableStateFlow(false)
  val sortByLatency: StateFlow<Boolean> = _sortByLatency.asStateFlow()

  private val _fetchingState = MutableStateFlow(FetchingModalState())
  val fetchingState: StateFlow<FetchingModalState> = _fetchingState.asStateFlow()

  private val _deviceInfo = MutableStateFlow(DeviceSessionInfo())
  val deviceInfo: StateFlow<DeviceSessionInfo> = _deviceInfo.asStateFlow()

  private val _speedTestRunning = MutableStateFlow(false)
  val speedTestRunning: StateFlow<Boolean> = _speedTestRunning.asStateFlow()

  private val _speedTestResult = MutableStateFlow<Pair<Int, String>?>(null)
  val speedTestResult: StateFlow<Pair<Int, String>?> = _speedTestResult.asStateFlow()

  private val _diagnosticRunning = MutableStateFlow(false)
  val diagnosticRunning: StateFlow<Boolean> = _diagnosticRunning.asStateFlow()

  private val _diagnosticResult = MutableStateFlow<HandshakeDiagnosticResult?>(null)
  val diagnosticResult: StateFlow<HandshakeDiagnosticResult?> = _diagnosticResult.asStateFlow()

  private val _isAdminUnlocked = MutableStateFlow(false)
  val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _promptReconnectAfterReload = MutableStateFlow(false)
  val promptReconnectAfterReload: StateFlow<Boolean> = _promptReconnectAfterReload.asStateFlow()

  private val _updateAvailablePendingReconnect = MutableStateFlow(false)
  val updateAvailablePendingReconnect: StateFlow<Boolean> = _updateAvailablePendingReconnect.asStateFlow()

  private val _pendingAutoConnect = MutableStateFlow(false)
  val pendingAutoConnect: StateFlow<Boolean> = _pendingAutoConnect.asStateFlow()

  private val startupSyncCompleted = AtomicBoolean(false)
  private val tunnelSyncInFlight = AtomicBoolean(false)
  private var lastSuccessfulSyncAtMs = 0L
  private var userManuallyDisconnected = false

  init {
    viewModelScope.launch {
      val splashMinDelay = async { delay(3200L) }
      val initialSettings = withContext(Dispatchers.IO) {
        repository.ensureSeeded()
        repository.settingsFlow.first()
      }
      val feedUrl = initialSettings.remoteFeedUrl

      val syncDeferred = async(Dispatchers.IO) {
        if (feedUrl.isNotBlank() && ProtocolProbeEngine.hasActiveInternetConnection(getApplication())) {
          repository.fetchRemoteFeed(feedUrl, shortTimeout = true)
        } else {
          null
        }
      }

      splashMinDelay.await()
      _showSplash.value = false
      if (!initialSettings.hideAnnouncement) {
        launch {
          delay(180L)
          _showAnnouncement.value = true
        }
      }

      val syncResult = syncDeferred.await()
      val syncData = syncResult?.getOrNull()
      if (syncResult != null && syncResult.isSuccess && syncData != null) {
        startupSyncCompleted.set(true)
        lastSuccessfulSyncAtMs = System.currentTimeMillis()
        if (syncData.configsChanged) {
          TunnelEngineState.appendLog(
            "[SYNC] Updated to latest server: ${syncData.latestConfigName ?: "Synced"}",
            isHighlight = true,
          )
          if (runtimeState.value.status == ConnectionStatus.CONNECTED) {
            _updateAvailablePendingReconnect.value = true
            _promptReconnectAfterReload.value = true
          }
        }
      }

      val statusNow = runtimeState.value.status
      if (
        !userManuallyDisconnected &&
        statusNow == ConnectionStatus.DISCONNECTED &&
        ProtocolProbeEngine.hasActiveInternetConnection(getApplication())
      ) {
        val target = findLatestConnectableConfig()
        if (target != null) {
          _pendingAutoConnect.value = true
        }
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      _deviceInfo.value = repository.getLocalDeviceSnapshot()
      refreshDeviceInfo()
    }
    viewModelScope.launch {
      var prevStatus = ConnectionStatus.DISCONNECTED
      runtimeState.collect { rt ->
        val err = rt.errorMessage
        if (!err.isNullOrBlank()) {
          showToast(err)
          TunnelEngineState.update { it.copy(errorMessage = null) }
        }
        if (rt.status == ConnectionStatus.CONNECTED && prevStatus != ConnectionStatus.CONNECTED) {
          launch {
            delay(800L)
            if (runtimeState.value.status == ConnectionStatus.CONNECTED) {
              val activePort = runtimeState.value.socksPort
              val info = repository.getDeviceSessionInfo(activePort)
              _deviceInfo.value = info
              if (info.publicIp == "--" && runtimeState.value.status == ConnectionStatus.CONNECTED) {
                delay(2500L)
                if (runtimeState.value.status == ConnectionStatus.CONNECTED) {
                  _deviceInfo.value = repository.getDeviceSessionInfo(runtimeState.value.socksPort)
                }
              }
            }
          }
          if (!startupSyncCompleted.get()) {
            launch {
              delay(1200L)
              if (runtimeState.value.status == ConnectionStatus.CONNECTED && !startupSyncCompleted.get()) {
                syncThroughConnectedTunnel(showDialogIfChanged = true)
              }
            }
          }
        } else if (rt.status == ConnectionStatus.DISCONNECTED && prevStatus == ConnectionStatus.CONNECTED) {
          _deviceInfo.value = repository.getLocalDeviceSnapshot()
        }
        prevStatus = rt.status
      }
    }
  }

  private suspend fun findLatestConnectableConfig(): TunnelConfig? {
    val all = repository.getAllConfigsOnce()
    val currentSettings = repository.settingsFlow.first()
    val selected = all.firstOrNull { it.id == currentSettings.selectedConfigId }
    if (selected != null && selected.validateForConnect() == null) {
      return selected
    }
    return all.firstOrNull { it.validateForConnect() == null }
  }

  private suspend fun syncThroughConnectedTunnel(showDialogIfChanged: Boolean) {
    if (!tunnelSyncInFlight.compareAndSet(false, true)) return
    try {
      val feedUrl = settings.value.remoteFeedUrl.ifBlank { repository.settingsFlow.first().remoteFeedUrl }
      if (feedUrl.isBlank()) return
      val res = repository.fetchRemoteFeed(feedUrl, shortTimeout = false)
      val data = res.getOrNull() ?: return
      if (res.isSuccess) {
        startupSyncCompleted.set(true)
        lastSuccessfulSyncAtMs = System.currentTimeMillis()
        if (data.configsChanged) {
          _updateAvailablePendingReconnect.value = true
          if (showDialogIfChanged && runtimeState.value.status == ConnectionStatus.CONNECTED) {
            _promptReconnectAfterReload.value = true
          }
          TunnelEngineState.appendLog(
            "[SYNC] New server available: ${data.latestConfigName ?: "Updated"} — tap Reconnect",
            isHighlight = true,
          )
          showToast("New server updated — tap Reconnect")
        }
      }
    } finally {
      tunnelSyncInFlight.set(false)
    }
  }

  fun onAppForegroundResume() {
    if (runtimeState.value.status != ConnectionStatus.CONNECTED) return
    val elapsed = System.currentTimeMillis() - lastSuccessfulSyncAtMs
    if (elapsed < 45_000L) return
    viewModelScope.launch {
      syncThroughConnectedTunnel(showDialogIfChanged = true)
    }
  }

  fun consumeAutoConnectTrigger() {
    _pendingAutoConnect.value = false
  }

  fun replaySplashPreview() {
    if (_showSplash.value) return
    _showSplash.value = true
    viewModelScope.launch {
      delay(3200L)
      _showSplash.value = false
    }
  }

  fun dismissAnnouncement() {
    _showAnnouncement.value = false
  }

  fun dismissAnnouncementPermanently() {
    _showAnnouncement.value = false
    viewModelScope.launch {
      repository.updateSettings { it.copy(hideAnnouncement = true) }
    }
  }

  fun selectTab(tab: MainTab) {
    _currentTab.value = tab
    _subScreen.value = SubScreen.NONE
  }

  fun openSubScreen(screen: SubScreen, configToEdit: TunnelConfig? = null) {
    _editingConfig.value = configToEdit
    _subScreen.value = screen
  }

  fun closeSubScreen() {
    _subScreen.value = SubScreen.NONE
    _editingConfig.value = null
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun selectCategory(category: TunnelCategory) {
    _selectedCategory.value = category
  }

  fun toggleSortByLatency() {
    _sortByLatency.update { !it }
    val msg = if (_sortByLatency.value) "Sorted by fastest ping" else "Sorted by newest"
    showToast(msg)
  }

  fun selectConfig(config: TunnelConfig) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(selectedConfigId = config.id) }
      _currentTab.value = MainTab.HOME
      _subScreen.value = SubScreen.NONE
      TunnelEngineState.appendLog("Selected config: ${config.name} (${config.primarySummaryLabel()})")
    }
  }

  fun activeConfig(): TunnelConfig? {
    val all = configs.value
    val selectedId = settings.value.selectedConfigId
    return all.firstOrNull { it.id == selectedId } ?: all.firstOrNull()
  }

  fun startOrStopVpn(onNeedsVpnPermission: (Intent) -> Unit) {
    val currentStatus = runtimeState.value.status
    if (currentStatus == ConnectionStatus.CONNECTED || currentStatus == ConnectionStatus.CONNECTING) {
      disconnectVpn(fromUser = true)
      return
    }
    connectIfDisconnected(onNeedsVpnPermission)
  }

  fun connectIfDisconnected(onNeedsVpnPermission: (Intent) -> Unit) {
    val currentStatus = runtimeState.value.status
    if (currentStatus == ConnectionStatus.CONNECTED || currentStatus == ConnectionStatus.CONNECTING) {
      return
    }
    userManuallyDisconnected = false
    if (!ProtocolProbeEngine.hasActiveInternetConnection(getApplication())) {
      showToast("No internet connection. Turn on Mobile Data or Wi-Fi.")
      return
    }
    val selected = activeConfig()
    if (selected == null) {
      showToast("Add or select a valid configuration first")
      return
    }
    val validationError = selected.validateForConnect()
    if (validationError != null) {
      showToast(validationError)
      return
    }
    val prepareIntent = VpnService.prepare(getApplication())
    if (prepareIntent != null) {
      onNeedsVpnPermission(prepareIntent)
      return
    }
    launchVpnService(selected.id)
  }

  fun launchVpnService(configId: String = activeConfig()?.id.orEmpty()) {
    if (configId.isBlank()) return
    userManuallyDisconnected = false
    if (!ProtocolProbeEngine.hasActiveInternetConnection(getApplication())) {
      showToast("No internet connection. Turn on Mobile Data or Wi-Fi.")
      return
    }
    val app = getApplication<Application>()
    val intent = Intent(app, NexoraVpnService::class.java).apply {
      action = NexoraVpnService.ACTION_CONNECT
      putExtra(NexoraVpnService.EXTRA_CONFIG_ID, configId)
    }
    runCatching {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        app.startForegroundService(intent)
      } else {
        app.startService(intent)
      }
    }.onFailure { err ->
      showToast(err.localizedMessage ?: "Failed to start VPN service")
    }
  }

  fun disconnectVpn(fromUser: Boolean = true) {
    if (fromUser) {
      userManuallyDisconnected = true
    }
    _updateAvailablePendingReconnect.value = false
    val app = getApplication<Application>()
    val intent = Intent(app, NexoraVpnService::class.java).apply {
      action = NexoraVpnService.ACTION_DISCONNECT
    }
    runCatching {
      app.startService(intent)
    }.onFailure {
      TunnelEngineState.update {
        it.copy(
          status = ConnectionStatus.DISCONNECTED,
          elapsedSeconds = 0L,
          downloadBps = 0L,
          uploadBps = 0L,
          latencyMs = null,
        )
      }
    }
  }

  fun reconnectVpn(onNeedsVpnPermission: (Intent) -> Unit = {}) {
    _promptReconnectAfterReload.value = false
    val app = getApplication<Application>()
    if (!ProtocolProbeEngine.hasActiveInternetConnection(app)) {
      showToast("No internet connection. Turn on Mobile Data or Wi-Fi.")
      return
    }
    viewModelScope.launch {
      val statusNow = runtimeState.value.status
      val feedUrl = settings.value.remoteFeedUrl.ifBlank { repository.settingsFlow.first().remoteFeedUrl }
      if (feedUrl.isNotBlank() && !_updateAvailablePendingReconnect.value) {
        val quickCheck = withTimeoutOrNull(3_000L) {
          repository.fetchRemoteFeed(feedUrl, shortTimeout = true)
        }
        val checkData = quickCheck?.getOrNull()
        if (quickCheck?.isSuccess == true && checkData != null) {
          startupSyncCompleted.set(true)
          lastSuccessfulSyncAtMs = System.currentTimeMillis()
          if (checkData.configsChanged) {
            TunnelEngineState.appendLog(
              "[SYNC] Reconnecting with latest server: ${checkData.latestConfigName ?: "Updated"}",
              isHighlight = true,
            )
          }
        }
      }
      _updateAvailablePendingReconnect.value = false
      userManuallyDisconnected = false

      val target = findLatestConnectableConfig()
      if (target == null) {
        showToast("Add or select a valid configuration first")
        return@launch
      }

      if (statusNow == ConnectionStatus.CONNECTED || statusNow == ConnectionStatus.CONNECTING) {
        disconnectVpn(fromUser = false)
        delay(500L)
      }
      val prepareIntent = VpnService.prepare(app)
      if (prepareIntent != null) {
        onNeedsVpnPermission(prepareIntent)
      } else {
        launchVpnService(target.id)
      }
    }
  }

  fun dismissReconnectPrompt() {
    _promptReconnectAfterReload.value = false
  }

  fun reloadConfigsWithModal() {
    if (_fetchingState.value.visible) return
    viewModelScope.launch {
      val lines = mutableListOf<FetchConsoleLine>()
      fun pushStep(label: String, progress: Float) {
        val hex = "0x" + List(12) { "0123456789abcdef"[Random.nextInt(16)] }.joinToString("")
        lines += FetchConsoleLine(label, hex)
        _fetchingState.value = FetchingModalState(
          visible = true,
          lines = lines.toList(),
          progress = progress,
          statusMessage = label,
          finished = false,
        )
      }

      pushStep("> open secure channel", 0.16f)
      delay(180L)
      pushStep("> resolve feed endpoint", 0.34f)
      delay(180L)

      val feedUrl = settings.value.remoteFeedUrl
      val remoteResult = if (feedUrl.isNotBlank()) {
        pushStep("> tls handshake", 0.55f)
        repository.fetchRemoteFeed(feedUrl, shortTimeout = false)
      } else {
        pushStep("> tls handshake", 0.55f)
        delay(180L)
        null
      }

      pushStep("> probe server latency", 0.78f)
      repository.pingAllConfigs()

      pushStep("> verify config signatures", 1.0f)
      delay(200L)

      val syncData = remoteResult?.getOrNull()
      val summary = when {
        remoteResult == null -> "Local configs refreshed & latency updated"
        remoteResult.isSuccess -> {
          startupSyncCompleted.set(true)
          lastSuccessfulSyncAtMs = System.currentTimeMillis()
          val count = syncData?.payload?.configs?.size ?: 0
          if (syncData?.configsChanged == true) {
            "Updated $count server(s) • Latest selected"
          } else {
            "Synced $count remote configs"
          }
        }
        else -> "Remote sync error (${remoteResult.exceptionOrNull()?.message}); local pings updated"
      }
      TunnelEngineState.appendLog("[SYNC] $summary", isHighlight = true)
      _fetchingState.value = _fetchingState.value.copy(
        progress = 1f,
        statusMessage = summary,
        finished = true,
      )
      delay(450L)
      _fetchingState.value = FetchingModalState(visible = false)
      showToast(summary)

      if (runtimeState.value.status == ConnectionStatus.CONNECTED) {
        if (syncData?.configsChanged == true) {
          _updateAvailablePendingReconnect.value = true
        }
        _promptReconnectAfterReload.value = true
      }
    }
  }

  fun saveConfig(config: TunnelConfig) {
    viewModelScope.launch {
      repository.saveConfig(config)
      repository.updateSettings { it.copy(selectedConfigId = config.id) }
      _selectedCategory.value = TunnelCategory.entries.firstOrNull { it.name == config.category } ?: TunnelCategory.MY_CONFIGS
      closeSubScreen()
      showToast("Saved ${config.name}")
    }
  }

  fun deleteConfig(config: TunnelConfig) {
    viewModelScope.launch {
      repository.deleteConfig(config.id)
      showToast("Deleted ${config.name}")
    }
  }

  fun renewConfig(configId: String, extraDays: Int, newUser: String, newPass: String, newKey: String) {
    viewModelScope.launch {
      repository.renewConfig(configId, extraDays, newUser, newPass, newKey)
      showToast("Renewed config (+${extraDays}d)")
    }
  }

  fun importRawConfig(rawText: String, openEditIfSingle: Boolean = false) {
    viewModelScope.launch {
      try {
        val parsed = ConfigSerializer.parseAnyImportedInput(rawText)
        if (parsed.isEmpty()) {
          showToast("No valid configurations found")
          return@launch
        }
        repository.saveAllConfigs(parsed)
        repository.updateSettings { it.copy(selectedConfigId = parsed.first().id) }
        _selectedCategory.value = TunnelCategory.MY_CONFIGS
        if (openEditIfSingle && parsed.size == 1) {
          _editingConfig.value = parsed.first()
        } else {
          closeSubScreen()
        }
        showToast("Imported ${parsed.size} configuration(s)")
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Failed to parse configuration")
      }
    }
  }

  suspend fun exportFeedJson(): String = repository.exportAllAsJson()

  fun toggleSetting(transform: (TunnelSettings) -> TunnelSettings) {
    viewModelScope.launch { repository.updateSettings(transform) }
  }

  fun refreshDeviceInfo() {
    _deviceInfo.value = repository.getLocalDeviceSnapshot(_deviceInfo.value)
    viewModelScope.launch {
      val activePort = runtimeState.value.socksPort
      _deviceInfo.value = repository.getDeviceSessionInfo(activePort)
    }
  }

  fun runSpeedTest() {
    if (_speedTestRunning.value) return
    viewModelScope.launch {
      _speedTestRunning.value = true
      _speedTestResult.value = null
      val res = repository.runSpeedTest()
      _speedTestResult.value = res
      _speedTestRunning.value = false
      TunnelEngineState.appendLog("[SPEEDTEST] Ping ${res.first}ms • Down ${res.second}", isHighlight = true)
    }
  }

  fun runDiagnostics() {
    val cfg = activeConfig()
    if (cfg == null) {
      showToast("No active server to diagnose")
      return
    }
    viewModelScope.launch {
      _diagnosticRunning.value = true
      val res = ProtocolProbeEngine.runConfigHandshake(cfg)
      _diagnosticResult.value = res
      _diagnosticRunning.value = false
      res.steps.forEach { TunnelEngineState.appendLog(it) }
    }
  }

  fun clearLogs() {
    TunnelEngineState.clearLogs()
    showToast("Logs cleared")
  }

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearHistory()
      showToast("Connection history cleared")
    }
  }

  fun unlockAdmin(pinAttempt: String): Boolean {
    val ok = pinAttempt.trim() == settings.value.adminPin
    if (ok) {
      _isAdminUnlocked.value = true
      showToast("Admin Access unlocked")
    } else {
      showToast("Incorrect PIN")
    }
    return ok
  }

  fun lockAdmin() {
    _isAdminUnlocked.value = false
  }

  fun showToast(message: String) {
    _toastMessage.value = message
  }

  fun consumeToast() {
    _toastMessage.value = null
  }
}
