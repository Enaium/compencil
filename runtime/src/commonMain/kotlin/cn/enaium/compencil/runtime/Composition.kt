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
) {
    var key4: Any? = null
    var key5: Any? = null
}

internal class PendingSite(
    var position: Int = 0,
    var entry: SiteEntry? = null,
    var retained: Boolean = false,
)

/**
 * Tracks repeated executions of one source call site. Positions are assigned
 * when a group opens, even if its body never materializes a slot table, so a
 * later occurrence cannot reuse an earlier occurrence's state.
 */
internal class SiteEntry(val site: String) {
    val hash: Int = site.hashCode()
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
    private var siteMap: HashMap<Int, ArrayList<SiteEntry>>? = null
    private var siteCache: Array<SiteEntry?>? = null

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

    internal fun siteEntry(site: String): SiteEntry {
        val hash = site.hashCode()
        val cache = siteCache ?: arrayOfNulls<SiteEntry>(16).also { siteCache = it }
        val cacheIndex = hash and 15
        val cached = cache[cacheIndex]
        if (cached != null && cached.hash == hash && (cached.site === site || cached.site == site)) {
            return cached
        }
        val entries = siteEntries ?: ArrayList<SiteEntry>(2).also { siteEntries = it }
        val map = siteMap
        if (map != null) {
            val candidates = map[hash]
            if (candidates != null) {
                for (i in candidates.indices) {
                    val candidate = candidates[i]
                    if (candidate.site === site || candidate.site == site) {
                        cache[cacheIndex] = candidate
                        return candidate
                    }
                }
            }
            val created = SiteEntry(site)
            if (candidates == null) map[hash] = arrayListOf(created) else candidates.add(created)
            entries.add(created)
            cache[cacheIndex] = created
            return created
        }
        for (i in entries.indices) {
            val candidate = entries[i]
            if (candidate.hash != hash) continue
            if (candidate.site === site || candidate.site == site) {
                cache[cacheIndex] = candidate
                return candidate
            }
        }
        val created = SiteEntry(site)
        entries.add(created)
        cache[cacheIndex] = created
        if (entries.size > 8) {
            val promoted = HashMap<Int, ArrayList<SiteEntry>>(entries.size * 2)
            for (e in entries) {
                promoted.getOrPut(e.hash) { ArrayList(1) }.add(e)
            }
            siteMap = promoted
        }
        return created
    }

    internal inline fun beginSite(site: String, out: PendingSite) {
        val entry = siteEntry(site)
        out.position = entry.visited++
        out.entry = entry
    }

    fun tableFor(pending: PendingSite): SlotTable =
        checkNotNull(pending.entry!!.tableAt(pending.position, create = true))

    internal inline fun skipSite(pending: PendingSite) {
        val entry = pending.entry!!
        val table = if (pending.position == 0) entry.first else entry.tableAt(pending.position, create = false)
        if (table != null) {
            table.reset()
            if (pending.retained) table.index = 1
        }
        pending.retained = false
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
        siteCache = null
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
                        val bucket = siteMap?.get(entry.hash)
                        if (bucket != null) {
                            bucket.remove(entry)
                            if (bucket.isEmpty()) siteMap?.remove(entry.hash)
                        }
                        val cache = siteCache
                        if (cache != null) {
                            for (i in cache.indices) {
                                if (cache[i] === entry) cache[i] = null
                            }
                        }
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

    internal var runtimeContext: RuntimeThreadContext = runtimeThreadContext()
    internal var touchedSlots: Boolean = false
    private var tables: ArrayList<SlotTable>? = null
    private var pendingObservers: ArrayList<RememberSlot>? = null
    private var topTable: SlotTable = scope.slots
    private var pendingSites: ArrayList<PendingSite>? = null
    private var pendingPool: ArrayList<PendingSite>? = null
    private var groupMaterialized: BooleanArray? = null
    private var groupDepth = 0
    private var statelessFrames: ArrayList<StatelessCallFrame>? = null
    private var statelessDepth = 0

    internal val currentTable: SlotTable get() = topTable

    private fun hasPendingSites(): Boolean = pendingSites?.isNotEmpty() == true

    private fun takePendingSite(): PendingSite {
        val pool = pendingPool
        return if (pool != null && pool.isNotEmpty()) pool.removeAt(pool.lastIndex) else PendingSite()
    }

    private fun recyclePendingSite(pending: PendingSite) {
        (pendingPool ?: ArrayList<PendingSite>(4).also { pendingPool = it }).add(pending)
    }

    private fun pushTable(table: SlotTable) {
        val list = tables
        if (list == null) {
            tables = ArrayList<SlotTable>(4).also {
                it.add(topTable)
                it.add(table)
            }
        } else {
            list.add(table)
        }
        topTable = table
    }

    private fun popTable() {
        val list = tables ?: return
        list.removeAt(list.lastIndex)
        topTable = list[list.lastIndex]
    }

    /**
     * Materializes call groups opened since the last slot use. Leaf composables
     * that neither remember nor contain nested composables never allocate a
     * [SlotTable], which keeps first composition and leaf traversal cheap.
     */
    private fun ensureTable() {
        val sites = pendingSites ?: return
        val count = sites.size
        if (count == 0) return
        if (count == 1) {
            val pending = sites[0]
            pending.retained = false
            val next = topTable.tableFor(pending)
            next.reset()
            pushTable(next)
            pending.entry = null
            recyclePendingSite(pending)
            sites.clear()
            groupMaterialized!![groupDepth - 1] = true
            return
        }
        val firstFrame = groupDepth - count
        for (i in 0 until count) {
            val pending = sites[i]
            val next = topTable.tableFor(pending)
            next.reset()
            pushTable(next)
            pending.entry = null
            pending.retained = false
            recyclePendingSite(pending)
        }
        val materialized = groupMaterialized!!
        for (i in firstFrame until groupDepth) materialized[i] = true
        sites.clear()
    }

    /**
     * Returns the value stored at the current slot, or calculates and stores a
     * new one. Slots are positional and reused across recompositions.
     */
    fun <T> remember(calculation: () -> T): T = rememberFixed(0, null, null, null, null, null, calculation)

    /** Fixed-key overloads avoid a vararg array and key list on the hot path. */
    fun <T> remember(key1: Any?, calculation: () -> T): T =
        rememberFixed(1, key1, null, null, null, null, calculation)

    fun <T> remember(key1: Any?, key2: Any?, calculation: () -> T): T =
        rememberFixed(2, key1, key2, null, null, null, calculation)

    fun <T> remember(key1: Any?, key2: Any?, key3: Any?, calculation: () -> T): T =
        rememberFixed(3, key1, key2, key3, null, null, calculation)

    fun <T> remember(key1: Any?, key2: Any?, key3: Any?, key4: Any?, calculation: () -> T): T =
        rememberFixed(4, key1, key2, key3, key4, null, calculation)

    fun <T> remember(
        key1: Any?,
        key2: Any?,
        key3: Any?,
        key4: Any?,
        key5: Any?,
        calculation: () -> T,
    ): T = rememberFixed(5, key1, key2, key3, key4, key5, calculation)

    /** Like [remember], but recalculates when any key changes. */
    fun <T> remember(vararg keys: Any?, calculation: () -> T): T =
        rememberInternal(keys.toList(), calculation)

    private fun <T> rememberFixed(
        keyCount: Int,
        key1: Any?,
        key2: Any?,
        key3: Any?,
        key4: Any?,
        key5: Any?,
        calculation: () -> T,
    ): T {
        touchedSlots = true
        if (hasPendingSites()) ensureTable()
        val table = topTable
        val position = table.index
        val slots = table.slots
        val existing = if (slots != null && position < slots.size) slots[position] else null
        if (existing != null && !existing.forgotten && existing.keyCount == keyCount && existing.keys == null) {
            val same = when (keyCount) {
                0 -> true
                1 -> existing.key1 == key1
                2 -> existing.key1 == key1 && existing.key2 == key2
                3 -> existing.key1 == key1 && existing.key2 == key2 && existing.key3 == key3
                4 -> existing.key1 == key1 && existing.key2 == key2 && existing.key3 == key3 &&
                    existing.key4 == key4
                else -> existing.key1 == key1 && existing.key2 == key2 && existing.key3 == key3 &&
                    existing.key4 == key4 && existing.key5 == key5
            }
            if (same) {
                table.index = position + 1
                @Suppress("UNCHECKED_CAST")
                return existing.value as T
            }
        }
        val value = calculation()
        val slot = RememberSlot(keyCount, key1, key2, key3, null, value)
        slot.key4 = key4
        slot.key5 = key5
        storeSlot(position, slot, existing)
        return value
    }

    private fun <T> rememberInternal(keys: List<Any?>?, calculation: () -> T): T {
        touchedSlots = true
        if (hasPendingSites()) ensureTable()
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
            (pendingObservers ?: ArrayList<RememberSlot>(2).also { pendingObservers = it }).add(slot)
        }
        table.index = position + 1
    }

