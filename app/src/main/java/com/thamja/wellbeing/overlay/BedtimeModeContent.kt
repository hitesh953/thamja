package com.thamja.wellbeing.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.theme.ThamjaTheme
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bedtime Mode overlay — a calm, peaceful UI that appears when a blocked app is
 * opened during the bedtime window.
 *
 * Design philosophy: low stimulation, slow animations, emotionally supportive messaging.
 */
@Composable
fun BedtimeModeContent(
    frictionSeconds: Int,
    packageName: String,
    onGoBack: () -> Unit,
    onContinueAnyway: () -> Unit,
    isReminder: Boolean = false,
) {
    ThamjaTheme(darkTheme = true) {
        // Entrance animations
        val enterAlpha = remember { Animatable(0f) }
        val enterOffset = remember { Animatable(40f) }

        LaunchedEffect(Unit) {
            enterAlpha.animateTo(1f, tween(300, easing = androidx.compose.animation.core.LinearEasing))
        }
        LaunchedEffect(Unit) {
            enterOffset.animateTo(0f, tween(350, easing = EaseOut))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(enterAlpha.value)
                .background(Color(0xFF040617)) // Deep midnight blue
                .padding(top = enterOffset.value.dp),
        ) {
            // Background: stars and moon on canvas
            NightSkyLayer(modifier = Modifier.fillMaxSize())

            // Radial gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFF2D1B69).copy(alpha = 0.35f),
                                Color.Transparent,
                            ),
                            radius = 800f,
                        ),
                    ),
            )

            // Main content
            BedtimeModePhases(
                frictionSeconds = frictionSeconds,
                onGoBack = onGoBack,
                onContinueAnyway = onContinueAnyway,
                isReminder = isReminder,
            )
        }
    }
}

/**
 * Renders a static night sky: stars and a crescent moon.
 */
@Composable
private fun NightSkyLayer(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    androidx.compose.foundation.Canvas(modifier = modifier) {
        // Draw ~60 stars
        val random = java.util.Random(42) // Seeded for consistency
        val starColor = Color(0xFFD4C8F0).copy(alpha = 0.5f)
        repeat(60) {
            val x = random.nextFloat() * size.width
            val y = random.nextFloat() * size.height * 0.7f // Concentrate in upper half
            val size = random.nextFloat() * 2 + 1 // 1-3 dp
            drawCircle(starColor, radius = size, center = androidx.compose.ui.geometry.Offset(x, y))
        }

        // Draw a crescent moon in the upper right
        val moonRadius = 60f
        val moonX = size.width * 0.85f
        val moonY = size.height * 0.15f
        val moonColor = Color(0xFFF5E6C8)
        val dimColor = Color(0xFF040617)

        // Draw filled circle (moon body)
        drawCircle(moonColor, radius = moonRadius, center = androidx.compose.ui.geometry.Offset(moonX, moonY))
        // Draw dark circle to create crescent (overlapping to the right)
        drawCircle(dimColor, radius = moonRadius - 10f, center = androidx.compose.ui.geometry.Offset(moonX + 25f, moonY))
    }
}

/**
 * Two-phase overlay:
 * Phase 1: Countdown with breathing animation and disabled buttons
 * Phase 2: Action phase with two buttons
 */
@Composable
private fun BedtimeModePhases(
    frictionSeconds: Int,
    onGoBack: () -> Unit,
    onContinueAnyway: () -> Unit,
    isReminder: Boolean = false,
) {
    val secondsLeft = remember { mutableIntStateOf(frictionSeconds) }
    val isCountdownActive = remember { mutableIntStateOf(if (isReminder) 0 else 1) }

    // Countdown timer — skipped for reminder overlays (they're gentler)
    if (!isReminder) {
        LaunchedEffect(Unit) {
            repeat(frictionSeconds) {
                kotlinx.coroutines.delay(1000)
                secondsLeft.intValue -= 1
            }
            isCountdownActive.intValue = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (isCountdownActive.intValue) {
            1 -> CountdownPhase(frictionSeconds, secondsLeft.intValue, onGoBack, onContinueAnyway)
            else -> ActionPhase(onGoBack, onContinueAnyway, isReminder)
        }
    }
}

/**
 * Phase 1: Show countdown with breathing animation.
 */
@Composable
private fun CountdownPhase(
    frictionSeconds: Int,
    secondsLeft: Int,
    onGoBack: () -> Unit,
    onContinueAnyway: () -> Unit,
) {
    val breathingScale = remember { Animatable(0.7f) }
    val indigoColor = ThamjaTokens.IndigoPrimary

    // Breathing animation: 4s in, 4s out, repeat
    LaunchedEffect(Unit) {
        breathingScale.animateTo(
            1f,
            infiniteRepeatable(
                animation = tween(4000, easing = EaseInOut),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Breathing circle with glow
        Box(
            modifier = Modifier
                .size(220.dp)
                .scale(breathingScale.value),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Color(0xFF6B5BE6).copy(alpha = 0.2f),
                    ),
            )
            // Inner circle ring
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            ) {
                val strokeWidth = 4f
                drawCircle(
                    color = indigoColor.copy(alpha = 0.4f),
                    radius = size.minDimension / 2,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        Spacer(Modifier.height(48.dp))

        // "Take a breath first…" message
        Text(
            text = "Take a breath first…",
            color = ThamjaTokens.TextSecondary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))

        // Countdown text
        Text(
            text = "${secondsLeft}s",
            color = ThamjaTokens.TextPrimary,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(32.dp))

        // Disabled buttons preview
        Button(
            text = "Go Back",
            onClick = onGoBack,
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        Button(
            text = "Continue Anyway",
            onClick = onContinueAnyway,
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
            isPrimary = true,
        )
    }
}

/**
 * Phase 2: Main message and action buttons.
 */
@Composable
private fun ActionPhase(
    onGoBack: () -> Unit,
    onContinueAnyway: () -> Unit,
    isReminder: Boolean = false,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Headline — differs for reminder vs first overlay
        val headlineText = if (isReminder) "Still scrolling?" else "Your mind deserves rest."
        Text(
            text = headlineText,
            color = ThamjaTokens.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(16.dp))

        // Body message
        val bodyText = if (isReminder)
            "Your rest matters too."
        else
            "Tomorrow feels better when you sleep now."
        Text(
            text = bodyText,
            color = ThamjaTokens.TextSecondary,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp,
        )

        Spacer(Modifier.height(24.dp))

        // Subtitle
        val subtitleText = if (isReminder)
            "You asked me to check on you again."
        else
            "Late-night scrolling often lasts longer than expected."
        Text(
            text = subtitleText,
            color = ThamjaTokens.TextTertiary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(48.dp))

        // Action buttons
        Button(
            text = "Go Back",
            onClick = onGoBack,
            enabled = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        Button(
            text = "Continue Anyway",
            onClick = onContinueAnyway,
            enabled = true,
            modifier = Modifier.fillMaxWidth(),
            isPrimary = true,
        )
    }
}

/**
 * Reusable button composable for bedtime mode.
 */
@Composable
private fun Button(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isPrimary) ThamjaTokens.IndigoSoft else ThamjaTokens.SurfaceElevated,
            )
            .clickable(enabled = enabled) { if (enabled) onClick() }
            .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (isPrimary) Color.White else ThamjaTokens.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
