package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LiveHttpResult(
  val isSuccess: Boolean,
  val statusCode: Int,
  val statusMessage: String,
  val latencyMs: Long,
  val responseHeaders: Map<String, String>,
  val formattedBody: String,
  val rawBody: String,
  val errorMessage: String? = null,
)

class DkEditsApiClient {
  private val client = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .writeTimeout(12, TimeUnit.SECONDS)
    .build()

  suspend fun execute(
    method: String,
    url: String,
    apiKey: String?,
    customHeaders: Map<String, String> = emptyMap(),
    jsonBody: String = "",
  ): LiveHttpResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    try {
      val upperMethod = method.uppercase()
      val builder = Request.Builder().url(url)

      if (!apiKey.isNullOrBlank()) {
        builder.addHeader("X-API-Key", apiKey.trim())
      }
      customHeaders.forEach { (k, v) ->
        if (k.isNotBlank()) builder.addHeader(k.trim(), v.trim())
      }

      val mediaType = "application/json; charset=utf-8".toMediaType()
      when (upperMethod) {
        "GET" -> builder.get()
        "DELETE" -> {
          if (jsonBody.isNotBlank()) builder.delete(jsonBody.toRequestBody(mediaType))
          else builder.delete()
        }
        "POST" -> builder.post(jsonBody.ifBlank { "{}" }.toRequestBody(mediaType))
        "PUT" -> builder.put(jsonBody.ifBlank { "{}" }.toRequestBody(mediaType))
        else -> builder.method(upperMethod, null)
      }

      client.newCall(builder.build()).execute().use { resp ->
        val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val rawBody = resp.body?.string().orEmpty()
        val respHeaders = mutableMapOf<String, String>()
        for (i in 0 until resp.headers.size) {
          respHeaders[resp.headers.name(i)] = resp.headers.value(i)
        }
        LiveHttpResult(
          isSuccess = resp.isSuccessful,
          statusCode = resp.code,
          statusMessage = resp.message.ifBlank { if (resp.isSuccessful) "OK" else "Error" },
          latencyMs = latencyMs,
          responseHeaders = respHeaders,
          formattedBody = prettyJson(rawBody),
          rawBody = rawBody,
        )
      }
    } catch (e: Exception) {
      val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
      LiveHttpResult(
        isSuccess = false,
        statusCode = 0,
        statusMessage = "Connection Error",
        latencyMs = latencyMs,
        responseHeaders = emptyMap(),
        formattedBody = "",
        rawBody = "",
        errorMessage = e.message ?: "Unable to connect to $url",
      )
    }
  }

  fun prettyJson(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return try {
      when {
        trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
        trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
        else -> raw
      }
    } catch (_: Exception) {
      raw
    }
  }

  fun buildCurlSnippet(
    method: String,
    url: String,
    apiKey: String?,
    jsonBody: String,
  ): String = buildString {
    append("curl -X ${method.uppercase()} \"$url\"")
    if (!apiKey.isNullOrBlank()) {
      append(" \\\n  -H \"X-API-Key: ${apiKey.trim()}\"")
    }
    if (method.uppercase() in listOf("POST", "PUT") && jsonBody.isNotBlank()) {
      append(" \\\n  -H \"Content-Type: application/json\"")
      val compact = jsonBody.replace("'", "\\'")
      append(" \\\n  -d '$compact'")
    }
  }

  fun buildKotlinSnippet(
    method: String,
    url: String,
    apiKey: String?,
    jsonBody: String,
  ): String = buildString {
    appendLine("val client = OkHttpClient()")
    if (method.uppercase() in listOf("POST", "PUT")) {
      appendLine("val mediaType = \"application/json; charset=utf-8\".toMediaType()")
      appendLine("val body = \"\"\"${jsonBody.ifBlank { "{}" }}\"\"\".trimIndent().toRequestBody(mediaType)")
    }
    appendLine("val request = Request.Builder()")
    appendLine("  .url(\"$url\")")
    if (!apiKey.isNullOrBlank()) {
      appendLine("  .addHeader(\"X-API-Key\", \"${apiKey.trim()}\")")
    }
    when (method.uppercase()) {
      "GET" -> appendLine("  .get()")
      "DELETE" -> appendLine("  .delete()")
      "POST" -> appendLine("  .post(body)")
      "PUT" -> appendLine("  .put(body)")
    }
    appendLine("  .build()")
    append("val response = client.newCall(request).execute()")
  }
}
