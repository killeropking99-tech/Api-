package com.example.data.repository

import com.example.data.local.ApiEndpointEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.DkEditsDao
import com.example.data.local.EditPresetEntity
import com.example.data.local.RenderJobEntity
import com.example.data.local.RequestLogEntity
import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom

class DkEditsRepository(private val dao: DkEditsDao) {
  val endpoints: Flow<List<ApiEndpointEntity>> = dao.observeEndpoints()
  val presets: Flow<List<EditPresetEntity>> = dao.observePresets()
  val renderJobs: Flow<List<RenderJobEntity>> = dao.observeRenderJobs()
  val apiKeys: Flow<List<ApiKeyEntity>> = dao.observeApiKeys()
  val requestLogs: Flow<List<RequestLogEntity>> = dao.observeRequestLogs()

  suspend fun ensureSeeded() {
    if (dao.countEndpoints() == 0) {
      dao.insertEndpoints(defaultEndpoints())
      dao.insertPresets(defaultPresets())
      dao.insertRenderJobs(defaultRenderJobs())
    }
    if (dao.countApiKeys() == 0) {
      dao.insertApiKeys(defaultApiKeys())
    }
  }

  suspend fun getAllEndpointsOnce(): List<ApiEndpointEntity> = dao.getAllEndpointsOnce()

  suspend fun saveEndpoint(endpoint: ApiEndpointEntity): Long = dao.insertEndpoint(endpoint)

  suspend fun updateEndpoint(endpoint: ApiEndpointEntity) = dao.updateEndpoint(endpoint)

  suspend fun deleteCustomEndpoint(id: Long) = dao.deleteCustomEndpointById(id)

  suspend fun incrementEndpointHit(id: Long) = dao.incrementEndpointHit(id)

  suspend fun getPresetsOnce(): List<EditPresetEntity> = dao.getPresetsOnce()

  suspend fun getPresetById(id: String): EditPresetEntity? = dao.getPresetById(id)

  suspend fun savePreset(preset: EditPresetEntity) = dao.insertPreset(preset)

  suspend fun deletePresetById(id: String): Int = dao.deletePresetById(id)

  suspend fun getRenderJobsOnce(): List<RenderJobEntity> = dao.getRenderJobsOnce()

  suspend fun saveRenderJob(job: RenderJobEntity) = dao.insertRenderJob(job)

  suspend fun findActiveKey(keyValue: String): ApiKeyEntity? = dao.findActiveKey(keyValue)

  suspend fun incrementKeyUsage(id: Long) = dao.incrementKeyUsage(id)

  suspend fun createApiKey(label: String, scope: String, prefix: String = "dk_live_"): ApiKeyEntity {
    val entity = ApiKeyEntity(
      label = label.trim().ifEmpty { "Studio Client Key" },
      keyValue = generateKeyString(prefix),
      scope = scope,
      isActive = true,
    )
    val id = dao.insertApiKey(entity)
    return entity.copy(id = id)
  }

  suspend fun toggleApiKey(key: ApiKeyEntity) =
    dao.updateApiKey(key.copy(isActive = !key.isActive))

  suspend fun deleteApiKey(id: Long) = dao.deleteApiKeyById(id)

  suspend fun logRequest(log: RequestLogEntity) = dao.insertRequestLog(log)

  suspend fun clearLogs() = dao.clearRequestLogs()

  private fun generateKeyString(prefix: String): String {
    val chars = "0123456789abcdef"
    val rng = SecureRandom()
    val suffix = buildString(20) {
      repeat(20) { append(chars[rng.nextInt(chars.length)]) }
    }
    return "$prefix$suffix"
  }

  private fun defaultApiKeys(): List<ApiKeyEntity> = listOf(
    ApiKeyEntity(
      label = "DK Studio Primary",
      keyValue = "dk_live_84f2c9a1e3b7d054192a",
      scope = "FULL_ACCESS",
      isActive = true,
    ),
    ApiKeyEntity(
      label = "Preview Sandbox",
      keyValue = "dk_test_19d4e7b2c6f0a83155bc",
      scope = "READ_ONLY",
      isActive = true,
    ),
  )

  private fun defaultPresets(): List<EditPresetEntity> = listOf(
    EditPresetEntity(
      id = "preset_cyber_neon",
      name = "Cyber Neon Glow",
      category = "Color Grade",
      exposure = 0.25,
      contrast = 1.24,
      saturation = 1.38,
      lutCode = "LUT-CN-01",
    ),
    EditPresetEntity(
      id = "preset_film_35mm",
      name = "Kodak 35mm Warm",
      category = "Film LUT",
      exposure = 0.10,
      contrast = 1.12,
      saturation = 0.94,
      lutCode = "LUT-K35-04",
    ),
    EditPresetEntity(
      id = "preset_moody_teal",
      name = "Moody Teal & Amber",
      category = "Color Grade",
      exposure = -0.15,
      contrast = 1.30,
      saturation = 1.10,
      lutCode = "LUT-MTA-09",
    ),
    EditPresetEntity(
      id = "preset_noir_bw",
      name = "Silver Halide Noir",
      category = "Portrait",
      exposure = 0.05,
      contrast = 1.45,
      saturation = 0.00,
      lutCode = "LUT-SHN-02",
    ),
    EditPresetEntity(
      id = "preset_golden_pro",
      name = "Golden Hour Pro",
      category = "Motion",
      exposure = 0.30,
      contrast = 1.08,
      saturation = 1.22,
      lutCode = "LUT-GHP-07",
    ),
  )

