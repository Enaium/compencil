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

import kotlin.reflect.KProperty
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlin.concurrent.Volatile

/**
 * A read-only observable value.
 *
 * Reads made inside a [CompositionScope] are recorded as dependencies of that
 * scope. Writing the corresponding [MutableState] schedules the scope for
 * recomposition.
 */
interface State<out T> {

    val value: T

    /** Read-only delegation: `val current by state`. */
    operator fun getValue(thisRef: Any?, property: KProperty<*>): T = value
}

/**
 * A mutable [State].
 *
 * Writes made in the global snapshot are visible immediately. Writes made while
 * a [MutableSnapshot] is active are isolated until that snapshot is applied.
 */
interface MutableState<T> : State<T> {

    override var value: T

    operator fun component1(): T = value

    operator fun component2(): (T) -> Unit = { value = it }

    /** Mutable delegation: `var current by state`. */
    override operator fun getValue(thisRef: Any?, property: KProperty<*>): T = value

    operator fun setValue(thisRef: Any?, property: KProperty<*>, newValue: T) {
        value = newValue
    }
}

/** A [MutableState] specialized for [Int] values. */
interface MutableIntState : MutableState<Int> {

    var intValue: Int
}

/** A [MutableState] specialized for [Long] values. */
interface MutableLongState : MutableState<Long> {

    var longValue: Long
}

/** A [MutableState] specialized for [Float] values. */
interface MutableFloatState : MutableState<Float> {

    var floatValue: Float
}

/** A [MutableState] specialized for [Double] values. */
interface MutableDoubleState : MutableState<Double> {

    var doubleValue: Double
}

/** Policy that decides whether two values of a state are equivalent. */
fun interface SnapshotMutationPolicy<T> {

    fun equivalent(previous: T, next: T): Boolean
}

private object StructuralPolicy : SnapshotMutationPolicy<Any?> {
    override fun equivalent(previous: Any?, next: Any?) = previous == next
}

/** Serializes global commits and snapshot apply conflict checks. */
private val snapshotWriteLock = reentrantLock()

/**
 * Result of resolving a concurrent snapshot write against the current value.
 *
 * [Reject] keeps the strict snapshot behavior and fails the whole apply.
 * [KeepCurrent] drops this snapshot's write while keeping unrelated writes.
 * [AcceptProposed] commits the snapshot's proposed value.
 * [Replace] commits an arbitrary merged value.
 */
sealed interface SnapshotConflictResolution {
    data object Reject : SnapshotConflictResolution
    data object KeepCurrent : SnapshotConflictResolution
    data object AcceptProposed : SnapshotConflictResolution
    data class Replace(val value: Any?) : SnapshotConflictResolution
}

/**
 * Decides how a conflicting write is merged when applying a mutable snapshot.
 *
 * [state] is the observable state object, [base] is the value observed when the
 * snapshot took its write, [current] is the currently committed value, and
 * [proposed] is the value written in the snapshot.
 */
fun interface SnapshotConflictResolver {
    fun resolve(state: Any, base: Any?, current: Any?, proposed: Any?): SnapshotConflictResolution
}

/** Built-in resolvers for common multi-writer snapshot workloads. */
object SnapshotConflictResolvers {

    /** Rejects every conflict; equivalent to the default strict snapshot behavior. */
    fun strict(): SnapshotConflictResolver = SnapshotConflictResolver { _, _, _, _ ->
        SnapshotConflictResolution.Reject
    }

    /** Keeps the already committed value when two snapshots conflict. */
    fun keepCurrent(): SnapshotConflictResolver = SnapshotConflictResolver { _, _, _, _ ->
        SnapshotConflictResolution.KeepCurrent
    }

    /** Last-writer-wins conflict resolution. */
    fun acceptProposed(): SnapshotConflictResolver = SnapshotConflictResolver { _, _, _, _ ->
        SnapshotConflictResolution.AcceptProposed
    }

