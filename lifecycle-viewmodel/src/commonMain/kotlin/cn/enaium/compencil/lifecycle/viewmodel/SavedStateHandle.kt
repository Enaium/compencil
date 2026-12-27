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

import kotlin.jvm.JvmStatic
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A serialized saved-state map. */
typealias SavedState = Map<String, Any?>

/** Produces saved values for a [SavedStateHandle] key. */
fun interface SavedStateProvider {
    fun saveState(): SavedState
}

/**
 * The backing state container used by [SavedStateHandle]. Child containers can
 * be nested under keys.
 */
class SavedStateContainer internal constructor(
    internal val values: MutableMap<String, Any?> = LinkedHashMap(),
    internal val providers: MutableMap<String, SavedStateProvider> = LinkedHashMap(),
) {

    fun contains(key: String): Boolean = key in values || key in providers

    fun keys(): Set<String> = values.keys + providers.keys

    internal class Snapshot(
        val values: List<Pair<String, Any?>>,
        val providers: List<Pair<String, SavedStateProvider>>,
    )

    internal fun snapshot(): Snapshot =
        Snapshot(values.toList(), providers.toList())

    fun saveState(): SavedState = saveSnapshot(snapshot())

    internal fun saveValues(snapshot: List<Pair<String, Any?>>): SavedState {
        val result = LinkedHashMap<String, Any?>()
        for ((key, value) in snapshot) result[key] = saveValue(value)
        return result
    }

    internal fun saveValue(value: Any?): Any? = when (value) {
        is SavedStateHandle -> value.savedStateProvider().saveState()
        is SavedStateContainer -> value.saveState()
        else -> value
    }

    internal fun saveSnapshot(snapshot: Snapshot): SavedState {
        val result = LinkedHashMap<String, Any?>()
        for ((key, value) in snapshot.values) result[key] = saveValue(value)
        for ((key, provider) in snapshot.providers) result[key] = provider.saveState()
        return result
    }
}

/**
 * Key/value state that survives the host's save/restore cycle.
 *
 * Values are intentionally untyped at the storage boundary. Consumers choose
 * the type at the access point, matching SavedStateHandle's usual API.
 */
class SavedStateHandle internal constructor(
    private val container: SavedStateContainer,
) {

    constructor(initialState: Map<String, Any?> = emptyMap()) : this(
        SavedStateContainer(LinkedHashMap(initialState)),
    )

    private val lock = SynchronizedObject()
    private val flows = LinkedHashMap<String, MutableStateFlow<Any?>>()

    private val values: MutableMap<String, Any?> get() = container.values
    private val providers: MutableMap<String, SavedStateProvider> get() = container.providers

    /** Returns the stored value, or null when absent. */
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: String): T? = synchronized(lock) {
        val flow = flows[key]
        (if (flow != null) flow.value else values[key]) as T?
    }

    /** Stores [value] and updates any active state flow for [key]. */
    operator fun <T> set(key: String, value: T?) {
        require(validateValue(value)) {
            "Can't put value with type ${value?.let { it::class }} into saved state"
        }
        synchronized(lock) {
            values[key] = value
            flows[key]?.value = value
        }
    }

    fun contains(key: String): Boolean = synchronized(lock) { container.contains(key) }

    fun keys(): Set<String> = synchronized(lock) { container.keys() + flows.keys }

    /** Removes the value and detaches any flow created for it. */
    @Suppress("UNCHECKED_CAST")
    fun <T> remove(key: String): T? = synchronized(lock) {
        val flow = flows.remove(key)
        val stored = values.remove(key)
        (if (flow != null) flow.value else stored) as T?
    }

    /** Returns a read-only state flow that starts with the stored value. */
    fun <T> getStateFlow(key: String, initialValue: T): StateFlow<T> {
        val flow = synchronized(lock) {
            flows[key] ?: run {
                if (!values.containsKey(key)) values[key] = initialValue
                MutableStateFlow(values[key]).also { flows[key] = it }
            }
        }
        @Suppress("UNCHECKED_CAST")
        return (flow as MutableStateFlow<T>).asStateFlow()
    }

    /** Returns the mutable state flow for [key], creating it with [initialValue]. */
    fun <T> getMutableStateFlow(key: String, initialValue: T): MutableStateFlow<T> {
        val flow = synchronized(lock) {
            flows[key] ?: run {
                if (!values.containsKey(key)) values[key] = initialValue
                MutableStateFlow(values[key]).also { flows[key] = it }
            }
        }
        @Suppress("UNCHECKED_CAST")
        return flow as MutableStateFlow<T>
    }

    private fun syncFlowsLocked() {
        for ((key, flow) in flows) {
            values[key] = flow.value
        }
    }

    /** Saves regular values and any registered [SavedStateProvider] values. */
    fun savedStateProvider(): SavedStateProvider = SavedStateProvider {
        val (providersSnapshot, valuesSnapshot) = synchronized(lock) {
            syncFlowsLocked()
            providers.toMap() to values.toList()
        }
        val result = LinkedHashMap(container.saveValues(valuesSnapshot))
        for ((key, provider) in providersSnapshot) {
            result[key] = container.saveValue(provider.saveState())
        }
        result
    }

    /** Registers a nested provider for a key whose value needs custom saving. */
    fun setSavedStateProvider(key: String, provider: SavedStateProvider) {
        synchronized(lock) { providers[key] = provider }
    }

    /** Clears a provider previously registered with [setSavedStateProvider]. */
    fun clearSavedStateProvider(key: String) {
        synchronized(lock) { providers.remove(key) }
    }

    /** Returns the container backing this handle. */
    fun asContainer(): SavedStateContainer = container

    /** Retrieves or creates a child container under [key]. */
    fun getOrCreateContainer(key: String): SavedStateContainer {
        synchronized(lock) {
            syncFlowsLocked()
            val existing = values[key]
            if (existing is SavedStateContainer) return existing
            if (existing is SavedStateHandle) return existing.asContainer()
            val created = when (existing) {
                is Map<*, *> -> restoredContainer(existing)
                else -> SavedStateContainer()
            }
            values[key] = created
            return created
        }
    }

    /** Retrieves or creates a child handle under [key]. */
    fun getOrCreateSavedStateHandle(key: String): SavedStateHandle {
        synchronized(lock) {
            syncFlowsLocked()
            val existing = values[key]
            if (existing is SavedStateHandle) return existing
            val container = when (existing) {
                is SavedStateContainer -> existing
                is Map<*, *> -> restoredContainer(existing)
                else -> SavedStateContainer()
            }
            val created = SavedStateHandle(container)
            values[key] = created
            return created
        }
    }

    private fun restoredContainer(map: Map<*, *>): SavedStateContainer {
        val restored = LinkedHashMap<String, Any?>()
        for ((key, value) in map) {
            if (key is String) restored[key] = value
        }
        return SavedStateContainer(restored)
    }

    companion object {
        /** Builds a handle from restored values over defaults. */
        @JvmStatic
        fun createHandle(
            restoredState: SavedState? = null,
            defaultState: SavedState? = null,
        ): SavedStateHandle {
            val initial = LinkedHashMap<String, Any?>()
            defaultState?.let { initial.putAll(it) }
            restoredState?.let { initial.putAll(it) }
            return SavedStateHandle(initial)
        }

        /** Returns whether [value] can be stored in saved state. */
        fun validateValue(value: Any?): Boolean = when (value) {
            null, is String, is CharSequence, is Boolean, is Char,
            is Byte, is Short, is Int, is Long, is Float, is Double,
            is ByteArray, is ShortArray, is IntArray, is LongArray,
            is FloatArray, is DoubleArray, is BooleanArray, is CharArray,
            is SavedStateHandle, is SavedStateContainer -> true
            is Array<*> -> value.all(::validateValue)
            is List<*> -> value.all(::validateValue)
            is Set<*> -> value.all(::validateValue)
            is Map<*, *> -> value.entries.all { (key, entryValue) ->
                validateValue(key) && validateValue(entryValue)
            }
            else -> platformValidateSavedStateValue(value)
        }
    }
}

