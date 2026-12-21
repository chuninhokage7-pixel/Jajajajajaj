package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BundledMotorApk
import com.example.data.GameRepository
import com.example.data.Iso9660Parser
import com.example.data.MotorApkInstaller
import com.example.data.MotorInstallResult
import com.example.data.NativeCoreStatus
import com.example.data.PpssppLauncher
import com.example.data.PpssppNativeBridge
import com.example.model.GameStats
import com.example.model.InstallProgressState
import com.example.model.InstalledIsoInfo
import com.example.model.IsoFileCategory
import com.example.model.LaunchResult
import com.example.model.PpssppStatus
import com.example.model.PpssppVariant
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
)

enum class LauncherTab(val label: String) {
  HOME("Inicio"),
  FILES("Archivos"),
  SETTINGS("Motor"),
}

sealed interface UiEvent {
  data class ShowMessage(val message: String) : UiEvent
  data object OpenDocumentPicker : UiEvent
  data class CreateConfigDocument(val suggestedFileName: String) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = GameRepository(application)
  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
  val events = _events.asSharedFlow()

  private var installJob: Job? = null

  init {
    loadInitialState()
  }

  private fun loadInitialState() {
    viewModelScope.launch {
      val saved = repository.loadInstalledIso()
      val setupDone = repository.isSetupCompleted()
      val ppssppStatus = buildPpssppStatus()
      val nativeStatus = PpssppNativeBridge.probeDevice(getApplication())
      val bundledApk = MotorApkInstaller.findBundledApk(getApplication())
      val stats = repository.finishActiveSessionIfAny()
      _uiState.update {
        it.copy(
          isLoadingInitial = false,
          isSetupCompleted = setupDone,
          installedIso = saved,
          ppssppStatus = ppssppStatus,
          nativeCoreStatus = nativeStatus,
          bundledMotorApk = bundledApk,
          gameStats = stats,
        )
      }
    }
  }

  fun completeSetup() {
    repository.setSetupCompleted(true)
    _uiState.update { it.copy(isSetupCompleted = true) }
  }

  fun refreshPpssppStatus() {
    val updated = buildPpssppStatus()
    val nativeStatus = PpssppNativeBridge.probeDevice(getApplication())
    val bundledApk = MotorApkInstaller.findBundledApk(getApplication())
    val stats = repository.finishActiveSessionIfAny()
    _uiState.update {
      it.copy(
        ppssppStatus = updated,
        nativeCoreStatus = nativeStatus,
        bundledMotorApk = bundledApk,
        gameStats = stats,
      )
    }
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
    val discId = (_uiState.value.installedIso?.discId ?: "ULJM05800").replace("-", "")
    _events.tryEmit(UiEvent.CreateConfigDocument("${discId}_ppsspp.ini"))
  }

  fun exportPpssppConfigToUri(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val status = _uiState.value.nativeCoreStatus ?: PpssppNativeBridge.probeDevice(getApplication())
        val discId = _uiState.value.installedIso?.discId ?: "ULJM-05800"
        val content =
          PpssppNativeBridge.generateOptimizedMhp3rdConfig(
            discId = discId,
            deviceStatus = status,
            preferredVariant = _uiState.value.ppssppStatus.preferredVariant,
          )
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
          os.write(content.toByteArray(Charsets.UTF_8))
          os.flush()
        } ?: throw IOException("No se pudo escribir el archivo.")
        _events.tryEmit(UiEvent.ShowMessage("Perfil .ini exportado correctamente."))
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
