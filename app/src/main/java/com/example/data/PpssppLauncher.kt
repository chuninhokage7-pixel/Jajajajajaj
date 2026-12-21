package com.example.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.model.LaunchResult
import com.example.model.PpssppVariant

/**
 * Detects installed PPSSPP emulator builds and dispatches the selected ISO URI
 * using Android read-permission grants without requiring broad storage access.
 */
object PpssppLauncher {

  fun detectInstalledVariants(context: Context): List<PpssppVariant> {
    val pm = context.packageManager
    return PpssppVariant.entries.filter { variant ->
      isPackageInstalled(pm, variant.packageName)
    }
  }

  private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(packageName, 0)
      }
      true
    } catch (_: PackageManager.NameNotFoundException) {
      false
    }
  }

  fun launchIsoInPpsspp(
    context: Context,
    isoUri: Uri,
    preferredVariant: PpssppVariant,
  ): LaunchResult {
    val installed = detectInstalledVariants(context)
    if (installed.isEmpty()) return LaunchResult.NotInstalled

    val target = if (preferredVariant in installed) preferredVariant else installed.first()

    // Ensure target emulator gets read access to our SAF content URI
    try {
      context.grantUriPermission(
        target.packageName,
        isoUri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    } catch (_: Exception) {
      // Some providers only honor grants attached to the Intent itself
    }

    // Attempt 1: Direct PPSSPP PpssppActivity component with ISO data URI
    val explicitIntent =
      Intent(Intent.ACTION_VIEW).apply {
        component = ComponentName(target.packageName, "org.ppsspp.ppsspp.PpssppActivity")
        setDataAndType(isoUri, "application/octet-stream")
        putExtra("org.ppsspp.ppsspp.Shortcuts", isoUri.toString())
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }

    try {
      context.startActivity(explicitIntent)
      return LaunchResult.Launched(target)
    } catch (_: Exception) {
      // Fallback below
    }

    // Attempt 2: Package-scoped ACTION_VIEW letting PPSSPP resolve its entry activity
    val packageIntent =
      Intent(Intent.ACTION_VIEW).apply {
        `package` = target.packageName
        setDataAndType(isoUri, "application/octet-stream")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }

    try {
      context.startActivity(packageIntent)
      return LaunchResult.Launched(target)
    } catch (_: Exception) {
      // Fallback below
    }

    // Attempt 3: Generic ACTION_VIEW with *//* MIME type inside PPSSPP
    val broadMimeIntent =
      Intent(Intent.ACTION_VIEW).apply {
        `package` = target.packageName
        setDataAndType(isoUri, "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }

    return try {
      context.startActivity(broadMimeIntent)
      LaunchResult.Launched(target)
    } catch (e: Exception) {
      // Attempt 4: Launch PPSSPP home if direct ISO intent isn't accepted on this build
      val launcherIntent = context.packageManager.getLaunchIntentForPackage(target.packageName)
      if (launcherIntent != null) {
        try {
          launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          context.startActivity(launcherIntent)
          LaunchResult.Launched(target)
        } catch (err: Exception) {
          LaunchResult.Error(err.localizedMessage ?: "Error al iniciar ${target.displayName}")
        }
      } else {
        LaunchResult.Error(e.localizedMessage ?: "No se pudo iniciar ${target.displayName}")
      }
    }
  }

  fun openPlayStoreForPpsspp(context: Context, variant: PpssppVariant = PpssppVariant.STANDARD) {
    val marketIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${variant.packageName}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
      val webIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse(variant.playStoreUrl)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(webIntent)
    }
  }
}
