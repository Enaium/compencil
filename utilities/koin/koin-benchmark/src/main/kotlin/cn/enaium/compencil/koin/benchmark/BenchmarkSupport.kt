/*
 * Copyright © 2017-Present the original author or authors.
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

package cn.enaium.compencil.koin.benchmark

import kotlin.math.roundToLong

/**
 * Measures a self-contained operation, including its own setup and teardown.
 */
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

/**
 * Measures a persistent session. Setup and teardown are outside the measured
 * intervals, so a step only times the operation under test.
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
