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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun runWindowSession(
    session: MaterialWindowBenchmarkSession,
    frameIntervalNanos: Long,
    width: Int = 360,
    height: Int = 800,
): BenchmarkReport {
    val composition = UiComposition()
    composition.density = Density(session.options.density, 1f)
    composition.setContent {
        MaterialBenchmarkPage(session.activePageState.value)
    }
    try {
        composition.sendFrame(0L)
        composition.render(width, height)
        var time = 1_000_000L
        while (true) {
            val done = session.onFrame(time)
            composition.sendFrame(time)
            composition.render(width, height)
            time += frameIntervalNanos
            if (done) break
        }
        return session.finish("TEST", width to height)
    } finally {
        composition.close()
    }
}

class MaterialWindowBenchmarkTest {
    @Test
    fun windowSessionCollectsFrameIntervalsAndScrolls() {
        val scenario = BenchmarkScenarios.smoke(
            BenchmarkPage.SOCIAL_FEED,
            workloadLevel = WorkloadLevel.L1,
        )
        val session = MaterialWindowBenchmarkSession(
            scenario = scenario,
            options = MaterialWindowOptions(
                warmupFrames = 2,
                measuredFrames = 8,
                refreshRateHz = 100.0,
                width = 360,
                height = 800,
                density = 1f,
                includeFrameTrace = true,
            ),
        )
        val report = runWindowSession(session, frameIntervalNanos = 10_000_000L)
        assertEquals(8, report.frameMetrics.sampleCount)
        assertEquals(8, report.measuredFrames)
        assertEquals(10.0, report.frameMetrics.medianFrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(10.0, report.frameMetrics.p95FrameTimeMs, absoluteTolerance = 0.001)
        assertEquals(100.0, report.frameMetrics.averageFps, absoluteTolerance = 0.001)
        assertEquals(0, report.frameMetrics.droppedFrames)
        assertEquals(8, report.frameTraceMs?.size)
        assertTrue(report.frameTraceMs!!.all { it == 10.0 })
        assertEquals(0.08, report.simulatedDurationSeconds, absoluteTolerance = 0.0001)
        assertTrue(report.scrollMetrics.distancePixels > 0.0)
        assertTrue(report.compositionMetrics.pageCompositions > 0L)
        assertTrue(report.compositionMetrics.itemCompositions > 0L)
        assertFalse(report.displayListMeasured)
        assertEquals(0, report.displayListMetrics.emptyFrames)
        assertEquals("TEST", report.renderer)
        assertEquals(360, report.surfaceWidth)
        assertEquals(800, report.surfaceHeight)
    }

    @Test
    fun windowSessionRotatesPages() {
        val scenario = BenchmarkScenarios.smoke(BenchmarkPage.SOCIAL_FEED).copy(
            id = "WINDOW-ROTATE",
            pages = listOf(BenchmarkPage.SOCIAL_FEED, BenchmarkPage.PRODUCT_CATALOG),
        )
        val session = MaterialWindowBenchmarkSession(
            scenario = scenario,
            options = MaterialWindowOptions(
                warmupFrames = 1,
                measuredFrames = 9,
                refreshRateHz = 100.0,
                rotationSeconds = 0.05,
            ),
        )
        val report = runWindowSession(session, frameIntervalNanos = 10_000_000L)
        assertEquals(listOf(BenchmarkPage.SOCIAL_FEED, BenchmarkPage.PRODUCT_CATALOG), report.pages)
        assertEquals(9, report.frameMetrics.sampleCount)
        assertEquals(0.09, report.simulatedDurationSeconds, absoluteTolerance = 0.0001)
        assertEquals(BenchmarkCounts.FEED_ITEMS + BenchmarkCounts.PRODUCT_ITEMS, report.itemCount)
        assertTrue(report.compositionMetrics.pageCompositions >= 2L)
        assertTrue(report.scrollMetrics.distancePixels > 0.0)
    }

    @Test
    fun refreshRateControlsFrameBudget() {
        val scenario = BenchmarkScenarios.smoke(BenchmarkPage.SOCIAL_FEED)
        val session = MaterialWindowBenchmarkSession(
            scenario = scenario,
            options = MaterialWindowOptions(
                warmupFrames = 0,
                measuredFrames = 2,
                refreshRateHz = 60.0,
            ),
        )
        val report = runWindowSession(session, frameIntervalNanos = 16_000_000L)
        assertEquals(16.666667, report.budget.frameBudgetMs, absoluteTolerance = 0.001)
        assertEquals(0, report.frameMetrics.droppedFrames)
    }
}
