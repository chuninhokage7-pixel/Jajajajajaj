package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.BackgroundMusicManager
import com.example.audio.MusicTrack
import com.example.model.InstallProgressState
import com.example.ui.LauncherTab
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.components.LacquerCard
import com.example.ui.components.LauncherTopBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.i18n.extraStringsFor
import com.example.ui.screens.AnimatedLoadingScreen
import com.example.ui.screens.DatabaseScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstallingDialog
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.ThankYouScreen
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.Mhp3rdLauncherTheme
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.VermilionPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    hideSystemBars()
    setContent {
      Mhp3rdLauncherTheme {
        Mhp3rdLauncherApp(viewModel = viewModel)
      }
    }
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      hideSystemBars()
    }
  }

  private fun hideSystemBars() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }
}

@Composable
private fun Mhp3rdLauncherApp(viewModel: MainViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val appStrings = remember(uiState.appLanguage) { appStringsFor(uiState.appLanguage) }
  val extraStrings = remember(uiState.appLanguage) { extraStringsFor(uiState.appLanguage) }
  CompositionLocalProvider(
    LocalAppStrings provides appStrings,
    LocalExtraStrings provides extraStrings,
  ) {
    Mhp3rdLauncherAppContent(viewModel = viewModel)
  }
}

@Composable
private fun Mhp3rdLauncherAppContent(viewModel: MainViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current
  val view = LocalView.current
  val coroutineScope = rememberCoroutineScope()
  val musicManager = remember(view.context) { BackgroundMusicManager(view.context) }
  var showFirstLaunchLoader by remember { mutableStateOf(true) }
  var isTransitioningToThanks by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.isLoadingInitial, uiState.isSetupCompleted) {
    if (!uiState.isLoadingInitial) {
      if (!uiState.isSetupCompleted && showFirstLaunchLoader) {
        delay(1600L)
      }
      showFirstLaunchLoader = false
    }
  }

  LaunchedEffect(
    uiState.isLoadingInitial,
    showFirstLaunchLoader,
    uiState.isSetupCompleted,
    uiState.showThankYouScreen,
    isTransitioningToThanks,
  ) {
    if (isTransitioningToThanks) return@LaunchedEffect
    when {
      uiState.isLoadingInitial || (!uiState.isSetupCompleted && showFirstLaunchLoader) -> Unit
      !uiState.isSetupCompleted && !uiState.showThankYouScreen -> {
        musicManager.playTrack(
          track = MusicTrack.PROOF_SETUP,
          volume = 0.6f,
          fadeInMs = 350L,
          fadeOutOldMs = 450L,
        )
      }
      else -> {
        musicManager.playTrack(
          track = MusicTrack.LIFE_MAIN,
          volume = 1.0f,
          fadeInMs = 450L,
          fadeOutOldMs = 450L,
        )
      }
    }
  }

  val keepAwake = uiState.ppssppStatus.keepScreenAwake && uiState.installState is InstallProgressState.Running
  DisposableEffect(view, keepAwake) {
    val window = (view.context as? ComponentActivity)?.window
    if (keepAwake) {
      window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  DisposableEffect(lifecycleOwner, musicManager) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          viewModel.refreshPpssppStatus()
          viewModel.refreshLanInfo()
          musicManager.onResume()
        }
        Lifecycle.Event.ON_PAUSE -> {
          musicManager.onPause()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(musicManager) {
    onDispose {
      musicManager.release()
    }
  }

  val openDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        viewModel.onIsoUriSelected(uri)
      }
    }

  val openDataFolderLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
      if (uri != null) {
        viewModel.onDataFolderUriSelected(uri)
      }
    }

  val createConfigLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
      if (uri != null) {
        viewModel.exportPpssppConfigToUri(uri)
      }
    }

  val createZipBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
      if (uri != null) {
        viewModel.backupSavedataToZip(uri)
      }
    }

  val openZipRestoreLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        viewModel.restoreSavedataFromZip(uri)
      }
    }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        UiEvent.OpenDocumentPicker -> {
          openDocumentLauncher.launch(
            arrayOf("application/octet-stream", "application/x-iso9660-image", "*/*")
          )
        }
        UiEvent.OpenDataFolderPicker -> {
          openDataFolderLauncher.launch(null)
        }
        is UiEvent.CreateConfigDocument -> {
          createConfigLauncher.launch(event.suggestedFileName)
        }
        is UiEvent.CreateZipBackup -> {
          createZipBackupLauncher.launch(event.suggestedFileName)
        }
        UiEvent.OpenZipRestorePicker -> {
          openZipRestoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        }
      }
    }
  }

  if (uiState.isLoadingInitial || (!uiState.isSetupCompleted && showFirstLaunchLoader)) {
    AnimatedLoadingScreen()
    return
  }

  val installedIso = uiState.installedIso
  val dataFolderSelected = uiState.dataFolderUri != null
  val addonReady =
    uiState.ppssppStatus.isAnyInstalled || uiState.nativeCoreStatus?.isEmbeddedCoreLoaded == true
  val setupCompletedSteps =
    (if (installedIso != null) 1 else 0) +
      (if (dataFolderSelected) 1 else 0) +
      (if (addonReady) 1 else 0)

  if (!uiState.isSetupCompleted) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (uiState.showThankYouScreen) {
        ThankYouScreen(
          completedSteps = setupCompletedSteps,
          onEnterLauncherClick = { viewModel.completeSetup() },
          onBackClick = { viewModel.backFromThankYou() },
        )
      } else {
        SetupScreen(
          isoInstalled = installedIso != null,
          isoFileName = installedIso?.displayFileName,
          dataFolderSelected = dataFolderSelected,
          dataFolderName = uiState.dataFolderName,
          ppssppStatus = uiState.ppssppStatus,
          nativeCoreStatus = uiState.nativeCoreStatus,
          bundledMotorApk = uiState.bundledMotorApk,
          isInstallingMotorApk = uiState.isInstallingMotorApk,
          onSelectIsoClick = { viewModel.requestOpenIsoPicker() },
          onSelectDataFolderClick = { viewModel.requestOpenDataFolderPicker() },
          onInstallBundledApkClick = { viewModel.installBundledMotorApk() },
          onInstallPpssppClick = { viewModel.openPpssppPlayStore() },
          onContinueClick = {
            if (!isTransitioningToThanks) {
              isTransitioningToThanks = true
              coroutineScope.launch {
                musicManager.fadeOutCurrent(durationMs = 750L)
                viewModel.proceedToThankYou()
                isTransitioningToThanks = false
              }
            }
          },
          onSkipClick = {
            if (!isTransitioningToThanks) {
              isTransitioningToThanks = true
              coroutineScope.launch {
                musicManager.fadeOutCurrent(durationMs = 750L)
                viewModel.proceedToThankYou()
                isTransitioningToThanks = false
              }
            }
          },
          currentLanguage = uiState.appLanguage,
          onLanguageSelected = { viewModel.setAppLanguage(it) },
        )
      }
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(16.dp),
      )
    }
  } else {
    BackHandler(enabled = uiState.currentTab != LauncherTab.HOME) {
      viewModel.selectTab(LauncherTab.HOME)
    }

    val onPrimaryLaunchClick = {
      when {
        installedIso == null -> viewModel.requestOpenIsoPicker()
        addonReady -> viewModel.launchInPpsspp()
        uiState.bundledMotorApk != null -> viewModel.installBundledMotorApk()
        else -> viewModel.openPpssppPlayStore()
      }
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        LauncherTopBar(
          currentTab = uiState.currentTab,
          onJugarClick = {
            if (uiState.currentTab == LauncherTab.HOME) {
              onPrimaryLaunchClick()
            } else {
              viewModel.selectTab(LauncherTab.HOME)
            }
          },
          onStorageClick = { viewModel.selectTab(LauncherTab.FILES) },
          onMultiplayerClick = {
            viewModel.refreshLanInfo()
            viewModel.selectTab(LauncherTab.MULTIPLAYER)
          },
          onDatabaseClick = { viewModel.selectTab(LauncherTab.DATABASE) },
          onSettingsClick = { viewModel.selectTab(LauncherTab.SETTINGS) },
        )

        if (uiState.currentTab != LauncherTab.HOME) {
          HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        ) {
          AnimatedContent(
            targetState = uiState.currentTab,
            transitionSpec = {
              val goingRight = targetState.ordinal >= initialState.ordinal
              val slideIn = slideInHorizontally(tween(220)) { w -> if (goingRight) w / 10 else -w / 10 }
              val slideOut = slideOutHorizontally(tween(180)) { w -> if (goingRight) -w / 10 else w / 10 }
              (slideIn + fadeIn(tween(220))) togetherWith (slideOut + fadeOut(tween(160)))
            },
            label = "launcher_tab_transition",
          ) { tab ->
            when (tab) {
              LauncherTab.HOME -> {
                HomeScreen(
                  info = installedIso,
                  gameStats = uiState.gameStats,
                  ppssppStatus = uiState.ppssppStatus,
                  nativeCoreStatus = uiState.nativeCoreStatus,
                  bundledMotorApk = uiState.bundledMotorApk,
                  isInstallingMotorApk = uiState.isInstallingMotorApk,
                  onPlayClick = { viewModel.launchInPpsspp() },
                  onChangeIsoClick = { viewModel.requestOpenIsoPicker() },
                  onInstallBundledApkClick = { viewModel.installBundledMotorApk() },
                  onInstallPpssppClick = { viewModel.openPpssppPlayStore() },
                )
              }
              LauncherTab.FILES -> {
                FilesScreen(
                  info = installedIso,
                  searchQuery = uiState.searchQuery,
                  selectedCategory = uiState.selectedCategory,
                  activeSubTab = uiState.storageSubTab,
                  dataFolderName = uiState.dataFolderName,
                  dataFolderSummary = uiState.dataFolderSummary,
                  isDataFolderBusy = uiState.isDataFolderBusy,
                  onSelectSubTab = viewModel::selectStorageSubTab,
                  onSelectDataFolderClick = { viewModel.requestOpenDataFolderPicker() },
                  onRefreshSavesClick = { viewModel.refreshDataFolder() },
                  onBackupZipClick = { viewModel.requestBackupSavedataZip() },
                  onRestoreZipClick = { viewModel.requestRestoreSavedataZip() },
                  onSelectIsoClick = { viewModel.requestOpenIsoPicker() },
                  onSearchQueryChange = viewModel::updateSearchQuery,
                  onCategoryChange = viewModel::selectCategory,
                )
              }
              LauncherTab.MULTIPLAYER -> {
                MultiplayerScreen(
                  lanInfo = uiState.lanInfo,
                  adHocSettings = uiState.adHocSettings,
                  onRefreshLanClick = { viewModel.refreshLanInfo() },
                  onUpdateSettings = viewModel::updateAdHocSettings,
                  onRandomizeMacClick = { viewModel.randomizeVirtualMac() },
                  onExportNetworkIniClick = { viewModel.requestExportNetworkConfig() },
                  onLaunchGameClick = onPrimaryLaunchClick,
                  onCopiedMessage = viewModel::notifyCopied,
                )
              }
              LauncherTab.DATABASE -> {
                DatabaseScreen(
                  selectedCategory = uiState.dbCategory,
                  searchQuery = uiState.dbSearchQuery,
                  favorites = uiState.dbFavorites,
                  favoritesOnly = uiState.dbFavoritesOnly,
                  onCategoryChange = viewModel::selectDatabaseCategory,
                  onSearchQueryChange = viewModel::updateDatabaseSearchQuery,
                  onToggleFavorite = viewModel::toggleDbFavorite,
                  onToggleFavoritesOnly = viewModel::toggleDbFavoritesOnly,
                )
              }
              LauncherTab.SETTINGS -> {
                SettingsScreen(
                  currentLanguage = uiState.appLanguage,
                  dataFolderName = uiState.dataFolderName,
                  dataFolderSummary = uiState.dataFolderSummary,
                  iniTarget = uiState.iniTarget,
                  iniFileName = uiState.iniFileName,
                  iniSettings = uiState.iniSettings,
                  isIniBusy = uiState.isIniBusy,
                  ppssppStatus = uiState.ppssppStatus,
                  nativeCoreStatus = uiState.nativeCoreStatus,
                  bundledMotorApk = uiState.bundledMotorApk,
                  isInstallingMotorApk = uiState.isInstallingMotorApk,
                  onLanguageSelected = viewModel::setAppLanguage,
                  onSelectDataFolderClick = { viewModel.requestOpenDataFolderPicker() },
                  onSelectIniTarget = viewModel::selectIniTarget,
                  onUpdateIniSettings = viewModel::updateIniSettings,
                  onReloadIniClick = { viewModel.loadIniFromDataFolder() },
                  onSaveIniClick = { viewModel.saveIniToDataFolder() },
                  onSelectVariant = viewModel::setPreferredVariant,
                  onAutoLaunchToggle = viewModel::setAutoLaunchAfterInstall,
                  onKeepAwakeToggle = viewModel::setKeepScreenAwake,
                  onExportConfigClick = { viewModel.requestExportPpssppConfig() },
                  onInstallBundledApkClick = { viewModel.installBundledMotorApk() },
                  onInstallPpssppClick = { viewModel.openPpssppPlayStore() },
                  onChangeIsoClick = { viewModel.requestOpenIsoPicker() },
                  onUnlinkIsoClick = { viewModel.unlinkIso() },
                )
              }
            }
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 64.dp, start = 16.dp, end = 16.dp),
      )
    }
  }

  InstallingDialog(
    state = uiState.installState,
    onCancel = { viewModel.cancelInstallation() },
    onDismiss = { viewModel.dismissInstallModal() },
    onPlayNow = {
      viewModel.completeSetup()
      viewModel.launchInPpsspp()
    },
    onRetryPickIso = { viewModel.requestOpenIsoPicker() },
  )

  if (uiState.showPpssppMissingDialog) {
    val hasBundled = uiState.bundledMotorApk != null
    AlertDialog(
      onDismissRequest = { viewModel.dismissPpssppMissingDialog() },
      containerColor = LacquerSurface,
      title = { Text(strings.addonRequiredTitle, color = ParchmentText) },
      text = {
        Text(
          if (hasBundled) strings.addonRequiredBodyBundled else strings.addonRequiredBodyStore,
          color = MutedParchment,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (hasBundled) viewModel.installBundledMotorApk() else viewModel.openPpssppPlayStore()
          }
        ) {
          Text(strings.installAddon, color = VermilionPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { viewModel.dismissPpssppMissingDialog() }) {
          Text(strings.cancelLabel, color = ParchmentText)
        }
      },
    )
  }
}

@Composable
private fun MissingIsoEmptyState(onSelectIsoClick: () -> Unit) {
  val strings = LocalAppStrings.current
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    LacquerCard(modifier = Modifier.widthIn(max = 420.dp)) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.emptyIsoTitle,
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
        )
        Text(
          text = strings.emptyIsoBody,
          style = MaterialTheme.typography.bodyMedium,
          color = MutedParchment,
          textAlign = TextAlign.Center,
        )
        Button(
          onClick = onSelectIsoClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("empty_state_select_iso_button"),
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(
            containerColor = VermilionPrimary,
            contentColor = ParchmentText,
          ),
        ) {
          Icon(Icons.Filled.Album, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(strings.selectIso)
        }
      }
    }
  }
}
