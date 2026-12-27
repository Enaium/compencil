/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.lifecycle.viewmodel

import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleState
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/** An owner that can save and restore platform state. */
interface SavedStateRegistryOwner : LifecycleOwner {
    val savedStateRegistry: SavedStateRegistry
}

/**
 * A small registry of saved-state providers.
 *
 * Hosts restore a state map before composing and save [performSave] when the
 * host is stopped or recreated.
 */
class SavedStateRegistry {

    private val lock = SynchronizedObject()
    private val providers = LinkedHashMap<String, SavedStateProvider>()
    private var restoredState: SavedState? = null

    /** Whether [restore] has been called for this registry. */
    var isRestored: Boolean = false
        private set

    /** Restores the state that will be consumed by providers. */
    fun restore(state: SavedState) {
        synchronized(lock) {
            restoredState = state
            isRestored = true
        }
    }

    /** Consumes the restored map for [key], if present. */
    fun consumeRestoredStateForKey(key: String): SavedState? {
        synchronized(lock) {
            val restored = restoredState ?: return null
            @Suppress("UNCHECKED_CAST")
            val value = restored[key] as? Map<String, Any?> ?: return null
            val updated = LinkedHashMap(restored)
            updated.remove(key)
            restoredState = updated
            return value
        }
    }

    /** Registers a provider for [key], replacing an existing provider. */
    fun registerSavedStateProvider(key: String, provider: SavedStateProvider) {
        synchronized(lock) { providers[key] = provider }
    }

    /** Removes a provider registered for [key]. */
    fun unregisterSavedStateProvider(key: String) {
        synchronized(lock) { providers.remove(key) }
    }

    /** Returns the provider registered for [key]. */
    fun getSavedStateProvider(key: String): SavedStateProvider? =
        synchronized(lock) { providers[key] }

    /** Saves every registered provider into a new map. */
    fun performSave(): SavedState {
        val (restored, snapshot) = synchronized(lock) {
            restoredState.orEmpty() to providers.toList()
        }
        val result = LinkedHashMap<String, Any?>()
        result.putAll(restored)
        for ((key, provider) in snapshot) {
            result[key] = provider.saveState()
        }
        return result
    }
}

/** Keys used to pass host saved state through [CreationExtras]. */
val SAVED_STATE_REGISTRY_OWNER_KEY: CreationExtras.Key<SavedStateRegistryOwner> =
    CreationExtras.Key()

/** Key used to pass the ViewModel owner associated with a ViewModel being created. */
val VIEW_MODEL_STORE_OWNER_KEY: CreationExtras.Key<ViewModelStoreOwner> =
    CreationExtras.Key()

/** Key used to pass default saved-state arguments to a [SavedStateHandle]. */
val DEFAULT_ARGS_KEY: CreationExtras.Key<SavedState> = CreationExtras.Key()

/**
 * Enables saved-state handle support for an owner.
 *
 * This simplified integration ensures the owner has a registry-backed state
 * provider; hosts remain responsible for calling [SavedStateRegistry.restore]
 * and [SavedStateRegistry.performSave] around a process recreation.
 */
fun <T> T.enableSavedStateHandles()
    where T : SavedStateRegistryOwner, T : ViewModelStoreOwner {
    val state = lifecycle.currentState
    require(state == LifecycleState.INITIALIZED || state == LifecycleState.CREATED) {
        "Failed to enable SavedStateHandle for $this. The lifecycle state must be " +
            "INITIALIZED or CREATED, but was $state."
    }
    SavedStateHandleController.getOrCreate(owner = this, viewModelStoreOwner = this)
}