    /** Delivers onRemembered after the current composition pass has applied. */
    internal fun notifyRemembered() {
        val observers = pendingObservers ?: return
        if (observers.isEmpty()) return
        val pending = observers.toList()
        observers.clear()
        for (slot in pending) {
            if (!slot.pendingRemembered || slot.forgotten) continue
            slot.pendingRemembered = false
            slot.remembered = true
            (slot.value as? RememberObserver)?.onRemembered()
        }
    }

    /** Abandons values remembered during a composition that failed or was cancelled. */
    internal fun abandonPendingObservers() {
        val observers = pendingObservers ?: return
        if (observers.isEmpty()) return
        val pending = observers.toList()
        observers.clear()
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
        touchedSlots = true
        if (hasPendingSites()) ensureTable()
        pushTable(topTable.useKey(key))
    }

    internal fun popKey() {
        popTable()
    }

    /** The id of the currently executing recomposition pass of this scope. */
    internal val passId: Int get() = scope.passId

    /** Pushes an externally owned slot table, used by movable content. */
    internal fun pushMovableTable(table: SlotTable) {
        touchedSlots = true
        if (hasPendingSites()) ensureTable()
        pushTable(table)
    }

    /** Pops a table pushed by [pushMovableTable]. */
    internal fun popMovableTable() {
        popTable()
    }

    /** Opens the next occurrence of a source call site in the current group. */
    fun startCallGroup(site: String) {
        touchedSlots = true
        // A nested group makes its parent non-leaf, so materialize the parent
        // before assigning the child's occurrence to the parent's table.
        if (hasPendingSites()) ensureTable()
        val pending = takePendingSite()
        pending.retained = false
        topTable.beginSite(site, pending)
        (pendingSites ?: ArrayList<PendingSite>(2).also { pendingSites = it }).add(pending)
        pushGroup(false)
    }

    /** Opens the shared source namespace containing this site's explicit keys. */
    fun startMovableCallGroup(site: String) {
        touchedSlots = true
        if (hasPendingSites()) ensureTable()
        val next = topTable.useKey(site)
        pushTable(next)
        pushGroup(true)
    }

    private fun pushGroup(materialized: Boolean) {
        var groups = groupMaterialized
        if (groups == null) {
            groups = BooleanArray(8)
            groupMaterialized = groups
        } else if (groupDepth == groups.size) {
            groups = groups.copyOf(groups.size * 2)
            groupMaterialized = groups
        }
        groups[groupDepth++] = materialized
    }

