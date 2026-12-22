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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapshotTest {

    @Test
    fun writesNotifyOnlyWhenTheValueChanges() {
        val state = mutableIntStateOf(1)
        var writes = 0
        val handle = Snapshot.observe(writeObserver = { writes++ })
        state.value = 1
        state.value = 2
        state.value = 2
        assertEquals(1, writes)
        handle.close()
    }

    @Test
    fun mutableSnapshotIsolatesWritesUntilApplied() {
        val state = mutableIntStateOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        snapshot.enter {
            state.value = 41
            assertEquals(41, state.value)
        }
        assertEquals(1, state.value)
        assertIs<SnapshotApplyResult.Success>(snapshot.apply())
        assertEquals(41, state.value)
        snapshot.close()
    }

    @Test
    fun conflictingSnapshotDoesNotApply() {
        val state = mutableIntStateOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        snapshot.enter { state.value = 2 }
        state.value = 3
        val result = snapshot.apply()
        assertIs<SnapshotApplyResult.Failure>(result)
        assertEquals(3, state.value)
        snapshot.close()
    }

    @Test
    fun nestedSnapshotsReadThroughTheParentAndMergeOnApply() {
        val state = mutableIntStateOf(1)
        val outer = Snapshot.takeMutableSnapshot()
        try {
            outer.enter {
                state.value = 2
                assertEquals(2, state.value)
                val inner = Snapshot.takeMutableSnapshot()
                try {
                    inner.enter {
                        assertEquals(2, state.value)
                        state.value = 3
                        assertEquals(3, state.value)
                    }
                    assertIs<SnapshotApplyResult.Success>(inner.apply())
                    assertEquals(3, state.value)
                } finally {
                    inner.close()
                }
            }
            assertEquals(1, state.value)
            assertIs<SnapshotApplyResult.Success>(outer.apply())
            assertEquals(3, state.value)
        } finally {
            outer.close()
        }
    }

    @Test
    fun nestedSnapshotReadsParentNullWrites() {
        val state = mutableStateOf<String?>("initial")
        val outer = Snapshot.takeMutableSnapshot()
        try {
            outer.enter {
                state.value = null
                val inner = Snapshot.takeMutableSnapshot()
                try {
                    inner.enter {
                        assertNull(state.value)
                    }
                } finally {
                    inner.close()
                }
            }
            assertIs<SnapshotApplyResult.Success>(outer.apply())
            assertNull(state.value)
        } finally {
            outer.close()
        }
    }

    @Test
    fun derivedStateReflectsWritesInsideAMutableSnapshot() {
        val source = mutableIntStateOf(1)
        val doubled = derivedStateOf { source.value * 2 }
        assertEquals(2, doubled.value)
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter {
                source.value = 5
                assertEquals(10, doubled.value)
            }
            assertEquals(2, doubled.value)
            assertIs<SnapshotApplyResult.Success>(snapshot.apply())
            assertEquals(10, doubled.value)
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun mutableSnapshotReadObserverSeesReads() {
        val state = mutableIntStateOf(7)
        var reads = 0
        val snapshot = Snapshot.takeMutableSnapshot(readObserver = { reads++ })
        try {
            snapshot.enter {
                assertEquals(7, state.value)
            }
            assertEquals(1, reads)
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun observerCanCloseAnotherObserverDuringDispatch() {
        val state = mutableIntStateOf(0)
        var events = 0
        lateinit var second: ObserverHandle
        val first = Snapshot.observe(writeObserver = {
            events++
            second.close()
        })
        second = Snapshot.observe(writeObserver = { events++ })
        try {
            state.value = 1
            assertEquals(1, events)
        } finally {
            first.close()
            second.close()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun snapshotFlowObservesWritesMadeByItsOwnEmission() = runTest {
        val state = mutableIntStateOf(0)
        val values = withTimeout(1_000) {
            snapshotFlow { state.value }
                .onEach { if (it == 0) state.value = 1 }
                .take(2)
                .toList()
        }
        assertEquals(listOf(0, 1), values)
    }

    @Test
    fun derivedStateRecomputesWhenDependenciesChange() {
        val source = mutableIntStateOf(2)
        var calculations = 0
        val doubled = derivedStateOf {
            calculations++
            source.value * 2
        }
        assertEquals(4, doubled.value)
        assertEquals(4, doubled.value)
        assertEquals(1, calculations)
        source.value = 3
        assertEquals(6, doubled.value)
        assertEquals(2, calculations)
    }

    @Test
    fun computedStateRecomputesOnEveryRead() {
        val source = mutableIntStateOf(2)
        var calculations = 0
        val positive = computedStateOf {
            calculations++
            source.value > 0
        }
        assertEquals(true, positive.value)
        assertEquals(true, positive.value)
        assertEquals(2, calculations)
        source.value = -1
        assertEquals(false, positive.value)
        assertEquals(3, calculations)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun snapshotFlowEmitsInitialAndChangedValues() = runTest {
        val state = mutableIntStateOf(0)
        val values = mutableListOf<Int>()
        val job = launch {
            snapshotFlow { state.value }
                .take(3)
                .toList(values)
        }
        runCurrent()
        state.value = 1
        runCurrent()
        state.value = 2
        runCurrent()
        job.join()
        assertEquals(listOf(0, 1, 2), values)
    }

    @Test
    fun referentialPolicyUsesIdentity() {
        val first = StringBuilder("a")
        val state = mutableStateOf(first, referentialEqualityPolicy())
        var writes = 0
        val handle = Snapshot.observe(writeObserver = { writes++ })
        state.value = first
        assertEquals(0, writes)
        state.value = StringBuilder("a")
        assertEquals(1, writes)
        handle.close()
        assertFalse(state.value === first)
    }

    @Test
    fun specializedStatesDelegateThroughValue() {
        val ints = mutableIntStateOf(1)
        var intRead by ints
        assertEquals(1, intRead)
        intRead = 2
        assertEquals(2, ints.intValue)
        assertTrue(ints.value == 2)
    }

    @Test
    fun applyObserversReceiveBatchedGlobalWritesAndImmediateSnapshotApplies() {
        val state = mutableIntStateOf(0)
        val batches = mutableListOf<Pair<Set<Any>, Snapshot>>()
        val handle = Snapshot.registerApplyObserver { changed, snapshot -> batches.add(changed to snapshot) }
        try {
            state.value = 1
            state.value = 2
            assertTrue(batches.isEmpty(), "global apply notifications fired before sendApplyNotifications")
            Snapshot.sendApplyNotifications()
            assertEquals(1, batches.size)
            assertEquals(setOf<Any>(state), batches.single().first)
            assertIs<GlobalSnapshot>(batches.single().second)

            val snapshot = Snapshot.takeMutableSnapshot()
            try {
                snapshot.enter { state.value = 3 }
                assertTrue(batches.size == 1, "isolated snapshot write notified apply observers")
                assertIs<SnapshotApplyResult.Success>(snapshot.apply())
            } finally {
                snapshot.close()
            }
            assertEquals(2, batches.size)
            assertEquals(setOf<Any>(state), batches.last().first)
            assertEquals(3, state.value)
            // Applying an already-equal value is idempotent and does not notify.
            val noop = Snapshot.takeMutableSnapshot()
            try {
                noop.enter { state.value = 3 }
                assertIs<SnapshotApplyResult.Success>(noop.apply())
            } finally {
                noop.close()
            }
            assertEquals(2, batches.size)
        } finally {
            handle.close()
            Snapshot.sendApplyNotifications()
        }
    }

    @Test
    fun snapshotsThatWriteTheAlreadyCommittedValueApplyWithoutConflict() {
        val state = mutableIntStateOf(1)
        val first = Snapshot.takeMutableSnapshot()
        val second = Snapshot.takeMutableSnapshot()
        try {
            first.enter { state.value = 2 }
            second.enter { state.value = 2 }
            assertIs<SnapshotApplyResult.Success>(first.apply())
            assertEquals(2, state.value)
            assertIs<SnapshotApplyResult.Success>(second.apply())
            assertEquals(2, state.value)
        } finally {
            first.close()
            second.close()
        }
    }

    @Test
    fun nestedSnapshotDetectsParentWritesMadeAfterItsRead() {
        val state = mutableIntStateOf(1)
        val outer = Snapshot.takeMutableSnapshot()
        try {
            outer.enter {
                assertEquals(1, state.value)
                state.value = 2
                val inner = Snapshot.takeMutableSnapshot()
                try {
                    inner.enter {
                        assertEquals(2, state.value)
                        state.value = 3
                    }
                    // Parent moves on before the child is applied.
                    state.value = 4
                    val result = inner.apply()
                    assertIs<SnapshotApplyResult.Failure>(result)
                    assertEquals(setOf<Any>(state), result.conflictingStates.toSet())
                    assertEquals(4, state.value)
                } finally {
                    inner.close()
                }
            }
            assertEquals(1, state.value)
            assertIs<SnapshotApplyResult.Success>(outer.apply())
            assertEquals(4, state.value)
        } finally {
            outer.close()
        }
    }
}
