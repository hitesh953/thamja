package com.thamja.wellbeing.overlay

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.thamja.wellbeing.data.model.DeepWorkSettings
import com.thamja.wellbeing.data.model.MediaType
import com.thamja.wellbeing.ui.theme.ThamjaTheme
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import kotlinx.coroutines.delay

/**
 * Full-screen focus overlay shown when the user opens a Deep Work app.
 *
 * Shows the user-chosen image or video for [settings.overlayDurationSeconds],
 * then calls [onDismiss] to let them into the app. A close button is always
 * visible so the user can skip the ritual if needed.
 *
 * Why a subtle bottom gradient: ensures the dismiss button and timer badge are
 * legible against any media content without obscuring too much of the image.
 */
@Composable
internal fun DeepWorkOverlayContent(
    settings: DeepWorkSettings,
    packageLabel: String,
    onDismiss: () -> Unit,
) {
    val totalSeconds = settings.overlayDurationSeconds
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    val enterAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, tween(durationMillis = 300, easing = LinearEasing))
    }

    // Count down and auto-dismiss when done.
    LaunchedEffect(Unit) {
        repeat(totalSeconds) {
            delay(1_000)
            secondsLeft -= 1
        }
        onDismiss()
    }

    ThamjaTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .alpha(enterAlpha.value),
        ) {
            // ---- Media layer ----
            if (settings.mediaUri != null) {
                when (settings.mediaType) {
                    MediaType.IMAGE -> AsyncImage(
                        model = settings.mediaUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    MediaType.VIDEO -> AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(Uri.parse(settings.mediaUri))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                // No media set yet — solid dark background.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThamjaTokens.OverlayBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Deep Work",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Light,
                    )
                }
            }

            // ---- Bottom gradient scrim so controls are readable ----
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.6f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
            )

            // ---- Top-right close button ----
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Skip",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            // ---- Bottom info bar ----
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 28.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Deep Work",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = packageLabel,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(16.dp))
                // Timer badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    val mins = secondsLeft / 60
                    val secs = secondsLeft % 60
                    val label = if (totalSeconds >= 60)
                        "%d:%02d".format(mins, secs)
                    else
                        "${secondsLeft}s"
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
