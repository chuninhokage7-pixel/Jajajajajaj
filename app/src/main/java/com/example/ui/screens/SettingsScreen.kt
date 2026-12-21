package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BundledMotorApk
import com.example.data.NativeCoreStatus
import com.example.model.PpssppStatus
import com.example.model.PpssppVariant
import com.example.model.formatByteSize
import com.example.ui.components.CheckableActionButton
import com.example.ui.components.LacquerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionPrimary

@Composable
fun SettingsScreen(
  ppssppStatus: PpssppStatus,
  nativeCoreStatus: NativeCoreStatus?,
  bundledMotorApk: BundledMotorApk?,
  isInstallingMotorApk: Boolean,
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
  var showUnlinkConfirm by remember { mutableStateOf(false) }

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
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      SectionHeader(
        title = "Motor PPSSPP",
        subtitle = "Estado del complemento nativo, emulador vinculado y ajustes",
      )

      // Native core probe summary (100% honest)
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Núcleo nativo integrado",
              style = MaterialTheme.typography.titleMedium,
              color = ParchmentText,
            )
            StatusPill(
              text = if (nativeCoreStatus?.isEmbeddedCoreLoaded == true) "Activo" else "No integrado",
              dotColor = if (nativeCoreStatus?.isEmbeddedCoreLoaded == true) JadeTertiary else AmberWarning,
              backgroundColor = if (nativeCoreStatus?.isEmbeddedCoreLoaded == true) JadeContainer else AmberContainer,
              contentColor = if (nativeCoreStatus?.isEmbeddedCoreLoaded == true) ParchmentText else AmberWarning,
            )
          }

          Text(
            text =
              nativeCoreStatus?.statusDetail
                ?: "No se detectó la librería nativa libppsspp_jni.so en el APK.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedParchment,
          )

          if (nativeCoreStatus != null) {
            HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
            InfoRow("Arquitectura ABI", nativeCoreStatus.primaryAbi)
            InfoRow("CPU máxima", nativeCoreStatus.cpuMaxMhz?.let { "$it MHz máx" } ?: "No disponible")
            InfoRow("Gráficos", nativeCoreStatus.vulkanVersionLabel)
            InfoRow("Memoria RAM", "${nativeCoreStatus.totalRamMb} MB")
          }

          OutlinedButton(
            onClick = onExportConfigClick,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_export_ini_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, BronzeBorder),
          ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Exportar perfil ppsspp.ini para MHP3rd", color = ParchmentText)
          }
        }
      }

      // Bundled APK source card (motor/)
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Instalador local (carpeta motor/)",
              style = MaterialTheme.typography.titleMedium,
              color = ParchmentText,
            )
            StatusPill(
              text = if (bundledMotorApk != null) "APK listo" else "Vacía",
              dotColor = if (bundledMotorApk != null) JadeTertiary else SubtleStone,
              backgroundColor = if (bundledMotorApk != null) JadeContainer else ObsidianBg,
              contentColor = if (bundledMotorApk != null) ParchmentText else MutedParchment,
            )
          }

          if (bundledMotorApk != null) {
            Text(
              text = "Archivo detectado: ${bundledMotorApk.fileName} (${formatByteSize(bundledMotorApk.sizeBytes)}). Se abrirá el instalador de Android para confirmar.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedParchment,
            )
            CheckableActionButton(
              text = if (isInstallingMotorApk) "Extrayendo APK…" else "Instalar Complemento (motor/)",
              icon = Icons.Filled.Download,
              completed = ppssppStatus.isAnyInstalled,
              primary = true,
              enabled = !isInstallingMotorApk,
              onClick = onInstallBundledApkClick,
              modifier = Modifier.testTag("install_bundled_motor_apk_button"),
            )
          } else {
            Text(
              text = "Coloca el .apk del complemento dentro de la carpeta motor/ del proyecto y vuelve a compilar para instalarlo desde aquí.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedParchment,
            )
          }
        }
      }

      // Linked PPSSPP variant selector
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Complemento instalado",
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentText,
          )

          PpssppVariant.entries.forEachIndexed { index, variant ->
            val installed = variant in ppssppStatus.installedVariants
            val selected = variant == ppssppStatus.preferredVariant
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectVariant(variant) }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = { onSelectVariant(variant) },
                colors = RadioButtonDefaults.colors(
                  selectedColor = VermilionPrimary,
                  unselectedColor = SubtleStone,
                ),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(variant.displayName, style = MaterialTheme.typography.bodyLarge, color = ParchmentText)
                Text(variant.packageName, style = MaterialTheme.typography.labelSmall, color = SubtleStone)
              }
              if (installed) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "Completado",
                  tint = JadeTertiary,
                  modifier = Modifier.size(22.dp),
                )
              } else {
                StatusPill(
                  text = "Falta",
                  dotColor = SubtleStone,
                  backgroundColor = ObsidianBg,
                  contentColor = MutedParchment,
                )
              }
            }
            if (index < PpssppVariant.entries.lastIndex) {
              HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
            }
          }

          if (!ppssppStatus.isAnyInstalled) {
            Spacer(Modifier.height(4.dp))
            CheckableActionButton(
              text = if (isInstallingMotorApk) "Preparando…" else "Instalar Complemento",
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
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Opciones", style = MaterialTheme.typography.titleMedium, color = ParchmentText)

          SettingToggleRow(
            title = "Abrir al terminar instalación",
            subtitle = "Lanza PPSSPP automáticamente al finalizar el escaneo.",
            checked = ppssppStatus.autoLaunchAfterInstall,
            onCheckedChange = onAutoLaunchToggle,
          )
          HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
          SettingToggleRow(
            title = "Mantener pantalla activa",
            subtitle = "Evita el bloqueo durante la lectura del archivo ISO.",
            checked = ppssppStatus.keepScreenAwake,
            onCheckedChange = onKeepAwakeToggle,
          )
        }
      }

      // ISO management
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onChangeIsoClick,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, BronzeBorder),
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = MutedParchment, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Cambiar archivo ISO", color = ParchmentText)
          }

          OutlinedButton(
            onClick = { showUnlinkConfirm = true },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("unlink_iso_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.45f)),
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Desvincular ISO", color = ErrorCrimson)
          }
        }
      }
    }
  }

  if (showUnlinkConfirm) {
    AlertDialog(
      onDismissRequest = { showUnlinkConfirm = false },
      containerColor = LacquerSurface,
      title = { Text("¿Desvincular ISO?", color = ParchmentText) },
      text = {
        Text(
          "Solo se elimina el índice de la app. Tu archivo .ISO original no se borrará.",
          color = MutedParchment,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showUnlinkConfirm = false
            onUnlinkIsoClick()
          }
        ) {
          Text("Desvincular", color = ErrorCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { showUnlinkConfirm = false }) {
          Text("Cancelar", color = ParchmentText)
        }
      },
    )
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
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, color = ParchmentText)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedParchment)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = ParchmentText,
        checkedTrackColor = VermilionPrimary,
        uncheckedTrackColor = ObsidianBg,
      ),
    )
  }
}
