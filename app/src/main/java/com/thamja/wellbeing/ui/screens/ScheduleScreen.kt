package com.thamja.wellbeing.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.data.model.Schedule
import com.thamja.wellbeing.ui.components.ScreenHeader
import com.thamja.wellbeing.ui.components.ThamjaCard
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Schedule screen.
 *
 * One global focus window applied to every blocked app. The user picks a start
 * and end time; the schedule supports overnight wraps (e.g. 22:00 → 08:00) —
 * see [com.thamja.wellbeing.util.TimeRangeChecker] for the gating logic.
 *
 * For the time picker we lean on the framework's [TimePickerDialog] — it
 * matches platform conventions and keeps us out of the M3 time-picker beta.
 */
@Composable
fun ScheduleScreen(viewModel: BlockingViewModel) {
    val schedule by viewModel.schedule.collectAsState()
    val bedtimeTestMode by viewModel.bedtimeTestMode.collectAsState()
    val bedtimeModeSettings by viewModel.bedtimeModeSettings.collectAsState()
    val context = LocalContext.current
    val timeFormat = remember { DateTimeFormatter.ofPattern("h:mm a") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        ScreenHeader(
            title = "Schedule",
            subtitle = "When should Thamja step in?",
        )

        // Hero range card.
        ThamjaCard(elevated = true) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TimeColumn(
                        label = "Start",
                        time = schedule.startTime,
                        formatter = timeFormat,
                        modifier = Modifier.weight(1f),
                    ) { picked ->
                        viewModel.updateSchedule(
                            schedule.copy(startMinute = picked.toMinuteOfDay()),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 1.dp)
                            .background(ThamjaTokens.Border),
                    )
                    TimeColumn(
                        label = "End",
                        time = schedule.endTime,
                        formatter = timeFormat,
                        modifier = Modifier.weight(1f),
                    ) { picked ->
                        viewModel.updateSchedule(
                            schedule.copy(endMinute = picked.toMinuteOfDay()),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                ScheduleSummaryRow(schedule = schedule)
            }
        }

        // Quick presets.
        Text(
            text = "Suggested",
            color = ThamjaTokens.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PresetChip(
                label = "Bedtime",
                detail = "10 PM – 8 AM",
                selected = schedule.startMinute == 22 * 60 && schedule.endMinute == 8 * 60,
                onClick = {
                    viewModel.updateSchedule(
                        Schedule.fromTimes(LocalTime.of(22, 0), LocalTime.of(8, 0)),
                    )
                },
                modifier = Modifier.weight(1f),
            )
            PresetChip(
                label = "Work",
                detail = "9 AM – 5 PM",
                selected = schedule.startMinute == 9 * 60 && schedule.endMinute == 17 * 60,
                onClick = {
                    viewModel.updateSchedule(
                        Schedule.fromTimes(LocalTime.of(9, 0), LocalTime.of(17, 0)),
                    )
                },
                modifier = Modifier.weight(1f),
            )
            PresetChip(
                label = "Deep work",
                detail = "9 – 12",
                selected = schedule.startMinute == 9 * 60 && schedule.endMinute == 12 * 60,
                onClick = {
                    viewModel.updateSchedule(
                        Schedule.fromTimes(LocalTime.of(9, 0), LocalTime.of(12, 0)),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Invert the window: block outside instead of inside.
        ThamjaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Block outside window",
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (schedule.invertWindow)
                            "Apps are blocked outside this time range"
                        else
                            "Apps are blocked inside this time range",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = schedule.invertWindow,
                    onCheckedChange = { invert ->
                        viewModel.updateSchedule(schedule.copy(invertWindow = invert))
                    },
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

        // Master enable toggle. Lets the user pause Thamja without losing config.
        ThamjaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Schedule active",
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Turn off to disable blocks without removing apps.",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateSchedule(schedule.copy(enabled = enabled))
                    },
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

        // Bedtime test mode toggle — force bedtime active for testing
        ThamjaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Bedtime test mode",
                        color = ThamjaTokens.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Force Bedtime Mode active now for testing",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = bedtimeTestMode,
                    onCheckedChange = { enabled ->
                        viewModel.setBedtimeTestMode(enabled)
                    },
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

        // Reminder cooldown duration — preset chips
        ThamjaCard {
            Column {
                Text(
                    text = "Reminder cooldown",
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Thamja will gently remind you again after this duration.",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(5, 10, 15, 30).forEach { minutes ->
                        PresetChip(
                            label = "${minutes}m",
                            detail = "",
                            selected = bedtimeModeSettings.cooldownMinutes == minutes,
                            onClick = {
                                viewModel.saveBedtimeModeSettings(
                                    bedtimeModeSettings.copy(cooldownMinutes = minutes)
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeColumn(
    label: String,
    time: LocalTime,
    formatter: DateTimeFormatter,
    modifier: Modifier = Modifier,
    onTimeChange: (LocalTime) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onTimeChange(LocalTime.of(hour, minute)) },
                    time.hour,
                    time.minute,
                    false,
                ).show()
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label.uppercase(),
            color = ThamjaTokens.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = time.format(formatter),
            color = ThamjaTokens.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
        )
    }
}

@Composable
private fun ScheduleSummaryRow(schedule: Schedule) {
    val hours = schedule.durationMinutes / 60
    val mins = schedule.durationMinutes % 60
    val durationText = when {
        hours == 0 -> "${mins}m focus window"
        mins == 0 -> "${hours}h focus window"
        else -> "${hours}h ${mins}m focus window"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ThamjaTokens.IndigoPrimary),
        )
        Text(
            text = durationText,
            color = ThamjaTokens.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        if (schedule.startMinute >= schedule.endMinute) {
            Text(
                text = "• Overnight",
                color = ThamjaTokens.TextTertiary,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) ThamjaTokens.IndigoSoft else ThamjaTokens.Surface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            color = ThamjaTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = detail,
            color = if (selected) ThamjaTokens.TextPrimary.copy(alpha = 0.85f) else ThamjaTokens.TextSecondary,
            fontSize = 12.sp,
        )
    }
}

private fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute
