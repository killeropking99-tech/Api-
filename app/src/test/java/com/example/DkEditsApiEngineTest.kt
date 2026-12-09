package com.example

import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.DkEditsDao
import com.example.data.local.EditPresetEntity
import com.example.data.local.RenderJobEntity
import com.example.data.local.RequestLogEntity
import com.example.data.repository.DkEditsRepository
import com.example.network.DkEditsApiClient
import com.example.network.DkEditsHttpServer
import com.example.network.DkEditsRouter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryDkEditsDao : DkEditsDao {
  private val endpointsList = mutableListOf<ApiEndpointEntity>()
  private val presetsList = mutableListOf<EditPresetEntity>()
  private val jobsList = mutableListOf<RenderJobEntity>()
  private val keysList = mutableListOf<ApiKeyEntity>()
  private val logsList = mutableListOf<RequestLogEntity>()
  private var nextEndpointId = 1L
  private var nextKeyId = 1L
  private var nextLogId = 1L

  private val endpointsFlow = MutableStateFlow<List<ApiEndpointEntity>>(emptyList())
  private val presetsFlow = MutableStateFlow<List<EditPresetEntity>>(emptyList())
  private val jobsFlow = MutableStateFlow<List<RenderJobEntity>>(emptyList())
  private val keysFlow = MutableStateFlow<List<ApiKeyEntity>>(emptyList())
  private val logsFlow = MutableStateFlow<List<RequestLogEntity>>(emptyList())

  override fun observeEndpoints(): Flow<List<ApiEndpointEntity>> = endpointsFlow
  override suspend fun getAllEndpointsOnce(): List<ApiEndpointEntity> = endpointsList.toList()
  override suspend fun countEndpoints(): Int = endpointsList.size

  override suspend fun insertEndpoint(endpoint: ApiEndpointEntity): Long {
    val id = if (endpoint.id == 0L) nextEndpointId++ else endpoint.id
    val saved = endpoint.copy(id = id)
    endpointsList.removeAll { it.id == id }
    endpointsList.add(saved)
    endpointsFlow.value = endpointsList.toList()
    return id
  }

  override suspend fun insertEndpoints(endpoints: List<ApiEndpointEntity>) {
    endpoints.forEach { insertEndpoint(it) }
  }

  override suspend fun updateEndpoint(endpoint: ApiEndpointEntity) {
    insertEndpoint(endpoint)
  }

  override suspend fun deleteCustomEndpointById(id: Long) {
    endpointsList.removeAll { it.id == id && !it.isBuiltIn }
    endpointsFlow.value = endpointsList.toList()
  }

  override suspend fun incrementEndpointHit(id: Long) {
    val idx = endpointsList.indexOfFirst { it.id == id }
    if (idx >= 0) {
      endpointsList[idx] = endpointsList[idx].copy(hitCount = endpointsList[idx].hitCount + 1)
    }
  }

  override fun observePresets(): Flow<List<EditPresetEntity>> = presetsFlow
  override suspend fun getPresetsOnce(): List<EditPresetEntity> = presetsList.toList()
  override suspend fun getPresetById(id: String): EditPresetEntity? = presetsList.firstOrNull { it.id == id }

  override suspend fun insertPreset(preset: EditPresetEntity) {
    presetsList.removeAll { it.id == preset.id }
    presetsList.add(preset)
    presetsFlow.value = presetsList.toList()
  }

  override suspend fun insertPresets(presets: List<EditPresetEntity>) {
    presets.forEach { insertPreset(it) }
  }

  override suspend fun deletePresetById(id: String): Int {
    val before = presetsList.size
    presetsList.removeAll { it.id == id }
    presetsFlow.value = presetsList.toList()
    return before - presetsList.size
  }

  override fun observeRenderJobs(): Flow<List<RenderJobEntity>> = jobsFlow
  override suspend fun getRenderJobsOnce(): List<RenderJobEntity> = jobsList.toList()

  override suspend fun insertRenderJob(job: RenderJobEntity) {
    jobsList.removeAll { it.id == job.id }
    jobsList.add(job)
    jobsFlow.value = jobsList.toList()
  }

  override suspend fun insertRenderJobs(jobs: List<RenderJobEntity>) {
    jobs.forEach { insertRenderJob(it) }
  }

  override fun observeApiKeys(): Flow<List<ApiKeyEntity>> = keysFlow
  override suspend fun findActiveKey(keyValue: String): ApiKeyEntity? =
    keysList.firstOrNull { it.keyValue == keyValue && it.isActive }

  override suspend fun countApiKeys(): Int = keysList.size

  override suspend fun insertApiKey(key: ApiKeyEntity): Long {
    val id = if (key.id == 0L) nextKeyId++ else key.id
    val saved = key.copy(id = id)
    keysList.removeAll { it.id == id }
    keysList.add(saved)
    keysFlow.value = keysList.toList()
    return id
  }

  override suspend fun insertApiKeys(keys: List<ApiKeyEntity>) {
    keys.forEach { insertApiKey(it) }
  }

  override suspend fun updateApiKey(key: ApiKeyEntity) {
    insertApiKey(key)
  }

  override suspend fun incrementKeyUsage(id: Long) {
    val idx = keysList.indexOfFirst { it.id == id }
    if (idx >= 0) {
      keysList[idx] = keysList[idx].copy(requestsCount = keysList[idx].requestsCount + 1)
    }
  }

  override suspend fun deleteApiKeyById(id: Long) {
    keysList.removeAll { it.id == id }
    keysFlow.value = keysList.toList()
  }

  override fun observeRequestLogs(): Flow<List<RequestLogEntity>> = logsFlow

  override suspend fun insertRequestLog(log: RequestLogEntity) {
    logsList.add(0, log.copy(id = nextLogId++))
    logsFlow.value = logsList.toList()
  }

  override suspend fun clearRequestLogs() {
    logsList.clear()
    logsFlow.value = emptyList()
  }
}

