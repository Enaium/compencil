/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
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
