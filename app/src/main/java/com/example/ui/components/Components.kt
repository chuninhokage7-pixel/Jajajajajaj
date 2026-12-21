package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SubtleStone
import com.example.ui.theme.VermilionPrimary

@Composable
fun LacquerCard(
  modifier: Modifier = Modifier,
  borderColor: Color = BronzeBorder,
  containerColor: Color = CharcoalCard,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    content()
  }
}

@Composable
fun StatusPill(
  text: String,
  dotColor: Color,
  backgroundColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = backgroundColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(dotColor)
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MetricBadge(
  label: String,
  value: String,
  icon: ImageVector,
  accentColor: Color = MutedParchment,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = CharcoalCard,
    border = BorderStroke(1.dp, BronzeBorder),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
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
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Action button with the completion checkmark placed directly INSIDE the trailing edge.
 */
@Composable
fun CheckableActionButton(
  text: String,
  icon: ImageVector,
  completed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  primary: Boolean = false,
  enabled: Boolean = true,
) {
  val content: @Composable () -> Unit = {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          when {
            primary && !completed -> ParchmentText
            completed -> JadeTertiary
            else -> VermilionPrimary
          },
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription = if (completed) "Completado" else "Pendiente",
        tint =
          when {
            completed -> JadeTertiary
            primary -> ParchmentText.copy(alpha = 0.78f)
            else -> SubtleStone
          },
        modifier = Modifier.size(20.dp),
      )
    }
  }

  if (primary && !completed) {
    Button(
      onClick = onClick,
      enabled = enabled,
      modifier = modifier
        .fillMaxWidth()
        .height(48.dp),
      shape = MaterialTheme.shapes.medium,
      contentPadding = PaddingValues(horizontal = 14.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = VermilionPrimary,
        contentColor = ParchmentText,
      ),
    ) {
      content()
    }
  } else {
    OutlinedButton(
      onClick = onClick,
      enabled = enabled,
      modifier = modifier
        .fillMaxWidth()
        .height(48.dp),
      shape = MaterialTheme.shapes.medium,
      contentPadding = PaddingValues(horizontal = 14.dp),
      border = BorderStroke(
        1.dp,
        if (completed) JadeTertiary.copy(alpha = 0.55f) else BronzeBorder,
      ),
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = if (completed) JadeContainer.copy(alpha = 0.35f) else Color.Transparent,
        contentColor = ParchmentText,
        disabledContentColor = ParchmentText,
        disabledContainerColor = if (completed) JadeContainer.copy(alpha = 0.35f) else Color.Transparent,
      ),
    ) {
      content()
    }
  }
}

@Composable
fun VermilionProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
  completed: Boolean = false,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val fillColor = if (completed) JadeTertiary else VermilionPrimary
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(8.dp)
      .clip(RoundedCornerShape(50))
      .background(ObsidianBg)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(clamped.coerceAtLeast(0.015f))
        .height(8.dp)
        .clip(RoundedCornerShape(50))
        .background(fillColor)
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (!subtitle.isNullOrBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
