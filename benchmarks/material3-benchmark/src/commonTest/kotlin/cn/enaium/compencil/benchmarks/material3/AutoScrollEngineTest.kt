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

class AutoScrollEngineTest {
    @Test
    fun pingPongReversesAndPausesAtEdge() {
        val engine = AutoScrollEngine(
            AutoScrollConfig(
                mode = AutoScrollMode.PING_PONG,
                minSpeedPxPerSecond = 1000f,
                maxSpeedPxPerSecond = 1000f,
                edgePauseMs = 100L,
            ),
        )
        var time = 0L
        assertEquals(0f, engine.nextDelta(time, canScrollBackward = true, canScrollForward = true))
        time += 10_000_000L
        val down = engine.nextDelta(time, canScrollBackward = true, canScrollForward = true)
        assertTrue(down > 0f)
        assertEquals(1f, engine.direction)

        time += 10_000_000L
        val edge = engine.nextDelta(time, canScrollBackward = true, canScrollForward = false)
        assertEquals(0f, edge)
        assertEquals(-1f, engine.direction)
        assertEquals(1, engine.edgeReversals)
        assertEquals(1, engine.edgePauses)

        time += 50_000_000L
        assertEquals(0f, engine.nextDelta(time, canScrollBackward = true, canScrollForward = false))
        time += 60_000_000L
        val up = engine.nextDelta(time, canScrollBackward = true, canScrollForward = false)
        assertTrue(up < 0f)
    }

    @Test
    fun nonRepeatingEngineStopsAtEdge() {
        val engine = AutoScrollEngine(
            AutoScrollConfig(
                mode = AutoScrollMode.CONTINUOUS,
                minSpeedPxPerSecond = 350f,
                maxSpeedPxPerSecond = 350f,
                repeat = false,
            ),
        )
        engine.nextDelta(0L, true, true)
        engine.nextDelta(8_333_333L, true, true)
        val edge = engine.nextDelta(16_666_666L, true, false)
        assertEquals(0f, edge)
        assertTrue(engine.isStopped)
        assertEquals(0f, engine.nextDelta(25_000_000L, true, false))
    }

    @Test
    fun variableSpeedStaysInConfiguredRange() {
        val engine = AutoScrollEngine(
            AutoScrollConfig(
                mode = AutoScrollMode.VARIABLE_SPEED,
                minSpeedPxPerSecond = 200f,
                maxSpeedPxPerSecond = 1200f,
                edgePauseMs = 0L,
            ),
        )
        engine.nextDelta(0L, true, true)
        var time = 0L
        var minDelta = Float.MAX_VALUE
        var maxDelta = 0f
        repeat(480) {
            time += 8_333_333L
            val delta = engine.nextDelta(time, true, true)
            if (delta > 0f) {
                // 8.33 ms * 200 px/s = 1.67 px; 8.33 ms * 1200 px/s = 10 px
                assertTrue(delta >= 1.6f && delta <= 10.1f, "delta out of range: $delta")
                minDelta = minOf(minDelta, delta)
                maxDelta = maxOf(maxDelta, delta)
            }
        }
        assertTrue(minDelta < 3f)
        assertTrue(maxDelta > 8f)
    }

    @Test
    fun flingDeceleratesAndResetsAtEdge() {
        val engine = AutoScrollEngine(
            AutoScrollConfig(
                mode = AutoScrollMode.FLING,
                minSpeedPxPerSecond = 300f,
                maxSpeedPxPerSecond = 1600f,
                edgePauseMs = 100L,
            ),
        )
        engine.nextDelta(0L, true, true)
        var time = 0L
        var first = 0f
        var later = 0f
        repeat(120) {
            time += 8_333_333L
            val delta = engine.nextDelta(time, true, true)
            if (first == 0f) first = delta else later = delta
        }
        assertTrue(first > later, "fling should decelerate: $first -> $later")
        assertTrue(later >= 300f * 0.00833f - 0.01f)

        time += 8_333_333L
        assertEquals(0f, engine.nextDelta(time, true, false))
        assertEquals(-1f, engine.direction)
        time += 50_000_000L
        assertEquals(0f, engine.nextDelta(time, true, false))
        time += 60_000_000L
        val reset = engine.nextDelta(time, true, false)
        assertTrue(reset < 0f)
    }

    @Test
    fun randomAndStressModesAreDeterministicForTheSameSeed() {
        for (mode in listOf(AutoScrollMode.RANDOM, AutoScrollMode.STRESS)) {
            val config = AutoScrollConfig(
                mode = mode,
                minSpeedPxPerSecond = 150f,
                maxSpeedPxPerSecond = 2000f,
                edgePauseMs = 80L,
                randomSeed = 777L,
            )
            val first = AutoScrollEngine(config)
            val second = AutoScrollEngine(config)
            var time = 0L
            repeat(300) {
                time += 8_333_333L
                val a = first.nextDelta(time, true, true)
                val b = second.nextDelta(time, true, true)
                assertEquals(a, b)
            }
            assertEquals(first.directionSwitches, second.directionSwitches)
            assertEquals(first.distancePixels, second.distancePixels)
            assertTrue(first.directionSwitches > 0, "$mode should switch direction")
        }
    }

    @Test
    fun resetRestoresInitialState() {
        val engine = AutoScrollEngine(
            AutoScrollConfig(mode = AutoScrollMode.RANDOM, randomSeed = 9L),
        )
        var time = 0L
        repeat(100) {
            time += 8_333_333L
            engine.nextDelta(time, true, true)
        }
        assertTrue(engine.distancePixels > 0.0)
        engine.reset()
        assertEquals(0.0, engine.distancePixels)
        assertEquals(0, engine.directionSwitches)
        assertEquals(1f, engine.direction)
    }
}
