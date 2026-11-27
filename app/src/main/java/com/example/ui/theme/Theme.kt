package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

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
  content: @Composable () -> Unit,
) {
  val extended = if (darkTheme) DarkNexoraColors else LightNexoraColors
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
