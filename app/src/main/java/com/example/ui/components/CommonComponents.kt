package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.FetchingModalState
import com.example.ui.MainTab
import com.example.ui.theme.DarkNexoraColors
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun SplashProtectionScreen(
  onPrepareMainContent: () -> Unit = {},
  onAnimationFinished: () -> Unit = {},
) {
  val bgNavy = Color(0xFF060C1A)
  val neonLime = Color(0xFFB6FF00)
  val badgeGreen = DarkNexoraColors.emerald
  val badgeBg = DarkNexoraColors.emeraldContainer
  val badgeTrack = DarkNexoraColors.cardBorder
  val progressAnim = remember { Animatable(0f) }
  var preparedMain by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    progressAnim.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 3000, easing = LinearEasing),
    )
    if (!preparedMain) {
      preparedMain = true
      onPrepareMainContent()
    }
    withFrameNanos { }
    withFrameNanos { }
    delay(140L)
    onAnimationFinished()
  }

  val p = progressAnim.value
  val shieldReveal = FastOutSlowInEasing.transform((p / 0.42f).coerceIn(0f, 1f))
  val textAlpha = FastOutSlowInEasing.transform((p / 0.36f).coerceIn(0f, 1f)).let { 0.45f + 0.55f * it }
  val textScale = 0.94f + 0.06f * FastOutSlowInEasing.transform((p / 0.36f).coerceIn(0f, 1f))
  val ringProgress = FastOutSlowInEasing.transform(((p - 0.22f) / 0.44f).coerceIn(0f, 1f))
  val lockRaw = ((p - 0.54f) / 0.24f).coerceIn(0f, 1f)
  val lockScale = if (lockRaw <= 0f) {
    0f
  } else {
    val s = 1.65f
    val t = lockRaw - 1f
    (t * t * ((s + 1f) * t + s) + 1f).coerceAtLeast(0f)
  }
  val finishPulse = if (p > 0.78f) {
    sin(((p - 0.78f) / 0.22f) * Math.PI).toFloat().coerceAtLeast(0f) * 0.08f
  } else {
    0f
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(bgNavy)
      .padding(horizontal = 18.dp, vertical = 34.dp)
      .navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(Modifier.height(24.dp))

    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      val logoBoxSize = minOf(maxWidth * 0.92f, maxHeight * 0.78f).coerceIn(290.dp, 360.dp)

      Box(
        modifier = Modifier.size(logoBoxSize),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val cx = w / 2f
          val cy = h / 2f

          // Subtle luminous backdrop behind shield from Frame 1 so screen never appears dead/black
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                neonLime.copy(alpha = 0.11f + 0.07f * p + finishPulse),
                badgeGreen.copy(alpha = 0.05f),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = w * 0.48f,
            ),
            radius = w * 0.48f,
            center = Offset(cx, cy),
          )

          // Large bold heraldic shield proportions matching img_nexora_logo
          val topPeakY = cy - h * 0.315f
          val topShoulderY = cy - h * 0.220f
          val sideX = w * 0.285f
          val bottomY = cy + h * 0.315f

          val fullShieldPath = Path().apply {
            moveTo(cx, topPeakY)
            quadraticTo(cx - sideX * 0.50f, topPeakY + h * 0.056f, cx - sideX, topShoulderY)
            cubicTo(
              cx - sideX * 1.03f, cy + h * 0.025f,
              cx - sideX * 0.76f, cy + h * 0.190f,
              cx, bottomY,
            )
            cubicTo(
              cx + sideX * 0.76f, cy + h * 0.190f,
              cx + sideX * 1.03f, cy + h * 0.025f,
              cx + sideX, topShoulderY,
            )
            quadraticTo(cx + sideX * 0.50f, topPeakY + h * 0.056f, cx, topPeakY)
            close()
          }

          val leftHalfPath = Path().apply {
            moveTo(cx, topPeakY)
            quadraticTo(cx - sideX * 0.50f, topPeakY + h * 0.056f, cx - sideX, topShoulderY)
            cubicTo(
              cx - sideX * 1.03f, cy + h * 0.025f,
              cx - sideX * 0.76f, cy + h * 0.190f,
              cx, bottomY,
            )
          }
          val rightHalfPath = Path().apply {
            moveTo(cx, topPeakY)
            quadraticTo(cx + sideX * 0.50f, topPeakY + h * 0.056f, cx + sideX, topShoulderY)
            cubicTo(
              cx + sideX * 1.03f, cy + h * 0.025f,
              cx + sideX * 0.76f, cy + h * 0.190f,
              cx, bottomY,
            )
          }

          val orbitRect = Rect(
            left = cx - w * 0.475f,
            top = cy - h * 0.132f,
            right = cx + w * 0.475f,
            bottom = cy + h * 0.222f,
          )
          val orbitPivot = Offset(cx, cy + h * 0.045f)

          // 1. Back arc of orbital ring behind the shield
          if (ringProgress > 0.10f) {
            val backAlpha = ((ringProgress - 0.10f) / 0.90f).coerceIn(0f, 1f)
            rotate(degrees = -22f, pivot = orbitPivot) {
              val backPath = Path().apply {
                addArc(orbitRect, startAngleDegrees = 195f, sweepAngleDegrees = 135f)
              }
              drawPath(
                path = backPath,
                color = neonLime.copy(alpha = 0.22f * backAlpha),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
              )
              drawPath(
                path = backPath,
                color = neonLime.copy(alpha = 0.90f * backAlpha),
                style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }

          // 2. Mask shield interior so back orbital arc sits behind the shield
          drawPath(path = fullShieldPath, color = bgNavy)

          // 2b. Full shield base outline visible from Frame 1 so it never starts as a disconnected V/chevron
          val strokeW = 8.dp.toPx()
          val glowW = 16.dp.toPx()
          drawPath(
            path = fullShieldPath,
            color = neonLime.copy(alpha = 0.34f + 0.12f * shieldReveal + finishPulse),
            style = Stroke(width = strokeW * 0.90f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          // 3. Bright symmetrical shield trace sweeping cleanly around full shield outline
          if (shieldReveal > 0f) {
            val leftMeasure = PathMeasure().apply { setPath(leftHalfPath, false) }
            val rightMeasure = PathMeasure().apply { setPath(rightHalfPath, false) }
            val leftDrawn = Path()
            val rightDrawn = Path()
            leftMeasure.getSegment(0f, leftMeasure.length * shieldReveal, leftDrawn, true)
            rightMeasure.getSegment(0f, rightMeasure.length * shieldReveal, rightDrawn, true)

            drawPath(
              path = leftDrawn,
              color = neonLime.copy(alpha = 0.22f * shieldReveal),
              style = Stroke(width = glowW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
              path = rightDrawn,
              color = neonLime.copy(alpha = 0.22f * shieldReveal),
              style = Stroke(width = glowW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
              path = leftDrawn,
              color = neonLime,
              style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
              path = rightDrawn,
              color = neonLime,
              style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }

          // 4. Front sweeping orbital swoosh ring wrapping across lower-front of shield
          if (ringProgress > 0f) {
            rotate(degrees = -22f, pivot = orbitPivot) {
              val frontArc = Path().apply {
                addArc(orbitRect, startAngleDegrees = 330f, sweepAngleDegrees = 225f)
              }
              val arcMeasure = PathMeasure().apply { setPath(frontArc, false) }
              val swept = Path()
              arcMeasure.getSegment(0f, arcMeasure.length * ringProgress, swept, true)

              drawPath(
                path = swept,
                color = neonLime.copy(alpha = 0.24f),
                style = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Round),
              )
              drawPath(
                path = swept,
                color = neonLime,
                style = Stroke(width = 7.4.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }

          // 5. Glowing padlock badge on lower-right curve of the orbital ring
          if (lockScale > 0f) {
            val lockCx = cx + w * 0.160f
            val lockCy = cy + h * 0.160f
            val s = lockScale
            val bodyW = 25.dp.toPx() * s
            val bodyH = 20.5.dp.toPx() * s
            val shackleR = 7.2.dp.toPx() * s

            drawCircle(
              color = bgNavy,
              radius = 22.dp.toPx() * s,
              center = Offset(lockCx, lockCy),
            )

            drawArc(
              color = neonLime,
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(lockCx - shackleR, lockCy - bodyH * 0.45f - shackleR * 1.45f),
              size = Size(shackleR * 2f, shackleR * 2.2f),
              style = Stroke(width = 3.6.dp.toPx() * s, cap = StrokeCap.Round),
            )

            drawRoundRect(
              color = neonLime,
              topLeft = Offset(lockCx - bodyW / 2f, lockCy - bodyH * 0.30f),
              size = Size(bodyW, bodyH),
              cornerRadius = CornerRadius(4.6.dp.toPx() * s, 4.6.dp.toPx() * s),
            )

            val holeY = lockCy + bodyH * 0.12f
            drawCircle(
              color = bgNavy,
              radius = 2.6.dp.toPx() * s,
              center = Offset(lockCx, holeY),
            )
            drawLine(
              color = bgNavy,
              start = Offset(lockCx, holeY),
              end = Offset(lockCx, holeY + 5.2.dp.toPx() * s),
              strokeWidth = 2.4.dp.toPx() * s,
              cap = StrokeCap.Round,
            )
          }
        }

        // 6. Centered "NEXORA / TUNNEL" branding inside shield
        Column(
          modifier = Modifier
            .padding(bottom = 20.dp)
            .graphicsLayer {
              alpha = textAlpha
              scaleX = textScale
              scaleY = textScale
            },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "NEXORA",
            color = neonLime,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 27.sp,
            letterSpacing = 2.4.sp,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "TUNNEL",
            color = neonLime,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = 2.6.sp,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    // Bottom Protected / Secured badge + progress indicator in green
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = badgeBg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, badgeGreen.copy(alpha = 0.50f + 0.45f * p)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val tinyShield = Path().apply {
              moveTo(w * 0.5f, h * 0.06f)
              lineTo(w * 0.90f, h * 0.22f)
              cubicTo(w * 0.90f, h * 0.58f, w * 0.72f, h * 0.82f, w * 0.5f, h * 0.95f)
              cubicTo(w * 0.28f, h * 0.82f, w * 0.10f, h * 0.58f, w * 0.10f, h * 0.22f)
              close()
            }
            drawPath(path = tinyShield, color = badgeGreen)
          }
          Text(
            text = stringResource(R.string.protection_badge),
            color = badgeGreen,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 0.8.sp,
          )
        }
      }
      LinearProgressIndicator(
        progress = { p },
        modifier = Modifier
          .width(168.dp)
          .height(3.dp)
          .clip(RoundedCornerShape(50)),
        color = badgeGreen,
        trackColor = badgeTrack,
        gapSize = 0.dp,
        drawStopIndicator = {},
      )
    }
  }
}

@Composable
fun TelegramAnnouncementDialog(
  title: String,
  body: String,
  onJoinTelegram: () -> Unit,
  onDismiss: () -> Unit,
  onDoNotShowAgain: () -> Unit,
) {
  val colors = LocalNexoraColors.current
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 28.dp),
      shape = RoundedCornerShape(24.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
      tonalElevation = 8.dp,
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .testTag("announcement_close_x"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close announcement",
            tint = colors.textMuted,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Filled.Campaign,
            contentDescription = "Announcement",
            tint = colors.emerald,
            modifier = Modifier.size(34.dp),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = body,
            color = colors.textMuted,
            fontFamily = HindSiliguriFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(20.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = onJoinTelegram,
              modifier = Modifier
                .weight(1.35f)
                .height(48.dp)
                .testTag("join_telegram_button"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emerald,
                contentColor = Color(0xFF041209),
              ),
            ) {
              Text(
                text = stringResource(R.string.btn_join_telegram),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              )
            }
            Button(
              onClick = onDismiss,
              modifier = Modifier
                .weight(0.95f)
                .height(48.dp)
                .testTag("announcement_ok_button"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.cardElevated,
                contentColor = colors.textPrimary,
              ),
            ) {
              Text(
                text = stringResource(R.string.btn_ok),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              )
            }
          }

          Spacer(Modifier.height(6.dp))
          TextButton(
            onClick = onDoNotShowAgain,
            modifier = Modifier.testTag("announcement_do_not_show_again"),
          ) {
            Text(
              text = "Do not show again",
              color = colors.textMuted,
              fontSize = 12.sp,
              textDecoration = TextDecoration.Underline,
            )
          }
        }
      }
    }
  }
}

