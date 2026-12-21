package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.InstallProgressState
import com.example.ui.LauncherTab
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.components.LacquerCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstallingDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.Mhp3rdLauncherTheme
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      Mhp3rdLauncherTheme {
        Mhp3rdLauncherApp(viewModel = viewModel)
      }
    }
  }
}

@Composable
private fun Mhp3rdLauncherApp(viewModel: MainViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current
  val view = LocalView.current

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

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPpssppStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val openDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        viewModel.onIsoUriSelected(uri)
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

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        UiEvent.OpenDocumentPicker -> {
          openDocumentLauncher.launch(
            arrayOf("application/octet-stream", "application/x-iso9660-image", "*/*")
          )
        }
        is UiEvent.CreateConfigDocument -> {
          createConfigLauncher.launch(event.suggestedFileName)
        }
      }
    }
  }

  if (uiState.isLoadingInitial) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = VermilionPrimary)
    }
    return
  }

  val installedIso = uiState.installedIso

  if (!uiState.isSetupCompleted) {
    Box(modifier = Modifier.fillMaxSize()) {
      SetupScreen(
        isoInstalled = installedIso != null,
        isoFileName = installedIso?.displayFileName,
        ppssppStatus = uiState.ppssppStatus,
        nativeCoreStatus = uiState.nativeCoreStatus,
        bundledMotorApk = uiState.bundledMotorApk,
        isInstallingMotorApk = uiState.isInstallingMotorApk,
        onSelectIsoClick = { viewModel.requestOpenIsoPicker() },
        onInstallBundledApkClick = { viewModel.installBundledMotorApk() },
        onInstallPpssppClick = { viewModel.openPpssppPlayStore() },
        onContinueClick = { viewModel.completeSetup() },
        onSkipClick = { viewModel.completeSetup() },
      )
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

    if (uiState.currentTab == LauncherTab.HOME) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(ObsidianBg)
      ) {
        HomeScreen(
          info = installedIso,
          gameStats = uiState.gameStats,
          ppssppStatus = uiState.ppssppStatus,
          nativeCoreStatus = uiState.nativeCoreStatus,
          bundledMotorApk = uiState.bundledMotorApk,
          isInstallingMotorApk = uiState.isInstallingMotorApk,
          onPlayClick = { viewModel.launchInPpsspp() },
          onChangeIsoClick = { viewModel.requestOpenIsoPicker() },
          onRescanClick = { viewModel.rescanCurrentIso() },
          onExploreFilesClick = { viewModel.selectTab(LauncherTab.FILES) },
          onOpenSettingsClick = { viewModel.selectTab(LauncherTab.SETTINGS) },
          onExportConfigClick = { viewModel.requestExportPpssppConfig() },
          onInstallBundledApkClick = { viewModel.installBundledMotorApk() },
          onInstallPpssppClick = { viewModel.openPpssppPlayStore() },
        )
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = 56.dp, start = 16.dp, end = 16.dp),
        )
      }
    } else {
      val addonReady =
        uiState.ppssppStatus.isAnyInstalled || uiState.nativeCoreStatus?.isEmbeddedCoreLoaded == true
      val completedSteps = (if (installedIso != null) 1 else 0) + (if (addonReady) 1 else 0)

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          NavigationRail(
            containerColor = LacquerSurface,
          ) {
            LauncherTab.entries.forEach { tab ->
              val selected = tab == uiState.currentTab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = VermilionPrimary,
                  selectedTextColor = ParchmentText,
                  indicatorColor = VermilionContainer,
                  unselectedIconColor = MutedParchment,
                  unselectedTextColor = MutedParchment,
                ),
              )
            }
          }

          VerticalDivider(color = BronzeBorder)

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          ) {
            Surface(color = LacquerSurface, modifier = Modifier.fillMaxWidth()) {
              Column {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = stringResource(id = R.string.app_name),
                      style = MaterialTheme.typography.titleMedium,
                      color = ParchmentText,
                    )
                    Text(
                      text = "· ${uiState.currentTab.label}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MutedParchment,
                    )
                  }
                  StatusPill(
                    text = "$completedSteps/2 listos",
                    dotColor = if (completedSteps == 2) JadeTertiary else VermilionPrimary,
                    backgroundColor = if (completedSteps == 2) JadeContainer else VermilionContainer,
                    contentColor = ParchmentText,
                  )
                }
                HorizontalDivider(color = BronzeBorder)
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
            ) {
              when (uiState.currentTab) {
                LauncherTab.HOME -> Unit
                LauncherTab.FILES -> {
                  if (installedIso != null) {
                    FilesScreen(
                      info = installedIso,
                      searchQuery = uiState.searchQuery,
                      selectedCategory = uiState.selectedCategory,
                      onSearchQueryChange = viewModel::updateSearchQuery,
                      onCategoryChange = viewModel::selectCategory,
                    )
                  } else {
                    MissingIsoEmptyState(
                      onSelectIsoClick = { viewModel.requestOpenIsoPicker() }
                    )
                  }
                }
                LauncherTab.SETTINGS -> {
                  SettingsScreen(
                    ppssppStatus = uiState.ppssppStatus,
                    nativeCoreStatus = uiState.nativeCoreStatus,
                    bundledMotorApk = uiState.bundledMotorApk,
                    isInstallingMotorApk = uiState.isInstallingMotorApk,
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
      }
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
      title = { Text("Se requiere el complemento", color = ParchmentText) },
      text = {
        Text(
          if (hasBundled) {
            "Hay un APK listo en motor/. Pulsa Instalar Complemento para abrir el instalador de Android y confirmar."
          } else {
            "No se encontró el complemento instalado ni un APK dentro de motor/. Puedes instalarlo desde Google Play."
          },
          color = MutedParchment,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (hasBundled) viewModel.installBundledMotorApk() else viewModel.openPpssppPlayStore()
          }
        ) {
          Text(stringResource(id = R.string.install_ppsspp), color = VermilionPrimary)
        }
      },
      dismissButton = {
        TextButton(onClick = { viewModel.dismissPpssppMissingDialog() }) {
          Text("Cancelar", color = ParchmentText)
        }
      },
    )
  }
}

@Composable
private fun MissingIsoEmptyState(onSelectIsoClick: () -> Unit) {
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
          text = "No hay archivo ISO cargado",
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
        )
        Text(
          text = "Selecciona tu imagen .ISO para ver los archivos .bin y ejecutar el juego.",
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
          Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(stringResource(id = R.string.setup_cta_select_iso))
        }
      }
    }
  }
}

private fun tabIcon(tab: LauncherTab, selected: Boolean) =
  when (tab) {
    LauncherTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    LauncherTab.FILES -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
    LauncherTab.SETTINGS -> if (selected) Icons.Filled.Memory else Icons.Outlined.Memory
  }
