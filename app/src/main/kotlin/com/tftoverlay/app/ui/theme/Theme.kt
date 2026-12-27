package com.tftoverlay.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HextechDarkScheme = darkColorScheme(
  primary = HextechGold,
  onPrimary = HextechBg,
  primaryContainer = HextechGoldDim,
  onPrimaryContainer = HextechGoldBright,
  secondary = HextechCyan,
  onSecondary = HextechBg,
  background = HextechBg,
  onBackground = TextPrimary,
  surface = HextechSurface,
  onSurface = TextPrimary,
  surfaceVariant = HextechSurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = HextechBorder,
  error = DangerRed,
)

@Composable
fun TFTOverlayTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = HextechDarkScheme,
    typography = Typography,
    content = content
  )
}
