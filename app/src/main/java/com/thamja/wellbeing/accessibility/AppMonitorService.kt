package com.thamja.wellbeing.accessibility

import android.accessibilityservice.AccessibilityService
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.thamja.wellbeing.ThamjaApplication
import com.thamja.wellbeing.data.BlockingRepository
import com.thamja.wellbeing.overlay.OverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Watches which app is in the foreground.
 *
 * Block mode: fires [OverlayService.ACTION_SHOW_BLOCK] for apps on the block
 * list that are inside the focus window.
 *
 * Deep Work mode: fires [OverlayService.ACTION_SHOW_DEEP_WORK] when the user
 * opens a nominated focus app, then arms a break-reminder timer. After the
 * overlay auto-dismisses (overlayDurationSeconds), [currentDeepWorkPkg] is
 * cleared so the overlay re-fires if the user leaves and re-opens the app.
 */
class AppMonitorService : AccessibilityService() {

    private val repository: BlockingRepository
        get() = (application as ThamjaApplication).repository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var lastHandledPackage: String? = null
    @Volatile private var lastHandledAt: Long = 0L

    @Volatile private var currentDeepWorkPkg: String? = null

    private var breakTimerJob: Job? = null
    // Clears currentDeepWorkPkg once the focus overlay has auto-dismissed so
    // the overlay can re-fire on the next app entry.
    private var clearAfterOverlayJob: Job? = null

    // Bedtime mode cooldown reminder timer — fires after user taps "Continue Anyway"
    private var cooldownJob: Job? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val pkg = event.packageName?.toString() ?: return

        if (pkg == packageName) return
        if (pkg in IGNORED_PACKAGES) return
        if (pkg.startsWith("com.android.systemui")) return

        val now = System.currentTimeMillis()
        if (pkg == lastHandledPackage && now - lastHandledAt < DEBOUNCE_MILLIS) return
        lastHandledPackage = pkg
        lastHandledAt = now

