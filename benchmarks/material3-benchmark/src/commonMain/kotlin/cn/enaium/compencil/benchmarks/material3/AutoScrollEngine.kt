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

import cn.enaium.compencil.foundation.LazyGridState
import cn.enaium.compencil.foundation.LazyListState
import cn.enaium.compencil.foundation.ScrollState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** Deterministic 64-bit linear-congruential random source with stable output across platforms. */
class BenchmarkRandom(seed: Long) {
    private var state: Long = seed xor 0x5DEECE66DL

    fun nextLong(): Long {
        state = state * 6364136223846793005L + 1442695040888963407L
        return state
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        return ((nextLong() ushr 32).toLong() and 0x7FFFFFFFL).rem(bound.toLong()).toInt()
    }

    fun nextFloat(): Float {
        state = state * 6364136223846793005L + 1442695040888963407L
        return ((state ushr 40).toInt() and 0xFFFFFF) / 16_777_216f
    }

    fun nextBoolean(): Boolean = (nextLong() ushr 63) != 0L
}

/** Available automatic scrolling patterns. */
enum class AutoScrollMode {
    CONTINUOUS,
    PING_PONG,
    VARIABLE_SPEED,
    FLING,
    RANDOM,
    STRESS,
}

/** Speed presets used by scenarios and by the interactive benchmark app. */
object AutoScrollSpeeds {
    const val Slow: Float = 150f
    const val Normal: Float = 350f
    const val Fast: Float = 700f
    const val VeryFast: Float = 1200f
    const val Extreme: Float = 2000f
}

/** Configuration for a single continuous scroll session. */
data class AutoScrollConfig(
    val mode: AutoScrollMode = AutoScrollMode.PING_PONG,
    val minSpeedPxPerSecond: Float = 200f,
    val maxSpeedPxPerSecond: Float = 900f,
    val edgePauseMs: Long = 300L,
    val repeat: Boolean = true,
    val randomSeed: Long = 12345L,
) {
    init {
        require(minSpeedPxPerSecond > 0f) { "minSpeedPxPerSecond must be positive" }
        require(maxSpeedPxPerSecond >= minSpeedPxPerSecond) {
            "maxSpeedPxPerSecond must be >= minSpeedPxPerSecond"
        }
        require(edgePauseMs >= 0L) { "edgePauseMs must be non-negative" }
    }
}

/**
 * Frame-stepped automatic scroll session.
 *
 * One engine instance is kept for the whole run; it never creates a coroutine
 * per frame. Call [nextDelta] once per frame with the monotonic frame time,
 * then apply the returned delta to a [BenchmarkScrollTarget]. Edge handling is
 * expressed through the target's can-scroll flags so the engine stays pure and
 * deterministically testable.
 */
class AutoScrollEngine(val config: AutoScrollConfig) {
    private val random = BenchmarkRandom(config.randomSeed)
    private var lastFrameNanos: Long? = null
    private var pausedUntilNanos: Long = 0L
    private var stopped: Boolean = false
    private var variablePhase: Double = 0.0
    private var flingSpeed: Float = config.maxSpeedPxPerSecond
    private var randomSpeed: Float = config.maxSpeedPxPerSecond
    private var nextRandomChangeNanos: Long = 0L

    var direction: Float = 1f
        private set
    var directionSwitches: Int = 0
        private set
    var edgeReversals: Int = 0
        private set
    var edgePauses: Int = 0
        private set
    var distancePixels: Double = 0.0
        private set
    val isStopped: Boolean get() = stopped

    fun reset() {
        lastFrameNanos = null
        pausedUntilNanos = 0L
        stopped = false
        variablePhase = 0.0
        flingSpeed = config.maxSpeedPxPerSecond
        randomSpeed = config.maxSpeedPxPerSecond
        nextRandomChangeNanos = 0L
        direction = 1f
        directionSwitches = 0
        edgeReversals = 0
        edgePauses = 0
        distancePixels = 0.0
    }

    fun nextDelta(
        frameTimeNanos: Long,
        canScrollBackward: Boolean,
        canScrollForward: Boolean,
    ): Float {
        val previous = lastFrameNanos
        lastFrameNanos = frameTimeNanos
        if (previous == null) {
            initializeRandomSchedule(frameTimeNanos)
            return 0f
        }
        if (stopped) return 0f
        val dtNanos = (frameTimeNanos - previous).coerceIn(0L, MAX_DT_NANOS)
        if (dtNanos <= 0L) return 0f
        if (frameTimeNanos < pausedUntilNanos) return 0f
        val dt = dtNanos / 1_000_000_000.0

        if (config.mode == AutoScrollMode.RANDOM || config.mode == AutoScrollMode.STRESS) {
            updateRandomSchedule(frameTimeNanos)
        }

        val atEnd = direction > 0f && !canScrollForward
        val atStart = direction < 0f && !canScrollBackward
        if (atEnd || atStart) {
            edgeReversals++
            if (!config.repeat) {
                stopped = true
                return 0f
            }
            flipDirection()
            if (config.mode == AutoScrollMode.FLING) {
                flingSpeed = config.maxSpeedPxPerSecond
            }
            if (config.edgePauseMs > 0L) {
                pausedUntilNanos = frameTimeNanos + config.edgePauseMs * 1_000_000L
                edgePauses++
                return 0f
            }
        }

        val speed = currentSpeed(dt)
        val delta = (direction * speed * dt).toFloat()
        if (delta.isFinite() && delta != 0f) {
            distancePixels += abs(delta.toDouble())
        }
        return delta
    }

