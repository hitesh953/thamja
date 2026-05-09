package com.thamja.wellbeing.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.theme.ThamjaTheme
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import kotlinx.coroutines.delay

private const val REMINDER_DURATION_SECONDS = 20

/**
 * Lightweight overlay shown after the user's break interval has elapsed.
 *
 * Auto-dismisses after [REMINDER_DURATION_SECONDS] so it never fully blocks
 * the user — it's a nudge, not a wall. A thin progress bar makes the
 * auto-dismiss timer visible.
 */
@Composable
internal fun BreakReminderContent(
    reminderText: String,
    onDismiss: () -> Unit,
) {
    var secondsLeft by remember { mutableIntStateOf(REMINDER_DURATION_SECONDS) }
    val progress = remember { Animatable(1f) }
    val enterAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, tween(200, easing = LinearEasing))
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = REMINDER_DURATION_SECONDS * 1_000,
                easing = LinearEasing,
            ),
        )
    }

    LaunchedEffect(Unit) {
        repeat(REMINDER_DURATION_SECONDS) {
            delay(1_000)
            secondsLeft -= 1
        }
        onDismiss()
    }

    ThamjaTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .alpha(enterAlpha.value),
            contentAlignment = Alignment.Center,
        ) {
            // Radial glow behind the card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ThamjaTokens.IndigoGlow.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                            radius = 600f,
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(ThamjaTokens.Surface)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = ThamjaTokens.IndigoPrimary,
                    modifier = Modifier.size(48.dp),
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    text = reminderText,
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "You've been focused for a while. Take a moment.",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

                LinearProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = ThamjaTokens.IndigoPrimary,
                    trackColor = ThamjaTokens.RingTrack,
                    strokeCap = StrokeCap.Round,
                )

                Spacer(Modifier.height(4.dp))

                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Dismiss (${secondsLeft}s)",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}
