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
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SnapshotMergeThreadTest {

    @Test
    fun concurrentMultiWriterListsAndMapsMergeWithoutLostUpdates() {
        val list = mutableStateOf(listOf("seed"))
        val map = mutableStateOf(mapOf("seed" to 0))
        val threads = 12
        val iterations = 50
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val writers = List(threads) { writer ->
            thread(name = "snapshot-merge-mixed-$writer") {
                try {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS))
                    repeat(iterations) { iteration ->
                        val snapshot = Snapshot.takeMutableSnapshot(
                            conflictResolver = SnapshotConflictResolvers.mergeCollections(),
                        )
                        try {
                            val value = "w$writer-$iteration"
                            snapshot.enter {
                                list.value = list.value + value
                                map.value = map.value + (value to iteration)
                            }
                            when (snapshot.apply()) {
                                SnapshotApplyResult.Success -> Unit
                                is SnapshotApplyResult.Failure -> error("unexpected conflict: $value")
                            }
                        } finally {
                            snapshot.close()
                        }
                    }
                } catch (error: Throwable) {
                    failure.compareAndSet(null, error)
                }
            }
        }
        check(ready.await(5, TimeUnit.SECONDS))
        start.countDown()
        writers.forEach { it.join(20_000) }
        assertNull(failure.get())
        assertEquals(threads * iterations + 1, list.value.size)
        assertEquals(threads * iterations + 1, list.value.toSet().size)
        assertEquals(threads * iterations + 1, map.value.size)
    }

    @Test
    fun concurrentMultiWriterListSnapshotsMergeAllAppends() {
        val state = mutableStateOf(listOf("seed"))
        val threads = 8
        val iterations = 100
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val successes = java.util.concurrent.atomic.AtomicInteger()
        val writers = List(threads) { writer ->
            thread(name = "snapshot-merge-$writer") {
                try {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS))
                    repeat(iterations) { iteration ->
                        val snapshot = Snapshot.takeMutableSnapshot(
                            conflictResolver = SnapshotConflictResolvers.mergeCollections(),
                        )
                        try {
                            val value = "w$writer-$iteration"
                            snapshot.enter { state.value = state.value + value }
                            when (snapshot.apply()) {
                                SnapshotApplyResult.Success -> successes.incrementAndGet()
                                is SnapshotApplyResult.Failure -> error("unexpected conflict: $value")
                            }
                        } finally {
                            snapshot.close()
                        }
                    }
                } catch (error: Throwable) {
                    failure.compareAndSet(null, error)
                }
            }
        }
        check(ready.await(5, TimeUnit.SECONDS))
        start.countDown()
        writers.forEach { it.join(20_000) }
        assertNull(failure.get())
        assertEquals(threads * iterations, successes.get())
        assertEquals(threads * iterations + 1, state.value.size)
        assertEquals(threads * iterations + 1, state.value.toSet().size)
    }
}
