package com.thamja.wellbeing.data

import android.util.Log
import com.thamja.wellbeing.data.model.BedtimeModeSettings
import com.thamja.wellbeing.data.model.DeepWorkSettings
import com.thamja.wellbeing.data.model.Schedule
import com.thamja.wellbeing.util.TimeRangeChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Single source of truth for the "is X blocked right now?" question.
 *
 * Why a separate cache layer on top of DataStore: the AccessibilityService
 * receives events on a binder thread and must answer "block or not?" within a
 * few milliseconds — too tight to suspend on a Flow. We mirror DataStore into
 * StateFlows and expose a synchronous [shouldBlock] check.
 *
 * Construct exactly once (in [com.thamja.wellbeing.ThamjaApplication]).
 */
class BlockingRepository(
    private val preferences: PreferencesManager,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val _blockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val blockedPackages: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    private val _schedule = MutableStateFlow(Schedule.default())
    val schedule: StateFlow<Schedule> = _schedule.asStateFlow()

    private val _todayBlockCount = MutableStateFlow(0)
    val todayBlockCount: StateFlow<Int> = _todayBlockCount.asStateFlow()

    private val _deepWorkSettings = MutableStateFlow(DeepWorkSettings())
    val deepWorkSettings: StateFlow<DeepWorkSettings> = _deepWorkSettings.asStateFlow()

    private val _deepWorkPackages = MutableStateFlow<Set<String>>(emptySet())
    val deepWorkPackages: StateFlow<Set<String>> = _deepWorkPackages.asStateFlow()

    private val _bedtimeModeSettings = MutableStateFlow(BedtimeModeSettings())
    val bedtimeModeSettings: StateFlow<BedtimeModeSettings> = _bedtimeModeSettings.asStateFlow()

    private val _bedtimeStreakDays = MutableStateFlow(0)
    val bedtimeStreakDays: StateFlow<Int> = _bedtimeStreakDays.asStateFlow()

    private val _bedtimeTestMode = MutableStateFlow(false)
    val bedtimeTestMode: StateFlow<Boolean> = _bedtimeTestMode.asStateFlow()

    // Event stream: emitted when user taps "Continue Anyway" during bedtime
    private val _continueAnywayEvent = MutableSharedFlow<Pair<String, Long>>(extraBufferCapacity = 1)
    val continueAnywayEvent: SharedFlow<Pair<String, Long>> = _continueAnywayEvent.asSharedFlow()

    // In-memory friction tracking: count of bedtime opens during current session
    @Volatile private var bedtimeOpenCount = 0
    @Volatile private var bedtimeOpenCountDate = ""

    init {
        // Mirror DataStore into hot state flows so we can answer sync checks.
        scope.launch {
            preferences.blockedPackagesFlow.collect { _blockedPackages.value = it }
        }
        scope.launch {
            preferences.scheduleFlow.collect { _schedule.value = it }
        }
        scope.launch {
            preferences.todayBlockCountFlow.collect { _todayBlockCount.value = it }
        }
        scope.launch {
            preferences.deepWorkSettingsFlow.collect { _deepWorkSettings.value = it }
        }
        scope.launch {
            preferences.deepWorkPackagesFlow.collect { _deepWorkPackages.value = it }
        }
        scope.launch {
            preferences.bedtimeModeSettingsFlow.collect { _bedtimeModeSettings.value = it }
        }
        scope.launch {
            preferences.bedtimeStreakFlow.collect { (streak, _) -> _bedtimeStreakDays.value = streak }
        }
        scope.launch {
            preferences.bedtimeTestModeFlow.collect { _bedtimeTestMode.value = it }
        }
    }

    /**
     * Synchronous gate used by the AccessibilityService.
     * Returns true iff the package is on the blocked list AND we're inside the
     * focus window AND the user hasn't temporarily snoozed it.
     */
    fun shouldBlock(packageName: String, now: LocalTime = LocalTime.now(clock)): Boolean {
        val schedule = _schedule.value
        if (!schedule.enabled) return false
        if (packageName !in _blockedPackages.value) return false
        val insideWindow = TimeRangeChecker.isWithin(now, schedule.startTime, schedule.endTime)
        val activeNow = if (schedule.invertWindow) !insideWindow else insideWindow
        if (!activeNow) return false
        if (isSnoozed(packageName, System.currentTimeMillis())) return false
        return true
    }

    fun isOnBlockList(packageName: String): Boolean =
        packageName in _blockedPackages.value

    suspend fun setBlocked(packageName: String, enabled: Boolean) {
        preferences.setBlocked(packageName, enabled)
    }

    suspend fun updateSchedule(schedule: Schedule) {
        preferences.setSchedule(schedule)
    }

    suspend fun recordBlockEvent() {
        val today = LocalDate.now(clock).toString() // yyyy-MM-dd
        preferences.incrementTodayBlockCount(today)
    }

    // ---- Snooze ("Continue Anyway") ----

    private val snoozeMillisByPackage = mutableMapOf<String, Long>()

    /** How long "Continue Anyway" buys the user before the overlay can re-trigger. */
    private val snoozeWindowMillis = 5 * 60 * 1000L // 5 minutes

    /**
     * Called when the user taps "Continue Anyway". We don't toggle blocking off —
     * we suppress the overlay for a configured duration so the user can finish
     * what they were doing without the overlay re-firing on every screen change.
     */
    @Synchronized
    fun snooze(packageName: String, durationMillis: Long = snoozeWindowMillis, nowMillis: Long = System.currentTimeMillis()) {
        snoozeMillisByPackage[packageName] = nowMillis + durationMillis
    }

    @Synchronized
    private fun isSnoozed(packageName: String, nowMillis: Long): Boolean {
        val expiresAt = snoozeMillisByPackage[packageName] ?: return false
        if (nowMillis >= expiresAt) {
            snoozeMillisByPackage.remove(packageName)
            return false
        }
        return true
    }

    /**
     * Public check: is this package currently in a snooze/cooldown window?
     * Used by AccessibilityService to suppress overlays during cooldown periods.
     */
    fun isSnoozeActive(packageName: String): Boolean =
        isSnoozed(packageName, System.currentTimeMillis())

    // ---- Deep Work ----

    /** Synchronous gate used by the AccessibilityService. */
    fun isDeepWorkApp(packageName: String): Boolean =
        _deepWorkSettings.value.enabled && packageName in _deepWorkPackages.value

    suspend fun saveDeepWorkSettings(settings: DeepWorkSettings) {
        preferences.saveDeepWorkSettings(settings)
    }

    suspend fun setDeepWorkPackage(packageName: String, enabled: Boolean) {
        preferences.setDeepWorkPackage(packageName, enabled)
    }

    // ---- Bedtime Mode ----

    /** Synchronous gate — true if bedtime mode is currently active. */
    fun isBedtimeActive(now: LocalTime = LocalTime.now(clock)): Boolean {
        val settings = _bedtimeModeSettings.value
        val testMode = _bedtimeTestMode.value
        // In test mode, bedtime is always considered active if bedtime is enabled
        if (testMode && settings.enabled) return true
        return settings.enabled && TimeRangeChecker.isWithin(now, settings.startTime, settings.endTime)
    }

    /**
     * Get friction delay in seconds based on how many times the user has
     * opened bedtime-blocked apps during this session.
     * 1st open: 3s, 2nd: 10s, 3rd+: 30s
     */
    fun getBedtimeFrictionSeconds(): Int = when (bedtimeOpenCount) {
        0 -> 3
        1 -> 10
        else -> 30
    }

    /**
     * Increment bedtime open count, resetting if we've entered a new day.
     */
    fun recordBedtimeOpen(today: String) {
        if (bedtimeOpenCountDate != today) {
            // New day — reset counter
            bedtimeOpenCountDate = today
            bedtimeOpenCount = 1
        } else {
            bedtimeOpenCount += 1
        }
    }

    suspend fun saveBedtimeModeSettings(settings: BedtimeModeSettings) {
        preferences.saveBedtimeModeSettings(settings)
    }

    suspend fun recordBedtimePass(today: String) {
        preferences.recordBedtimePass(today)
    }

    suspend fun evaluateBedtimeSuccess(today: String) {
        preferences.evaluateBedtimeSuccess(today)
    }

    suspend fun setBedtimeTestMode(enabled: Boolean) {
        preferences.setBedtimeTestMode(enabled)
    }

    /**
     * Called when user taps "Continue Anyway" in bedtime mode overlay.
     * Snoozes the package for the configured cooldown duration, emits event
     * so AccessibilityService can start a reminder timer, and records the pass
     * for streak evaluation.
     */
    fun onBedtimeContinue(packageName: String) {
        val cooldownMs = _bedtimeModeSettings.value.cooldownMinutes * 60_000L
        Log.d(TAG, "onBedtimeContinue: pkg=$packageName, cooldownMs=$cooldownMs")
        snooze(packageName, cooldownMs)
        val emitted = _continueAnywayEvent.tryEmit(packageName to cooldownMs)
        Log.d(TAG, "continueAnywayEvent emitted: $emitted")
        scope.launch { recordBedtimePass(LocalDate.now().toString()) }
    }

    companion object {
        private const val TAG = "BlockingRepository"
    }
}
