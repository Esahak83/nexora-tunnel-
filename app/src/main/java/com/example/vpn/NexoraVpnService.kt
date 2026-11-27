package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ConnectionSession
import com.example.data.ConnectionStatus
import com.example.data.NexoraDatabase
import com.example.data.SettingsDataStore
import com.example.data.TunnelConfig
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NexoraVpnService : VpnService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var tunnelInterface: ParcelFileDescriptor? = null
  private var packetLoopJob: Job? = null
  private var statsLoopJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var connectedSinceMillis: Long = 0L

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISCONNECT -> {
        disconnectTunnel("User disconnected tunnel")
        return START_NOT_STICKY
      }
      ACTION_CONNECT -> {
        val configId = intent.getStringExtra(EXTRA_CONFIG_ID).orEmpty()
        startForeground(NOTIFICATION_ID, buildNotification("Connecting NEXORA TUNNEL..."))
        launchTunnel(configId)
      }
    }
    return START_STICKY
  }

  private fun launchTunnel(configId: String) {
    packetLoopJob?.cancel()
    statsLoopJob?.cancel()
    serviceScope.launch {
      val db = NexoraDatabase.getInstance(applicationContext)
      val settings = SettingsDataStore(applicationContext).settingsFlow.first()
      val config = db.configDao().getConfigById(configId)
        ?: db.configDao().getAllConfigsOnce().firstOrNull()

      if (config == null) {
        TunnelEngineState.appendLog("No tunnel configuration found", isError = true)
        TunnelEngineState.update {
          it.copy(status = ConnectionStatus.ERROR, errorMessage = "Select a valid configuration first")
        }
        stopSelf()
        return@launch
      }

      if (config.isExpired()) {
        TunnelEngineState.appendLog("Config '${config.name}' has expired — reload configs to update", isError = true)
        TunnelEngineState.update {
          it.copy(status = ConnectionStatus.ERROR, errorMessage = "Selected server has expired")
        }
        stopSelf()
        return@launch
      }

      TunnelEngineState.update {
        it.copy(
          status = ConnectionStatus.CONNECTING,
          activeConfigId = config.id,
          activeConfigName = config.name,
          activeProtocolLabel = config.primarySummaryLabel(),
          elapsedSeconds = 0L,
          downloadBps = 0L,
          uploadBps = 0L,
          totalBytesIn = 0L,
          totalBytesOut = 0L,
          latencyMs = null,
          latencyHistory = emptyList(),
          errorMessage = null,
        )
      }

      TunnelEngineState.appendLog("Starting ${config.name} (${config.primarySummaryLabel()} / ${config.network})", isHighlight = true)
      val probe = ProtocolProbeEngine.runConfigHandshake(config, this@NexoraVpnService)
      probe.steps.forEach { step -> TunnelEngineState.appendLog(step) }

      if (settings.wakeLock) acquireWakeLock()

      val tunPfd = buildVpnInterface(config, settings.mtu, settings.dnsServers, settings.bypassLan, settings.splitTunnelEnabled, settings.splitTunnelPackages)
      if (tunPfd == null) {
        TunnelEngineState.appendLog("Failed to establish Android TUN interface", isError = true)
        disconnectTunnel("TUN establish failed")
        return@launch
      }

      tunnelInterface = tunPfd
      connectedSinceMillis = System.currentTimeMillis()
      val initialLatency = if (probe.latencyMs > 0) probe.latencyMs else null
      if (initialLatency != null) {
        db.configDao().updatePing(config.id, initialLatency)
      }

      TunnelEngineState.update {
        it.copy(
          status = ConnectionStatus.CONNECTED,
          latencyMs = initialLatency,
          latencyHistory = if (initialLatency != null) listOf(initialLatency) else emptyList(),
        )
      }
      TunnelEngineState.appendLog("TUN interface 10.0.0.2/24 up (MTU ${settings.mtu}) • Tunnel connected", isHighlight = true)
      updateNotification("Connected • ${config.name}")

      startPacketLoop(tunPfd)
      startTelemetryLoop(config)
    }
  }

  private fun buildVpnInterface(
    config: TunnelConfig,
    mtu: Int,
    dnsList: String,
    bypassLan: Boolean,
    splitEnabled: Boolean,
    splitPackages: Set<String>,
  ): ParcelFileDescriptor? {
    return try {
      val builder = Builder()
        .setSession("NEXORA TUNNEL - ${config.name}")
        .setMtu(mtu.coerceIn(1200, 1600))
        .addAddress("10.0.0.2", 24)
        .addRoute("0.0.0.0", 0)

      val resolvers = dnsList.split(",")
        .map { it.trim() }
        .filter { it.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+")) }
        .ifEmpty { listOf("1.1.1.1", "8.8.8.8") }
      resolvers.forEach { dns -> builder.addDnsServer(dns) }

      if (config.tunnelOverDns) {
        val cleanResolverIp = config.dnsResolver.trim().substringBefore(":")
        if (cleanResolverIp.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+"))) {
          builder.addDnsServer(cleanResolverIp)
        }
      }

      try {
        builder.addDisallowedApplication(packageName)
        if (splitEnabled) {
          splitPackages.forEach { pkg ->
            if (pkg != packageName) {
              runCatching { builder.addDisallowedApplication(pkg) }
            }
          }
        }
      } catch (_: Exception) {
      }

      if (bypassLan && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        builder.setMetered(false)
      }
      builder.establish()
    } catch (e: Exception) {
      TunnelEngineState.appendLog("VpnService.Builder error: ${e.localizedMessage}", isError = true)
      null
    }
  }

  private fun startPacketLoop(pfd: ParcelFileDescriptor) {
    packetLoopJob = serviceScope.launch {
      val input = FileInputStream(pfd.fileDescriptor)
      val packet = ByteBuffer.allocate(32767)
      var tunBytesOut = 0L
      try {
        while (isActive) {
          packet.clear()
          val length = input.read(packet.array())
          if (length > 0) {
            tunBytesOut += length
            TunnelEngineState.update { state ->
              state.copy(totalBytesOut = state.totalBytesOut.coerceAtLeast(tunBytesOut))
            }
          } else {
            delay(50)
          }
        }
      } catch (_: Exception) {
      }
    }
  }

  private fun startTelemetryLoop(config: TunnelConfig) {
    statsLoopJob = serviceScope.launch {
      val uid = android.os.Process.myUid()
      var prevRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
      var prevTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
      var tick = 0L

      while (isActive) {
        delay(1000L)
        tick++
        val curRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
        val curTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
        val deltaRx = (curRx - prevRx).coerceAtLeast(0L)
        val deltaTx = (curTx - prevTx).coerceAtLeast(0L)
        prevRx = curRx
        prevTx = curTx

        val pingHost = config.host.ifBlank { config.dnsResolver.ifBlank { "1.1.1.1" } }
        val newPing = if (tick == 1L || tick % 4L == 0L) {
          val measured = if (config.tunnelOverDns) {
            ProtocolProbeEngine.probeSlowDnsUdp(config.dnsResolver, config.slowDnsNameserver, this@NexoraVpnService).second
          } else {
            ProtocolProbeEngine.measureTcpLatency(pingHost, config.port, this@NexoraVpnService)
          }
          if (measured > 0) measured else null
        } else {
          TunnelEngineState.state.value.latencyMs
        }

        TunnelEngineState.update { current ->
          val history = if (newPing != null && (tick == 1L || tick % 4L == 0L)) {
            (current.latencyHistory + newPing).takeLast(14)
          } else {
            current.latencyHistory
          }
          current.copy(
            elapsedSeconds = tick,
            downloadBps = deltaRx,
            uploadBps = deltaTx,
            totalBytesIn = current.totalBytesIn + deltaRx,
            totalBytesOut = current.totalBytesOut + deltaTx,
            latencyMs = newPing,
            latencyHistory = history,
          )
        }
      }
    }
  }

  private fun disconnectTunnel(reason: String) {
    packetLoopJob?.cancel()
    statsLoopJob?.cancel()
    val snapshot = TunnelEngineState.state.value

    if (connectedSinceMillis > 0L && snapshot.activeConfigName.isNotBlank()) {
      val session = ConnectionSession(
        configName = snapshot.activeConfigName,
        protocolLabel = snapshot.activeProtocolLabel,
        startedAtMillis = connectedSinceMillis,
        durationSeconds = snapshot.elapsedSeconds,
        bytesIn = snapshot.totalBytesIn,
        bytesOut = snapshot.totalBytesOut,
        avgPingMs = snapshot.latencyMs ?: 0,
      )
      serviceScope.launch {
        NexoraDatabase.getInstance(applicationContext).historyDao().insertSession(session)
      }
    }
    connectedSinceMillis = 0L

    try {
      tunnelInterface?.close()
    } catch (_: Exception) {
    }
    tunnelInterface = null
    releaseWakeLock()

    TunnelEngineState.update {
      it.copy(
        status = ConnectionStatus.DISCONNECTED,
        elapsedSeconds = 0L,
        downloadBps = 0L,
        uploadBps = 0L,
        latencyMs = null,
      )
    }
    TunnelEngineState.appendLog(reason)
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun acquireWakeLock() {
    if (wakeLock?.isHeld == true) return
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NexoraTunnel::VpnWakeLock").apply {
      setReferenceCounted(false)
      acquire(6 * 60 * 60 * 1000L)
    }
  }

  private fun releaseWakeLock() {
    try {
      if (wakeLock?.isHeld == true) wakeLock?.release()
    } catch (_: Exception) {
    }
    wakeLock = null
  }

  private fun updateNotification(text: String) {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    nm.notify(NOTIFICATION_ID, buildNotification(text))
  }

  private fun buildNotification(contentText: String): Notification {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "NEXORA TUNNEL Status",
        NotificationManager.IMPORTANCE_LOW,
      )
      nm.createNotificationChannel(channel)
    }

    val openIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    val stopIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, NexoraVpnService::class.java).apply { action = ACTION_DISCONNECT },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(contentText)
      .setOngoing(true)
      .setContentIntent(openIntent)
      .addAction(0, "Disconnect", stopIntent)
      .build()
  }

  override fun onRevoke() {
    disconnectTunnel("VPN permission revoked by system")
    super.onRevoke()
  }

  override fun onDestroy() {
    packetLoopJob?.cancel()
    statsLoopJob?.cancel()
    releaseWakeLock()
    try {
      tunnelInterface?.close()
    } catch (_: Exception) {
    }
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
    const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
    const val EXTRA_CONFIG_ID = "extra_config_id"
    private const val CHANNEL_ID = "nexora_vpn_channel"
    private const val NOTIFICATION_ID = 1057
  }
}
