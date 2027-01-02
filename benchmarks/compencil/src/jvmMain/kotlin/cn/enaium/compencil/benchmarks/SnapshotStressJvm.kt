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

package cn.enaium.compencil.benchmarks

import cn.enaium.compencil.runtime.Snapshot
import cn.enaium.compencil.runtime.SnapshotApplyResult
import cn.enaium.compencil.runtime.SnapshotConflictResolvers
import cn.enaium.compencil.runtime.mutableStateOf
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Multi-writer snapshot contention benchmark.
 *
 * Each worker opens an independent mutable snapshot, edits an immutable list
 * and map, and applies the delta with [SnapshotConflictResolvers.mergeCollections].
 * The benchmark validates that no snapshot loses committed list or map edits
 * and reports throughput alongside the final retained collections.
 */
fun main(args: Array<String>) {
    var threads = 16
    var iterations = 200
    var warmup = 10
    for (argument in args) {
        when {
            argument.startsWith("--threads=") -> threads = argument.substringAfter('=').toInt()
            argument.startsWith("--iterations=") -> iterations = argument.substringAfter('=').toInt()
            argument.startsWith("--warmup=") -> warmup = argument.substringAfter('=').toInt()
            argument == "--help" -> {
                println("Usage: SnapshotStressJvmKt [--threads=N] [--iterations=N] [--warmup=N]")
                return
            }
            else -> error("Unknown argument: $argument")
        }
    }
    require(threads > 0 && iterations > 0 && warmup >= 0)
    val list = mutableStateOf(listOf("seed"))
    val map = mutableStateOf(mapOf("seed" to 0))
    val resolver = SnapshotConflictResolvers.mergeCollections()
    val failures = AtomicReference<Throwable?>()
    val successes = java.util.concurrent.atomic.AtomicInteger()

    fun runRound(round: Int): Long {
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val completed = CountDownLatch(threads)
        val roundFailure = AtomicReference<Throwable?>()
        val workers = List(threads) { worker ->
            thread(name = "snapshot-stress-$round-$worker", isDaemon = true) {
                try {
                    ready.countDown()
                    check(start.await(10, TimeUnit.SECONDS))
                    repeat(iterations) { iteration ->
                        val snapshot = Snapshot.takeMutableSnapshot(conflictResolver = resolver)
                        try {
                            val listValue = "r$round-w$worker-i$iteration"
                            val mapKey = "k$round-$worker-$iteration"
                            snapshot.enter {
                                list.value = list.value + listValue
                                map.value = map.value + (mapKey to iteration)
                            }
                            when (snapshot.apply()) {
                                SnapshotApplyResult.Success -> successes.incrementAndGet()
                                is SnapshotApplyResult.Failure -> error("unexpected snapshot conflict: $listValue")
                            }
                        } finally {
                            snapshot.close()
                        }
                    }
                } catch (error: Throwable) {
                    failures.compareAndSet(null, error)
                    roundFailure.compareAndSet(null, error)
                } finally {
                    completed.countDown()
                }
            }
        }
        check(ready.await(10, TimeUnit.SECONDS)) { "workers did not reach the start barrier" }
        val begin = benchmarkNanoTime()
        start.countDown()
        check(completed.await(60, TimeUnit.SECONDS)) { "snapshot stress workers timed out" }
        workers.forEach { it.join(5_000) }
        roundFailure.get()?.let { throw it }
        return benchmarkNanoTime() - begin
    }

    val warmupNanos = if (warmup > 0) runRound(-1).also {
        // Warm-up writes stay in the collections; validate only measured rounds below.
    } else 0L
    val listBefore = list.value.size
    val mapBefore = map.value.size
    val measuredNanos = runRound(0)

    val finalList = list.value
    val finalMap = map.value
    check(finalList.size == listBefore + threads * iterations) {
        "list lost updates: expected ${listBefore + threads * iterations}, got ${finalList.size}"
    }
    check(finalMap.size == mapBefore + threads * iterations) {
        "map lost updates: expected ${mapBefore + threads * iterations}, got ${finalMap.size}"
    }
    check(finalList.toSet().size == finalList.size) { "duplicate list entries after merge" }
    check(finalMap.keys.size == finalMap.size) { "duplicate map keys after merge" }
    failures.get()?.let { throw it }
    val commits = threads * iterations
    val opsPerSecond = commits * 1_000_000_000.0 / measuredNanos.coerceAtLeast(1L)
    println(
        "configuration threads=$threads iterations=$iterations warmup=$warmup " +
            "totalSnapshots=${successes.get()} listSize=${finalList.size} mapSize=${finalMap.size}",
    )
    println("warmupNanos=$warmupNanos measuredNanos=$measuredNanos commitsPerSecond=${"%.1f".format(opsPerSecond)}")
    println("status=passed")
}
