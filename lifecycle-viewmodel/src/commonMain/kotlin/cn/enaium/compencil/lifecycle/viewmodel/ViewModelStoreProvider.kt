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

import cn.enaium.compencil.lifecycle.Lifecycle
import kotlin.jvm.JvmOverloads
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Manages child [ViewModelStore] instances scoped to a parent store. Active
 * stores are protected by [acquireToken] reference tokens.
 */
class ViewModelStoreProvider @JvmOverloads constructor(
    private val parentStore: ViewModelStore?,
    private val parentKey: Any? = null,
    private val defaultArgs: SavedState = emptyMap(),
    private val defaultCreationExtras: CreationExtras = CreationExtras.Empty,
    private val defaultFactory: ViewModelProvider.Factory = DefaultViewModelProviderFactory,
) {

    @JvmOverloads
    constructor(
        parentOwner: ViewModelStoreOwner?,
        parentKey: Any? = null,
        defaultArgs: SavedState = emptyMap(),
        defaultCreationExtras: CreationExtras = parentOwner.defaultViewModelCreationExtras,
        defaultFactory: ViewModelProvider.Factory = parentOwner.defaultViewModelProviderFactory,
    ) : this(
        parentStore = parentOwner?.viewModelStore,
        parentKey = parentKey,
        defaultArgs = defaultArgs,
        defaultCreationExtras = defaultCreationExtras,
        defaultFactory = defaultFactory,
    )

    private val lock = SynchronizedObject()
    private val state: StateHolder = parentStore?.getOrPut(ParentStateKey(parentKey)) {
        StateHolder()
    } as? StateHolder ?: StateHolder()
    private val owners = LinkedHashMap<Any?, ViewModelStoreOwner>()

    /** Retains the child store while the returned token is open. */
    fun acquireToken(key: Any?): ReferenceToken {
        val entry = state.getOrCreate(key)
        synchronized(lock) { entry.references++ }
        return object : ReferenceToken {
            private var closed = false

            override fun close() {
                var clearAll = false
                var clear = false
                synchronized(lock) {
                    if (closed) return
                    closed = true
                    entry.references--
                    val markerReleased = key === ProviderMarkerKey && entry.references <= 0
                    clear = if (entry.references <= 0) {
                        owners.remove(key)
                        if (entry.disposable) {
                            state.remove(key)
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                    if (markerReleased && state.consumeClearPending()) {
                        clearAll = true
                    }
                }
                if (clear) entry.store.clear()
                if (clearAll) clearAllNow()
            }
        }
    }

    /** Returns the child store for [key]. */
    fun getOrCreate(key: Any?): ViewModelStore = state.getOrCreate(key).store

    /** Returns a child owner for [key], optionally backed by saved state. */
    @JvmOverloads
    fun getOrCreateOwner(
        key: Any?,
        savedStateRegistryOwner: SavedStateRegistryOwner? = null,
        defaultArgs: SavedState = this.defaultArgs,
        defaultCreationExtras: CreationExtras = this.defaultCreationExtras,
        defaultFactory: ViewModelProvider.Factory = this.defaultFactory,
    ): ViewModelStoreOwner {
        synchronized(lock) {
            owners[key]?.let { existing ->
                if (savedStateRegistryOwner == null) return existing
                if (existing is SavedOwner && existing.registryOwner === savedStateRegistryOwner) {
                    return existing
                }
            }
            val store = getOrCreate(key)
            val extras = if (defaultArgs.isEmpty()) {
                defaultCreationExtras
            } else {
                MutableCreationExtras(defaultCreationExtras).apply {
                    val existing = this[DEFAULT_ARGS_KEY]
                    this[DEFAULT_ARGS_KEY] = mergeSavedState(existing, defaultArgs)
                }
            }
            val owner: ViewModelStoreOwner = if (savedStateRegistryOwner == null) {
                BasicOwner(store, defaultFactory, extras)
            } else {
                SavedOwner(store, defaultFactory, extras, savedStateRegistryOwner)
            }
            owners[key] = owner
            return owner
        }
    }

    /** Marks [key] for clearing, immediately when no tokens are active. */
    fun clearKey(key: Any?) {
        val clear = synchronized(lock) {
            owners.remove(key)
            state.markDisposable(key)
        }
        if (clear) state.remove(key).store.clear()
    }

    /** Marks every child store for clearing when their tokens are released. */
    fun clearAllKeys() {
        val deferred = synchronized(lock) {
            if (state.references(ProviderMarkerKey) > 0) {
                state.markClearPending()
                true
            } else {
                false
            }
        }
        if (!deferred) clearAllNow()
    }

    private fun clearAllNow() {
        val toClear = synchronized(lock) {
            owners.clear()
            state.markAllDisposable()
        }
        toClear.forEach { it.clear() }
    }

    /** A reference that keeps a child store alive until [close]. */
    fun interface ReferenceToken : AutoCloseable

    private class BasicOwner(
        override val viewModelStore: ViewModelStore,
        private val factory: ViewModelProvider.Factory,
        private val extras: CreationExtras,
    ) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
        override val defaultViewModelProviderFactory: ViewModelProvider.Factory get() = factory
        override val defaultViewModelCreationExtras: CreationExtras get() = extras
    }

    private class SavedOwner(
        override val viewModelStore: ViewModelStore,
        factory: ViewModelProvider.Factory,
        private val extras: CreationExtras,
        val registryOwner: SavedStateRegistryOwner,
    ) : ViewModelStoreOwner,
        HasDefaultViewModelProviderFactory,
        SavedStateRegistryOwner {
        private val effectiveFactory: ViewModelProvider.Factory =
            if (factory === DefaultViewModelProviderFactory) {
                SavedStateViewModelFactory()
            } else {
                factory
            }

        override val defaultViewModelProviderFactory: ViewModelProvider.Factory
            get() = effectiveFactory

        override val defaultViewModelCreationExtras: CreationExtras
            get() = MutableCreationExtras(extras).apply {
                this[SAVED_STATE_REGISTRY_OWNER_KEY] = registryOwner
                this[VIEW_MODEL_STORE_OWNER_KEY] = this@SavedOwner
            }

        override val savedStateRegistry get() = registryOwner.savedStateRegistry
        override val lifecycle: Lifecycle get() = registryOwner.lifecycle
    }

    private class ParentStateKey(val key: Any?) {
        override fun equals(other: Any?): Boolean = other is ParentStateKey && key == other.key

        override fun hashCode(): Int = key?.hashCode() ?: 0
    }

    private class Entry(val store: ViewModelStore) {
        var references = 0
        var disposable = false
    }

    private class StateHolder : ViewModel() {
        private val lock = SynchronizedObject()
        private val entries = LinkedHashMap<Any?, Entry>()
        private var clearPending = false

        fun getOrCreate(key: Any?): Entry = synchronized(lock) {
            entries.getOrPut(key) { Entry(ViewModelStore()) }
        }

        fun markDisposable(key: Any?): Boolean = synchronized(lock) {
            val entry = entries[key] ?: return false
            entry.disposable = true
            entry.references == 0
        }

        fun references(key: Any?): Int = synchronized(lock) {
            entries[key]?.references ?: 0
        }

        fun markClearPending() {
            synchronized(lock) { clearPending = true }
        }

        fun consumeClearPending(): Boolean = synchronized(lock) {
            val pending = clearPending
            clearPending = false
            pending
        }

        fun markAllDisposable(): List<ViewModelStore> = synchronized(lock) {
            val result = mutableListOf<ViewModelStore>()
            val iterator = entries.values.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                entry.disposable = true
                if (entry.references == 0) {
                    result += entry.store
                    iterator.remove()
                }
            }
            result
        }

        fun remove(key: Any?): Entry = synchronized(lock) {
            entries.remove(key) ?: Entry(ViewModelStore())
        }

        override fun onCleared() {
            markAllDisposable().forEach { it.clear() }
        }
    }

    companion object {
        /** A marker key for provider-level references. */
        val ProviderMarkerKey: Any = Any()
    }
}
