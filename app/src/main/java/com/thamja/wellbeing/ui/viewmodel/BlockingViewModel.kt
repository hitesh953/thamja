package com.thamja.wellbeing.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.thamja.wellbeing.data.BlockingRepository
import com.thamja.wellbeing.data.InstalledAppsProvider
import com.thamja.wellbeing.data.model.BedtimeModeSettings
import com.thamja.wellbeing.data.model.DeepWorkSettings
import com.thamja.wellbeing.data.model.InstalledApp
import com.thamja.wellbeing.data.model.Schedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Single ViewModel that backs all three main screens. Kept simple on purpose —
 * the UI surface is small enough that splitting into three VMs would be ceremony.
 *
 * Owns:
 *   - the list of installed apps (loaded once, cached in memory)
 *   - the current search query
 *   - delegates blocked-set + schedule reads to the repository
 *   - exposes commands: setBlocked, updateSchedule
 */
class BlockingViewModel(
    private val repository: BlockingRepository,
    private val installedAppsProvider: InstalledAppsProvider,
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(true)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _appsLoadFailed = MutableStateFlow(false)
    val appsLoadFailed: StateFlow<Boolean> = _appsLoadFailed.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isAddingApp = MutableStateFlow(false)
    val isAddingApp: StateFlow<Boolean> = _isAddingApp.asStateFlow()

    val blockedPackages: StateFlow<Set<String>> = repository.blockedPackages
    val schedule: StateFlow<Schedule> = repository.schedule
    val todayBlockCount: StateFlow<Int> = repository.todayBlockCount
    val deepWorkSettings: StateFlow<DeepWorkSettings> = repository.deepWorkSettings
    val deepWorkPackages: StateFlow<Set<String>> = repository.deepWorkPackages
    val bedtimeModeSettings: StateFlow<BedtimeModeSettings> = repository.bedtimeModeSettings
    val bedtimeStreakDays: StateFlow<Int> = repository.bedtimeStreakDays
    val bedtimeTestMode: StateFlow<Boolean> = repository.bedtimeTestMode

    /**
     * Pre-filtered list driven by the search box. We keep both a raw list and
     * this derived view so the UI never has to compute filters in composition.
     */
    val filteredApps: StateFlow<List<InstalledApp>> = combine(
        _installedApps,
        _searchQuery,
        blockedPackages,
        _isAddingApp,
    ) { apps, query, blocked, isAdding ->
        val filtered = if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
        // When adding, exclude already blocked apps
        if (isAdding) filtered.filter { it.packageName !in blocked } else filtered
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        loadApps()
    }

    private fun loadApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _appsLoadFailed.value = false
            try {
                _installedApps.value = installedAppsProvider.loadInstalledApps(includeSystem = false)
            } catch (e: Exception) {
                _appsLoadFailed.value = true
            } finally {
                _appsLoading.value = false
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun toggleAddingApp(isAdding: Boolean) {
        _isAddingApp.value = isAdding
        if (!isAdding) {
            _searchQuery.value = "" // Clear search when exiting add mode
        }
    }

    fun setBlocked(packageName: String, blocked: Boolean) {
        viewModelScope.launch { repository.setBlocked(packageName, blocked) }
    }

    fun updateSchedule(schedule: Schedule) {
        viewModelScope.launch { repository.updateSchedule(schedule) }
    }

    fun refreshInstalledApps() {
        loadApps()
    }

    fun saveDeepWorkSettings(settings: DeepWorkSettings) {
        viewModelScope.launch { repository.saveDeepWorkSettings(settings) }
    }

    fun setDeepWorkPackage(packageName: String, enabled: Boolean) {
        viewModelScope.launch { repository.setDeepWorkPackage(packageName, enabled) }
    }

    fun saveBedtimeModeSettings(settings: BedtimeModeSettings) {
        viewModelScope.launch { repository.saveBedtimeModeSettings(settings) }
    }

    fun setBedtimeTestMode(enabled: Boolean) {
        viewModelScope.launch { repository.setBedtimeTestMode(enabled) }
    }

    /** Manual factory — we don't use Hilt to keep dependencies minimal. */
    class Factory(
        private val repository: BlockingRepository,
        private val installedAppsProvider: InstalledAppsProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BlockingViewModel::class.java))
            return BlockingViewModel(repository, installedAppsProvider) as T
        }
    }
}
