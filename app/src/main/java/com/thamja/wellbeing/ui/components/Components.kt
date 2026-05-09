package com.thamja.wellbeing.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.thamja.wellbeing.ui.theme.ThamjaTokens

/**
 * Generic raised card used by Dashboard / Schedule / etc.
 * Subtle 1px border instead of a shadow — reads cleaner on dark backgrounds.
 */
@Composable
fun ThamjaCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    contentPadding: Int = 20,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (elevated) ThamjaTokens.SurfaceElevated else ThamjaTokens.Surface)
            .border(1.dp, ThamjaTokens.Border, RoundedCornerShape(20.dp))
            .padding(contentPadding.dp),
    ) { content() }
}

/**
 * One row in the App Selection list. Tapping the row toggles selection;
 * the switch is bound to the same state.
 */
@Composable
fun AppRow(
    name: String,
    packageName: String,
    icon: Drawable?,
    blocked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggle(!blocked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon = icon, fallbackLetter = name.firstOrNull()?.uppercase() ?: "?")
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                color = ThamjaTokens.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            // Text(
            //     text = packageName,
            //     color = ThamjaTokens.TextTertiary,
            //     fontSize = 12.sp,
            //     maxLines = 1,
            // )
        }
        Switch(
            checked = blocked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ThamjaTokens.IndigoPrimary,
                uncheckedThumbColor = ThamjaTokens.TextSecondary,
                uncheckedTrackColor = ThamjaTokens.SurfaceElevated,
                uncheckedBorderColor = ThamjaTokens.Border,
            ),
        )
    }
}

@Composable
private fun AppIcon(icon: Drawable?, fallbackLetter: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ThamjaTokens.SurfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            // Drawable → bitmap once per (icon) — fine for the typical 50–250
            // installed apps a user has. Swap for Coil if list grows huge.
            val bitmap = remember(icon) { icon.toBitmap(96, 96).asImageBitmap() }
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = fallbackLetter,
                color = ThamjaTokens.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Compact metric card for the dashboard ("3h 24m" / "12 blocks").
 */
@Composable
fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = ThamjaTokens.IndigoPrimary,
) {
    ThamjaCard(modifier = modifier) {
        Column {
            Text(
                text = label.uppercase(),
                color = ThamjaTokens.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                color = ThamjaTokens.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .height(3.dp)
                    .width(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
fun ThamjaSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Search apps",
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = ThamjaTokens.TextTertiary) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = ThamjaTokens.TextSecondary,
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = ThamjaTokens.Surface,
            unfocusedContainerColor = ThamjaTokens.Surface,
            disabledContainerColor = ThamjaTokens.Surface,
            cursorColor = ThamjaTokens.IndigoPrimary,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = ThamjaTokens.TextPrimary,
            unfocusedTextColor = ThamjaTokens.TextPrimary,
        ),
    )
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            color = ThamjaTokens.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = ThamjaTokens.TextSecondary,
                fontSize = 14.sp,
            )
        }
    }
}
