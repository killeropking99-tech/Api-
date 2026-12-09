package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "api_endpoints")
data class ApiEndpointEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val method: String,
  val path: String,
  val title: String,
  val description: String,
  val category: String,
  val statusCode: Int = 200,
  val sampleRequestBody: String = "",
  val responseTemplate: String,
  val isBuiltIn: Boolean = false,
  val requiresAuth: Boolean = false,
  val isEnabled: Boolean = true,
  val hitCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "edit_presets")
data class EditPresetEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String,
  val exposure: Double,
  val contrast: Double,
  val saturation: Double,
  val lutCode: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "render_jobs")
data class RenderJobEntity(
  @PrimaryKey val id: String,
  val presetId: String,
  val sourceName: String,
  val resolution: String,
  val format: String,
  val status: String,
  val durationMs: Long,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "api_keys")
data class ApiKeyEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val label: String,
  val keyValue: String,
  val scope: String,
  val isActive: Boolean = true,
  val requestsCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "request_logs")
data class RequestLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val method: String,
  val path: String,
  val statusCode: Int,
  val latencyMs: Long,
  val clientIp: String,
  val apiKeyUsed: String?,
  val requestPreview: String,
  val responsePreview: String,
  val timestamp: Long = System.currentTimeMillis(),
)