    /**
     * Merges immutable collection states by applying the snapshot's delta from
     * [SnapshotConflictResolver.resolve]'s base value onto the current value.
     *
     * Map edits merge per key, set edits union additions/removals, and list edits
     * merge appended/prepended regions. Scalar states fall back to accepting the
     * proposed value. This resolver is deterministic and lock-free; callers can
     * compose their own resolver for domain-specific invariants.
     */
    fun mergeCollections(): SnapshotConflictResolver = SnapshotConflictResolver { _, base, current, proposed ->
        when {
            base is Map<*, *> && current is Map<*, *> && proposed is Map<*, *> ->
                SnapshotConflictResolution.Replace(mergeMaps(base, current, proposed))
            base is Set<*> && current is Set<*> && proposed is Set<*> ->
                SnapshotConflictResolution.Replace(mergeSets(base, current, proposed))
            base is List<*> && current is List<*> && proposed is List<*> ->
                SnapshotConflictResolution.Replace(mergeLists(base, current, proposed))
            else -> SnapshotConflictResolution.AcceptProposed
        }
    }

    private fun mergeMaps(
        base: Map<*, *>,
        current: Map<*, *>,
        proposed: Map<*, *>,
    ): Map<Any?, Any?> {
        val result = LinkedHashMap<Any?, Any?>(current.size + proposed.size)
        result.putAll(current)
        for ((key, proposedValue) in proposed) {
            if (!base.containsKey(key)) {
                if (!current.containsKey(key) || current[key] == proposedValue) {
                    result[key] = proposedValue
                } else {
                    // Both writers inserted the same key with different values;
                    // the snapshot being applied wins deterministically.
                    result[key] = proposedValue
                }
            } else if (proposedValue != base[key]) {
                if (current[key] == base[key] || current[key] == proposedValue) {
                    result[key] = proposedValue
                } else {
                    result[key] = proposedValue
                }
            } else if (!current.containsKey(key)) {
                // Current deleted a key that this snapshot did not touch.
                result.remove(key)
            }
        }
        for (key in base.keys) {
            if (!proposed.containsKey(key) && current[key] == base[key]) {
                result.remove(key)
            }
        }
        return result
    }

    private fun mergeSets(base: Set<*>, current: Set<*>, proposed: Set<*>): Set<Any?> {
        val result = LinkedHashSet<Any?>(current.size + proposed.size)
        result.addAll(current)
        for (item in base) {
            if (item !in proposed) result.remove(item)
        }
        for (item in proposed) {
            if (item !in base) result.add(item)
        }
        return result
    }

    private fun mergeLists(base: List<*>, current: List<*>, proposed: List<*>): List<Any?> {
        if (proposed == base) return current.toList()
        if (current == base) return proposed.toList()
        var prefix = 0
        val minPrefix = minOf(base.size, proposed.size)
        while (prefix < minPrefix && base[prefix] == proposed[prefix]) prefix++
        var suffix = 0
        val maxSuffix = minOf(base.size - prefix, proposed.size - prefix)
        while (suffix < maxSuffix && base[base.size - 1 - suffix] == proposed[proposed.size - 1 - suffix]) suffix++
        val removedStart = prefix
        val removedEnd = base.size - suffix
        val inserted = proposed.subList(prefix, proposed.size - suffix)
        val result = ArrayList<Any?>(current.size + inserted.size)
        result.addAll(current)
        // Pure append/prepend changes commute with concurrent changes at the
        // opposite end; otherwise replace the changed base range if it still
        // matches the current value.
        if (removedStart == base.size && inserted.isNotEmpty()) {
            result.addAll(inserted)
        } else if (removedStart == 0 && removedEnd == 0 && inserted.isNotEmpty()) {
            result.addAll(0, inserted)
        } else {
            val matches = current.size >= removedEnd && current.size - (removedEnd - removedStart) + inserted.size >= 0 &&
                removedStart <= current.size && removedEnd <= current.size &&
                current.subList(removedStart, removedEnd) == base.subList(removedStart, removedEnd)
            if (matches) {
                result.subList(removedStart, removedEnd).clear()
                result.addAll(removedStart, inserted)
            } else if (current.isNotEmpty() && base.isNotEmpty() && current.last() == base.last()) {
                result.addAll(inserted)
            } else {
                result.addAll(inserted)
            }
        }
        return result
    }
}

