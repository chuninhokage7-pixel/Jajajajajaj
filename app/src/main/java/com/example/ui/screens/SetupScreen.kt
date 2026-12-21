package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BundledMotorApk
import com.example.data.NativeCoreStatus
import com.example.model.PpssppStatus
import com.example.model.formatByteSize
import com.example.ui.components.CheckableActionButton
import com.example.ui.components.LacquerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun SetupScreen(
  isoInstalled: Boolean,
  isoFileName: String?,
  ppssppStatus: PpssppStatus,
  nativeCoreStatus: NativeCoreStatus?,
  bundledMotorApk: BundledMotorApk?,
  isInstallingMotorApk: Boolean,
  onSelectIsoClick: () -> Unit,
  onInstallBundledApkClick: () -> Unit,
  onInstallPpssppClick: () -> Unit,
  onContinueClick: () -> Unit,
  onSkipClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val addonInstalled = ppssppStatus.isAnyInstalled || nativeCoreStatus?.isEmbeddedCoreLoaded == true
  val completedSteps = (if (isoInstalled) 1 else 0) + (if (addonInstalled) 1 else 0)
  val canContinue = isoInstalled && addonInstalled

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    Surface(color = LacquerSurface, modifier = Modifier.fillMaxWidth()) {
      Column {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Downloading,
            contentDescription = "Descargando",
            tint = VermilionPrimary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "En proceso de Instalación...",
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentText,
            modifier = Modifier.weight(1f),
          )
          StatusPill(
            text = "$completedSteps/2 listos",
            dotColor = if (canContinue) JadeTertiary else VermilionPrimary,
            backgroundColor = if (canContinue) JadeContainer else VermilionContainer,
            contentColor = ParchmentText,
          )
        }
        HorizontalDivider(color = BronzeBorder)
      }
    }

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          LacquerCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CheckableActionButton(
                text =
                  if (isoInstalled) {
                    isoFileName ?: "Archivo ISO listo"
                  } else {
                    stringResource(id = R.string.setup_cta_select_iso)
                  },
                icon = Icons.Filled.FolderOpen,
                completed = isoInstalled,
                primary = !isoInstalled,
                onClick = onSelectIsoClick,
                modifier = Modifier.testTag("select_iso_button"),
              )

              CheckableActionButton(
                text =
                  when {
                    isInstallingMotorApk -> "Preparando instalador…"
                    addonInstalled -> "Complemento instalado"
                    else -> stringResource(id = R.string.install_ppsspp)
                  },
                icon = Icons.Filled.Download,
                completed = addonInstalled,
                primary = false,
                enabled = !addonInstalled && !isInstallingMotorApk,
                onClick = {
                  if (!addonInstalled) {
                    if (bundledMotorApk != null) onInstallBundledApkClick() else onInstallPpssppClick()
                  }
                },
                modifier = Modifier.testTag("install_ppsspp_setup_button"),
              )

              Button(
                onClick = onContinueClick,
                enabled = canContinue,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("setup_continue_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                  containerColor = VermilionPrimary,
                  contentColor = ParchmentText,
                  disabledContainerColor = CharcoalCardHigh,
                  disabledContentColor = SubtleStone,
                ),
              ) {
                Text(
                  text = "Continuar",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }

              if (bundledMotorApk != null && !addonInstalled) {
                Text(
                  text = "APK en motor/: ${bundledMotorApk.fileName} (${formatByteSize(bundledMotorApk.sizeBytes)}).",
                  style = MaterialTheme.typography.labelSmall,
                  color = MutedParchment,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val specsLine =
            if (nativeCoreStatus != null) {
              val cpuPart = nativeCoreStatus.cpuMaxMhz?.let { "$it MHz máx" } ?: "CPU N/D"
              "${nativeCoreStatus.primaryAbi} | $cpuPart | ${nativeCoreStatus.totalRamMb} MB RAM"
            } else {
              "ABI | CPU | RAM"
            }

          Text(
            text = specsLine,
            style = MaterialTheme.typography.labelSmall,
            color = SubtleStone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .testTag("device_specs_row"),
          )

          TextButton(
            onClick = onSkipClick,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("setup_skip_button"),
          ) {
            Text(
              text = "Saltar",
              style = MaterialTheme.typography.labelMedium,
              color = MutedParchment,
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.radialGradient(
                colors = listOf(
                  VermilionPrimary.copy(alpha = 0.14f),
                  Color.Transparent,
                )
              )
            )
        )
        Image(
          painter = painterResource(id = R.drawable.img_monster_right),
          contentDescription = "Zinogre",
          contentScale = ContentScale.Fit,
          alignment = Alignment.BottomCenter,
          modifier = Modifier
            .fillMaxSize()
            .padding(top = 4.dp, end = 4.dp),
        )
      }
    }
  }
}
