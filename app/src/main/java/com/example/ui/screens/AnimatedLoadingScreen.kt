package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VermilionPrimary

@Composable
fun AnimatedLoadingScreen(
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "first_launch_loader")

  val outerRotation by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1050, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "outer_rotation",
  )

  val innerRotation by transition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1550, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "inner_rotation",
  )

  val pulse by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 750, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "center_pulse",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Canvas(modifier = Modifier.size(64.dp)) {
        val outerStroke = 4.dp.toPx()
        val innerInset = 11.dp.toPx()
        val innerStroke = 2.5.dp.toPx()

        // Outer subtle track
        drawCircle(
          color = BronzeBorder,
          radius = (size.minDimension - outerStroke) / 2f,
          style = Stroke(width = outerStroke),
        )

        // Rotating primary blue arc
        drawArc(
          color = VermilionPrimary,
          startAngle = outerRotation,
          sweepAngle = 110f,
          useCenter = false,
          topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
          size = Size(size.width - outerStroke, size.height - outerStroke),
          style = Stroke(width = outerStroke, cap = StrokeCap.Round),
        )

        // Counter-rotating fine white inner arc
        drawArc(
          color = Color.White.copy(alpha = 0.65f),
          startAngle = innerRotation,
          sweepAngle = 75f,
          useCenter = false,
          topLeft = Offset(innerInset, innerInset),
          size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
          style = Stroke(width = innerStroke, cap = StrokeCap.Round),
        )

        // Pulsing center dot
        drawCircle(
          color = VermilionPrimary.copy(alpha = pulse),
          radius = 4.dp.toPx() * (0.85f + 0.25f * pulse),
        )
      }

      Text(
        text = "Cargando…",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedParchment.copy(alpha = 0.6f + 0.4f * pulse),
      )
    }
  }
}
