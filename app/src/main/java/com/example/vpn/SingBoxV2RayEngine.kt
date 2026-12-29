package com.example.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.VpnService
import com.example.data.RouteAction
import com.example.data.TunnelConfig
import com.example.data.TunnelSettings
import io.nekohasekai.libbox.CommandServer
import io.nekohasekai.libbox.CommandServerHandler
import io.nekohasekai.libbox.ConnectionOwner
import io.nekohasekai.libbox.InterfaceUpdateListener
import io.nekohasekai.libbox.Libbox
import io.nekohasekai.libbox.LocalDNSTransport
import io.nekohasekai.libbox.NetworkInterface
import io.nekohasekai.libbox.NetworkInterfaceIterator
import io.nekohasekai.libbox.Notification
import io.nekohasekai.libbox.OverrideOptions
import io.nekohasekai.libbox.PlatformInterface
import io.nekohasekai.libbox.SetupOptions
import io.nekohasekai.libbox.StringIterator
import io.nekohasekai.libbox.SystemProxyStatus
import io.nekohasekai.libbox.TunOptions
import io.nekohasekai.libbox.WIFIState
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject

/**
 * Real V2Ray / Xray (VLESS / VMess / Trojan) engine powered by sing-box (`io.nekohasekai.libbox`).
 * Starts a local SOCKS5 inbound on 127.0.0.1:<socksPort> which is consumed by
 * `hev-socks5-tunnel` attached to Android's TUN interface, and protects all
 * outbound sockets via [VpnService.protect].
 * Supports chained upstream HTTP CONNECT proxies with custom headers via [HttpConnectProxyRelay].
 */
