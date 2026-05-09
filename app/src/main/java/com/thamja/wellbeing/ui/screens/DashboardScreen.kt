package com.thamja.wellbeing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.components.MetricCard
import com.thamja.wellbeing.ui.components.ScreenHeader
import com.thamja.wellbeing.ui.components.ThamjaCard
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.rounded.Favorite

/**
 * Dashboard / home tab.
 *
 * Shows: focus-window summary card, today's metrics (block count, app count),
 * and the list of currently-blocked apps. Setup banner appears at the top
 * until both system permissions are granted.
 */
@Composable
fun DashboardScreen(
    viewModel: BlockingViewModel,
    onOpenApps: () -> Unit,
    onOpenSchedule: () -> Unit,
    permissionsReady: Boolean,
    onOpenPermissions: () -> Unit,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
) {
    val blocked by viewModel.blockedPackages.collectAsState()
    val schedule by viewModel.schedule.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val todayCount by viewModel.todayBlockCount.collectAsState()
    val bedtimeModeSettings by viewModel.bedtimeModeSettings.collectAsState()
    val bedtimeStreakDays by viewModel.bedtimeStreakDays.collectAsState()

    val timeFormat = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val blockedDetails = remember(blocked, installedApps) {
        installedApps.filter { it.packageName in blocked }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                ScreenHeader(
                    title = "Stay focused",
                    subtitle = "Your daily wellbeing at a glance",
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ThamjaTokens.Surface)
                        .clickable { onToggleTheme() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                        tint = ThamjaTokens.IndigoPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (!permissionsReady) {
            item { PermissionPromptCard(onOpenPermissions = onOpenPermissions) }
        }

        if (bedtimeModeSettings.enabled && bedtimeStreakDays > 0) {
            item { BedtimeMorningRewardCard(streakDays = bedtimeStreakDays, durationMinutes = bedtimeModeSettings.durationMinutes) }
        }

        item {
            ThamjaCard(elevated = true) {
                Column {
                    Text(
                        text = "FOCUS WINDOW",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${schedule.startTime.format(timeFormat)}  →  ${schedule.endTime.format(timeFormat)}",
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    val hours = schedule.durationMinutes / 60
                    val mins = schedule.durationMinutes % 60
                    Text(
                        text = if (mins == 0) "$hours hour focus window"
                        else "$hours h $mins m focus window",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    label = "Blocked today",
                    value = todayCount.toString(),
                    accent = ThamjaTokens.IndigoPrimary,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    label = "Apps managed",
                    value = blocked.size.toString(),
                    accent = ThamjaTokens.AccentGreen,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Restricted apps",
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (blockedDetails.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ThamjaTokens.Surface)
                            .border(1.dp, ThamjaTokens.Border, RoundedCornerShape(12.dp))
                            .clickable { onOpenApps() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "+ Add app",
                            color = ThamjaTokens.IndigoPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        if (blockedDetails.isEmpty()) {
            item { EmptyBlockedAppsCard(onOpenApps = onOpenApps) }
        } else {
            items(blockedDetails, key = { it.packageName }) { app ->
                ThamjaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = ThamjaTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Blocked during focus window",
                                color = ThamjaTokens.TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                        // Remove chip — lets the user unblock directly from Dashboard
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ThamjaTokens.SoftRed.copy(alpha = 0.15f))
                                .clickable { viewModel.setBlocked(app.packageName, false) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Remove",
                                color = ThamjaTokens.SoftRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction(
                    label = "Manage apps",
                    onClick = onOpenApps,
                    modifier = Modifier.weight(1f),
                )
                QuickAction(
                    label = "Edit schedule",
                    onClick = onOpenSchedule,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BedtimeMorningRewardCard(streakDays: Int, durationMinutes: Int) {
    ThamjaCard(elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Streak",
                        tint = ThamjaTokens.SoftRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    val message = when (streakDays) {
                        1 -> "Great start! Your mind thanks you."
                        in 2..4 -> "$streakDays-night streak — keep going."
                        in 5..6 -> "$streakDays nights of better sleep!"
                        7 -> "A full week streak!"
                        else -> "$streakDays-night streak — incredible."
                    }
                    Text(
                        text = message,
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                val hoursProtected = durationMinutes / 60
                Text(
                    text = "~$hoursProtected hrs protected",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThamjaTokens.IndigoSoft)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "$streakDays",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PermissionPromptCard(onOpenPermissions: () -> Unit) {
    ThamjaCard(elevated = true) {
        Column {
            Text(
                text = "Finish setup",
                color = ThamjaTokens.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Thamja needs accessibility access and overlay permission to enforce blocks. Both stay on your device.",
                color = ThamjaTokens.TextSecondary,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(14.dp))
            PrimaryButton(text = "Grant permissions", onClick = onOpenPermissions)
        }
    }
}

@Composable
private fun EmptyBlockedAppsCard(onOpenApps: () -> Unit) {
    ThamjaCard {
        Column {
            Text(
                text = "No apps yet",
                color = ThamjaTokens.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Pick the apps you want to pause during your focus window.",
                color = ThamjaTokens.TextSecondary,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(14.dp))
            PrimaryButton(text = "Choose apps", onClick = onOpenApps)
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ThamjaTokens.Surface)
            .clickable { onClick() }
            .padding(20.dp),
    ) {
        Text(
            text = label,
            color = ThamjaTokens.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ThamjaTokens.IndigoPrimary)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
