package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.InstallProgressState
import com.example.model.formatByteSize
import com.example.ui.components.VermilionProgressBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionPrimary

/**
 * Clean minimal installation modal showing "Instalando…", progress bar,
 * percentage, and the live monospace path of each `.bin` file inside the ISO.
 */
@Composable
fun InstallingDialog(
  state: InstallProgressState,
  onCancel: () -> Unit,
  onDismiss: () -> Unit,
  onPlayNow: () -> Unit,
  onRetryPickIso: () -> Unit,
) {
  if (state is InstallProgressState.Idle) return

  Dialog(
    onDismissRequest = {
      if (state !is InstallProgressState.Running) {
        onDismiss()
      }
    },
    properties = DialogProperties(
      dismissOnBackPress = state !is InstallProgressState.Running,
      dismissOnClickOutside = state !is InstallProgressState.Running,
      usePlatformDefaultWidth = false,
    ),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .widthIn(max = 440.dp)
        .testTag("installing_dialog"),
      shape = MaterialTheme.shapes.extraLarge,
      color = LacquerSurface,
      border = BorderStroke(1.dp, BronzeBorder),
    ) {
      when (state) {
        is InstallProgressState.Running -> RunningContent(state = state, onCancel = onCancel)
        is InstallProgressState.Completed -> CompletedContent(state = state, onDismiss = onDismiss, onPlayNow = onPlayNow)
        is InstallProgressState.Failed -> FailedContent(state = state, onDismiss = onDismiss, onRetryPickIso = onRetryPickIso)
        InstallProgressState.Idle -> Unit
      }
    }
  }
}

@Composable
private fun RunningContent(
  state: InstallProgressState.Running,
  onCancel: () -> Unit,
) {
  val percentage = (state.progress * 100f).toInt().coerceIn(0, 100)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(22.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(id = R.string.installing_title),
          style = MaterialTheme.typography.headlineMedium,
          color = ParchmentText,
        )
        Text(
          text = state.fileName,
          style = MaterialTheme.typography.bodyMedium,
          color = MutedParchment,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(12.dp))
      Text(
        text = "$percentage%",
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.SemiBold,
        ),
        color = ParchmentText,
      )
    }

    VermilionProgressBar(progress = state.progress)

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = state.phaseLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MutedParchment,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = "${state.processedCount}/${state.totalCount} · ${state.binCountFound} .bin",
        style = MaterialTheme.typography.labelSmall,
        color = SubtleStone,
      )
    }

    // Minimal terminal panel for the live `.bin` file path
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = ObsidianBg,
      border = BorderStroke(1.dp, BronzeBorder),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AnimatedContent(
          targetState = state.currentEntryPath,
          transitionSpec = { fadeIn(tween(80)) togetherWith fadeOut(tween(80)) },
          label = "current_bin_file",
        ) { path ->
          Text(
            text = path,
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Medium,
            ),
            color = ParchmentText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("installing_current_file"),
          )
        }

        if (state.recentEntries.size > 1) {
          HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            state.recentEntries.dropLast(1).takeLast(3).forEach { line ->
              Text(
                text = line,
                style = MaterialTheme.typography.labelSmall,
                color = SubtleStone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
    ) {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.testTag("installing_cancel_button"),
      ) {
        Text(
          text = stringResource(id = R.string.installing_cancel),
          color = MutedParchment,
        )
      }
    }
  }
}

@Composable
private fun CompletedContent(
  state: InstallProgressState.Completed,
  onDismiss: () -> Unit,
  onPlayNow: () -> Unit,
) {
  val info = state.info
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(22.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = JadeTertiary,
        modifier = Modifier.size(24.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(id = R.string.installing_complete),
          style = MaterialTheme.typography.headlineMedium,
          color = ParchmentText,
        )
        Text(
          text = "${info.discId} · ${formatByteSize(info.isoSizeBytes)}",
          style = MaterialTheme.typography.labelSmall,
          color = MutedParchment,
        )
      }
    }

    VermilionProgressBar(progress = 1f, completed = true)

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = ObsidianBg,
      border = BorderStroke(1.dp, BronzeBorder),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = info.gameTitle,
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${info.totalBinFiles} archivos .bin · ${info.totalFiles} archivos totales",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedParchment,
        )
        if (!info.isMhp3rdDetected) {
          Text(
            text = "ID detectado: ${info.discId} (no coincide con ULJM-05800).",
            style = MaterialTheme.typography.labelMedium,
            color = AmberWarning,
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("install_done_close_button"),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BronzeBorder),
      ) {
        Text(text = "Cerrar", color = ParchmentText)
      }
      Button(
        onClick = {
          onDismiss()
          onPlayNow()
        },
        modifier = Modifier
          .weight(1.2f)
          .height(48.dp)
          .testTag("install_done_play_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
          containerColor = VermilionPrimary,
          contentColor = ParchmentText,
        ),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Abrir")
      }
    }
  }
}

@Composable
private fun FailedContent(
  state: InstallProgressState.Failed,
  onDismiss: () -> Unit,
  onRetryPickIso: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(22.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.ErrorOutline,
        contentDescription = null,
        tint = ErrorCrimson,
        modifier = Modifier.size(24.dp),
      )
      Text(
        text = "No se pudo leer la ISO",
        style = MaterialTheme.typography.headlineMedium,
        color = ParchmentText,
      )
    }

    Text(
      text = state.message,
      style = MaterialTheme.typography.bodyMedium,
      color = MutedParchment,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier
          .weight(1f)
          .height(48.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BronzeBorder),
      ) {
        Text("Cerrar", color = ParchmentText)
      }
      Button(
        onClick = {
          onDismiss()
          onRetryPickIso()
        },
        modifier = Modifier
          .weight(1.2f)
          .height(48.dp)
          .testTag("install_retry_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
          containerColor = VermilionPrimary,
          contentColor = ParchmentText,
        ),
      ) {
        Text("Elegir otra ISO")
      }
    }
  }
}
