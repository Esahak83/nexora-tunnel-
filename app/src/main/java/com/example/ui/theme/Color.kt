package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val NexoraObsidian = Color(0xFF070B08)
val NexoraSurfaceDark = Color(0xFF0E1510)
val NexoraCardDark = Color(0xFF121B14)
val NexoraCardElevatedDark = Color(0xFF18241B)
val NexoraBorderDark = Color(0xFF213125)

val NexoraEmerald = Color(0xFF00F076)
val NexoraLimeCore = Color(0xFF7CFF3B)
val NexoraEmeraldDeep = Color(0xFF09381E)
val NexoraOliveTag = Color(0xFFA2BA1E)
val NexoraTealTag = Color(0xFF00D084)
val NexoraAmber = Color(0xFFFFB300)
val NexoraCrimson = Color(0xFFFF5252)

val NexoraWhite = Color(0xFFF2F6F3)
val NexoraMuted = Color(0xFF819186)
val NexoraDimText = Color(0xFF536358)

val NexoraLightBg = Color(0xFFF2F6F3)
val NexoraLightSurface = Color(0xFFFFFFFF)
val NexoraLightCard = Color(0xFFE7EFE9)
val NexoraLightBorder = Color(0xFFCAD9CE)
val NexoraLightText = Color(0xFF0D1710)
val NexoraLightMuted = Color(0xFF4F6155)

@Immutable
data class NexoraExtendedColors(
  val isDark: Boolean,
  val canvas: Color,
  val card: Color,
  val cardElevated: Color,
  val cardBorder: Color,
  val emerald: Color,
  val limeCore: Color,
  val emeraldContainer: Color,
  val oliveTag: Color,
  val tealTag: Color,
  val amber: Color,
  val crimson: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val textDim: Color,
  val navPillBg: Color,
  val powerRingTrack: Color,
  val powerButtonIdle: Color,
  val telegramBlue: Color,
)

val DarkNexoraColors = NexoraExtendedColors(
  isDark = true,
  canvas = NexoraObsidian,
  card = NexoraCardDark,
  cardElevated = NexoraCardElevatedDark,
  cardBorder = NexoraBorderDark,
  emerald = NexoraEmerald,
  limeCore = NexoraLimeCore,
  emeraldContainer = NexoraEmeraldDeep,
  oliveTag = NexoraOliveTag,
  tealTag = NexoraTealTag,
  amber = NexoraAmber,
  crimson = NexoraCrimson,
  textPrimary = NexoraWhite,
  textMuted = NexoraMuted,
  textDim = NexoraDimText,
  navPillBg = Color(0xFF101812),
  powerRingTrack = Color(0xFF222E25),
  powerButtonIdle = Color(0xFF151D17),
  telegramBlue = Color(0xFF28A7E8),
)

val LightNexoraColors = NexoraExtendedColors(
  isDark = false,
  canvas = NexoraLightBg,
  card = NexoraLightSurface,
  cardElevated = NexoraLightCard,
  cardBorder = NexoraLightBorder,
  emerald = Color(0xFF00B85C),
  limeCore = Color(0xFF4CD92B),
  emeraldContainer = Color(0xFFD7F9E5),
  oliveTag = Color(0xFF7D910A),
  tealTag = Color(0xFF009963),
  amber = Color(0xFFD98A00),
  crimson = Color(0xFFD93030),
  textPrimary = NexoraLightText,
  textMuted = NexoraLightMuted,
  textDim = Color(0xFF7E9084),
  navPillBg = Color(0xFFFFFFFF),
  powerRingTrack = Color(0xFFD0DDD3),
  powerButtonIdle = Color(0xFFE1ECE4),
  telegramBlue = Color(0xFF229ED9),
)

val LocalNexoraColors = staticCompositionLocalOf { DarkNexoraColors }