  private fun defaultRenderJobs(): List<RenderJobEntity> = listOf(
    RenderJobEntity(
      id = "job_dk_9012",
      presetId = "preset_cyber_neon",
      sourceName = "tokyo_night_reel.mp4",
      resolution = "4K",
      format = "MP4",
      status = "COMPLETED",
      durationMs = 420,
    ),
    RenderJobEntity(
      id = "job_dk_9013",
      presetId = "preset_moody_teal",
      sourceName = "portrait_raw_04.dng",
      resolution = "1080p",
      format = "HEIC",
      status = "COMPLETED",
      durationMs = 148,
    ),
  )

  private fun defaultEndpoints(): List<ApiEndpointEntity> = listOf(
    ApiEndpointEntity(
      method = "GET",
      path = "/v1/health",
      title = "Engine Health & Telemetry",
      description = "Returns live DK Edits API server status, uptime, active presets, and engine version.",
      category = "Core",
      statusCode = 200,
      sampleRequestBody = "",
      responseTemplate = """
        {
          "service": "dk-edits-api",
          "status": "operational",
          "version": "1.4.0",
          "uptimeSeconds": 128,
          "presetsCount": 5
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = false,
    ),
    ApiEndpointEntity(
      method = "GET",
      path = "/v1/docs",
      title = "OpenAPI Manifest",
      description = "Returns live machine-readable route catalog for all enabled DK Edits API endpoints.",
      category = "Core",
      statusCode = 200,
      sampleRequestBody = "",
      responseTemplate = """
        {
          "api": "DK Edits API",
          "spec": "openapi-3.1",
          "routes": []
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = false,
    ),
    ApiEndpointEntity(
      method = "GET",
      path = "/v1/presets",
      title = "List Edit Presets",
      description = "Fetches all color-grade and LUT presets stored in the DK Edits engine. Supports ?category= filter.",
      category = "Presets",
      statusCode = 200,
      sampleRequestBody = "",
      responseTemplate = """
        {
          "ok": true,
          "count": 5,
          "presets": []
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = false,
    ),
    ApiEndpointEntity(
      method = "POST",
      path = "/v1/presets",
      title = "Create Edit Preset",
      description = "Persists a new color-grade preset with exposure, contrast, saturation, and LUT code.",
      category = "Presets",
      statusCode = 201,
      sampleRequestBody = """
        {
          "name": "Midnight Synth",
          "category": "Color Grade",
          "exposure": 0.18,
          "contrast": 1.28,
          "saturation": 1.32,
          "lutCode": "LUT-MS-88"
        }
      """.trimIndent(),
      responseTemplate = """
        {
          "ok": true,
          "created": {
            "id": "preset_midnight_synth",
            "name": "Midnight Synth"
          }
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = true,
    ),
    ApiEndpointEntity(
      method = "DELETE",
      path = "/v1/presets/{id}",
      title = "Delete Edit Preset",
      description = "Removes a preset from DK Edits storage by preset ID (e.g. /v1/presets/preset_cyber_neon).",
      category = "Presets",
      statusCode = 200,
      sampleRequestBody = "",
      responseTemplate = """
        {
          "ok": true,
          "deletedId": "preset_cyber_neon"
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = true,
    ),
    ApiEndpointEntity(
      method = "GET",
      path = "/v1/jobs",
      title = "List Render Jobs",
      description = "Returns recent media render jobs processed by the DK Edits API pipeline.",
      category = "Rendering",
      statusCode = 200,
      sampleRequestBody = "",
      responseTemplate = """
        {
          "ok": true,
          "jobs": []
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = false,
    ),
    ApiEndpointEntity(
      method = "POST",
      path = "/v1/edits/render",
      title = "Dispatch Edit Render",
      description = "Submits an image or video edit payload with preset and color parameters and returns a live job ticket.",
      category = "Rendering",
      statusCode = 201,
      sampleRequestBody = """
        {
          "presetId": "preset_cyber_neon",
          "sourceName": "studio_clip_01.mp4",
          "resolution": "4K",
          "format": "MP4",
          "intensity": 0.85
        }
      """.trimIndent(),
      responseTemplate = """
        {
          "ok": true,
          "jobId": "job_dk_9901",
          "status": "COMPLETED",
          "outputUrl": "https://cdn.dkedits.local/renders/job_dk_9901.mp4"
        }
      """.trimIndent(),
      isBuiltIn = true,
      requiresAuth = true,
    ),
  )
}
