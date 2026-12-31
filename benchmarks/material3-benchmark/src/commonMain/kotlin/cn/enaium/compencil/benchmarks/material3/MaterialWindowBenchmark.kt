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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.fillMaxSize
import kotlin.math.min
import kotlin.math.roundToInt

/** Configuration for a benchmark driven by a real host window/frame clock. */
data class MaterialWindowOptions(
    val warmupFrames: Int = 60,
    /** Minimum warmup duration on a real host; shader/atlas warmup can land after a fixed frame count. */
    val warmupMinDurationSeconds: Double = 0.0,
    val measuredFrames: Int = 240,
    val refreshRateHz: Double = 120.0,
    val width: Int = 480,
    val height: Int = 900,
    val density: Float = 3f,
    val darkTheme: Boolean = false,
    val includeFrameTrace: Boolean = false,
    val rotationSeconds: Double = 60.0,
    val memorySampler: PlatformMemorySampler = PlatformMemorySampler.None,
) {
    init {
        require(warmupFrames >= 0) { "warmupFrames must be >= 0" }
        require(warmupMinDurationSeconds >= 0.0) { "warmupMinDurationSeconds must be >= 0" }
        require(measuredFrames > 0) { "measuredFrames must be > 0" }
        require(refreshRateHz > 0.0) { "refreshRateHz must be positive" }
        require(width > 0 && height > 0) { "Surface size must be positive" }
        require(density > 0f) { "density must be positive" }
        require(rotationSeconds > 0.0) { "rotationSeconds must be positive" }
    }

    fun frameIntervalNanos(): Long =
        (1_000_000_000.0 / refreshRateHz).toLong().coerceAtLeast(1L)
}

/**
 * Drives one scenario against a real host frame loop (for example Android SDL).
 * The session owns its data and scroll state so the UI only needs to render the
 * current page and advance one frame per callback.
 */
