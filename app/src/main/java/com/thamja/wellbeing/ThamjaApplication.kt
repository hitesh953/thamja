package com.thamja.wellbeing

import android.app.Application
import com.thamja.wellbeing.data.BlockingRepository
import com.thamja.wellbeing.data.InstalledAppsProvider
import com.thamja.wellbeing.data.PreferencesManager

/**
 * Hand-rolled DI container. We deliberately avoid Hilt/Koin for two reasons:
 *   - Brief asks to "avoid unnecessary libraries".
 *   - The graph is tiny — three singletons, no scoping.
 *
 * Repository is created here once, lives for the process lifetime, and is
 * shared by Activities, the AccessibilityService, and the OverlayService.
 * Everything reads from the same DataStore-backed StateFlows so the in-memory
 * cache the AccessibilityService relies on is always coherent.
 */
class ThamjaApplication : Application() {

    lateinit var preferencesManager: PreferencesManager
        private set

    lateinit var repository: BlockingRepository
        private set

    lateinit var installedAppsProvider: InstalledAppsProvider
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesManager = PreferencesManager(this)
        repository = BlockingRepository(preferencesManager)
        installedAppsProvider = InstalledAppsProvider(this)
    }
}