private object ReferentialPolicy : SnapshotMutationPolicy<Any?> {
    override fun equivalent(previous: Any?, next: Any?) = previous === next
}

private object NeverEqualPolicy : SnapshotMutationPolicy<Any?> {
    override fun equivalent(previous: Any?, next: Any?) = false
}

@Suppress("UNCHECKED_CAST")
fun <T> structuralEqualityPolicy(): SnapshotMutationPolicy<T> = StructuralPolicy as SnapshotMutationPolicy<T>

@Suppress("UNCHECKED_CAST")
fun <T> referentialEqualityPolicy(): SnapshotMutationPolicy<T> = ReferentialPolicy as SnapshotMutationPolicy<T>

@Suppress("UNCHECKED_CAST")
fun <T> neverEqualPolicy(): SnapshotMutationPolicy<T> = NeverEqualPolicy as SnapshotMutationPolicy<T>

internal fun savedMutationPolicy(state: MutableState<*>): String {
    val policy = (state as? SnapshotMutableStateImpl<*>)?.policy
    return when {
        policy === StructuralPolicy -> "structural"
        policy === ReferentialPolicy -> "referential"
        policy === NeverEqualPolicy -> "neverEqual"
        else -> throw IllegalArgumentException("Supply a Saver for this MutableState implementation or mutation policy")
    }
}

internal fun restoredMutationPolicy(name: String): SnapshotMutationPolicy<Any?> = when (name) {
    "structural" -> StructuralPolicy
    "referential" -> ReferentialPolicy
    "neverEqual" -> NeverEqualPolicy
    else -> throw IllegalArgumentException("Unknown saved mutation policy $name")
}

fun <T> mutableStateOf(
    value: T,
    policy: SnapshotMutationPolicy<T> = structuralEqualityPolicy(),
): MutableState<T> = SnapshotMutableStateImpl(value, policy)

fun mutableIntStateOf(value: Int): MutableIntState =
    SnapshotMutableIntStateImpl(value, structuralEqualityPolicy())

fun mutableLongStateOf(value: Long): MutableLongState =
    SnapshotMutableLongStateImpl(value, structuralEqualityPolicy())

fun mutableFloatStateOf(value: Float): MutableFloatState =
    SnapshotMutableFloatStateImpl(value, structuralEqualityPolicy())

fun mutableDoubleStateOf(value: Double): MutableDoubleState =
    SnapshotMutableDoubleStateImpl(value, structuralEqualityPolicy())

/**
 * A versioned state record stored by the snapshot system.
 *
 * Records are intentionally internal: user code observes state through
 * [State] and [Snapshot].
 */
internal interface SnapshotStateRecord {

    var version: Int

    /** Reads the value visible in [snapshot], or the committed value. */
    fun readValue(snapshot: Snapshot): Any?

    /** Writes a value in [snapshot]. */
    fun writeValue(snapshot: Snapshot, newValue: Any?)

    /** Commits a value from an applied snapshot. */
    fun commitValue(newValue: Any?)

    /** The mutation policy used for conflict detection. */
    fun equivalent(previous: Any?, next: Any?): Boolean

    /** The committed value, ignoring any snapshot. */
    val committedValue: Any?
}

