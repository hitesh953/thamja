package com.thamja.wellbeing.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.thamja.wellbeing.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lists every app the user can launch. Uses [PackageManager.getInstalledApplications]
 * + [PackageManager.getLaunchIntentForPackage] instead of queryIntentActivities —
 * the intent-query API is unreliable on certain OEM ROMs even with
 * QUERY_ALL_PACKAGES declared, whereas getLaunchIntentForPackage consistently
 * returns non-null for anything visible in the device launcher.
 *
 * Only user-installed apps are shown by default. System apps and Google apps
 * are excluded except for YouTube.
 */
class InstalledAppsProvider(private val context: Context) {

    private companion object {
        private val ALLOWED_PACKAGES = setOf(
            "com.google.android.youtube",
        )

        // Categorize apps by package name pattern
        private fun getCategory(packageName: String, label: String): String = when {
            packageName.startsWith("com.google") -> "Google"
            packageName.startsWith("com.android") -> "System"
            packageName.startsWith("com.samsung") -> "Samsung"
            packageName.startsWith("com.facebook") || packageName.contains("instagram") -> "Social"
            packageName.contains("messenger") || packageName.contains("whatsapp") -> "Messaging"
            packageName.contains("twitter") || packageName.contains("reddit") -> "Social"
            label.contains("Bank", ignoreCase = true) || label.contains("Pay", ignoreCase = true) -> "Finance"
            else -> "Apps"
        }
    }

    suspend fun loadInstalledApps(includeSystem: Boolean = false): List<InstalledApp> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val ownPackage = context.packageName

            @Suppress("DEPRECATION")
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .asSequence()
                .filter { it.packageName != ownPackage }
                .filter { includeSystem || it.isUserInstalledApp() || it.packageName in ALLOWED_PACKAGES }
                // Only show apps that have a launcher entry.
                .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                .mapNotNull { info ->
                    // Skip any package that disappears mid-query (e.g. mid-uninstall).
                    runCatching {
                        val label = pm.getApplicationLabel(info).toString()
                        InstalledApp(
                            packageName = info.packageName,
                            label = label,
                            icon = runCatching { pm.getApplicationIcon(info) }.getOrNull(),
                            isSystemApp = info.isPureSystemApp(),
                            category = getCategory(info.packageName, label),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.label.lowercase() }
                .toList()
        }

    /**
     * True for apps that are installed by the user and not part of the
     * factory OS image.
     */
    private fun ApplicationInfo.isUserInstalledApp(): Boolean =
        (flags and ApplicationInfo.FLAG_SYSTEM) == 0

    /**
     * True only for apps that are part of the factory OS image AND have never
     * been updated via the Play Store. Updated system apps (Chrome, Gmail, etc.)
     * return false — users expect to find them in the list.
     */
    private fun ApplicationInfo.isPureSystemApp(): Boolean =
        (flags and ApplicationInfo.FLAG_SYSTEM != 0) &&
        (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0)
}
