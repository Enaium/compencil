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
import kotlin.test.assertTrue

private fun runController(level: WorkloadLevel, frames: Int): DynamicWorkloadState {
    val state = DynamicWorkloadState()
    val controller = DynamicWorkloadController(WorkloadConfig.of(level), state)
    repeat(frames) { index ->
        controller.update(index * 8_333_333L)
    }
    return state
}

class DynamicWorkloadTest {
    @Test
    fun workloadLevelsMatchDocumentedAnimationCounts() {
        assertEquals(listOf(0, 50, 200, 500, 1000), WorkloadLevel.entries.map { it.animatedComponents })
        assertEquals(0, WorkloadConfig.of(WorkloadLevel.L0).counterUpdatesPerSecond)
        assertTrue(WorkloadConfig.of(WorkloadLevel.L1).counterUpdatesPerSecond > 0)
        assertTrue(
            WorkloadConfig.of(WorkloadLevel.L4).counterUpdatesPerSecond >
                WorkloadConfig.of(WorkloadLevel.L1).counterUpdatesPerSecond,
        )
        assertEquals(WorkloadLevel.L3, WorkloadLevel.parse("l3"))
        assertEquals(WorkloadLevel.L2, WorkloadLevel.parse("2"))
    }

    @Test
    fun l0DoesNotMutateAnyState() {
        val state = runController(WorkloadLevel.L0, frames = 1_000)
        assertEquals(0L, state.updates)
        assertEquals(0, state.counter)
        assertEquals(0f, state.progressPhase)
        assertEquals(0, state.likeCounter)
        assertEquals(0, state.imagePhase)
        assertEquals(0, state.chartPhase)
        assertEquals(0, state.colorPhase)
        assertEquals(0, state.chipPhase)
        assertEquals(0, state.tabIndex)
    }

    @Test
    fun higherLevelsUpdateAtFrequentRatesDeterministically() {
        val l1 = runController(WorkloadLevel.L1, frames = 240) // ~2 seconds at 120 Hz
        val l4 = runController(WorkloadLevel.L4, frames = 240)
        assertTrue(l1.updates > 0L)
        assertTrue(l4.updates > l1.updates)
        assertTrue(l1.counter > 0)
        assertTrue(l1.progressPhase > 0f)
        assertTrue(l1.likeCounter > 0)
        assertTrue(l1.imagePhase > 0)
        assertTrue(l1.chartPhase > 0)
        assertTrue(l4.colorPhase > 0)
        assertTrue(l4.chipPhase > 0)
        assertTrue(l4.tabIndex >= 0)

        val first = DynamicWorkloadSnapshot.of(l1)
        val second = DynamicWorkloadSnapshot.of(runController(WorkloadLevel.L1, frames = 240))
        assertEquals(first, second)
    }

    @Test
    fun updateRateTracksConfiguredFrequency() {
        val config = WorkloadConfig(
            counterUpdatesPerSecond = 10,
            progressUpdatesPerSecond = 0,
            textUpdatesPerSecond = 0,
            likeUpdatesPerSecond = 0,
            imageUpdatesPerSecond = 0,
            chartUpdatesPerSecond = 0,
            animatedComponents = 0,
        )
        val state = DynamicWorkloadState()
        val controller = DynamicWorkloadController(config, state)
        repeat(122) { index -> controller.update(index * 8_333_333L) } // >= 1 second
        assertEquals(10, state.counter)
        assertEquals(state.updates, 10L)
    }
}
