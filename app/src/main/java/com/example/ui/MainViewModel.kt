package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdHocNetworkHelper
import com.example.data.AdHocSettings
import com.example.data.BundledMotorApk
import com.example.data.DataFolderSummary
import com.example.data.DatabaseCategory
import com.example.data.GameRepository
import com.example.data.IniTarget
import com.example.data.Iso9660Parser
import com.example.data.LocalLanInfo
import com.example.data.MotorApkInstaller
import com.example.data.MotorInstallResult
import com.example.data.NativeCoreStatus
import com.example.data.PpssppDataFolderHelper
import com.example.data.PpssppIniSettings
import com.example.data.PpssppLauncher
import com.example.data.PpssppNativeBridge
import com.example.model.GameStats
import com.example.model.InstallProgressState
import com.example.model.InstalledIsoInfo
import com.example.model.IsoFileCategory
import com.example.model.LaunchResult
import com.example.model.PpssppStatus
import com.example.model.PpssppVariant
import com.example.ui.i18n.AppLanguage
import java.io.FileInputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
  val isLoadingInitial: Boolean = true,
  val isSetupCompleted: Boolean = false,
  val showThankYouScreen: Boolean = false,
  val dataFolderUri: String? = null,
  val dataFolderName: String? = null,
  val installedIso: InstalledIsoInfo? = null,
  val installState: InstallProgressState = InstallProgressState.Idle,
  val ppssppStatus: PpssppStatus = PpssppStatus(emptyList(), PpssppVariant.STANDARD),
  val nativeCoreStatus: NativeCoreStatus? = null,
  val bundledMotorApk: BundledMotorApk? = null,
  val isInstallingMotorApk: Boolean = false,
  val searchQuery: String = "",
  val selectedCategory: IsoFileCategory = IsoFileCategory.BIN,
  val currentTab: LauncherTab = LauncherTab.HOME,
  val showPpssppMissingDialog: Boolean = false,
  val gameStats: GameStats = GameStats(),
  val lanInfo: LocalLanInfo = LocalLanInfo(false, "Sin conexión", null),
  val adHocSettings: AdHocSettings = AdHocSettings(),
  val dbCategory: DatabaseCategory = DatabaseCategory.MONSTERS,
  val dbSearchQuery: String = "",
  val dbFavorites: Set<String> = emptySet(),
  val dbFavoritesOnly: Boolean = false,
  val appLanguage: AppLanguage = AppLanguage.SPANISH,
  val storageSubTab: StorageSubTab = StorageSubTab.SAVES,
  val dataFolderSummary: DataFolderSummary? = null,
  val isDataFolderBusy: Boolean = false,
  val iniTarget: IniTarget = IniTarget.GLOBAL,
  val iniFileName: String = "ppsspp.ini",
  val iniSettings: PpssppIniSettings = PpssppIniSettings(),
  val isIniBusy: Boolean = false,
)

enum class StorageSubTab {
  SAVES,
  ISO_FILES,
}

enum class LauncherTab(val label: String) {
  HOME("Inicio"),
  MULTIPLAYER("Multiplayer"),
  DATABASE("Database"),
  FILES("Almacenamiento"),
  SETTINGS("Ajustes"),
}

sealed interface UiEvent {
  data class ShowMessage(val message: String) : UiEvent
  data object OpenDocumentPicker : UiEvent
  data object OpenDataFolderPicker : UiEvent
  data class CreateConfigDocument(val suggestedFileName: String) : UiEvent
  data class CreateZipBackup(val suggestedFileName: String) : UiEvent
  data object OpenZipRestorePicker : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = GameRepository(application)
  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  private var installJob: Job? = null
  @Volatile private var pendingNetworkExport: Boolean = false

  init {
    loadInitialState()
  }

