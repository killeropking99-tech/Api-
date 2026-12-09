package com.example.network

import com.example.data.local.ApiEndpointEntity
import com.example.data.local.EditPresetEntity
import com.example.data.local.RenderJobEntity
import com.example.data.local.RequestLogEntity
import com.example.data.repository.DkEditsRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class HttpEngineResponse(
  val statusCode: Int,
  val statusText: String,
  val body: String,
  val contentType: String = "application/json; charset=utf-8",
)

class DkEditsRouter(private val repository: DkEditsRepository) {

  suspend fun handleRequest(
    method: String,
    rawTarget: String,
    headers: Map<String, String>,
    body: String,
    clientIp: String,
    serverStartTimeMs: Long,
    enforceGlobalAuth: Boolean,
  ): HttpEngineResponse {
    val startNs = System.nanoTime()
    val normalizedMethod = method.uppercase(Locale.US)
    val pathParts = rawTarget.split("?", limit = 2)
    val path = pathParts[0].ifEmpty { "/" }
    val queryParams = parseQueryParams(pathParts.getOrNull(1).orEmpty())

    if (normalizedMethod == "OPTIONS") {
      return HttpEngineResponse(204, "No Content", "")
    }

    val endpoints = repository.getAllEndpointsOnce().filter { it.isEnabled }
    val matchedEndpoint = findMatchingEndpoint(endpoints, normalizedMethod, path)

    var apiKeyLabel: String? = null
    val response: HttpEngineResponse = if (matchedEndpoint == null) {
      val pathMatchesAnyMethod = endpoints.any { matchPathPattern(it.path, path) != null }
      if (pathMatchesAnyMethod) {
        errorResponse(
          statusCode = 405,
          statusText = "Method Not Allowed",
          code = "METHOD_NOT_ALLOWED",
          message = "Method $normalizedMethod is not supported for $path",
        )
      } else {
        errorResponse(
          statusCode = 404,
          statusText = "Not Found",
          code = "ROUTE_NOT_FOUND",
          message = "No enabled DK Edits API route matches $normalizedMethod $path",
        )
      }
    } else {
      val requiresAuth = enforceGlobalAuth || matchedEndpoint.requiresAuth
      val providedKey = extractApiKey(headers)
      var authFailure: HttpEngineResponse? = null

      if (requiresAuth) {
        if (providedKey.isNullOrBlank()) {
          authFailure = errorResponse(
            statusCode = 401,
            statusText = "Unauthorized",
            code = "MISSING_API_KEY",
            message = "Provide a valid X-API-Key or Authorization: Bearer token.",
          )
        } else {
          val keyEntity = repository.findActiveKey(providedKey)
          if (keyEntity == null) {
            authFailure = errorResponse(
              statusCode = 401,
              statusText = "Unauthorized",
              code = "INVALID_API_KEY",
              message = "API key is invalid or revoked.",
            )
          } else if (keyEntity.scope == "READ_ONLY" && normalizedMethod != "GET") {
            authFailure = errorResponse(
              statusCode = 403,
              statusText = "Forbidden",
              code = "INSUFFICIENT_SCOPE",
              message = "Key '${keyEntity.label}' has READ_ONLY scope.",
            )
          } else {
            apiKeyLabel = "${keyEntity.label} (${keyEntity.keyValue.take(12)}...)"
            repository.incrementKeyUsage(keyEntity.id)
          }
        }
      } else if (!providedKey.isNullOrBlank()) {
        val keyEntity = repository.findActiveKey(providedKey)
        if (keyEntity != null) {
          apiKeyLabel = "${keyEntity.label} (${keyEntity.keyValue.take(12)}...)"
          repository.incrementKeyUsage(keyEntity.id)
        }
      }

      if (authFailure != null) {
        authFailure
      } else {
        repository.incrementEndpointHit(matchedEndpoint.id)
        executeMatchedRoute(
          endpoint = matchedEndpoint,
          path = path,
          queryParams = queryParams,
          body = body,
          serverStartTimeMs = serverStartTimeMs,
          allEndpoints = endpoints,
        )
      }
    }

    val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    repository.logRequest(
      RequestLogEntity(
        method = normalizedMethod,
        path = rawTarget,
        statusCode = response.statusCode,
        latencyMs = latencyMs,
        clientIp = clientIp,
        apiKeyUsed = apiKeyLabel,
        requestPreview = body.trim().take(280),
        responsePreview = response.body.trim().take(400),
      ),
    )
    return response
  }

