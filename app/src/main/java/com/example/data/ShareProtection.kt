package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import java.io.File
import java.security.SecureRandom
import java.util.Calendar
import java.util.UUID
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

data class ShareProtectionOptions(
  val fileName: String = "",
  val lockAll: Boolean = false,
  val bindHwid: Boolean = false,
  val boundHardwareId: String = "",
  val usePassword: Boolean = false,
  val password: String = "",
  val useExpiry: Boolean = false,
  val expiryDateMillis: Long = defaultExpiryMillis(),
  val blockRoot: Boolean = false,
  val blockApp: Boolean = false,
  val blockedPackagesText: String = "",
  val useHtmlNote: Boolean = false,
  val htmlNoteText: String = "",
) {
  val hasProtectionRule: Boolean
    get() = bindHwid || usePassword || useExpiry || blockRoot || blockApp

  val effectiveLockAll: Boolean
    get() = lockAll || hasProtectionRule

  fun sanitizedFileName(fallback: String): String {
    val cleaned = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
    if (cleaned.isNotBlank()) return cleaned
    val fallbackClean = fallback.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
    return fallbackClean.ifBlank { "nexora_config" }
  }

  fun parsedBlockedPackages(): List<String> {
    return blockedPackagesText
      .lineSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
      .toList()
  }

  companion object {
    fun defaultExpiryMillis(): Long {
      return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 30)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
      }.timeInMillis
    }
  }
}

enum class ShareExportDestination {
  NT_FILE,
  SHARE_TEXT,
  DARK_FILE,
}

sealed interface ProtectedImportResult {
  data class Success(
    val configs: List<TunnelConfig>,
    val htmlNote: String? = null,
  ) : ProtectedImportResult

  data class PasswordRequired(
    val rawInput: String,
    val wrongPasswordAttempt: Boolean = false,
  ) : ProtectedImportResult

  data class Blocked(val reason: String) : ProtectedImportResult
}

object ShareProtectionEngine {
  private const val PREFIX_PROTECTED_LINK = "nexora://p1/"
  private const val APP_TAG_NT = "NEXORA_TUNNEL"
  private const val APP_TAG_DARK = "DARK_TUNNEL_COMPAT"
  private const val INTERNAL_SECRET_PREFIX = "nexora-protected-v1:e5a8c9f0b4d1239a"
  private const val PBKDF2_ITERATIONS = 12_000

