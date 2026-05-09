package com.thamja.wellbeing.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.theme.ThamjaTheme
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import kotlinx.coroutines.delay

/**
 * The block screen. Pure Compose — rendered into a WindowManager-attached
 * ComposeView from [OverlayService].
 *
 * Visual brief
 *   - Full-bleed near-black background with a soft indigo glow behind the ring.
 *   - Big circular progress ring drains over [COUNTDOWN_SECONDS] seconds.
 *   - Title "Take a Break", subtitle naming the blocked app.
 *   - "Continue Anyway" stays disabled until the timer ends — that's the friction.
 *   - "Close App" is always live for users who want out immediately.
 *   - Entrance: 220ms fade + slight scale-up. No bounce.
 */
@Composable
internal fun OverlayContent(
    blockedPackageName: String,
    onContinueAnyway: () -> Unit,
    onCloseApp: () -> Unit,
) {
    val context = LocalContext.current
    val appLabel = remember(blockedPackageName) {
        runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(blockedPackageName, 0)).toString()
        }.getOrDefault(blockedPackageName)
    }

    var secondsLeft by remember { mutableIntStateOf(COUNTDOWN_SECONDS) }
    val canContinue = secondsLeft <= 0

    // Drives the ring sweep — value goes 1f → 0f over the countdown duration.
    val ringProgress = remember { Animatable(1f) }

    // Entrance animation values.
    val enterAlpha = remember { Animatable(0f) }
    val enterScale = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        // Fade + scale in.
        enterAlpha.animateTo(1f, tween(durationMillis = 220, easing = LinearEasing))
    }
    LaunchedEffect(Unit) {
        enterScale.animateTo(1f, tween(durationMillis = 260, easing = LinearEasing))
    }

    LaunchedEffect(Unit) {
        ringProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = COUNTDOWN_SECONDS * 1000,
                easing = LinearEasing,
            ),
        )
    }

    LaunchedEffect(Unit) {
        // Tick the visible counter once per second. We run this in parallel
        // with the ring animation so they stay in sync.
        repeat(COUNTDOWN_SECONDS) {
            delay(1000)
            secondsLeft -= 1
        }
    }

    ThamjaTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ThamjaTokens.OverlayBackground)
                .alpha(enterAlpha.value),
            contentAlignment = Alignment.Center,
        ) {
            // Soft indigo glow behind the ring — drawn with a radial brush.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ThamjaTokens.IndigoGlow.copy(alpha = 0.32f),
                                Color.Transparent,
                            ),
                            radius = 700f,
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
                    .scale(enterScale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CountdownRing(
                    progress = ringProgress.value,
                    secondsLeft = secondsLeft,
                )

                Spacer(Modifier.height(40.dp))

                Text(
                    text = "Take a Break",
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "You've reached your limit on $appLabel",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(48.dp))

                Button(
                    onClick = onContinueAnyway,
                    enabled = canContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThamjaTokens.IndigoPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = ThamjaTokens.IndigoPrimary.copy(alpha = 0.35f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f),
                    ),
                ) {
                    Text(
                        text = if (canContinue) "Continue anyway" else "Continue in ${secondsLeft}s",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = onCloseApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Close app",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * Circular progress ring with the seconds-remaining number in the center.
 * Drawn with Canvas because we want exact control over stroke caps and the
 * background "track" arc behind the active progress arc.
 */
@Composable
private fun CountdownRing(progress: Float, secondsLeft: Int) {
    val ringSize = 168.dp
    val strokeWidth = 6.dp
    // Capture before entering DrawScope (Canvas lambda is not @Composable).
    val trackColor = ThamjaTokens.RingTrack
    val activeColor = ThamjaTokens.IndigoPrimary

    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier.fillMaxSize(),
        ) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            val topLeft = androidx.compose.ui.geometry.Offset(stroke.width / 2, stroke.width / 2)

            // Track ring (faint).
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            // Active progress ring.
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
        }

        Text(
            text = secondsLeft.coerceAtLeast(0).toString(),
            color = ThamjaTokens.TextPrimary,
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
        )
    }
}

private const val COUNTDOWN_SECONDS = 5