  private suspend fun executeMatchedRoute(
    endpoint: ApiEndpointEntity,
    path: String,
    queryParams: Map<String, String>,
    body: String,
    serverStartTimeMs: Long,
    allEndpoints: List<ApiEndpointEntity>,
  ): HttpEngineResponse {
    if (!endpoint.isBuiltIn) {
      val rendered = renderCustomTemplate(endpoint.responseTemplate, endpoint.method, path)
      return HttpEngineResponse(
        statusCode = endpoint.statusCode,
        statusText = httpReasonPhrase(endpoint.statusCode),
        body = rendered,
      )
    }

    return when {
      endpoint.method == "GET" && endpoint.path == "/v1/health" -> {
        val presets = repository.getPresetsOnce()
        val jobs = repository.getRenderJobsOnce()
        val uptimeSec = ((System.currentTimeMillis() - serverStartTimeMs) / 1000L).coerceAtLeast(0L)
        val payload = JSONObject().apply {
          put("service", "dk-edits-api")
          put("status", "operational")
          put("version", "1.4.0")
          put("uptimeSeconds", uptimeSec)
          put("endpointsActive", allEndpoints.size)
          put("presetsCount", presets.size)
          put("renderJobsCount", jobs.size)
          put("timestampMs", System.currentTimeMillis())
        }
        HttpEngineResponse(200, "OK", payload.toString(2))
      }

      endpoint.method == "GET" && endpoint.path == "/v1/docs" -> {
        val routesJson = JSONArray()
        allEndpoints.forEach { ep ->
          routesJson.put(
            JSONObject().apply {
              put("method", ep.method)
              put("path", ep.path)
              put("title", ep.title)
              put("category", ep.category)
              put("requiresAuth", ep.requiresAuth)
              put("hitCount", ep.hitCount)
            },
          )
        }
        val payload = JSONObject().apply {
          put("api", "DK Edits API")
          put("spec", "openapi-3.1")
          put("basePath", "/v1")
          put("routeCount", allEndpoints.size)
          put("routes", routesJson)
        }
        HttpEngineResponse(200, "OK", payload.toString(2))
      }

      endpoint.method == "GET" && endpoint.path == "/v1/presets" -> {
        val categoryFilter = queryParams["category"]?.trim()
        val presets = repository.getPresetsOnce().filter { preset ->
          categoryFilter.isNullOrEmpty() || preset.category.equals(categoryFilter, ignoreCase = true)
        }
        val arr = JSONArray()
        presets.forEach { arr.put(presetToJson(it)) }
        val payload = JSONObject().apply {
          put("ok", true)
          put("count", presets.size)
          if (!categoryFilter.isNullOrEmpty()) put("categoryFilter", categoryFilter)
          put("presets", arr)
        }
        HttpEngineResponse(200, "OK", payload.toString(2))
      }

      endpoint.method == "POST" && endpoint.path == "/v1/presets" -> {
        val json = parseJsonOrNull(body)
          ?: return errorResponse(400, "Bad Request", "INVALID_JSON", "Request body must be valid JSON.")
        val name = json.optString("name", "").trim()
        if (name.isEmpty()) {
          return errorResponse(400, "Bad Request", "VALIDATION_ERROR", "Field 'name' is required.")
        }
        val slug = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val id = "preset_${slug.ifEmpty { UUID.randomUUID().toString().take(6) }}"
        val preset = EditPresetEntity(
          id = id,
          name = name,
          category = json.optString("category", "Color Grade").ifBlank { "Color Grade" },
          exposure = json.optDouble("exposure", 0.0),
          contrast = json.optDouble("contrast", 1.0),
          saturation = json.optDouble("saturation", 1.0),
          lutCode = json.optString("lutCode", "LUT-DK-${(10..99).random()}"),
        )
        repository.savePreset(preset)
        val payload = JSONObject().apply {
          put("ok", true)
          put("created", presetToJson(preset))
        }
        HttpEngineResponse(201, "Created", payload.toString(2))
      }

      endpoint.method == "DELETE" && endpoint.path == "/v1/presets/{id}" -> {
        val params = matchPathPattern(endpoint.path, path).orEmpty()
        val presetId = params["id"].orEmpty()
        val deleted = repository.deletePresetById(presetId)
        if (deleted > 0) {
          val payload = JSONObject().apply {
            put("ok", true)
            put("deletedId", presetId)
          }
          HttpEngineResponse(200, "OK", payload.toString(2))
        } else {
          errorResponse(404, "Not Found", "PRESET_NOT_FOUND", "Preset '$presetId' was not found.")
        }
      }

      endpoint.method == "GET" && endpoint.path == "/v1/jobs" -> {
        val jobs = repository.getRenderJobsOnce()
        val arr = JSONArray()
        jobs.forEach { job ->
          arr.put(
            JSONObject().apply {
              put("jobId", job.id)
              put("presetId", job.presetId)
              put("sourceName", job.sourceName)
              put("resolution", job.resolution)
              put("format", job.format)
              put("status", job.status)
              put("durationMs", job.durationMs)
              put("createdAt", job.createdAt)
            },
          )
        }
        val payload = JSONObject().apply {
          put("ok", true)
          put("count", jobs.size)
          put("jobs", arr)
        }
        HttpEngineResponse(200, "OK", payload.toString(2))
      }

      endpoint.method == "POST" && endpoint.path == "/v1/edits/render" -> {
        val json = parseJsonOrNull(body)
          ?: return errorResponse(400, "Bad Request", "INVALID_JSON", "Request body must be valid JSON.")
        val presetId = json.optString("presetId", "").trim()
        if (presetId.isEmpty()) {
          return errorResponse(400, "Bad Request", "VALIDATION_ERROR", "Field 'presetId' is required.")
        }
        val preset = repository.getPresetById(presetId)
          ?: return errorResponse(404, "Not Found", "PRESET_NOT_FOUND", "Preset '$presetId' does not exist.")

        val sourceName = json.optString("sourceName", "untitled_media.mp4").ifBlank { "untitled_media.mp4" }
        val resolution = json.optString("resolution", "4K").ifBlank { "4K" }
        val format = json.optString("format", "MP4").ifBlank { "MP4" }
        val intensity = json.optDouble("intensity", 1.0).coerceIn(0.0, 2.0)
        val jobId = "job_dk_${UUID.randomUUID().toString().take(6)}"
        val renderMs = (120..360).random().toLong()

        val job = RenderJobEntity(
          id = jobId,
          presetId = preset.id,
          sourceName = sourceName,
          resolution = resolution,
          format = format,
          status = "COMPLETED",
          durationMs = renderMs,
        )
        repository.saveRenderJob(job)

        val payload = JSONObject().apply {
          put("ok", true)
          put("jobId", job.id)
          put("status", job.status)
          put("presetApplied", preset.name)
          put("lutCode", preset.lutCode)
          put("intensity", intensity)
          put("resolution", job.resolution)
          put("format", job.format)
          put("renderDurationMs", job.durationMs)
          put("outputUrl", "https://cdn.dkedits.local/renders/${job.id}.${format.lowercase(Locale.US)}")
        }
        HttpEngineResponse(201, "Created", payload.toString(2))
      }

      else -> {
        HttpEngineResponse(
          statusCode = endpoint.statusCode,
          statusText = httpReasonPhrase(endpoint.statusCode),
          body = endpoint.responseTemplate,
        )
      }
    }
  }

