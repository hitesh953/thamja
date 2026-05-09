package com.thamja.wellbeing.data.model

import androidx.compose.runtime.Composable
import com.thamja.wellbeing.util.TimeRangeChecker
import java.time.LocalTime

/**
 * Settings for Bedtime Mode — a separate overlay experience with progressive friction
 * that activates during a configured night window for the existing blocked-apps list.
 */
data class BedtimeModeSettings(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,  // 10 PM (1320 minutes-of-day)
    val endMinute: Int = 8 * 60,     // 8 AM (480 minutes-of-day)
    val cooldownMinutes: Int = 10,   // Cooldown duration after "Continue Anyway" (5/10/15/30/custom)
) {
    /**
     * Computed properties for convenient time-based logic.
     */
    val startTime: LocalTime
        get() = LocalTime.of(startMinute / 60, startMinute % 60)

    val endTime: LocalTime
        get() = LocalTime.of(endMinute / 60, endMinute % 60)

    /**
     * Total duration of the bedtime window in minutes.
     * Handles overnight windows (e.g., 22:00 → 08:00 = 10 hours).
     */
    val durationMinutes: Int
        get() = if (endMinute > startMinute) {
            endMinute - startMinute
        } else {
            (1440 - startMinute) + endMinute
        }

    /**
     * Check if a given time falls within the bedtime window.
     */
    fun isActive(now: LocalTime = LocalTime.now()): Boolean =
        enabled && TimeRangeChecker.isWithin(now, startTime, endTime)

    /**
     * Factory for creating settings from LocalTime objects.
     */
    companion object {
        fun fromTimes(
            start: LocalTime,
            end: LocalTime,
            enabled: Boolean = false,
        ): BedtimeModeSettings = BedtimeModeSettings(
            enabled = enabled,
            startMinute = start.hour * 60 + start.minute,
            endMinute = end.hour * 60 + end.minute,
        )
    }
}
