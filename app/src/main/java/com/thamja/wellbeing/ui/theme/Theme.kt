package com.thamja.wellbeing.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val ThamjaDarkScheme = darkColorScheme(
    primary = ThamjaDark.IndigoPrimary,
    onPrimary = ThamjaDark.TextPrimary,
    primaryContainer = ThamjaDark.IndigoSoft,
    onPrimaryContainer = ThamjaDark.TextPrimary,
    secondary = ThamjaDark.IndigoGlow,
    onSecondary = ThamjaDark.TextPrimary,
    background = ThamjaDark.Background,
    onBackground = ThamjaDark.TextPrimary,
    surface = ThamjaDark.Surface,
    onSurface = ThamjaDark.TextPrimary,
    surfaceVariant = ThamjaDark.SurfaceElevated,
    onSurfaceVariant = ThamjaDark.TextSecondary,
    error = ThamjaDark.SoftRed,
    onError = ThamjaDark.TextPrimary,
    outline = ThamjaDark.Border,
)

private val ThamjaLightScheme = lightColorScheme(
    primary = ThamjaLight.IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E6FF),
    onPrimaryContainer = Color(0xFF1A1560),
    secondary = ThamjaLight.IndigoGlow,
    onSecondary = Color.White,
    background = ThamjaLight.Background,
    onBackground = ThamjaLight.TextPrimary,
    surface = ThamjaLight.Surface,
    onSurface = ThamjaLight.TextPrimary,
    surfaceVariant = ThamjaLight.SurfaceElevated,
    onSurfaceVariant = ThamjaLight.TextSecondary,
    error = ThamjaLight.SoftRed,
    onError = Color.White,
    outline = ThamjaLight.Border,
)

/**
 * Wraps content in the Thamja Material3 theme and provides the matching
 * [ThamjaColors] instance via [LocalThamjaTokens].
 *
 * Defaults to the system dark-mode flag. Pass [darkTheme] explicitly to
 * override (e.g. the overlay screen always wants dark).
 */
@Composable
fun ThamjaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) ThamjaDark else ThamjaLight
    CompositionLocalProvider(LocalThamjaTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) ThamjaDarkScheme else ThamjaLightScheme,
            typography = ThamjaTypography,
            content = content,
        )
    }
}
