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

import cn.enaium.compencil.lifecycle.LifecycleEventObserver
import cn.enaium.compencil.lifecycle.LifecycleState
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

internal class SavedStateHandleController private constructor(
    savedStateRegistryOwner: SavedStateRegistryOwner,
    viewModelStoreOwner: ViewModelStoreOwner,
) : SavedStateProvider,
    SavedStateRegistryOwner by savedStateRegistryOwner,
    ViewModelStoreOwner by viewModelStoreOwner {

    private var restoredState: SavedState? = null
    private var isRestored = false

    private val stateHolder: StateHolder
        get() = viewModelStore.getOrPut(SAVED_STATE_HOLDER_KEY) { StateHolder() }
            as? StateHolder ?: error("SavedStateHandle state key collision.")

    override fun saveState(): SavedState {
        val result = LinkedHashMap<String, Any?>()
        restoredState?.let(result::putAll)
        for ((key, handle) in stateHolder.handles) {
            result[key] = handle.savedStateProvider().saveState()
        }
        isRestored = false
        return result
    }

    fun performRestore() {
        if (isRestored) return
        val newState = savedStateRegistry.consumeRestoredStateForKey(SAVED_STATE_KEY)
        val merged = LinkedHashMap<String, Any?>()
        restoredState?.let(merged::putAll)
        newState?.let(merged::putAll)
        restoredState = merged
        isRestored = true
        // Force the holder into the store so saving works even after the owner is destroyed.
        stateHolder
    }

    private fun consumeRestoredStateForKey(key: String): SavedState? {
        performRestore()
        val state = restoredState ?: return null
        @Suppress("UNCHECKED_CAST")
        val value = state[key] as? Map<String, Any?> ?: return null
        val updated = LinkedHashMap(state)
        updated.remove(key)
        restoredState = updated.ifEmpty { null }
        return value
    }

    fun getOrCreateHandle(key: String, defaultArgs: SavedState? = null): SavedStateHandle =
        synchronized(stateHolder.lock) {
            stateHolder.handles[key] ?: SavedStateHandle.createHandle(
                restoredState = consumeRestoredStateForKey(key),
                defaultState = defaultArgs,
            ).also { stateHolder.handles[key] = it }
        }

    private class StateHolder : ViewModel() {
        val lock = SynchronizedObject()
        val handles = LinkedHashMap<String, SavedStateHandle>()

        override fun onCleared() {
            synchronized(lock) { handles.clear() }
        }
    }

    companion object {
        private const val SAVED_STATE_KEY =
            "cn.enaium.compencil.lifecycle.internal.SavedStateHandlesProvider"

        private object SAVED_STATE_HOLDER_KEY

        fun getOrNull(owner: SavedStateRegistryOwner): SavedStateHandleController? {
            val provider = owner.savedStateRegistry.getSavedStateProvider(SAVED_STATE_KEY)
                ?: return null
            check(provider is SavedStateHandleController) {
                "The registered SavedStateProvider under $SAVED_STATE_KEY is not a controller."
            }
            return provider
        }

        fun getOrCreate(
            owner: SavedStateRegistryOwner,
            viewModelStoreOwner: ViewModelStoreOwner,
        ): SavedStateHandleController {
            getOrNull(owner)?.let { return it }
            val controller = SavedStateHandleController(owner, viewModelStoreOwner)
            owner.savedStateRegistry.registerSavedStateProvider(SAVED_STATE_KEY, controller)
            if (owner.lifecycle.currentState.isAtLeast(LifecycleState.CREATED)) {
                controller.performRestore()
            } else {
                val observer = object : LifecycleEventObserver {
                    override fun onStateChanged(source: cn.enaium.compencil.lifecycle.LifecycleOwner, event: cn.enaium.compencil.lifecycle.LifecycleEvent) {
                        if (event == cn.enaium.compencil.lifecycle.LifecycleEvent.ON_CREATE) {
                            source.lifecycle.removeObserver(this)
                            controller.performRestore()
                        }
                    }
                }
                owner.lifecycle.addObserver(observer)
            }
            return controller
        }
    }
}
