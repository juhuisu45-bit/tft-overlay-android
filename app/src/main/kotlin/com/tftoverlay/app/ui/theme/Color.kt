package com.tftoverlay.app.ui.theme

import androidx.compose.ui.graphics.Color

val HextechBg = Color(0xFF0A0E17)
val HextechSurface = Color(0xFF121929)
val HextechSurfaceElevated = Color(0xFF1B253B)
val HextechBorder = Color(0xFF2B3A57)

val HextechGold = Color(0xFFC89B3C)
val HextechGoldBright = Color(0xFFF0E6D2)
val HextechGoldDim = Color(0xFF785A28)
val HextechCyan = Color(0xFF0AC8B9)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val TierSColor = Color(0xFFFFB020)
val TierAColor = Color(0xFFA855F7)
val TierBColor = Color(0xFF3B82F6)
val TierCColor = Color(0xFF64748B)

val Cost1Color = Color(0xFF9CA3AF)
val Cost2Color = Color(0xFF22C55E)
val Cost3Color = Color(0xFF3B82F6)
val Cost4Color = Color(0xFFC026D3)
val Cost5Color = Color(0xFFF59E0B)
val Cost7Color = Color(0xFF7DD3FC)

val SuccessGreen = Color(0xFF10B981)
val DangerRed = Color(0xFFEF4444)

fun costColor(cost: Int): Color = when {
  cost <= 1 -> Cost1Color
  cost == 2 -> Cost2Color
  cost == 3 -> Cost3Color
  cost == 4 -> Cost4Color
  cost <= 6 -> Cost5Color
  else -> Cost7Color
}
