package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.LauncherTab
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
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
fun LauncherTopBar(
  currentTab: LauncherTab,
  onJugarClick: () -> Unit,
  onMultiplayerClick: () -> Unit,
  onDatabaseClick: () -> Unit,
  onStorageClick: () -> Unit,
  onSettingsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  var statusInfo by remember { mutableStateOf(readDeviceStatusBarInfo(context)) }

  LaunchedEffect(context) {
    while (true) {
      statusInfo = readDeviceStatusBarInfo(context)
      delay(30_000L)
    }
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TopBarPillButton(
        icon = Icons.Filled.PlayArrow,
        label = strings.navPlay,
        selected = currentTab == LauncherTab.HOME,
        onClick = onJugarClick,
        modifier = Modifier.testTag("top_play_button"),
      )
      TopBarPillButton(
        icon = Icons.Outlined.Lan,
        label = strings.navMultiplayer,
        selected = currentTab == LauncherTab.MULTIPLAYER,
        onClick = onMultiplayerClick,
        modifier = Modifier.testTag("top_multiplayer_button"),
      )
      TopBarPillButton(
        icon = Icons.Outlined.Dataset,
        label = strings.navDatabase,
        selected = currentTab == LauncherTab.DATABASE,
        onClick = onDatabaseClick,
        modifier = Modifier.testTag("top_database_button"),
      )
      TopBarPillButton(
        icon = Icons.Outlined.DataUsage,
        label = strings.navStorage,
        selected = currentTab == LauncherTab.FILES,
        onClick = onStorageClick,
        modifier = Modifier.testTag("explore_bin_button"),
      )
      TopBarPillButton(
        icon = Icons.Outlined.Settings,
        label = strings.navSettings,
        selected = currentTab == LauncherTab.SETTINGS,
        onClick = onSettingsClick,
        modifier = Modifier.testTag("home_settings_button"),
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
        contentDescription = if (statusInfo.isWifiConnected) strings.connectedLabel else strings.disconnectedLabel,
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
            contentDescription = strings.batteryLabel,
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
}

@Composable
private fun TopBarPillButton(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val border =
    if (selected) {
      BorderStroke(width = 1.25.dp, color = Color.White)
    } else {
      BorderStroke(width = 1.dp, color = MutedParchment.copy(alpha = 0.5f))
    }
  val contentColor = if (selected) Color.White else ParchmentText

  Box(
    modifier = modifier
      .height(48.dp)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .height(34.dp)
        .clip(RoundedCornerShape(9.dp))
        .indication(interactionSource = interactionSource, indication = ripple(bounded = true)),
      shape = RoundedCornerShape(9.dp),
      color = CharcoalCardHigh.copy(alpha = 0.92f),
      border = border,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
          ),
          color = contentColor,
          maxLines = 1,
        )
      }
    }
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
