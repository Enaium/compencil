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

import kotlin.collections.AbstractMutableList
import kotlin.collections.AbstractMutableMap
import kotlin.collections.AbstractMutableSet

/**
 * A snapshot-observed mutable list backed by an immutable list copy.
 *
 * Reads register the current snapshot observer, and every mutation replaces
 * the backing list through [MutableState], so snapshot isolation, conflict
 * checks, and recomposition invalidation match scalar state.
 */
class SnapshotStateList<T> internal constructor(
    initial: List<T>,
) : AbstractMutableList<T>(), State<List<T>> {

    private val state: MutableState<List<T>> = mutableStateOf(initial.toList())

    override val value: List<T> get() = state.value

    override val size: Int get() = state.value.size

    override fun get(index: Int): T = state.value[index]

    override fun set(index: Int, element: T): T {
        val previous = state.value
        val current = previous[index]
        if (previous.size == 0) return current
        val copy = ArrayList<T>(previous.size)
        copy.addAll(previous)
        copy[index] = element
        state.value = copy
        return current
    }

    override fun add(index: Int, element: T) {
        val previous = state.value
        val copy = ArrayList<T>(previous.size + 1)
        copy.addAll(previous)
        copy.add(index, element)
        state.value = copy
    }

    override fun add(element: T): Boolean {
        val previous = state.value
        val copy = ArrayList<T>(previous.size + 1)
        copy.addAll(previous)
        copy.add(element)
        state.value = copy
        return true
    }

    override fun addAll(elements: Collection<T>): Boolean {
        if (elements.isEmpty()) return false
        val previous = state.value
        val copy = ArrayList<T>(previous.size + elements.size)
        copy.addAll(previous)
        copy.addAll(elements)
        state.value = copy
        return true
    }

    override fun addAll(index: Int, elements: Collection<T>): Boolean {
        if (elements.isEmpty()) return false
        val previous = state.value
        val copy = ArrayList<T>(previous.size + elements.size)
        copy.addAll(previous)
        copy.addAll(index, elements)
        state.value = copy
        return true
    }

    override fun removeAt(index: Int): T {
        val previous = state.value
        val removed = previous[index]
        val copy = ArrayList<T>(previous.size - 1)
        for (i in previous.indices) if (i != index) copy.add(previous[i])
        state.value = copy
        return removed
    }

    override fun remove(element: T): Boolean {
        val previous = state.value
        val index = previous.indexOf(element)
        if (index < 0) return false
        removeAt(index)
        return true
    }

    override fun removeAll(elements: Collection<T>): Boolean {
        if (elements.isEmpty()) return false
        val previous = state.value
        val copy = ArrayList<T>(previous.size)
        var changed = false
        for (item in previous) {
            if (item in elements) changed = true else copy.add(item)
        }
        if (!changed) return false
        state.value = copy
        return true
    }

    override fun retainAll(elements: Collection<T>): Boolean {
        val previous = state.value
        val copy = ArrayList<T>(previous.size)
        var changed = false
        for (item in previous) {
            if (item in elements) copy.add(item) else changed = true
        }
        if (!changed) return false
        state.value = copy
        return true
    }

    override fun clear() {
        if (state.value.isEmpty()) return
        state.value = emptyList()
    }

    override fun contains(element: T): Boolean = state.value.contains(element)

    override fun containsAll(elements: Collection<T>): Boolean = state.value.containsAll(elements)

    override fun indexOf(element: T): Int = state.value.indexOf(element)

    override fun lastIndexOf(element: T): Int = state.value.lastIndexOf(element)

    override fun iterator(): MutableIterator<T> = listIterator(0)

    override fun listIterator(): MutableListIterator<T> = listIterator(0)

    override fun listIterator(index: Int): MutableListIterator<T> {
        val snapshot = ArrayList(state.value)
        if (index !in 0..snapshot.size) {
            throw IndexOutOfBoundsException("Index $index out of bounds for length ${snapshot.size}")
        }
        var cursor = index
        var last = -1
        var liveReference: List<T> = state.value
        return object : MutableListIterator<T> {
            override fun hasNext(): Boolean = cursor < snapshot.size

            override fun next(): T {
                if (cursor >= snapshot.size) throw NoSuchElementException()
                last = cursor
                cursor++
                return snapshot[last]
            }

            override fun hasPrevious(): Boolean = cursor > 0

            override fun previous(): T {
                if (cursor <= 0) throw NoSuchElementException()
                cursor--
                last = cursor
                return snapshot[last]
            }

            override fun nextIndex(): Int = cursor

            override fun previousIndex(): Int = cursor - 1

            private fun ensureLiveUnchanged() {
                if (this@SnapshotStateList.state.value !== liveReference) {
                    throw ConcurrentModificationException("List was modified outside its iterator")
                }
            }

            private fun refreshLiveReference() {
                liveReference = this@SnapshotStateList.state.value
            }

            override fun remove() {
                if (last < 0) throw IllegalStateException()
                ensureLiveUnchanged()
                val index = last
                snapshot.removeAt(index)
                this@SnapshotStateList.removeAt(index)
                refreshLiveReference()
                cursor = index
                last = -1
            }

            override fun set(element: T) {
                if (last < 0) throw IllegalStateException()
                ensureLiveUnchanged()
                snapshot[last] = element
                this@SnapshotStateList.set(last, element)
                refreshLiveReference()
            }

            override fun add(element: T) {
                ensureLiveUnchanged()
                snapshot.add(cursor, element)
                this@SnapshotStateList.add(cursor, element)
                refreshLiveReference()
                cursor++
                last = -1
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is List<*> && state.value == other

    override fun hashCode(): Int = state.value.hashCode()

    override fun toString(): String = state.value.toString()
}

/**
 * A snapshot-observed mutable map backed by an immutable map copy.
 */
class SnapshotStateMap<K, V> internal constructor(
    initial: Map<K, V>,
) : AbstractMutableMap<K, V>(), State<Map<K, V>> {

    private val state: MutableState<Map<K, V>> = mutableStateOf(LinkedHashMap(initial))

    override val value: Map<K, V> get() = state.value

    override val size: Int get() = state.value.size

    override fun containsKey(key: K): Boolean = state.value.containsKey(key)

    override fun containsValue(value: V): Boolean = state.value.containsValue(value)

    override fun get(key: K): V? = state.value[key]

    override fun put(key: K, value: V): V? {
        val previous = state.value
        val old = previous[key]
        if (previous.containsKey(key) && old == value) return old
        val copy = LinkedHashMap<K, V>(previous.size + 1)
        copy.putAll(previous)
        copy[key] = value
        state.value = copy
        return old
    }

    override fun putAll(from: Map<out K, V>) {
        if (from.isEmpty()) return
        val previous = state.value
        val copy = LinkedHashMap<K, V>(previous.size + from.size)
        copy.putAll(previous)
        copy.putAll(from)
        state.value = copy
    }

    override fun remove(key: K): V? {
        val previous = state.value
        if (!previous.containsKey(key)) return null
        val old = previous[key]
        val copy = LinkedHashMap<K, V>(previous.size)
        for ((k, v) in previous) if (k != key) copy[k] = v
        state.value = copy
        return old
    }

    override fun clear() {
        if (state.value.isEmpty()) return
        state.value = emptyMap()
    }

    override val entries: MutableSet<MutableMap.MutableEntry<K, V>>
        get() = EntrySet()

    private inner class EntrySet : AbstractMutableSet<MutableMap.MutableEntry<K, V>>() {
        override val size: Int get() = this@SnapshotStateMap.size

        override fun add(element: MutableMap.MutableEntry<K, V>): Boolean =
            throw UnsupportedOperationException("Adding entries directly is not supported")

        override fun clear() = this@SnapshotStateMap.clear()

        override fun contains(element: MutableMap.MutableEntry<K, V>): Boolean =
            this@SnapshotStateMap.value.containsKey(element.key) &&
                this@SnapshotStateMap.value[element.key] == element.value

        override fun remove(element: MutableMap.MutableEntry<K, V>): Boolean {
            val map = this@SnapshotStateMap.value
            if (map.containsKey(element.key) && map[element.key] == element.value) {
                this@SnapshotStateMap.remove(element.key)
                return true
            }
            return false
        }

        override fun iterator(): MutableIterator<MutableMap.MutableEntry<K, V>> {
            val snapshot = this@SnapshotStateMap.value
            val keys = snapshot.keys.toList()
            var index = 0
            var lastKey: K? = null
            var hasLast = false
            return object : MutableIterator<MutableMap.MutableEntry<K, V>> {
                override fun hasNext(): Boolean = index < keys.size
                override fun next(): MutableMap.MutableEntry<K, V> {
                    if (index >= keys.size) throw NoSuchElementException()
                    val key = keys[index++]
                    lastKey = key
                    hasLast = true
                    @Suppress("UNCHECKED_CAST")
                    val captured = snapshot[key] as V
                    val existedInSnapshot = snapshot.containsKey(key)
                    return object : MutableMap.MutableEntry<K, V> {
                        override val key: K get() = key
                        override val value: V
                            get() {
                                val live = this@SnapshotStateMap.value
                                if (live.containsKey(key)) {
                                    @Suppress("UNCHECKED_CAST")
                                    return live[key] as V
                                }
                                return captured
                            }
                        override fun setValue(newValue: V): V {
                            val live = this@SnapshotStateMap.value
                            val hadKey = live.containsKey(key)
                            @Suppress("UNCHECKED_CAST")
                            val old = this@SnapshotStateMap.put(key, newValue) as V
                            return if (hadKey) old else if (existedInSnapshot) captured else old
                        }
                    }
                }

                override fun remove() {
                    if (!hasLast) throw IllegalStateException()
                    this@SnapshotStateMap.remove(lastKey as K)
                    hasLast = false
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is Map<*, *> && state.value == other

    override fun hashCode(): Int = state.value.hashCode()

    override fun toString(): String = state.value.toString()
}

/**
 * A snapshot-observed mutable set backed by an immutable set copy.
 */
class SnapshotStateSet<T> internal constructor(
    initial: Set<T>,
) : AbstractMutableSet<T>(), State<Set<T>> {

    private val state: MutableState<Set<T>> = mutableStateOf(LinkedHashSet(initial))

    override val value: Set<T> get() = state.value

    override val size: Int get() = state.value.size

    override fun contains(element: T): Boolean = state.value.contains(element)

    override fun add(element: T): Boolean {
        val previous = state.value
        if (previous.contains(element)) return false
        val copy = LinkedHashSet<T>(previous.size + 1)
        copy.addAll(previous)
        copy.add(element)
        state.value = copy
        return true
    }

    override fun remove(element: T): Boolean {
        val previous = state.value
        if (!previous.contains(element)) return false
        val copy = LinkedHashSet<T>(previous.size.coerceAtLeast(2) - 1)
        for (item in previous) if (item != element) copy.add(item)
        state.value = copy
        return true
    }

    override fun clear() {
        if (state.value.isEmpty()) return
        state.value = emptySet()
    }

    override fun iterator(): MutableIterator<T> {
        val items = state.value.toList()
        var index = 0
        var lastIndex = -1
        return object : MutableIterator<T> {
            override fun hasNext(): Boolean = index < items.size

            override fun next(): T {
                if (index >= items.size) throw NoSuchElementException()
                lastIndex = index
                return items[index++]
            }

            override fun remove() {
                if (lastIndex < 0) throw IllegalStateException()
                val item = items[lastIndex]
                lastIndex = -1
                this@SnapshotStateSet.remove(item)
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is Set<*> && state.value == other

    override fun hashCode(): Int = state.value.hashCode()

    override fun toString(): String = state.value.toString()
}

/** Creates an empty snapshot-observed mutable set. */
fun <T> mutableStateSetOf(): SnapshotStateSet<T> = SnapshotStateSet(emptySet())

/** Creates a snapshot-observed mutable set initialized with [elements]. */
fun <T> mutableStateSetOf(vararg elements: T): SnapshotStateSet<T> =
    SnapshotStateSet(LinkedHashSet(elements.toList()))

/** Copies this collection into a snapshot-observed mutable set. */
fun <T> Collection<T>.toMutableStateSet(): SnapshotStateSet<T> =
    SnapshotStateSet(LinkedHashSet(this))

/** Creates an empty snapshot-observed mutable list. */
fun <T> mutableStateListOf(): SnapshotStateList<T> = SnapshotStateList(emptyList())

/** Creates a snapshot-observed mutable list initialized with [elements]. */
fun <T> mutableStateListOf(vararg elements: T): SnapshotStateList<T> = SnapshotStateList(elements.toList())

/** Copies this collection into a snapshot-observed mutable list. */
fun <T> Collection<T>.toMutableStateList(): SnapshotStateList<T> = SnapshotStateList(this.toList())

/** Creates an empty snapshot-observed mutable map. */
fun <K, V> mutableStateMapOf(): SnapshotStateMap<K, V> = SnapshotStateMap(emptyMap())

/** Creates a snapshot-observed mutable map initialized with [pairs]. */
fun <K, V> mutableStateMapOf(vararg pairs: Pair<K, V>): SnapshotStateMap<K, V> {
    val map = LinkedHashMap<K, V>(pairs.size)
    for ((key, value) in pairs) map[key] = value
    return SnapshotStateMap(map)
}

/** Copies this map into a snapshot-observed mutable map. */
fun <K, V> Map<K, V>.toMutableStateMap(): SnapshotStateMap<K, V> = SnapshotStateMap(this)