private open class SnapshotMutableStateImpl<T>(
    initialValue: T,
    val policy: SnapshotMutationPolicy<T>,
) : MutableState<T>, SnapshotStateRecord {

    @Volatile
    private var committed: T = initialValue

    @Volatile
    override var version: Int = 0

    override val committedValue: Any? get() = committed

    override var value: T
        get() {
            val context = runtimeThreadContext()
            val observer = context.readObserver
            val snapshot = context.snapshot
            if (snapshot === GlobalSnapshot) {
                if (observer == null && !SnapshotObservation.hasGlobalReadObservers()) return committed
                if (observer != null) observer(this)
                SnapshotObservation.notifyReadObservers(this)
                return committed
            }
            if (observer != null) observer(this)
            SnapshotObservation.notifyReadObservers(this)
            if (snapshot is MutableSnapshot) {
                snapshot.notifyRead(this)
                return snapshot.readState(this) as T
            }
            snapshot.notifyRead(this)
            return committed
        }
        set(newValue) {
            val context = runtimeThreadContext()
            val snapshot = context.snapshot
            if (snapshot is MutableSnapshot) {
                snapshotWriteLock.withLock {
                    val current = snapshot.readState(this)
                    if (policy.equivalent(current as T, newValue)) return
                    val record = snapshot.changes.getOrPut(this) {
                        val base = snapshot.baseForWrite(this)
                        StateRecord(
                            value = current,
                            initialVersion = base?.version ?: version,
                            initialValue = base?.value ?: current,
                        )
                    }
                    record.value = newValue
                }
                snapshot.notifyWrite(this)
            } else {
                check(snapshot === GlobalSnapshot) { "Cannot write state inside a read-only snapshot" }
                if (policy.equivalent(committed, newValue)) return
                snapshotWriteLock.withLock {
                    if (policy.equivalent(committed, newValue)) return
                    committed = newValue
                    version++
                }
                ApplyObservation.schedule(this)
                val writeObserver = context.writeObserver
                if (writeObserver != null) writeObserver(this)
                SnapshotObservation.notifyWriteObservers(this)
            }
        }

    override fun readValue(snapshot: Snapshot): Any? =
        if (snapshot is MutableSnapshot) snapshot.readState(this) else committed

    override fun writeValue(snapshot: Snapshot, newValue: Any?) {
        @Suppress("UNCHECKED_CAST")
        value = newValue as T
    }

    override fun commitValue(newValue: Any?) {
        @Suppress("UNCHECKED_CAST")
        committed = newValue as T
        version++
    }

    override fun equivalent(previous: Any?, next: Any?): Boolean {
        @Suppress("UNCHECKED_CAST")
        return policy.equivalent(previous as T, next as T)
    }

    override fun toString(): String = "MutableState(${value})"
}

private class SnapshotMutableIntStateImpl(
    initialValue: Int,
    policy: SnapshotMutationPolicy<Int>,
) : SnapshotMutableStateImpl<Int>(initialValue, policy), MutableIntState {

    override var intValue: Int
        get() = value
        set(value) {
            this.value = value
        }
}

private class SnapshotMutableLongStateImpl(
    initialValue: Long,
    policy: SnapshotMutationPolicy<Long>,
) : SnapshotMutableStateImpl<Long>(initialValue, policy), MutableLongState {

    override var longValue: Long
        get() = value
        set(value) {
            this.value = value
        }
}

private class SnapshotMutableFloatStateImpl(
    initialValue: Float,
    policy: SnapshotMutationPolicy<Float>,
) : SnapshotMutableStateImpl<Float>(initialValue, policy), MutableFloatState {

    override var floatValue: Float
        get() = value
        set(value) {
            this.value = value
        }
}

private class SnapshotMutableDoubleStateImpl(
    initialValue: Double,
    policy: SnapshotMutationPolicy<Double>,
) : SnapshotMutableStateImpl<Double>(initialValue, policy), MutableDoubleState {

    override var doubleValue: Double
        get() = value
        set(value) {
            this.value = value
        }
}

internal class StateRecord(
    var value: Any?,
    val initialVersion: Int,
    val initialValue: Any? = value,
)

/** Value and version observed when a snapshot first read a state. */
internal data class SnapshotReadBase(val value: Any?, val version: Int)

