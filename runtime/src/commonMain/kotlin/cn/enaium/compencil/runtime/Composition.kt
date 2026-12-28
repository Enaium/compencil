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

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlin.concurrent.Volatile

/**
 * Marks a function as participating in the composition.
 *
 * The compiler plugin groups calls within the current restart scope. A scope
 * re-executes when one of the snapshot states it read changes.
 */
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.TYPE,
)
@Retention(AnnotationRetention.BINARY)
annotation class Composable

internal class RememberSlot(
    val keyCount: Int,
    val key1: Any?,
    val key2: Any?,
    val key3: Any?,
    val keys: List<Any?>?,
    var value: Any?,
    var pendingRemembered: Boolean = false,
    var remembered: Boolean = false,
    var forgotten: Boolean = false,
)

internal class PendingSite(
    val site: String,
    val position: Int,
    val entry: SiteEntry,
)

/**
 * Tracks repeated executions of one source call site. Positions are assigned
 * when a group opens, even if its body never materializes a slot table, so a
 * later occurrence cannot reuse an earlier occurrence's state.
 */
internal class SiteEntry(val site: String) {
    var first: SlotTable? = null
    private var more: ArrayList<SlotTable?>? = null
    var visited = 0

    fun nextPosition(): Int = visited++

    fun tableAt(position: Int, create: Boolean): SlotTable? {
        if (position == 0) {
            var table = first
            if (table == null && create) {
                table = SlotTable("call", site, 0)
                first = table
            }
            return table
        }
        val index = position - 1
        var list = more
        if (list == null) {
            if (!create) return null
            list = ArrayList<SlotTable?>(2)
            more = list
        }
        if (index >= list.size) {
            if (!create) return null
            while (list.size <= index) list.add(null)
        }
        var table = list[index]
        if (table == null && create) {
            table = SlotTable("call", site, position)
            list[index] = table
        }
        return table
    }

    fun reset() {
        visited = 0
    }

    fun disposeAll() {
        first?.dispose()
        first = null
        more?.forEach { it?.dispose() }
        more = null
    }

    fun finishPass(): Boolean {
        if (visited == 0) {
            disposeAll()
            return false
        }
        if (visited == 1) {
            more?.forEach { it?.dispose() }
            more = null
        } else {
            val list = more
            if (list != null) {
                val keep = visited - 1
                for (i in list.size - 1 downTo keep) {
                    list[i]?.dispose()
                }
                while (list.size > keep) list.removeAt(list.size - 1)
                if (list.isEmpty()) more = null
            }
        }
        first?.finishPass()
        more?.forEach { it?.finishPass() }
        return true
    }
}

internal class SlotTable internal constructor(
    private val addressKind: String? = null,
    private val addressKey: Any? = null,
    private val addressPosition: Int = -1,
) {

    private var addressCache: List<Any?>? = if (addressKind == null) emptyList() else null

    internal val address: List<Any?>
        get() {
            addressCache?.let { return it }
            val built = if (addressPosition >= 0) {
                listOf("call", addressKey, addressPosition)
            } else {
                listOf(addressKind ?: "site", addressKey)
            }
            addressCache = built
            return built
        }

    internal var slots: ArrayList<RememberSlot?>? = null

    internal var index = 0

    private var keyed: MutableMap<Any, SlotTable>? = null
    private var usedKeys: MutableSet<Any>? = null

    private var siteEntries: ArrayList<SiteEntry>? = null
    private var siteMap: HashMap<String, SiteEntry>? = null

    internal fun reset() {
        index = 0
        usedKeys?.clear()
        siteEntries?.let { entries ->
            for (i in entries.indices) entries[i].reset()
        }
    }

    // An explicit key is a list. Its source-site namespace is a string. Repeated
    // entries at one site share that namespace so reordered keys retain their slots.
    internal fun useKey(key: Any): SlotTable {
        val keys = usedKeys ?: HashSet<Any>().also { usedKeys = it }
        val firstVisit = keys.add(key)
        val groups = keyed ?: LinkedHashMap<Any, SlotTable>().also { keyed = it }
        var table = groups[key]
        if (table == null) {
            table = SlotTable(if (key is String) "site" else "key", key)
            groups[key] = table
        }
        if (firstVisit) table.reset()
        return table
    }

    private fun siteEntry(site: String): SiteEntry {
        val entries = siteEntries ?: ArrayList<SiteEntry>(2).also { siteEntries = it }
        val map = siteMap
        if (map != null) {
            map[site]?.let { return it }
            val created = SiteEntry(site)
            map[site] = created
            entries.add(created)
            return created
        }
        for (i in entries.indices) {
            val candidate = entries[i]
            if (candidate.site === site || candidate.site == site) return candidate
        }
        val created = SiteEntry(site)
        entries.add(created)
        if (entries.size > 8) {
            val promoted = HashMap<String, SiteEntry>(entries.size * 2)
            for (e in entries) promoted[e.site] = e
            siteMap = promoted
        }
        return created
    }

    fun beginSite(site: String): PendingSite {
        val entry = siteEntry(site)
        return PendingSite(site, entry.nextPosition(), entry)
    }

    fun tableFor(pending: PendingSite): SlotTable =
        checkNotNull(pending.entry.tableAt(pending.position, create = true))

    fun skipSite(pending: PendingSite) {
        pending.entry.tableAt(pending.position, create = false)?.reset()
    }

    private fun forgetFrom(position: Int) {
        val table = slots ?: return
        if (position >= table.size) return
        // A saveable provider may own values in later slots of this same table.
        for (i in position until table.size) table.set(i, null)?.forget()
        table.subList(position, table.size).clear()
    }

    fun dispose() {
        forgetFrom(0)
        keyed?.values?.forEach { it.dispose() }
        keyed = null
        usedKeys = null
        siteEntries?.let { entries ->
            for (i in entries.indices) entries[i].disposeAll()
        }
        siteEntries = null
        siteMap = null
        slots = null
    }

    internal fun finishPass() {
        forgetFrom(index)
        keyed?.let { groups ->
            val live = usedKeys!!
            val iterator = groups.entries.iterator()
            while (iterator.hasNext()) {
                val (key, table) = iterator.next()
                if (key !in live) {
                    iterator.remove()
                    table.dispose()
                } else {
                    table.finishPass()
                }
            }
        }
        siteEntries?.let { entries ->
            var write = 0
            for (read in entries.indices) {
                val entry = entries[read]
                if (entry.finishPass()) {
                    if (write != read) entries[write] = entry
                    write++
                } else {
                    siteMap?.remove(entry.site)
                }
            }
            while (entries.size > write) entries.removeAt(entries.lastIndex)
        }
    }
}

