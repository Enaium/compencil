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

package cn.enaium.compencil.runtime

/**
 * Receives the lifecycle of a value returned by remember. Values are notified
 * with onRemembered after a successful composition, or onAbandoned when they
 * leave before that notification. onForgotten runs after a remembered value is
 * removed or replaced.
 */
fun interface RememberObserver {
    fun onForgotten()

    fun onRemembered() {}

    fun onAbandoned() {}
}

/** A detached tree of primitive values, lists and maps suitable for a host to persist. */
typealias SavedState = Map<Any, List<Any?>>

/** Scope passed to a [Saver] save callback. */
fun interface SaverScope {

    /** Returns whether [value] can be represented by the host snapshot. */
    fun canBeSaved(value: Any): Boolean
}

internal object DefaultSaverScope : SaverScope {
    override fun canBeSaved(value: Any): Boolean = when (value) {
        is Boolean, is Char, is String, is Byte, is Short, is Int, is Long, is Float, is Double -> true
        is List<*> -> value.all { it == null || canBeSaved(it) }
        is Map<*, *> -> value.all { (key, item) ->
            (key == null || canBeSaved(key)) && (item == null || canBeSaved(item))
        }
        else -> false
    }
}

/** A null saved value omits this entry. A null restored value requests a fresh initializer. */
class Saver<T : Any, S : Any>(
    val save: SaverScope.(T) -> S?,
    val restore: (S) -> T?,
) {

    /** Saves [value] with the default primitive/list/map capability check. */
    fun saveValue(value: T): S? = with(DefaultSaverScope) { save(value) }
}

/**
 * Builds a saver that stores a list of primitive or nested values.
 *
 * The returned saver uses [Any] as its saved type so it can be passed to
 * [rememberSaveable] without an extra wrapper type.
 */
fun <T : Any, S : Any> listSaver(
    save: SaverScope.(T) -> List<S>,
    restore: (List<S>) -> T?,
): Saver<T, Any> = Saver(
    save = { value -> save.invoke(this, value) },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        val list = saved as? List<S> ?: return@Saver null
        restore(list)
    },
)

/** Builds a saver that stores a string-keyed map of primitive or nested values. */
fun <T : Any, S : Any> mapSaver(
    save: SaverScope.(T) -> Map<String, S>,
    restore: (Map<String, S>) -> T?,
): Saver<T, Any> = Saver(
    save = { value -> save.invoke(this, value) },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        val map = saved as? Map<String, S> ?: return@Saver null
        restore(map)
    },
)

/** Saves a value directly and restores it by type. */
fun <T : Any> autoSaver(): Saver<T, Any> = Saver(
    save = { value -> value },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        saved as? T
    },
)

/** Constructs a detached snapshot, including mutable containers nested inside other values. */
private fun portable(value: Any?): Any? = when (value) {
    null, is Boolean, is Char, is String, is Byte, is Short, is Int, is Long, is Float, is Double -> value
    is List<*> -> value.map(::portable)
    is Map<*, *> -> value.entries.associateTo(LinkedHashMap()) { portable(it.key) to portable(it.value) }
    else -> throw IllegalArgumentException("Supply a Saver for ${value::class.simpleName}")
}

/**
 * Providers run at snapshot time, so edits made since the last composition are included.
 * Independent registrations under one key restore in registration order.
 */
class SaveableStateRegistry(restoredValues: SavedState = emptyMap()) {
    private val restored = LinkedHashMap<Any, ArrayDeque<Any?>>()
    private val providers = LinkedHashMap<Any, MutableList<Registration>>()

    init {
        for ((key, values) in restoredValues) {
            restored[requireNotNull(portable(key))] = ArrayDeque(values.map(::portable))
        }
    }

    /** Restores a host snapshot, merging it over any values supplied at construction. */
    fun restore(state: SavedState) {
        for ((key, values) in state) {
            restored[requireNotNull(portable(key))] = ArrayDeque(values.map(::portable))
        }
    }

    fun consumeRestored(key: Any): Any? {
        val queue = restored[key] ?: return null
        val value = queue.removeFirstOrNull()
        if (queue.isEmpty()) restored.remove(key)
        return value
    }

