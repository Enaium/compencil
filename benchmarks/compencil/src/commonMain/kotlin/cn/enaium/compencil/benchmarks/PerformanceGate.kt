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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.size

private fun percentile(sorted: DoubleArray, fraction: Double): Double {
    if (sorted.isEmpty()) return 0.0
    val index = ((sorted.size - 1) * fraction).toInt().coerceIn(0, sorted.lastIndex)
    return sorted[index]
}

private fun runGate(
    label: String,
    warmup: Int,
    samples: Int,
    budgetMillis: Double,
    p95BudgetMillis: Double,
    block: () -> Unit,
): Double {
    repeat(warmup) { block() }
    val measurements = DoubleArray(samples)
    repeat(samples) { index ->
        val start = benchmarkNanoTime()
        block()
        measurements[index] = (benchmarkNanoTime() - start) / 1_000_000.0
    }
    measurements.sort()
    val median = percentile(measurements, 0.5)
    val p95 = percentile(measurements, 0.95)
    val pass = median <= budgetMillis && p95 <= p95BudgetMillis
    println(
        "GATE $label median=${formatMillis(median)}ms p95=${formatMillis(p95)}ms " +
            "budget=${formatMillis(budgetMillis)}ms/${formatMillis(p95BudgetMillis)}ms " +
            if (pass) "PASS" else "FAIL",
    )
    check(pass) { "$label exceeded its performance budget" }
    return median
}

internal fun runPerformanceGateBenchmark(args: Array<String>) {
    var warmup = 60
    var samples = 180
    var medianBudgetMs = 16.0
    var p95BudgetMs = 32.0
    for (arg in args) {
        when {
            arg.startsWith("--warmup=") -> warmup = arg.substringAfter("=").toInt()
            arg.startsWith("--samples=") -> samples = arg.substringAfter("=").toInt()
            arg.startsWith("--median-budget-ms=") -> medianBudgetMs = arg.substringAfter("=").toDouble()
            arg.startsWith("--p95-budget-ms=") -> p95BudgetMs = arg.substringAfter("=").toDouble()
        }
    }
    require(warmup >= 0 && samples > 0 && medianBudgetMs > 0.0 && p95BudgetMs > 0.0)

    val palette = listOf(Color(0xFFE8DEF8UL), Color(0xFFD0BCFFUL), Color(0xFFCCC2DCUL))
    val phase = mutableIntStateOf(0)
    val composition = UiComposition()
    try {
        composition.setContent {
            val frame = phase.intValue
            Column(Modifier.size(1280.dp, 800.dp)) {
                repeat(12) { row ->
                    Row(Modifier.size(1280.dp, (800 / 12).dp)) {
                        repeat(16) { column ->
                            Box(
                                Modifier
                                    .size(80.dp, (800 / 12).dp)
                                    .background(palette[(row + column + frame) % palette.size]),
                            ) {}
                        }
                    }
                }
            }
        }
        var previousColor: Int? = null
        var colorTransitions = 0
        runGate(
            label = "compose-frame-render-192-cards",
            warmup = warmup,
            samples = samples,
            budgetMillis = medianBudgetMs,
            p95BudgetMillis = p95BudgetMs,
        ) {
            phase.intValue++
            check(composition.sendFrame(benchmarkNanoTime())) {
                "state change did not invalidate the composition"
            }
            val displayList = composition.render(1280, 800)
            val batch = checkNotNull(displayList.solidRects) {
                "expected solid-card display list, got ${displayList.commands.size} commands"
            }
            check(batch.count == 192) { "expected 192 cards, got ${batch.count}" }
            val color = batch.colors[0]
            if (previousColor != null && previousColor != color) colorTransitions++
            previousColor = color
        }
        check(colorTransitions > 0) { "animated card palette never changed between frames" }
    } finally {
        composition.close()
    }
}