private fun RememberSlot.forget() {
    if (forgotten) return
    forgotten = true
    val observer = value as? RememberObserver ?: return
    if (pendingRemembered) {
        pendingRemembered = false
        observer.onAbandoned()
    } else if (remembered) {
        remembered = false
        observer.onForgotten()
    }
}

/**
 * The slot storage and execution context for one composable call.
 *
 * Components create a [Composer] through [RecomposeScope.execute]; user code
 * interacts with it through [remember], [key], and the effect helpers.
 */
class Composer internal constructor(
    internal val scope: RecomposeScope,
) {

    private val tables = ArrayList<SlotTable>(4)
    private val pendingObservers = ArrayList<RememberSlot>(2)
    private var topTable: SlotTable
    private val pendingSites = ArrayList<PendingSite>(2)
    private val groupMaterialized = ArrayList<Boolean>(8)

    init {
        val root = scope.slots
        tables.add(root)
        topTable = root
    }

    internal val currentTable: SlotTable get() = topTable

    /**
     * Materializes call groups opened since the last slot use. Leaf composables
     * that neither remember nor contain nested composables never allocate a
     * [SlotTable], which keeps first composition and leaf traversal cheap.
     */
    private fun ensureTable() {
        val count = pendingSites.size
        if (count == 0) return
        val firstFrame = groupMaterialized.size - count
        for (i in 0 until count) {
            val next = topTable.tableFor(pendingSites[i])
            next.reset()
            tables.add(next)
            topTable = next
        }
        for (i in firstFrame until groupMaterialized.size) groupMaterialized[i] = true
        pendingSites.clear()
    }

    /**
     * Returns the value stored at the current slot, or calculates and stores a
     * new one. Slots are positional and reused across recompositions.
     */
    fun <T> remember(calculation: () -> T): T = rememberFixed(0, null, null, null, calculation)

    /** Fixed-key overloads avoid a vararg array and key list on the hot path. */
    fun <T> remember(key1: Any?, calculation: () -> T): T =
        rememberFixed(1, key1, null, null, calculation)

    fun <T> remember(key1: Any?, key2: Any?, calculation: () -> T): T =
        rememberFixed(2, key1, key2, null, calculation)

    fun <T> remember(key1: Any?, key2: Any?, key3: Any?, calculation: () -> T): T =
        rememberFixed(3, key1, key2, key3, calculation)

    /** Like [remember], but recalculates when any key changes. */
    fun <T> remember(vararg keys: Any?, calculation: () -> T): T =
        rememberInternal(keys.toList(), calculation)

    private fun <T> rememberFixed(
        keyCount: Int,
        key1: Any?,
        key2: Any?,
        key3: Any?,
        calculation: () -> T,
    ): T {
        if (pendingSites.isNotEmpty()) ensureTable()
        val table = topTable
        val position = table.index
        val slots = table.slots
        val existing = if (slots != null && position < slots.size) slots[position] else null
        if (existing != null && !existing.forgotten && existing.keyCount == keyCount && existing.keys == null) {
            val same = when (keyCount) {
                0 -> true
                1 -> existing.key1 == key1
                2 -> existing.key1 == key1 && existing.key2 == key2
                else -> existing.key1 == key1 && existing.key2 == key2 && existing.key3 == key3
            }
            if (same) {
                table.index = position + 1
                @Suppress("UNCHECKED_CAST")
                return existing.value as T
            }
        }
        val value = calculation()
        val slot = RememberSlot(keyCount, key1, key2, key3, null, value)
        storeSlot(position, slot, existing)
        return value
    }

    private fun <T> rememberInternal(keys: List<Any?>?, calculation: () -> T): T {
        if (pendingSites.isNotEmpty()) ensureTable()
        val table = topTable
        val position = table.index
        val slots = table.slots
        val existing = if (slots != null && position < slots.size) slots[position] else null
        if (existing != null && !existing.forgotten && existing.keyCount == -1 && existing.keys == keys) {
            table.index = position + 1
            @Suppress("UNCHECKED_CAST")
            return existing.value as T
        }
        val value = calculation()
        val slot = RememberSlot(-1, null, null, null, keys, value)
        storeSlot(position, slot, existing)
        return value
    }

    /**
     * Compose-compatible change check for a single value. Returns true on the
     * first call and whenever the value differs from the previous pass.
     */
    fun changed(value: Any?): Boolean = changed(value, 0)

    /**
     * Compose-compatible change check keyed by [key]. The key selects the slot
     * namespace when multiple changed checks share one group.
     */
    fun changed(value: Any?, key: Int): Boolean {
        val holder = remember(key) { ChangedValue(value) }
        if (holder.first) {
            holder.first = false
            holder.value = value
            return true
        }
        if (holder.value == value) return false
        holder.value = value
        return true
    }

    /** Opens a keyed group for manually written Compose-style runtime code. */
    fun startGroup(key: Int) {
        pushKey(listOf(key))
    }

    /** Opens a keyed group with an additional data key. */
    fun startGroup(key: Int, dataKey: Any?) {
        pushKey(listOf(key, dataKey))
    }

    /** Closes the group opened by [startGroup]. */
    fun endGroup() {
        popKey()
    }

    /** Compose-compatible alias for [startGroup]. */
    fun startReplaceableGroup(key: Int) = startGroup(key)

    /** Compose-compatible alias for [endGroup]. */
    fun endReplaceableGroup() = endGroup()

    /** Opens a movable group keyed by [key] and [dataKey]. */
    fun startMovableGroup(key: Int, dataKey: Any?) {
        pushKey(listOf(key, dataKey))
    }

    /** Closes the group opened by [startMovableGroup]. */
    fun endMovableGroup() = endGroup()

    private fun storeSlot(position: Int, slot: RememberSlot, existing: RememberSlot?) {
        val table = topTable
        val slots = table.slots ?: ArrayList<RememberSlot?>(8).also { table.slots = it }
        if (position < slots.size) {
            slots[position] = slot
            existing?.forget()
        } else {
            slots.add(slot)
        }
        if (slot.value is RememberObserver) {
            slot.pendingRemembered = true
            pendingObservers.add(slot)
        }
        table.index = position + 1
    }

    /** Delivers onRemembered after the current composition pass has applied. */
    internal fun notifyRemembered() {
        if (pendingObservers.isEmpty()) return
        val pending = pendingObservers.toList()
        pendingObservers.clear()
        for (slot in pending) {
            if (!slot.pendingRemembered || slot.forgotten) continue
            slot.pendingRemembered = false
            slot.remembered = true
            (slot.value as? RememberObserver)?.onRemembered()
        }
    }

    /** Abandons values remembered during a composition that failed or was cancelled. */
    internal fun abandonPendingObservers() {
        if (pendingObservers.isEmpty()) return
        val pending = pendingObservers.toList()
        pendingObservers.clear()
        for (slot in pending) {
            if (!slot.pendingRemembered) continue
            slot.pendingRemembered = false
            if (!slot.forgotten) {
                slot.forgotten = true
                (slot.value as? RememberObserver)?.onAbandoned()
            }
        }
    }

    internal fun pushKey(key: List<Any?>) {
        if (pendingSites.isNotEmpty()) ensureTable()
        val next = topTable.useKey(key)
        tables.add(next)
        topTable = next
    }

    internal fun popKey() {
        tables.removeAt(tables.lastIndex)
        topTable = tables[tables.lastIndex]
    }

    /** The id of the currently executing recomposition pass of this scope. */
    internal val passId: Int get() = scope.passId

    /** Pushes an externally owned slot table, used by movable content. */
    internal fun pushMovableTable(table: SlotTable) {
        if (pendingSites.isNotEmpty()) ensureTable()
        tables.add(table)
        topTable = table
    }

    /** Pops a table pushed by [pushMovableTable]. */
    internal fun popMovableTable() {
        tables.removeAt(tables.lastIndex)
        topTable = tables[tables.lastIndex]
    }

    /** Opens the next occurrence of a source call site in the current group. */
    fun startCallGroup(site: String) {
        // A nested group makes its parent non-leaf, so materialize the parent
        // before assigning the child's occurrence to the parent's table.
        if (pendingSites.isNotEmpty()) ensureTable()
        pendingSites.add(topTable.beginSite(site))
        groupMaterialized.add(false)
    }

    /** Opens the shared source namespace containing this site's explicit keys. */
    fun startMovableCallGroup(site: String) {
        if (pendingSites.isNotEmpty()) ensureTable()
        val next = topTable.useKey(site)
        tables.add(next)
        topTable = next
        groupMaterialized.add(true)
    }

    /** Balances [startCallGroup], including exceptional and non-local exits. */
    fun endCallGroup() {
        if (groupMaterialized.isEmpty()) {
            popKey()
            return
        }
        val materialized = groupMaterialized.removeAt(groupMaterialized.lastIndex)
        if (materialized) {
            tables.removeAt(tables.lastIndex)
            topTable = tables[tables.lastIndex]
        } else {
            val pending = pendingSites.removeAt(pendingSites.lastIndex)
            topTable.skipSite(pending)
        }
    }

    /** Whether this host can retain the output of a skipped compiler group. */
    val canRestartCalls: Boolean get() = scope.allowChildRestarts || scope.emissionTracker != null

    /**
     * Compiler entry point for a restartable Unit body whose parameters are
     * stable. Kept as the sole overload named `restartCall` so compiler
     * plugins released before input-policy support keep resolving it.
     */
    fun restartCall(function: String, inputs: Array<out Any?>, body: (Composer) -> Unit) =
        restartCallWithInputMatching(function, inputs, true, body)

    /**
     * Compiler entry point for a Unit body. Unstable parameter types pass
     * [skipWhenInputsUnchanged] as false so the body still owns a restart scope
     * but reruns whenever its parent recomposes.
     */
    fun restartCallWithInputMatching(
        function: String,
        inputs: Array<out Any?>,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        val tracker = scope.emissionTracker
        val holder = remember(function) {
            val child = scope.recomposer.createHeadlessScope()
            child.parentPosition = saveablePosition()
            child.restartParent = scope
            RestartCall(child)
        }
        val child = holder.scope
        val locals = ActiveComposition.locals
        val unchanged = skipWhenInputsUnchanged && child.emissionTracker === tracker &&
            !child.firstComposition && !child.scheduled &&
            holder.inputs?.contentEquals(inputs) == true && child.locals.sameDynamicBindings(locals)
        if (unchanged) {
            if (!child.locals.sameAllBindings(locals)) child.locals = locals
            if (tracker == null || holder.emissions?.let(tracker::replay) == true) return
        }

        val start = tracker?.begin() ?: 0
        holder.emissions = null
        child.emissionTracker = tracker
        child.update({ body(currentComposer) }, locals)
        child.recomposeNow()
        holder.emissions = tracker?.finish(start)
        holder.inputs = inputs
    }

    internal fun saveablePosition(): List<Any?> {
        if (pendingSites.isNotEmpty()) ensureTable()
        return buildList {
            addAll(scope.parentPosition)
            for (i in 1 until tables.size) addAll(tables[i].address)
            add(topTable.index)
        }
    }

    internal fun finishPass() {
        scope.slots.finishPass()
    }
}