internal expect fun platformValidateSavedStateValue(value: Any?): Boolean

/** Keys used to create a SavedStateHandle from [CreationExtras]. */
object SavedStateHandleSupport {

    val SAVED_STATE_KEY: CreationExtras.Key<SavedState> = CreationExtras.Key()

    val DEFAULT_SAVED_STATE_KEY: CreationExtras.Key<SavedState> = CreationExtras.Key()

    val SAVED_STATE_HANDLE_KEY: CreationExtras.Key<SavedStateHandle> = CreationExtras.Key()

    val SAVED_STATE_REGISTRY_OWNER_KEY: CreationExtras.Key<SavedStateRegistryOwner>
        get() = cn.enaium.compencil.lifecycle.viewmodel.SAVED_STATE_REGISTRY_OWNER_KEY

    val VIEW_MODEL_STORE_OWNER_KEY: CreationExtras.Key<ViewModelStoreOwner>
        get() = cn.enaium.compencil.lifecycle.viewmodel.VIEW_MODEL_STORE_OWNER_KEY

    val DEFAULT_ARGS_KEY: CreationExtras.Key<SavedState>
        get() = cn.enaium.compencil.lifecycle.viewmodel.DEFAULT_ARGS_KEY

    /**
     * Returns the handle supplied by the host, otherwise creates one from the
     * restored/default maps in [extras]. When a registry owner and ViewModel key
     * are present, the handle is registered with the owner's registry so it can
     * be restored after process death.
     */
    fun createSavedStateHandle(extras: CreationExtras): SavedStateHandle {
        extras[SAVED_STATE_HANDLE_KEY]?.let { return it }
        val registryOwner = requireNotNull(extras[SAVED_STATE_REGISTRY_OWNER_KEY]) {
            "CreationExtras must have a value by `SAVED_STATE_REGISTRY_OWNER_KEY`"
        }
        val viewModelKey = requireNotNull(extras[ViewModelProvider.VIEW_MODEL_KEY]) {
            "CreationExtras must have a value by `VIEW_MODEL_KEY`"
        }
        val storeOwner = requireNotNull(extras[VIEW_MODEL_STORE_OWNER_KEY]) {
            "CreationExtras must have a value by `VIEW_MODEL_STORE_OWNER_KEY`"
        }
        val controller = SavedStateHandleController.getOrNull(registryOwner)
            ?: SavedStateHandleController.getOrCreate(registryOwner, storeOwner)
        return controller.getOrCreateHandle(viewModelKey, extras[DEFAULT_ARGS_KEY])
    }
}

/** Convenience extension for factories. */
fun CreationExtras.createSavedStateHandle(): SavedStateHandle =
    SavedStateHandleSupport.createSavedStateHandle(this)
