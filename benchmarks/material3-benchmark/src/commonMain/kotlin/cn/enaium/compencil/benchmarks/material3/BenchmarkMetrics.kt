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

package cn.enaium.compencil.benchmarks.material3

import kotlin.math.roundToLong

/** Platform-provided memory sampler, implemented on JVM with Runtime/ThreadMXBean. */
interface PlatformMemorySampler {
    fun start()
    fun sample()
    fun finish(): MemorySummary

    companion object {
        val None: PlatformMemorySampler = object : PlatformMemorySampler {
            override fun start() = Unit
            override fun sample() = Unit
            override fun finish() = MemorySummary()
        }
    }
}

data class MemorySummary(
    val heapStartMb: Double? = null,
    val heapPeakMb: Double? = null,
    val heapEndMb: Double? = null,
    val allocatedMb: Double? = null,
    val nativePeakMb: Double? = null,
    val gpuPeakMb: Double? = null,
)

data class FrameMetricsSummary(
    val sampleCount: Int,
    val averageFps: Double,
    val medianFrameTimeMs: Double,
    val p90FrameTimeMs: Double,
    val p95FrameTimeMs: Double,
    val p99FrameTimeMs: Double,
    val p999FrameTimeMs: Double,
    val maxFrameTimeMs: Double,
    val jankFrames: Int,
    val droppedFrames: Long,
    val deadlineMisses: Int,
    val cpuFrameTimeMs: Double?,
)

data class DisplayListSummary(
    val averageCommands: Double,
    val averageSolidRects: Double,
    val emptyFrames: Int,
)

data class ScrollMetricsSummary(
    val directionSwitches: Int,
    val edgeReversals: Int,
    val edgePauses: Int,
    val distancePixels: Double,
)

data class CompositionMetricsSummary(
    val pageCompositions: Long,
    val itemCompositions: Long,
)

data class BudgetSummary(
    val frameBudgetMs: Double,
    val p95BudgetMs: Double?,
    val passed: Boolean,
    /** Additional tolerance for host timer wake-up jitter; zero for deterministic headless runs. */
    val toleranceMs: Double = 0.0,
)

class FrameMetricsCollector(
    capacity: Int,
    val refreshRateHz: Double,
) {
    private val frameSamples = LongArray(capacity.coerceAtLeast(1))
    private var count: Int = 0
    private var totalCommands: Long = 0L
    private var totalSolidRects: Long = 0L
    private var emptyFrames: Int = 0
    private var traceRecorded: Boolean = false
    private var trace: DoubleArray? = null

    val recordedFrames: Int get() = count

    fun enableTrace(capacity: Int) {
        traceRecorded = true
        trace = DoubleArray(capacity.coerceAtLeast(1))
    }

    fun record(elapsedNanos: Long, commandCount: Int, solidRectCount: Int) {
        recordInternal(elapsedNanos, commandCount, solidRectCount, trackDisplayList = true)
    }

    /** Records a frame interval when the host does not expose display-list command counts. */
    fun recordFrameTime(elapsedNanos: Long) {
        recordInternal(elapsedNanos, commandCount = 0, solidRectCount = 0, trackDisplayList = false)
    }

    private fun recordInternal(
        elapsedNanos: Long,
        commandCount: Int,
        solidRectCount: Int,
        trackDisplayList: Boolean,
    ) {
        require(count < frameSamples.size) { "FrameMetricsCollector capacity exceeded" }
        frameSamples[count] = elapsedNanos
        if (traceRecorded) trace?.set(count, elapsedNanos / 1_000_000.0)
        count++
        if (trackDisplayList) {
            totalCommands += commandCount
            totalSolidRects += solidRectCount
            if (commandCount == 0 && solidRectCount == 0) emptyFrames++
        }
    }

    fun snapshot(): FrameMetricsSummary {
        val budgetNanos = 1_000_000_000.0 / refreshRateHz
        val sorted = frameSamples.copyOf(count)
        sorted.sort()
        var sum = 0.0
        var dropped = 0L
        var deadlineMisses = 0
        var jank = 0
        for (value in sorted) {
            sum += value
            if (value > budgetNanos) deadlineMisses++
            if (value > budgetNanos * 2.0) jank++
            if (value > budgetNanos) {
                // Estimate missed vsync slots by the nearest frame interval.
                // A 0.1 ms wake-up overrun is scheduler jitter, not a dropped frame;
                // crossing 1.5x the budget means the next vsync was missed.
                val slots = ((value + budgetNanos / 2.0) / budgetNanos).toLong()
                dropped += (slots - 1L).coerceAtLeast(0L)
            }
        }
        val meanNanos = if (count == 0) 0.0 else sum / count
        return FrameMetricsSummary(
            sampleCount = count,
            averageFps = if (meanNanos > 0.0) 1_000_000_000.0 / meanNanos else 0.0,
            medianFrameTimeMs = percentileMs(sorted, 0.50),
            p90FrameTimeMs = percentileMs(sorted, 0.90),
            p95FrameTimeMs = percentileMs(sorted, 0.95),
            p99FrameTimeMs = percentileMs(sorted, 0.99),
            p999FrameTimeMs = percentileMs(sorted, 0.999),
            maxFrameTimeMs = if (count == 0) 0.0 else sorted.last() / 1_000_000.0,
            jankFrames = jank,
            droppedFrames = dropped,
            deadlineMisses = deadlineMisses,
            cpuFrameTimeMs = meanNanos / 1_000_000.0,
        )
    }

    fun displayListSummary(): DisplayListSummary {
        if (count == 0) return DisplayListSummary(0.0, 0.0, emptyFrames)
        return DisplayListSummary(
            averageCommands = totalCommands.toDouble() / count,
            averageSolidRects = totalSolidRects.toDouble() / count,
            emptyFrames = emptyFrames,
        )
    }

    fun traceMs(): List<Double>? {
        val values = trace ?: return null
        return List(count) { values[it] }
    }

    private fun percentileMs(sorted: LongArray, fraction: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val position = (sorted.size - 1) * fraction
        val lowerIndex = position.toInt().coerceIn(0, sorted.lastIndex)
        val upperIndex = (lowerIndex + 1).coerceAtMost(sorted.lastIndex)
        val weight = position - lowerIndex
        val lower = sorted[lowerIndex].toDouble()
        val upper = sorted[upperIndex].toDouble()
        return (lower + (upper - lower) * weight) / 1_000_000.0
    }
}