private class ChangedValue(var value: Any?, var first: Boolean = true)

private class RestartCall(val scope: RecomposeScope) : RememberObserver {
    var inputs: Array<out Any?>? = null
    var emissions: Any? = null
    override fun onForgotten() = scope.dispose()
}

private fun CompositionLocalContext.sameAllBindings(other: CompositionLocalContext): Boolean =
    this === other || values.size == other.values.size && values.all { (key, value) ->
        other.values.containsKey(key) && other.values[key] == value
    }

/** Captures and replays the emitted siblings of a compiler-generated restart group. */
interface CompositionEmissionTracker {
    fun begin(): Int
    fun finish(start: Int): Any

    /** Advances the host cursor on success. A mismatch must leave the cursor in place. */
    fun replay(token: Any): Boolean
}

/**
 * Whether a composition pass is currently executing on this thread. Retained UI
 * hosts use this to run child content inline under the active composer and
 * avoid allocating a separate recomposition scope for every layout node.
 */
fun isComposingInline(): Boolean = ActiveComposition.composer != null

/**
 * Runs [block] with [locals] installed as the active composition locals, then
 * restores the previous locals. Used together with [composeInline].
 */
fun composeInlineWithLocals(locals: CompositionLocalContext, block: @Composable () -> Unit) {
    val previous = ActiveComposition.locals
    ActiveComposition.locals = locals
    try {
        block()
    } finally {
        ActiveComposition.locals = previous
    }
}

