package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.LacquerSurface
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun LanguagePickerDialog(
  currentLanguage: AppLanguage,
  title: String,
  closeLabel: String,
  onLanguageSelected: (AppLanguage) -> Unit,
  onDismiss: () -> Unit,
) {
  val rows = remember { AppLanguage.entries.chunked(2) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = LacquerSurface,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Language,
          contentDescription = null,
          tint = VermilionPrimary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = ParchmentText,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rows.forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pair.forEach { lang ->
              val selected = lang == currentLanguage
              Surface(
                onClick = { onLanguageSelected(lang) },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("language_option_${lang.code}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) VermilionContainer else CharcoalCard,
                border = BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) VermilionPrimary else BronzeBorder,
                ),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = lang.nativeName,
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  if (selected) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = null,
                      tint = VermilionPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp),
      ) {
        Text(text = closeLabel, color = ParchmentText)
      }
    },
  )
}
