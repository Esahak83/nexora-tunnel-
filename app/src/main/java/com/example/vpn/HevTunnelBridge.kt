package com.example.vpn

import android.content.Context
import android.os.ParcelFileDescriptor
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import org.amnezia.awg.hevtunnel.TProxyService

/**
 * Bridges Android's VpnService TUN file descriptor into the native
 * `libhev-socks5-tunnel.so` (`org.amnezia.awg.hevtunnel.TProxyService`)
 * tun2socks engine, routing device IP packets into a local SOCKS5 proxy.
 */
class HevTunnelBridge(
  private val context: Context,
) {
  private val running = AtomicBoolean(false)
  private var configFile: File? = null

  fun start(tunPfd: ParcelFileDescriptor, mtu: Int, socksPort: Int) {
    if (running.getAndSet(true)) return

    val safeMtu = mtu.coerceIn(1200, 1600)
    val yml = buildString {
      appendLine("tunnel:")
      appendLine("  name: tun0")
      appendLine("  mtu: $safeMtu")
      appendLine("  ipv4: 10.0.0.2")
      appendLine("socks5:")
      appendLine("  port: $socksPort")
      appendLine("  address: 127.0.0.1")
      appendLine("  udp: 'udp'")
      appendLine("misc:")
      appendLine("  task-stack-size: 81920")
      appendLine("  connect-timeout: 30000")
      appendLine("  read-write-timeout: 60000")
      appendLine("  log-level: warn")
    }
    val file = File(context.cacheDir, "nexora_hevtunnel.yml")
    file.writeText(yml)
    configFile = file

    try {
      TProxyService.TProxyStartService(file.absolutePath, tunPfd.fd)
    } catch (t: Throwable) {
      running.set(false)
      throw t
    }
  }

  /**
   * Returns (rxBytes, txBytes) reported by native hev-socks5-tunnel stats, or null if unavailable.
   */
  fun readStatsBytes(): Pair<Long, Long>? {
    if (!running.get()) return null
    return try {
      val stats = TProxyService.TProxyGetStats()
      if (stats != null && stats.size >= 4) {
        val txBytes = stats[1].coerceAtLeast(0L)
        val rxBytes = stats[3].coerceAtLeast(0L)
        rxBytes to txBytes
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  fun stop() {
    if (!running.getAndSet(false)) return
    runCatching { TProxyService.TProxyStopService() }
    runCatching { configFile?.delete() }
    configFile = null
  }
}