internal object ActiveComposition {

    var composer: Composer?
        get() = runtimeThreadContext().composer
        set(value) {
            runtimeThreadContext().composer = value
        }

    var locals: CompositionLocalContext
        get() = runtimeThreadContext().locals
        set(value) {
            runtimeThreadContext().locals = value
        }

    val current: Composer
        get() = composer ?: error("Composition functions can only be called while composing")
}

/** The composer for the composition currently executing. */
val currentComposer: Composer
    get() = ActiveComposition.current

/**
 * A stable hash for the current composition call site.
 *
 * The value is derived from the runtime's group addresses and the current slot
 * position, so two compositions with the same structure resolve the same key.
 */
@Composable
fun currentCompositeKeyHashCode(): Int = currentComposer.saveablePosition().hashCode()

/**
 * Remembers [calculation]'s result across recompositions of the current scope.
 */
@Composable
fun <T> remember(calculation: () -> T): T = currentComposer.remember(calculation)

/**
 * Remembers [calculation]'s result and recalculates it when a key changes.
 */
@Composable
fun <T> remember(key1: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, calculation = calculation)

@Composable
fun <T> remember(key1: Any?, key2: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, key2, calculation = calculation)

@Composable
fun <T> remember(key1: Any?, key2: Any?, key3: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, key2, key3, calculation = calculation)