  fun exportConfig(
    context: Context,
    config: TunnelConfig,
    options: ShareProtectionOptions,
    destination: ShareExportDestination,
  ): String {
    val cleanName = options.sanitizedFileName(config.name)
    val baseForExport = if (config.useOfficialServer) {
      config.copy(
        host = "",
        port = 0,
        uuid = "",
        sshUsername = "",
        sshPassword = "",
        ovpnProfileText = "",
        slowDnsNameserver = "",
        slowDnsPublicKey = "",
        dnsResolver = "",
        tunnelOverDns = false,
      )
    } else {
      config
    }
    val exportConfig = baseForExport.copy(
      name = cleanName,
      category = TunnelCategory.MY_CONFIGS.name,
      countryGroup = "MY CONFIGS",
      expiresAtMillis = if (options.useExpiry && options.expiryDateMillis > 0L) {
        options.expiryDateMillis
      } else {
        baseForExport.expiresAtMillis
      },
    )

    val resolvedHwid = if (options.bindHwid) {
      options.boundHardwareId.trim().ifBlank { DeviceIdentity.getHardwareId(context) }
    } else {
      ""
    }
    val innerPayload = JSONObject().apply {
      put("config", ConfigSerializer.configToJson(exportConfig))
      put("lockAll", options.effectiveLockAll)
      put("boundHardwareId", resolvedHwid)
      put("expiresAtMillis", if (options.useExpiry) options.expiryDateMillis else 0L)
      put("blockRoot", options.blockRoot)
      put("blockedPackages", JSONArray(options.parsedBlockedPackages()))
      put("htmlNote", if (options.useHtmlNote) options.htmlNoteText.trim() else "")
    }.toString()

    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val secret = if (options.usePassword) {
      "pwd:${options.password}"
    } else {
      INTERNAL_SECRET_PREFIX
    }
    val key = deriveAesKey(secret, salt)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
    val encryptedBytes = cipher.doFinal(innerPayload.toByteArray(Charsets.UTF_8))

    val formatLabel = when (destination) {
      ShareExportDestination.NT_FILE -> "nt"
      ShareExportDestination.DARK_FILE -> "dark"
      ShareExportDestination.SHARE_TEXT -> "link"
    }
    val envelope = JSONObject().apply {
      put("app", if (destination == ShareExportDestination.DARK_FILE) APP_TAG_DARK else APP_TAG_NT)
      put("v", 1)
      put("format", formatLabel)
      put("pwd", options.usePassword)
      put("lockAll", options.effectiveLockAll)
      put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
      put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
      put("data", Base64.encodeToString(encryptedBytes, Base64.NO_WRAP))
    }.toString()

    return when (destination) {
      ShareExportDestination.SHARE_TEXT -> {
        val token = Base64.encodeToString(envelope.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
        "$PREFIX_PROTECTED_LINK$token"
      }
      ShareExportDestination.NT_FILE, ShareExportDestination.DARK_FILE -> envelope
    }
  }

  fun importAnyWithProtection(
    context: Context,
    rawInput: String,
    passwordAttempt: String? = null,
  ): ProtectedImportResult {
    val trimmed = ConfigSerializer.sanitizeImportInput(rawInput)
    if (trimmed.isBlank()) {
      return ProtectedImportResult.Blocked("Input is empty")
    }

    val envelopeJson = extractEnvelopeJson(trimmed)
    if (envelopeJson != null) {
      return decryptAndValidateEnvelope(context, trimmed, envelopeJson, passwordAttempt)
    }

    return try {
      val parsed = ConfigSerializer.parseAnyImportedInput(trimmed)
      if (parsed.isEmpty()) {
        ProtectedImportResult.Blocked("No valid configurations found")
      } else {
        ProtectedImportResult.Success(configs = parsed, htmlNote = null)
      }
    } catch (e: Exception) {
      ProtectedImportResult.Blocked(e.localizedMessage ?: "Failed to parse configuration")
    }
  }

  private fun extractEnvelopeJson(trimmed: String): JSONObject? {
    if (trimmed.startsWith(PREFIX_PROTECTED_LINK, ignoreCase = true)) {
      val b64 = trimmed.substringAfter(PREFIX_PROTECTED_LINK).trim()
      val jsonText = runCatching {
        String(Base64.decode(b64, Base64.URL_SAFE or Base64.DEFAULT), Charsets.UTF_8)
      }.getOrNull() ?: return null
      return runCatching { JSONObject(jsonText) }.getOrNull()?.takeIf(::isProtectedEnvelope)
    }
    if (trimmed.startsWith("{")) {
      return runCatching { JSONObject(trimmed) }.getOrNull()?.takeIf(::isProtectedEnvelope)
    }
    return null
  }

  private fun isProtectedEnvelope(obj: JSONObject): Boolean {
    val app = obj.optString("app")
    return (app == APP_TAG_NT || app == APP_TAG_DARK) &&
      obj.has("salt") &&
      obj.has("iv") &&
      obj.has("data")
  }

  private fun decryptAndValidateEnvelope(
    context: Context,
    originalRaw: String,
    envelope: JSONObject,
    passwordAttempt: String?,
  ): ProtectedImportResult {
    val needsPassword = envelope.optBoolean("pwd", false)
    if (needsPassword && passwordAttempt == null) {
      return ProtectedImportResult.PasswordRequired(rawInput = originalRaw, wrongPasswordAttempt = false)
    }

    val secret = if (needsPassword) {
      "pwd:${passwordAttempt.orEmpty()}"
    } else {
      INTERNAL_SECRET_PREFIX
    }

    val decryptedJson = try {
      val salt = Base64.decode(envelope.getString("salt"), Base64.DEFAULT)
      val iv = Base64.decode(envelope.getString("iv"), Base64.DEFAULT)
      val cipherBytes = Base64.decode(envelope.getString("data"), Base64.DEFAULT)
      val key = deriveAesKey(secret, salt)
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
      JSONObject(plain)
    } catch (_: AEADBadTagException) {
      return if (needsPassword) {
        ProtectedImportResult.PasswordRequired(rawInput = originalRaw, wrongPasswordAttempt = true)
      } else {
        ProtectedImportResult.Blocked("Corrupted or invalid protected config")
      }
    } catch (_: Exception) {
      return if (needsPassword) {
        ProtectedImportResult.PasswordRequired(rawInput = originalRaw, wrongPasswordAttempt = true)
      } else {
        ProtectedImportResult.Blocked("Unable to read protected config file")
      }
    }

    val blockRoot = decryptedJson.optBoolean("blockRoot", false)
    if (blockRoot && isDeviceRooted()) {
      return ProtectedImportResult.Blocked("Import blocked: this config cannot be opened on rooted devices.")
    }

    val blockedArr = decryptedJson.optJSONArray("blockedPackages")
    val blockedList = buildList {
      if (blockedArr != null) {
        for (i in 0 until blockedArr.length()) {
          val pkg = blockedArr.optString(i).trim()
          if (pkg.isNotEmpty()) add(pkg)
        }
      }
    }
    val detectedPkg = findInstalledBlockedPackage(context, blockedList)
    if (detectedPkg != null) {
      return ProtectedImportResult.Blocked("Import blocked: restricted app detected ($detectedPkg).")
    }

    val boundHwid = decryptedJson.optString("boundHardwareId", "").trim()
    if (boundHwid.isNotEmpty()) {
      val myHwid = DeviceIdentity.getHardwareId(context)
      val myKey = DeviceIdentity.getDeviceKey(myHwid)
      val matches = boundHwid.equals(myHwid, ignoreCase = true) ||
        boundHwid.equals(myKey, ignoreCase = true)
      if (!matches) {
        return ProtectedImportResult.Blocked("Import blocked: locked to another device's Hardware ID.")
      }
    }

    val now = System.currentTimeMillis()
    val expiresAt = decryptedJson.optLong("expiresAtMillis", 0L)
    if (expiresAt in 1 until now) {
      return ProtectedImportResult.Blocked("Import blocked: this shared config has expired.")
    }

    val lockAll = decryptedJson.optBoolean("lockAll", false) ||
      boundHwid.isNotEmpty() ||
      needsPassword ||
      expiresAt > 0L ||
      blockRoot ||
      blockedList.isNotEmpty()

    val cfgJson = decryptedJson.optJSONObject("config")
      ?: return ProtectedImportResult.Blocked("Protected payload missing configuration data")

    val baseCfg = ConfigSerializer.jsonToConfig(cfgJson, TunnelCategory.MY_CONFIGS.name)
    val finalCfg = baseCfg.copy(
      id = UUID.randomUUID().toString(),
      category = TunnelCategory.MY_CONFIGS.name,
      countryGroup = "MY CONFIGS",
      isLocked = lockAll,
      expiresAtMillis = if (expiresAt > 0L) expiresAt else baseCfg.expiresAtMillis,
      createdAtMillis = System.currentTimeMillis(),
    )
    val note = decryptedJson.optString("htmlNote", "").trim().takeIf { it.isNotEmpty() }
    return ProtectedImportResult.Success(configs = listOf(finalCfg), htmlNote = note)
  }

  private fun deriveAesKey(secret: String, salt: ByteArray): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
    val encoded = factory.generateSecret(spec).encoded
    return SecretKeySpec(encoded, "AES")
  }

