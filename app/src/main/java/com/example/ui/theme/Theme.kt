package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CleanDarkColorScheme = darkColorScheme(
  primary = VermilionPrimary,
  onPrimary = OnVermilion,
  primaryContainer = VermilionContainer,
  onPrimaryContainer = ParchmentText,
  secondary = GoldSecondary,
  onSecondary = ObsidianBg,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = ParchmentText,
  tertiary = JadeTertiary,
  onTertiary = ObsidianBg,
  tertiaryContainer = JadeContainer,
  onTertiaryContainer = ParchmentText,
  background = ObsidianBg,
  onBackground = ParchmentText,
  surface = LacquerSurface,
  onSurface = ParchmentText,
  surfaceVariant = CharcoalCard,
  onSurfaceVariant = MutedParchment,
  surfaceContainerLowest = ObsidianBg,
  surfaceContainerLow = LacquerSurface,
  surfaceContainer = CharcoalCard,
  surfaceContainerHigh = CharcoalCardHigh,
  outline = BronzeBorder,
  outlineVariant = BronzeBorder.copy(alpha = 0.5f),
  error = ErrorCrimson,
  errorContainer = ErrorContainerDark,
  onErrorContainer = ParchmentText,
)

val AppShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(14.dp),
  extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun Mhp3rdLauncherTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CleanDarkColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