@Composable
fun <T> remember(vararg keys: Any?, calculation: () -> T): T =
    currentComposer.remember(*keys, calculation = calculation)

/**
 * Groups remembers and effects under [keys]. Effects with the same keys are
 * reused; changing the keys replaces the group on the next composition.
 */
@NonRestartableComposable
@Composable
fun key(vararg keys: Any?, content: @Composable () -> Unit) {
    val composer = currentComposer
    composer.pushKey(keys.toList())
    try {
        content()
    } finally {
        composer.popKey()
    }
}

/**
 * Updates a [State] with [newValue] on every composition without restarting the
 * composition, so long-lived effects can read the latest value.
 */
@Composable
fun <T> rememberUpdatedState(newValue: T): State<T> {
    val state = remember { mutableStateOf(newValue) }
    state.value = newValue
    return state
}

/**
 * A handle to a scheduled restart of a composable scope.
 */
class RecomposeScope internal constructor(
    internal val recomposer: Recomposer,
    content: @Composable () -> Unit = {},
) {

    internal val slots = SlotTable()

    internal var content: @Composable () -> Unit = content

    internal var locals: CompositionLocalContext = CompositionLocalContext.Empty

    internal var allowChildRestarts = false
    internal var parentPosition: List<Any?> = emptyList()
    internal var restartParent: RecomposeScope? = null
    internal var order: Long = 0L
    private var readBuffer: HashSet<Any>? = null
    private var writtenBuffer: HashSet<Any>? = null
    private var previousWriteObserver: ((Any) -> Unit)? = null
    private val readObserver: (Any) -> Unit = { state ->
        val buffer = readBuffer ?: HashSet<Any>(4).also { readBuffer = it }
        buffer.add(state)
    }
    private val writeObserver: (Any) -> Unit = { state ->
        val buffer = writtenBuffer ?: HashSet<Any>(4).also { writtenBuffer = it }
        buffer.add(state)
        previousWriteObserver?.invoke(state)
    }

    internal fun isInRestartGroupOf(ancestor: RecomposeScope?): Boolean {
        var cursor: RecomposeScope? = this
        while (cursor != null) {
            if (cursor === ancestor) return true
            cursor = cursor.restartParent
        }
        return false
    }

    /** Set by retained UI hosts on the scopes that establish an emission cursor. */
    var emissionTracker: CompositionEmissionTracker? = null

    @Volatile
    internal var readStates: Set<Any> = emptySet()

    @Volatile
    internal var scheduled = false

    internal var wavePending = false

    internal var deferred = false

    @Volatile
    internal var disposed = false

    internal var firstComposition = true

    internal var passId: Int = 0
    private var composer: Composer? = null

    /** Invoked after this scope's content runs successfully. */
    var onComposed: (() -> Unit)? = null

    /** Invoked when this scope is permanently removed from the composition. */
    var onDisposed: (() -> Unit)? = null

    val isDisposed: Boolean get() = disposed

    /** Replaces the content lambda executed by this scope. */
    fun update(content: @Composable () -> Unit, locals: CompositionLocalContext) {
        this.content = content
        this.locals = locals
    }

    /** Marks the scope as needing recomposition on the next frame. */
    fun invalidate() {
        if (disposed) return
        val parent = restartParent
        if (emissionTracker != null && parent != null) {
            if (!scheduled) {
                scheduled = true
                parent.invalidate()
            }
        } else {
            recomposer.schedule(this)
        }
    }

    /** Executes the scope immediately, whether or not it was invalidated. */
    fun recomposeNow() {
        if (disposed) return
        if (scheduled) recomposer.unschedule(this)
        execute()
    }

    /**
     * Defers a pending recomposition until the host refreshes this scope's
     * content lambda. Returns true when the scope is deferred.
     */
    fun deferUntilContentUpdate(): Boolean = recomposer.deferRecomposition(this)

    internal fun execute() {
        if (disposed) return
        scheduled = false
        wavePending = false
        if (deferred) {
            deferred = false
            recomposer.removeDeferred(this)
        }
        val previousComposer = ActiveComposition.composer
        val previousLocals = ActiveComposition.locals
        val previousReadObserver = SnapshotObservation.readObserver
        val previousWriteObserver = SnapshotObservation.writeObserver
        val composer = this.composer ?: Composer(this).also { this.composer = it }
        readBuffer?.clear()
        writtenBuffer?.clear()
        this.previousWriteObserver = previousWriteObserver
        passId++
        slots.reset()
        ActiveComposition.composer = composer
        ActiveComposition.locals = locals
        SnapshotObservation.readObserver = readObserver
        SnapshotObservation.writeObserver = writeObserver
        var rememberSettled = false
        try {
            firstComposition = true
            content()
            composer.finishPass()
            composer.notifyRemembered()
            rememberSettled = true
            val reads = readBuffer
            val writes = writtenBuffer
            val previousReads = readStates
            val nextReads = when {
                reads == null || reads.isEmpty() -> emptySet()
                previousReads.size == reads.size && reads.containsAll(previousReads) -> previousReads
                else -> HashSet(reads)
            }
            readStates = nextReads
            if (previousReads !== nextReads) recomposer.updateScopeReads(this, previousReads, nextReads)
            val unstable = writes != null && writes.isNotEmpty() && reads != null &&
                writes.any { it in reads }
            onComposed?.invoke()
            firstComposition = false
            if (unstable) invalidate()
        } finally {
            if (!rememberSettled) composer.abandonPendingObservers()
            this.previousWriteObserver = null
            SnapshotObservation.readObserver = previousReadObserver
            SnapshotObservation.writeObserver = previousWriteObserver
            ActiveComposition.locals = previousLocals
            ActiveComposition.composer = previousComposer
        }
    }

    /** Permanently disposes this scope and all effects owned by it. */
    fun dispose() {
        if (disposed) return
        disposed = true
        recomposer.removeScopeReads(this)
        recomposer.unregister(this)
        readBuffer = null
        writtenBuffer = null
        slots.dispose()
        onDisposed?.invoke()
        onDisposed = null
        onComposed = null
        content = {}
    }

    internal fun containsRead(state: Any): Boolean = readStates.contains(state)

}

