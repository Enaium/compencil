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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StateCollectionsTest {

    @Test
    fun listSupportsMutableOperations() {
        val list = mutableStateListOf<Int>()
        assertTrue(list.add(1))
        assertTrue(list.addAll(listOf(2, 3)))
        list.add(1, 0)
        assertEquals(listOf(1, 0, 2, 3), list)
        assertEquals(0, list.set(1, 9))
        assertEquals(listOf(1, 9, 2, 3), list)
        assertTrue(list.addAll(1, listOf(4, 5)))
        assertEquals(listOf(1, 4, 5, 9, 2, 3), list)
        assertEquals(9, list.removeAt(3))
        assertTrue(list.remove(5))
        assertEquals(listOf(1, 4, 2, 3), list)
        assertTrue(list.removeAll(listOf(1, 4)))
        assertEquals(listOf(2, 3), list)
        assertTrue(list.retainAll(listOf(3)))
        assertEquals(listOf(3), list)
        list.clear()
        assertTrue(list.isEmpty())
    }

    @Test
    fun listCanBeReordered() {
        val list = mutableStateListOf(3, 1, 2)
        list.sortWith(compareBy { it })
        assertEquals(listOf(1, 2, 3), list)

        val moved = list.removeAt(0)
        list.add(moved)
        assertEquals(listOf(2, 3, 1), list)
    }

    @Test
    fun listConversionsAndBuilders() {
        val list = listOf(1, 2, 3).toMutableStateList()
        assertEquals(listOf(1, 2, 3), list)
        val empty = mutableStateListOf<String>()
        assertTrue(empty.isEmpty())
        assertTrue(list.containsAll(listOf(1, 3)))
        assertEquals(1, list.indexOf(2))
        assertEquals(2, list.lastIndexOf(3))
    }

    @Test
    fun setSupportsMutableOperationsAndConversion() {
        val set = mutableStateSetOf<String>()
        assertTrue(set.isEmpty())
        assertTrue(set.add("a"))
        assertFalse(set.add("a"))
        assertTrue(set.addAll(listOf("b", "c")))
        assertEquals(setOf("a", "b", "c"), set)
        assertTrue(set.contains("b"))
        assertTrue(set.containsAll(listOf("a", "c")))
        assertTrue(set.remove("b"))
        assertFalse(set.remove("missing"))
        assertEquals(setOf("a", "c"), set)

        val iterator = set.iterator()
        iterator.next()
        iterator.remove()
        assertEquals(1, set.size)
        assertEquals("c", set.single())

        assertEquals(setOf(1, 2), listOf(1, 2, 1).toMutableStateSet())
        set.clear()
        assertTrue(set.isEmpty())
    }

    @Test
    fun mapSupportsMutableOperationsAndViews() {
        val map = mutableStateMapOf<String, Int>()
        assertTrue(map.isEmpty())
        assertNull(map.put("a", 1))
        assertEquals(1, map.put("a", 2))
        assertEquals(2, map["a"])
        assertTrue(map.containsKey("a"))
        assertTrue(map.containsValue(2))
        assertEquals(setOf("a"), map.keys)
        assertEquals(listOf(2), map.values.toList())
        assertEquals(mapOf("a" to 2), map)
        assertEquals("{a=2}", map.toString())

        map.putAll(mapOf("x" to 1, "y" to 2))
        assertEquals(3, map.size)
        assertEquals(setOf("a", "x", "y"), map.keys)
        assertEquals(2, map.remove("a"))
        assertNull(map.remove("missing"))
        assertFalse(map.containsKey("a"))
        map.clear()
        assertTrue(map.isEmpty())
    }

    @Test
    fun mapEntryAndKeyViewsWriteThrough() {
        val map = mutableStateMapOf("a" to 1, "b" to 2)
        val entry = map.entries.first()
        assertEquals("a", entry.key)
        assertEquals(1, entry.setValue(10))
        assertEquals(10, entry.value)
        assertEquals(10, map["a"])

        val removed = map.keys.remove("a")
        assertTrue(removed)
        assertFalse(map.containsKey("a"))

        map["c"] = 3
        map.keys.first() // "b"
        assertTrue(map.values.remove(2))
        assertFalse(map.containsValue(2))
        map.clear()
        assertTrue(map.keys.isEmpty())
        assertTrue(map.entries.isEmpty())
        assertTrue(map.values.isEmpty())
    }

    @Test
    fun mapConversionsAndBuilders() {
        val map = mapOf("a" to 1, "b" to 2).toMutableStateMap()
        assertEquals(mapOf("a" to 1, "b" to 2), map)
        val duplicates = mutableStateMapOf("a" to 1, "a" to 2)
        assertEquals(2, duplicates["a"])
        assertTrue(mutableStateMapOf<String, Int>().isEmpty())
    }

    @Test
    fun listInvalidatesReadingComposition() {
        val recomposer = Recomposer()
        try {
            val list = mutableStateListOf<Int>()
            var executions = 0
            var observed = emptyList<Int>()
            val scope = recomposer.createScope {
                executions++
                observed = list.toList()
            }
            scope.recomposeNow()
            assertEquals(1, executions)
            list.add(1)
            assertTrue(recomposer.performRecompose())
            assertEquals(listOf(1), observed)
            assertEquals(2, executions)
            list.addAll(listOf(2, 3))
            assertTrue(recomposer.performRecompose())
            assertEquals(listOf(1, 2, 3), observed)
            assertEquals(3, executions)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun mapInvalidatesReadingComposition() {
        val recomposer = Recomposer()
        try {
            val map = mutableStateMapOf<String, Int>()
            var executions = 0
            var observed = emptyMap<String, Int>()
            val scope = recomposer.createScope {
                executions++
                observed = map.toMap()
            }
            scope.recomposeNow()
            map["a"] = 1
            assertTrue(recomposer.performRecompose())
            assertEquals(mapOf("a" to 1), observed)
            assertEquals(2, executions)
            map.remove("a")
            assertTrue(recomposer.performRecompose())
            assertEquals(emptyMap<String, Int>(), observed)
            assertEquals(3, executions)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun listMutationsAreIsolatedInMutableSnapshot() {
        val list = mutableStateListOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter {
                list.add(2)
                list[0] = 10
                assertEquals(listOf(10, 2), list.toList())
            }
            assertEquals(listOf(1), list.toList())
            assertIs<SnapshotApplyResult.Success>(snapshot.apply())
            assertEquals(listOf(10, 2), list.toList())
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun mapMutationsAreIsolatedInMutableSnapshot() {
        val map = mutableStateMapOf("a" to 1)
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter {
                map["a"] = 2
                map["b"] = 3
                assertEquals(mapOf("a" to 2, "b" to 3), map.toMap())
            }
            assertEquals(mapOf("a" to 1), map.toMap())
            assertIs<SnapshotApplyResult.Success>(snapshot.apply())
            assertEquals(mapOf("a" to 2, "b" to 3), map.toMap())
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun conflictingListSnapshotFailsToApply() {
        val list = mutableStateListOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter { list.add(2) }
            list.add(3)
            assertIs<SnapshotApplyResult.Failure>(snapshot.apply())
            assertEquals(listOf(1, 3), list.toList())
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun listIteratorKeepsSnapshotAcrossStructuralChanges() {
        val list = mutableStateListOf(1, 2, 3)
        val iterator = list.iterator()
        assertEquals(1, iterator.next())
        list.removeAt(0)
        list.add(4)
        val remaining = mutableListOf<Int>()
        while (iterator.hasNext()) remaining.add(iterator.next())
        assertEquals(listOf(2, 3), remaining)
        assertEquals(listOf(2, 3, 4), list)

        val mutable = mutableStateListOf(1, 2, 3)
        val listIterator = mutable.listIterator()
        assertEquals(1, listIterator.next())
        listIterator.set(10)
        assertEquals(2, listIterator.next())
        listIterator.remove()
        assertEquals(10, listIterator.previous())
        assertEquals(listOf(10, 3), mutable)
    }

    @Test
    fun mapIteratorsKeepSnapshotAcrossStructuralChanges() {
        val map = mutableStateMapOf("a" to 1, "b" to 2, "c" to 3)
        val iterator = map.entries.iterator()
        val first = iterator.next()
        assertEquals("a", first.key)
        map.remove(first.key)
        map["d"] = 4
        val seen = mutableListOf<String>()
        while (iterator.hasNext()) seen.add(iterator.next().key)
        assertEquals(listOf("b", "c"), seen)
        assertEquals(mapOf("b" to 2, "c" to 3, "d" to 4), map)
    }

    @Test
    fun subListViewWritesThroughToParent() {
        val list = mutableStateListOf(0, 1, 2, 3, 4)
        val sub = list.subList(1, 4)
        assertEquals(listOf(1, 2, 3), sub)
        sub[1] = 20
        assertEquals(listOf(0, 1, 20, 3, 4), list)
        sub.add(99)
        assertEquals(listOf(0, 1, 20, 3, 99, 4), list)
        assertEquals(20, sub.removeAt(1))
        assertEquals(listOf(0, 1, 3, 99, 4), list)
        assertEquals(listOf(1, 3, 99), sub)
    }

    @Test
    fun listIteratorsValidateBoundsAndFailFastAfterExternalMutation() {
        val list = mutableStateListOf(1, 2, 3)
        assertFailsWith<IndexOutOfBoundsException> { list.listIterator(-1) }
        assertFailsWith<IndexOutOfBoundsException> { list.listIterator(4) }
        val iterator = list.listIterator()
        assertEquals(1, iterator.next())
        list.add(0, 0)
        assertFailsWith<ConcurrentModificationException> { iterator.remove() }
        assertEquals(listOf(0, 1, 2, 3), list)
    }

    @Test
    fun mapEntryIteratorKeepsSnapshotValuesAndDistinguishesNull() {
        val nullable = mutableStateMapOf<String, Int?>("a" to 1)
        val entry = nullable.entries.first()
        nullable["a"] = null
        assertTrue(nullable.containsKey("a"))
        assertNull(entry.value)

        val map = mutableStateMapOf("a" to 1, "b" to 2)
        val iterator = map.entries.iterator()
        map.remove("b")
        assertEquals("a", iterator.next().key)
        assertEquals(2, iterator.next().value)
    }
}