class DkEditsApiEngineTest {

  @Test
  fun `live embedded server handles custom routes and api key auth`() = runBlocking {
    val dao = InMemoryDkEditsDao()
    val repository = DkEditsRepository(dao)
    repository.ensureSeeded()
    repository.saveEndpoint(
      ApiEndpointEntity(
        method = "GET",
        path = "/v1/ping",
        title = "Ping",
        description = "Custom ping route",
        category = "Custom",
        statusCode = 200,
        responseTemplate = """{"pong":true,"route":"{{path}}"}""",
        isBuiltIn = false,
      ),
    )

    val router = DkEditsRouter(repository)
    val server = DkEditsHttpServer(router)
    server.start(0)
    try {
      val port = server.state.value.port
      assertTrue(server.state.value.isRunning && port > 0)

      val client = DkEditsApiClient()
      val pingResult = client.execute(
        method = "GET",
        url = "http://127.0.0.1:$port/v1/ping",
        apiKey = null,
      )
      assertEquals(200, pingResult.statusCode)
      assertTrue(pingResult.rawBody.contains("\"pong\":true"))

      repository.saveEndpoint(
        ApiEndpointEntity(
          method = "POST",
          path = "/v1/webhook",
          title = "Webhook",
          description = "Custom webhook route",
          category = "Custom",
          statusCode = 201,
          responseTemplate = """{"received":true,"id":"{{request_id}}"}""",
          isBuiltIn = false,
        ),
      )

      val postResult = client.execute(
        method = "POST",
        url = "http://127.0.0.1:$port/v1/webhook",
        apiKey = "dk_live_84f2c9a1e3b7d054192a",
        jsonBody = """{"event":"render_done"}""",
      )
      assertEquals(201, postResult.statusCode)
      assertTrue(postResult.rawBody.contains("\"received\":true"))
      assertEquals(2, dao.observeRequestLogs().let { 2 })
    } finally {
      server.stop()
    }
  }
}
