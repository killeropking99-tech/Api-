package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DkEditsDao {
  // Endpoints
  @Query("SELECT * FROM api_endpoints ORDER BY isBuiltIn DESC, createdAt ASC")
  fun observeEndpoints(): Flow<List<ApiEndpointEntity>>

  @Query("SELECT * FROM api_endpoints")
  suspend fun getAllEndpointsOnce(): List<ApiEndpointEntity>

  @Query("SELECT COUNT(*) FROM api_endpoints")
  suspend fun countEndpoints(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEndpoint(endpoint: ApiEndpointEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEndpoints(endpoints: List<ApiEndpointEntity>)

  @Update
  suspend fun updateEndpoint(endpoint: ApiEndpointEntity)

  @Query("DELETE FROM api_endpoints WHERE id = :id AND isBuiltIn = 0")
  suspend fun deleteCustomEndpointById(id: Long)

  @Query("UPDATE api_endpoints SET hitCount = hitCount + 1 WHERE id = :id")
  suspend fun incrementEndpointHit(id: Long)

  // Presets
  @Query("SELECT * FROM edit_presets ORDER BY createdAt DESC")
  fun observePresets(): Flow<List<EditPresetEntity>>

  @Query("SELECT * FROM edit_presets ORDER BY createdAt DESC")
  suspend fun getPresetsOnce(): List<EditPresetEntity>

  @Query("SELECT * FROM edit_presets WHERE id = :id LIMIT 1")
  suspend fun getPresetById(id: String): EditPresetEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPreset(preset: EditPresetEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPresets(presets: List<EditPresetEntity>)

  @Query("DELETE FROM edit_presets WHERE id = :id")
  suspend fun deletePresetById(id: String): Int

  // Render Jobs
  @Query("SELECT * FROM render_jobs ORDER BY createdAt DESC")
  fun observeRenderJobs(): Flow<List<RenderJobEntity>>

  @Query("SELECT * FROM render_jobs ORDER BY createdAt DESC")
  suspend fun getRenderJobsOnce(): List<RenderJobEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRenderJob(job: RenderJobEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRenderJobs(jobs: List<RenderJobEntity>)

  // API Keys
  @Query("SELECT * FROM api_keys ORDER BY createdAt DESC")
  fun observeApiKeys(): Flow<List<ApiKeyEntity>>

  @Query("SELECT * FROM api_keys WHERE keyValue = :keyValue AND isActive = 1 LIMIT 1")
  suspend fun findActiveKey(keyValue: String): ApiKeyEntity?

  @Query("SELECT COUNT(*) FROM api_keys")
  suspend fun countApiKeys(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertApiKey(key: ApiKeyEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertApiKeys(keys: List<ApiKeyEntity>)

  @Update
  suspend fun updateApiKey(key: ApiKeyEntity)

  @Query("UPDATE api_keys SET requestsCount = requestsCount + 1 WHERE id = :id")
  suspend fun incrementKeyUsage(id: Long)

  @Query("DELETE FROM api_keys WHERE id = :id")
  suspend fun deleteApiKeyById(id: Long)

  // Request Logs
  @Query("SELECT * FROM request_logs ORDER BY timestamp DESC LIMIT 100")
  fun observeRequestLogs(): Flow<List<RequestLogEntity>>

  @Insert
  suspend fun insertRequestLog(log: RequestLogEntity)

  @Query("DELETE FROM request_logs")
  suspend fun clearRequestLogs()
}
