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

import cn.enaium.compencil.runtime.Stable
import cn.enaium.compencil.runtime.mutableFloatStateOf
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.mutableLongStateOf

/** Per-task update rates and animation budget for a workload level. */
data class WorkloadConfig(
    val counterUpdatesPerSecond: Int = 10,
    val progressUpdatesPerSecond: Int = 20,
    val textUpdatesPerSecond: Int = 1,
    val likeUpdatesPerSecond: Int = 5,
    val imageUpdatesPerSecond: Int = 2,
    val chartUpdatesPerSecond: Int = 5,
    val animatedComponents: Int = 100,
) {
    companion object {
        val Disabled = WorkloadConfig(0, 0, 0, 0, 0, 0, 0)

        fun of(level: WorkloadLevel): WorkloadConfig = when (level) {
            WorkloadLevel.L0 -> Disabled
            WorkloadLevel.L1 -> WorkloadConfig(
                counterUpdatesPerSecond = 10,
                progressUpdatesPerSecond = 20,
                textUpdatesPerSecond = 1,
                likeUpdatesPerSecond = 5,
                imageUpdatesPerSecond = 2,
                chartUpdatesPerSecond = 5,
                animatedComponents = level.animatedComponents,
            )

            WorkloadLevel.L2 -> WorkloadConfig(
                counterUpdatesPerSecond = 20,
                progressUpdatesPerSecond = 40,
                textUpdatesPerSecond = 2,
                likeUpdatesPerSecond = 10,
                imageUpdatesPerSecond = 4,
                chartUpdatesPerSecond = 10,
                animatedComponents = level.animatedComponents,
            )

            WorkloadLevel.L3 -> WorkloadConfig(
                counterUpdatesPerSecond = 40,
                progressUpdatesPerSecond = 80,
                textUpdatesPerSecond = 4,
                likeUpdatesPerSecond = 20,
                imageUpdatesPerSecond = 8,
                chartUpdatesPerSecond = 20,
                animatedComponents = level.animatedComponents,
            )

            WorkloadLevel.L4 -> WorkloadConfig(
                counterUpdatesPerSecond = 80,
                progressUpdatesPerSecond = 160,
                textUpdatesPerSecond = 8,
                likeUpdatesPerSecond = 40,
                imageUpdatesPerSecond = 16,
                chartUpdatesPerSecond = 40,
                animatedComponents = level.animatedComponents,
            )
        }
    }
}

/** Localized mutable state updated by [DynamicWorkloadController]. */
@Stable
class DynamicWorkloadState {
    var counter by mutableIntStateOf(0)
    var progressPhase by mutableFloatStateOf(0f)
    var textPhase by mutableIntStateOf(0)
    var likeCounter by mutableIntStateOf(0)
    var imagePhase by mutableIntStateOf(0)
    var chartPhase by mutableIntStateOf(0)
    var colorPhase by mutableIntStateOf(0)
    var chipPhase by mutableIntStateOf(0)
    var tabIndex by mutableIntStateOf(0)
    var updates by mutableLongStateOf(0L)
}

/**
 * Drives periodic state changes at the configured rates.
 *
 * Each category has its own independent clock so a change in one subsystem
 * does not force unrelated state into the same recomposition wave.
 */
