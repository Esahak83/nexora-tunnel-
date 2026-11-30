package com.example.vpn

import com.example.data.ConnectionStatus
import com.example.data.LogEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TunnelRuntimeState(
  val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
  val activeConfigId: String = "",
  val activeConfigName: String = "",
  val activeProtocolLabel: String = "",
  val elapsedSeconds: Long = 0L,
  val downloadBps: Long = 0L,
  val uploadBps: Long = 0L,
  val totalBytesIn: Long = 0L,
  val totalBytesOut: Long = 0L,
  val socksPort: Int = 0,
  val latencyMs: Int? = null,
  val latencyHistory: List<Int> = emptyList(),
  val logs: List<LogEntry> = listOf(
    LogEntry(timestamp = currentTimeLabel(), message = "Tunnel ready • waiting to connect")
  ),
  val errorMessage: String? = null,
)

object TunnelEngineState {
  private val _state = MutableStateFlow(TunnelRuntimeState())
  val state: StateFlow<TunnelRuntimeState> = _state.asStateFlow()

  fun update(transform: (TunnelRuntimeState) -> TunnelRuntimeState) {
    _state.update(transform)
  }

  fun appendLog(message: String, isError: Boolean = false, isHighlight: Boolean = false) {
    val entry = LogEntry(
      timestamp = currentTimeLabel(),
      message = message,
      isError = isError,
      isHighlight = isHighlight,
    )
    _state.update { current ->
      val trimmed = (current.logs + entry).takeLast(250)
      current.copy(logs = trimmed)
    }
  }

  fun clearLogs() {
    _state.update { it.copy(logs = emptyList()) }
  }
}

private fun currentTimeLabel(): String {
  return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