    /** Balances [startCallGroup], including exceptional and non-local exits. */
    fun endCallGroup() {
        if (groupDepth == 0) {
            popKey()
            return
        }
        val materialized = groupMaterialized!![--groupDepth]
        if (materialized) {
            popTable()
        } else {
            val sites = pendingSites!!
            val pending = sites.removeAt(sites.lastIndex)
            topTable.skipSite(pending)
            pending.entry = null
            recyclePendingSite(pending)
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
    private inline fun fastRestartHolder(): RestartCall? {
        val sites = pendingSites ?: return null
        if (sites.isEmpty()) return null
        val pending = sites[sites.lastIndex]
        val entry = pending.entry ?: return null
        val table = if (pending.position == 0) entry.first else entry.tableAt(pending.position, create = false)
        if (table == null) return null
        val slots = table.slots ?: return null
        if (slots.isEmpty()) return null
        val existing = slots[0] ?: return null
        if (existing.forgotten) return null
        val value = existing.value
        return value as? RestartCall
    }

    private inline fun markFastRestart(): Boolean {
        val sites = pendingSites ?: return false
        if (sites.isEmpty()) return false
        sites[sites.lastIndex].retained = true
        return true
    }

    private fun holderForRestart(): RestartCall {
        if (hasPendingSites()) ensureTable()
        val table = topTable
        val position = table.index
        val slots = table.slots
        val existing = if (slots != null && position < slots.size) slots[position] else null
        if (existing != null && !existing.forgotten) {
            val value = existing.value
            if (value is RestartCall) {
                table.index = position + 1
                return value
            }
        }
        val child = scope.recomposer.createChildScope()
        child.allowChildRestarts = true
        child.parentPosition = saveablePosition()
        child.restartParent = scope
        child.recomposeGate = scope.recomposeGate
        val holder = RestartCall(child)
        storeSlot(position, RememberSlot(0, null, null, null, null, holder), existing)
        return holder
    }

    fun trySkipRestart1(input1: Any?): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 1 && inputSame(probe.input1, input1) &&
            skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart2(input1: Any?, input2: Any?): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 2 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart3(input1: Any?, input2: Any?, input3: Any?): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 3 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart4(input1: Any?, input2: Any?, input3: Any?, input4: Any?): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 4 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart5(
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
    ): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 5 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart6(
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
    ): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 6 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart7(
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
    ): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 7 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    fun trySkipRestart8(
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
    ): Boolean {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) return false
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder() ?: return false
        if (probe.inputCount == 8 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            inputSame(probe.input8, input8) && skipMatched(probe, tracker, true)
        ) {
            markFastRestart()
            return true
        }
        return false
    }

    private fun pushStatelessFrame(
        holder: DirectCallInputs,
        tracker: CompositionEmissionTracker?,
        previous: Any?,
    ) {
        val frames = statelessFrames ?: ArrayList<StatelessCallFrame>(4).also { statelessFrames = it }
        val depth = statelessDepth
        val frame = if (depth < frames.size) frames[depth] else StatelessCallFrame().also { frames.add(it) }
        frame.holder = holder
        frame.tracker = tracker
        frame.start = tracker?.begin() ?: -1
        frame.previous = previous
        statelessDepth = depth + 1
    }

    private fun beginStatelessCall(
        site: String,
        count: Int,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
    ): Boolean {
        touchedSlots = true
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            val frames = statelessFrames ?: ArrayList<StatelessCallFrame>(4).also { statelessFrames = it }
            val depth = statelessDepth
            val frame = if (depth < frames.size) frames[depth] else StatelessCallFrame().also { frames.add(it) }
            frame.holder = null
            statelessDepth = depth + 1
            return false
        }
        if (hasPendingSites()) ensureTable()
        val tracker = scope.emissionTracker
        val locals = runtimeContext.locals
        val table = topTable
        val entry = table.siteEntry(site)
        val position = entry.visited++
        val callTable = if (position == 0) entry.first else entry.tableAt(position, create = false)
        if (callTable != null) {
            val slots = callTable.slots
            val existing = if (slots != null && slots.isNotEmpty()) slots[0] else null
            if (existing != null && !existing.forgotten) {
                val holder = existing.value as? DirectCallInputs
                if (holder != null) {
                    val sameInputs = holder.count == count &&
                        inputSame(holder.input1, input1) &&
                        (count < 2 || inputSame(holder.input2, input2)) &&
                        (count < 3 || inputSame(holder.input3, input3)) &&
                        (count < 4 || inputSame(holder.input4, input4)) &&
                        (count < 5 || inputSame(holder.input5, input5)) &&
                        (count < 6 || inputSame(holder.input6, input6)) &&
                        (count < 7 || inputSame(holder.input7, input7)) &&
                        (count < 8 || inputSame(holder.input8, input8))
                    val sameTracker = holder.tracker === tracker
                    if (sameInputs && holder.locals.sameDynamicBindings(locals)) {
                        if (!holder.locals.sameAllBindings(locals)) holder.locals = locals
                        if (sameTracker) {
                            if (tracker == null) {
                                callTable.reset()
                                callTable.index = 1
                                return true
                            }
                            val emissions = holder.emissions
                            if (emissions != null && tracker.replay(emissions)) {
                                callTable.reset()
                                callTable.index = 1
                                return true
                            }
                        }
                    } else if (holder.locals !== locals && !holder.locals.sameDynamicBindings(locals)) {
                        holder.locals = locals
                    }
                    val previous = if (sameTracker) holder.emissions else null
                    holder.count = count
                    holder.locals = locals
                    holder.tracker = tracker
                    holder.emissions = null
                    holder.input1 = input1
                    holder.input2 = if (count >= 2) input2 else null
                    holder.input3 = if (count >= 3) input3 else null
                    holder.input4 = if (count >= 4) input4 else null
                    holder.input5 = if (count >= 5) input5 else null
                    holder.input6 = if (count >= 6) input6 else null
                    holder.input7 = if (count >= 7) input7 else null
                    holder.input8 = if (count >= 8) input8 else null
                    callTable.reset()
                    callTable.index = 1
                    pushStatelessFrame(holder, tracker, previous)
                    return false
                }
            }
        }
        val targetTable = if (callTable != null) callTable else entry.tableAt(position, create = true)!!
        targetTable.reset()
        val holder = DirectCallInputs(count).apply {
            this.locals = locals
            this.tracker = tracker
            this.input1 = input1
            this.input2 = if (count >= 2) input2 else null
            this.input3 = if (count >= 3) input3 else null
            this.input4 = if (count >= 4) input4 else null
            this.input5 = if (count >= 5) input5 else null
            this.input6 = if (count >= 6) input6 else null
            this.input7 = if (count >= 7) input7 else null
            this.input8 = if (count >= 8) input8 else null
        }
        val slots = targetTable.slots ?: ArrayList<RememberSlot?>(1).also { targetTable.slots = it }
        val slot = if (slots.isNotEmpty()) slots[0]?.also { it.forgotten = false; it.value = holder } else null
        if (slot == null) {
            if (slots.isEmpty()) {
                slots.add(RememberSlot(0, null, null, null, null, holder))
            } else {
                slots[0] = RememberSlot(0, null, null, null, null, holder)
            }
        } else {
            slots[0] = slot
        }
        targetTable.index = 1
        pushStatelessFrame(holder, tracker, null)
        return false
    }

