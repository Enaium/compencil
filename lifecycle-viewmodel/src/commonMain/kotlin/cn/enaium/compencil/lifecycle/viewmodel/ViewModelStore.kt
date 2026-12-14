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

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/** Owner-scoped ViewModel instances. */
interface ViewModelStoreOwner {
    val viewModelStore: ViewModelStore
}

/** An owner that supplies a factory and creation extras for its ViewModels. */
interface HasDefaultViewModelProviderFactory {
    val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = DefaultViewModelProviderFactory

    val defaultViewModelCreationExtras: CreationExtras
        get() = CreationExtras.Empty
}

/** The default factory of a [ViewModelStoreOwner]. */
val ViewModelStoreOwner?.defaultViewModelProviderFactory: ViewModelProvider.Factory
    get() = (this as? HasDefaultViewModelProviderFactory)?.defaultViewModelProviderFactory
        ?: DefaultViewModelProviderFactory

/** The default creation extras of a [ViewModelStoreOwner]. */
val ViewModelStoreOwner?.defaultViewModelCreationExtras: CreationExtras
    get() = (this as? HasDefaultViewModelProviderFactory)?.defaultViewModelCreationExtras
        ?: CreationExtras.Empty

/**
 * Default owner used by hosts that do not provide a longer-lived owner.
 *
 * Clearing the owner clears every ViewModel it created.
 */
class ViewModelStoreOwnerImpl : ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore = ViewModelStore()

    fun clear() = viewModelStore.clear()
}

/**
 * Stores ViewModel instances under keys. Replacing or clearing a store closes
 * the ViewModel and cancels its `viewModelScope`.
 */
open class ViewModelStore {

    private val lock = SynchronizedObject()
    private val values = LinkedHashMap<Any?, ViewModel>()

    /** Returns the ViewModel stored under [key], or null. */
    operator fun get(key: Any?): ViewModel? = synchronized(lock) { values[key] }

    /**
     * Stores [viewModel] under [key]. A replaced ViewModel is closed
     * immediately.
     */
    fun put(key: Any?, viewModel: ViewModel) {
        val replaced = synchronized(lock) { values.put(key, viewModel) }
        if (replaced != null && replaced !== viewModel) replaced.clear()
    }

    /** Returns the current keys without exposing the backing map. */
    fun keys(): Set<Any?> = synchronized(lock) { values.keys.toSet() }

    /**
     * Returns the existing ViewModel for [key], or creates and stores it with
     * [create].
     */
    fun getOrPut(key: Any?, create: () -> ViewModel): ViewModel =
        synchronized(lock) {
            values[key] ?: create().also { values[key] = it }
        }

    /** Clears all ViewModels. Every ViewModel's closeables and scope are closed. */
    fun clear() {
        val snapshot = synchronized(lock) {
            val copy = values.values.toList()
            values.clear()
            copy
        }
        var failure: Throwable? = null
        for (viewModel in snapshot) {
            try {
                viewModel.clear()
            } catch (error: Throwable) {
                if (failure == null) failure = error else failure.addSuppressed(error)
            }
        }
        failure?.let { throw it }
    }

    override fun toString(): String = "ViewModelStore(keys=${keys()})"
}