    fun registerProvider(key: Any, provider: () -> Any?): AutoCloseable = register(key, provider)

    internal fun register(key: Any, provider: () -> Any?): Registration {
        val registration = Registration(key, provider)
        providers.getOrPut(key) { ArrayList(1) }.add(registration)
        return registration
    }

    internal inner class Registration(private val key: Any, val read: () -> Any?) : AutoCloseable {
        var forgotten = false
            private set

        fun leaveComposition(recomposer: Recomposer) {
            if (anchorScope == null) close() else {
                // A child scope can be disposed first while its parent is reconciling.
                // Keep its last provider available to the departing item until apply finishes.
                forgotten = true
                recomposer.runAfterComposition { close() }
            }
        }

        override fun close() {
            val entries = providers[key] ?: return
            if (entries.remove(this) && entries.isEmpty()) providers.remove(key)
        }
    }

    fun performSave(): SavedState = capture(leaving = false)

    internal fun capture(leaving: Boolean): SavedState {
        val snapshot = LinkedHashMap<Any, List<Any?>>()
        val observer = SnapshotObservation.readObserver
        SnapshotObservation.readObserver = null
        try {
            for ((key, entries) in providers) {
                val values = ArrayList<Any?>(entries.size)
                for (entry in entries) {
                    if (leaving || !entry.forgotten) values.add(portable(entry.read()))
                }
                restored[key]?.forEach { values.add(portable(it)) }
                if (values.any { it != null }) snapshot[requireNotNull(portable(key))] = values
            }
            for ((key, values) in restored) {
                if (key !in providers && values.isNotEmpty()) snapshot[requireNotNull(portable(key))] = values.map(::portable)
            }
        } finally {
            SnapshotObservation.readObserver = observer
        }
        return snapshot
    }

    // A holder resets the address at its own boundary so a grid cell can move to another row.
    internal var anchorDepth = 0
    internal var anchorScope: RecomposeScope? = null
    internal var anchorGroupDepth = 0

    internal fun position(composer: Composer, explicit: String?): Any {
        val nodes = LocalSaveableStatePath.current().drop(anchorDepth)
        if (explicit != null) return listOf(nodes, "named", explicit)
        val group = composer.saveablePosition()
        val position = if (composer.scope.isInRestartGroupOf(anchorScope)) group.drop(anchorGroupDepth) else group
        return listOf(nodes, "slot", position)
    }
}

val LocalSaveableStateRegistry = staticCompositionLocalOf<SaveableStateRegistry?> { null }

/** Hosts provide the keyed path of the currently emitting node, evaluated only when saving a slot. */
val LocalSaveableStatePath = staticCompositionLocalOf<() -> List<Any?>> { { emptyList() } }

private val defaultSaver = Saver<Any, List<Any?>>(
    save = { value ->
        when (value) {
            is MutableIntState -> listOf("int", value.intValue)
            is MutableLongState -> listOf("long", value.longValue)
            is MutableFloatState -> listOf("float", value.floatValue)
            is MutableDoubleState -> listOf("double", value.doubleValue)
            is MutableState<*> -> listOf("state", savedMutationPolicy(value), value.value)
            is SnapshotStateList<*> -> listOf("mutableList", value.toList())
            is SnapshotStateMap<*, *> -> listOf("mutableMap", value.entries.map { listOf(it.key, it.value) })
            is SnapshotStateSet<*> -> listOf("mutableSet", value.toList())
            else -> listOf("value", value)
        }
    },
    restore = { saved ->
        when (saved.first()) {
            "int" -> mutableIntStateOf(saved[1] as Int)
            "long" -> mutableLongStateOf(saved[1] as Long)
            "float" -> mutableFloatStateOf(saved[1] as Float)
            "double" -> mutableDoubleStateOf(saved[1] as Double)
            "state" -> mutableStateOf(saved[2], restoredMutationPolicy(saved[1] as String))
            "mutableList" -> (saved[1] as List<*>).toMutableStateList()
            "mutableSet" -> (saved[1] as List<*>).toMutableStateSet()
            "mutableMap" -> {
                val map = LinkedHashMap<Any?, Any?>()
                for (entry in saved[1] as List<*>) {
                    val pair = entry as List<*>
                    map[pair[0]] = pair[1]
                }
                map.toMutableStateMap()
            }
            "value" -> saved[1]
            else -> null
        }
    },
)

