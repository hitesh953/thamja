package com.thamja.wellbeing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.components.ScreenHeader
import com.thamja.wellbeing.ui.components.ThamjaCard
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.util.PermissionHelper

/**
 * Permission setup screen.
 *
 * Three required permissions (overlay + accessibility + usage access) must be granted by the
 * user in system Settings — there's no runtime API. We surface each as a
 * distinct row with status (granted / not granted) and a button that deep-links
 * into the right Settings page.
 */
@Composable
fun PermissionsScreen(
    overlayGranted: Boolean,
    accessibilityEnabled: Boolean,
    usageAccessGranted: Boolean,
    onContinue: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader(
            title = "Permissions",
            subtitle = "Three quick toggles in system Settings.",
        )

        PermissionRow(
            title = "Display over other apps",
            description = "Lets Thamja show the block screen over restricted apps.",
            granted = overlayGranted,
            actionLabel = "Open settings",
            onAction = { PermissionHelper.openOverlaySettings(context) },
        )

        PermissionRow(
            title = "Accessibility access",
            description = "Detects which app you just opened so we can pause it. We don't read screen content.",
            granted = accessibilityEnabled,
            actionLabel = "Open accessibility",
            onAction = { PermissionHelper.openAccessibilitySettings(context) },
        )

        PermissionRow(
            title = "Usage access",
            description = "Enables live tracking for bedtime mode reminders to appear after the cooldown duration.",
            granted = usageAccessGranted,
            actionLabel = "Open usage access",
            onAction = { PermissionHelper.openUsageAccessSettings(context) },
        )

        if (overlayGranted && accessibilityEnabled && usageAccessGranted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ThamjaTokens.IndigoPrimary)
                    .clickable { onContinue() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Continue",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    ThamjaCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = description,
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.size(12.dp))
                StatusDot(granted = granted)
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (granted) ThamjaTokens.SurfaceElevated else ThamjaTokens.IndigoSoft)
                    .clickable { onAction() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (granted) "Granted" else actionLabel,
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun StatusDot(granted: Boolean) {
    val color = if (granted) ThamjaTokens.AccentGreen else ThamjaTokens.SoftRed
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color),
    )
}
