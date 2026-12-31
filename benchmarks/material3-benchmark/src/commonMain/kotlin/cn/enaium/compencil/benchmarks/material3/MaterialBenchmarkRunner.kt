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
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.UiComposition
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.TimeSource

private val benchmarkClock = TimeSource.Monotonic.markNow()

internal fun benchmarkNanoTime(): Long = benchmarkClock.elapsedNow().inWholeNanoseconds

data class BenchmarkRunOptions(
    val width: Int = 1080,
    val height: Int = 2400,
    val density: Float = 3f,
    val refreshRateHz: Double = 120.0,
    val warmupFrames: Int = 30,
    val measuredFrames: Int = 120,
    val darkTheme: Boolean = false,
    val rotationSeconds: Double = 60.0,
    val includeFrameTrace: Boolean = false,
    val memorySampler: PlatformMemorySampler = PlatformMemorySampler.None,
    val rendererName: String = MaterialBenchmarkRunner.RENDERER_NAME,
) {
    init {
        require(width > 0 && height > 0) { "Surface size must be positive" }
        require(density > 0f) { "Density must be positive" }
        require(refreshRateHz > 0.0) { "Refresh rate must be positive" }
        require(warmupFrames >= 0) { "warmupFrames must be >= 0" }
        require(measuredFrames > 0) { "measuredFrames must be > 0" }
        require(rotationSeconds > 0.0) { "rotationSeconds must be positive" }
    }

    fun frameIntervalNanos(): Long =
        (1_000_000_000.0 / refreshRateHz).roundToLong().coerceAtLeast(1L)
}

/** Runs a scenario on the retained Material 3 UI tree with a deterministic frame clock. */
object MaterialBenchmarkRunner {
    const val RENDERER_NAME: String = "HEADLESS"