/**
 * A snapshot of the observable state.
 *
 * Mutable snapshots keep isolated writes and commit them atomically. Multiple
 * threads may take and apply snapshots concurrently; conflicting writes are
 * resolved by the snapshot's [SnapshotConflictResolver] (strict rejection by
 * default, with [SnapshotConflictResolvers.mergeCollections] available for
 * list/map/set appends). Nested mutable snapshots merge into their parent
 * before the top-level commit.
 */
abstract class Snapshot internal constructor() : AutoCloseable {

    internal open fun notifyRead(state: Any) = Unit

    internal open fun notifyWrite(state: Any) = Unit

    /** Runs [block] with this snapshot installed as the current snapshot. */
    open fun <T> enter(block: () -> T): T {
        val previous = Snapshot.enter(this)
        try {
            return block()
        } finally {
            Snapshot.exit(previous)
        }
    }

    override fun close() = Unit

    companion object {

        /** The snapshot visible to the current thread. */
        var current: Snapshot
            get() = runtimeThreadContext().snapshot
            private set(value) {
                runtimeThreadContext().snapshot = value
            }

        /** Takes a read-only view of the committed global state. */
        fun takeSnapshot(readObserver: ((Any) -> Unit)? = null): Snapshot =
            if (readObserver == null) GlobalSnapshot else ReadOnlySnapshot(readObserver)

        /** Takes an isolated snapshot whose writes are visible only inside it. */
        fun takeMutableSnapshot(
            readObserver: ((Any) -> Unit)? = null,
            writeObserver: ((Any) -> Unit)? = null,
            conflictResolver: SnapshotConflictResolver? = null,
        ): MutableSnapshot = MutableSnapshot(
            parent = current as? MutableSnapshot,
            readObserver = readObserver,
            writeObserver = writeObserver,
            conflictResolver = conflictResolver,
        )

        /**
         * Explicitly takes a nested mutable snapshot. When called outside a
         * mutable snapshot, the returned snapshot is top-level.
         */
        fun takeNestedMutableSnapshot(
            readObserver: ((Any) -> Unit)? = null,
            writeObserver: ((Any) -> Unit)? = null,
            conflictResolver: SnapshotConflictResolver? = null,
        ): MutableSnapshot = takeMutableSnapshot(readObserver, writeObserver, conflictResolver)

        /** Invalidates apply observers for writes that have not been dispatched. */
        fun notifyObjectsInitialized() = sendApplyNotifications()

        /**
         * Registers observers for all state reads and writes.
         * [ObserverHandle.dispose] removes them.
         */
        fun observe(
            readObserver: ((Any) -> Unit)? = null,
            writeObserver: ((Any) -> Unit)? = null,
        ): ObserverHandle {
            val read = readObserver?.let(SnapshotObservation::addReadObserver)
            val write = writeObserver?.let(SnapshotObservation::addWriteObserver)
            return ObserverHandle {
                read?.let(SnapshotObservation::removeReadObserver)
                write?.let(SnapshotObservation::removeWriteObserver)
            }
        }

        /**
         * Registers an observer for state changes applied to the global snapshot.
         * Global writes are batched until [sendApplyNotifications]; top-level
         * [MutableSnapshot.apply] commits notify immediately with that snapshot.
         */
        fun registerApplyObserver(observer: (Set<Any>, Snapshot) -> Unit): ObserverHandle =
            ApplyObservation.addObserver(observer)

        /** Dispatches pending global state writes to registered apply observers. */
        fun sendApplyNotifications() = ApplyObservation.flush(GlobalSnapshot)

        internal fun enter(snapshot: Snapshot): Snapshot {
            val previous = current
            current = snapshot
            return previous
        }

        internal fun exit(previous: Snapshot) {
            current = previous
        }

        /** Registers for every global state write, before or after snapshot apply. */
        fun registerGlobalWriteObserver(observer: (Any) -> Unit): ObserverHandle =
            addWriteObserver(observer)

        internal fun addWriteObserver(observer: (Any) -> Unit): ObserverHandle {
            val registration = SnapshotObservation.addWriteObserver(observer)
            return ObserverHandle { SnapshotObservation.removeWriteObserver(registration) }
        }
    }
}