        Log.d(TAG, "Foreground app: $pkg")
        if (handleBedtime(pkg)) return
        handleDeepWork(pkg)
        handleBlock(pkg)
    }

    // ---- Bedtime Mode ----

    private fun handleBedtime(pkg: String): Boolean {
        val settings = repository.bedtimeModeSettings.value
        if (!settings.enabled) return false

        if (!repository.isBedtimeActive()) {
            // Window just ended — evaluate last night's success lazily and cancel any pending cooldown
            scope.launch { repository.evaluateBedtimeSuccess(LocalDate.now().toString()) }
            cancelCooldownReminder()
            return false
        }

        if (pkg !in repository.blockedPackages.value) return false

        // Check if package is in active snooze/cooldown window (from "Continue Anyway")
        if (repository.isSnoozeActive(pkg)) return true  // suppress overlay, don't fall through to block mode

        val today = LocalDate.now().toString()
        repository.recordBedtimeOpen(today)
        val friction = repository.getBedtimeFrictionSeconds()

        Log.d(TAG, "Bedtime mode blocking $pkg with ${friction}s friction")

        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_SHOW_BEDTIME
            putExtra(OverlayService.EXTRA_PACKAGE_NAME, pkg)
            putExtra(OverlayService.EXTRA_FRICTION_SECONDS, friction)
        }
        runCatching { startForegroundService(intent) }
            .onFailure { Log.w(TAG, "Could not start bedtime overlay", it) }

        return true
    }

    // ---- Deep Work ----

    private fun handleDeepWork(pkg: String) {
        val isDeepWork = repository.isDeepWorkApp(pkg)

        if (isDeepWork && pkg != currentDeepWorkPkg) {
            currentDeepWorkPkg = pkg
            Log.d(TAG, "Deep work app foreground: $pkg — firing overlay")
            startDeepWorkOverlay(pkg)
            startBreakTimer()
        } else if (!isDeepWork && currentDeepWorkPkg != null) {
            Log.d(TAG, "Left deep work app — cancelling break timer")
            currentDeepWorkPkg = null
            clearAfterOverlayJob?.cancel()
            cancelBreakTimer()
        }
    }

    private fun startDeepWorkOverlay(pkg: String) {
        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_SHOW_DEEP_WORK
            putExtra(OverlayService.EXTRA_PACKAGE_NAME, pkg)
        }
        runCatching { startForegroundService(intent) }
            .onFailure { Log.w(TAG, "Could not start deep-work overlay", it) }

        // After the overlay auto-dismisses, allow it to re-fire on the next
        // app entry without requiring the user to fully leave first.
        val durationMs = repository.deepWorkSettings.value.overlayDurationSeconds * 1_000L
        clearAfterOverlayJob?.cancel()
        clearAfterOverlayJob = scope.launch {
            delay(durationMs + 2_000L)
            if (currentDeepWorkPkg == pkg) {
                Log.d(TAG, "Focus overlay expired — resetting deep work tracker for $pkg")
                currentDeepWorkPkg = null
            }
        }
    }

    private fun startBreakTimer() {
        cancelBreakTimer()
        val intervalMs = repository.deepWorkSettings.value.breakIntervalMinutes * 60_000L
        breakTimerJob = scope.launch {
            while (true) {
                delay(intervalMs)
                if (currentDeepWorkPkg != null) {
                    Log.d(TAG, "Break interval elapsed — showing reminder")
                    showBreakReminder()
                }
            }
        }
    }

    private fun cancelBreakTimer() {
        breakTimerJob?.cancel()
        breakTimerJob = null
    }

    private fun showBreakReminder() {
        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_SHOW_BREAK_REMINDER
        }
        runCatching { startForegroundService(intent) }
            .onFailure { Log.w(TAG, "Could not start break reminder", it) }
    }

    // ---- Block mode ----

    private fun handleBlock(pkg: String) {
        if (!repository.shouldBlock(pkg)) {
            Log.d(TAG, "shouldBlock=false for $pkg")
            return
        }
        Log.d(TAG, "Blocking foreground app: $pkg")
        scope.launch { repository.recordBlockEvent() }

        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_SHOW_BLOCK
            putExtra(OverlayService.EXTRA_PACKAGE_NAME, pkg)
        }
        runCatching { startForegroundService(intent) }
            .onFailure { Log.w(TAG, "Could not start OverlayService", it) }
    }

    // ---- Bedtime Cooldown Reminder ----

    private fun startCooldownReminder(pkg: String, cooldownMs: Long) {
        Log.i(TAG, "Starting cooldown reminder for $pkg after ${cooldownMs}ms (${cooldownMs / 60_000}m)")
        cooldownJob?.cancel()
        cooldownJob = scope.launch {
            Log.d(TAG, "Cooldown timer started for $pkg")
            delay(cooldownMs)
            Log.d(TAG, "Cooldown timer expired for $pkg, checking if reminder should show...")

            val isBedtimeActive = repository.isBedtimeActive()
            Log.d(TAG, "isBedtimeActive: $isBedtimeActive")

            if (!isBedtimeActive) {
                Log.d(TAG, "Bedtime window has ended — not showing reminder")
                return@launch
            }

            // Use UsageStatsManager if available, otherwise trust lastHandledPackage
            val currentForegroundPkg = getCurrentForegroundPackage()
            val checkMethod = if (currentForegroundPkg != null) "UsageStatsManager" else "lastHandledPackage fallback"
            val finalPkg = currentForegroundPkg ?: lastHandledPackage

            Log.d(TAG, "Foreground check via $checkMethod: $finalPkg (expected: $pkg)")

            if (finalPkg == pkg) {
                Log.i(TAG, "✓ Cooldown expired — showing reminder overlay for $pkg")
                repository.recordBedtimeOpen(LocalDate.now().toString())
                val friction = repository.getBedtimeFrictionSeconds()
                val intent = Intent(this@AppMonitorService, OverlayService::class.java).apply {
                    action = OverlayService.ACTION_SHOW_BEDTIME
                    putExtra(OverlayService.EXTRA_PACKAGE_NAME, pkg)
                    putExtra(OverlayService.EXTRA_FRICTION_SECONDS, friction)
                    putExtra(OverlayService.EXTRA_IS_REMINDER, true)
                }
                runCatching { startForegroundService(intent) }
                    .onFailure { Log.w(TAG, "Failed to start bedtime reminder overlay", it) }
            } else {
                Log.d(TAG, "✗ Cooldown expired but app changed from $pkg to $finalPkg — not showing reminder")
            }
        }
    }

    /**
     * Query the current foreground package using UsageStatsManager.
     * Requires PACKAGE_USAGE_STATS permission to be enabled manually in Settings.
     * Returns null if permission not granted or error occurs.
     */
    private fun getCurrentForegroundPackage(): String? {
        return try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            if (usageStatsManager == null) {
                Log.d(TAG, "UsageStatsManager unavailable (permission not enabled in Settings)")
                return null
            }

            val currentTime = System.currentTimeMillis()
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                currentTime - 1000,  // Last 1 second
                currentTime
            )

            if (stats.isEmpty()) {
                Log.d(TAG, "No usage stats returned (Usage access may not be enabled)")
                return null
            }

            // Get the app with the most recent usage
            val foregroundApp = stats.maxByOrNull { it.lastTimeUsed }
            foregroundApp?.packageName.also {
                Log.d(TAG, "UsageStatsManager returned foreground app: $it")
            }
        } catch (e: SecurityException) {
            Log.d(TAG, "SecurityException — Usage access permission not enabled in Settings → ${e.message}")
            null
        } catch (e: Exception) {
            Log.w(TAG, "Error querying foreground package: ${e.message}")
            null
        }
    }

    private fun cancelCooldownReminder() {
        cooldownJob?.cancel()
        cooldownJob = null
    }

    // ---- Lifecycle ----

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "AppMonitorService connected")

        // Subscribe to "Continue Anyway" events and start cooldown reminders
        scope.launch {
            Log.d(TAG, "Setting up continueAnywayEvent subscription")
            repository.continueAnywayEvent.collect { (pkg, cooldownMs) ->
                Log.d(TAG, "Received continueAnywayEvent: pkg=$pkg, cooldownMs=$cooldownMs")
                startCooldownReminder(pkg, cooldownMs)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clearAfterOverlayJob?.cancel()
        cancelBreakTimer()
        cancelCooldownReminder()
        scope.cancel()
    }

    private companion object {
        const val TAG = "AppMonitorService"
        const val DEBOUNCE_MILLIS = 800L

        val IGNORED_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.inputmethod.latin",
            "com.android.launcher",
            "com.android.launcher3",
        )
    }
}
