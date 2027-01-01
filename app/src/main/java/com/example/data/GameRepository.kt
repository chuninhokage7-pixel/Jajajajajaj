package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.GameStats
import com.example.model.InstalledIsoInfo
import com.example.model.IsoFileEntry
import com.example.model.PpssppVariant
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class GameRepository(private val context: Context) {

  private val manifestFile = File(context.filesDir, "installed_iso_manifest.json")
  private val assetDir = File(context.filesDir, "iso_assets")
  private val prefs = context.getSharedPreferences("mhp3rd_launcher_prefs", Context.MODE_PRIVATE)

  fun getAssetDir(): File {
    assetDir.mkdirs()
    return assetDir
  }

  suspend fun loadInstalledIso(): InstalledIsoInfo? =
    withContext(Dispatchers.IO) {
      if (!manifestFile.exists()) return@withContext null
      return@withContext try {
        val json = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val entriesJson = json.optJSONArray("entries") ?: JSONArray()
        val entries = ArrayList<IsoFileEntry>(entriesJson.length())
        for (i in 0 until entriesJson.length()) {
          val obj = entriesJson.getJSONObject(i)
          entries.add(
            IsoFileEntry(
              path = obj.getString("path"),
              name = obj.getString("name"),
              extension = obj.optString("extension", ""),
              sizeBytes = obj.optLong("sizeBytes", 0L),
              sectorLba = obj.optLong("sectorLba", 0L),
              isDirectory = false,
              crc32Hex = obj.optString("crc32Hex", "").ifEmpty { null },
            )
          )
        }
        InstalledIsoInfo(
          isoUriString = json.getString("isoUriString"),
          displayFileName = json.getString("displayFileName"),
          isoSizeBytes = json.optLong("isoSizeBytes", 0L),
          volumeLabel = json.optString("volumeLabel", "PSP_GAME"),
          discId = json.optString("discId", "DESCONOCIDO"),
          gameTitle = json.optString("gameTitle", "Monster Hunter Portable 3rd"),
          discVersion = json.optString("discVersion", "1.00"),
          isMhp3rdDetected = json.optBoolean("isMhp3rdDetected", false),
          iconPath = json.optString("iconPath", "").ifEmpty { null }?.takeIf { File(it).exists() },
          bannerPath = json.optString("bannerPath", "").ifEmpty { null }?.takeIf { File(it).exists() },
          totalFiles = json.optInt("totalFiles", entries.size),
          totalBinFiles = json.optInt("totalBinFiles", entries.count { it.isBin }),
          installedAtMillis = json.optLong("installedAtMillis", System.currentTimeMillis()),
          entries = entries,
        )
      } catch (_: Exception) {
        null
      }
    }

  suspend fun saveInstalledIso(info: InstalledIsoInfo) =
    withContext(Dispatchers.IO) {
      val json = JSONObject()
      json.put("isoUriString", info.isoUriString)
      json.put("displayFileName", info.displayFileName)
      json.put("isoSizeBytes", info.isoSizeBytes)
      json.put("volumeLabel", info.volumeLabel)
      json.put("discId", info.discId)
      json.put("gameTitle", info.gameTitle)
      json.put("discVersion", info.discVersion)
      json.put("isMhp3rdDetected", info.isMhp3rdDetected)
      json.put("iconPath", info.iconPath.orEmpty())
      json.put("bannerPath", info.bannerPath.orEmpty())
      json.put("totalFiles", info.totalFiles)
      json.put("totalBinFiles", info.totalBinFiles)
      json.put("installedAtMillis", info.installedAtMillis)

      val entriesJson = JSONArray()
      info.entries.forEach { entry ->
        val obj = JSONObject()
        obj.put("path", entry.path)
        obj.put("name", entry.name)
        obj.put("extension", entry.extension)
        obj.put("sizeBytes", entry.sizeBytes)
        obj.put("sectorLba", entry.sectorLba)
        obj.put("crc32Hex", entry.crc32Hex.orEmpty())
        entriesJson.put(obj)
      }
      json.put("entries", entriesJson)
      manifestFile.writeText(json.toString(), Charsets.UTF_8)
    }

  suspend fun clearInstalledIso() =
    withContext(Dispatchers.IO) {
      if (manifestFile.exists()) manifestFile.delete()
      if (assetDir.exists()) assetDir.deleteRecursively()
    }

  fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "mhp3rd.iso"
    var size = 0L
    try {
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
          if (nameIdx >= 0) {
            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
          }
          if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
            size = cursor.getLong(sizeIdx)
          }
        }
      }
    } catch (_: Exception) {
      // Keep fallback values
    }
    return name to size
  }

  fun getPreferredVariant(): PpssppVariant {
    val saved = prefs.getString(KEY_PREFERRED_VARIANT, PpssppVariant.STANDARD.packageName)
    return PpssppVariant.entries.firstOrNull { it.packageName == saved } ?: PpssppVariant.STANDARD
  }

  fun setPreferredVariant(variant: PpssppVariant) {
    prefs.edit().putString(KEY_PREFERRED_VARIANT, variant.packageName).apply()
  }

  fun getAutoLaunchAfterInstall(): Boolean = prefs.getBoolean(KEY_AUTO_LAUNCH, false)

  fun setAutoLaunchAfterInstall(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_LAUNCH, enabled).apply()
  }

  fun getKeepScreenAwake(): Boolean = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, true)

  fun setKeepScreenAwake(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, enabled).apply()
  }

  fun isSetupCompleted(): Boolean = prefs.getBoolean(KEY_SETUP_COMPLETED, false)

  fun setSetupCompleted(completed: Boolean) {
    prefs.edit().putBoolean(KEY_SETUP_COMPLETED, completed).apply()
  }

  fun getDataFolderUri(): String? = prefs.getString(KEY_DATA_FOLDER_URI, null)?.ifBlank { null }

  fun getDataFolderName(): String? = prefs.getString(KEY_DATA_FOLDER_NAME, null)?.ifBlank { null }

  fun setDataFolder(uriString: String, displayName: String) {
    prefs.edit()
      .putString(KEY_DATA_FOLDER_URI, uriString)
      .putString(KEY_DATA_FOLDER_NAME, displayName)
      .apply()
  }

  fun getLanguageCode(): String = prefs.getString(KEY_APP_LANGUAGE, "es") ?: "es"

  fun setLanguageCode(code: String) {
    prefs.edit().putString(KEY_APP_LANGUAGE, code).apply()
  }

  fun getDatabaseFavorites(): Set<String> =
    prefs.getStringSet(KEY_DB_FAVORITES, emptySet())?.toSet() ?: emptySet()

  fun saveDatabaseFavorites(ids: Set<String>) {
    prefs.edit().putStringSet(KEY_DB_FAVORITES, ids.toSet()).apply()
  }

  fun getAdHocSettings(): AdHocSettings =
    AdHocSettings(
      enabled = prefs.getBoolean(KEY_ADHOC_ENABLED, true),
      serverHost = prefs.getString(KEY_ADHOC_SERVER, "myneighborsushicat.com") ?: "myneighborsushicat.com",
      portOffset = prefs.getInt(KEY_ADHOC_PORT_OFFSET, 0),
      virtualMac = prefs.getString(KEY_ADHOC_MAC, "02:50:53:50:33:01") ?: "02:50:53:50:33:01",
      fastServerMode = prefs.getBoolean(KEY_ADHOC_HOST_MODE, false),
    )

  fun saveAdHocSettings(settings: AdHocSettings) {
    prefs.edit()
      .putBoolean(KEY_ADHOC_ENABLED, settings.enabled)
      .putString(KEY_ADHOC_SERVER, settings.serverHost.trim())
      .putInt(KEY_ADHOC_PORT_OFFSET, settings.portOffset.coerceIn(0, 60000))
      .putString(KEY_ADHOC_MAC, settings.virtualMac.trim())
      .putBoolean(KEY_ADHOC_HOST_MODE, settings.fastServerMode)
      .apply()
  }

  fun getGameStats(): GameStats =
    GameStats(
      totalPlayTimeMs = prefs.getLong(KEY_TOTAL_PLAY_TIME_MS, 0L),
      sessionCount = prefs.getInt(KEY_SESSION_COUNT, 0),
      lastPlayedAtMillis = prefs.getLong(KEY_LAST_PLAYED_MS, 0L),
    )

  fun markSessionStarted(timestampMillis: Long = System.currentTimeMillis()) {
    prefs.edit().putLong(KEY_ACTIVE_SESSION_START_MS, timestampMillis).apply()
  }

  fun finishActiveSessionIfAny(nowMillis: Long = System.currentTimeMillis()): GameStats {
    val start = prefs.getLong(KEY_ACTIVE_SESSION_START_MS, 0L)
    if (start <= 0L) return getGameStats()

    val elapsed = (nowMillis - start).coerceAtLeast(0L)
    // Guard against bogus durations if the user didn't return to the launcher for over 12 hours
    val editor = prefs.edit().remove(KEY_ACTIVE_SESSION_START_MS)
    val prevTotal = prefs.getLong(KEY_TOTAL_PLAY_TIME_MS, 0L)
    val prevSessions = prefs.getInt(KEY_SESSION_COUNT, 0)
    if (elapsed in 1_000L..(12L * 3600L * 1000L)) {
      editor
        .putLong(KEY_TOTAL_PLAY_TIME_MS, prevTotal + elapsed)
        .putInt(KEY_SESSION_COUNT, prevSessions + 1)
        .putLong(KEY_LAST_PLAYED_MS, nowMillis)
    } else if (elapsed >= 0L) {
      editor
        .putInt(KEY_SESSION_COUNT, prevSessions + 1)
        .putLong(KEY_LAST_PLAYED_MS, start)
    }
    editor.apply()
    return getGameStats()
  }

  companion object {
    private const val KEY_PREFERRED_VARIANT = "preferred_ppsspp_variant"
    private const val KEY_AUTO_LAUNCH = "auto_launch_after_install"
    private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
    private const val KEY_SETUP_COMPLETED = "setup_completed"
    private const val KEY_DATA_FOLDER_URI = "data_folder_uri"
    private const val KEY_DATA_FOLDER_NAME = "data_folder_name"
    private const val KEY_APP_LANGUAGE = "app_language_code"
    private const val KEY_DB_FAVORITES = "database_favorites"
    private const val KEY_ADHOC_ENABLED = "adhoc_enabled"
    private const val KEY_ADHOC_SERVER = "adhoc_server_host"
    private const val KEY_ADHOC_PORT_OFFSET = "adhoc_port_offset"
    private const val KEY_ADHOC_MAC = "adhoc_virtual_mac"
    private const val KEY_ADHOC_HOST_MODE = "adhoc_host_mode"
    private const val KEY_TOTAL_PLAY_TIME_MS = "total_play_time_ms"
    private const val KEY_SESSION_COUNT = "session_count"
    private const val KEY_LAST_PLAYED_MS = "last_played_at_ms"
    private const val KEY_ACTIVE_SESSION_START_MS = "active_session_start_ms"
  }
}
