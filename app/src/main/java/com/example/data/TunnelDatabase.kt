package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

interface TunnelConfigDao {
  fun observeAllConfigs(): Flow<List<TunnelConfig>>
  suspend fun getAllConfigsOnce(): List<TunnelConfig>
  suspend fun getConfigById(id: String): TunnelConfig?
  suspend fun upsertConfig(config: TunnelConfig)
  suspend fun upsertAll(configs: List<TunnelConfig>)
  suspend fun updatePing(id: String, pingMs: Int)
  suspend fun deleteById(id: String)
  suspend fun deleteNonCustomConfigs(keepCategory: String = TunnelCategory.MY_CONFIGS.name)
  suspend fun count(): Int
}

interface ConnectionHistoryDao {
  fun observeHistory(): Flow<List<ConnectionSession>>
  suspend fun insertSession(session: ConnectionSession)
  suspend fun clearHistory()
}

private class NexoraSqliteOpenHelper(context: Context) : SQLiteOpenHelper(
  context.applicationContext,
  DATABASE_NAME,
  null,
  DATABASE_VERSION,
) {
  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `$TABLE_CONFIGS` (
        `id` TEXT NOT NULL,
        `name` TEXT NOT NULL,
        `description` TEXT NOT NULL,
        `countryCode` TEXT NOT NULL,
        `countryGroup` TEXT NOT NULL,
        `category` TEXT NOT NULL,
        `protocolEngine` TEXT NOT NULL,
        `subProtocol` TEXT NOT NULL,
        `host` TEXT NOT NULL,
        `port` INTEGER NOT NULL,
        `uuid` TEXT NOT NULL,
        `sshUsername` TEXT NOT NULL,
        `sshPassword` TEXT NOT NULL,
        `sshCompression` INTEGER NOT NULL,
        `ovpnProfileText` TEXT NOT NULL,
        `ovpnRequiresAuth` INTEGER NOT NULL,
        `network` TEXT NOT NULL,
        `security` TEXT NOT NULL,
        `sni` TEXT NOT NULL,
        `flow` TEXT NOT NULL,
        `useOfficialServer` INTEGER NOT NULL,
        `officialServerId` TEXT NOT NULL DEFAULT '',
        `tweakType` TEXT NOT NULL DEFAULT 'CLOUDFRONT',
        `useSni` INTEGER NOT NULL DEFAULT 0,
        `useCustomPayload` INTEGER NOT NULL,
        `customPayload` TEXT NOT NULL,
        `enhancedPayload` INTEGER NOT NULL DEFAULT 0,
        `useProxy` INTEGER NOT NULL,
        `proxyHost` TEXT NOT NULL,
        `proxyPort` INTEGER NOT NULL,
        `proxyHeadersJson` TEXT NOT NULL DEFAULT '',
        `alpn` TEXT NOT NULL DEFAULT '',
        `tlsFingerprint` TEXT NOT NULL DEFAULT 'chrome',
        `allowInsecure` INTEGER NOT NULL DEFAULT 0,
        `tunnelOverDns` INTEGER NOT NULL,
        `slowDnsNameserver` TEXT NOT NULL,
        `slowDnsPublicKey` TEXT NOT NULL,
        `dnsResolver` TEXT NOT NULL,
        `expiresAtMillis` INTEGER NOT NULL,
        `lastPingMs` INTEGER,
        `isDefault` INTEGER NOT NULL,
        `isLocked` INTEGER NOT NULL DEFAULT 0,
        `createdAtMillis` INTEGER NOT NULL,
        PRIMARY KEY(`id`)
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `$TABLE_HISTORY` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        `configName` TEXT NOT NULL,
        `protocolLabel` TEXT NOT NULL,
        `startedAtMillis` INTEGER NOT NULL,
        `durationSeconds` INTEGER NOT NULL,
        `bytesIn` INTEGER NOT NULL,
        `bytesOut` INTEGER NOT NULL,
        `avgPingMs` INTEGER NOT NULL
      )
      """.trimIndent(),
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    if (oldVersion < 2) {
      val cols = HashSet<String>()
      db.rawQuery("PRAGMA table_info(`$TABLE_CONFIGS`)", null).use { cursor ->
        val nameIdx = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
          if (nameIdx >= 0) cols += cursor.getString(nameIdx)
        }
      }
      if ("sshCompression" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `sshCompression` INTEGER NOT NULL DEFAULT 0")
      }
      if ("ovpnProfileText" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `ovpnProfileText` TEXT NOT NULL DEFAULT ''")
      }
      if ("ovpnRequiresAuth" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `ovpnRequiresAuth` INTEGER NOT NULL DEFAULT 0")
      }
    }
    if (oldVersion < 3) {
      val cols = HashSet<String>()
      db.rawQuery("PRAGMA table_info(`$TABLE_CONFIGS`)", null).use { cursor ->
        val nameIdx = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
          if (nameIdx >= 0) cols += cursor.getString(nameIdx)
        }
      }
      if ("isLocked" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `isLocked` INTEGER NOT NULL DEFAULT 0")
      }
    }
    if (oldVersion < 4) {
      val cols = HashSet<String>()
      db.rawQuery("PRAGMA table_info(`$TABLE_CONFIGS`)", null).use { cursor ->
        val nameIdx = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
          if (nameIdx >= 0) cols += cursor.getString(nameIdx)
        }
      }
      if ("officialServerId" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `officialServerId` TEXT NOT NULL DEFAULT ''")
      }
      if ("tweakType" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `tweakType` TEXT NOT NULL DEFAULT 'CLOUDFRONT'")
      }
      if ("useSni" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `useSni` INTEGER NOT NULL DEFAULT 0")
      }
      if ("enhancedPayload" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `enhancedPayload` INTEGER NOT NULL DEFAULT 0")
      }
    }
    if (oldVersion < 5) {
      val cols = HashSet<String>()
      db.rawQuery("PRAGMA table_info(`$TABLE_CONFIGS`)", null).use { cursor ->
        val nameIdx = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
          if (nameIdx >= 0) cols += cursor.getString(nameIdx)
        }
      }
      if ("proxyHeadersJson" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `proxyHeadersJson` TEXT NOT NULL DEFAULT ''")
      }
      if ("alpn" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `alpn` TEXT NOT NULL DEFAULT ''")
      }
      if ("tlsFingerprint" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `tlsFingerprint` TEXT NOT NULL DEFAULT 'chrome'")
      }
      if ("allowInsecure" !in cols) {
        db.execSQL("ALTER TABLE `$TABLE_CONFIGS` ADD COLUMN `allowInsecure` INTEGER NOT NULL DEFAULT 0")
      }
    }
  }

  companion object {
    const val DATABASE_NAME = "nexora_tunnel_db"
    const val DATABASE_VERSION = 5
    const val TABLE_CONFIGS = "tunnel_configs"
    const val TABLE_HISTORY = "connection_history"
  }
}

class NexoraDatabase private constructor(context: Context) {
  private val helper = NexoraSqliteOpenHelper(context)
  private val writeLock = Any()
  private val configsVersion = MutableStateFlow(0L)
  private val historyVersion = MutableStateFlow(0L)

  private val configDaoImpl = object : TunnelConfigDao {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAllConfigs(): Flow<List<TunnelConfig>> {
      return configsVersion
        .mapLatest { readAllConfigsSync() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)
    }

    override suspend fun getAllConfigsOnce(): List<TunnelConfig> = withContext(Dispatchers.IO) {
      readAllConfigsSync()
    }

    override suspend fun getConfigById(id: String): TunnelConfig? = withContext(Dispatchers.IO) {
      val db = helper.readableDatabase
      db.rawQuery(
        "SELECT * FROM `${NexoraSqliteOpenHelper.TABLE_CONFIGS}` WHERE `id` = ? LIMIT 1",
        arrayOf(id),
      ).use { cursor ->
        if (cursor.moveToFirst()) readTunnelConfig(cursor) else null
      }
    }

    override suspend fun upsertConfig(config: TunnelConfig) = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        db.insertWithOnConflict(
          NexoraSqliteOpenHelper.TABLE_CONFIGS,
          null,
          config.toContentValues(),
          SQLiteDatabase.CONFLICT_REPLACE,
        )
      }
      configsVersion.value = configsVersion.value + 1L
    }

    override suspend fun upsertAll(configs: List<TunnelConfig>) = withContext(Dispatchers.IO) {
      if (configs.isEmpty()) return@withContext
      synchronized(writeLock) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
          configs.forEach { config ->
            db.insertWithOnConflict(
              NexoraSqliteOpenHelper.TABLE_CONFIGS,
              null,
              config.toContentValues(),
              SQLiteDatabase.CONFLICT_REPLACE,
            )
          }
          db.setTransactionSuccessful()
        } finally {
          db.endTransaction()
        }
      }
      configsVersion.value = configsVersion.value + 1L
    }

    override suspend fun updatePing(id: String, pingMs: Int) = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        val values = ContentValues(1).apply { put("lastPingMs", pingMs) }
        db.update(
          NexoraSqliteOpenHelper.TABLE_CONFIGS,
          values,
          "`id` = ?",
          arrayOf(id),
        )
      }
      configsVersion.value = configsVersion.value + 1L
    }

    override suspend fun deleteById(id: String) = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        db.delete(NexoraSqliteOpenHelper.TABLE_CONFIGS, "`id` = ?", arrayOf(id))
      }
      configsVersion.value = configsVersion.value + 1L
    }

    override suspend fun deleteNonCustomConfigs(keepCategory: String) = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        db.delete(
          NexoraSqliteOpenHelper.TABLE_CONFIGS,
          "`category` != ?",
          arrayOf(keepCategory),
        )
      }
      configsVersion.value = configsVersion.value + 1L
    }

    override suspend fun count(): Int = withContext(Dispatchers.IO) {
      val db = helper.readableDatabase
      db.rawQuery("SELECT COUNT(*) FROM `${NexoraSqliteOpenHelper.TABLE_CONFIGS}`", null).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) else 0
      }
    }
  }

  private val historyDaoImpl = object : ConnectionHistoryDao {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeHistory(): Flow<List<ConnectionSession>> {
      return historyVersion
        .mapLatest { readHistorySync() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)
    }

    override suspend fun insertSession(session: ConnectionSession) = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        val values = ContentValues(8).apply {
          if (session.id != 0L) put("id", session.id)
          put("configName", session.configName)
          put("protocolLabel", session.protocolLabel)
          put("startedAtMillis", session.startedAtMillis)
          put("durationSeconds", session.durationSeconds)
          put("bytesIn", session.bytesIn)
          put("bytesOut", session.bytesOut)
          put("avgPingMs", session.avgPingMs)
        }
        db.insertWithOnConflict(
          NexoraSqliteOpenHelper.TABLE_HISTORY,
          null,
          values,
          SQLiteDatabase.CONFLICT_REPLACE,
        )
      }
      historyVersion.value = historyVersion.value + 1L
    }

    override suspend fun clearHistory() = withContext(Dispatchers.IO) {
      synchronized(writeLock) {
        val db = helper.writableDatabase
        db.delete(NexoraSqliteOpenHelper.TABLE_HISTORY, null, null)
      }
      historyVersion.value = historyVersion.value + 1L
    }
  }

  fun configDao(): TunnelConfigDao = configDaoImpl

  fun historyDao(): ConnectionHistoryDao = historyDaoImpl

  private fun readAllConfigsSync(): List<TunnelConfig> {
    val db = helper.readableDatabase
    val list = ArrayList<TunnelConfig>()
    db.rawQuery(
      "SELECT * FROM `${NexoraSqliteOpenHelper.TABLE_CONFIGS}` ORDER BY `createdAtMillis` DESC",
      null,
    ).use { cursor ->
      while (cursor.moveToNext()) {
        list += readTunnelConfig(cursor)
      }
    }
    return list
  }

  private fun readHistorySync(): List<ConnectionSession> {
    val db = helper.readableDatabase
    val list = ArrayList<ConnectionSession>()
    db.rawQuery(
      "SELECT * FROM `${NexoraSqliteOpenHelper.TABLE_HISTORY}` ORDER BY `startedAtMillis` DESC LIMIT 50",
      null,
    ).use { cursor ->
      val idxId = cursor.getColumnIndexOrThrow("id")
      val idxConfigName = cursor.getColumnIndexOrThrow("configName")
      val idxProtocolLabel = cursor.getColumnIndexOrThrow("protocolLabel")
      val idxStartedAt = cursor.getColumnIndexOrThrow("startedAtMillis")
      val idxDuration = cursor.getColumnIndexOrThrow("durationSeconds")
      val idxBytesIn = cursor.getColumnIndexOrThrow("bytesIn")
      val idxBytesOut = cursor.getColumnIndexOrThrow("bytesOut")
      val idxAvgPing = cursor.getColumnIndexOrThrow("avgPingMs")
      while (cursor.moveToNext()) {
        list += ConnectionSession(
          id = cursor.getLong(idxId),
          configName = cursor.getString(idxConfigName),
          protocolLabel = cursor.getString(idxProtocolLabel),
          startedAtMillis = cursor.getLong(idxStartedAt),
          durationSeconds = cursor.getLong(idxDuration),
          bytesIn = cursor.getLong(idxBytesIn),
          bytesOut = cursor.getLong(idxBytesOut),
          avgPingMs = cursor.getInt(idxAvgPing),
        )
      }
    }
    return list
  }

  private fun readTunnelConfig(cursor: Cursor): TunnelConfig {
    val idxLastPing = cursor.getColumnIndexOrThrow("lastPingMs")
    return TunnelConfig(
      id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
      name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
      description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
      countryCode = cursor.getString(cursor.getColumnIndexOrThrow("countryCode")),
      countryGroup = cursor.getString(cursor.getColumnIndexOrThrow("countryGroup")),
      category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
      protocolEngine = cursor.getString(cursor.getColumnIndexOrThrow("protocolEngine")),
      subProtocol = cursor.getString(cursor.getColumnIndexOrThrow("subProtocol")),
      host = cursor.getString(cursor.getColumnIndexOrThrow("host")),
      port = cursor.getInt(cursor.getColumnIndexOrThrow("port")),
      uuid = cursor.getString(cursor.getColumnIndexOrThrow("uuid")),
      sshUsername = cursor.getString(cursor.getColumnIndexOrThrow("sshUsername")),
      sshPassword = cursor.getString(cursor.getColumnIndexOrThrow("sshPassword")),
      sshCompression = cursor.getInt(cursor.getColumnIndexOrThrow("sshCompression")) != 0,
      ovpnProfileText = cursor.getString(cursor.getColumnIndexOrThrow("ovpnProfileText")),
      ovpnRequiresAuth = cursor.getInt(cursor.getColumnIndexOrThrow("ovpnRequiresAuth")) != 0,
      network = cursor.getString(cursor.getColumnIndexOrThrow("network")),
      security = cursor.getString(cursor.getColumnIndexOrThrow("security")),
      sni = cursor.getString(cursor.getColumnIndexOrThrow("sni")),
      flow = cursor.getString(cursor.getColumnIndexOrThrow("flow")),
      useOfficialServer = cursor.getInt(cursor.getColumnIndexOrThrow("useOfficialServer")) != 0,
      officialServerId = cursor.getString(cursor.getColumnIndexOrThrow("officialServerId")),
      tweakType = cursor.getString(cursor.getColumnIndexOrThrow("tweakType")),
      useSni = cursor.getInt(cursor.getColumnIndexOrThrow("useSni")) != 0,
      useCustomPayload = cursor.getInt(cursor.getColumnIndexOrThrow("useCustomPayload")) != 0,
      customPayload = cursor.getString(cursor.getColumnIndexOrThrow("customPayload")),
      enhancedPayload = cursor.getInt(cursor.getColumnIndexOrThrow("enhancedPayload")) != 0,
      useProxy = cursor.getInt(cursor.getColumnIndexOrThrow("useProxy")) != 0,
      proxyHost = cursor.getString(cursor.getColumnIndexOrThrow("proxyHost")),
      proxyPort = cursor.getInt(cursor.getColumnIndexOrThrow("proxyPort")),
      proxyHeadersJson = cursor.getString(cursor.getColumnIndexOrThrow("proxyHeadersJson")),
      alpn = cursor.getString(cursor.getColumnIndexOrThrow("alpn")),
      tlsFingerprint = cursor.getString(cursor.getColumnIndexOrThrow("tlsFingerprint")),
      allowInsecure = cursor.getInt(cursor.getColumnIndexOrThrow("allowInsecure")) != 0,
      tunnelOverDns = cursor.getInt(cursor.getColumnIndexOrThrow("tunnelOverDns")) != 0,
      slowDnsNameserver = cursor.getString(cursor.getColumnIndexOrThrow("slowDnsNameserver")),
      slowDnsPublicKey = cursor.getString(cursor.getColumnIndexOrThrow("slowDnsPublicKey")),
      dnsResolver = cursor.getString(cursor.getColumnIndexOrThrow("dnsResolver")),
      expiresAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("expiresAtMillis")),
      lastPingMs = if (cursor.isNull(idxLastPing)) null else cursor.getInt(idxLastPing),
      isDefault = cursor.getInt(cursor.getColumnIndexOrThrow("isDefault")) != 0,
      isLocked = cursor.getInt(cursor.getColumnIndexOrThrow("isLocked")) != 0,
      createdAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("createdAtMillis")),
    )
  }

  private fun TunnelConfig.toContentValues(): ContentValues {
    return ContentValues(43).apply {
      put("id", id)
      put("name", name)
      put("description", description)
      put("countryCode", countryCode)
      put("countryGroup", countryGroup)
      put("category", category)
      put("protocolEngine", protocolEngine)
      put("subProtocol", subProtocol)
      put("host", host)
      put("port", port)
      put("uuid", uuid)
      put("sshUsername", sshUsername)
      put("sshPassword", sshPassword)
      put("sshCompression", if (sshCompression) 1 else 0)
      put("ovpnProfileText", ovpnProfileText)
      put("ovpnRequiresAuth", if (ovpnRequiresAuth) 1 else 0)
      put("network", network)
      put("security", security)
      put("sni", sni)
      put("flow", flow)
      put("useOfficialServer", if (useOfficialServer) 1 else 0)
      put("officialServerId", officialServerId)
      put("tweakType", tweakType)
      put("useSni", if (useSni) 1 else 0)
      put("useCustomPayload", if (useCustomPayload) 1 else 0)
      put("customPayload", customPayload)
      put("enhancedPayload", if (enhancedPayload) 1 else 0)
      put("useProxy", if (useProxy) 1 else 0)
      put("proxyHost", proxyHost)
      put("proxyPort", proxyPort)
      put("proxyHeadersJson", proxyHeadersJson)
      put("alpn", alpn)
      put("tlsFingerprint", tlsFingerprint)
      put("allowInsecure", if (allowInsecure) 1 else 0)
      put("tunnelOverDns", if (tunnelOverDns) 1 else 0)
      put("slowDnsNameserver", slowDnsNameserver)
      put("slowDnsPublicKey", slowDnsPublicKey)
      put("dnsResolver", dnsResolver)
      put("expiresAtMillis", expiresAtMillis)
      if (lastPingMs == null) putNull("lastPingMs") else put("lastPingMs", lastPingMs)
      put("isDefault", if (isDefault) 1 else 0)
      put("isLocked", if (isLocked) 1 else 0)
      put("createdAtMillis", createdAtMillis)
    }
  }

  companion object {
    @Volatile private var instance: NexoraDatabase? = null

    fun getInstance(context: Context): NexoraDatabase {
      return instance ?: synchronized(this) {
        instance ?: NexoraDatabase(context.applicationContext).also { instance = it }
      }
    }
  }
}