/** Takes a read-only snapshot of the current thread's visible state. */
fun takeSnapshot(readObserver: ((Any) -> Unit)? = null): Snapshot =
    Snapshot.takeSnapshot(readObserver)

/** Takes an isolated mutable snapshot of the current thread's visible state. */
fun takeMutableSnapshot(
    readObserver: ((Any) -> Unit)? = null,
    writeObserver: ((Any) -> Unit)? = null,
    conflictResolver: SnapshotConflictResolver? = null,
): MutableSnapshot = Snapshot.takeMutableSnapshot(readObserver, writeObserver, conflictResolver)

/**
 * Runs [block] inside a top-level mutable snapshot and applies it atomically.
 * Throws [IllegalStateException] when another writer changed a state touched by
 * the snapshot, giving callers explicit retry semantics.
 */
fun <T> withMutableSnapshot(block: () -> T): T = withMutableSnapshot(null, block)

/** Runs [block] in a mutable snapshot using [conflictResolver] for concurrent writes. */
fun <T> withMutableSnapshot(conflictResolver: SnapshotConflictResolver?, block: () -> T): T {
    val snapshot = Snapshot.takeMutableSnapshot(conflictResolver = conflictResolver)
    try {
        val result = snapshot.enter(block)
        when (val applied = snapshot.apply()) {
            SnapshotApplyResult.Success -> return result
            is SnapshotApplyResult.Failure -> error(
                "Snapshot apply failed due to conflicting writes to ${applied.conflictingStates.size} state(s)",
            )
        }
    } finally {
        snapshot.close()
    }
}

private class ReadOnlySnapshot(
    private val readObserver: ((Any) -> Unit)?,
) : Snapshot() {

    override fun notifyRead(state: Any) {
        readObserver?.invoke(state)
    }

    override fun toString(): String = "ReadOnlySnapshot"
}

class ObserverHandle internal constructor(
    private val closeAction: () -> Unit,
) : AutoCloseable {

    @Volatile
    private var closed = false

    override fun close() {
        if (closed) return
        closed = true
        closeAction()
    }
}

internal object GlobalSnapshot : Snapshot() {
    override fun toString(): String = "GlobalSnapshot"
}

/**
 * A mutable snapshot. Changes are isolated until [apply] commits them.
 */
