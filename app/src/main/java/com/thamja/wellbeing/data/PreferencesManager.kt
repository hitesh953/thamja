package com.thamja.wellbeing.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thamja.wellbeing.data.model.BedtimeModeSettings
import com.thamja.wellbeing.data.model.DeepWorkSettings
import com.thamja.wellbeing.data.model.MediaType
import com.thamja.wellbeing.data.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Thin wrapper over Preferences DataStore. Owns the storage schema and exposes
 * typed Flows. The repository ([BlockingRepository]) sits on top and adds the
 * in-memory cache the AccessibilityService needs for synchronous lookups.
 */
class PreferencesManager(context: Context) {

    // DataStore lives at the application level — extension on Context to ensure
    // a single instance per process.
    private val dataStore = context.applicationContext.thamjaDataStore

    val blockedPackagesFlow: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[KEY_BLOCKED_PACKAGES] ?: emptySet()
    }

    val scheduleFlow: Flow<Schedule> = dataStore.data.map { prefs ->
        Schedule(
            startMinute = prefs[KEY_SCHEDULE_START] ?: (22 * 60),
            endMinute = prefs[KEY_SCHEDULE_END] ?: (8 * 60),
            enabled = prefs[KEY_SCHEDULE_ENABLED] ?: true,
            invertWindow = prefs[KEY_SCHEDULE_INVERT] ?: false,
        )
    }

    /** Today's accumulated block count (resets when [resetTodayCounter] is called). */
    val todayBlockCountFlow: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_TODAY_BLOCK_COUNT] ?: 0
    }

    val todayDateKeyFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_TODAY_DATE_KEY] ?: ""
    }

    // ---- Bedtime Mode ----

    val bedtimeModeSettingsFlow: Flow<BedtimeModeSettings> = dataStore.data.map { prefs ->
        BedtimeModeSettings(
            enabled = prefs[KEY_BM_ENABLED] ?: false,
            startMinute = prefs[KEY_BM_START_MINUTE] ?: (22 * 60),
            endMinute = prefs[KEY_BM_END_MINUTE] ?: (8 * 60),
            cooldownMinutes = prefs[KEY_BM_COOLDOWN_MINUTES] ?: 10,
        )
    }

    val bedtimeStreakFlow: Flow<Pair<Int, String>> = dataStore.data.map { prefs ->
        Pair(
            prefs[KEY_BM_STREAK] ?: 0,
            prefs[KEY_BM_LAST_DATE] ?: ""
        )
    }

    suspend fun saveBedtimeModeSettings(settings: BedtimeModeSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_BM_ENABLED] = settings.enabled
            prefs[KEY_BM_START_MINUTE] = settings.startMinute
            prefs[KEY_BM_END_MINUTE] = settings.endMinute
            prefs[KEY_BM_COOLDOWN_MINUTES] = settings.cooldownMinutes
        }
    }

    suspend fun recordBedtimePass(today: String) {
        dataStore.edit { prefs ->
            prefs[KEY_BM_SESSION_DATE] = today
            prefs[KEY_BM_SESSION_PASS] = (prefs[KEY_BM_SESSION_PASS] ?: 0) + 1
        }
    }

    suspend fun evaluateBedtimeSuccess(today: String) {
        dataStore.edit { prefs ->
            val sessionDate = prefs[KEY_BM_SESSION_DATE] ?: return@edit
            val yesterday = java.time.LocalDate.now().minusDays(1).toString()

            // Only evaluate the session if it's from yesterday
            if (sessionDate == yesterday) {
                val passCount = prefs[KEY_BM_SESSION_PASS] ?: 0
                val currentStreak = prefs[KEY_BM_STREAK] ?: 0

                if (passCount <= 1) {
                    // Success — increment streak
                    prefs[KEY_BM_STREAK] = currentStreak + 1
                    prefs[KEY_BM_LAST_DATE] = yesterday
                } else {
                    // Too many passes — reset streak
                    prefs[KEY_BM_STREAK] = 0
                }
            }

            // Reset session counter for the new day
            prefs[KEY_BM_SESSION_DATE] = today
            prefs[KEY_BM_SESSION_PASS] = 0
        }
    }

    val bedtimeTestModeFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BM_TEST_MODE] ?: false
    }

    suspend fun setBedtimeTestMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_BM_TEST_MODE] = enabled }
    }

    suspend fun setBlocked(packageName: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_BLOCKED_PACKAGES] ?: emptySet()
            prefs[KEY_BLOCKED_PACKAGES] =
                if (enabled) current + packageName else current - packageName
        }
    }

    suspend fun replaceBlocked(packageNames: Set<String>) {
        dataStore.edit { prefs -> prefs[KEY_BLOCKED_PACKAGES] = packageNames }
    }

    suspend fun setSchedule(schedule: Schedule) {
        dataStore.edit { prefs ->
            prefs[KEY_SCHEDULE_START] = schedule.startMinute
            prefs[KEY_SCHEDULE_END] = schedule.endMinute
            prefs[KEY_SCHEDULE_ENABLED] = schedule.enabled
            prefs[KEY_SCHEDULE_INVERT] = schedule.invertWindow
        }
    }

    suspend fun incrementTodayBlockCount(dateKey: String) {
        dataStore.edit { prefs ->
            val storedKey = prefs[KEY_TODAY_DATE_KEY]
            if (storedKey != dateKey) {
                // New day — reset counter.
                prefs[KEY_TODAY_DATE_KEY] = dateKey
                prefs[KEY_TODAY_BLOCK_COUNT] = 1
            } else {
                prefs[KEY_TODAY_BLOCK_COUNT] = (prefs[KEY_TODAY_BLOCK_COUNT] ?: 0) + 1
            }
        }
    }

    suspend fun resetTodayCounter(dateKey: String) {
        dataStore.edit { prefs ->
            prefs[KEY_TODAY_DATE_KEY] = dateKey
            prefs[KEY_TODAY_BLOCK_COUNT] = 0
        }
    }

    // ---- Deep Work Mode ----

    val deepWorkSettingsFlow: Flow<DeepWorkSettings> = dataStore.data.map { prefs ->
        DeepWorkSettings(
            enabled = prefs[KEY_DW_ENABLED] ?: false,
            mediaUri = prefs[KEY_DW_MEDIA_URI],
            mediaType = prefs[KEY_DW_MEDIA_TYPE]
                ?.let { runCatching { MediaType.valueOf(it) }.getOrNull() }
                ?: MediaType.IMAGE,
            overlayDurationSeconds = prefs[KEY_DW_OVERLAY_DURATION] ?: 300,
            breakIntervalMinutes = prefs[KEY_DW_BREAK_INTERVAL] ?: 30,
            reminderText = prefs[KEY_DW_REMINDER_TEXT] ?: "Take a short break · Drink some water",
        )
    }

    val deepWorkPackagesFlow: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[KEY_DW_PACKAGES] ?: emptySet()
    }

    suspend fun saveDeepWorkSettings(settings: DeepWorkSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_DW_ENABLED] = settings.enabled
            if (settings.mediaUri != null) prefs[KEY_DW_MEDIA_URI] = settings.mediaUri
            else prefs.remove(KEY_DW_MEDIA_URI)
            prefs[KEY_DW_MEDIA_TYPE] = settings.mediaType.name
            prefs[KEY_DW_OVERLAY_DURATION] = settings.overlayDurationSeconds
            prefs[KEY_DW_BREAK_INTERVAL] = settings.breakIntervalMinutes
            prefs[KEY_DW_REMINDER_TEXT] = settings.reminderText
        }
    }

    suspend fun setDeepWorkPackage(packageName: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_DW_PACKAGES] ?: emptySet()
            prefs[KEY_DW_PACKAGES] = if (enabled) current + packageName else current - packageName
        }
    }

    private companion object {
        val KEY_BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val KEY_SCHEDULE_START = intPreferencesKey("schedule_start_minute")
        val KEY_SCHEDULE_END = intPreferencesKey("schedule_end_minute")
        val KEY_SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val KEY_SCHEDULE_INVERT = booleanPreferencesKey("schedule_invert_window")
        val KEY_TODAY_DATE_KEY = stringPreferencesKey("today_date_key")
        val KEY_TODAY_BLOCK_COUNT = intPreferencesKey("today_block_count")

        // Bedtime Mode keys
        val KEY_BM_ENABLED = booleanPreferencesKey("bm_enabled")
        val KEY_BM_START_MINUTE = intPreferencesKey("bm_start_minute")
        val KEY_BM_END_MINUTE = intPreferencesKey("bm_end_minute")
        val KEY_BM_COOLDOWN_MINUTES = intPreferencesKey("bm_cooldown_minutes")
        val KEY_BM_STREAK = intPreferencesKey("bm_streak_days")
        val KEY_BM_LAST_DATE = stringPreferencesKey("bm_last_success_date")
        val KEY_BM_SESSION_DATE = stringPreferencesKey("bm_session_date")
        val KEY_BM_SESSION_PASS = intPreferencesKey("bm_session_pass_count")
        val KEY_BM_TEST_MODE = booleanPreferencesKey("bm_test_mode")

        // Deep Work keys
        val KEY_DW_ENABLED = booleanPreferencesKey("dw_enabled")
        val KEY_DW_PACKAGES = stringSetPreferencesKey("dw_packages")
        val KEY_DW_MEDIA_URI = stringPreferencesKey("dw_media_uri")
        val KEY_DW_MEDIA_TYPE = stringPreferencesKey("dw_media_type")
        val KEY_DW_OVERLAY_DURATION = intPreferencesKey("dw_overlay_duration_sec")
        val KEY_DW_BREAK_INTERVAL = intPreferencesKey("dw_break_interval_min")
        val KEY_DW_REMINDER_TEXT = stringPreferencesKey("dw_reminder_text")
    }
}

// File-level extension keeps the DataStore instance app-wide unique.
private val Context.thamjaDataStore: androidx.datastore.core.DataStore<Preferences>
        by preferencesDataStore(name = "thamja_prefs")