  private fun loadInitialState() {
    viewModelScope.launch {
      val saved = repository.loadInstalledIso()
      val setupDone = repository.isSetupCompleted()
      val dataFolderUri = repository.getDataFolderUri()
      val dataFolderName = repository.getDataFolderName()
      val ppssppStatus = buildPpssppStatus()
      val nativeStatus = PpssppNativeBridge.probeDevice(getApplication())
      val bundledApk = MotorApkInstaller.findBundledApk(getApplication())
      val stats = repository.finishActiveSessionIfAny()
      val lanInfo = AdHocNetworkHelper.inspectLocalLan(getApplication())
      val adHoc = repository.getAdHocSettings()
      val savedLanguage = AppLanguage.fromCode(repository.getLanguageCode())
      val savedFavorites = repository.getDatabaseFavorites()
      _uiState.update {
        it.copy(
          isLoadingInitial = false,
          isSetupCompleted = setupDone,
          dataFolderUri = dataFolderUri,
          dataFolderName = dataFolderName,
          installedIso = saved,
          ppssppStatus = ppssppStatus,
          nativeCoreStatus = nativeStatus,
          bundledMotorApk = bundledApk,
          gameStats = stats,
          lanInfo = lanInfo,
          adHocSettings = adHoc,
          appLanguage = savedLanguage,
          dbFavorites = savedFavorites,
        )
      }
      if (dataFolderUri != null) {
        refreshDataFolder()
        loadIniFromDataFolder(IniTarget.GLOBAL)
      }
    }
  }

  fun setAppLanguage(language: AppLanguage) {
    repository.setLanguageCode(language.code)
    _uiState.update { it.copy(appLanguage = language) }
  }

  fun selectStorageSubTab(tab: StorageSubTab) {
    _uiState.update { it.copy(storageSubTab = tab) }
    if (tab == StorageSubTab.SAVES && _uiState.value.dataFolderUri != null) {
      refreshDataFolder()
    }
  }

  fun refreshDataFolder() {
    val folderUri = _uiState.value.dataFolderUri ?: return
    val discId = _uiState.value.installedIso?.discId ?: "ULJM05800"
    viewModelScope.launch {
      _uiState.update { it.copy(isDataFolderBusy = true) }
      val summary =
        try {
          PpssppDataFolderHelper.inspect(getApplication(), folderUri, discId)
        } catch (_: Exception) {
          null
        }
      _uiState.update { it.copy(dataFolderSummary = summary, isDataFolderBusy = false) }
    }
  }

  fun requestBackupSavedataZip() {
    if (_uiState.value.dataFolderUri == null) {
      _events.tryEmit(UiEvent.OpenDataFolderPicker)
      return
    }
    _events.tryEmit(UiEvent.CreateZipBackup("MHP3rd_SAVEDATA_backup.zip"))
  }