    /**
     * Finishes the stateless call started by the matching `beginStatelessN`,
     * recording its emitted host nodes for future skip replays.
     */
    fun endStateless() {
        val frames = statelessFrames ?: return
        val depth = statelessDepth
        if (depth == 0) return
        statelessDepth = depth - 1
        val frame = frames[depth - 1]
        val holder = frame.holder ?: return
        val tracker = frame.tracker
        val start = frame.start
        val previous = frame.previous
        frame.holder = null
        frame.tracker = null
        frame.previous = null
        holder.emissions = if (tracker != null) tracker.finish(start, previous) else null
    }

    private fun trySkipCall(
        site: String,
        count: Int,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
        input9: Any?,
        input10: Any?,
        input11: Any?,
        input12: Any?,
        input13: Any?,
        input14: Any?,
        input15: Any?,
        input16: Any?,
        input17: Any?,
        input18: Any?,
        input19: Any?,
        input20: Any?,
        input21: Any?,
        input22: Any?,
        input23: Any?,
    ): Boolean {
        touchedSlots = true
        if (scope.allowChildRestarts || scope.emissionTracker != null) {
            if (hasPendingSites()) ensureTable()
            val table = topTable
            val entry = table.siteEntry(site)
            val position = entry.visited++
            val callTable = if (position == 0) entry.first else entry.tableAt(position, create = false)
            if (callTable != null) {
                val slots = callTable.slots
                if (slots != null && slots.isNotEmpty()) {
                    val existing = slots[0]
                    if (existing != null && !existing.forgotten) {
                        val holder = existing.value as? RestartCall
                        if (holder != null && holder.inputCount == count &&
                            inputSame(holder.input1, input1) &&
                            (count < 2 || inputSame(holder.input2, input2)) &&
                            (count < 3 || inputSame(holder.input3, input3)) &&
                            (count < 4 || inputSame(holder.input4, input4)) &&
                            (count < 5 || inputSame(holder.input5, input5)) &&
                            (count < 6 || inputSame(holder.input6, input6)) &&
                            (count < 7 || inputSame(holder.input7, input7)) &&
                            (count < 8 || inputSame(holder.input8, input8)) &&
                            (count < 9 || inputSame(holder.input9, input9)) &&
                            (count < 10 || inputSame(holder.input10, input10)) &&
                            (count < 11 || inputSame(holder.input11, input11)) &&
                            (count < 12 || inputSame(holder.input12, input12)) &&
                            (count < 13 || inputSame(holder.input13, input13)) &&
                            (count < 14 || inputSame(holder.input14, input14)) &&
                            (count < 15 || inputSame(holder.input15, input15)) &&
                            (count < 16 || inputSame(holder.input16, input16)) &&
                            (count < 17 || inputSame(holder.input17, input17)) &&
                            (count < 18 || inputSame(holder.input18, input18)) &&
                            (count < 19 || inputSame(holder.input19, input19)) &&
                            (count < 20 || inputSame(holder.input20, input20)) &&
                            (count < 21 || inputSame(holder.input21, input21)) &&
                            (count < 22 || inputSame(holder.input22, input22)) &&
                            (count < 23 || inputSame(holder.input23, input23)) &&
                            skipMatched(holder, scope.emissionTracker, true)
                        ) {
                            callTable.reset()
                            callTable.index = 1
                            return true
                        }
                    }
                }
            }
            val pending = takePendingSite()
            pending.retained = false
            pending.entry = entry
            pending.position = position
            (pendingSites ?: ArrayList<PendingSite>(2).also { pendingSites = it }).add(pending)
            pushGroup(false)
            return false
        }
        startCallGroup(site)
        return false
    }