    private fun currentSpeed(dt: Double): Float = when (config.mode) {
        AutoScrollMode.CONTINUOUS, AutoScrollMode.PING_PONG -> config.maxSpeedPxPerSecond
        AutoScrollMode.VARIABLE_SPEED -> {
            variablePhase = (variablePhase + dt * 2.0 * PI / 4.0) % (2.0 * PI)
            val wave = (0.5 + 0.5 * sin(variablePhase)).toFloat()
            config.minSpeedPxPerSecond + (config.maxSpeedPxPerSecond - config.minSpeedPxPerSecond) * wave
        }

        AutoScrollMode.FLING -> {
            flingSpeed = (flingSpeed * exp(-1.6 * dt)).toFloat().coerceAtLeast(config.minSpeedPxPerSecond)
            flingSpeed
        }

        AutoScrollMode.RANDOM, AutoScrollMode.STRESS -> randomSpeed
    }

    private fun initializeRandomSchedule(frameTimeNanos: Long) {
        if (config.mode != AutoScrollMode.RANDOM && config.mode != AutoScrollMode.STRESS) return
        randomSpeed = randomSpeedForCurrentMode()
        nextRandomChangeNanos = frameTimeNanos + nextRandomIntervalNanos()
    }

    private fun updateRandomSchedule(frameTimeNanos: Long) {
        if (frameTimeNanos < nextRandomChangeNanos) return
        val flip = if (config.mode == AutoScrollMode.STRESS) {
            random.nextFloat() < 0.65f
        } else {
            random.nextFloat() < 0.5f
        }
        if (flip) flipDirection()
        randomSpeed = randomSpeedForCurrentMode()
        nextRandomChangeNanos = frameTimeNanos + nextRandomIntervalNanos()
    }

    private fun randomSpeedForCurrentMode(): Float {
        val spread = config.maxSpeedPxPerSecond - config.minSpeedPxPerSecond
        return if (config.mode == AutoScrollMode.STRESS) {
            config.minSpeedPxPerSecond + spread * (0.55f + 0.45f * random.nextFloat())
        } else {
            config.minSpeedPxPerSecond + spread * random.nextFloat()
        }
    }

    private fun nextRandomIntervalNanos(): Long = if (config.mode == AutoScrollMode.STRESS) {
        (40L + random.nextInt(121)) * 1_000_000L
    } else {
        (250L + random.nextInt(651)) * 1_000_000L
    }

    private fun flipDirection() {
        direction = -direction
        directionSwitches++
    }

    private companion object {
        const val MAX_DT_NANOS = 100_000_000L
    }
}

/** Applies signed pixel scroll deltas to a scroll state without starting animations. */
interface BenchmarkScrollTarget {
    val canScrollBackward: Boolean
    val canScrollForward: Boolean
    fun scrollBy(delta: Float): Float
}

class ScrollStateTarget(private val state: ScrollState) : BenchmarkScrollTarget {
    override val canScrollBackward: Boolean get() = state.canScrollBackward
    override val canScrollForward: Boolean get() = state.canScrollForward
    override fun scrollBy(delta: Float): Float = state.consumeScrollDelta(delta)
}

class LazyListScrollTarget(private val state: LazyListState) : BenchmarkScrollTarget {
    override val canScrollBackward: Boolean get() = state.canScrollBackward
    override val canScrollForward: Boolean get() = state.canScrollForward
    override fun scrollBy(delta: Float): Float = state.consumeScrollDelta(delta)
}

class LazyGridScrollTarget(private val state: LazyGridState) : BenchmarkScrollTarget {
    override val canScrollBackward: Boolean get() = state.canScrollBackward
    override val canScrollForward: Boolean get() = state.canScrollForward
    override fun scrollBy(delta: Float): Float {
        state.scrollBy(delta)
        return delta
    }
}

/**
 * A primary scroll target with additional targets driven at a fraction of the
 * primary delta. Used by nested pages and the dual-pane message page.
 */
class CompositeScrollTarget(
    private val primary: BenchmarkScrollTarget,
    private val secondaries: List<Pair<BenchmarkScrollTarget, Float>> = emptyList(),
) : BenchmarkScrollTarget {
    override val canScrollBackward: Boolean get() = primary.canScrollBackward
    override val canScrollForward: Boolean get() = primary.canScrollForward
    override fun scrollBy(delta: Float): Float {
        val consumed = primary.scrollBy(delta)
        for ((target, weight) in secondaries) {
            target.scrollBy(delta * weight)
        }
        return consumed
    }
}

fun AutoScrollEngine.applyTo(target: BenchmarkScrollTarget, frameTimeNanos: Long): Float {
    val delta = nextDelta(
        frameTimeNanos = frameTimeNanos,
        canScrollBackward = target.canScrollBackward,
        canScrollForward = target.canScrollForward,
    )
    return if (delta == 0f) 0f else target.scrollBy(delta)
}
