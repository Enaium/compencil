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

package cn.enaium.compencil.navigation.benchmark

import kotlin.math.roundToLong

internal const val BENCHMARK_WIDTH = 800
internal const val BENCHMARK_HEIGHT = 600

/**
 * Measures repeated creation of a fresh composition.
 *
 * The block owns its setup and returns only the measured interval. This mirrors
 * the first-compose cases in the AndroidX Navigation benchmark suite.
 */
internal fun benchmarkEach(
    name: String,
    warmup: Int,
    samples: Int,
    block: () -> Long,
) {
    repeat(warmup) { block() }
    val times = LongArray(samples)
    for (index in 0 until samples) times[index] = block()
    report(name, times)
}

/**
 * Measures a persistent composition whose state is advanced by [step].
 *
 * Setup and teardown are outside the measured intervals, so a back-stack push
 * benchmark times only the state mutation, recomposition, layout, and display
 * list build.
 */
internal fun <T> benchmarkSession(
    name: String,
    warmup: Int,
    samples: Int,
    setup: () -> T,
    step: (T) -> Long,
    teardown: (T) -> Unit,
) {
    val session = setup()
    try {
        repeat(warmup) { step(session) }
        val times = LongArray(samples) { step(session) }
        report(name, times)
    } finally {
        teardown(session)
    }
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
