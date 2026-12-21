package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BundledMotorApk
import com.example.data.NativeCoreStatus
import com.example.model.GameStats
import com.example.model.InstalledIsoInfo
import com.example.model.PpssppStatus
import com.example.model.formatByteSize
import com.example.model.formatPlayTime
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class DeviceStatusBarInfo(
  val clockText: String,
  val batteryPercent: Int?,
  val isCharging: Boolean,
  val isWifiConnected: Boolean,
)

@Composable
fun HomeScreen(
  info: InstalledIsoInfo?,
  gameStats: GameStats,
  ppssppStatus: PpssppStatus,
  nativeCoreStatus: NativeCoreStatus?,
  bundledMotorApk: BundledMotorApk?,
  isInstallingMotorApk: Boolean,
  onPlayClick: () -> Unit,
  onChangeIsoClick: () -> Unit,
  onRescanClick: () -> Unit,
  onExploreFilesClick: () -> Unit,
  onOpenSettingsClick: () -> Unit,
  onExportConfigClick: () -> Unit,
  onInstallBundledApkClick: () -> Unit,
  onInstallPpssppClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var statusInfo by remember { mutableStateOf(readDeviceStatusBarInfo(context)) }

  LaunchedEffect(context) {
    while (true) {
      statusInfo = readDeviceStatusBarInfo(context)
      delay(30_000L)
    }
  }

  val isoReady = info != null
  val addonReady = ppssppStatus.isAnyInstalled || nativeCoreStatus?.isEmbeddedCoreLoaded == true
  val completedSteps = (if (isoReady) 1 else 0) + (if (addonReady) 1 else 0)
  val setupProgress = completedSteps / 2f
  val gameTitle = info?.gameTitle?.takeIf { it.isNotBlank() } ?: "Monster Hunter Portable 3rd"

  val lastPlayedLabel =
    remember(gameStats.lastPlayedAtMillis) {
      if (gameStats.lastPlayedAtMillis > 0L) {
        SimpleDateFormat("d MMM · HH:mm", Locale("es", "ES")).format(Date(gameStats.lastPlayedAtMillis))
      } else {
        "Sin sesiones"
      }
    }

  val primaryCtaText =
    when {
      !isoReady -> stringResource(id = R.string.setup_cta_select_iso)
      addonReady -> "Jugar"
      isInstallingMotorApk -> "Preparando…"
      else -> stringResource(id = R.string.install_ppsspp)
    }

  val primaryCtaIcon =
    when {
      !isoReady -> Icons.Filled.FolderOpen
      addonReady -> Icons.Filled.PlayArrow
      else -> Icons.Filled.Download
    }

  val onPrimaryCtaClick = {
    when {
      !isoReady -> onChangeIsoClick()
      addonReady -> onPlayClick()
      bundledMotorApk != null -> onInstallBundledApkClick()
      else -> onInstallPpssppClick()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 24.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Top console bar: platform pill left, real clock + Wi-Fi + battery right
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = CharcoalCardHigh,
        border = BorderStroke(1.dp, BronzeBorder),
      ) {
        Text(
          text = "PSP",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
          ),
          color = ParchmentText,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = statusInfo.clockText,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
          color = ParchmentText,
        )
        Icon(
          imageVector = if (statusInfo.isWifiConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
          contentDescription = if (statusInfo.isWifiConnected) "Conectado" else "Sin conexión",
          tint = if (statusInfo.isWifiConnected) ParchmentText else SubtleStone,
          modifier = Modifier.size(18.dp),
        )
        if (statusInfo.batteryPercent != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector =
                if (statusInfo.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
              contentDescription = "Batería",
              tint = ParchmentText,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "${statusInfo.batteryPercent}%",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = ParchmentText,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))

    // Game title matching reference layout
    Text(
      text = gameTitle,
      style = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
      ),
      color = VermilionPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(start = 2.dp),
    )

    Spacer(Modifier.height(6.dp))

    // Center hero row: MHP3rd PSP 3D box cover left + Progress & Playtime stats replacing other games on right
    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(22.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // MHP3rd 3D PSP cover
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .padding(vertical = 2.dp)
          .aspectRatio(604f / 1011f)
          .clickable(onClick = onPrimaryCtaClick),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_mhp3rd_cover),
          contentDescription = "Portada Monster Hunter Portable 3rd",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Right area: Progress, play time, sessions, ISO data & hardware summary (replaces the other 2 games)
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
      ) {
        // Row 1: Play time, Sessions, Last played
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatTile(
            icon = Icons.Outlined.Schedule,
            label = "Tiempo jugado",
            value = formatPlayTime(gameStats.totalPlayTimeMs),
            accentColor = VermilionPrimary,
            modifier = Modifier
              .weight(1.2f)
              .testTag("home_playtime_stat"),
          )
          StatTile(
            icon = Icons.Outlined.SportsEsports,
            label = "Sesiones",
            value = "${gameStats.sessionCount}",
            accentColor = JadeTertiary,
            modifier = Modifier.weight(0.8f),
          )
          StatTile(
            icon = Icons.Outlined.History,
            label = "Última vez",
            value = lastPlayedLabel,
            accentColor = MutedParchment,
            modifier = Modifier.weight(1.1f),
          )
        }

        // Row 2: Overall setup & verification progress
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = CharcoalCard,
          border = BorderStroke(1.dp, BronzeBorder),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Progreso de preparación",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = ParchmentText,
              )
              Text(
                text = "${(setupProgress * 100).toInt()}% ($completedSteps/2)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (completedSteps == 2) JadeTertiary else VermilionPrimary,
              )
            }

            LinearProgressIndicator(
              progress = { setupProgress },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
              color = if (completedSteps == 2) JadeTertiary else VermilionPrimary,
              trackColor = CharcoalCardHigh,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              InlineCheckChip(
                label = if (isoReady) "ISO verificada (${info.discId})" else "Seleccionar archivo ISO",
                completed = isoReady,
                onClick = onChangeIsoClick,
                modifier = Modifier
                  .weight(1f)
                  .testTag("change_iso_button"),
              )
              InlineCheckChip(
                label =
                  when {
                    addonReady -> "Complemento listo"
                    isInstallingMotorApk -> "Preparando…"
                    else -> stringResource(id = R.string.install_ppsspp)
                  },
                completed = addonReady,
                onClick = {
                  if (!addonReady && !isInstallingMotorApk) {
                    if (bundledMotorApk != null) onInstallBundledApkClick() else onInstallPpssppClick()
                  }
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("home_addon_button"),
              )
            }
          }
        }

        // Row 3: ISO metrics + max CPU hardware summary
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CompactDetailCell(
            label = "Tamaño ISO",
            value = info?.let { formatByteSize(it.isoSizeBytes) } ?: "—",
            modifier = Modifier.weight(1f),
          )
          CompactDetailCell(
            label = "Archivos .bin",
            value = info?.let { "${it.totalBinFiles} / ${it.totalFiles}" } ?: "—",
            modifier = Modifier.weight(1f),
          )
          CompactDetailCell(
            label = "CPU máx.",
            value = nativeCoreStatus?.cpuMaxMhz?.let { "$it MHz máx" } ?: "N/D",
            modifier = Modifier.weight(1f),
          )
          CompactDetailCell(
            label = "RAM / ABI",
            value =
              nativeCoreStatus?.let { "${it.totalRamMb} MB · ${it.primaryAbi}" } ?: "—",
            modifier = Modifier.weight(1.3f),
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    // Metadata strip mirroring screenshot's Release date / Genre / Developer / Publisher row
    HorizontalDivider(color = BronzeBorder.copy(alpha = 0.7f))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 7.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      MetaColumn(label = "Lanzamiento", value = "1 dic 2010", modifier = Modifier.weight(1f))
      MetaColumn(label = "Género", value = "Acción, Aventura, RPG", modifier = Modifier.weight(1.3f))
      MetaColumn(label = "Desarrollador", value = "Capcom Production", modifier = Modifier.weight(1.2f))
      MetaColumn(label = "Distribuidor", value = "Capcom", modifier = Modifier.weight(0.9f))
    }

    // Bottom action bar mirroring screenshot footer
    HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FooterActionItem(
          icon = Icons.Outlined.Description,
          label = "Archivos",
          onClick = onExploreFilesClick,
          modifier = Modifier.testTag("explore_bin_button"),
        )
        FooterActionItem(
          icon = Icons.Outlined.Settings,
          label = "Ajustes",
          onClick = onOpenSettingsClick,
          modifier = Modifier.testTag("home_settings_button"),
        )
        if (isoReady) {
          IconButton(
            onClick = onRescanClick,
            modifier = Modifier.testTag("rescan_iso_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Re-escanear ISO",
              tint = MutedParchment,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        IconButton(
          onClick = onExportConfigClick,
          modifier = Modifier.testTag("export_ini_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = "Exportar ppsspp.ini",
            tint = MutedParchment,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Button(
        onClick = onPrimaryCtaClick,
        enabled = !isInstallingMotorApk || addonReady || !isoReady,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = VermilionPrimary,
          contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
        modifier = Modifier
          .height(48.dp)
          .testTag("play_ppsspp_button"),
      ) {
        Icon(
          imageVector = primaryCtaIcon,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = primaryCtaText,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun StatTile(
  icon: ImageVector,
  label: String,
  value: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = CharcoalCard,
    border = BorderStroke(1.dp, BronzeBorder),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MutedParchment,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun InlineCheckChip(
  label: String,
  completed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = if (completed) JadeContainer else CharcoalCardHigh,
    border = BorderStroke(1.dp, if (completed) JadeTertiary.copy(alpha = 0.55f) else BronzeBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(6.dp))
      Icon(
        imageVector =
          if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription = if (completed) "Completado" else "Pendiente",
        tint = if (completed) JadeTertiary else SubtleStone,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun CompactDetailCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = CharcoalCard,
    border = BorderStroke(1.dp, BronzeBorder),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = SubtleStone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MetaColumn(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = SubtleStone,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      color = ParchmentText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun FooterActionItem(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MutedParchment,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
      color = ParchmentText,
      maxLines = 1,
    )
  }
}

private fun readDeviceStatusBarInfo(context: Context): DeviceStatusBarInfo {
  val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

  var batteryPct: Int? = null
  var charging = false
  try {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    if (intent != null) {
      val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
      val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
      if (level >= 0 && scale > 0) {
        batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
      }
      val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
      charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    }
  } catch (_: Exception) {
    batteryPct = null
  }

  val wifiConnected =
    try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val active = cm?.activeNetwork
      val caps = cm?.getNetworkCapabilities(active)
      caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
    } catch (_: Exception) {
      false
    }

  return DeviceStatusBarInfo(
    clockText = clock,
    batteryPercent = batteryPct,
    isCharging = charging,
    isWifiConnected = wifiConnected,
  )
}