class MutableSnapshot internal constructor(
    private val parent: MutableSnapshot?,
    private val readObserver: ((Any) -> Unit)?,
    private val writeObserver: ((Any) -> Unit)?,
    private val conflictResolver: SnapshotConflictResolver? = null,
) : Snapshot(), AutoCloseable {

    internal val changes = LinkedHashMap<SnapshotStateRecord, StateRecord>()

    private val readBases = HashMap<SnapshotStateRecord, SnapshotReadBase>()

    internal fun baseForWrite(state: SnapshotStateRecord): SnapshotReadBase? = readBases[state]

    @Volatile
    private var disposed = false

    internal override fun notifyRead(state: Any) {
        readObserver?.invoke(state)
    }

    internal override fun notifyWrite(state: Any) {
        writeObserver?.invoke(state)
    }

    /** Reads [state] through this snapshot and its enclosing snapshots. */
    internal fun readState(state: SnapshotStateRecord): Any? {
        return snapshotWriteLock.withLock {
            changes[state]?.let { return@withLock it.value }
            val enclosing = parent
            if (enclosing != null) {
                val value = enclosing.readState(state)
                if (!readBases.containsKey(state)) {
                    readBases[state] = SnapshotReadBase(value, 0)
                }
                value
            } else {
                val value = state.committedValue
                // Capture value and version together under the write lock so a
                // concurrent apply cannot turn an older read into a lost write.
                if (!readBases.containsKey(state)) {
                    readBases[state] = SnapshotReadBase(value, state.version)
                }
                value
            }
        }
    }

    override fun <T> enter(block: () -> T): T {
        check(!disposed) { "Snapshot has been disposed" }
        return super.enter(block)
    }

    /**
     * Commits all writes atomically. Nested snapshots merge into their parent;
     * only a top-level snapshot commits to global state. Returns
     * [SnapshotApplyResult.Failure] without applying anything if a state was
     * concurrently modified.
     */
    fun apply(): SnapshotApplyResult {
        check(!disposed) { "Snapshot has been disposed" }
        var applied: List<SnapshotStateRecord>? = null
        val updates = ArrayList<Pair<SnapshotStateRecord, Any?>>(changes.size)
        val rejected = ArrayList<SnapshotStateRecord>()
        snapshotWriteLock.withLock {
            for ((state, record) in changes) {
                val current = if (parent == null) state.committedValue else parent.readState(state)
                val conflict = if (parent == null) {
                    state.version != record.initialVersion && conflictsWith(state, record, current)
                } else {
                    conflictsWith(state, record, current)
                }
                val next = if (!conflict) {
                    record.value
                } else {
                    val resolution = conflictResolver?.resolve(state, record.initialValue, current, record.value)
                        ?: SnapshotConflictResolution.Reject
                    when (resolution) {
                        SnapshotConflictResolution.Reject -> {
                            rejected.add(state)
                            continue
                        }
                        SnapshotConflictResolution.KeepCurrent -> continue
                        SnapshotConflictResolution.AcceptProposed -> record.value
                        is SnapshotConflictResolution.Replace -> resolution.value
                    }
                }
                updates.add(state to next)
            }
            if (rejected.isNotEmpty()) {
                return SnapshotApplyResult.Failure(rejected)
            }
            if (parent == null) {
                val changed = ArrayList<SnapshotStateRecord>(updates.size)
                for ((state, next) in updates) {
                    if (!state.equivalent(state.committedValue, next)) {
                        state.commitValue(next)
                        changed.add(state)
                    }
                }
                applied = changed
            } else {
                for ((state, next) in updates) {
                    val existing = parent.changes[state]
                    if (existing != null) {
                        if (!state.equivalent(existing.value, next)) existing.value = next
                    } else {
                        val record = changes.getValue(state)
                        parent.changes[state] = StateRecord(next, record.initialVersion, record.initialValue)
                    }
                }
            }
            changes.clear()
            readBases.clear()
        }
        val committed = applied.orEmpty()
        committed.forEach { notifyStateWrite(it) }
        if (committed.isNotEmpty()) ApplyObservation.dispatch(committed.toSet(), this)
        return SnapshotApplyResult.Success
    }

    private fun conflictsWith(state: SnapshotStateRecord, record: StateRecord, current: Any?): Boolean {
        if (state.equivalent(current, record.initialValue)) return false
        // Another writer already produced the same value; applying is idempotent.
        if (state.equivalent(current, record.value)) return false
        return true
    }

    override fun close() {
        disposed = true
        changes.clear()
        readBases.clear()
    }
}

sealed interface SnapshotApplyResult {

    data object Success : SnapshotApplyResult

    data class Failure(val conflictingStates: List<Any>) : SnapshotApplyResult
}

internal class ObserverRegistration(val callback: (Any) -> Unit) {

    @Volatile
    var active: Boolean = true

    fun dispatch(state: Any) {
        if (active) callback(state)
    }
}

private class ObserverSet {

    @Volatile
    private var entries: Array<ObserverRegistration> = emptyArray()

    @Volatile
    var nonEmpty: Boolean = false
        private set

    private val lock = reentrantLock()

    fun add(callback: (Any) -> Unit): ObserverRegistration {
        val registration = ObserverRegistration(callback)
        lock.withLock {
            val old = entries
            entries = Array(old.size + 1) { index ->
                if (index < old.size) old[index] else registration
            }
            nonEmpty = true
        }
        return registration
    }

