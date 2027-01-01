package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
  onInstallBundledApkClick: () -> Unit,
  onInstallPpssppClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isoReady = info != null
  val addonReady = ppssppStatus.isAnyInstalled || nativeCoreStatus?.isEmbeddedCoreLoaded == true

  val sessionSummary =
    remember(gameStats.sessionCount, gameStats.lastPlayedAtMillis, strings.language) {
      val sessionsText =
        if (gameStats.sessionCount == 1) strings.singleSession
        else strings.multipleSessions(gameStats.sessionCount)
      if (gameStats.lastPlayedAtMillis > 0L) {
        val locale = Locale.forLanguageTag(strings.language.localeTag)
        val last = SimpleDateFormat("d MMM", locale).format(Date(gameStats.lastPlayedAtMillis))
        "$sessionsText · ${strings.lastPlayedPrefix}: $last"
      } else {
        sessionsText
      }
    }

  val primaryCtaText =
    when {
      !isoReady -> strings.selectIso
      addonReady -> strings.navPlay
      isInstallingMotorApk -> strings.preparingShort
      else -> strings.installAddon
    }

  val primaryCtaIcon =
    when {
      !isoReady -> Icons.Filled.Album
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
      .padding(horizontal = 24.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Expanded hero content directly beneath the shared LauncherTopBar
    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(32.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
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

      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.testTag("home_playtime_stat"),
        ) {
          Text(
            text = strings.playTimeLabel,
            style = MaterialTheme.typography.titleSmall,
            color = SubtleStone,
          )
          Text(
            text = formatPlayTime(gameStats.totalPlayTimeMs),
            style = MaterialTheme.typography.displayMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 48.sp,
              lineHeight = 52.sp,
            ),
            color = ParchmentText,
          )
          Text(
            text = sessionSummary,
            style = MaterialTheme.typography.titleSmall,
            color = MutedParchment,
          )
        }

        if (info != null) {
          Text(
            text = "${info.discId} · ${formatByteSize(info.isoSizeBytes)}",
            style = MaterialTheme.typography.bodyMedium,
            color = SubtleStone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Metadata strip + bottom-right primary Jugar button
    HorizontalDivider(color = BronzeBorder.copy(alpha = 0.6f))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        MetaColumn(label = strings.releaseDateLabel, value = strings.releaseDateValue, modifier = Modifier.weight(1f))
        MetaColumn(label = strings.genreLabel, value = strings.genreValue, modifier = Modifier.weight(1f))
        MetaColumn(label = strings.developerLabel, value = "Capcom", modifier = Modifier.weight(0.9f))
      }

      Spacer(Modifier.width(12.dp))

      Button(
        onClick = onPrimaryCtaClick,
        enabled = !isInstallingMotorApk || addonReady || !isoReady,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = VermilionPrimary,
          contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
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
