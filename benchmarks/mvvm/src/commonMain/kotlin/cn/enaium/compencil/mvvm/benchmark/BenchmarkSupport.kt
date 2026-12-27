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

package cn.enaium.compencil.mvvm.benchmark

import kotlin.concurrent.Volatile
import kotlin.math.roundToLong
import kotlin.time.TimeSource

internal const val DEFAULT_WARMUP = 20
internal const val DEFAULT_SAMPLES = 100

private val benchmarkMonotonic = TimeSource.Monotonic.markNow()
internal fun benchmarkNanoTime(): Long = benchmarkMonotonic.elapsedNow().inWholeNanoseconds

@Volatile
internal var benchmarkSink: Any? = null

internal inline fun measure(block: () -> Unit): Long {
    val start = benchmarkNanoTime()
    block()
    return benchmarkNanoTime() - start
}

internal inline fun measureOperations(operations: Int, block: () -> Unit): Long {
    require(operations > 0) { "operations must be > 0" }
    val start = benchmarkNanoTime()
    repeat(operations) { block() }
    val elapsed = benchmarkNanoTime() - start
    return (elapsed + operations / 2) / operations
}

internal fun benchmarkEach(
    name: String,
    warmup: Int,
    samples: Int,
    block: () -> Long,
) {
    repeat(warmup) { block() }
    val times = LongArray(samples) { block() }
    report(name, times)
}

private fun report(name: String, times: LongArray) {
    val sorted = times.sortedArray()
    val median = sorted[sorted.size / 2]
    val p95Index = ((sorted.size - 1) * 0.95f).roundToLong().toInt().coerceIn(0, sorted.lastIndex)
    val p95 = sorted[p95Index]
    val mean = sorted.average().roundToLong()
    println(
        "$name median_ns=$median p95_ns=$p95 mean_ns=$mean " +
            "min_ns=${sorted.first()} max_ns=${sorted.last()} samples=${sorted.size}",
    )
}