    fun remove(registration: ObserverRegistration) {
        registration.active = false
        lock.withLock {
            if (entries.none { it === registration }) return
            entries = entries.filterNot { it === registration }.toTypedArray()
            nonEmpty = entries.isNotEmpty()
        }
    }

    fun dispatch(state: Any) {
        for (entry in entries) entry.dispatch(state)
    }

    fun isEmpty(): Boolean = !nonEmpty
}

internal object SnapshotObservation {

    var readObserver: ((Any) -> Unit)?
        get() = runtimeThreadContext().readObserver
        set(value) {
            runtimeThreadContext().readObserver = value
        }

    var writeObserver: ((Any) -> Unit)?
        get() = runtimeThreadContext().writeObserver
        set(value) {
            runtimeThreadContext().writeObserver = value
        }

    private val readObservers = ObserverSet()

    private val writeObservers = ObserverSet()

    fun addReadObserver(observer: (Any) -> Unit): ObserverRegistration = readObservers.add(observer)

    fun removeReadObserver(registration: ObserverRegistration) = readObservers.remove(registration)

    fun addWriteObserver(observer: (Any) -> Unit): ObserverRegistration = writeObservers.add(observer)

    fun removeWriteObserver(registration: ObserverRegistration) = writeObservers.remove(registration)

    fun hasReadObservers(): Boolean = readObserver != null || readObservers.nonEmpty

    fun notifyRead(state: Any) {
        readObserver?.invoke(state)
        readObservers.dispatch(state)
    }

    fun notifyWrite(state: Any) {
        writeObserver?.invoke(state)
        writeObservers.dispatch(state)
    }

    fun hasGlobalReadObservers(): Boolean = readObservers.nonEmpty

    fun notifyReadObservers(state: Any) {
        val observers = readObservers
        if (observers.nonEmpty) observers.dispatch(state)
    }

    fun notifyWriteObservers(state: Any) {
        val observers = writeObservers
        if (observers.nonEmpty) observers.dispatch(state)
    }
}

internal fun notifyStateRead(state: Any) {
    val context = runtimeThreadContext()
    val observer = context.readObserver
    if (observer != null) observer(state)
    SnapshotObservation.notifyReadObservers(state)
    val snapshot = context.snapshot
    if (snapshot !== GlobalSnapshot) snapshot.notifyRead(state)
}

internal fun notifyStateWrite(state: Any) {
    val context = runtimeThreadContext()
    val observer = context.writeObserver
    if (observer != null) observer(state)
    SnapshotObservation.notifyWriteObservers(state)
}

private class ApplyObserverRegistration(val callback: (Set<Any>, Snapshot) -> Unit) {
    @Volatile
    var active: Boolean = true

    fun dispatch(states: Set<Any>, snapshot: Snapshot) {
        if (active) callback(states, snapshot)
    }
}

private object ApplyObservation {

    private val lock = reentrantLock()
    private val pending = LinkedHashSet<Any>()

    @Volatile
    private var observers: Array<ApplyObserverRegistration> = emptyArray()

    fun addObserver(callback: (Set<Any>, Snapshot) -> Unit): ObserverHandle {
        val registration = ApplyObserverRegistration(callback)
        lock.withLock {
            observers = observers + registration
        }
        return ObserverHandle {
            registration.active = false
            lock.withLock {
                observers = observers.filterNot { it === registration }.toTypedArray()
                if (observers.isEmpty()) pending.clear()
            }
        }
    }

    fun schedule(state: Any) {
        if (observers.isEmpty()) return
        lock.withLock { pending.add(state) }
    }

    fun flush(snapshot: Snapshot) {
        val states = lock.withLock {
            if (pending.isEmpty()) return
            val snapshotStates = LinkedHashSet(pending)
            pending.clear()
            snapshotStates
        }
        dispatch(states, snapshot)
    }

    fun dispatch(states: Set<Any>, snapshot: Snapshot) {
        val active = observers
        if (active.isEmpty()) return
        for (observer in active) observer.dispatch(states, snapshot)
    }
}
