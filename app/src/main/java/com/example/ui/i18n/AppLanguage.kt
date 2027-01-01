package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val shortCode: String,
  val localeTag: String,
) {
  SPANISH("es", "Español", "ES", "es-ES"),
  ENGLISH("en", "English", "EN", "en-US"),
  RUSSIAN("ru", "Русский", "RU", "ru-RU"),
  JAPANESE("ja", "日本語", "JA", "ja-JP"),
  CHINESE("zh-CN", "中文", "ZH", "zh-CN"),
  TAIWANESE("zh-TW", "繁體中文 (台灣)", "TW", "zh-TW"),
  PORTUGUESE("pt-PT", "Português", "PT", "pt-PT"),
  PORTUGUESE_BR("pt-BR", "Português Brasil", "BR", "pt-BR");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SPANISH
  }
}

data class AppStrings(
  val language: AppLanguage,
  val languageButtonTitle: String,
  val languageDialogTitle: String,
  val closeLabel: String,
  // Setup screen
  val setupHeader: String,
  val readyCount: (Int) -> String,
  val selectIso: String,
  val isoReadyFallback: String,
  val selectDataFolder: String,
  val dataFolderReadyFallback: String,
  val installAddon: String,
  val preparingInstaller: String,
  val addonInstalled: String,
  val continueLabel: String,
  val skipLabel: String,
  val cpuMaxSuffix: String,
  val cpuUnavailable: String,
  val bundledApkLabel: (String, String) -> String,
  // Thank you screen
  val thankYouTitle: String,
  val thankYouBodyDone: String,
  val thankYouBodyPartial: String,
  val enterHome: String,
  // Top bar
  val navPlay: String,
  val navMultiplayer: String,
  val navDatabase: String,
  val navStorage: String,
  val navSettings: String,
  val connectedLabel: String,
  val disconnectedLabel: String,
  val batteryLabel: String,
  // Home screen
  val playTimeLabel: String,
  val singleSession: String,
  val multipleSessions: (Int) -> String,
  val lastPlayedPrefix: String,
  val preparingShort: String,
  val releaseDateLabel: String,
  val releaseDateValue: String,
  val genreLabel: String,
  val genreValue: String,
  val developerLabel: String,
  // Empty / missing dialogs
  val emptyIsoTitle: String,
  val emptyIsoBody: String,
  val addonRequiredTitle: String,
  val addonRequiredBodyBundled: String,
  val addonRequiredBodyStore: String,
  val cancelLabel: String,
)

val LocalAppStrings = staticCompositionLocalOf { appStringsFor(AppLanguage.SPANISH) }
