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
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class LifecycleObserver : RememberObserver {
    val events = ArrayList<String>()

    override fun onForgotten() {
        events.add("forgotten")
    }

    override fun onRemembered() {
        events.add("remembered")
    }

    override fun onAbandoned() {
        events.add("abandoned")
    }
}

class RuntimeParityTest {

    @Test
    fun rememberObserverReceivesRememberedAndForgottenCallbacks() {
        val observer = LifecycleObserver()
        Recomposer().use { recomposer ->
            val scope = recomposer.createScope {
                val remembered = remember { observer }
                remembered
            }
            scope.recomposeNow()
            assertEquals(listOf("remembered"), observer.events)
            scope.dispose()
            assertEquals(listOf("remembered", "forgotten"), observer.events)
        }
    }

    @Test
    fun rememberObserverIsAbandonedWhenCompositionFails() {
        val observer = LifecycleObserver()
        Recomposer().use { recomposer ->
            val scope = recomposer.createScope {
                val remembered = remember { observer }
                check(remembered === observer)
                error("composition failure")
            }
            assertFailsWith<IllegalStateException> { scope.recomposeNow() }
            assertEquals(listOf("abandoned"), observer.events)
            scope.dispose()
            assertEquals(listOf("abandoned"), observer.events)
        }
    }

    @Test
    fun rememberRecalculatesAfterAbandonedComposition() {
        val observer = LifecycleObserver()
        var calculations = 0
        var fail = true
        Recomposer().use { recomposer ->
            val scope = recomposer.createScope {
                val remembered = remember {
                    calculations++
                    observer
                }
                check(remembered === observer)
                if (fail) error("composition failure")
            }
            assertFailsWith<IllegalStateException> { scope.recomposeNow() }
            assertEquals(1, calculations)
            assertEquals(listOf("abandoned"), observer.events)

            fail = false
            scope.recomposeNow()
            assertEquals(2, calculations)
            assertEquals(listOf("abandoned", "remembered"), observer.events)
            scope.dispose()
            assertEquals(listOf("abandoned", "remembered", "forgotten"), observer.events)
        }
    }

    @Test
    fun withMutableSnapshotAppliesAtomicallyAndReturnsValue() {
        val state = mutableIntStateOf(1)
        val result = withMutableSnapshot {
            state.value = 9
            state.value
        }
        assertEquals(9, result)
        assertEquals(9, state.value)
    }

    @Test
    fun withMutableSnapshotReportsConflictingWrite() {
        val state = mutableIntStateOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        snapshot.enter { state.value = 2 }
        state.value = 3
        val failure = assertIs<SnapshotApplyResult.Failure>(snapshot.apply())
        assertEquals(1, failure.conflictingStates.size)
        snapshot.close()
    }

    @Test
    fun readOnlySnapshotReportsReads() {
        val state = mutableIntStateOf(4)
        var reads = 0
        val snapshot = takeSnapshot { reads++ }
        try {
            val value = snapshot.enter { state.value }
            assertEquals(4, value)
            assertEquals(1, reads)
        } finally {
            snapshot.close()
        }
    }

    @Test
    fun globalWriteObserverAndStateObserverDrainChanges() {
        val state = mutableIntStateOf(0)
        val observer = SnapshotStateObserver()
        var changed = 0
        observer.start()
        try {
            observer.observeReads(state, { changed++ }) {
                state.value
            }
            state.value = 1
            assertTrue(observer.hasPendingChanges())
            observer.drainChanges()
            assertEquals(1, changed)
            observer.observeReads(state, { changed++ }) {
                state.value
            }
            state.value = 2
            observer.notifyObjectsInitialized()
            assertEquals(2, changed)
        } finally {
            observer.stop()
        }
    }
}