  private fun isDeviceRooted(): Boolean {
    val tags = Build.TAGS
    if (!tags.isNullOrBlank() && tags.contains("test-keys")) return true

    val suPaths = listOf(
      "/system/app/Superuser.apk",
      "/sbin/su",
      "/system/bin/su",
      "/system/xbin/su",
      "/data/local/xbin/su",
      "/data/local/bin/su",
      "/system/sd/xbin/su",
      "/system/bin/failsafe/su",
      "/data/local/su",
      "/su/bin/su",
      "/system/bin/.ext/.su",
      "/system/xbin/daemonsu",
    )
    if (suPaths.any { runCatching { File(it).exists() }.getOrDefault(false) }) return true

    val whichCheck = runCatching {
      val proc = Runtime.getRuntime().exec(arrayOf("/system/xbin/which", "su"))
      val out = proc.inputStream.bufferedReader().use { it.readText() }.trim()
      proc.destroy()
      out.isNotEmpty()
    }.getOrDefault(false)
    return whichCheck
  }

  private fun findInstalledBlockedPackage(context: Context, packages: List<String>): String? {
    if (packages.isEmpty()) return null
    val pm = context.packageManager
    val targets = packages.map { it.lowercase() }.toSet()

    for (pkg in packages) {
      val foundDirect = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(pkg, 0)
        }
        true
      }.getOrDefault(false)
      if (foundDirect) return pkg
    }

    val installed = runCatching {
      @Suppress("DEPRECATION")
      pm.getInstalledApplications(PackageManager.GET_META_DATA)
    }.getOrNull().orEmpty()
    return installed.firstOrNull { it.packageName.lowercase() in targets }?.packageName
  }
}
