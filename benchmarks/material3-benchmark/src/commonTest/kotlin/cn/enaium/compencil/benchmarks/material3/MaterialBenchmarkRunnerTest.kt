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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MaterialBenchmarkRunnerTest {
    private fun options(
        measuredFrames: Int = 6,
        warmupFrames: Int = 2,
        refreshRate: Double = 120.0,
        rotationSeconds: Double = 60.0,
        trace: Boolean = false,
    ) = BenchmarkRunOptions(
        width = 360,
        height = 800,
        density = 1f,
        refreshRateHz = refreshRate,
        warmupFrames = warmupFrames,
        measuredFrames = measuredFrames,
        rotationSeconds = rotationSeconds,
        includeFrameTrace = trace,
    )

    @Test
    fun everyMaterial3BenchmarkPageRendersComposesAndScrolls() {
        for (page in BenchmarkPage.entries) {
            val scenario = BenchmarkScenarios.smoke(page)
            val report = MaterialBenchmarkRunner.run(scenario, options())
            assertEquals(scenario.id, report.scenarioId)
            assertEquals(page, report.page)
            assertEquals(1, report.pages.size)
            assertEquals(6, report.frameMetrics.sampleCount)
            assertEquals(6, report.measuredFrames)
            assertTrue(report.itemCount > 0, "$page has no items")
            assertEquals(0, report.displayListMetrics.emptyFrames, "$page produced an empty frame")
            assertTrue(report.displayListMetrics.averageCommands > 0.0, "$page produced no draw commands")
            assertTrue(report.compositionMetrics.pageCompositions > 0L, "$page never composed")
            assertTrue(report.compositionMetrics.itemCompositions > 0L, "$page never composed an item")
            assertTrue(report.scrollMetrics.distancePixels > 0.0, "$page did not scroll")
            assertTrue(report.frameMetrics.p95FrameTimeMs >= 0.0)
            assertTrue(report.frameMetrics.averageFps > 0.0)
            assertTrue(report.budget.frameBudgetMs > 0.0)
        }
    }

    @Test
    fun productCatalogSupportsListAndGridModes() {
        val gridScenario = BenchmarkScenarios.smoke(BenchmarkPage.PRODUCT_CATALOG).copy(productColumns = 2)
        val listScenario = BenchmarkScenarios.smoke(BenchmarkPage.PRODUCT_CATALOG).copy(productColumns = null)
        val grid = MaterialBenchmarkRunner.run(gridScenario, options())
        val list = MaterialBenchmarkRunner.run(listScenario, options())
        assertTrue(grid.displayListMetrics.averageCommands > 0.0)
        assertTrue(list.displayListMetrics.averageCommands > 0.0)
        assertTrue(grid.compositionMetrics.itemCompositions > 0L)
        assertTrue(list.compositionMetrics.itemCompositions > 0L)
        assertTrue(grid.scrollMetrics.distancePixels > 0.0)
        assertTrue(list.scrollMetrics.distancePixels > 0.0)
    }

    @Test
    fun multiPageScenarioRotatesPagesAndAggregatesMetrics() {
        val scenario = BenchmarkScenarios.smoke(BenchmarkPage.SOCIAL_FEED).copy(
            id = "SMOKE-ROTATE",
            pages = listOf(BenchmarkPage.SOCIAL_FEED, BenchmarkPage.PRODUCT_CATALOG),
            workloadLevel = WorkloadLevel.L0,
        )
        val report = MaterialBenchmarkRunner.run(
            scenario,
            options(measuredFrames = 9, warmupFrames = 0, refreshRate = 60.0, rotationSeconds = 0.05),
        )
        // 0.05s * 60Hz = 3 frames per page.
        assertEquals(listOf(BenchmarkPage.SOCIAL_FEED, BenchmarkPage.PRODUCT_CATALOG), report.pages)
        assertEquals(9, report.frameMetrics.sampleCount)
        assertEquals(0, report.displayListMetrics.emptyFrames)
        assertTrue(report.compositionMetrics.pageCompositions >= 3L)
        assertTrue(report.scrollMetrics.distancePixels > 0.0)
        assertTrue(report.itemCount == BenchmarkCounts.FEED_ITEMS + BenchmarkCounts.PRODUCT_ITEMS)
    }

    @Test
    fun l0RunHasNoDynamicWorkloadButStillRecomposesOnScroll() {
        val scenario = BenchmarkScenarios.smoke(
            BenchmarkPage.SOCIAL_FEED,
            workloadLevel = WorkloadLevel.L0,
        )
        val report = MaterialBenchmarkRunner.run(
            scenario,
            options(measuredFrames = 40, warmupFrames = 2, refreshRate = 120.0),
        )
        assertEquals(WorkloadLevel.L0, report.workloadLevel)
        assertTrue(report.frameMetrics.sampleCount == 40)
        assertTrue(report.scrollMetrics.distancePixels > 0.0)
        // Scrolling through multiple cards invokes page/item composition without dynamic workload.
        assertTrue(report.compositionMetrics.itemCompositions > 0L)
        assertTrue(report.displayListMetrics.averageCommands > 0.0)
    }

    @Test
    fun extremeStressL4CompletesAndReportsAnimations() {
        val scenario = BenchmarkScenarios.smoke(
            BenchmarkPage.EXTREME_STRESS,
            workloadLevel = WorkloadLevel.L4,
        )
        val report = MaterialBenchmarkRunner.run(scenario, options(measuredFrames = 2, warmupFrames = 0))
        assertEquals(2, report.frameMetrics.sampleCount)
        assertEquals(WorkloadLevel.L4, report.workloadLevel)
        assertEquals(null, report.budget.p95BudgetMs)
        assertTrue(report.budget.passed)
        assertEquals(0, report.displayListMetrics.emptyFrames)
    }

    @Test
    fun reportJsonIsWellFormedAndIncludesTraceWhenRequested() {
        val scenario = BenchmarkScenarios.smoke(BenchmarkPage.SOCIAL_FEED).copy(name = "Quote \"Feed\"\n")
        val report = MaterialBenchmarkRunner.run(scenario, options(measuredFrames = 3, warmupFrames = 1, trace = true))
        val trace = report.frameTraceMs
        assertNotNull(trace)
        assertEquals(3, trace.size)
        val json = report.toJson()
        assertTrue(json.startsWith("{") && json.endsWith("}"))
        assertTrue(json.contains("\"scenarioName\": \"Quote \\\"Feed\\\"\\n\""))
        assertTrue(json.contains("\"framesMs\": ["))
        assertTrue(json.contains("\"renderer\": \"HEADLESS\""))
        assertTrue(json.contains("\"gpuFrameTimeMs\": null"))
        assertTrue(json.contains("\"heapPeakMb\": null"))
    }

    @Test
    fun deterministicScrollDistanceMatchesAcrossRuns() {
        val scenario = BenchmarkScenarios.require("SC-001")
        val first = MaterialBenchmarkRunner.run(scenario, options(measuredFrames = 30, warmupFrames = 5))
        val second = MaterialBenchmarkRunner.run(scenario, options(measuredFrames = 30, warmupFrames = 5))
        assertEquals(first.scrollMetrics.distancePixels, second.scrollMetrics.distancePixels)
        assertEquals(first.itemCount, second.itemCount)
        assertEquals(first.frameMetrics.sampleCount, second.frameMetrics.sampleCount)
    }
}