    fun trySkipCall1(site: String, input1: Any?): Boolean =
        trySkipCall(site, 1, input1, null, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall2(site: String, input1: Any?, input2: Any?): Boolean =
        trySkipCall(site, 2, input1, input2, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall3(site: String, input1: Any?, input2: Any?, input3: Any?): Boolean =
        trySkipCall(site, 3, input1, input2, input3, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall4(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?): Boolean =
        trySkipCall(site, 4, input1, input2, input3, input4, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall5(
        site: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
    ): Boolean = trySkipCall(site, 5, input1, input2, input3, input4, input5, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall6(
        site: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
    ): Boolean = trySkipCall(site, 6, input1, input2, input3, input4, input5, input6, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall7(
        site: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
    ): Boolean = trySkipCall(site, 7, input1, input2, input3, input4, input5, input6, input7, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall8(
        site: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
    ): Boolean = trySkipCall(site, 8, input1, input2, input3, input4, input5, input6, input7, input8,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall9(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?): Boolean =
        trySkipCall(site, 9, input1, input2, input3, input4, input5, input6, input7, input8, input9,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall10(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?): Boolean =
        trySkipCall(site, 10, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            null, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall11(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?): Boolean =
        trySkipCall(site, 11, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, null, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall12(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?): Boolean =
        trySkipCall(site, 12, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, null, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall13(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?): Boolean =
        trySkipCall(site, 13, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, null, null, null, null, null, null, null, null, null, null)

    fun trySkipCall14(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?): Boolean =
        trySkipCall(site, 14, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, null, null, null, null, null, null, null, null, null)

    fun trySkipCall15(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?): Boolean =
        trySkipCall(site, 15, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, null, null, null, null, null, null, null, null)

    fun trySkipCall16(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?): Boolean =
        trySkipCall(site, 16, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, null, null, null, null, null, null, null)

    fun trySkipCall17(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?): Boolean =
        trySkipCall(site, 17, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, null, null, null, null, null, null)

    fun trySkipCall18(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?): Boolean =
        trySkipCall(site, 18, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, null, null, null, null, null)

    fun trySkipCall19(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?, input19: Any?): Boolean =
        trySkipCall(site, 19, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, input19, null, null, null, null)

    fun trySkipCall20(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?, input19: Any?, input20: Any?): Boolean =
        trySkipCall(site, 20, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, input19, input20, null, null, null)

    fun trySkipCall21(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?, input19: Any?, input20: Any?,
        input21: Any?): Boolean =
        trySkipCall(site, 21, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, input19, input20, input21, null, null)

    fun trySkipCall22(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?, input19: Any?, input20: Any?,
        input21: Any?, input22: Any?): Boolean =
        trySkipCall(site, 22, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, input19, input20, input21, input22, null)

    fun trySkipCall23(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?,
        input5: Any?, input6: Any?, input7: Any?, input8: Any?, input9: Any?, input10: Any?,
        input11: Any?, input12: Any?, input13: Any?, input14: Any?, input15: Any?,
        input16: Any?, input17: Any?, input18: Any?, input19: Any?, input20: Any?,
        input21: Any?, input22: Any?, input23: Any?): Boolean =
        trySkipCall(site, 23, input1, input2, input3, input4, input5, input6, input7, input8, input9, input10,
            input11, input12, input13, input14, input15, input16, input17, input18, input19, input20, input21, input22, input23)

    fun beginStateless1(site: String, input1: Any?): Boolean =
        beginStatelessCall(site, 1, input1, null, null, null, null, null, null, null)

    fun beginStateless2(site: String, input1: Any?, input2: Any?): Boolean =
        beginStatelessCall(site, 2, input1, input2, null, null, null, null, null, null)

    fun beginStateless3(site: String, input1: Any?, input2: Any?, input3: Any?): Boolean =
        beginStatelessCall(site, 3, input1, input2, input3, null, null, null, null, null)

    fun beginStateless4(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?): Boolean =
        beginStatelessCall(site, 4, input1, input2, input3, input4, null, null, null, null)

    fun beginStateless5(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?, input5: Any?): Boolean =
        beginStatelessCall(site, 5, input1, input2, input3, input4, input5, null, null, null)

    fun beginStateless6(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?, input5: Any?, input6: Any?): Boolean =
        beginStatelessCall(site, 6, input1, input2, input3, input4, input5, input6, null, null)

    fun beginStateless7(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?, input5: Any?, input6: Any?, input7: Any?): Boolean =
        beginStatelessCall(site, 7, input1, input2, input3, input4, input5, input6, input7, null)

    fun beginStateless8(site: String, input1: Any?, input2: Any?, input3: Any?, input4: Any?, input5: Any?, input6: Any?, input7: Any?, input8: Any?): Boolean =
        beginStatelessCall(site, 8, input1, input2, input3, input4, input5, input6, input7, input8)

    fun restartCallWithInputMatching(
        function: String,
        inputs: Array<out Any?>,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null) {
            val previous = probe.inputs
            if (previous != null && previous.size == inputs.size) {
                var equal = true
                for (index in inputs.indices) {
                    if (!inputSame(previous[index], inputs[index])) {
                        equal = false
                        break
                    }
                }
                if (equal && skipMatched(probe, tracker, skipWhenInputsUnchanged)) {
                    markFastRestart()
                    return
                }
            }
        }
        val holder = holderForRestart()
        val previous = holder.inputs
        val same = previous != null && previous.size == inputs.size
        val matched = if (same) {
            var equal = true
            for (index in inputs.indices) {
                if (!inputSame(previous!![index], inputs[index])) {
                    equal = false
                    break
                }
            }
            equal
        } else false
        if (!matched) holder.inputs = inputs
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching0(
        function: String,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val holder = holderForRestart()
        val matched = holder.inputCount == 0
        holder.inputCount = 0
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching1(
        function: String,
        input1: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val holder = holderForRestart()
        val matched = holder.inputCount == 1 && inputSame(holder.input1, input1)
        holder.inputCount = 1
        holder.input1 = input1
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching2(
        function: String,
        input1: Any?,
        input2: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 2 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 2 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2)
        holder.inputCount = 2
        holder.input1 = input1
        holder.input2 = input2
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching3(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 3 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 3 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3)
        if (!matched) {
            holder.inputCount = 3
            holder.input1 = input1
            holder.input2 = input2
            holder.input3 = input3
        }
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching4(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 4 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 4 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4)
        if (!matched) {
            holder.inputCount = 4
            holder.input1 = input1
            holder.input2 = input2
            holder.input3 = input3
            holder.input4 = input4
        }
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    private fun runRestart(
        holder: RestartCall,
        child: RecomposeScope,
        tracker: CompositionEmissionTracker?,
        locals: CompositionLocalContext,
        body: (Composer) -> Unit,
    ) {
        val start = tracker?.begin() ?: 0
        val previousEmissions = holder.emissions
        holder.emissions = null
        child.emissionTracker = tracker
        child.updateComposerBody(body, locals)
        child.recomposeNow()
        holder.emissions = tracker?.finish(start, previousEmissions)
    }

    fun restartCallWithInputMatching5(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 5 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 5 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5)
        holder.inputCount = 5
        holder.input1 = input1
        holder.input2 = input2
        holder.input3 = input3
        holder.input4 = input4
        holder.input5 = input5
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching6(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 6 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 6 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6)
        if (!matched) {
            holder.inputCount = 6
            holder.input1 = input1
            holder.input2 = input2
            holder.input3 = input3
            holder.input4 = input4
            holder.input5 = input5
            holder.input6 = input6
        }
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching7(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 7 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 7 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6) && inputSame(holder.input7, input7)
        holder.inputCount = 7
        holder.input1 = input1
        holder.input2 = input2
        holder.input3 = input3
        holder.input4 = input4
        holder.input5 = input5
        holder.input6 = input6
        holder.input7 = input7
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching8(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 8 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            inputSame(probe.input8, input8) && skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 8 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6) && inputSame(holder.input7, input7) &&
            inputSame(holder.input8, input8)
        holder.inputCount = 8
        holder.input1 = input1
        holder.input2 = input2
        holder.input3 = input3
        holder.input4 = input4
        holder.input5 = input5
        holder.input6 = input6
        holder.input7 = input7
        holder.input8 = input8
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching9(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
        input9: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 9 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            inputSame(probe.input8, input8) && inputSame(probe.input9, input9) &&
            skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 9 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6) && inputSame(holder.input7, input7) &&
            inputSame(holder.input8, input8) && inputSame(holder.input9, input9)
        holder.inputCount = 9
        holder.input1 = input1
        holder.input2 = input2
        holder.input3 = input3
        holder.input4 = input4
        holder.input5 = input5
        holder.input6 = input6
        holder.input7 = input7
        holder.input8 = input8
        holder.input9 = input9
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching17(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
        input9: Any?,
        input10: Any?,
        input11: Any?,
        input12: Any?,
        input13: Any?,
        input14: Any?,
        input15: Any?,
        input16: Any?,
        input17: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val holder = holderForRestart()
        val matched = holder.inputCount == 17 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6) && inputSame(holder.input7, input7) &&
            inputSame(holder.input8, input8) && inputSame(holder.input9, input9) &&
            inputSame(holder.input10, input10) && inputSame(holder.input11, input11) &&
            inputSame(holder.input12, input12) && inputSame(holder.input13, input13) &&
            inputSame(holder.input14, input14) && inputSame(holder.input15, input15) &&
            inputSame(holder.input16, input16) && inputSame(holder.input17, input17)
        if (!matched) {
            holder.inputCount = 17
            holder.input1 = input1
            holder.input2 = input2
            holder.input3 = input3
            holder.input4 = input4
            holder.input5 = input5
            holder.input6 = input6
            holder.input7 = input7
            holder.input8 = input8
            holder.input9 = input9
            holder.input10 = input10
            holder.input11 = input11
            holder.input12 = input12
            holder.input13 = input13
            holder.input14 = input14
            holder.input15 = input15
            holder.input16 = input16
            holder.input17 = input17
        }
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    fun restartCallWithInputMatching23(
        function: String,
        input1: Any?,
        input2: Any?,
        input3: Any?,
        input4: Any?,
        input5: Any?,
        input6: Any?,
        input7: Any?,
        input8: Any?,
        input9: Any?,
        input10: Any?,
        input11: Any?,
        input12: Any?,
        input13: Any?,
        input14: Any?,
        input15: Any?,
        input16: Any?,
        input17: Any?,
        input18: Any?,
        input19: Any?,
        input20: Any?,
        input21: Any?,
        input22: Any?,
        input23: Any?,
        skipWhenInputsUnchanged: Boolean,
        body: (Composer) -> Unit,
    ) {
        if (!(scope.allowChildRestarts || scope.emissionTracker != null)) {
            body(this)
            return
        }
        val tracker = scope.emissionTracker
        val probe = fastRestartHolder()
        if (probe != null && probe.inputCount == 23 && inputSame(probe.input1, input1) &&
            inputSame(probe.input2, input2) && inputSame(probe.input3, input3) &&
            inputSame(probe.input4, input4) && inputSame(probe.input5, input5) &&
            inputSame(probe.input6, input6) && inputSame(probe.input7, input7) &&
            inputSame(probe.input8, input8) && inputSame(probe.input9, input9) &&
            inputSame(probe.input10, input10) && inputSame(probe.input11, input11) &&
            inputSame(probe.input12, input12) && inputSame(probe.input13, input13) &&
            inputSame(probe.input14, input14) && inputSame(probe.input15, input15) &&
            inputSame(probe.input16, input16) && inputSame(probe.input17, input17) &&
            inputSame(probe.input18, input18) && inputSame(probe.input19, input19) &&
            inputSame(probe.input20, input20) && inputSame(probe.input21, input21) &&
            inputSame(probe.input22, input22) && inputSame(probe.input23, input23) &&
            skipMatched(probe, tracker, skipWhenInputsUnchanged)
        ) {
            markFastRestart()
            return
        }
        val holder = holderForRestart()
        val matched = holder.inputCount == 23 && inputSame(holder.input1, input1) &&
            inputSame(holder.input2, input2) && inputSame(holder.input3, input3) &&
            inputSame(holder.input4, input4) && inputSame(holder.input5, input5) &&
            inputSame(holder.input6, input6) && inputSame(holder.input7, input7) &&
            inputSame(holder.input8, input8) && inputSame(holder.input9, input9) &&
            inputSame(holder.input10, input10) && inputSame(holder.input11, input11) &&
            inputSame(holder.input12, input12) && inputSame(holder.input13, input13) &&
            inputSame(holder.input14, input14) && inputSame(holder.input15, input15) &&
            inputSame(holder.input16, input16) && inputSame(holder.input17, input17) &&
            inputSame(holder.input18, input18) && inputSame(holder.input19, input19) &&
            inputSame(holder.input20, input20) && inputSame(holder.input21, input21) &&
            inputSame(holder.input22, input22) && inputSame(holder.input23, input23)
        if (!matched) {
            holder.inputCount = 23
            holder.input1 = input1
            holder.input2 = input2
            holder.input3 = input3
            holder.input4 = input4
            holder.input5 = input5
            holder.input6 = input6
            holder.input7 = input7
            holder.input8 = input8
            holder.input9 = input9
            holder.input10 = input10
            holder.input11 = input11
            holder.input12 = input12
            holder.input13 = input13
            holder.input14 = input14
            holder.input15 = input15
            holder.input16 = input16
            holder.input17 = input17
            holder.input18 = input18
            holder.input19 = input19
            holder.input20 = input20
            holder.input21 = input21
            holder.input22 = input22
            holder.input23 = input23
        }
        restartMatched(holder, tracker, matched, skipWhenInputsUnchanged, body)
    }

    private inline fun skipMatched(
        holder: RestartCall,
        tracker: CompositionEmissionTracker?,
        skipWhenInputsUnchanged: Boolean,
    ): Boolean {
        if (!skipWhenInputsUnchanged) return false
        val child = holder.scope
        val locals = runtimeContext.locals
        if (child.emissionTracker !== tracker || child.firstComposition || child.scheduled ||
            !child.locals.sameDynamicBindings(locals)
        ) return false
        if (!child.locals.sameAllBindings(locals)) child.locals = locals
        if (tracker == null) return true
        val emissions = holder.emissions ?: return false
        return tracker.replay(emissions)
    }

    private inline fun restartMatched(
        holder: RestartCall,
        tracker: CompositionEmissionTracker?,
        matched: Boolean,
        skipWhenInputsUnchanged: Boolean,
        noinline body: (Composer) -> Unit,
    ) {
        if (!matched || !skipMatched(holder, tracker, skipWhenInputsUnchanged)) {
            runRestart(holder, holder.scope, tracker, runtimeContext.locals, body)
        }
    }

    private inline fun inputSame(previous: Any?, current: Any?): Boolean {
        if (previous === current) return true
        if (previous == null || current == null) return false
        if (previous is Int) return current is Int && previous == current
        if (previous is Float) return current is Float && previous == current
        if (previous is String) return current is String && previous == current
        return previous == current
    }

    internal fun saveablePosition(): List<Any?> {
        if (hasPendingSites()) ensureTable()
        return buildList {
            addAll(scope.parentPosition)
            val stack = tables
            if (stack != null) {
                for (i in 1 until stack.size) addAll(stack[i].address)
            }
            add(topTable.index)
        }
    }

    internal fun finishPass() {
        scope.slots.finishPass()
    }
}

private class ChangedValue(var value: Any?, var first: Boolean = true)

private class DirectCallInputs(var count: Int = 0) {
    var locals: CompositionLocalContext = CompositionLocalContext.Empty
    var tracker: CompositionEmissionTracker? = null
    var emissions: Any? = null
    var input1: Any? = null
    var input2: Any? = null
    var input3: Any? = null
    var input4: Any? = null
    var input5: Any? = null
    var input6: Any? = null
    var input7: Any? = null
    var input8: Any? = null
}

private class StatelessCallFrame {
    var holder: DirectCallInputs? = null
    var tracker: CompositionEmissionTracker? = null
    var start: Int = -1
    var previous: Any? = null
}

private class RestartCall(val scope: RecomposeScope) : RememberObserver {
    var inputs: Array<out Any?>? = null
    var inputCount: Int = -1
    var input1: Any? = null
    var input2: Any? = null
    var input3: Any? = null
    var input4: Any? = null
    var input5: Any? = null
    var input6: Any? = null
    var input7: Any? = null
    var input8: Any? = null
    var input9: Any? = null
    var input10: Any? = null
    var input11: Any? = null
    var input12: Any? = null
    var input13: Any? = null
    var input14: Any? = null
    var input15: Any? = null
    var input16: Any? = null
    var input17: Any? = null
    var input18: Any? = null
    var input19: Any? = null
    var input20: Any? = null
    var input21: Any? = null
    var input22: Any? = null
    var input23: Any? = null
    var emissions: Any? = null
    override fun onForgotten() = scope.dispose()
}

private inline fun CompositionLocalContext.sameAllBindings(other: CompositionLocalContext): Boolean =
    this === other || values.size == other.values.size && values.all { (key, value) ->
        other.values.containsKey(key) && other.values[key] == value
    }

/** Captures and replays the emitted siblings of a compiler-generated restart group. */
interface CompositionEmissionTracker {
    fun begin(): Int
    fun finish(start: Int): Any

    /**
     * Captures an emission range, optionally reusing a previously captured
     * token owned by the same restart group.
     */
    fun finish(start: Int, previous: Any?): Any = finish(start)

    /** Advances the host cursor on success. A mismatch must leave the cursor in place. */
    fun replay(token: Any): Boolean
}

/**
 * Whether a composition pass is currently executing on this thread. Retained UI
 * hosts use this to run child content inline under the active composer and
 * avoid allocating a separate recomposition scope for every layout node.
 */
fun isComposingInline(): Boolean = runtimeThreadContext().composer != null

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
    inline get() = runtimeThreadContext().composer ?: error("Composition functions can only be called while composing")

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

    internal var registered = false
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

    /**
     * Optional host visibility gate. When it returns false the scope stays
     * invalidated without recomposing until [Recomposer.scheduleGatedScopes].
     */
    var recomposeGate: (() -> Boolean)? = null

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

    private var composerBody: ((Composer) -> Unit)? = null

    /** Replaces the content lambda executed by this scope. */
    fun update(content: @Composable () -> Unit, locals: CompositionLocalContext) {
        this.content = content
        this.composerBody = null
        this.locals = locals
    }

    internal fun updateComposerBody(body: (Composer) -> Unit, locals: CompositionLocalContext) {
        this.composerBody = body
        this.content = {}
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
        val context = runtimeThreadContext()
        val previousComposer = context.composer
        val previousLocals = context.locals
        val previousReadObserver = context.readObserver
        val previousWriteObserver = context.writeObserver
        val fresh = this.composer == null
        val composer = this.composer ?: Composer(this).also { this.composer = it }
        composer.runtimeContext = context
        composer.touchedSlots = false
        readBuffer?.clear()
        writtenBuffer?.clear()
        this.previousWriteObserver = previousWriteObserver
        passId++
        if (!fresh) slots.reset()
        context.composer = composer
        context.locals = locals
        context.readObserver = readObserver
        context.writeObserver = writeObserver
        var rememberSettled = false
        try {
            firstComposition = true
            val body = composerBody
            if (body != null) body(composer) else content()
            if (!fresh || composer.touchedSlots) {
                composer.finishPass()
                composer.notifyRemembered()
            }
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
            context.readObserver = previousReadObserver
            context.writeObserver = previousWriteObserver
            context.locals = previousLocals
            context.composer = previousComposer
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
        composerBody = null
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

    /**
     * Optional wall-clock budget applied to one [sendFrame] recomposition pass,
     * in nanoseconds. When positive and finite, scopes remaining after the
     * budget are carried to the next frame instead of extending the current
     * one. Non-positive values and [Long.MAX_VALUE] disable slicing. Layout
     * convergence via [performRecompose] is never sliced.
     */
    var recompositionBudgetNanos: Long = Long.MAX_VALUE

    private val activeScopes = LinkedHashSet<RecomposeScope>()

    /** Reverse index from observed state objects to the scopes that read them. */
    private val stateScopes = HashMap<Any, ArrayList<RecomposeScope>>()

    private val invalidScopes = LinkedHashSet<RecomposeScope>()
    private val deferredScopes = LinkedHashSet<RecomposeScope>()
    private val carriedScopes = LinkedHashSet<RecomposeScope>()
    private val gatedScopes = LinkedHashSet<RecomposeScope>()

    private var nextScopeOrder: Long = 0L

    private val afterComposition = ArrayList<() -> Unit>()

    private val writeObserver = Snapshot.addWriteObserver { state ->
        invalidateScopesFor(state)
    }

    @Volatile
    private var closed = false

    @Volatile
    private var publishedState: State = State.Inactive

    val hasPendingWork: Boolean
        get() = lock.withLock {
            invalidScopes.isNotEmpty() || carriedScopes.isNotEmpty() ||
                afterComposition.isNotEmpty() || deferredScopes.isNotEmpty()
        } || frameClock.hasAwaiters()

    /** Whether recomposition or post-composition work is queued, excluding frame-clock waiters. */
    fun hasPendingRecomposition(): Boolean = lock.withLock {
        !closed && (invalidScopes.isNotEmpty() || carriedScopes.isNotEmpty() ||
            afterComposition.isNotEmpty() || deferredScopes.isNotEmpty())
    }

    private fun updateState() {
        val next = lock.withLock {
            val active = activeScopes.isNotEmpty()
            val pending = invalidScopes.isNotEmpty() ||
                carriedScopes.isNotEmpty() ||
                afterComposition.isNotEmpty() ||
                deferredScopes.isNotEmpty() ||
                frameClock.hasAwaiters()
            when {
                closed -> State.ShutDown
                pending && active -> State.PendingWork
                pending -> State.InactivePendingWork
                active -> State.Idle
                else -> State.Inactive
            }
        }
        if (next != publishedState) {
            publishedState = next
            stateFlow.value = next
        }
    }

    /** Creates a restart scope owned by this recomposer. */
    fun createScope(content: @Composable () -> Unit = {}): RecomposeScope {
        val scope = RecomposeScope(this, content)
        scope.registered = true
        val first = lock.withLock {
            scope.order = nextScopeOrder++
            activeScopes.isEmpty().also { activeScopes.add(scope) }
        }
        if (first) updateState()
        return scope
    }

    /**
     * Creates a scope owned by another scope or node; it is disposed with its
     * owner and does not need to be tracked in the recomposer's active set.
     */
    fun createChildScope(content: @Composable () -> Unit = {}): RecomposeScope {
        val scope = RecomposeScope(this, content)
        scope.order = nextScopeOrder++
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
        if (closed || scope.disposed || scope.deferred || scope.scheduled) return
        var changed = false
        lock.withLock {
            if (!scope.scheduled) {
                scope.scheduled = true
                if (scope.recomposeGate?.invoke() == false) {
                    gatedScopes.add(scope)
                } else {
                    invalidScopes.add(scope)
                }
                changed = true
            }
        }
        if (changed) updateState()
    }

    /**
     * Rechecks scopes deferred by a visibility gate and schedules the ones
     * whose host node is visible again.
     */
    fun scheduleGatedScopes(): Boolean {
        if (closed) return false
        var changed = false
        lock.withLock {
            if (gatedScopes.isEmpty()) return false
            val iterator = gatedScopes.iterator()
            while (iterator.hasNext()) {
                val scope = iterator.next()
                if (scope.disposed) {
                    iterator.remove()
                    scope.scheduled = false
                    continue
                }
                if (scope.recomposeGate?.invoke() != false) {
                    iterator.remove()
                    if (!scope.scheduled) scope.scheduled = true
                    invalidScopes.add(scope)
                    changed = true
                }
            }
        }
        if (changed) updateState()
        return changed
    }

    internal fun deferRecomposition(scope: RecomposeScope): Boolean {
        var deferred = false
        lock.withLock {
            if (closed || scope.disposed) return false
            if (scope.deferred) return true
            if (!scope.scheduled && !scope.wavePending) return false
            invalidScopes.remove(scope)
            carriedScopes.remove(scope)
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
            gatedScopes.remove(scope)
            scope.scheduled = false
        }
        updateState()
    }

    internal fun unregister(scope: RecomposeScope) {
        if (!scope.registered) return
        lock.withLock {
            activeScopes.remove(scope)
            invalidScopes.remove(scope)
            carriedScopes.remove(scope)
            gatedScopes.remove(scope)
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
        var changed = false
        lock.withLock {
            val scopes = stateScopes[state] ?: return
            for (index in 0 until scopes.size) {
                if (invalidateLocked(scopes[index])) changed = true
            }
        }
        if (changed) updateState()
    }

    private fun invalidateLocked(scope: RecomposeScope): Boolean {
        if (scope.disposed) return false
        val parent = scope.restartParent
        if (scope.emissionTracker != null && parent != null) {
            if (scope.scheduled) return false
            scope.scheduled = true
            return invalidateLocked(parent)
        }
        if (scope.scheduled || scope.deferred) return false
        scope.scheduled = true
        if (scope.recomposeGate?.invoke() == false) {
            gatedScopes.add(scope)
        } else {
            invalidScopes.add(scope)
        }
        return true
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
     * Returns true when at least one scope recomposed. This entry point is
     * never time-sliced; hosts that drive frames through [sendFrame] apply
     * [recompositionBudgetNanos] there.
     */
    fun performRecompose(): Boolean = performRecomposeInternal(budgeted = false)

    private fun performRecomposeInternal(budgeted: Boolean): Boolean {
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
                val budget = if (budgeted) recompositionBudgetNanos else Long.MAX_VALUE
                val timed = budget > 0L && budget < Long.MAX_VALUE
                val waveStarted = if (timed) kotlin.time.TimeSource.Monotonic.markNow() else null
                var deferredIndex = -1
                var ranInWave = 0
                for (index in wave.indices) {
                    val scope = wave[index]
                    if (scope.disposed) continue
                    if (scope.deferred) {
                        scope.wavePending = false
                    } else if (scope.wavePending) {
                        scope.execute()
                        recomposed = true
                        ranInWave++
                        if (waveStarted != null && ranInWave >= 1 &&
                            waveStarted.elapsedNow().inWholeNanoseconds >= budget
                        ) {
                            deferredIndex = index + 1
                            break
                        }
                    }
                }
                if (deferredIndex >= 0) {
                    lock.withLock {
                        for (index in deferredIndex until wave.size) {
                            val scope = wave[index]
                            if (scope.disposed || !scope.wavePending) continue
                            scope.wavePending = false
                            if (scope.deferred) continue
                            if (!scope.scheduled) {
                                scope.scheduled = true
                                carriedScopes.add(scope)
                            }
                        }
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
                if (deferredIndex >= 0) break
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
        lock.withLock {
            if (carriedScopes.isNotEmpty()) {
                for (scope in carriedScopes) {
                    if (!scope.disposed && scope.scheduled) invalidScopes.add(scope)
                }
                carriedScopes.clear()
            }
        }
        frameClock.sendFrame(frameTimeNanos)
        return performRecomposeInternal(budgeted = true)
    }

    override fun close() {
        if (closed) return
        stateFlow.value = State.ShuttingDown
        val scopes = lock.withLock {
            if (closed) return
            closed = true
            val snapshot = activeScopes.toList()
            invalidScopes.clear()
            carriedScopes.clear()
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
        rootLocals.readRaw(local)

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
