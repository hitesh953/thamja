package com.thamja.wellbeing.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * All theme colors in one place. Two instances (ThamjaDark / ThamjaLight) are
 * created below and swapped by [ThamjaTheme] based on the system dark-mode flag.
 *
 * Composables read colors via [ThamjaTokens], which is a @Composable property
 * that delegates to [LocalThamjaTokens] — no import changes needed in call
 * sites, and no hardcoded hex literals escape the theme layer.
 */
data class ThamjaColors(
    val Background: Color,
    val Surface: Color,
    val SurfaceElevated: Color,
    /** Block overlay is always near-black regardless of system theme. */
    val OverlayBackground: Color,
    val IndigoPrimary: Color,
    val IndigoSoft: Color,
    val IndigoGlow: Color,
    val AccentGreen: Color,
    val SoftRed: Color,
    val TextPrimary: Color,
    val TextSecondary: Color,
    val TextTertiary: Color,
    val Border: Color,
    val RingTrack: Color,
)

val ThamjaDark = ThamjaColors(
    Background = Color(0xFF0F0F14),
    Surface = Color(0xFF18181F),
    SurfaceElevated = Color(0xFF20202A),
    OverlayBackground = Color(0xFF09090C),
    IndigoPrimary = Color(0xFF7C72FF),
    IndigoSoft = Color(0xFF5B53C7),
    IndigoGlow = Color(0xFF8B5CF6),
    AccentGreen = Color(0xFF4ADE80),
    SoftRed = Color(0xFFF87171),
    TextPrimary = Color(0xFFF5F5FA),
    TextSecondary = Color(0xFF9B9BA8),
    TextTertiary = Color(0xFF6B6B7A),
    Border = Color(0xFF26262F),
    RingTrack = Color(0xFF2A2A36),
)

val ThamjaLight = ThamjaColors(
    Background = Color(0xFFF4F4FB),
    Surface = Color(0xFFFFFFFF),
    SurfaceElevated = Color(0xFFEEEEF8),
    OverlayBackground = Color(0xFF09090C),
    IndigoPrimary = Color(0xFF7C72FF),
    IndigoSoft = Color(0xFF5B53C7),
    IndigoGlow = Color(0xFF8B5CF6),
    AccentGreen = Color(0xFF22C55E),
    SoftRed = Color(0xFFEF4444),
    TextPrimary = Color(0xFF0F0F1A),
    TextSecondary = Color(0xFF5A5A6A),
    TextTertiary = Color(0xFF8A8A9A),
    Border = Color(0xFFE2E2EC),
    RingTrack = Color(0xFFD0D0E0),
)

val LocalThamjaTokens = staticCompositionLocalOf { ThamjaDark }

/**
 * Composable shorthand: `ThamjaTokens.Background` etc. resolves to the
 * currently-provided [ThamjaColors] instance, so call sites need no changes.
 */
val ThamjaTokens: ThamjaColors
    @Composable get() = LocalThamjaTokens.current
