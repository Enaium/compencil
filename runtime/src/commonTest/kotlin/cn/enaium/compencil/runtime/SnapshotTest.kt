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
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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
}
