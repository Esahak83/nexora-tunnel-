package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ConnectionSession
import com.example.data.ConnectionStatus
import com.example.data.NexoraDatabase
import com.example.data.ProtocolEngine
import com.example.data.SettingsDataStore
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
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

  private val serviceExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    if (throwable !is CancellationException) {
      failAndStop(throwable.message ?: "VPN engine error (${throwable.javaClass.simpleName})")
    }
  }
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + serviceExceptionHandler)
  private var tunnelInterface: ParcelFileDescriptor? = null
  private var hevBridge: HevTunnelBridge? = null
  private var sshEngine: SshTunnelEngine? = null
  private var v2RayEngine: SingBoxV2RayEngine? = null
  private var connectJob: Job? = null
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
        if (configId.isBlank()) {
          failAndStop("Select a valid configuration first")
          return START_NOT_STICKY
        }
        try {
          val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
          } else {
            0
          }
          ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification("Connecting NEXORA TUNNEL..."),
            fgType,
          )
        } catch (t: Throwable) {
          failAndStop("Unable to start VPN foreground service: ${t.message ?: t.javaClass.simpleName}")
          return START_NOT_STICKY
        }
        launchTunnel(configId)
        return START_NOT_STICKY
      }
      else -> {
        stopSelf()
        return START_NOT_STICKY
      }
    }
  }

  private fun stopAllEngines() {
    runCatching { HotspotProxyBridge.stop() }
    runCatching { hevBridge?.stop() }
    hevBridge = null
    runCatching { tunnelInterface?.close() }
    tunnelInterface = null
    runCatching { sshEngine?.close() }
    sshEngine = null
    runCatching { v2RayEngine?.close() }
    v2RayEngine = null
  }

  private fun failAndStop(errorMsg: String) {
    TunnelEngineState.appendLog(errorMsg, isError = true)
    connectedSinceMillis = 0L
    releaseWakeLock()
    stopAllEngines()
    TunnelEngineState.update {
      it.copy(
        status = ConnectionStatus.DISCONNECTED,
        elapsedSeconds = 0L,
        downloadBps = 0L,
        uploadBps = 0L,
        socksPort = 0,
        latencyMs = null,
        errorMessage = errorMsg,
      )
    }
    runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
    runCatching { stopSelf() }
  }

  private fun launchTunnel(configId: String) {
    connectJob?.cancel()
    statsLoopJob?.cancel()
    stopAllEngines()

    connectJob = serviceScope.launch {
      if (!ProtocolProbeEngine.hasActiveInternetConnection(applicationContext)) {
        failAndStop("No active mobile data or Wi-Fi connection")
        return@launch
      }

      val db = NexoraDatabase.getInstance(applicationContext)
      val settings = SettingsDataStore(applicationContext).settingsFlow.first()
      val allConfigs = db.configDao().getAllConfigsOnce()
      val rawConfig = allConfigs.firstOrNull { it.id == configId }

      if (rawConfig == null) {
        failAndStop("Select a valid configuration first")
        return@launch
      }

      val validationErr = rawConfig.validateForConnect(allConfigs)
      if (validationErr != null) {
        failAndStop(validationErr)
        return@launch
      }

      val config = if (rawConfig.useOfficialServer) {
        TunnelEngineState.appendLog(
          "Resolving live official server for ${rawConfig.name} (${rawConfig.tweakType})...",
        )
        rawConfig.resolveOfficialServer(allConfigs)
      } else {
        rawConfig
      }

      if (config.protocolEngine == ProtocolEngine.OPENVPN.name) {
        failAndStop("OpenVPN native core is not bundled yet — use SSH, SlowDNS, or V2Ray (VLESS/VMess)")
        return@launch
      }

      TunnelEngineState.update {
        it.copy(
          status = ConnectionStatus.CONNECTING,
          activeConfigId = rawConfig.id,
          activeConfigName = rawConfig.name,
          activeProtocolLabel = rawConfig.primarySummaryLabel(),
          elapsedSeconds = 0L,
          downloadBps = 0L,
          uploadBps = 0L,
          totalBytesIn = 0L,
          totalBytesOut = 0L,
          socksPort = 0,
          latencyMs = null,
          latencyHistory = emptyList(),
          errorMessage = null,
        )
      }

      TunnelEngineState.appendLog(
        "Starting ${rawConfig.name} (${rawConfig.primarySummaryLabel()} / ${config.network})",
        isHighlight = true,
      )

      val logSink: (String, Boolean) -> Unit = { msg, isErr ->
        val isConnectPhaseHighlight = !isErr && !msg.contains("Session ended", ignoreCase = true)
        TunnelEngineState.appendLog(msg, isError = isErr, isHighlight = isConnectPhaseHighlight)
      }

      if (settings.splitTunnelMode != "Off" && settings.splitTunnelPackages.isEmpty()) {
        val listType = if (settings.splitTunnelMode == "Exclude") "exclude" else "include"
        failAndStop("Pick at least one app — Split Tunnel $listType list is empty")
        return@launch
      }

      val primaryDns = settings.dnsServers.split(",")
        .map { it.trim() }
        .firstOrNull { it.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+")) }
        ?: "1.1.1.1"

      val connectStartMs = System.currentTimeMillis()
      val socksPort: Int = try {
        when (config.protocolEngine) {
          ProtocolEngine.V2RAY.name -> {
            val engine = SingBoxV2RayEngine(
              context = applicationContext,
              config = config,
              settings = settings,
              vpnService = this@NexoraVpnService,
              onLog = logSink,
            )
            v2RayEngine = engine
            engine.start()
          }
          else -> {
            val engine = SshTunnelEngine(
              config = config,
              vpnService = this@NexoraVpnService,
              fallbackDns = primaryDns,
              onLog = logSink,
            )
            sshEngine = engine
            engine.start()
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (t: Throwable) {
        failAndStop(t.message ?: "Failed to initialize tunnel engine (${t.javaClass.simpleName})")
        return@launch
      }

      val handshakeMs = (System.currentTimeMillis() - connectStartMs).toInt().coerceAtLeast(1)

      if (settings.wakeLock) acquireWakeLock()

      val tunPfd = buildVpnInterface(
        config = config,
        mtu = settings.mtu,
        dnsList = settings.dnsServers,
        bypassLan = settings.bypassLan,
        splitMode = settings.splitTunnelMode,
        splitPackages = settings.splitTunnelPackages,
      )
      if (tunPfd == null) {
        failAndStop("Failed to establish Android TUN interface")
        return@launch
      }

      tunnelInterface = tunPfd

      try {
        val bridge = HevTunnelBridge(applicationContext)
        bridge.start(tunPfd = tunPfd, mtu = settings.mtu, socksPort = socksPort)
        hevBridge = bridge
      } catch (e: Throwable) {
        failAndStop("tun2socks failed: ${e.message}")
        return@launch
      }

      TunnelEngineState.appendLog("Verifying real connectivity through the tunnel...")

      val initialLatency = if (config.tunnelOverDns) {
        sshEngine?.currentDnsttRttMs()?.coerceAtMost(handshakeMs) ?: handshakeMs
      } else {
        handshakeMs
      }
      connectedSinceMillis = System.currentTimeMillis()
      db.configDao().updatePing(config.id, initialLatency)

      TunnelEngineState.update {
        it.copy(
          status = ConnectionStatus.CONNECTED,
          socksPort = socksPort,
          latencyMs = initialLatency,
          latencyHistory = listOf(initialLatency),
          errorMessage = null,
        )
      }
      TunnelEngineState.appendLog(
        "Tunnel connected (${config.name} • 127.0.0.1:$socksPort)",
        isHighlight = true,
      )
      updateNotification("Connected • ${config.name} • 00:00:00")

      startTelemetryLoop(config, settings, socksPort)
      if (config.protocolEngine == ProtocolEngine.V2RAY.name) {
        serviceScope.launch(Dispatchers.IO) {
          delay(1200L)
          var lastResult = probeHttp204OverSocks5Detailed(
            socksPort = socksPort,
            rawTarget = "connectivitycheck.gstatic.com/generate_204",
            useHttps = false,
          )
          if (lastResult.isFailure) {
            delay(1500L)
            lastResult = probeHttp204OverSocks5Detailed(
              socksPort = socksPort,
              rawTarget = "connectivitycheck.gstatic.com/generate_204",
              useHttps = false,
            )
          }
          lastResult
            .onSuccess { probe ->
              TunnelEngineState.appendLog("[Verify] Tunnel traffic OK (${probe.second}, ${probe.first}ms)", isHighlight = true)
            }
            .onFailure { err ->
              TunnelEngineState.appendLog("[Verify] Failed: ${err.message ?: err.javaClass.simpleName}", isError = true)
            }
        }
      }
    }
  }

  private fun buildVpnInterface(
    config: TunnelConfig,
    mtu: Int,
    dnsList: String,
    bypassLan: Boolean,
    splitMode: String,
    splitPackages: Set<String>,
  ): ParcelFileDescriptor? {
    return try {
      val builder = Builder()
        .setSession("NEXORA TUNNEL - ${config.name}")
        .setMtu(mtu.coerceIn(576, 1500))
        .addAddress("10.0.0.2", 24)
        .addRoute("0.0.0.0", 0)

      val resolvers = buildList {
        dnsList.split(",")
          .map { it.trim() }
          .filter { it.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+")) }
          .ifEmpty { listOf("1.1.1.1", "8.8.8.8") }
          .forEach { add(it) }
        if (config.tunnelOverDns) {
          val cleanResolverIp = config.dnsResolver.trim().substringBefore(":")
          if (cleanResolverIp.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+"))) {
            add(cleanResolverIp)
          }
        }
      }.distinct()
      resolvers.forEach { dns -> builder.addDnsServer(dns) }

      try {
        if (splitMode == "Only these" && splitPackages.isNotEmpty()) {
          splitPackages.forEach { pkg ->
            if (pkg != packageName) {
              runCatching { builder.addAllowedApplication(pkg) }
            }
          }
        } else {
          builder.addDisallowedApplication(packageName)
          if (splitMode == "Exclude") {
            splitPackages.forEach { pkg ->
              if (pkg != packageName) {
                runCatching { builder.addDisallowedApplication(pkg) }
              }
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

  private fun startTelemetryLoop(config: TunnelConfig, settings: TunnelSettings, socksPort: Int) {
    val pingInFlight = java.util.concurrent.atomic.AtomicBoolean(false)
    val pingSamples = ArrayDeque<Int>()
    val probeIntervalSec = when (settings.keepalive) {
      "Aggressive" -> 5L
      "Battery Saver" -> 20L
      else -> 10L
    }
    statsLoopJob = serviceScope.launch {
      val uid = android.os.Process.myUid()
      var prevTunRx = 0L
      var prevTunTx = 0L
      var prevUidRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
      var prevUidTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
      var tick = 0L
      var lastActivePingTick = 0L

      while (isActive) {
        delay(1000L)
        tick++

        if (!ProtocolProbeEngine.hasActiveInternetConnection(applicationContext)) {
          disconnectTunnel("Data connection lost — tunnel stopped")
          break
        }

        val activeSsh = sshEngine
        if (activeSsh != null && !activeSsh.isConnected()) {
          disconnectTunnel("SSH tunnel disconnected by remote host")
          break
        }

        val hevStats = hevBridge?.readStatsBytes()
        val socks = activeSsh?.socksServer
        val (deltaRx, deltaTx, totalRx, totalTx) = when {
          socks != null -> {
            val curRx = socks.bytesIn.get()
            val curTx = socks.bytesOut.get()
            val dRx = (curRx - prevTunRx).coerceAtLeast(0L)
            val dTx = (curTx - prevTunTx).coerceAtLeast(0L)
            prevTunRx = curRx
            prevTunTx = curTx
            listOf(dRx, dTx, curRx, curTx)
          }
          hevStats != null && (hevStats.first > 0L || hevStats.second > 0L) -> {
            val curRx = hevStats.first
            val curTx = hevStats.second
            val dRx = (curRx - prevTunRx).coerceAtLeast(0L)
            val dTx = (curTx - prevTunTx).coerceAtLeast(0L)
            prevTunRx = curRx
            prevTunTx = curTx
            listOf(dRx, dTx, curRx, curTx)
          }
          else -> {
            val curRx = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
            val curTx = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
            val dRx = (curRx - prevUidRx).coerceAtLeast(0L)
            val dTx = (curTx - prevUidTx).coerceAtLeast(0L)
            prevUidRx = curRx
            prevUidTx = curTx
            val stateSnap = TunnelEngineState.state.value
            listOf(dRx, dTx, stateSnap.totalBytesIn + dRx, stateSnap.totalBytesOut + dTx)
          }
        }

        val effectiveProbeInterval = if (config.useProxy && deltaRx > 16 * 1024L) {
          probeIntervalSec.coerceAtLeast(30L)
        } else {
          probeIntervalSec
        }
        val shouldProbeNow = settings.pingProbeEnabled &&
          (tick - lastActivePingTick >= effectiveProbeInterval) &&
          pingInFlight.compareAndSet(false, true)
        if (shouldProbeNow) {
          lastActivePingTick = tick
          serviceScope.launch {
            try {
              val httpProbe = probeHttp204OverSocks5(
                socksPort = socksPort,
                rawTarget = settings.pingTarget,
                useHttps = settings.pingProbeHttps,
              )
              val measured = httpProbe?.first ?: if (config.tunnelOverDns) {
                activeSsh?.currentDnsttRttMs() ?: -1
              } else {
                -1
              }
              if (measured > 0) {
                val avgMs = synchronized(pingSamples) {
                  pingSamples.addLast(measured)
                  while (pingSamples.size > 20) pingSamples.removeFirst()
                  pingSamples.average().toInt().coerceAtLeast(1)
                }
                val label = httpProbe?.second ?: "SlowDNS RTT"
                if (settings.pingWriteToLogs) {
                  TunnelEngineState.appendLog("Ping $measured ms (avg $avgMs ms) • $label")
                }
                TunnelEngineState.update { current ->
                  current.copy(
                    latencyMs = measured,
                    latencyHistory = (current.latencyHistory + measured).takeLast(14),
                  )
                }
              }
            } finally {
              pingInFlight.set(false)
            }
          }
        } else if (config.tunnelOverDns && tick % 3L == 0L && activeSsh != null && activeSsh.isConnected()) {
          val liveRtt = activeSsh.currentDnsttRttMs()
          if (liveRtt != null && liveRtt > 0) {
            TunnelEngineState.update { current ->
              current.copy(
                latencyMs = liveRtt,
                latencyHistory = (current.latencyHistory + liveRtt).takeLast(14),
              )
            }
          }
        }

        TunnelEngineState.update { current ->
          current.copy(
            elapsedSeconds = tick,
            downloadBps = deltaRx,
            uploadBps = deltaTx,
            totalBytesIn = totalRx,
            totalBytesOut = totalTx,
          )
        }
        updateNotification("Connected • ${config.name} • ${formatNotificationDuration(tick)}")
      }
    }
  }

  private fun probeHttp204OverSocks5(
    socksPort: Int,
    rawTarget: String,
    useHttps: Boolean,
  ): Pair<Int, String>? = probeHttp204OverSocks5Detailed(socksPort, rawTarget, useHttps).getOrNull()

  private fun probeHttp204OverSocks5Detailed(
    socksPort: Int,
    rawTarget: String,
    useHttps: Boolean,
  ): Result<Pair<Int, String>> {
    if (socksPort <= 0) return Result.failure(IllegalStateException("Invalid local SOCKS5 port"))
    val cleaned = rawTarget.trim()
      .takeIf { it.isNotBlank() && !it.equals("Default", ignoreCase = true) }
      ?: "connectivitycheck.gstatic.com/generate_204"
    val isHttps = cleaned.startsWith("https://", ignoreCase = true) || useHttps
    val withoutScheme = cleaned.removePrefix("https://").removePrefix("http://")
    val hostPortPart = withoutScheme.substringBefore("/")
    val pathPart = "/" + withoutScheme.substringAfter("/", "generate_204").ifBlank { "" }
    val targetHost = hostPortPart.substringBefore(":").ifBlank { "connectivitycheck.gstatic.com" }
    val targetPort = hostPortPart.substringAfter(":", "").toIntOrNull()
      ?: if (isHttps) 443 else 80

    val sock = java.net.Socket()
    return try {
      sock.soTimeout = 7000
      sock.connect(java.net.InetSocketAddress("127.0.0.1", socksPort), 3000)
      val out = sock.getOutputStream()
      val inp = sock.getInputStream()

      // SOCKS5 greeting: VER=5, NMETHODS=1, NO AUTH=0
      out.write(byteArrayOf(0x05, 0x01, 0x00))
      out.flush()
      val greet = ByteArray(2)
      val greetRead = inp.read(greet)
      if (greetRead < 2) return Result.failure(java.io.IOException("SOCKS5 closed on greeting (read=$greetRead)"))
      if (greet[0] != 0x05.toByte() || greet[1] != 0x00.toByte()) {
        return Result.failure(java.io.IOException("SOCKS5 auth rejected (${greet[0]}, ${greet[1]})"))
      }

      // SOCKS5 CONNECT targetHost:targetPort
      val hostBytes = targetHost.toByteArray(Charsets.US_ASCII)
      val req = ByteArray(4 + 1 + hostBytes.size + 2)
      req[0] = 0x05; req[1] = 0x01; req[2] = 0x00; req[3] = 0x03
      req[4] = hostBytes.size.toByte()
      System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
      req[5 + hostBytes.size] = ((targetPort shr 8) and 0xFF).toByte()
      req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
      val t0 = System.currentTimeMillis()
      out.write(req)
      out.flush()

      val rep = ByteArray(10)
      val repRead = inp.read(rep)
      if (repRead < 4) return Result.failure(java.io.IOException("SOCKS5 closed on CONNECT (read=$repRead)"))
      if (rep[1] != 0x00.toByte()) {
        return Result.failure(java.io.IOException("SOCKS5 CONNECT error code=0x${String.format("%02X", rep[1])}"))
      }

      val streamSocket: java.net.Socket = if (isHttps) {
        val sslFactory = javax.net.ssl.SSLSocketFactory.getDefault() as javax.net.ssl.SSLSocketFactory
        (sslFactory.createSocket(sock, targetHost, targetPort, true) as javax.net.ssl.SSLSocket).apply {
          soTimeout = 7000
          startHandshake()
        }
      } else {
        sock
      }
      val httpOut = streamSocket.getOutputStream()
      val httpIn = streamSocket.getInputStream()
      httpOut.write("GET $pathPart HTTP/1.1\r\nHost: $targetHost\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
      httpOut.flush()
      val statusLine = httpIn.bufferedReader().readLine().orEmpty()
      val rtt = (System.currentTimeMillis() - t0).toInt().coerceAtLeast(1)
      if (statusLine.startsWith("HTTP/")) {
        val statusText = statusLine.substringAfter(" ").trim().ifBlank { "204 No Content" }
        Result.success(rtt to statusText)
      } else {
        Result.failure(java.io.IOException("Empty HTTP response from target"))
      }
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      runCatching { sock.close() }
    }
  }

  private fun disconnectTunnel(reason: String) {
    connectJob?.cancel()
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

    stopAllEngines()
    releaseWakeLock()

    TunnelEngineState.update {
      it.copy(
        status = ConnectionStatus.DISCONNECTED,
        elapsedSeconds = 0L,
        downloadBps = 0L,
        uploadBps = 0L,
        socksPort = 0,
        latencyMs = null,
      )
    }
    TunnelEngineState.appendLog(reason, isHighlight = true)
    runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
    runCatching { stopSelf() }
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

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "NEXORA TUNNEL Status",
          NotificationManager.IMPORTANCE_LOW,
        )
        nm.createNotificationChannel(channel)
      }
    }
  }

  private fun formatNotificationDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
  }

  private fun updateNotification(text: String) {
    runCatching {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      nm.notify(NOTIFICATION_ID, buildNotification(text))
    }
  }

  private fun buildNotification(contentText: String): Notification {
    ensureNotificationChannel()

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

    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_vpn_notification)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(contentText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setShowWhen(true)
      .setContentIntent(openIntent)
      .addAction(0, "Disconnect", stopIntent)

    if (connectedSinceMillis > 0L) {
      builder
        .setWhen(connectedSinceMillis)
        .setUsesChronometer(true)
    } else {
      builder.setUsesChronometer(false)
    }

    return builder.build()
  }

  override fun onRevoke() {
    disconnectTunnel("VPN permission revoked by system")
    super.onRevoke()
  }

  override fun onDestroy() {
    connectJob?.cancel()
    statsLoopJob?.cancel()
    releaseWakeLock()
    stopAllEngines()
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
