package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdHocSettings
import com.example.data.LocalLanInfo
import com.example.ui.components.LacquerCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCardHigh
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun MultiplayerScreen(
  lanInfo: LocalLanInfo,
  adHocSettings: AdHocSettings,
  onRefreshLanClick: () -> Unit,
  onUpdateSettings: ((AdHocSettings) -> AdHocSettings) -> Unit,
  onRandomizeMacClick: () -> Unit,
  onExportNetworkIniClick: () -> Unit,
  onLaunchGameClick: () -> Unit,
  onCopiedMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extra = LocalExtraStrings.current

  fun copyText(label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    onCopiedMessage("$label copiado: $value")
  }

  Row(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Left column: Real local LAN status + quick setup steps
    Column(
      modifier = Modifier
        .weight(0.92f)
        .fillMaxHeight()
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Lan,
                contentDescription = null,
                tint = VermilionPrimary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = extra.mpLanTitle,
                style = MaterialTheme.typography.titleMedium,
                color = ParchmentText,
              )
            }
            StatusPill(
              text = lanInfo.transportLabel,
              dotColor = if (lanInfo.isConnected) VermilionPrimary else SubtleStone,
              backgroundColor = if (lanInfo.isConnected) VermilionContainer else ObsidianBg,
              contentColor = ParchmentText,
            )
          }

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = ObsidianBg,
            border = BorderStroke(1.dp, BronzeBorder),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = extra.mpLocalIpLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = SubtleStone,
                )
                Text(
                  text = lanInfo.localIpv4 ?: extra.mpNotDetected,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = ParchmentText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (lanInfo.localIpv4 != null) {
                IconButton(
                  onClick = { copyText("IP LAN", lanInfo.localIpv4) },
                  modifier = Modifier.testTag("copy_lan_ip_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = extra.mpCopyIp,
                    tint = VermilionPrimary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              IconButton(
                onClick = onRefreshLanClick,
                modifier = Modifier.testTag("refresh_lan_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = extra.mpRefreshNet,
                  tint = MutedParchment,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          Text(
            text = extra.mpWifiHint,
            style = MaterialTheme.typography.bodySmall,
            color = MutedParchment,
          )
        }
      }

      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = extra.mpStepsTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ParchmentText,
          )
          StepRow("1", extra.mpStep1)
          StepRow("2", extra.mpStep2)
          StepRow("3", extra.mpStep3)
        }
      }
    }

    // Right column: Real PPSSPP Ad-Hoc settings + .ini exporter + Launch
    Column(
      modifier = Modifier
        .weight(1.08f)
        .fillMaxHeight()
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      LacquerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = extra.mpAdHocTitle,
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentText,
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onUpdateSettings { it.copy(enabled = !it.enabled) } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(extra.mpEnableWlan, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
              Text(extra.mpEnableWlanSub, style = MaterialTheme.typography.labelSmall, color = SubtleStone)
            }
            Switch(
              checked = adHocSettings.enabled,
              onCheckedChange = { checked -> onUpdateSettings { it.copy(enabled = checked) } },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = VermilionPrimary,
                uncheckedTrackColor = ObsidianBg,
              ),
            )
          }

          HorizontalDivider(color = BronzeBorder.copy(alpha = 0.5f))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onUpdateSettings { it.copy(fastServerMode = !it.fastServerMode) } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(extra.mpHostMode, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
              Text(extra.mpHostModeSub, style = MaterialTheme.typography.labelSmall, color = SubtleStone)
            }
            Switch(
              checked = adHocSettings.fastServerMode,
              onCheckedChange = { checked -> onUpdateSettings { it.copy(fastServerMode = checked) } },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = VermilionPrimary,
                uncheckedTrackColor = ObsidianBg,
              ),
            )
          }

          OutlinedTextField(
            value = adHocSettings.serverHost,
            onValueChange = { value -> onUpdateSettings { it.copy(serverHost = value) } },
            label = { Text(extra.mpServerLabel) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = VermilionPrimary,
              unfocusedBorderColor = BronzeBorder,
              focusedTextColor = ParchmentText,
              unfocusedTextColor = ParchmentText,
              focusedLabelColor = VermilionPrimary,
              unfocusedLabelColor = MutedParchment,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("adhoc_server_input"),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (lanInfo.localIpv4 != null) {
              PresetChip(
                label = "${extra.mpMyIpPrefix} (${lanInfo.localIpv4})",
                onClick = { onUpdateSettings { it.copy(serverHost = lanInfo.localIpv4) } },
              )
            }
            PresetChip(
              label = "myneighborsushicat.com",
              onClick = { onUpdateSettings { it.copy(serverHost = "myneighborsushicat.com") } },
            )
            PresetChip(
              label = "socom.cc",
              onClick = { onUpdateSettings { it.copy(serverHost = "socom.cc") } },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = adHocSettings.portOffset.toString(),
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(5)
                onUpdateSettings { it.copy(portOffset = digits.toIntOrNull() ?: 0) }
              },
              label = { Text(extra.mpPortOffsetLabel) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VermilionPrimary,
                unfocusedBorderColor = BronzeBorder,
                focusedTextColor = ParchmentText,
                unfocusedTextColor = ParchmentText,
                focusedLabelColor = VermilionPrimary,
                unfocusedLabelColor = MutedParchment,
              ),
              modifier = Modifier.weight(0.45f),
            )

            OutlinedTextField(
              value = adHocSettings.virtualMac,
              onValueChange = { value -> onUpdateSettings { it.copy(virtualMac = value.take(17)) } },
              label = { Text(extra.mpVirtualMacLabel) },
              singleLine = true,
              trailingIcon = {
                IconButton(onClick = onRandomizeMacClick) {
                  Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = extra.mpRandomMacDesc,
                    tint = VermilionPrimary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              },
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VermilionPrimary,
                unfocusedBorderColor = BronzeBorder,
                focusedTextColor = ParchmentText,
                unfocusedTextColor = ParchmentText,
                focusedLabelColor = VermilionPrimary,
                unfocusedLabelColor = MutedParchment,
              ),
              modifier = Modifier.weight(0.55f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onExportNetworkIniClick,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MutedParchment.copy(alpha = 0.5f)),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("export_network_ini_button"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(extra.mpExportNetIni, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
              onClick = onLaunchGameClick,
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = VermilionPrimary,
                contentColor = Color.White,
              ),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("multiplayer_launch_button"),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(extra.mpOpenGame, maxLines = 1)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StepRow(number: String, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(VermilionContainer),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = VermilionPrimary,
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MutedParchment,
    )
  }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
  Box(
    modifier = Modifier
      .height(48.dp)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = CharcoalCardHigh,
      border = BorderStroke(1.dp, BronzeBorder),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ParchmentText,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
    }
  }
}
