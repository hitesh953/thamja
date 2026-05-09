package com.thamja.wellbeing.data.model

import java.time.LocalTime

/**
 * A daily focus window, e.g. 22:00 → 08:00.
 *
 * Stored as minute-of-day (0..1439) for compactness in DataStore. Both
 * [startMinute] and [endMinute] are inclusive of the start, exclusive of the end.
 *
 * If [startMinute] >= [endMinute] the window is overnight, e.g. 22:00 → 08:00.
 * Time-range checks must handle that case explicitly — see [TimeRangeChecker].
 */
data class Schedule(
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean = true,
    /**
     * When true, Thamja blocks apps OUTSIDE the window instead of inside.
     * e.g. set 9–5, flip this, and apps are blocked evenings/nights instead.
     */
    val invertWindow: Boolean = false,
) {
    val startTime: LocalTime get() = LocalTime.of(startMinute / 60, startMinute % 60)
    val endTime: LocalTime get() = LocalTime.of(endMinute / 60, endMinute % 60)

    /** Total minutes in the window, accounting for overnight wrap. */
    val durationMinutes: Int
        get() = if (endMinute > startMinute) endMinute - startMinute
        else (1440 - startMinute) + endMinute

    companion object {
        /** Sensible default: 10 PM → 8 AM. */
        fun default(): Schedule = Schedule(startMinute = 22 * 60, endMinute = 8 * 60)

        fun fromTimes(
            start: LocalTime,
            end: LocalTime,
            enabled: Boolean = true,
            invertWindow: Boolean = false,
        ): Schedule = Schedule(
            startMinute = start.hour * 60 + start.minute,
            endMinute = end.hour * 60 + end.minute,
            enabled = enabled,
            invertWindow = invertWindow,
        )
    }
}