class SingBoxV2RayEngine(
  private val context: Context,
  private val config: TunnelConfig,
  private val settings: TunnelSettings = TunnelSettings(),
  private val vpnService: VpnService?,
  private val onLog: (String, Boolean) -> Unit = { _, _ -> },
) : Closeable {

  private var dnsttClient: DnsttSlowDnsClient? = null
  private var proxyRelay: HttpConnectProxyRelay? = null
  private var commandServer: CommandServer? = null
  private var logTailThread: Thread? = null
  private val engineRunning = AtomicBoolean(false)
  private var isLoopbackOutbound: Boolean = false

  var socksPort: Int = 0
    private set

  @Throws(IOException::class)
  fun start(): Int {
    ensureLibboxSetup(context)

    val effectiveHost: String
    val effectivePort: Int
    val rawTargetHost = config.host.trim()
    val rawTargetPort = config.port.coerceIn(1, 65535)
    val cleanProxyHost = config.proxyHost.trim().let { raw ->
      if (raw.equals("[Default]", ignoreCase = true)) rawTargetHost else raw
    }

    if (config.tunnelOverDns) {
      onLog("[V2Ray] Starting DNSTT SlowDNS transport (${config.slowDnsNameserver})...", false)
      val dnstt = DnsttSlowDnsClient(
        resolverHostPort = config.dnsResolver.ifBlank { "1.1.1.1:53" },
        tunnelDomain = config.slowDnsNameserver.trim(),
        publicKeyHex = config.slowDnsPublicKey.trim(),
        vpnService = vpnService,
        onLog = onLog,
      )
      dnsttClient = dnstt
      effectivePort = dnstt.startAndHandshake(16_000L)
      effectiveHost = "127.0.0.1"
      onLog("[V2Ray] DNSTT active on 127.0.0.1:$effectivePort", false)
    } else if (config.useProxy && cleanProxyHost.isNotBlank()) {
      val effectiveSni = config.sni.trim().ifBlank { rawTargetHost }
      val relay = HttpConnectProxyRelay(
        proxyHost = cleanProxyHost,
        proxyPort = config.proxyPort.coerceIn(1, 65535),
        targetHost = rawTargetHost,
        targetPort = rawTargetPort,
        sniHost = effectiveSni,
        headersJson = config.proxyHeadersJson,
        customPayload = config.customPayload,
        useCustomPayload = config.useCustomPayload,
        vpnService = vpnService,
        onLog = onLog,
      )
      proxyRelay = relay
      effectivePort = relay.start()
      effectiveHost = "127.0.0.1"
    } else {
      if (config.useCustomPayload && config.customPayload.trimStart().startsWith("CONNECT", ignoreCase = true)) {
        onLog("[V2Ray] Warning: Custom CONNECT payload is ignored while Use Proxy is OFF — turn ON Use Proxy with Proxy IP & Port", true)
      }
      effectiveHost = rawTargetHost
      effectivePort = rawTargetPort
    }
    isLoopbackOutbound = (effectiveHost == "127.0.0.1" || effectiveHost.equals("localhost", ignoreCase = true))

    onLog(
      "[V2Ray] Profile: ${config.subProtocol} ${rawTargetHost}:${rawTargetPort} • sec=${config.security} • sni=${config.sni.ifBlank { rawTargetHost }} • insecure=${config.allowInsecure} • alpn=${config.alpn.ifBlank { "auto" }} • fp=${config.tlsFingerprint.ifBlank { "none" }}",
      false,
    )

    val logFile = File(context.cacheDir, "singbox_live.log").apply {
      runCatching { delete() }
      runCatching { createNewFile() }
    }

    val freePort = allocateFreeLocalPort()
    val tunedJson = buildSingBoxJson(effectiveHost, effectivePort, freePort, includeTunables = true, includeSniffAndQuicBlock = true, logFilePath = logFile.absolutePath)
    val configJson = try {
      Libbox.checkConfig(tunedJson)
      tunedJson
    } catch (e1: Exception) {
      onLog("[sing-box] Tuned config fallback: ${e1.message}", false)
      val baseSniffJson = buildSingBoxJson(effectiveHost, effectivePort, freePort, includeTunables = false, includeSniffAndQuicBlock = true, logFilePath = logFile.absolutePath)
      try {
        Libbox.checkConfig(baseSniffJson)
        baseSniffJson
      } catch (e2: Exception) {
        onLog("[sing-box] Base sniff config fallback: ${e2.message}", false)
        val minimalJson = buildSingBoxJson(effectiveHost, effectivePort, freePort, includeTunables = false, includeSniffAndQuicBlock = false, logFilePath = null)
        try {
          Libbox.checkConfig(minimalJson)
          minimalJson
        } catch (e3: Exception) {
          close()
          throw IOException("Invalid V2Ray config: ${e3.message}", e3)
        }
      }
    }

    val handler = object : CommandServerHandler {
      override fun getSystemProxyStatus(): SystemProxyStatus {
        return SystemProxyStatus().apply {
          available = false
          enabled = false
        }
      }

      override fun serviceReload() {}
      override fun serviceStop() {}
      override fun setSystemProxyEnabled(enabled: Boolean) {}

      override fun writeDebugMessage(message: String) {
        val clean = message.trim()
        if (clean.isNotEmpty()) {
          val isErr = clean.contains("ERROR", true) || clean.contains("FATAL", true)
          onLog("[sing-box] $clean", isErr)
        }
      }
    }

    val platform = NexoraPlatformInterface()

    try {
      engineRunning.set(true)
      startLogTailer(logFile)
      val server = Libbox.newCommandServer(handler, platform)
      server.start()
      server.startOrReloadService(configJson, OverrideOptions())
      commandServer = server
      socksPort = freePort
      onLog("[V2Ray] sing-box ${Libbox.version()} running (${config.subProtocol} -> 127.0.0.1:$freePort)", false)
      return freePort
    } catch (e: Exception) {
      close()
      throw IOException("Failed to start V2Ray core: ${e.message}", e)
    }
  }

  private fun startLogTailer(logFile: File) {
    val thread = Thread {
      var offset = 0L
      var emittedLines = 0
      var eofNoticeCount = 0
      while (engineRunning.get() && !Thread.currentThread().isInterrupted && emittedLines < 80) {
        try {
          if (logFile.exists() && logFile.length() > offset) {
            java.io.RandomAccessFile(logFile, "r").use { raf ->
              raf.seek(offset)
              var line = raf.readLine()
              while (line != null && emittedLines < 80) {
                val clean = line.trim()
                if (clean.isNotEmpty()) {
                  val isBenignNoise = clean.contains("NOERROR", ignoreCase = true) ||
                    clean.contains("outbound/block[block]: operation not permitted", ignoreCase = true)
                  if (!isBenignNoise) {
                    val isProxyEof = clean.contains("connection download closed: unexpected EOF", ignoreCase = true)
                    if (isProxyEof) {
                      eofNoticeCount++
                      if (eofNoticeCount <= 2) {
                        onLog("[Proxy] Upstream closed a stream (~4-5s proxy cap); auto-resuming next video chunk", false)
                        emittedLines++
                      }
                    } else {
                      val isErr = clean.contains("FATAL", ignoreCase = true) ||
                        Regex("\\bERROR\\b").containsMatchIn(clean)
                      if (isErr || clean.contains("WARN", ignoreCase = true)) {
                        onLog("[sing-box] $clean", isErr)
                        emittedLines++
                      }
                    }
                  }
                }
                line = raf.readLine()
              }
              offset = raf.filePointer
            }
          }
          Thread.sleep(250L)
        } catch (_: InterruptedException) {
          break
        } catch (_: Exception) {
          break
        }
      }
    }.apply {
      isDaemon = true
      name = "NexoraSingBoxLogTail"
    }
    logTailThread = thread
    thread.start()
  }

  private fun buildSingBoxJson(
    targetHost: String,
    targetPort: Int,
    localSocksPort: Int,
    includeTunables: Boolean,
    includeSniffAndQuicBlock: Boolean,
    logFilePath: String? = null,
  ): String {
    val isTrojan = config.subProtocol.equals("TROJAN", ignoreCase = true)
    val isVmess = config.subProtocol.equals("VMESS", ignoreCase = true)
    val outbound = JSONObject().apply {
      put("type", when {
        isTrojan -> "trojan"
        isVmess -> "vmess"
        else -> "vless"
      })
      put("tag", "proxy")
      put("server", targetHost)
      put("server_port", targetPort)
      when {
        isTrojan -> {
          put("password", config.sshPassword.trim().ifBlank { config.uuid.trim() })
        }
        isVmess -> {
          put("uuid", config.uuid.trim())
          put("security", "auto")
          put("alter_id", 0)
        }
        else -> {
          put("uuid", config.uuid.trim())
          if (config.flow.isNotBlank()) {
            put("flow", config.flow.trim())
          }
        }
      }

      val sec = config.security.trim().uppercase()
      if (sec == "TLS" || sec == "SSL" || sec == "REALITY") {
        val sniHost = config.sni.trim().ifBlank { config.host.trim().ifBlank { targetHost } }
        val alpnItems = config.alpn.split(',')
          .map { it.trim() }
          .filter { it.isNotEmpty() }
        val fp = config.tlsFingerprint.trim().lowercase()
        put(
          "tls",
          JSONObject().apply {
            put("enabled", true)
            put("server_name", sniHost)
            put("insecure", config.allowInsecure)
            if (alpnItems.isNotEmpty()) {
              put("alpn", JSONArray(alpnItems))
            }
            if (includeTunables && settings.tlsFragmentation && !config.useProxy) {
              put("fragment", true)
            }
            if (fp.isNotBlank() && fp != "none") {
              put(
                "utls",
                JSONObject().apply {
                  put("enabled", true)
                  put("fingerprint", fp)
                },
              )
            }
          },
        )
      }

      if (includeTunables && config.useProxy) {
        put("tcp_keep_alive", "10s")
        put("tcp_keep_alive_interval", "5s")
      }

      if (includeTunables && settings.connectionMux && !isTrojan && !config.useProxy) {
        put(
          "multiplex",
          JSONObject().apply {
            put("enabled", true)
            put("protocol", "h2mux")
            put("max_connections", 4)
          },
        )
      }

      val net = config.network.trim().uppercase()
      val wsHost = config.sni.trim().ifBlank { config.host.trim().ifBlank { targetHost } }
      when (net) {
        "WS" -> put(
          "transport",
          JSONObject().apply {
            put("type", "ws")
            put("path", "/")
            put("headers", JSONObject().apply { put("Host", wsHost) })
          },
        )
        "GRPC" -> put(
          "transport",
          JSONObject().apply {
            put("type", "grpc")
            put("service_name", "GunService")
          },
        )
        "HTTP", "H2" -> put(
          "transport",
          JSONObject().apply {
            put("type", "http")
            put("host", JSONArray().put(wsHost))
            put("path", "/")
          },
        )
      }
    }

    val root = JSONObject().apply {
      put(
        "log",
        JSONObject().apply {
          put("level", "warn")
          put("timestamp", false)
          if (!logFilePath.isNullOrBlank()) {
            put("output", logFilePath)
          }
        },
      )
      put(
        "dns",
        JSONObject().apply {
          val servers = JSONArray().put(
            JSONObject().apply {
              put("tag", "dns-remote")
              put("address", "tcp://1.1.1.1")
              put("detour", "proxy")
            },
          )
          if (!config.useProxy) {
            servers.put(
              JSONObject().apply {
                put("tag", "dns-direct")
                put("address", "1.1.1.1")
                put("detour", "direct")
              },
            )
          }
          put("servers", servers)
          if (!config.useProxy) {
            put(
              "rules",
              JSONArray().put(
                JSONObject().apply {
                  put("outbound", "any")
                  put("server", "dns-direct")
                },
              ),
            )
          }
          put("final", "dns-remote")
          if (includeTunables) {
            put("strategy", "ipv4_only")
            put("independent_cache", true)
            put("reverse_mapping", true)
          }
        },
      )
      put(
        "inbounds",
        JSONArray().put(
          JSONObject().apply {
            put("type", "socks")
            put("tag", "socks-in")
            put("listen", "127.0.0.1")
            put("listen_port", localSocksPort)
            if (includeSniffAndQuicBlock) {
              put("sniff", true)
              put("sniff_override_destination", false)
            }
          },
        ),
      )
      put(
        "outbounds",
        JSONArray()
          .put(outbound)
          .put(
            JSONObject().apply {
              put("type", "direct")
              put("tag", "direct")
            },
          )
          .put(
            JSONObject().apply {
              put("type", "block")
              put("tag", "block")
            },
          )
          .put(
            JSONObject().apply {
              put("type", "dns")
              put("tag", "dns-out")
            },
          ),
      )

      val routeRulesArray = JSONArray().apply {
        put(
          JSONObject().apply {
            put("protocol", "dns")
            put("outbound", "dns-out")
          },
        )
        put(
          JSONObject().apply {
            put("port", JSONArray().put(53))
            put("outbound", "dns-out")
          },
        )
        if (includeSniffAndQuicBlock && (isTrojan || config.useProxy)) {
          // Force YouTube/Chrome/Meta apps off stalling HTTP/3 QUIC (UDP:443) onto fast TCP HTTPS.
          put(
            JSONObject().apply {
              put("network", "udp")
              put("port", JSONArray().put(443))
              if (includeTunables) {
                put("action", "reject")
                put("method", "drop")
              } else {
                put("outbound", "block")
              }
            },
          )
        }
        val sanitized = settings.routeRules
          .map { it.copy(match = it.match.trim()) }
          .filter {
            it.match.isNotBlank() &&
              !it.match.startsWith("geosite:", ignoreCase = true) &&
              !it.match.startsWith("geoip:", ignoreCase = true)
          }
        val ipCidrRegex = Regex("^([0-9a-fA-F:.]+)(/\\d{1,3})?$")
        val domainRules = sanitized.filter { !ipCidrRegex.matches(it.match) || (!it.match.contains(":") && it.match.any(Char::isLetter)) }
        val ipRules = sanitized.filter { it !in domainRules }

        domainRules.groupBy { it.action }.forEach { (action, group) ->
          val tag = if (action == RouteAction.BLOCK) "block" else "direct"
          put(
            JSONObject().apply {
              put("domain_suffix", JSONArray(group.map { it.match.removePrefix("*.") }))
              put("outbound", tag)
            },
          )
        }
        ipRules.groupBy { it.action }.forEach { (action, group) ->
          val tag = if (action == RouteAction.BLOCK) "block" else "direct"
          put(
            JSONObject().apply {
              put(
                "ip_cidr",
                JSONArray(
                  group.map { rule ->
                    val m = rule.match
                    when {
                      m.contains("/") -> m
                      m.contains(":") -> "$m/128"
                      else -> "$m/32"
                    }
                  },
                ),
              )
              put("outbound", tag)
            },
          )
        }
      }

      put(
        "route",
        JSONObject().apply {
          put("auto_detect_interface", !isLoopbackOutbound)
          put("rules", routeRulesArray)
          put("final", "proxy")
        },
      )
    }
    return root.toString()
  }

  private fun allocateFreeLocalPort(): Int {
    return try {
      ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
    } catch (_: Exception) {
      10808
    }
  }

  override fun close() {
    engineRunning.set(false)
    runCatching { logTailThread?.interrupt() }
    logTailThread = null
    runCatching { commandServer?.closeService() }
    runCatching { commandServer?.close() }
    commandServer = null
    runCatching { proxyRelay?.close() }
    proxyRelay = null
    runCatching { dnsttClient?.close() }
    dnsttClient = null
  }

  private inner class NexoraPlatformInterface : PlatformInterface {
    override fun autoDetectInterfaceControl(fd: Int) {
      if (!isLoopbackOutbound && fd > 0) {
        vpnService?.protect(fd)
      }
    }

    override fun clearDNSCache() {}

    override fun closeDefaultInterfaceMonitor(listener: InterfaceUpdateListener) {}

    override fun findConnectionOwner(
      ipProtocol: Int,
      sourceAddress: String,
      sourcePort: Int,
      destinationAddress: String,
      destinationPort: Int,
    ): ConnectionOwner = ConnectionOwner()

    override fun getInterfaces(): NetworkInterfaceIterator {
      return object : NetworkInterfaceIterator {
        override fun hasNext(): Boolean = false
        override fun next(): NetworkInterface = NetworkInterface()
      }
    }

    override fun includeAllNetworks(): Boolean = false

    override fun localDNSTransport(): LocalDNSTransport? = null

    override fun openTun(options: TunOptions): Int = -1

    override fun readWIFIState(): WIFIState? = null

    override fun sendNotification(notification: Notification) {}

    override fun startDefaultInterfaceMonitor(listener: InterfaceUpdateListener) {
      if (isLoopbackOutbound) return
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val activeIf = cm?.activeNetwork?.let { cm.getLinkProperties(it)?.interfaceName }.orEmpty()
      if (activeIf.isNotEmpty()) {
        val ifIndex = runCatching { java.net.NetworkInterface.getByName(activeIf)?.index ?: 0 }.getOrDefault(0)
        if (ifIndex > 0) {
          runCatching { listener.updateDefaultInterface(activeIf, ifIndex, false, false) }
        }
      }
    }

    override fun systemCertificates(): StringIterator {
      return object : StringIterator {
        override fun hasNext(): Boolean = false
        override fun next(): String = ""
        override fun len(): Int = 0
      }
    }

    override fun underNetworkExtension(): Boolean = false

    override fun usePlatformAutoDetectInterfaceControl(): Boolean = !isLoopbackOutbound

    override fun useProcFS(): Boolean = false
  }

  companion object {
    private val setupDone = AtomicBoolean(false)

    private fun ensureLibboxSetup(context: Context) {
      if (setupDone.get()) return
      val baseDir = File(context.filesDir, "singbox").apply { mkdirs() }
      val workDir = File(context.filesDir, "singbox/work").apply { mkdirs() }
      val tmpDir = File(context.cacheDir, "singbox_tmp").apply { mkdirs() }
      val opts = SetupOptions().apply {
        basePath = baseDir.absolutePath
        workingPath = workDir.absolutePath
        tempPath = tmpDir.absolutePath
        fixAndroidStack = true
        logMaxLines = 200
      }
      Libbox.setup(opts)
      setupDone.set(true)
    }
  }
}