class DynamicWorkloadController(
    val config: WorkloadConfig,
    val state: DynamicWorkloadState = DynamicWorkloadState(),
) {
    private var initialized = false
    private var nextCounter = 0L
    private var nextProgress = 0L
    private var nextText = 0L
    private var nextLike = 0L
    private var nextImage = 0L
    private var nextChart = 0L

    fun update(frameTimeNanos: Long): Long {
        if (!initialized) {
            initialized = true
            nextCounter = initialDeadline(frameTimeNanos, config.counterUpdatesPerSecond)
            nextProgress = initialDeadline(frameTimeNanos, config.progressUpdatesPerSecond)
            nextText = initialDeadline(frameTimeNanos, config.textUpdatesPerSecond)
            nextLike = initialDeadline(frameTimeNanos, config.likeUpdatesPerSecond)
            nextImage = initialDeadline(frameTimeNanos, config.imageUpdatesPerSecond)
            nextChart = initialDeadline(frameTimeNanos, config.chartUpdatesPerSecond)
            return 0L
        }
        var changed = 0L
        if (config.counterUpdatesPerSecond > 0 && frameTimeNanos >= nextCounter) {
            state.counter = (state.counter + 1) and 0x7FFFFFFF
            state.colorPhase = (state.colorPhase + 1) % 16
            state.chipPhase = (state.chipPhase + 1) % 16
            state.updates = state.updates + 1
            changed++
            nextCounter = advanceDeadline(nextCounter, frameTimeNanos, config.counterUpdatesPerSecond)
        }
        if (config.progressUpdatesPerSecond > 0 && frameTimeNanos >= nextProgress) {
            val next = (state.progressPhase + 0.03f) % 1f
            state.progressPhase = next
            state.updates = state.updates + 1
            changed++
            nextProgress = advanceDeadline(nextProgress, frameTimeNanos, config.progressUpdatesPerSecond)
        }
        if (config.textUpdatesPerSecond > 0 && frameTimeNanos >= nextText) {
            state.textPhase = (state.textPhase + 1) and 0x7FFFFFFF
            state.updates = state.updates + 1
            changed++
            nextText = advanceDeadline(nextText, frameTimeNanos, config.textUpdatesPerSecond)
        }
        if (config.likeUpdatesPerSecond > 0 && frameTimeNanos >= nextLike) {
            state.likeCounter = (state.likeCounter + 1) and 0x7FFFFFFF
            state.updates = state.updates + 1
            changed++
            nextLike = advanceDeadline(nextLike, frameTimeNanos, config.likeUpdatesPerSecond)
        }
        if (config.imageUpdatesPerSecond > 0 && frameTimeNanos >= nextImage) {
            state.imagePhase = (state.imagePhase + 1) % BenchmarkImages.COUNT
            state.updates = state.updates + 1
            changed++
            nextImage = advanceDeadline(nextImage, frameTimeNanos, config.imageUpdatesPerSecond)
        }
        if (config.chartUpdatesPerSecond > 0 && frameTimeNanos >= nextChart) {
            state.chartPhase = (state.chartPhase + 1) and 0x7FFFFFFF
            state.tabIndex = (state.tabIndex + 1) % 4
            state.updates = state.updates + 1
            changed++
            nextChart = advanceDeadline(nextChart, frameTimeNanos, config.chartUpdatesPerSecond)
        }
        return changed
    }

    private fun periodNanos(updatesPerSecond: Int): Long =
        if (updatesPerSecond <= 0) Long.MAX_VALUE else (1_000_000_000L / updatesPerSecond).coerceAtLeast(1L)

    private fun initialDeadline(frameTimeNanos: Long, updatesPerSecond: Int): Long =
        if (updatesPerSecond <= 0) Long.MAX_VALUE else frameTimeNanos + periodNanos(updatesPerSecond)

    private fun advanceDeadline(deadline: Long, now: Long, updatesPerSecond: Int): Long {
        val period = periodNanos(updatesPerSecond)
        var next = deadline + period
        if (next <= now) next = now + period
        return next
    }
}

/** Snapshot of dynamic state used by test assertions and reports. */
data class DynamicWorkloadSnapshot(
    val counter: Int,
    val progressPhase: Float,
    val textPhase: Int,
    val likeCounter: Int,
    val imagePhase: Int,
    val chartPhase: Int,
    val colorPhase: Int,
    val chipPhase: Int,
    val tabIndex: Int,
    val updates: Long,
) {
    companion object {
        fun of(state: DynamicWorkloadState) = DynamicWorkloadSnapshot(
            counter = state.counter,
            progressPhase = state.progressPhase,
            textPhase = state.textPhase,
            likeCounter = state.likeCounter,
            imagePhase = state.imagePhase,
            chartPhase = state.chartPhase,
            colorPhase = state.colorPhase,
            chipPhase = state.chipPhase,
            tabIndex = state.tabIndex,
            updates = state.updates,
        )
    }
}


