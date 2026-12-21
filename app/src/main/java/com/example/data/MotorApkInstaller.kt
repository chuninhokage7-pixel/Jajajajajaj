package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BundledMotorApk(
  val assetPath: String,
  val fileName: String,
  val sizeBytes: Long,
)

sealed interface MotorInstallResult {
  data object InstallerOpened : MotorInstallResult
  data object PermissionRequired : MotorInstallResult
  data object NotFound : MotorInstallResult
  data class Error(val message: String) : MotorInstallResult
}

/**
 * Discovers an optional `.apk` file packaged from the root `motor/` folder into app assets
 * and hands it off to the official Android system package installer with explicit user approval.
 */
object MotorApkInstaller {

  private const val CACHE_SUBDIR = "motor_apk"
  private const val APK_MIME = "application/vnd.android.package-archive"

  fun findBundledApk(context: Context): BundledMotorApk? {
    val assetManager = context.assets
    val rootCandidates =
      try {
        assetManager.list("").orEmpty().filter { it.endsWith(".apk", ignoreCase = true) }
      } catch (_: IOException) {
        emptyList()
      }

    val chosenPath =
      when {
        rootCandidates.isNotEmpty() -> {
          // Prefer filenames containing "ppsspp" if multiple APKs are placed in motor/
          rootCandidates.firstOrNull { it.contains("ppsspp", ignoreCase = true) } ?: rootCandidates.first()
        }
        else -> null
      } ?: return null

    val safeName = File(chosenPath).name.ifBlank { "motor.apk" }
    val sizeBytes =
      try {
        assetManager.openFd(chosenPath).use { it.length }
      } catch (_: Exception) {
        try {
          assetManager.open(chosenPath).use { stream ->
            var total = 0L
            val buf = ByteArray(16 * 1024)
            while (true) {
              val read = stream.read(buf)
              if (read <= 0) break
              total += read
            }
            total
          }
        } catch (_: Exception) {
          0L
        }
      }

    return BundledMotorApk(
      assetPath = chosenPath,
      fileName = safeName,
      sizeBytes = sizeBytes,
    )
  }

  fun canInstallPackages(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun openUnknownSourcesSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent =
        Intent(
          Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
          Uri.parse("package:${context.packageName}"),
        ).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }
  }

  suspend fun extractAndLaunchInstaller(context: Context): MotorInstallResult =
    withContext(Dispatchers.IO) {
      val bundled = findBundledApk(context) ?: return@withContext MotorInstallResult.NotFound

      if (!canInstallPackages(context)) {
        withContext(Dispatchers.Main) { openUnknownSourcesSettings(context) }
        return@withContext MotorInstallResult.PermissionRequired
      }

      val targetFile =
        try {
          val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
          // Clean up any stale extracted APKs first
          dir.listFiles()?.forEach { old -> if (old.name != bundled.fileName) old.delete() }
          val outFile = File(dir, File(bundled.fileName).name)

          context.assets.open(bundled.assetPath).use { input ->
            outFile.outputStream().use { output ->
              input.copyTo(output, bufferSize = 64 * 1024)
            }
          }

          if (!hasZipMagicHeader(outFile)) {
            outFile.delete()
            return@withContext MotorInstallResult.Error("El archivo en motor/ no es un APK válido.")
          }
          outFile
        } catch (e: Exception) {
          return@withContext MotorInstallResult.Error(
            e.localizedMessage ?: "No se pudo extraer el APK incluido en motor/."
          )
        }

      return@withContext try {
        val apkUri =
          FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile,
          )
        val installIntent =
          Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        withContext(Dispatchers.Main) {
          context.startActivity(installIntent)
        }
        MotorInstallResult.InstallerOpened
      } catch (e: Exception) {
        MotorInstallResult.Error(e.localizedMessage ?: "No se pudo abrir el instalador del sistema.")
      }
    }

  private fun hasZipMagicHeader(file: File): Boolean {
    if (!file.exists() || file.length() < 4L) return false
    return try {
      file.inputStream().use { input ->
        val header = ByteArray(4)
        val read = input.read(header)
        read == 4 &&
          header[0] == 0x50.toByte() && // 'P'
          header[1] == 0x4B.toByte() && // 'K'
          header[2] == 0x03.toByte() &&
          header[3] == 0x04.toByte()
      }
    } catch (_: Exception) {
      false
    }
  }
}
