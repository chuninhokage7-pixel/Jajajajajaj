package com.example.model

enum class IsoFileCategory(val label: String) {
  ALL("Todos"),
  BIN(".BIN"),
  PRX(".PRX"),
  MEDIA("Audio/Video"),
  SYSTEM("Sistema"),
}

data class IsoFileEntry(
  val path: String,
  val name: String,
  val extension: String,
  val sizeBytes: Long,
  val sectorLba: Long,
  val isDirectory: Boolean = false,
  val crc32Hex: String? = null,
) {
  val isBin: Boolean
    get() = extension.equals("BIN", ignoreCase = true)

  val category: IsoFileCategory
    get() =
      when (extension.uppercase()) {
        "BIN" -> IsoFileCategory.BIN
        "PRX",
        "PBP" -> IsoFileCategory.PRX
        "AT3",
        "PMF",
        "OMA",
        "WAV" -> IsoFileCategory.MEDIA
        "SFO",
        "PGF",
        "PNG",
        "TRG" -> IsoFileCategory.SYSTEM
        else -> IsoFileCategory.SYSTEM
      }
}

data class InstalledIsoInfo(
  val isoUriString: String,
  val displayFileName: String,
  val isoSizeBytes: Long,
  val volumeLabel: String,
  val discId: String,
  val gameTitle: String,
  val discVersion: String,
  val isMhp3rdDetected: Boolean,
  val iconPath: String?,
  val bannerPath: String?,
  val totalFiles: Int,
  val totalBinFiles: Int,
  val installedAtMillis: Long,
  val entries: List<IsoFileEntry>,
)

enum class PpssppVariant(val packageName: String, val displayName: String, val playStoreUrl: String) {
  STANDARD(
    packageName = "org.ppsspp.ppsspp",
    displayName = "PPSSPP",
    playStoreUrl = "https://play.google.com/store/apps/details?id=org.ppsspp.ppsspp",
  ),
  GOLD(
    packageName = "org.ppsspp.ppssppgold",
    displayName = "PPSSPP Gold",
    playStoreUrl = "https://play.google.com/store/apps/details?id=org.ppsspp.ppssppgold",
  ),
}

data class PpssppStatus(
  val installedVariants: List<PpssppVariant>,
  val preferredVariant: PpssppVariant,
  val autoLaunchAfterInstall: Boolean = false,
  val keepScreenAwake: Boolean = true,
) {
  val isAnyInstalled: Boolean
    get() = installedVariants.isNotEmpty()

  val activeVariant: PpssppVariant?
    get() =
      when {
        preferredVariant in installedVariants -> preferredVariant
        installedVariants.isNotEmpty() -> installedVariants.first()
        else -> null
      }
}

sealed interface InstallProgressState {
  data object Idle : InstallProgressState

  data class Running(
    val fileName: String,
    val phaseLabel: String,
    val currentEntryPath: String,
    val progress: Float,
    val processedCount: Int,
    val totalCount: Int,
    val binCountFound: Int,
    val recentEntries: List<String>,
  ) : InstallProgressState

  data class Completed(val info: InstalledIsoInfo) : InstallProgressState

  data class Failed(val message: String) : InstallProgressState
}

sealed interface LaunchResult {
  data class Launched(val variant: PpssppVariant) : LaunchResult
  data object NotInstalled : LaunchResult
  data class Error(val message: String) : LaunchResult
}

data class GameStats(
  val totalPlayTimeMs: Long = 0L,
  val sessionCount: Int = 0,
  val lastPlayedAtMillis: Long = 0L,
)

fun formatByteSize(bytes: Long): String {
  if (bytes < 0L) return "0 B"
  val kb = 1024.0
  val mb = kb * 1024.0
  val gb = mb * 1024.0
  return when {
    bytes >= gb -> String.format("%.2f GB", bytes / gb)
    bytes >= mb -> String.format("%.1f MB", bytes / mb)
    bytes >= kb -> String.format("%.1f KB", bytes / kb)
    else -> "$bytes B"
  }
}

fun formatPlayTime(millis: Long): String {
  if (millis <= 0L) return "0m 00s"
  val totalSeconds = millis / 1000L
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%dh %02dm", hours, minutes)
  } else {
    String.format("%dm %02ds", minutes, seconds)
  }
}
