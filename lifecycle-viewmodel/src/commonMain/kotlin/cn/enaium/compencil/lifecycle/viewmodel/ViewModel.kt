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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

private const val VIEW_MODEL_SCOPE_KEY = "cn.enaium.compencil.lifecycle.viewmodel.viewModelScope"

/**
 * Owner-scoped state and work.
 *
 * A ViewModel survives configuration changes and is cleared by its
 * [ViewModelStore]. Closeables and [viewModelScope] are released when cleared.
 */
abstract class ViewModel private constructor(
    private val providedScope: CoroutineScope?,
    constructorCloseables: List<AutoCloseable>,
) {

    private val lock = SynchronizedObject()
    private val keyedCloseables = LinkedHashMap<String, AutoCloseable>()
    private val constructorCloseables = constructorCloseables
    private val otherCloseables = mutableListOf<AutoCloseable>()
    private var scope: CoroutineScope? = null
    private var cleared = false

    constructor() : this(null, emptyList())

    constructor(viewModelScope: CoroutineScope) : this(viewModelScope, emptyList())

    constructor(vararg closeables: AutoCloseable) : this(null, closeables.toList())

    constructor(viewModelScope: CoroutineScope, vararg closeables: AutoCloseable) :
        this(viewModelScope, closeables.toList())

    init {
        if (providedScope != null) {
            keyedCloseables[VIEW_MODEL_SCOPE_KEY] = AutoCloseable { providedScope.cancel() }
        }
    }

    /**
     * Adds a closeable that is closed when this ViewModel is cleared.
     *
     * A closeable added after clearing is closed immediately.
     */
    open fun addCloseable(closeable: AutoCloseable) {
        val closeNow = synchronized(lock) {
            if (cleared) true else {
                otherCloseables += closeable
                false
            }
        }
        if (closeNow) closeable.close()
    }

    /**
     * Adds a keyed closeable. Reusing [key] closes the previous closeable and
     * replaces it.
     */
    open fun addCloseable(key: String, closeable: AutoCloseable) {
        val added = synchronized(lock) {
            if (cleared) {
                false to null
            } else {
                true to keyedCloseables.put(key, closeable)
            }
        }
        if (!added.first) {
            closeable.close()
        } else {
            val replaced = added.second
            if (replaced != null && replaced !== closeable) replaced.close()
        }
    }

    /** Returns a keyed closeable previously added with [addCloseable]. */
    @Suppress("UNCHECKED_CAST")
    fun <T : AutoCloseable> getCloseable(key: String): T? =
        synchronized(lock) { keyedCloseables[key] as T? }

    /**
     * Returns the scope used by this ViewModel. If the ViewModel was
     * constructed with a scope, that scope is returned; otherwise a default
     * scope is created on first access.
     */
    internal fun getViewModelScope(): CoroutineScope {
        synchronized(lock) {
            scope?.let { return it }
            if (cleared) {
                return CoroutineScope(SupervisorJob()).also { it.cancel() }
            }
            val resolved = providedScope ?: CoroutineScope(
                defaultViewModelScopeContext() + SupervisorJob(),
            )
            scope = resolved
            if (providedScope == null) {
                keyedCloseables[VIEW_MODEL_SCOPE_KEY] = AutoCloseable { resolved.cancel() }
            }
            return resolved
        }
    }

    /** Invoked once after closeables and [viewModelScope] have been closed. */
    protected open fun onCleared() {}

    internal fun clear() {
        var keyed: List<AutoCloseable> = emptyList()
        var constructors: List<AutoCloseable> = emptyList()
        var others: List<AutoCloseable> = emptyList()
        synchronized(lock) {
            if (cleared) return
            cleared = true
            keyed = keyedCloseables.values.toList()
            keyedCloseables.clear()
            constructors = constructorCloseables
            others = otherCloseables.toList()
            otherCloseables.clear()
        }

        var failure: Throwable? = null
        fun closeAll(closeables: List<AutoCloseable>) {
            for (closeable in closeables) {
                try {
                    closeable.close()
                } catch (error: Throwable) {
                    if (failure == null) {
                        failure = error
                    } else {
                        failure?.addSuppressed(error)
                    }
                }
            }
        }
        closeAll(keyed)
        closeAll(constructors)
        closeAll(others)
        try {
            onCleared()
        } catch (error: Throwable) {
            if (failure == null) failure = error else failure.addSuppressed(error)
        }
        failure?.let { throw it }
    }
}

/**
 * A [CoroutineScope] cancelled when this ViewModel is cleared.
 *
 * This is an extension property, matching AndroidX Lifecycle's public API.
 */
val ViewModel.viewModelScope: CoroutineScope
    get() = getViewModelScope()
