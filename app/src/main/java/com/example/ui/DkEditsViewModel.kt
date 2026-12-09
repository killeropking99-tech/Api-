package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.DkEditsDatabase
import com.example.data.local.EditPresetEntity
import com.example.data.local.RenderJobEntity
import com.example.data.local.RequestLogEntity
import com.example.data.repository.DkEditsRepository
import com.example.network.DkEditsApiClient
import com.example.network.DkEditsHttpServer
import com.example.network.DkEditsRouter
import com.example.network.LiveHttpResult
import com.example.network.ServerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TesterUiState(
  val method: String = "GET",
  val targetInput: String = "/v1/health",
  val requestBody: String = "",
  val useApiKey: Boolean = true,
  val selectedApiKeyValue: String = "",
  val isExecuting: Boolean = false,
  val lastResult: LiveHttpResult? = null,
  val curlSnippet: String = "",
  val kotlinSnippet: String = "",
)

class DkEditsViewModel(application: Application) : AndroidViewModel(application) {
  private val database = DkEditsDatabase.getInstance(application)
  private val repository = DkEditsRepository(database.dkEditsDao())
  private val router = DkEditsRouter(repository)
  private val httpServer = DkEditsHttpServer(router)
  private val apiClient = DkEditsApiClient()

  val serverState: StateFlow<ServerState> = httpServer.state

  private val _endpointMethodFilter = MutableStateFlow("ALL")
  val endpointMethodFilter: StateFlow<String> = _endpointMethodFilter.asStateFlow()

  private val _endpointSearchQuery = MutableStateFlow("")
  val endpointSearchQuery: StateFlow<String> = _endpointSearchQuery.asStateFlow()