/** Complete result of one measured scenario. */
data class BenchmarkReport(
    val scenarioId: String,
    val scenarioName: String,
    val pages: List<BenchmarkPage>,
    val page: BenchmarkPage,
    val itemCount: Int,
    val renderer: String,
    val refreshRateHz: Double,
    val scenarioDurationSeconds: Int,
    val simulatedDurationSeconds: Double,
    val surfaceWidth: Int,
    val surfaceHeight: Int,
    val density: Float,
    val scrollMode: AutoScrollMode,
    val minSpeedPxPerSecond: Float,
    val maxSpeedPxPerSecond: Float,
    val workloadLevel: WorkloadLevel,
    val seed: Long,
    val warmupFrames: Int,
    val measuredFrames: Int,
    val frameMetrics: FrameMetricsSummary,
    val scrollMetrics: ScrollMetricsSummary,
    val compositionMetrics: CompositionMetricsSummary,
    val displayListMetrics: DisplayListSummary,
    val memoryMetrics: MemorySummary,
    val budget: BudgetSummary,
    val frameTraceMs: List<Double>? = null,
    val displayListMeasured: Boolean = true,
) {
    fun toJson(): String {
        val top = buildList {
            add("schemaVersion" to "1")
            add("scenarioId" to quote(scenarioId))
            add("scenarioName" to quote(scenarioName))
            add("pages" to stringArray(pages.map { it.name }))
            add("page" to quote(page.name))
            add("itemCount" to itemCount.toString())
            add("renderer" to quote(renderer))
            add("refreshRate" to jsonNumber(refreshRateHz))
            add("scenarioDurationSeconds" to scenarioDurationSeconds.toString())
            add("durationSeconds" to jsonNumber(simulatedDurationSeconds))
            add("scrollMode" to quote(scrollMode.name))
            add(
                "speedPxPerSecond" to nestedObject(
                    listOf(
                        "min" to jsonNumber(minSpeedPxPerSecond.toDouble()),
                        "max" to jsonNumber(maxSpeedPxPerSecond.toDouble()),
                    ),
                ),
            )
            add("workloadLevel" to quote(workloadLevel.name))
            add("seed" to seed.toString())
            add("warmupFrames" to warmupFrames.toString())
            add("measuredFrames" to measuredFrames.toString())
            add(
                "surface" to nestedObject(
                    listOf(
                        "width" to surfaceWidth.toString(),
                        "height" to surfaceHeight.toString(),
                        "density" to jsonNumber(density.toDouble()),
                    ),
                ),
            )
            add(
                "frameMetrics" to nestedObject(
                    listOf(
                        "averageFps" to jsonNumber(frameMetrics.averageFps),
                        "medianFrameTimeMs" to jsonNumber(frameMetrics.medianFrameTimeMs),
                        "p90FrameTimeMs" to jsonNumber(frameMetrics.p90FrameTimeMs),
                        "p95FrameTimeMs" to jsonNumber(frameMetrics.p95FrameTimeMs),
                        "p99FrameTimeMs" to jsonNumber(frameMetrics.p99FrameTimeMs),
                        "p999FrameTimeMs" to jsonNumber(frameMetrics.p999FrameTimeMs),
                        "maxFrameTimeMs" to jsonNumber(frameMetrics.maxFrameTimeMs),
                        "jankFrames" to frameMetrics.jankFrames.toString(),
                        "droppedFrames" to frameMetrics.droppedFrames.toString(),
                        "frameDeadlineMisses" to frameMetrics.deadlineMisses.toString(),
                        "cpuFrameTimeMs" to jsonNumberOrNull(frameMetrics.cpuFrameTimeMs),
                        "gpuFrameTimeMs" to "null",
                    ),
                ),
            )
            add(
                "scroll" to nestedObject(
                    listOf(
                        "directionSwitches" to scrollMetrics.directionSwitches.toString(),
                        "edgeReversals" to scrollMetrics.edgeReversals.toString(),
                        "edgePauses" to scrollMetrics.edgePauses.toString(),
                        "distancePixels" to jsonNumber(scrollMetrics.distancePixels),
                    ),
                ),
            )
            add(
                "composition" to nestedObject(
                    listOf(
                        "recompositions" to compositionMetrics.pageCompositions.toString(),
                        "itemCompositions" to compositionMetrics.itemCompositions.toString(),
                        "skipped" to "null",
                    ),
                ),
            )
            add(
                "displayList" to nestedObject(
                    listOf(
                        "measured" to displayListMeasured.toString(),
                        "averageCommands" to jsonNumber(displayListMetrics.averageCommands),
                        "averageSolidRects" to jsonNumber(displayListMetrics.averageSolidRects),
                        "emptyFrames" to displayListMetrics.emptyFrames.toString(),
                    ),
                ),
            )
            add(
                "memory" to nestedObject(
                    listOf(
                        "heapStartMb" to jsonNumberOrNull(memoryMetrics.heapStartMb),
                        "heapPeakMb" to jsonNumberOrNull(memoryMetrics.heapPeakMb),
                        "heapEndMb" to jsonNumberOrNull(memoryMetrics.heapEndMb),
                        "allocatedMb" to jsonNumberOrNull(memoryMetrics.allocatedMb),
                        "nativePeakMb" to jsonNumberOrNull(memoryMetrics.nativePeakMb),
                        "gpuPeakMb" to jsonNumberOrNull(memoryMetrics.gpuPeakMb),
                    ),
                ),
            )
            add(
                "budget" to nestedObject(
                    listOf(
                        "frameBudgetMs" to jsonNumber(budget.frameBudgetMs),
                        "p95BudgetMs" to jsonNumberOrNull(budget.p95BudgetMs),
                        "toleranceMs" to jsonNumber(budget.toleranceMs),
                        "passed" to budget.passed.toString(),
                    ),
                ),
            )
            frameTraceMs?.let { trace ->
                add("framesMs" to jsonArray(trace.map { jsonNumber(it) }))
            }
        }
        return jsonObject(top)
    }

    fun summaryLine(): String =
        "$scenarioId $page avgFps=${format(frameMetrics.averageFps)} " +
            "p95=${format(frameMetrics.p95FrameTimeMs)}ms p99=${format(frameMetrics.p99FrameTimeMs)}ms " +
            "jank=${frameMetrics.jankFrames} dropped=${frameMetrics.droppedFrames} " +
            if (budget.passed) "PASS" else "FAIL"
}