private val ScopeOrder = Comparator<RecomposeScope> { left, right -> left.order.compareTo(right.order) }

/**
 * Coordinates invalidations, recomposition, and frame delivery.
 *
 * A recomposer must be driven from a single UI thread. The platform loop calls
 * [sendFrame] once per frame; layout and drawing then consume the resulting
 * node tree.
 */
class Recomposer(
    val frameClock: BroadcastFrameClock = BroadcastFrameClock(),
    private val effectDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
) : AutoCloseable {

    /** Lifecycle states of a [Recomposer], matching Compose's state machine names. */
    enum class State {
        ShutDown,
        ShuttingDown,
        Inactive,
        InactivePendingWork,
        Idle,
        PendingWork,
    }

    private val stateFlow = MutableStateFlow(State.Inactive)

    /** Observable recomposer state for hosts that coordinate frame delivery. */
    val state: StateFlow<State> get() = stateFlow

    val effectCoroutineContext: CoroutineContext get() = effectScope.coroutineContext

    private val rootJob = SupervisorJob()

    internal val effectScope: CoroutineScope =
        CoroutineScope(rootJob + effectDispatcher + frameClock)

    private val lock = reentrantLock()

    private val activeScopes = LinkedHashSet<RecomposeScope>()

    /** Reverse index from observed state objects to the scopes that read them. */
    private val stateScopes = HashMap<Any, ArrayList<RecomposeScope>>()

    private val invalidScopes = LinkedHashSet<RecomposeScope>()

    private val deferredScopes = LinkedHashSet<RecomposeScope>()

    private var nextScopeOrder: Long = 0L

    private val afterComposition = ArrayList<() -> Unit>()

    private val writeObserver = Snapshot.addWriteObserver { state ->
        invalidateScopesFor(state)
    }

    @Volatile
    private var closed = false

    val hasPendingWork: Boolean
        get() = lock.withLock {
            invalidScopes.isNotEmpty() || afterComposition.isNotEmpty() || deferredScopes.isNotEmpty()
        } || frameClock.hasAwaiters()

    private fun updateState() {
        val active = lock.withLock { activeScopes.isNotEmpty() }
        val pending = hasPendingWork
        val next = when {
            closed -> State.ShutDown
            pending && active -> State.PendingWork
            pending -> State.InactivePendingWork
            active -> State.Idle
            else -> State.Inactive
        }
        stateFlow.value = next
    }

    /** Creates a restart scope owned by this recomposer. */
    fun createScope(content: @Composable () -> Unit = {}): RecomposeScope {
        val scope = RecomposeScope(this, content)
        lock.withLock {
            scope.order = nextScopeOrder++
            activeScopes.add(scope)
        }
        updateState()
        return scope
    }

    /**
     * Creates a controlled composition whose content is installed immediately.
     * When [parentContext] is supplied, its root composition locals are visible
     * to the new composition.
     */
    fun createComposition(content: @Composable () -> Unit): ControlledComposition =
        createComposition(content, parentContext = null)

    fun createComposition(
        content: @Composable () -> Unit,
        parentContext: CompositionContext?,
    ): ControlledComposition {
        val composition = Composition(
            recomposer = this,
            parentContext = parentContext,
        )
        composition.setContent(content)
        return composition
    }

    /**
     * Drives recomposition until the recomposer is closed. Each iteration waits
     * for the next [frameClock] frame and sends it through [sendFrame], so a
     * host can either own the loop or delegate it to this coroutine.
     */
    suspend fun runRecomposeAndApplyChanges() {
        while (!closed) {
            val frameTimeNanos = frameClock.withFrameNanos { it }
            if (closed) break
            sendFrame(frameTimeNanos)
        }
    }

    /**
     * Creates a scope for a host with no positional UI emission cursor. The
     * compiler can restart its scalar-input Unit children independently and
     * skip them when their parameters, observed state and locals are unchanged.
     * Retained UI hosts install a [CompositionEmissionTracker] on [createScope].
     */
    fun createHeadlessScope(content: @Composable () -> Unit = {}): RecomposeScope =
        createScope(content).also { it.allowChildRestarts = true }

    internal fun schedule(scope: RecomposeScope) {
        if (closed || scope.disposed || scope.deferred) return
        var changed = false
        lock.withLock {
            if (!scope.scheduled) {
                scope.scheduled = true
                invalidScopes.add(scope)
                changed = true
            }
        }
        if (changed) updateState()
    }

    internal fun deferRecomposition(scope: RecomposeScope): Boolean {
        var deferred = false
        lock.withLock {
            if (closed || scope.disposed) return false
            if (scope.deferred) return true
            if (!scope.scheduled && !scope.wavePending) return false
            invalidScopes.remove(scope)
            scope.scheduled = false
            scope.deferred = true
            deferredScopes.add(scope)
            deferred = true
        }
        if (deferred) updateState()
        return deferred
    }

    internal fun removeDeferred(scope: RecomposeScope) {
        lock.withLock { deferredScopes.remove(scope) }
    }

    /** Re-executes scopes deferred until their hosted content was refreshed. */
    fun flushDeferred(): Boolean {
        val pending = lock.withLock {
            if (deferredScopes.isEmpty()) return false
            deferredScopes.toList().also { deferredScopes.clear() }
        }
        val ordered = if (pending.size > 1) pending.sortedWith(ScopeOrder) else pending
        var recomposed = false
        try {
            for (scope in ordered) {
                if (!scope.disposed && scope.deferred) {
                    scope.execute()
                    recomposed = true
                }
            }
        } finally {
            lock.withLock {
                for (scope in ordered) {
                    if (!scope.disposed && scope.deferred) deferredScopes.add(scope)
                }
            }
            updateState()
        }
        return recomposed
    }

    internal fun unschedule(scope: RecomposeScope) {
        lock.withLock {
            invalidScopes.remove(scope)
            scope.scheduled = false
        }
        updateState()
    }

    internal fun unregister(scope: RecomposeScope) {
        lock.withLock {
            activeScopes.remove(scope)
            invalidScopes.remove(scope)
            deferredScopes.remove(scope)
            scope.scheduled = false
            scope.wavePending = false
            scope.deferred = false
        }
        updateState()
    }

    internal fun updateScopeReads(
        scope: RecomposeScope,
        previous: Set<Any>,
        next: Set<Any>,
    ) {
        if (previous == next) return
        lock.withLock {
            removeReadEntriesLocked(scope, previous)
            if (scope.disposed || closed) return
            for (state in next) {
                val readers = stateScopes[state]
                if (readers == null) {
                    val created = ArrayList<RecomposeScope>(2)
                    created.add(scope)
                    stateScopes[state] = created
                } else if (!containsIdentity(readers, scope)) {
                    readers.add(scope)
                }
            }
        }
    }

    internal fun removeScopeReads(scope: RecomposeScope) {
        lock.withLock {
            removeReadEntriesLocked(scope, scope.readStates)
        }
    }

    private fun removeReadEntriesLocked(scope: RecomposeScope, states: Set<Any>) {
        for (state in states) {
            val readers = stateScopes[state] ?: continue
            var index = 0
            while (index < readers.size) {
                if (readers[index] === scope) {
                    readers.removeAt(index)
                } else {
                    index++
                }
            }
            if (readers.isEmpty()) stateScopes.remove(state)
        }
    }

    private fun containsIdentity(list: ArrayList<RecomposeScope>, scope: RecomposeScope): Boolean {
        for (index in 0 until list.size) {
            if (list[index] === scope) return true
        }
        return false
    }

    private fun invalidateScopesFor(state: Any) {
        if (closed) return
        lock.withLock {
            val scopes = stateScopes[state] ?: return
            for (index in 0 until scopes.size) {
                scopes[index].invalidate()
            }
        }
    }

    internal fun runAfterComposition(action: () -> Unit) {
        lock.withLock { afterComposition.add(action) }
    }

    internal fun launchEffect(block: suspend CoroutineScope.() -> Unit): Job =
        effectScope.launch(block = block)

    internal fun createCoroutineScope(): CoroutineScope {
        val parentJob = effectScope.coroutineContext[Job] ?: rootJob
        return CoroutineScope(SupervisorJob(parentJob) + effectDispatcher + frameClock)
    }

    /**
     * Recomputes invalid scopes and runs queued effects.
     * Returns true when at least one scope recomposed.
     */
    fun performRecompose(): Boolean {
        if (closed) return false
        var recomposed = false
        var iterations = 0
        try {
            while (true) {
                // Recompute only the scopes invalidated before this wave. A scope
                // invalidated by its own snapshot write runs in the next wave, so
                // effects registered for this wave keep their pass identity.
                val wave = lock.withLock {
                    if (invalidScopes.isEmpty()) {
                        ArrayList()
                    } else {
                        ArrayList(invalidScopes).also {
                            invalidScopes.clear()
                            it.forEach { scope ->
                                scope.scheduled = false
                                scope.wavePending = true
                            }
                        }
                    }
                }
                // Parents are created before descendants. Running a parent first
                // updates lambda parameters captured in child scopes before an
                // independently invalidated child recomposes from its old slots.
                if (wave.size > 1) wave.sortWith(ScopeOrder)
                val ranScope = wave.isNotEmpty()
                for (scope in wave) {
                    if (scope.disposed) continue
                    if (scope.deferred) {
                        scope.wavePending = false
                    } else if (scope.wavePending) {
                        scope.execute()
                        recomposed = true
                    }
                }
                val actions = lock.withLock {
                    if (afterComposition.isEmpty()) {
                        null
                    } else {
                        afterComposition.toList().also { afterComposition.clear() }
                    }
                }
                if (actions != null) {
                    if (++iterations > 100) error("Recomposition did not converge after 100 iterations")
                    actions.forEach { it() }
                }
                if (!ranScope && actions == null) break
            }
        } catch (failure: Throwable) {
            lock.withLock { afterComposition.clear() }
            throw failure
        } finally {
            updateState()
        }
        return recomposed
    }

    /** Delivers a frame to waiting coroutines and recomposes. */
    fun sendFrame(frameTimeNanos: Long): Boolean {
        frameClock.sendFrame(frameTimeNanos)
        return performRecompose()
    }

    override fun close() {
        if (closed) return
        stateFlow.value = State.ShuttingDown
        val scopes = lock.withLock {
            if (closed) return
            closed = true
            val snapshot = activeScopes.toList()
            invalidScopes.clear()
            deferredScopes.clear()
            afterComposition.clear()
            activeScopes.clear()
            snapshot
        }
        writeObserver.close()
        scopes.forEach { it.dispose() }
        stateScopes.clear()
        rootJob.cancel()
        frameClock.sendFrame(0L)
        stateFlow.value = State.ShutDown
    }
}