class MaterialWindowBenchmarkSession(
    val scenario: BenchmarkScenario,
    val options: MaterialWindowOptions,
) {
    val dataset = BenchmarkDataset(scenario.seed)
    val dynamicState = DynamicWorkloadState()
    val workload = WorkloadConfig.of(scenario.workloadLevel)
    val counters = BenchmarkCompositionCounters()
    private val workloadController = DynamicWorkloadController(workload, dynamicState)

    private var pageIndex: Int = 0
    val activePageState = mutableStateOf(
        createPageState(scenario.pages.first()),
    )

    private var engine: AutoScrollEngine = AutoScrollEngine(scenario.scrollConfig(0))
    private var skipScroll: Boolean = false
    private val collector = FrameMetricsCollector(options.measuredFrames, options.refreshRateHz).also {
        if (options.includeFrameTrace) it.enableTrace(options.measuredFrames)
    }
    private var callbackIndex: Int = 0
    private var firstFrameNanos: Long? = null
    private var previousFrameNanos: Long = 0L
    private var hasPreviousFrame: Boolean = false
    private var measuredStarted: Boolean = false
    private var warmupCallbacks: Int = 0
    private var measuredSpanNanos: Long = 0L
    private var totalDirectionSwitches: Int = 0
    private var totalEdgeReversals: Int = 0
    private var totalEdgePauses: Int = 0
    private var totalDistance: Double = 0.0
    private var started: Boolean = false
    private var finished: Boolean = false
    private val rotationFrames: Int = if (scenario.pages.size > 1) {
        (options.rotationSeconds * options.refreshRateHz).roundToInt().coerceAtLeast(1)
    } else {
        Int.MAX_VALUE
    }

    val warmupMinDurationNanos: Long =
        (options.warmupMinDurationSeconds * 1_000_000_000.0).toLong().coerceAtLeast(0L)

    fun start() {
        if (started) return
        started = true
        options.memorySampler.start()
    }

    /**
     * Advances one host frame callback at [frameTimeNanos].
     *
     * Returns true once the final measured callback has been reached. The
     * caller still invokes [finish] after the frame callback returns.
     */
    fun onFrame(frameTimeNanos: Long): Boolean {
        if (finished) return true
        if (!started) start()
        val index = callbackIndex
        if (firstFrameNanos == null) firstFrameNanos = frameTimeNanos
        if (index > 0 && index % rotationFrames == 0) {
            rotatePage()
        }

        if (hasPreviousFrame && measuredStarted) {
            val interval = (frameTimeNanos - previousFrameNanos).coerceAtLeast(0L)
            collector.recordFrameTime(interval)
            measuredSpanNanos += interval
        }
        previousFrameNanos = frameTimeNanos
        hasPreviousFrame = true
        if (!measuredStarted) {
            val elapsed = frameTimeNanos - (firstFrameNanos ?: frameTimeNanos)
            if (index >= options.warmupFrames && elapsed >= warmupMinDurationNanos) {
                measuredStarted = true
                warmupCallbacks = index
            }
        }

        val target = activePageState.value.scrollTarget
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
        workloadController.update(frameTimeNanos)
        options.memorySampler.sample()
        callbackIndex = index + 1
        return measuredStarted && collector.recordedFrames >= options.measuredFrames
    }

    /**
     * Completes the session. [rendererName] and [surfaceSize] come from the
     * host once it has actually created/presented a frame.
     */
    fun finish(
        rendererName: String,
        surfaceSize: Pair<Int, Int>? = null,
    ): BenchmarkReport {
        check(started) { "Benchmark session was not started" }
        check(!finished) { "Benchmark session already finished" }
        finished = true
        accumulateEngine()
        options.memorySampler.sample()
        val memory = options.memorySampler.finish()
        // A host frame callback exposes the frame interval, not the CPU work inside a frame.
        val frameMetrics = collector.snapshot().copy(cpuFrameTimeMs = null)
        val surfaceWidth = surfaceSize?.first ?: options.width
        val surfaceHeight = surfaceSize?.second ?: options.height
        val budget = createWindowBudget(scenario, options, frameMetrics)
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
            renderer = rendererName.ifBlank { "UNKNOWN" },
            refreshRateHz = options.refreshRateHz,
            scenarioDurationSeconds = scenario.durationSeconds,
            simulatedDurationSeconds = measuredSpanNanos / 1_000_000_000.0,
            surfaceWidth = surfaceWidth,
            surfaceHeight = surfaceHeight,
            density = options.density,
            scrollMode = scenario.scrollMode,
            minSpeedPxPerSecond = scenario.minSpeedPxPerSecond,
            maxSpeedPxPerSecond = scenario.maxSpeedPxPerSecond,
            workloadLevel = scenario.workloadLevel,
            seed = scenario.seed,
            warmupFrames = warmupCallbacks,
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
            displayListMetrics = DisplayListSummary(0.0, 0.0, 0),
            memoryMetrics = memory,
            budget = budget,
            frameTraceMs = collector.traceMs(),
            displayListMeasured = false,
        )
    }

    private fun rotatePage() {
        accumulateEngine()
        pageIndex = (pageIndex + 1) % scenario.pages.size
        activePageState.value = createPageState(scenario.pages[pageIndex])
        engine = AutoScrollEngine(scenario.scrollConfig(pageIndex))
        skipScroll = true
    }

    private fun accumulateEngine() {
        totalDirectionSwitches += engine.directionSwitches
        totalEdgeReversals += engine.edgeReversals
        totalEdgePauses += engine.edgePauses
        totalDistance += engine.distancePixels
    }

    private fun createPageState(page: BenchmarkPage): BenchmarkPageState = BenchmarkPageState(
        page = page,
        dataset = dataset,
        dynamic = dynamicState,
        workload = workload,
        counters = counters,
        productColumns = if (page == BenchmarkPage.PRODUCT_CATALOG) scenario.productColumns else null,
        imageHeavy = page == BenchmarkPage.SOCIAL_FEED && scenario.imageHeavy,
        darkTheme = options.darkTheme,
    )

    private fun createWindowBudget(
        scenario: BenchmarkScenario,
        options: MaterialWindowOptions,
        frameMetrics: FrameMetricsSummary,
    ): BudgetSummary {
        val frameBudget = BenchmarkBudgets.frameBudgetMs(options.refreshRateHz)
        val p95Budget = BenchmarkBudgets.p95BudgetMs(options.refreshRateHz, scenario.workloadLevel)
        val tolerance = if (p95Budget == null) 0.0 else min(p95Budget * 0.12, 1.0)
        return BudgetSummary(
            frameBudgetMs = frameBudget,
            p95BudgetMs = p95Budget,
            passed = p95Budget == null || frameMetrics.p95FrameTimeMs <= p95Budget + tolerance,
            toleranceMs = tolerance,
        )
    }
}

/**
 * Composes the active benchmark page and advances the session on the host's
 * frame clock. One long-lived effect owns the loop for the whole run.
 */
@Composable
fun MaterialWindowBenchmark(
    session: MaterialWindowBenchmarkSession,
    rendererName: () -> String,
    surfaceSize: () -> Pair<Int, Int>? = { null },
    onFinished: (BenchmarkReport) -> Unit,
) {
    val ui = currentUiScope.composition
    val pageState = session.activePageState.value
    MaterialBenchmarkPage(pageState)
    LaunchedEffect(session) {
        session.start()
        while (true) {
            var done = false
            withFrameNanos {
                ui.requestFrame()
                done = session.onFrame(it)
            }
            if (done) break
        }
        val report = session.finish(rendererName(), surfaceSize())
        onFinished(report)
    }
}


