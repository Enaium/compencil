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

import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapshotThreadTest {

    @Test
    fun mutableSnapshotIsInvisibleToOtherThreads() {
        val state = mutableIntStateOf(1)
        val snapshot = Snapshot.takeMutableSnapshot()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val reader = thread(name = "snapshot-reader") {
            try {
                assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS))
                assertTrue(Snapshot.current !is MutableSnapshot, "another thread observed a mutable snapshot")
                assertEquals(1, state.value, "another thread observed isolated state")
            } catch (error: Throwable) {
                failure.set(error)
            } finally {
                release.countDown()
            }
        }
        try {
            snapshot.enter {
                state.value = 2
                assertEquals(2, state.value)
                entered.countDown()
                assertTrue(release.await(5, java.util.concurrent.TimeUnit.SECONDS))
            }
        } finally {
            reader.join(5_000)
            snapshot.close()
        }
        assertNull(failure.get(), "reader failed")
        assertEquals(1, state.value)
    }

    @Test
    fun snapshotReadObserversAreThreadConfined() {
        val state = mutableIntStateOf(7)
        val snapshot = Snapshot.takeMutableSnapshot()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val reader = thread(name = "snapshot-observer-reader") {
            try {
                assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS))
                // The writer thread has installed its read observer. This
                // thread must still see the global snapshot and no observer.
                assertEquals(7, state.value)
                assertEquals(null, SnapshotObservation.readObserver)
            } catch (error: Throwable) {
                failure.set(error)
            } finally {
                release.countDown()
            }
        }
        try {
            snapshot.enter {
                val previousObserver = SnapshotObservation.readObserver
                try {
                    var reads = 0
                    SnapshotObservation.readObserver = { reads++ }
                    assertEquals(7, state.value)
                    assertEquals(1, reads)
                    entered.countDown()
                    assertTrue(release.await(5, java.util.concurrent.TimeUnit.SECONDS))
                } finally {
                    SnapshotObservation.readObserver = previousObserver
                }
            }
        } finally {
            reader.join(5_000)
            snapshot.close()
        }
        assertNull(failure.get(), "reader failed")
    }

    @Test
    fun backgroundStateWriteInvalidatesTheOwningRecomposer() {
        val state = mutableIntStateOf(0)
        val recomposer = Recomposer()
        var seen = -1
        val scope = recomposer.createScope {
            seen = state.value
        }
        try {
            scope.recomposeNow()
            assertEquals(0, seen)
            val writer = thread(name = "state-writer") { state.value = 1 }
            writer.join(5_000)
            assertTrue(recomposer.hasPendingWork)
            assertTrue(recomposer.performRecompose())
            assertEquals(1, seen)
        } finally {
            scope.dispose()
            recomposer.close()
        }
    }
}
