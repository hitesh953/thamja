package com.thamja.wellbeing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thamja.wellbeing.ui.navigation.ThamjaApp
import com.thamja.wellbeing.ui.theme.ThamjaTheme
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel
import com.thamja.wellbeing.util.PermissionHelper

/**
 * Single-activity host. All navigation happens inside Compose.
 *
 * We re-poll permission state on every ON_RESUME because the user grants both
 * permissions in a *different* app (system Settings) — there's no callback
 * back to us, so we re-check whenever the user returns.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as ThamjaApplication

        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }

            ThamjaTheme(darkTheme = isDarkTheme) {
                val viewModel: BlockingViewModel = viewModel(
                    factory = BlockingViewModel.Factory(app.repository, app.installedAppsProvider),
                )

                // Re-check all permissions on resume — user might have toggled
                // them in Settings between sessions.
                var overlayGranted by remember {
                    mutableStateOf(PermissionHelper.hasOverlayPermission(this))
                }
                var accessibilityEnabled by remember {
                    mutableStateOf(PermissionHelper.isAccessibilityServiceEnabled(this))
                }
                var usageAccessGranted by remember {
                    mutableStateOf(PermissionHelper.hasUsageAccessPermission(this))
                }

                val lifecycle = LocalLifecycleOwner.current.lifecycle
                DisposableEffect(lifecycle) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            overlayGranted = PermissionHelper.hasOverlayPermission(this@MainActivity)
                            accessibilityEnabled = PermissionHelper.isAccessibilityServiceEnabled(this@MainActivity)
                            usageAccessGranted = PermissionHelper.hasUsageAccessPermission(this@MainActivity)
                            // App list might have changed (install/uninstall) — refresh.
                            viewModel.refreshInstalledApps()
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThamjaTokens.Background),
                ) {
                    ThamjaApp(
                        viewModel = viewModel,
                        overlayGranted = overlayGranted,
                        accessibilityEnabled = accessibilityEnabled,
                        usageAccessGranted = usageAccessGranted,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme },
                    )
                }
            }
        }
    }
}
