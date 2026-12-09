package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ApiEndpointEntity::class,
    EditPresetEntity::class,
    RenderJobEntity::class,
    ApiKeyEntity::class,
    RequestLogEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class DkEditsDatabase : RoomDatabase() {
  abstract fun dkEditsDao(): DkEditsDao

  companion object {
    @Volatile private var INSTANCE: DkEditsDatabase? = null

    fun getInstance(context: Context): DkEditsDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          DkEditsDatabase::class.java,
          "dk_edits_api.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
