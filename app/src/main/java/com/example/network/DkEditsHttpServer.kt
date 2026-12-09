package com.example.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets

data class ServerState(
  val isRunning: Boolean = false,
  val port: Int = 8080,
  val enforceGlobalAuth: Boolean = false,
  val startedAtMs: Long = 0L,
  val totalRequests: Int = 0,
  val lastError: String? = null,
) {
  val baseUrl: String get() = "http://127.0.0.1:$port"
}

class DkEditsHttpServer(
  private val router: DkEditsRouter,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var serverSocket: ServerSocket? = null
  private var acceptJob: Job? = null

  private val _state = MutableStateFlow(ServerState())
  val state: StateFlow<ServerState> = _state.asStateFlow()

  fun start(port: Int = _state.value.port) {
    stop()
    try {
      val socket = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress("127.0.0.1", port))
      }
      serverSocket = socket
      val startedAt = System.currentTimeMillis()
      _state.update {
        it.copy(
          isRunning = true,
          port = socket.localPort,
          startedAtMs = startedAt,
          lastError = null,
        )
      }
      acceptJob = scope.launch {
        while (isActive && !socket.isClosed) {
          try {
            val client = socket.accept()
            launch { handleClient(client) }
          } catch (_: Exception) {
            if (socket.isClosed) break
          }
        }
      }
    } catch (e: Exception) {
      _state.update {
        it.copy(
          isRunning = false,
          lastError = e.message ?: "Failed to bind port $port",
        )
      }
    }
  }

  fun stop() {
    acceptJob?.cancel()
    acceptJob = null
    try {
      serverSocket?.close()
    } catch (_: Exception) {
    }
    serverSocket = null
    _state.update { it.copy(isRunning = false) }
  }

  fun setPort(port: Int) {
    val wasRunning = _state.value.isRunning
    _state.update { it.copy(port = port, lastError = null) }
    if (wasRunning) {
      start(port)
    }
  }

  fun setEnforceGlobalAuth(enabled: Boolean) {
    _state.update { it.copy(enforceGlobalAuth = enabled) }
  }

  private suspend fun handleClient(socket: Socket) {
    socket.use { client ->
      client.soTimeout = 5000
      val input = BufferedInputStream(client.getInputStream())
      val headerBytes = readHeaderBlock(input) ?: return
      val headerText = String(headerBytes, StandardCharsets.UTF_8)
      val lines = headerText.split("\r\n")
      if (lines.isEmpty()) return

      val requestLine = lines.first().split(" ")
      if (requestLine.size < 2) return
      val method = requestLine[0].trim()
      val target = requestLine[1].trim()

      val headers = mutableMapOf<String, String>()
      for (i in 1 until lines.size) {
        val line = lines[i]
        val colonIdx = line.indexOf(':')
        if (colonIdx > 0) {
          val key = line.substring(0, colonIdx).trim().lowercase()
          val value = line.substring(colonIdx + 1).trim()
          headers[key] = value
        }
      }

      val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 1_048_576) ?: 0
      val body = if (contentLength > 0) {
        val buf = ByteArray(contentLength)
        var readTotal = 0
        while (readTotal < contentLength) {
          val n = input.read(buf, readTotal, contentLength - readTotal)
          if (n <= 0) break
          readTotal += n
        }
        String(buf, 0, readTotal, StandardCharsets.UTF_8)
      } else {
        ""
      }

      val current = _state.value
      val clientIp = client.inetAddress?.hostAddress ?: "127.0.0.1"
      val response = router.handleRequest(
        method = method,
        rawTarget = target,
        headers = headers,
        body = body,
        clientIp = clientIp,
        serverStartTimeMs = current.startedAtMs,
        enforceGlobalAuth = current.enforceGlobalAuth,
      )
      _state.update { it.copy(totalRequests = it.totalRequests + 1) }

      val bodyBytes = response.body.toByteArray(StandardCharsets.UTF_8)
      val rawResponseHeader = buildString {
        append("HTTP/1.1 ${response.statusCode} ${response.statusText}\r\n")
        append("Content-Type: ${response.contentType}\r\n")
        append("Content-Length: ${bodyBytes.size}\r\n")
        append("Server: DK-Edits-API/1.4.0\r\n")
        append("Access-Control-Allow-Origin: *\r\n")
        append("Access-Control-Allow-Headers: Content-Type, X-API-Key, Authorization\r\n")
        append("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS\r\n")
        append("Connection: close\r\n\r\n")
      }
      val out = client.getOutputStream()
      out.write(rawResponseHeader.toByteArray(StandardCharsets.US_ASCII))
      if (bodyBytes.isNotEmpty()) {
        out.write(bodyBytes)
      }
      out.flush()
    }
  }

  private fun readHeaderBlock(input: InputStream): ByteArray? {
    val buffer = ByteArrayOutputStream()
    var prev3 = 0
    var prev2 = 0
    var prev1 = 0
    var count = 0
    while (count < 32_768) {
      val b = input.read()
      if (b == -1) break
      buffer.write(b)
      count++
      if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
        return buffer.toByteArray()
      }
      prev3 = prev2
      prev2 = prev1
      prev1 = b
    }
    return if (buffer.size() > 0) buffer.toByteArray() else null
  }
}
