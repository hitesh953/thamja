package com.thamja.wellbeing.overlay

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

/**
 * Compose's `setContent` requires a host view that has a LifecycleOwner,
 * ViewModelStoreOwner, and SavedStateRegistryOwner. Activities provide those
 * for free. A bare WindowManager-attached view does not — so we supply our own.
 *
 * We drive the lifecycle manually:
 *   - CREATED + STARTED + RESUMED when the overlay is shown
 *   - DESTROYED when it's removed
 *
 * One instance per overlay show — do not reuse.
 */
internal class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle = lifecycleRegistry
    override val viewModelStore: ViewModelStore = store
    override val savedStateRegistry: SavedStateRegistry = savedStateController.savedStateRegistry

    private var initialized = false

    fun onCreate() {
        if (!initialized) {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            initialized = true
        }
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun onStart() {
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
    }

    fun onResume() {
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}