/**
 * The root of a composition. UI frameworks normally own this internally;
 * tests and headless consumers can use it directly.
 */
class Composition(
    override val recomposer: Recomposer = Recomposer(),
    val saveableStateRegistry: SaveableStateRegistry = SaveableStateRegistry(),
    private val parentContext: CompositionContext? = null,
) : ControlledComposition, AutoCloseable {

    private val root = recomposer.createHeadlessScope()

    private var rootLocals: CompositionLocalContext = CompositionLocalContext.Empty

    override val compositionLocalScope: CompositionLocalMap
        get() = rootLocals.toLocalMap()

    override fun getCompositionLocal(local: CompositionLocal<*>): Any? =
        rootLocals.values[local]

    override fun setContent(content: @Composable () -> Unit) {
        val parentLocals = parentContext?.compositionLocalScope?.rawValues
            ?.let { CompositionLocalContext.fromMap(it) }
            ?: CompositionLocalContext.Empty
        val locals = parentLocals.withProvided(LocalSaveableStateRegistry provides saveableStateRegistry)
        rootLocals = locals
        root.update(content, locals)
        root.recomposeNow()
        recomposer.performRecompose()
    }

    fun hasPendingChanges(): Boolean = recomposer.hasPendingWork

    override fun dispose() {
        close()
    }

    override fun hasInvalidations(): Boolean = recomposer.hasPendingWork

    override fun recompose(): Boolean = recomposer.performRecompose()

    override fun applyChanges() {
        recomposer.performRecompose()
    }

    override fun close() {
        root.dispose()
        recomposer.close()
    }
}
