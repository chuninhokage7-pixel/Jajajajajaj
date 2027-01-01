package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BundledMotorApk
import com.example.data.DataFolderSummary
import com.example.data.IniTarget
import com.example.data.NativeCoreStatus
import com.example.data.PpssppIniSettings
import com.example.model.PpssppStatus
import com.example.model.PpssppVariant
import com.example.model.formatByteSize
import com.example.ui.components.CheckableActionButton
import com.example.ui.components.LacquerCard
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun SettingsScreen(
  currentLanguage: AppLanguage,
  dataFolderName: String?,
  dataFolderSummary: DataFolderSummary?,
  iniTarget: IniTarget,
  iniFileName: String,
  iniSettings: PpssppIniSettings,
  isIniBusy: Boolean,
  ppssppStatus: PpssppStatus,
  nativeCoreStatus: NativeCoreStatus?,
  bundledMotorApk: BundledMotorApk?,
  isInstallingMotorApk: Boolean,
  onLanguageSelected: (AppLanguage) -> Unit,
  onSelectDataFolderClick: () -> Unit,
  onSelectIniTarget: (IniTarget) -> Unit,
  onUpdateIniSettings: ((PpssppIniSettings) -> PpssppIniSettings) -> Unit,
  onReloadIniClick: () -> Unit,
  onSaveIniClick: () -> Unit,
  onSelectVariant: (PpssppVariant) -> Unit,
  onAutoLaunchToggle: (Boolean) -> Unit,
  onKeepAwakeToggle: (Boolean) -> Unit,
  onExportConfigClick: () -> Unit,
  onInstallBundledApkClick: () -> Unit,
  onInstallPpssppClick: () -> Unit,
  onChangeIsoClick: () -> Unit,
  onUnlinkIsoClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appStrings = LocalAppStrings.current
  val extra = LocalExtraStrings.current
  var showUnlinkConfirm by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 920.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SectionHeader(title = extra.settingsTitle, subtitle = extra.settingsSubtitle)

      // Language selector card (accessible anytime after initial setup)
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { showLanguageDialog = true }
            .padding(16.dp)
            .testTag("settings_language_row"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Outlined.Language, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(22.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(extra.languageCardTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = ParchmentText)
            Text(extra.languageCardSubtitle, style = MaterialTheme.typography.bodySmall, color = MutedParchment)
          }
          StatusPill(
            text = currentLanguage.nativeName,
            dotColor = VermilionPrimary,
            backgroundColor = VermilionContainer,
            contentColor = ParchmentText,
          )
        }
      }

      // Data folder & quick visual ppsspp.ini editor
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(20.dp))
              Text(extra.dataFolderCardTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
            }
            StatusPill(
              text = if (dataFolderName != null) extra.dataFolderConnected else extra.dataFolderMissing,
              dotColor = if (dataFolderName != null) VermilionPrimary else SubtleStone,
              backgroundColor = if (dataFolderName != null) VermilionContainer else ObsidianBg,
              contentColor = ParchmentText,
            )
          }

          Text(
            text = if (dataFolderName != null) "$dataFolderName — ${extra.dataFolderHint}" else extra.dataFolderHint,
            style = MaterialTheme.typography.bodySmall,
            color = MutedParchment,
          )

          OutlinedButton(
            onClick = onSelectDataFolderClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MutedParchment.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_change_folder_button"),
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (dataFolderName != null) extra.changeFolder else extra.selectFolder, color = ParchmentText)
          }

          if (dataFolderSummary != null) {
            InfoRow("SAVEDATA", extra.savesSummary(dataFolderSummary.saves.size, formatByteSize(dataFolderSummary.totalSavedataBytes)))
            InfoRow("ppsspp.ini", if (dataFolderSummary.hasGlobalIni) "OK" else extra.missingLabel)
            InfoRow(dataFolderSummary.gameIniFileName, if (dataFolderSummary.hasGameIni) "OK" else extra.missingLabel)
          }
        }
      }

      // Quick ppsspp.ini editor card (no raw text needed)
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Outlined.Tune, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(extra.iniEditorTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
              Text(extra.iniEditorSubtitle, style = MaterialTheme.typography.bodySmall, color = MutedParchment)
            }
            if (isIniBusy) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VermilionPrimary)
            }
          }

          if (dataFolderName == null) {
            Text(extra.iniNeedsFolder, style = MaterialTheme.typography.bodySmall, color = MutedParchment)
          } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              IniOptionPill(
                label = extra.iniTargetGlobal,
                selected = iniTarget == IniTarget.GLOBAL,
                onClick = { onSelectIniTarget(IniTarget.GLOBAL) },
                modifier = Modifier.testTag("ini_target_global"),
              )
              IniOptionPill(
                label = extra.iniTargetGame,
                selected = iniTarget == IniTarget.GAME,
                onClick = { onSelectIniTarget(IniTarget.GAME) },
                modifier = Modifier.testTag("ini_target_game"),
              )
            }
            Text(iniFileName, style = MaterialTheme.typography.labelSmall, color = SubtleStone)

            HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))

            OptionChipGroup(
              label = extra.iniBackendLabel,
              options = listOf(3 to "Vulkan", 0 to "OpenGL"),
              selected = iniSettings.graphicsBackend,
              onSelect = { v -> onUpdateIniSettings { it.copy(graphicsBackend = v) } },
            )
            OptionChipGroup(
              label = extra.iniResolutionLabel,
              options = listOf(1 to "1x", 2 to "2x", 3 to "3x", 4 to "4x"),
              selected = iniSettings.internalResolution,
              onSelect = { v -> onUpdateIniSettings { it.copy(internalResolution = v) } },
            )
            OptionChipGroup(
              label = extra.iniFrameSkipLabel,
              options = listOf(0 to extra.iniFrameSkipOff, 1 to "1", 2 to "2"),
              selected = iniSettings.frameSkip,
              onSelect = { v -> onUpdateIniSettings { it.copy(frameSkip = v) } },
            )
            OptionChipGroup(
              label = extra.iniCpuSpeedLabel,
              options = listOf(0 to extra.iniCpuAuto, 222 to "222 MHz", 333 to "333 MHz"),
              selected = iniSettings.lockedCpuSpeed,
              onSelect = { v -> onUpdateIniSettings { it.copy(lockedCpuSpeed = v) } },
            )
            OptionChipGroup(
              label = extra.iniFpsLabel,
              options = listOf(0 to extra.iniFpsOff, 1 to extra.iniFpsOnly, 3 to extra.iniFpsBoth),
              selected = iniSettings.showFpsCounter,
              onSelect = { v -> onUpdateIniSettings { it.copy(showFpsCounter = v) } },
            )

            SettingToggleRow(
              title = extra.iniAutoFrameSkip,
              subtitle = "",
              checked = iniSettings.autoFrameSkip,
              onCheckedChange = { c -> onUpdateIniSettings { it.copy(autoFrameSkip = c) } },
            )
            SettingToggleRow(
              title = extra.iniSoundLabel,
              subtitle = "",
              checked = iniSettings.soundEnabled,
              onCheckedChange = { c -> onUpdateIniSettings { it.copy(soundEnabled = c) } },
            )
            SettingToggleRow(
              title = extra.iniWlanLabel,
              subtitle = "",
              checked = iniSettings.enableWlan,
              onCheckedChange = { c -> onUpdateIniSettings { it.copy(enableWlan = c) } },
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = onReloadIniClick,
                enabled = !isIniBusy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MutedParchment.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("ini_reload_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(extra.iniReloadButton, color = ParchmentText)
              }
              Button(
                onClick = onSaveIniClick,
                enabled = !isIniBusy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VermilionPrimary, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(48.dp).testTag("ini_save_button"),
              ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(extra.iniSaveButton)
              }
            }
          }
        }
      }

      // Native core probe summary
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(extra.coreCardTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
            StatusPill(
              text = if (nativeCoreStatus?.isEmbeddedCoreLoaded == true) extra.coreActive else extra.coreExternal,
              dotColor = VermilionPrimary,
              backgroundColor = VermilionContainer,
              contentColor = ParchmentText,
            )
          }

          if (nativeCoreStatus != null) {
            HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
            InfoRow("ABI", nativeCoreStatus.primaryAbi)
            InfoRow("CPU", nativeCoreStatus.cpuMaxMhz?.let { "$it ${appStrings.cpuMaxSuffix}" } ?: appStrings.cpuUnavailable)
            InfoRow("GPU", nativeCoreStatus.vulkanVersionLabel)
            InfoRow("RAM", "${nativeCoreStatus.totalRamMb} MB")
          }

          OutlinedButton(
            onClick = onExportConfigClick,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_export_ini_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, BronzeBorder),
          ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(extra.exportIniProfile, color = ParchmentText)
          }
        }
      }

      // Bundled APK source card (motor/)
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(extra.bundledInstallerTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
            StatusPill(
              text = if (bundledMotorApk != null) extra.apkReady else extra.emptyLabel,
              dotColor = if (bundledMotorApk != null) VermilionPrimary else SubtleStone,
              backgroundColor = if (bundledMotorApk != null) VermilionContainer else ObsidianBg,
              contentColor = ParchmentText,
            )
          }
          if (bundledMotorApk != null) {
            Text(
              text = appStrings.bundledApkLabel(bundledMotorApk.fileName, formatByteSize(bundledMotorApk.sizeBytes)),
              style = MaterialTheme.typography.bodyMedium,
              color = MutedParchment,
            )
            CheckableActionButton(
              text = if (isInstallingMotorApk) appStrings.preparingInstaller else extra.installFromMotor,
              icon = Icons.Filled.Download,
              completed = ppssppStatus.isAnyInstalled,
              primary = true,
              enabled = !isInstallingMotorApk,
              onClick = onInstallBundledApkClick,
              modifier = Modifier.testTag("install_bundled_motor_apk_button"),
            )
          } else {
            Text(extra.motorEmptyHint, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
          }
        }
      }

      // Linked PPSSPP variant selector
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(extra.installedAddonTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
          PpssppVariant.entries.forEachIndexed { index, variant ->
            val installed = variant in ppssppStatus.installedVariants
            val selected = variant == ppssppStatus.preferredVariant
            Row(
              modifier = Modifier.fillMaxWidth().clickable { onSelectVariant(variant) }.padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = { onSelectVariant(variant) },
                colors = RadioButtonDefaults.colors(selectedColor = VermilionPrimary, unselectedColor = SubtleStone),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(variant.displayName, style = MaterialTheme.typography.bodyLarge, color = ParchmentText)
                Text(variant.packageName, style = MaterialTheme.typography.labelSmall, color = SubtleStone)
              }
              if (installed) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(22.dp))
              } else {
                StatusPill(text = extra.missingLabel, dotColor = SubtleStone, backgroundColor = ObsidianBg, contentColor = MutedParchment)
              }
            }
            if (index < PpssppVariant.entries.lastIndex) {
              HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
            }
          }

          if (!ppssppStatus.isAnyInstalled) {
            Spacer(Modifier.height(4.dp))
            CheckableActionButton(
              text = if (isInstallingMotorApk) appStrings.preparingShort else appStrings.installAddon,
              icon = Icons.Filled.Download,
              completed = false,
              primary = true,
              enabled = !isInstallingMotorApk,
              onClick = {
                if (bundledMotorApk != null) onInstallBundledApkClick() else onInstallPpssppClick()
              },
              modifier = Modifier.testTag("settings_install_ppsspp_button"),
            )
          }
        }
      }

      // Launcher preferences
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(extra.optionsCardTitle, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
          SettingToggleRow(
            title = extra.autoLaunchTitle,
            subtitle = extra.autoLaunchSubtitle,
            checked = ppssppStatus.autoLaunchAfterInstall,
            onCheckedChange = onAutoLaunchToggle,
          )
          HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
          SettingToggleRow(
            title = extra.keepAwakeTitle,
            subtitle = extra.keepAwakeSubtitle,
            checked = ppssppStatus.keepScreenAwake,
            onCheckedChange = onKeepAwakeToggle,
          )
        }
      }

      // ISO management
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = onChangeIsoClick,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, BronzeBorder),
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(extra.changeIsoButton, color = ParchmentText)
          }
          OutlinedButton(
            onClick = { showUnlinkConfirm = true },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlink_iso_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.45f)),
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(extra.unlinkIsoButton, color = ErrorCrimson)
          }
        }
      }
    }
  }

  if (showLanguageDialog) {
    LanguagePickerDialog(
      currentLanguage = currentLanguage,
      title = appStrings.languageDialogTitle,
      closeLabel = appStrings.closeLabel,
      onLanguageSelected = { selected ->
        onLanguageSelected(selected)
        showLanguageDialog = false
      },
      onDismiss = { showLanguageDialog = false },
    )
  }

  if (showUnlinkConfirm) {
    AlertDialog(
      onDismissRequest = { showUnlinkConfirm = false },
      containerColor = LacquerSurface,
      title = { Text(extra.unlinkConfirmTitle, color = ParchmentText) },
      text = { Text(extra.unlinkConfirmBody, color = MutedParchment) },
      confirmButton = {
        TextButton(
          onClick = {
            showUnlinkConfirm = false
            onUnlinkIsoClick()
          }
        ) {
          Text(extra.unlinkConfirmAction, color = ErrorCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { showUnlinkConfirm = false }) {
          Text(appStrings.cancelLabel, color = ParchmentText)
        }
      },
    )
  }
}

@Composable
private fun OptionChipGroup(
  label: String,
  options: List<Pair<Int, String>>,
  selected: Int,
  onSelect: (Int) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MutedParchment)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { (value, text) ->
        IniOptionPill(label = text, selected = value == selected, onClick = { onSelect(value) })
      }
    }
  }
}

@Composable
private fun IniOptionPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.height(48.dp).clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(9.dp),
      color = if (selected) VermilionContainer else CharcoalCardHigh,
      border = BorderStroke(
        width = if (selected) 1.25.dp else 1.dp,
        color = if (selected) Color.White else MutedParchment.copy(alpha = 0.45f),
      ),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
        color = if (selected) Color.White else ParchmentText,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      )
    }
  }
}

@Composable
private fun InfoRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
    Text(value, style = MaterialTheme.typography.labelSmall, color = ParchmentText)
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
      if (subtitle.isNotBlank()) {
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedParchment)
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = VermilionPrimary,
        uncheckedTrackColor = ObsidianBg,
      ),
    )
  }
}