  fun backupSavedataToZip(destinationZipUri: Uri) {
    val folderUri = _uiState.value.dataFolderUri ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isDataFolderBusy = true) }
      val result = PpssppDataFolderHelper.exportSavedataZip(getApplication(), folderUri, destinationZipUri)
      _uiState.update { it.copy(isDataFolderBusy = false) }
      if (result.success) {
        _events.tryEmit(UiEvent.ShowMessage("Respaldo ZIP creado (${result.fileCount} archivos)."))
      } else {
        _events.tryEmit(UiEvent.ShowMessage(result.errorMessage ?: "Error al crear respaldo ZIP."))
      }
    }
  }

  fun requestRestoreSavedataZip() {
    if (_uiState.value.dataFolderUri == null) {
      _events.tryEmit(UiEvent.OpenDataFolderPicker)
      return
    }
    _events.tryEmit(UiEvent.OpenZipRestorePicker)
  }

  fun restoreSavedataFromZip(sourceZipUri: Uri) {
    val folderUri = _uiState.value.dataFolderUri ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isDataFolderBusy = true) }
      val result = PpssppDataFolderHelper.restoreSavedataZip(getApplication(), folderUri, sourceZipUri)
      _uiState.update { it.copy(isDataFolderBusy = false) }
      if (result.success) {
        _events.tryEmit(UiEvent.ShowMessage("Partidas restauradas (${result.fileCount} archivos)."))
        refreshDataFolder()
      } else {
        _events.tryEmit(UiEvent.ShowMessage(result.errorMessage ?: "Error al restaurar respaldo ZIP."))
      }
    }
  }

  fun selectIniTarget(target: IniTarget) {
    _uiState.update { it.copy(iniTarget = target) }
    loadIniFromDataFolder(target)
  }

  fun updateIniSettings(transform: (PpssppIniSettings) -> PpssppIniSettings) {
    _uiState.update { it.copy(iniSettings = transform(it.iniSettings)) }
  }

  fun loadIniFromDataFolder(target: IniTarget = _uiState.value.iniTarget) {
    val folderUri = _uiState.value.dataFolderUri ?: return
    val discId = _uiState.value.installedIso?.discId ?: "ULJM05800"
    viewModelScope.launch {
      _uiState.update { it.copy(isIniBusy = true) }
      val result = PpssppDataFolderHelper.loadIniSettings(getApplication(), folderUri, target, discId)
      result.onSuccess { (fileName, settings) ->
        _uiState.update {
          it.copy(
            iniFileName = fileName,
            iniSettings = settings,
            isIniBusy = false,
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(isIniBusy = false) }
        _events.tryEmit(UiEvent.ShowMessage(err.localizedMessage ?: "No se pudo leer ppsspp.ini."))
      }
    }
  }

  fun saveIniToDataFolder() {
    val folderUri = _uiState.value.dataFolderUri
    if (folderUri == null) {
      _events.tryEmit(UiEvent.OpenDataFolderPicker)
      return
    }
    val target = _uiState.value.iniTarget
    val discId = _uiState.value.installedIso?.discId ?: "ULJM05800"
    val settings = _uiState.value.iniSettings
    viewModelScope.launch {
      _uiState.update { it.copy(isIniBusy = true) }
      val result = PpssppDataFolderHelper.saveIniSettings(getApplication(), folderUri, target, discId, settings)
      _uiState.update { it.copy(isIniBusy = false) }
      result.onSuccess { fileName ->
        _events.tryEmit(UiEvent.ShowMessage("Guardado en PSP/SYSTEM/$fileName"))
        refreshDataFolder()
      }.onFailure { err ->
        _events.tryEmit(UiEvent.ShowMessage(err.localizedMessage ?: "Error al guardar el archivo .ini."))
      }
    }
  }

  fun toggleDbFavorite(id: String) {
    val updated = _uiState.value.dbFavorites.toMutableSet()
    if (!updated.add(id)) updated.remove(id)
    repository.saveDatabaseFavorites(updated)
    _uiState.update { it.copy(dbFavorites = updated) }
  }

  fun toggleDbFavoritesOnly() {
    _uiState.update { it.copy(dbFavoritesOnly = !it.dbFavoritesOnly) }
  }

  fun proceedToThankYou() {
    _uiState.update { it.copy(showThankYouScreen = true) }
  }

  fun backFromThankYou() {
    _uiState.update { it.copy(showThankYouScreen = false) }
  }

  fun completeSetup() {
    repository.setSetupCompleted(true)
    _uiState.update { it.copy(isSetupCompleted = true, showThankYouScreen = false) }
  }

  fun refreshPpssppStatus() {
    val updated = buildPpssppStatus()
    val nativeStatus = PpssppNativeBridge.probeDevice(getApplication())
    val bundledApk = MotorApkInstaller.findBundledApk(getApplication())
    val stats = repository.finishActiveSessionIfAny()
    val lanInfo = AdHocNetworkHelper.inspectLocalLan(getApplication())
    _uiState.update {
      it.copy(
        ppssppStatus = updated,
        nativeCoreStatus = nativeStatus,
        bundledMotorApk = bundledApk,
        gameStats = stats,
        lanInfo = lanInfo,
      )
    }
  }

  fun refreshLanInfo() {
    val lanInfo = AdHocNetworkHelper.inspectLocalLan(getApplication())
    _uiState.update { it.copy(lanInfo = lanInfo) }
  }

  fun updateAdHocSettings(transform: (AdHocSettings) -> AdHocSettings) {
    val updated = transform(_uiState.value.adHocSettings)
    repository.saveAdHocSettings(updated)
    _uiState.update { it.copy(adHocSettings = updated) }
  }

  fun randomizeVirtualMac() {
    updateAdHocSettings { it.copy(virtualMac = AdHocNetworkHelper.generateRandomPspMac()) }
  }

  fun notifyCopied(message: String) {
    _events.tryEmit(UiEvent.ShowMessage(message))
  }

  fun requestExportNetworkConfig() {
    pendingNetworkExport = true
    _events.tryEmit(UiEvent.CreateConfigDocument("mhp3rd_adhoc_network.ini"))
  }

  fun selectDatabaseCategory(category: DatabaseCategory) {
    _uiState.update { it.copy(dbCategory = category) }
  }

  fun updateDatabaseSearchQuery(query: String) {
    _uiState.update { it.copy(dbSearchQuery = query) }
  }

  fun installBundledMotorApk() {
    if (_uiState.value.isInstallingMotorApk) return
    _uiState.update { it.copy(isInstallingMotorApk = true, showPpssppMissingDialog = false) }
    viewModelScope.launch {
      val result = MotorApkInstaller.extractAndLaunchInstaller(getApplication())
      _uiState.update { it.copy(isInstallingMotorApk = false) }
      when (result) {
        MotorInstallResult.InstallerOpened -> {
          _events.tryEmit(UiEvent.ShowMessage("Abriendo instalador de Android para PPSSPP…"))
        }
        MotorInstallResult.PermissionRequired -> {
          _events.tryEmit(
            UiEvent.ShowMessage("Activa 'Instalar apps desconocidas' para esta app y pulsa instalar de nuevo.")
          )
        }
        MotorInstallResult.NotFound -> {
          _events.tryEmit(
            UiEvent.ShowMessage("No se encontró ningún .apk en la carpeta motor/.")
          )
        }
        is MotorInstallResult.Error -> {
          _events.tryEmit(UiEvent.ShowMessage(result.message))
        }
      }
    }
  }

  fun requestExportPpssppConfig() {
    pendingNetworkExport = false
    val discId = (_uiState.value.installedIso?.discId ?: "ULJM05800").replace("-", "")
    _events.tryEmit(UiEvent.CreateConfigDocument("${discId}_ppsspp.ini"))
  }

  fun exportPpssppConfigToUri(uri: Uri) {
    val exportNetworkOnly = pendingNetworkExport
    pendingNetworkExport = false
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val content =
          if (exportNetworkOnly) {
            AdHocNetworkHelper.buildNetworkIniConfig(
              settings = _uiState.value.adHocSettings,
              localIp = _uiState.value.lanInfo.localIpv4,
            )
          } else {
            val status = _uiState.value.nativeCoreStatus ?: PpssppNativeBridge.probeDevice(getApplication())
            val discId = _uiState.value.installedIso?.discId ?: "ULJM-05800"
            PpssppNativeBridge.generateOptimizedMhp3rdConfig(
              discId = discId,
              deviceStatus = status,
              preferredVariant = _uiState.value.ppssppStatus.preferredVariant,
            )
          }
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
          os.write(content.toByteArray(Charsets.UTF_8))
          os.flush()
        } ?: throw IOException("No se pudo escribir el archivo.")
        val okMsg =
          if (exportNetworkOnly) "Bloque de red Ad-Hoc exportado." else "Perfil .ini exportado correctamente."
        _events.tryEmit(UiEvent.ShowMessage(okMsg))
      } catch (e: Exception) {
        _events.tryEmit(UiEvent.ShowMessage(e.localizedMessage ?: "Error al exportar configuración."))
      }
    }
  }

  private fun buildPpssppStatus(): PpssppStatus {
    val installed = PpssppLauncher.detectInstalledVariants(getApplication())
    val preferred = repository.getPreferredVariant()
    return PpssppStatus(
      installedVariants = installed,
      preferredVariant = preferred,
      autoLaunchAfterInstall = repository.getAutoLaunchAfterInstall(),
      keepScreenAwake = repository.getKeepScreenAwake(),
    )
  }

  fun selectTab(tab: LauncherTab) {
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun requestOpenIsoPicker() {
    _events.tryEmit(UiEvent.OpenDocumentPicker)
  }

  fun requestOpenDataFolderPicker() {
    _events.tryEmit(UiEvent.OpenDataFolderPicker)
  }

  fun onDataFolderUriSelected(uri: Uri) {
    val app = getApplication<Application>()
    try {
      app.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
      )
    } catch (_: SecurityException) {
      try {
        app.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      } catch (_: SecurityException) {
        // Provider only allows temporary access
      }
    }

    val folderName =
      try {
        DocumentsContract.getTreeDocumentId(uri)
          .substringAfter(':')
          .trim('/')
          .substringAfterLast('/')
          .ifBlank { "Carpeta de datos" }
      } catch (_: Exception) {
        uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Carpeta de datos" } ?: "Carpeta de datos"
      }

    repository.setDataFolder(uri.toString(), folderName)
    _uiState.update {
      it.copy(
        dataFolderUri = uri.toString(),
        dataFolderName = folderName,
      )
    }
    _events.tryEmit(UiEvent.ShowMessage("Carpeta de datos lista: $folderName"))
    refreshDataFolder()
    loadIniFromDataFolder(_uiState.value.iniTarget)
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun selectCategory(category: IsoFileCategory) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun dismissPpssppMissingDialog() {
    _uiState.update { it.copy(showPpssppMissingDialog = false) }
  }

  fun setPreferredVariant(variant: PpssppVariant) {
    repository.setPreferredVariant(variant)
    refreshPpssppStatus()
  }

  fun setAutoLaunchAfterInstall(enabled: Boolean) {
    repository.setAutoLaunchAfterInstall(enabled)
    refreshPpssppStatus()
  }

  fun setKeepScreenAwake(enabled: Boolean) {
    repository.setKeepScreenAwake(enabled)
    refreshPpssppStatus()
  }

  fun onIsoUriSelected(uri: Uri) {
    val app = getApplication<Application>()
    // Persist read permission so PPSSPP can launch the ISO across app restarts
    try {
      app.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    } catch (_: SecurityException) {
      // Some providers return temporary grants only; installation still works
    }

    val (displayName, knownSize) = repository.queryDisplayNameAndSize(uri)
    if (displayName.endsWith(".cso", ignoreCase = true)) {
      _uiState.update {
        it.copy(
          installState =
            InstallProgressState.Failed(
              "El archivo seleccionado está comprimido (.CSO). Selecciona la imagen sin comprimir en formato .ISO para leer los archivos .BIN."
            )
        )
      }
      return
    }

    startIsoInstallation(uri, displayName, knownSize)
  }

  fun rescanCurrentIso() {
    val current = _uiState.value.installedIso ?: return
    val uri = Uri.parse(current.isoUriString)
    startIsoInstallation(uri, current.displayFileName, current.isoSizeBytes)
  }

  private fun startIsoInstallation(uri: Uri, displayName: String, knownSize: Long) {
    installJob?.cancel()
    val app = getApplication<Application>()
    val recentLog = ArrayDeque<String>()

    _uiState.update {
      it.copy(
        installState =
          InstallProgressState.Running(
            fileName = displayName,
            phaseLabel = "Abriendo imagen ISO…",
            currentEntryPath = displayName,
            progress = 0.02f,
            processedCount = 0,
            totalCount = 1,
            binCountFound = 0,
            recentEntries = emptyList(),
          )
      )
    }

    installJob =
      viewModelScope.launch(Dispatchers.IO) {
        try {
          val pfd =
            app.contentResolver.openFileDescriptor(uri, "r")
              ?: throw IOException("No se pudo abrir el archivo seleccionado. Verifica los permisos.")

          val parsed =
            pfd.use { descriptor ->
              FileInputStream(descriptor.fileDescriptor).use { fis ->
                Iso9660Parser.parseChannel(
                  channel = fis.channel,
                  displayFileName = displayName,
                  knownSizeBytes = knownSize,
                  outputAssetDir = repository.getAssetDir(),
                ) { update ->
                  if (update.currentEntryPath.isNotBlank() &&
                    (recentLog.isEmpty() || recentLog.last() != update.currentEntryPath)
                  ) {
                    recentLog.addLast(update.currentEntryPath)
                    while (recentLog.size > 6) recentLog.removeFirst()
                  }

                  _uiState.update { state ->
                    state.copy(
                      installState =
                        InstallProgressState.Running(
                          fileName = displayName,
                          phaseLabel = update.phaseLabel,
                          currentEntryPath = update.currentEntryPath,
                          progress = update.progress,
                          processedCount = update.processedCount,
                          totalCount = update.totalCount,
                          binCountFound = update.binCountFound,
                          recentEntries = recentLog.toList(),
                        )
                    )
                  }
                }
              }
            }

          val installedInfo =
            InstalledIsoInfo(
              isoUriString = uri.toString(),
              displayFileName = displayName,
              isoSizeBytes = parsed.totalSizeBytes,
              volumeLabel = parsed.volumeLabel,
              discId = parsed.discId,
              gameTitle = parsed.gameTitle,
              discVersion = parsed.discVersion,
              isMhp3rdDetected = parsed.isMhp3rdDetected,
              iconPath = parsed.iconFilePath,
              bannerPath = parsed.bannerFilePath,
              totalFiles = parsed.entries.size,
              totalBinFiles = parsed.entries.count { it.isBin },
              installedAtMillis = System.currentTimeMillis(),
              entries = parsed.entries,
            )

          repository.saveInstalledIso(installedInfo)
          _uiState.update {
            it.copy(
              installedIso = installedInfo,
              installState = InstallProgressState.Completed(installedInfo),
              currentTab = LauncherTab.HOME,
            )
          }

          if (_uiState.value.ppssppStatus.autoLaunchAfterInstall) {
            launchInPpsspp()
          }
        } catch (_: CancellationException) {
          _uiState.update { it.copy(installState = InstallProgressState.Idle) }
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              installState =
                InstallProgressState.Failed(
                  e.localizedMessage ?: "El archivo seleccionado no es una imagen ISO9660 válida."
                )
            )
          }
        }
      }
  }

  fun cancelInstallation() {
    installJob?.cancel()
    installJob = null
    _uiState.update { it.copy(installState = InstallProgressState.Idle) }
  }

  fun dismissInstallModal() {
    _uiState.update { it.copy(installState = InstallProgressState.Idle) }
  }

  fun launchInPpsspp() {
    val iso = _uiState.value.installedIso
    if (iso == null) {
      requestOpenIsoPicker()
      return
    }
    refreshPpssppStatus()
    val status = _uiState.value.ppssppStatus
    if (!status.isAnyInstalled) {
      _uiState.update { it.copy(showPpssppMissingDialog = true) }
      return
    }

    when (
      val result =
        PpssppLauncher.launchIsoInPpsspp(
          context = getApplication(),
          isoUri = Uri.parse(iso.isoUriString),
          preferredVariant = status.preferredVariant,
        )
    ) {
      is LaunchResult.Launched -> {
        repository.markSessionStarted()
        _events.tryEmit(UiEvent.ShowMessage("Abriendo en ${result.variant.displayName}…"))
      }
      LaunchResult.NotInstalled -> {
        _uiState.update { it.copy(showPpssppMissingDialog = true) }
      }
      is LaunchResult.Error -> {
        _events.tryEmit(UiEvent.ShowMessage(result.message))
      }
    }
  }

  fun openPpssppPlayStore() {
    PpssppLauncher.openPlayStoreForPpsspp(getApplication(), _uiState.value.ppssppStatus.preferredVariant)
    _uiState.update { it.copy(showPpssppMissingDialog = false) }
  }

  fun unlinkIso() {
    viewModelScope.launch {
      repository.clearInstalledIso()
      repository.setSetupCompleted(false)
      _uiState.update {
        it.copy(
          isSetupCompleted = false,
          installedIso = null,
          installState = InstallProgressState.Idle,
          currentTab = LauncherTab.HOME,
          searchQuery = "",
        )
      }
      _events.tryEmit(UiEvent.ShowMessage("Registro ISO eliminado. Puedes elegir otro archivo."))
    }
  }
}
