package com.thamja.wellbeing.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.thamja.wellbeing.R
import com.thamja.wellbeing.ThamjaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Foreground service that owns all overlay windows.
 *
 * Modes
 *   ACTION_SHOW_BLOCK         – existing countdown block screen
 *   ACTION_SHOW_BEDTIME       – calm bedtime mode overlay with progressive friction
 *   ACTION_SHOW_DEEP_WORK     – full-screen media focus ritual
 *   ACTION_SHOW_BREAK_REMINDER– brief break nudge after 30-min deep-work session
 *   ACTION_DISMISS            – tear down any visible overlay
 *
 * All three modes reuse the same WindowManager window — only the Compose content
 * differs. Only one overlay is shown at a time.
 */
class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val repository get() = (application as ThamjaApplication).repository

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ensureNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val isReminder = intent?.getBooleanExtra(EXTRA_IS_REMINDER, false) ?: false
        startInForeground(intent?.action, isReminder)

        when (intent?.action) {
            ACTION_SHOW_BLOCK -> {
                val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
                showOverlay(pkg, Mode.BLOCK)
            }
            ACTION_SHOW_BEDTIME -> {
                val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
                val friction = intent.getIntExtra(EXTRA_FRICTION_SECONDS, 3)
                val isReminder = intent.getBooleanExtra(EXTRA_IS_REMINDER, false)
                showOverlay(pkg, Mode.BEDTIME, friction, isReminder)
            }
            ACTION_SHOW_DEEP_WORK -> {
                val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
                showOverlay(pkg, Mode.DEEP_WORK)
            }
            ACTION_SHOW_BREAK_REMINDER -> showOverlay("", Mode.BREAK_REMINDER)
            ACTION_DISMISS -> {
                hideOverlay()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    // ---- Overlay window ----

    private enum class Mode { BLOCK, BEDTIME, DEEP_WORK, BREAK_REMINDER }

    private fun showOverlay(packageName: String, mode: Mode, frictionSeconds: Int = 3, isReminder: Boolean = false) {
        if (overlayView != null) return   // already showing

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission revoked; aborting")
            stopSelf()
            return
        }

        val owner = OverlayLifecycleOwner().apply {
            onCreate()
            onStart()
            onResume()
        }
        lifecycleOwner = owner

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                when (mode) {
                    Mode.BLOCK -> {
                        OverlayContent(
                            blockedPackageName = packageName,
                            onContinueAnyway = { onContinueAnyway(packageName) },
                            onCloseApp = { onCloseApp() },
                        )
                    }
                    Mode.BEDTIME -> {
                        BedtimeModeContent(
                            frictionSeconds = frictionSeconds,
                            packageName = packageName,
                            onGoBack = { onCloseApp() },
                            onContinueAnyway = { onBedtimeContinue(packageName) },
                            isReminder = isReminder,
                        )
                    }
                    Mode.DEEP_WORK -> {
                        val settings = repository.deepWorkSettings.value
                        val appLabel = resolveLabel(packageName)
                        DeepWorkOverlayContent(
                            settings = settings,
                            packageLabel = appLabel,
                            onDismiss = { hideOverlayAndStop() },
                        )
                    }
                    Mode.BREAK_REMINDER -> {
                        val reminderText = repository.deepWorkSettings.value.reminderText
                        BreakReminderContent(
                            reminderText = reminderText,
                            onDismiss = { hideOverlayAndStop() },
                        )
                    }
                }
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        try {
            windowManager.addView(composeView, params)
            overlayView = composeView
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to add overlay view", t)
            owner.onDestroy()
            lifecycleOwner = null
            stopSelf()
        }
    }

    private fun hideOverlay() {
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun hideOverlayAndStop() {
        hideOverlay()
        stopSelf()
    }

    // ---- Action handlers (block mode) ----

    private fun onContinueAnyway(packageName: String) {
        repository.snooze(packageName)
        hideOverlayAndStop()
    }

    private fun onCloseApp() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(home) }
        hideOverlayAndStop()
    }

    // ---- Action handlers (bedtime mode) ----

    private fun onBedtimeContinue(packageName: String) {
        repository.onBedtimeContinue(packageName)
        hideOverlayAndStop()
    }

    // ---- Helpers ----

    private fun resolveLabel(packageName: String): String = runCatching {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    // ---- Foreground notification ----

    private fun startInForeground(action: String?, isReminder: Boolean = false) {
        val (title, text, channel) = when (action) {
            ACTION_SHOW_BEDTIME -> {
                if (isReminder) {
                    Triple(
                        "Checking in",
                        "It's getting late — still scrolling?",
                        CHANNEL_BEDTIME,
                    )
                } else {
                    Triple(
                        getString(R.string.bedtime_notification_title),
                        getString(R.string.bedtime_notification_text),
                        CHANNEL_BEDTIME,
                    )
                }
            }
            ACTION_SHOW_DEEP_WORK -> Triple(
                getString(R.string.deep_work_notification_title),
                getString(R.string.deep_work_notification_text),
                CHANNEL_DEEP_WORK,
            )
            ACTION_SHOW_BREAK_REMINDER -> Triple(
                getString(R.string.break_reminder_notification_title),
                getString(R.string.break_reminder_notification_text),
                CHANNEL_BREAK,
            )
            else -> Triple(
                getString(R.string.overlay_notification_title),
                getString(R.string.overlay_notification_text),
                CHANNEL_BLOCK,
            )
        }

        val notification: Notification = Notification.Builder(this, channel)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_block_notification)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannels() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        listOf(
            NotificationChannel(CHANNEL_BLOCK, getString(R.string.overlay_channel_name), NotificationManager.IMPORTANCE_LOW)
                .apply { description = getString(R.string.overlay_channel_description); setShowBadge(false) },
            NotificationChannel(CHANNEL_BEDTIME, getString(R.string.bedtime_channel_name), NotificationManager.IMPORTANCE_LOW)
                .apply { description = getString(R.string.bedtime_channel_description); setShowBadge(false) },
            NotificationChannel(CHANNEL_DEEP_WORK, getString(R.string.deep_work_channel_name), NotificationManager.IMPORTANCE_LOW)
                .apply { description = getString(R.string.deep_work_channel_description); setShowBadge(false) },
            NotificationChannel(CHANNEL_BREAK, getString(R.string.break_channel_name), NotificationManager.IMPORTANCE_LOW)
                .apply { description = getString(R.string.break_channel_description); setShowBadge(false) },
        ).forEach { ch -> if (nm.getNotificationChannel(ch.id) == null) nm.createNotificationChannel(ch) }
    }

    override fun onDestroy() {
        hideOverlay()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHOW_BLOCK = "com.thamja.wellbeing.action.SHOW_OVERLAY"
        /** Kept for backwards compatibility with existing call sites. */
        const val ACTION_SHOW = ACTION_SHOW_BLOCK
        const val ACTION_SHOW_BEDTIME = "com.thamja.wellbeing.action.SHOW_BEDTIME"
        const val ACTION_SHOW_DEEP_WORK = "com.thamja.wellbeing.action.SHOW_DEEP_WORK"
        const val ACTION_SHOW_BREAK_REMINDER = "com.thamja.wellbeing.action.SHOW_BREAK_REMINDER"
        const val ACTION_DISMISS = "com.thamja.wellbeing.action.DISMISS_OVERLAY"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_FRICTION_SECONDS = "friction_seconds"
        const val EXTRA_IS_REMINDER = "is_reminder"

        private const val TAG = "OverlayService"
        private const val CHANNEL_BLOCK = "thamja_overlay"
        private const val CHANNEL_BEDTIME = "thamja_bedtime"
        private const val CHANNEL_DEEP_WORK = "thamja_deep_work"
        private const val CHANNEL_BREAK = "thamja_break"
        private const val NOTIFICATION_ID = 4711

        fun dismiss(context: Context) {
            context.startService(Intent(context, OverlayService::class.java).apply { action = ACTION_DISMISS })
        }
    }
}
