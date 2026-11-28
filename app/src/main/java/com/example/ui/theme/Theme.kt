package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NexoraDarkColorScheme = darkColorScheme(
  primary = NexoraEmerald,
  onPrimary = Color(0xFF041209),
  primaryContainer = NexoraEmeraldDeep,
  onPrimaryContainer = NexoraEmerald,
  secondary = NexoraTealTag,
  onSecondary = Color(0xFF041209),
  tertiary = NexoraOliveTag,
  background = NexoraObsidian,
  onBackground = NexoraWhite,
  surface = NexoraCardDark,
  onSurface = NexoraWhite,
  surfaceVariant = NexoraCardElevatedDark,
  onSurfaceVariant = NexoraMuted,
  outline = NexoraBorderDark,
  error = NexoraCrimson,
)

private val NexoraLightColorScheme = lightColorScheme(
  primary = Color(0xFF00B85C),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD7F9E5),
  onPrimaryContainer = Color(0xFF004721),
  secondary = Color(0xFF009963),
  onSecondary = Color.White,
  tertiary = Color(0xFF7D910A),
  background = NexoraLightBg,
  onBackground = NexoraLightText,
  surface = NexoraLightSurface,
  onSurface = NexoraLightText,
  surfaceVariant = NexoraLightCard,
  onSurfaceVariant = NexoraLightMuted,
  outline = NexoraLightBorder,
  error = Color(0xFFD93030),
)

private val NexoraShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun NexoraTheme(
  darkTheme: Boolean = true,
  wallpaperActive: Boolean = false,
  cardOpacity: Float = 1f,
  content: @Composable () -> Unit,
) {
  val base = if (darkTheme) DarkNexoraColors else LightNexoraColors
  val clampedOpacity = cardOpacity.coerceIn(0.25f, 1f)
  val extended = if (wallpaperActive) {
    base.copy(
      canvas = Color.Transparent,
      card = base.card.copy(alpha = clampedOpacity),
      cardElevated = base.cardElevated.copy(alpha = (clampedOpacity + 0.1f).coerceAtMost(0.95f)),
      navPillBg = base.navPillBg.copy(alpha = (clampedOpacity + 0.18f).coerceAtMost(0.96f)),
    )
  } else {
    base
  }
  val colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme

  CompositionLocalProvider(LocalNexoraColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = NexoraShapes,
      content = content,
    )
  }
}
