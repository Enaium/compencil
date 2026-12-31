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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BenchmarkMetricsTest {
    @Test
    fun percentilesAndJankCountsAreComputedFromFrameDistribution() {
        // 100 Hz => 10 ms budget. Each value is in ms.
        val collector = FrameMetricsCollector(capacity = 5, refreshRateHz = 100.0)
        collector.enableTrace(5)
        val samples = listOf(4.0, 5.0, 8.0, 11.0, 25.0)
        for (value in samples) {
            collector.record((value * 1_000_000.0).toLong(), commandCount = 10, solidRectCount = 2)
        }
        val summary = collector.snapshot()
        assertEquals(5, summary.sampleCount)
        assertEquals(8.0, summary.medianFrameTimeMs)
        assertEquals(19.4, summary.p90FrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(22.2, summary.p95FrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(24.44, summary.p99FrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(24.944, summary.p999FrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(25.0, summary.maxFrameTimeMs)
        assertEquals(2, summary.deadlineMisses)
        assertEquals(1, summary.jankFrames) // > 2x budget
        assertEquals(2L, summary.droppedFrames) // 11ms is 1.1x budget; 25ms misses 2 vsyncs
        assertEquals(1_000_000_000.0 / 10_600_000.0, summary.averageFps, absoluteTolerance = 0.0001)

        val display = collector.displayListSummary()
        assertEquals(10.0, display.averageCommands)
        assertEquals(2.0, display.averageSolidRects)
        assertEquals(0, display.emptyFrames)
        assertEquals(samples, collector.traceMs())
    }

    @Test
    fun emptyFrameCountIsTracked() {
        val collector = FrameMetricsCollector(capacity = 2, refreshRateHz = 120.0)
        collector.record(2_000_000L, commandCount = 0, solidRectCount = 0)
        collector.record(2_000_000L, commandCount = 4, solidRectCount = 0)
        assertEquals(1, collector.displayListSummary().emptyFrames)
    }

    @Test
    fun refreshRateBudgetsMatchReferenceTable() {
        assertEquals(16.6667, BenchmarkBudgets.frameBudgetMs(60.0), absoluteTolerance = 0.001)
        assertEquals(8.3333, BenchmarkBudgets.frameBudgetMs(120.0), absoluteTolerance = 0.001)
        assertEquals(4.1667, BenchmarkBudgets.frameBudgetMs(240.0), absoluteTolerance = 0.001)

        val budget120 = BenchmarkBudgets.frameBudgetMs(120.0)
        assertEquals(budget120, BenchmarkBudgets.p95BudgetMs(120.0, WorkloadLevel.L0)!!)
        assertEquals(budget120, BenchmarkBudgets.p95BudgetMs(120.0, WorkloadLevel.L1)!!)
        assertEquals(budget120 * 1.25, BenchmarkBudgets.p95BudgetMs(120.0, WorkloadLevel.L2)!!)
        assertEquals(budget120 * 1.5, BenchmarkBudgets.p95BudgetMs(120.0, WorkloadLevel.L3)!!)
        assertEquals(null, BenchmarkBudgets.p95BudgetMs(120.0, WorkloadLevel.L4))
    }

    @Test
    fun budgetPassDependsOnWorkload() {
        val scenario = BenchmarkScenarios.smoke(BenchmarkPage.SOCIAL_FEED, workloadLevel = WorkloadLevel.L1)
        val passing = BenchmarkReport(
            scenarioId = scenario.id,
            scenarioName = scenario.name,
            pages = scenario.pages,
            page = scenario.page,
            itemCount = 10_000,
            renderer = "HEADLESS",
            refreshRateHz = 120.0,
            scenarioDurationSeconds = 1,
            simulatedDurationSeconds = 1.0,
            surfaceWidth = 360,
            surfaceHeight = 800,
            density = 1f,
            scrollMode = scenario.scrollMode,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 350f,
            workloadLevel = scenario.workloadLevel,
            seed = scenario.seed,
            warmupFrames = 1,
            measuredFrames = 1,
            frameMetrics = FrameMetricsSummary(
                sampleCount = 1,
                averageFps = 120.0,
                medianFrameTimeMs = 8.0,
                p90FrameTimeMs = 8.0,
                p95FrameTimeMs = 8.0,
                p99FrameTimeMs = 8.0,
                p999FrameTimeMs = 8.0,
                maxFrameTimeMs = 8.0,
                jankFrames = 0,
                droppedFrames = 0,
                deadlineMisses = 0,
                cpuFrameTimeMs = 8.0,
            ),
            scrollMetrics = ScrollMetricsSummary(0, 0, 0, 10.0),
            compositionMetrics = CompositionMetricsSummary(1, 2),
            displayListMetrics = DisplayListSummary(4.0, 0.0, 0),
            memoryMetrics = MemorySummary(),
            budget = BudgetSummary(8.3333, 8.3333, passed = true),
        )
        val json = passing.toJson()
        assertTrue(json.contains("\"scenarioId\": \"${scenario.id}\""))
        assertTrue(json.contains("\"p95FrameTimeMs\": 8.0"))
        assertTrue(json.contains("\"gpuFrameTimeMs\": null"))
        assertTrue(json.contains("\"skipped\": null"))
        assertFalse(json.contains("framesMs"))
        assertEquals(1, passing.frameMetrics.sampleCount)
    }
}