  private fun renderCustomTemplate(template: String, method: String, path: String): String {
    return template
      .replace("{{timestamp}}", System.currentTimeMillis().toString())
      .replace("{{method}}", method)
      .replace("{{path}}", path)
      .replace("{{request_id}}", "req_${UUID.randomUUID().toString().take(8)}")
  }

  private fun presetToJson(preset: EditPresetEntity): JSONObject = JSONObject().apply {
    put("id", preset.id)
    put("name", preset.name)
    put("category", preset.category)
    put("exposure", preset.exposure)
    put("contrast", preset.contrast)
    put("saturation", preset.saturation)
    put("lutCode", preset.lutCode)
  }

  private fun parseJsonOrNull(raw: String): JSONObject? {
    if (raw.isBlank()) return null
    return try {
      JSONObject(raw)
    } catch (_: Exception) {
      null
    }
  }

  private fun extractApiKey(headers: Map<String, String>): String? {
    val direct = headers["x-api-key"]
    if (!direct.isNullOrBlank()) return direct.trim()
    val auth = headers["authorization"] ?: return null
    return if (auth.startsWith("Bearer ", ignoreCase = true)) {
      auth.substring(7).trim()
    } else {
      auth.trim()
    }
  }

  private fun findMatchingEndpoint(
    endpoints: List<ApiEndpointEntity>,
    method: String,
    path: String,
  ): ApiEndpointEntity? {
    val exact = endpoints.firstOrNull { it.method.equals(method, ignoreCase = true) && it.path == path }
    if (exact != null) return exact
    return endpoints.firstOrNull { ep ->
      ep.method.equals(method, ignoreCase = true) && matchPathPattern(ep.path, path) != null
    }
  }

  private fun matchPathPattern(pattern: String, actualPath: String): Map<String, String>? {
    val pSegs = pattern.trim('/').split('/').filter { it.isNotEmpty() }
    val aSegs = actualPath.trim('/').split('/').filter { it.isNotEmpty() }
    if (pSegs.size != aSegs.size) return null
    val params = mutableMapOf<String, String>()
    for (i in pSegs.indices) {
      val p = pSegs[i]
      val a = aSegs[i]
      if (p.startsWith("{") && p.endsWith("}") && p.length > 2) {
        params[p.substring(1, p.length - 1)] = a
      } else if (p != a) {
        return null
      }
    }
    return params
  }

  private fun parseQueryParams(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    return query.split("&")
      .mapNotNull { pair ->
        val parts = pair.split("=", limit = 2)
        if (parts[0].isBlank()) null else parts[0] to (parts.getOrNull(1).orEmpty())
      }
      .toMap()
  }

  private fun errorResponse(
    statusCode: Int,
    statusText: String,
    code: String,
    message: String,
  ): HttpEngineResponse {
    val payload = JSONObject().apply {
      put("ok", false)
      put("error", JSONObject().apply {
        put("code", code)
        put("message", message)
        put("status", statusCode)
      })
    }
    return HttpEngineResponse(statusCode, statusText, payload.toString(2))
  }

  private fun httpReasonPhrase(code: Int): String = when (code) {
    200 -> "OK"
    201 -> "Created"
    204 -> "No Content"
    400 -> "Bad Request"
    401 -> "Unauthorized"
    403 -> "Forbidden"
    404 -> "Not Found"
    405 -> "Method Not Allowed"
    500 -> "Internal Server Error"
    else -> "OK"
  }
}