  val allEndpoints: StateFlow<List<ApiEndpointEntity>> = repository.endpoints.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val filteredEndpoints: StateFlow<List<ApiEndpointEntity>> = combine(
    allEndpoints,
    _endpointMethodFilter,
    _endpointSearchQuery,
  ) { list, methodFilter, query ->
    val q = query.trim()
    list.filter { ep ->
      val methodOk = methodFilter == "ALL" || ep.method.equals(methodFilter, ignoreCase = true)
      val queryOk = q.isEmpty() ||
        ep.path.contains(q, ignoreCase = true) ||
        ep.title.contains(q, ignoreCase = true) ||
        ep.category.contains(q, ignoreCase = true)
      methodOk && queryOk
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val presets: StateFlow<List<EditPresetEntity>> = repository.presets.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val renderJobs: StateFlow<List<RenderJobEntity>> = repository.renderJobs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val apiKeys: StateFlow<List<ApiKeyEntity>> = repository.apiKeys.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val requestLogs: StateFlow<List<RequestLogEntity>> = repository.requestLogs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  private val _testerState = MutableStateFlow(TesterUiState())
  val testerState: StateFlow<TesterUiState> = _testerState.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      httpServer.start(8080)
      refreshSnippets()
    }
    viewModelScope.launch {
      apiKeys.collect { keys ->
        val currentKey = _testerState.value.selectedApiKeyValue
        if (currentKey.isBlank()) {
          val firstActive = keys.firstOrNull { it.isActive }
          if (firstActive != null) {
            _testerState.update { it.copy(selectedApiKeyValue = firstActive.keyValue) }
            refreshSnippets()
          }
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    httpServer.stop()
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  // Server controls
  fun toggleServer() {
    if (serverState.value.isRunning) {
      httpServer.stop()
      showMessage("DK Edits API server stopped")
    } else {
      httpServer.start(serverState.value.port)
      showMessage("DK Edits API live on ${serverState.value.baseUrl}")
    }
  }

  fun changePort(port: Int) {
    httpServer.setPort(port)
    refreshSnippets()
    showMessage("Gateway port updated to $port")
  }

  fun toggleGlobalAuth(enabled: Boolean) {
    httpServer.setEnforceGlobalAuth(enabled)
  }

  // Endpoint filtering & CRUD
  fun setEndpointMethodFilter(method: String) {
    _endpointMethodFilter.value = method
  }

  fun setEndpointSearchQuery(query: String) {
    _endpointSearchQuery.value = query
  }

  fun createCustomEndpoint(
    method: String,
    rawPath: String,
    title: String,
    description: String,
    statusCode: Int,
    responseTemplate: String,
    requiresAuth: Boolean,
  ) {
    val cleanPath = rawPath.trim().let { if (it.startsWith("/")) it else "/$it" }
    if (cleanPath == "/") {
      showMessage("Provide a valid endpoint path like /v1/filters")
      return
    }
    viewModelScope.launch {
      repository.saveEndpoint(
        ApiEndpointEntity(
          method = method.uppercase(),
          path = cleanPath,
          title = title.trim().ifEmpty { "$method $cleanPath" },
          description = description.trim().ifEmpty { "Custom DK Edits API route" },
          category = "Custom",
          statusCode = statusCode.coerceIn(200, 599),
          sampleRequestBody = if (method.uppercase() in listOf("POST", "PUT")) "{\n  \"sample\": true\n}" else "",
          responseTemplate = responseTemplate.ifBlank { "{\n  \"ok\": true,\n  \"route\": \"$cleanPath\"\n}" },
          isBuiltIn = false,
          requiresAuth = requiresAuth,
          isEnabled = true,
        ),
      )
      showMessage("Created route ${method.uppercase()} $cleanPath")
    }
  }

  fun toggleEndpointAuth(endpoint: ApiEndpointEntity) {
    viewModelScope.launch {
      repository.updateEndpoint(endpoint.copy(requiresAuth = !endpoint.requiresAuth))
    }
  }

  fun toggleEndpointEnabled(endpoint: ApiEndpointEntity) {
    viewModelScope.launch {
      repository.updateEndpoint(endpoint.copy(isEnabled = !endpoint.isEnabled))
    }
  }

  fun deleteCustomEndpoint(id: Long) {
    viewModelScope.launch {
      repository.deleteCustomEndpoint(id)
      showMessage("Custom endpoint removed")
    }
  }

  // Playground / Tester
  fun loadEndpointIntoTester(endpoint: ApiEndpointEntity) {
    val resolvedPath = endpoint.path.replace("{id}", "preset_cyber_neon")
    _testerState.update {
      it.copy(
        method = endpoint.method,
        targetInput = resolvedPath,
        requestBody = endpoint.sampleRequestBody,
        useApiKey = endpoint.requiresAuth || serverState.value.enforceGlobalAuth || it.useApiKey,
      )
    }
    refreshSnippets()
  }

  fun updateTesterMethod(method: String) {
    _testerState.update { it.copy(method = method.uppercase()) }
    refreshSnippets()
  }

  fun updateTesterTarget(target: String) {
    _testerState.update { it.copy(targetInput = target) }
    refreshSnippets()
  }

  fun updateTesterBody(body: String) {
    _testerState.update { it.copy(requestBody = body) }
    refreshSnippets()
  }

  fun toggleTesterUseApiKey(enabled: Boolean) {
    _testerState.update { it.copy(useApiKey = enabled) }
    refreshSnippets()
  }

  fun selectTesterApiKey(keyValue: String) {
    _testerState.update { it.copy(selectedApiKeyValue = keyValue, useApiKey = true) }
    refreshSnippets()
  }

  fun formatTesterJson() {
    val current = _testerState.value.requestBody
    val formatted = apiClient.prettyJson(current)
    _testerState.update { it.copy(requestBody = formatted) }
    refreshSnippets()
  }

  fun sendTesterRequest() {
    val current = _testerState.value
    val resolvedUrl = resolveUrl(current.targetInput)
    val keyToSend = if (current.useApiKey) current.selectedApiKeyValue.ifBlank { null } else null

    _testerState.update { it.copy(isExecuting = true) }
    viewModelScope.launch {
      val result = apiClient.execute(
        method = current.method,
        url = resolvedUrl,
        apiKey = keyToSend,
        jsonBody = current.requestBody,
      )
      _testerState.update { it.copy(isExecuting = false, lastResult = result) }
    }
  }

  fun quickFireEndpoint(endpoint: ApiEndpointEntity) {
    loadEndpointIntoTester(endpoint)
    sendTesterRequest()
  }

  private fun resolveUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
      trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
      trimmed.startsWith("/") -> "${serverState.value.baseUrl}$trimmed"
      trimmed.isEmpty() -> "${serverState.value.baseUrl}/v1/health"
      else -> "${serverState.value.baseUrl}/$trimmed"
    }
  }

  private fun refreshSnippets() {
    val current = _testerState.value
    val url = resolveUrl(current.targetInput)
    val key = if (current.useApiKey) current.selectedApiKeyValue.ifBlank { null } else null
    _testerState.update {
      it.copy(
        curlSnippet = apiClient.buildCurlSnippet(current.method, url, key, current.requestBody),
        kotlinSnippet = apiClient.buildKotlinSnippet(current.method, url, key, current.requestBody),
      )
    }
  }

  // Keys & Logs
  fun createApiKey(label: String, scope: String, isSandbox: Boolean) {
    viewModelScope.launch {
      val prefix = if (isSandbox) "dk_test_" else "dk_live_"
      val created = repository.createApiKey(label, scope, prefix)
      if (_testerState.value.selectedApiKeyValue.isBlank()) {
        _testerState.update { it.copy(selectedApiKeyValue = created.keyValue) }
        refreshSnippets()
      }
      showMessage("Generated ${created.label}")
    }
  }

  fun toggleApiKey(key: ApiKeyEntity) {
    viewModelScope.launch {
      repository.toggleApiKey(key)
    }
  }

  fun deleteApiKey(id: Long) {
    viewModelScope.launch {
      repository.deleteApiKey(id)
      showMessage("API key deleted")
    }
  }

  fun clearLogs() {
    viewModelScope.launch {
      repository.clearLogs()
      showMessage("Traffic logs cleared")
    }
  }
}