private fun format(value: Double): String {
    val scaled = (value * 100.0).roundToLong()
    return "${scaled / 100}.${(scaled % 100).toString().padStart(2, '0')}"
}

private fun quote(value: String): String {
    val out = StringBuilder(value.length + 2)
    out.append('"')
    for (ch in value) {
        when (ch) {
            '\\' -> out.append("\\\\")
            '"' -> out.append("\\\"")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\t' -> out.append("\\t")
            else -> if (ch < ' ') {
                out.append("\\u")
                out.append(ch.code.toString(16).padStart(4, '0'))
            } else {
                out.append(ch)
            }
        }
    }
    out.append('"')
    return out.toString()
}

private fun jsonNumber(value: Double): String {
    if (!value.isFinite()) return "null"
    val factor = 1000.0
    val rounded = (value * factor).roundToLong() / factor
    return rounded.toString()
}

private fun jsonNumberOrNull(value: Double?): String =
    if (value == null || !value.isFinite()) "null" else jsonNumber(value)

private fun stringArray(values: List<String>): String =
    values.joinToString(prefix = "[", postfix = "]") { quote(it) }

private fun jsonArray(values: List<String>): String =
    if (values.isEmpty()) "[]" else values.joinToString(prefix = "[", postfix = "]") { it }

private fun nestedObject(entries: List<Pair<String, String>>): String = jsonObject(entries, depth = 1)

private fun jsonObject(entries: List<Pair<String, String>>, depth: Int = 0): String {
    if (entries.isEmpty()) return "{}"
    val indent = "  ".repeat(depth + 1)
    val closeIndent = "  ".repeat(depth)
    return buildString {
        append("{\n")
        entries.forEachIndexed { index, (key, value) ->
            append(indent)
            append(quote(key))
            append(": ")
            append(value)
            if (index != entries.lastIndex) append(',')
            append('\n')
        }
        append(closeIndent)
        append('}')
    }
}