@Suppress("UNCHECKED_CAST")
@Composable
fun <T : Any> rememberSaveable(vararg inputs: Any?, key: String? = null, init: () -> T): T =
    rememberSaveable(*inputs, saver = defaultSaver as Saver<T, List<Any?>>, key = key, init = init)

@Composable
fun <T : Any, S : Any> rememberSaveable(
    vararg inputs: Any?,
    saver: Saver<T, S>,
    key: String? = null,
    init: () -> T,
): T {
    val registry = LocalSaveableStateRegistry.current ?: return remember(*inputs, calculation = init)
    val composer = currentComposer
    val entry = remember(registry, key) {
        val address = registry.position(composer, key)
        @Suppress("UNCHECKED_CAST")
        val restored = registry.consumeRestored(address) as S?
        SaveableEntry(restored?.let(saver.restore) ?: init(), inputs, saver, registry, address, composer.scope.recomposer)
    }
    if (!entry.inputs.contentEquals(inputs)) {
        entry.value = init()
        entry.inputs = inputs
    }
    entry.saver = saver
    return entry.value
}

private class SaveableEntry<T : Any, S : Any>(
    var value: T,
    var inputs: Array<out Any?>,
    var saver: Saver<T, S>,
    registry: SaveableStateRegistry,
    address: Any,
    private val recomposer: Recomposer,
) : RememberObserver {
    private val registration = registry.register(address) { this.saver.saveValue(this.value) }
    override fun onForgotten() = registration.leaveComposition(recomposer)
}

/** Retains the saveable values of a keyed subtree while its UI nodes and effects are disposed. */
@Stable
class SaveableStateHolder internal constructor(restored: Map<Any, SavedState> = emptyMap()) {
    private val inactive = restored.toMutableMap()
    private val active = HashMap<Any, Session>()

    private inner class Session(val key: Any, val registry: SaveableStateRegistry) : RememberObserver {
        var retain = true
        var closed = false
        override fun onForgotten() {
            if (closed) return
            closed = true
            if (active[key] !== this) return
            active.remove(key)
            if (retain) {
                val saved = registry.capture(leaving = true)
                if (saved.isNotEmpty()) inactive[key] = saved
            }
        }
    }

    @NonRestartableComposable
    @Composable
    fun SaveableStateProvider(key: Any, content: @Composable () -> Unit) {
        val session = remember(this, key) {
            val previous = active[key]
            val values = previous?.takeIf { it.retain }?.registry?.capture(leaving = true)
                ?: inactive.remove(key).orEmpty()
            val registry = SaveableStateRegistry(values)
            val composer = currentComposer
            registry.anchorDepth = LocalSaveableStatePath.current().size
            registry.anchorScope = composer.scope
            Session(key, registry).also { next ->
                active[key] = next
                if (previous != null) composer.scope.recomposer.runAfterComposition {
                    check(previous.closed) { "Two visible SaveableStateProviders share key $key" }
                }
            }
        }
        cn.enaium.compencil.runtime.key(session) {
            if (session.registry.anchorGroupDepth == 0) {
                session.registry.anchorGroupDepth = currentComposer.saveablePosition().size - 1
            }
            CompositionLocalProvider(LocalSaveableStateRegistry provides session.registry, content = content)
        }
    }

    /** Discards the snapshot, including one that would otherwise be saved on the next disposal. */
    fun removeState(key: Any) {
        inactive.remove(key)
        active[key]?.retain = false
    }

    internal fun snapshot(): Map<Any, SavedState> = buildMap {
        putAll(inactive)
        for ((key, session) in active) {
            if (session.retain) {
                val values = session.registry.performSave()
                if (values.isNotEmpty()) put(key, values)
            }
        }
    }
}

private val holderSaver = Saver<SaveableStateHolder, Map<Any, SavedState>>(
    save = { value -> value.snapshot() },
    restore = ::SaveableStateHolder,
)

@Composable
fun rememberSaveableStateHolder(): SaveableStateHolder = rememberSaveable(saver = holderSaver) { SaveableStateHolder() }