    fun run(scenario: BenchmarkScenario, options: BenchmarkRunOptions): BenchmarkReport {
        val frameIntervalNanos = options.frameIntervalNanos()
        val dataset = BenchmarkDataset(scenario.seed)
        val dynamicState = DynamicWorkloadState()
        val workload = WorkloadConfig.of(scenario.workloadLevel)
        val controller = DynamicWorkloadController(workload, dynamicState)
        val counters = BenchmarkCompositionCounters()
        val activePageState = mutableStateOf(
            createPageState(scenario.pages.first(), scenario, dataset, dynamicState, workload, counters, options),
        )
        val composition = UiComposition()
        composition.density = Density(options.density, 1f)
        composition.setContent {
            val state = activePageState.value
            key(state) { MaterialBenchmarkPage(state) }
        }
        try {
            // Establish viewport sizes before the first scroll step reads canScroll flags.
            composition.sendFrame(0L)
            composition.render(options.width, options.height)
            options.memorySampler.start()

            val collector = FrameMetricsCollector(options.measuredFrames, options.refreshRateHz)
            if (options.includeFrameTrace) collector.enableTrace(options.measuredFrames)

            val rotationFrames = if (scenario.pages.size > 1) {
                (options.rotationSeconds * options.refreshRateHz).roundToInt().coerceAtLeast(1)
            } else {
                Int.MAX_VALUE
            }

            var pageState = activePageState.value
            var target = pageState.scrollTarget
            var engine = AutoScrollEngine(scenario.scrollConfig(0))
            var totalDirectionSwitches = 0
            var totalEdgeReversals = 0
            var totalEdgePauses = 0
            var totalDistance = 0.0
            var dynamicUpdates = 0L

            fun accumulateEngine() {
                totalDirectionSwitches += engine.directionSwitches
                totalEdgeReversals += engine.edgeReversals
                totalEdgePauses += engine.edgePauses
                totalDistance += engine.distancePixels
            }

            val totalFrames = options.warmupFrames + options.measuredFrames
            var frameTimeNanos = 0L
            var skipScroll = false
            for (frameIndex in 0 until totalFrames) {
                frameTimeNanos += frameIntervalNanos

                val rotate = frameIndex > 0 && frameIndex % rotationFrames == 0
                if (rotate) {
                    accumulateEngine()
                    val pageIndex = (scenario.pages.indexOf(pageState.page) + 1) % scenario.pages.size
                    pageState = createPageState(
                        page = scenario.pages[pageIndex],
                        scenario = scenario,
                        dataset = dataset,
                        dynamicState = dynamicState,
                        workload = workload,
                        counters = counters,
                        options = options,
                    )
                    activePageState.value = pageState
                    target = pageState.scrollTarget
                    engine = AutoScrollEngine(scenario.scrollConfig(pageIndex))
                    skipScroll = true
                }

                val frameStart = benchmarkNanoTime()
                if (!skipScroll) {
                    val delta = engine.nextDelta(
                        frameTimeNanos = frameTimeNanos,
                        canScrollBackward = target.canScrollBackward,
                        canScrollForward = target.canScrollForward,
                    )
                    if (delta != 0f) target.scrollBy(delta)
                } else {
                    skipScroll = false
                }
                dynamicUpdates += controller.update(frameTimeNanos)
                composition.sendFrame(frameTimeNanos)
                val displayList = composition.render(options.width, options.height)
                val elapsedNanos = benchmarkNanoTime() - frameStart

                val solidRects = displayList.solidRects?.count ?: 0
                val commandCount = displayList.commands.size
                options.memorySampler.sample()
                if (frameIndex >= options.warmupFrames) {
                    collector.record(elapsedNanos, commandCount, solidRects)
                }
            }
            accumulateEngine()
            val memory = options.memorySampler.finish()
            val frameMetrics = collector.snapshot()
            val displayListMetrics = collector.displayListSummary()
            val budget = createBudget(scenario, options, frameMetrics)
            val itemCount = if (scenario.pages.size == 1) {
                dataset.itemCount(scenario.page)
            } else {
                scenario.pages.sumOf { dataset.itemCount(it) }
            }
            return BenchmarkReport(
                scenarioId = scenario.id,
                scenarioName = scenario.name,
                pages = scenario.pages,
                page = scenario.page,
                itemCount = itemCount,
                renderer = options.rendererName,
                refreshRateHz = options.refreshRateHz,
                scenarioDurationSeconds = scenario.durationSeconds,
                simulatedDurationSeconds = options.measuredFrames * frameIntervalNanos / 1_000_000_000.0,
                surfaceWidth = options.width,
                surfaceHeight = options.height,
                density = options.density,
                scrollMode = scenario.scrollMode,
                minSpeedPxPerSecond = scenario.minSpeedPxPerSecond,
                maxSpeedPxPerSecond = scenario.maxSpeedPxPerSecond,
                workloadLevel = scenario.workloadLevel,
                seed = scenario.seed,
                warmupFrames = options.warmupFrames,
                measuredFrames = options.measuredFrames,
                frameMetrics = frameMetrics,
                scrollMetrics = ScrollMetricsSummary(
                    directionSwitches = totalDirectionSwitches,
                    edgeReversals = totalEdgeReversals,
                    edgePauses = totalEdgePauses,
                    distancePixels = totalDistance,
                ),
                compositionMetrics = CompositionMetricsSummary(
                    pageCompositions = counters.pageCompositions,
                    itemCompositions = counters.itemCompositions,
                ),
                displayListMetrics = displayListMetrics,
                memoryMetrics = memory,
                budget = budget,
                frameTraceMs = collector.traceMs(),
            )
        } finally {
            composition.close()
        }
    }

    private fun createPageState(
        page: BenchmarkPage,
        scenario: BenchmarkScenario,
        dataset: BenchmarkDataset,
        dynamicState: DynamicWorkloadState,
        workload: WorkloadConfig,
        counters: BenchmarkCompositionCounters,
        options: BenchmarkRunOptions,
    ): BenchmarkPageState = BenchmarkPageState(
        page = page,
        dataset = dataset,
        dynamic = dynamicState,
        workload = workload,
        counters = counters,
        productColumns = if (page == BenchmarkPage.PRODUCT_CATALOG) scenario.productColumns else null,
        imageHeavy = page == BenchmarkPage.SOCIAL_FEED && scenario.imageHeavy,
        darkTheme = options.darkTheme,
    )

    private fun createBudget(
        scenario: BenchmarkScenario,
        options: BenchmarkRunOptions,
        frameMetrics: FrameMetricsSummary,
    ): BudgetSummary {
        val frameBudget = BenchmarkBudgets.frameBudgetMs(options.refreshRateHz)
        val p95Budget = BenchmarkBudgets.p95BudgetMs(options.refreshRateHz, scenario.workloadLevel)
        return BudgetSummary(
            frameBudgetMs = frameBudget,
            p95BudgetMs = p95Budget,
            passed = p95Budget == null || frameMetrics.p95FrameTimeMs <= p95Budget,
        )
    }
}
