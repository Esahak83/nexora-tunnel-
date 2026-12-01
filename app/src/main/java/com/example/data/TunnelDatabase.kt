package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TunnelConfigDao {
  @Query("SELECT * FROM tunnel_configs ORDER BY createdAtMillis DESC")
  fun observeAllConfigs(): Flow<List<TunnelConfig>>

  @Query("SELECT * FROM tunnel_configs ORDER BY createdAtMillis DESC")
  suspend fun getAllConfigsOnce(): List<TunnelConfig>

  @Query("SELECT * FROM tunnel_configs WHERE id = :id LIMIT 1")
  suspend fun getConfigById(id: String): TunnelConfig?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConfig(config: TunnelConfig)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(configs: List<TunnelConfig>)

  @Query("UPDATE tunnel_configs SET lastPingMs = :pingMs WHERE id = :id")
  suspend fun updatePing(id: String, pingMs: Int)

  @Query("DELETE FROM tunnel_configs WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM tunnel_configs WHERE category != :keepCategory")
  suspend fun deleteNonCustomConfigs(keepCategory: String = TunnelCategory.MY_CONFIGS.name)

  @Query("SELECT COUNT(*) FROM tunnel_configs")
  suspend fun count(): Int
}

@Dao
interface ConnectionHistoryDao {
  @Query("SELECT * FROM connection_history ORDER BY startedAtMillis DESC LIMIT 50")
  fun observeHistory(): Flow<List<ConnectionSession>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: ConnectionSession)

  @Query("DELETE FROM connection_history")
  suspend fun clearHistory()
}

@Database(
  entities = [TunnelConfig::class, ConnectionSession::class],
  version = 2,
  exportSchema = false,
)
abstract class NexoraDatabase : RoomDatabase() {
  abstract fun configDao(): TunnelConfigDao
  abstract fun historyDao(): ConnectionHistoryDao

  companion object {
    @Volatile private var instance: NexoraDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tunnel_configs ADD COLUMN sshCompression INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tunnel_configs ADD COLUMN ovpnProfileText TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE tunnel_configs ADD COLUMN ovpnRequiresAuth INTEGER NOT NULL DEFAULT 0")
      }
    }

    fun getInstance(context: Context): NexoraDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          NexoraDatabase::class.java,
          "nexora_tunnel_db",
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { instance = it }
      }
    }
  }
}
