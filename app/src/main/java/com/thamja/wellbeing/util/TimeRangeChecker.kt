package com.thamja.wellbeing.util

import java.time.LocalTime

/**
 * Pure helpers for "is now inside this daily window?".
 *
 * The interesting case is overnight windows (e.g. 22:00 → 08:00) where the
 * end is "earlier" than the start in clock terms. We treat the window as a
 * half-open interval [start, end):
 *   - same-day:  start <= now < end
 *   - overnight: now >= start || now < end
 *
 * end == start is treated as "always" (24h window) — a sensible default if
 * the user accidentally sets equal times.
 */
object TimeRangeChecker {

    fun isWithin(now: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        if (start == end) return true
        return if (start.isBefore(end)) {
            !now.isBefore(start) && now.isBefore(end)
        } else {
            // Overnight wrap.
            !now.isBefore(start) || now.isBefore(end)
        }
    }

    /** Minutes until the window opens (0 if already open). */
    fun minutesUntilOpen(now: LocalTime, start: LocalTime, end: LocalTime): Int {
        if (isWithin(now, start, end)) return 0
        val nowMin = now.hour * 60 + now.minute
        val startMin = start.hour * 60 + start.minute
        val diff = startMin - nowMin
        return if (diff > 0) diff else diff + 1440
    }
}