@Composable
fun FetchingConfigsDialog(state: FetchingModalState) {
  if (!state.visible) return
  val colors = LocalNexoraColors.current
  val animatedProgress by animateFloatAsState(
    targetValue = state.progress,
    animationSpec = tween(250),
    label = "fetch_progress",
  )

  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      shape = RoundedCornerShape(20.dp),
      color = Color(0xFF070C08),
      border = BorderStroke(1.2.dp, colors.emerald),
      shadowElevation = 20.dp,
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Terminal,
            contentDescription = null,
            tint = colors.emerald,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "FETCHING CONFIGS",
            color = colors.emerald,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.6.sp,
          )
        }
        Spacer(Modifier.height(16.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .height(156.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          state.lines.takeLast(7).forEach { line ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = line.label,
                color = colors.emerald.copy(alpha = 0.88f),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
              )
              Text(
                text = line.hash,
                color = colors.emerald.copy(alpha = 0.5f),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
              )
            }
          }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { animatedProgress },
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(50)),
          color = colors.emerald,
          trackColor = Color(0xFF1A281E),
          gapSize = 0.dp,
          drawStopIndicator = {},
        )
      }
    }
  }
}

@Composable
fun PowerCoreButton(
  status: ConnectionStatus,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  dialSize: Dp = 224.dp,
) {
  val colors = LocalNexoraColors.current
  val isConnected = status == ConnectionStatus.CONNECTED
  val isConnecting = status == ConnectionStatus.CONNECTING

  val scale by animateFloatAsState(
    targetValue = if (isConnected) 1.03f else 1f,
    animationSpec = spring(dampingRatio = 0.6f),
    label = "core_scale",
  )

  val infinite = rememberInfiniteTransition(label = "ring_spin")
  val sweepOffset by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
    label = "sweep",
  )

  val innerSize = dialSize * 0.65f
  val iconSize = dialSize * 0.23f

  Box(
    modifier = modifier
      .size(dialSize * scale)
      .clip(CircleShape)
      .clickable(onClick = onClick)
      .testTag("power_connect_button"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val outerRadius = size.minDimension / 2f - 8.dp.toPx()

      if (isConnected) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.emerald.copy(alpha = 0.25f), Color.Transparent),
            center = center,
            radius = size.minDimension / 2f,
          )
        )
      }

      // Precision radial gauge ticks inside outer ring (major every 5th tick)
      val tickCount = 60
      val tickOuterR = outerRadius - 2.dp.toPx()
      for (i in 0 until tickCount) {
        val isMajor = i % 5 == 0
        val angleRad = Math.toRadians((i * 6.0) - 90.0)
        val tickLen = if (isMajor) 10.dp.toPx() else 6.dp.toPx()
        val innerR = tickOuterR - tickLen
        val start = Offset(
          center.x + (innerR * cos(angleRad)).toFloat(),
          center.y + (innerR * sin(angleRad)).toFloat(),
        )
        val end = Offset(
          center.x + (tickOuterR * cos(angleRad)).toFloat(),
          center.y + (tickOuterR * sin(angleRad)).toFloat(),
        )
        drawLine(
          color = when {
            isConnected -> colors.emerald.copy(alpha = if (isMajor) 0.65f else 0.42f)
            isMajor -> colors.powerRingTrack.copy(alpha = 0.95f)
            else -> colors.powerRingTrack.copy(alpha = 0.72f)
          },
          start = start,
          end = end,
          strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.3.dp.toPx(),
        )
      }

      // Outer ring arc
      drawCircle(
        color = if (isConnected) colors.emerald.copy(alpha = 0.35f) else colors.powerRingTrack,
        radius = outerRadius,
        style = Stroke(width = 2.dp.toPx()),
      )

      if (isConnected) {
        drawCircle(
          color = colors.emerald,
          radius = outerRadius,
          style = Stroke(width = 3.5.dp.toPx()),
        )
      } else if (isConnecting) {
        drawArc(
          color = colors.emerald,
          startAngle = sweepOffset,
          sweepAngle = 120f,
          useCenter = false,
          topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
          size = Size(outerRadius * 2f, outerRadius * 2f),
          style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
      }
    }

    Box(
      modifier = Modifier
        .size(innerSize)
        .clip(CircleShape)
        .background(
          brush = if (isConnected) {
            Brush.linearGradient(listOf(colors.limeCore, colors.emerald))
          } else {
            Brush.linearGradient(listOf(colors.powerButtonIdle, colors.card))
          }
        )
        .border(
          width = 1.5.dp,
          color = if (isConnected) colors.emerald else colors.cardBorder,
          shape = CircleShape,
        ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.PowerSettingsNew,
        contentDescription = if (isConnected) "Disconnect VPN" else "Connect VPN",
        tint = if (isConnected) Color(0xFF06150A) else colors.textMuted,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
fun LatencySparkline(
  samples: List<Int>,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  Canvas(modifier = modifier) {
    if (samples.size < 2) {
      drawLine(
        color = colors.emerald.copy(alpha = 0.3f),
        start = Offset(0f, size.height * 0.6f),
        end = Offset(size.width, size.height * 0.6f),
        strokeWidth = 2.dp.toPx(),
      )
      return@Canvas
    }
    val minVal = (samples.minOrNull() ?: 0).toFloat()
    val maxVal = (samples.maxOrNull() ?: 1).coerceAtLeast(minVal.toInt() + 10).toFloat()
    val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
    val path = Path()
    samples.forEachIndexed { idx, value ->
      val x = idx * stepX
      val norm = (value - minVal) / (maxVal - minVal)
      val y = size.height - (norm * size.height * 0.8f + size.height * 0.1f)
      if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
      path = path,
      color = colors.emerald,
      style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

@Composable
fun CountryFlagBadge(
  countryCode: String,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 16.sp,
) {
  val emoji = when (countryCode.uppercase()) {
    "BD" -> "\uD83C\uDDE7\uD83C\uDDE9"
    "SG" -> "\uD83C\uDDF8\uD83C\uDDEC"
    "US" -> "\uD83C\uDDFA\uD83C\uDDF8"
    "PK" -> "\uD83C\uDDF5\uD83C\uDDF0"
    "IN" -> "\uD83C\uDDEE\uD83C\uDDF3"
    "DE" -> "\uD83C\uDDE9\uD83C\uDDEA"
    "UK", "GB" -> "\uD83C\uDDEC\uD83C\uDDE7"
    else -> "\uD83C\uDF10"
  }
  Text(
    text = emoji,
    fontSize = fontSize,
    modifier = modifier,
  )
}

@Composable
fun ProtocolChip(text: String, kind: Int = 0) {
  val colors = LocalNexoraColors.current
  val borderColor = when (kind) {
    0 -> colors.oliveTag.copy(alpha = 0.7f)
    1 -> colors.cardBorder
    else -> colors.tealTag.copy(alpha = 0.65f)
  }
  val textColor = when (kind) {
    0 -> colors.oliveTag
    1 -> colors.textMuted
    else -> colors.tealTag
  }
  Surface(
    shape = RoundedCornerShape(50),
    color = borderColor.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, borderColor),
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.SemiBold,
      fontFamily = SpaceGroteskFontFamily,
      modifier = Modifier.padding(horizontal = 8.5.dp, vertical = 2.5.dp),
    )
  }
}

@Composable
fun FloatingPillBottomNav(
  currentTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalNexoraColors.current
  val items = listOf(
    Triple(MainTab.HOME, stringResource(R.string.nav_home), Pair(Icons.Filled.Shield, Icons.Outlined.Shield)),
    Triple(MainTab.CONFIGS, stringResource(R.string.nav_configs), Pair(Icons.Filled.Storage, Icons.Outlined.Storage)),
    Triple(MainTab.LOGS, stringResource(R.string.nav_logs), Pair(Icons.Filled.Terminal, Icons.Outlined.Terminal)),
    Triple(MainTab.SETTINGS, stringResource(R.string.nav_settings), Pair(Icons.Filled.Tune, Icons.Outlined.Tune)),
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(32.dp),
      color = colors.navPillBg,
      border = BorderStroke(1.dp, colors.cardBorder),
      shadowElevation = 10.dp,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { (tab, label, icons) ->
          val selected = tab == currentTab
          val pillBg = if (selected) colors.emerald else Color.Transparent
          val contentTint = if (selected) Color(0xFF041209) else colors.textMuted

          Row(
            modifier = Modifier
              .then(if (selected) Modifier.weight(1.45f) else Modifier.weight(1f))
              .height(48.dp)
              .clip(RoundedCornerShape(24.dp))
              .background(pillBg)
              .clickable { onSelectTab(tab) }
              .testTag("nav_${tab.name.lowercase()}"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (selected) icons.first else icons.second,
              contentDescription = label,
              tint = contentTint,
              modifier = Modifier.size(20.dp),
            )
            if (selected) {
              Spacer(Modifier.width(6.dp))
              Text(
                text = label,
                color = contentTint,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                fontFamily = SpaceGroteskFontFamily,
              )
            }
          }
        }
      }
    }
  }
}

fun formatBytesSpeed(bytesPerSec: Long): String {
  return when {
    bytesPerSec >= 1_048_576 -> String.format("%.1f MB/s", bytesPerSec / 1_048_576.0)
    bytesPerSec >= 1024 -> String.format("%.1f KB/s", bytesPerSec / 1024.0)
    else -> "$bytesPerSec B/s"
  }
}

fun formatBytesTotal(bytes: Long): String {
  return when {
    bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
  }
}

fun formatDuration(seconds: Long): String {
  val h = seconds / 3600
  val m = (seconds % 3600) / 60
  val s = seconds % 60
  return String.format("%02d:%02d:%02d", h, m, s)
}

fun formatExpiryCountdown(expiresAtMillis: Long): Pair<String, Int> {
  val diff = expiresAtMillis - System.currentTimeMillis()
  if (diff <= 0L) return "Expired" to 2
  val hours = diff / (60 * 60 * 1000)
  val days = hours / 24
  val remHours = hours % 24
  val label = if (days > 0) "${days}d ${remHours}h left" else "${hours.coerceAtLeast(1)}h left"
  val severity = if (hours < 24) 1 else 0
  return label to severity
}
