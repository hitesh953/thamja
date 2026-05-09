package com.thamja.wellbeing.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.thamja.wellbeing.ui.screens.AppSelectionScreen
import com.thamja.wellbeing.ui.screens.DashboardScreen
import com.thamja.wellbeing.ui.screens.DeepWorkScreen
import com.thamja.wellbeing.ui.screens.PermissionsScreen
import com.thamja.wellbeing.ui.screens.ScheduleScreen
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel

/** Single source of truth for route constants. */
internal object Routes {
    const val DASHBOARD = "dashboard"
    const val APPS = "apps"
    const val SCHEDULE = "schedule"
    const val DEEP_WORK = "deep_work"
    const val PERMISSIONS = "permissions"
}

/**
 * Top-level shell: Compose Navigation host + bottom navigation bar.
 *
 * Permissions screen sits outside the bottom-bar layout because it's a setup
 * flow — once everything is granted the user lands on Dashboard.
 */
@Composable
fun ThamjaApp(
    viewModel: BlockingViewModel,
    overlayGranted: Boolean,
    accessibilityEnabled: Boolean,
    usageAccessGranted: Boolean,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
) {
    val navController = rememberNavController()
    val permissionsReady = overlayGranted && accessibilityEnabled && usageAccessGranted

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD
    val showBottomBar = currentRoute != Routes.PERMISSIONS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ThamjaTokens.Background)
            .statusBarsPadding(),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
            ) {
                addThamjaGraph(
                    viewModel = viewModel,
                    overlayGranted = overlayGranted,
                    accessibilityEnabled = accessibilityEnabled,
                    usageAccessGranted = usageAccessGranted,
                    permissionsReady = permissionsReady,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenApps = { navController.navigate(Routes.APPS) },
                    onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                    onOpenDeepWork = { navController.navigate(Routes.DEEP_WORK) },
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onPermissionsDone = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.DASHBOARD) { inclusive = false }
                        }
                    },
                )
            }
        }
        if (showBottomBar) {
            ThamjaBottomBar(
                currentRoute = currentRoute,
                onSelect = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
    }
}

private fun NavGraphBuilder.addThamjaGraph(
    viewModel: BlockingViewModel,
    overlayGranted: Boolean,
    accessibilityEnabled: Boolean,
    usageAccessGranted: Boolean,
    permissionsReady: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenDeepWork: () -> Unit,
    onOpenPermissions: () -> Unit,
    onPermissionsDone: () -> Unit,
) {
    composable(Routes.DASHBOARD) {
        DashboardScreen(
            viewModel = viewModel,
            onOpenApps = onOpenApps,
            onOpenSchedule = onOpenSchedule,
            permissionsReady = permissionsReady,
            onOpenPermissions = onOpenPermissions,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
        )
    }
    composable(Routes.APPS) { AppSelectionScreen(viewModel = viewModel) }
    composable(Routes.SCHEDULE) { ScheduleScreen(viewModel = viewModel) }
    composable(Routes.DEEP_WORK) { DeepWorkScreen(viewModel = viewModel) }
    composable(Routes.PERMISSIONS) {
        PermissionsScreen(
            overlayGranted = overlayGranted,
            accessibilityEnabled = accessibilityEnabled,
            usageAccessGranted = usageAccessGranted,
            onContinue = onPermissionsDone,
        )
    }
}

@Composable
private fun ThamjaBottomBar(
    currentRoute: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ThamjaTokens.Surface)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        BottomItem(
            route = Routes.DASHBOARD,
            label = "Home",
            icon = Icons.Rounded.Shield,
            selected = currentRoute == Routes.DASHBOARD,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        BottomItem(
            route = Routes.APPS,
            label = "Apps",
            icon = Icons.Rounded.Apps,
            selected = currentRoute == Routes.APPS,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        BottomItem(
            route = Routes.SCHEDULE,
            label = "Schedule",
            icon = Icons.Rounded.Schedule,
            selected = currentRoute == Routes.SCHEDULE,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        BottomItem(
            route = Routes.DEEP_WORK,
            label = "Focus",
            icon = Icons.Rounded.FlashOn,
            selected = currentRoute == Routes.DEEP_WORK,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BottomItem(
    route: String,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (selected) ThamjaTokens.IndigoPrimary else ThamjaTokens.TextSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelect(route) }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
