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

package cn.enaium.compencil.animation

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal const val DefaultVisibilityThreshold = 0.01f

private const val NanosPerSecond = 1_000_000_000.0
private const val NanosPerMilli = 1_000_000L
private const val MaxSpringMillis = 10_000

/** A time-parameterized animation over a numeric vector. */
internal interface VectorAnimation {

    val durationNanos: Long

    fun isFinished(elapsedNanos: Long): Boolean

    fun valueAt(elapsedNanos: Long, out: MutableAnimationVector)

    fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector)

    fun finalValue(out: MutableAnimationVector)

    /** Whether the settled value is exactly the animation target. */
    val finalValueIsEnd: Boolean get() = true
}

internal fun createVectorAnimation(
    spec: AnimationSpec,
    start: AnimationVector,
    end: AnimationVector,
    initialVelocity: AnimationVector? = null,
    threshold: Float = DefaultVisibilityThreshold,
): VectorAnimation {
    require(start.size == end.size) { "Start and end vectors must have the same dimension" }
    val startVector = start.copyToMutable()
    val endVector = end.copyToMutable()
    normalizeColorVectorSpaces(startVector, endVector)
    val velocity = initialVelocity?.takeIf { it.size == start.size }?.copyToMutable()
        ?: createMutableVector(start.size)
    val resolvedThreshold = threshold.coerceAtLeast(0.0001f)
    return when (spec) {
        is SnapSpec -> SnapAnimation(startVector, endVector, spec)
        is SpringSpec -> SpringAnimation(
            startVector,
            endVector,
            velocity,
            spec,
            (spec.visibilityThreshold ?: resolvedThreshold).coerceAtLeast(0.0001f),
        )
        is KeyframesSpec -> KeyframesAnimation(startVector, endVector, spec)
        is RepeatableSpec -> RepeatableAnimation(startVector, endVector, velocity, spec, resolvedThreshold)
        else -> TimedAnimation(startVector, endVector, specification = spec)
    }
}

private class TimedAnimation(
    private val start: MutableAnimationVector,
    private val end: MutableAnimationVector,
    private val specification: AnimationSpec,
) : VectorAnimation {

    private val delayNanos: Long =
        (specification as? TweenSpec)?.delayMillis?.coerceAtLeast(0)?.toLong()?.times(NanosPerMilli) ?: 0L
    private val activeNanos: Long =
        specification.durationMillis.coerceAtLeast(0).toLong() * NanosPerMilli

    override val durationNanos: Long = delayNanos + activeNanos

    override fun isFinished(elapsedNanos: Long): Boolean = elapsedNanos >= durationNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (elapsedNanos <= delayNanos) {
            start.copyInto(out)
            return
        }
        if (activeNanos <= 0L) {
            end.copyInto(out)
            return
        }
        val activeElapsed = (elapsedNanos - delayNanos).coerceIn(0L, activeNanos)
        val fraction = (activeElapsed.toDouble() / activeNanos.toDouble()).toFloat().coerceIn(0f, 1f)
        val eased = specification.ease(fraction)
        lerpVectors(start, end, eased, out)
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (activeNanos <= 0L || elapsedNanos <= delayNanos) {
            out.reset()
            return
        }
        val durationSeconds = activeNanos / NanosPerSecond
        val seconds = (elapsedNanos - delayNanos).coerceAtLeast(0L) / NanosPerSecond
        val delta = max(durationSeconds * 0.001, 1e-5)
        val from = (seconds - delta).coerceAtLeast(0.0)
        val to = (seconds + delta).coerceAtMost(durationSeconds)
        val span = (to - from).coerceAtLeast(1e-9)
        val fromFraction = (from / durationSeconds).coerceIn(0.0, 1.0).toFloat()
        val toFraction = (to / durationSeconds).coerceIn(0.0, 1.0).toFloat()
        val deltaEase = (specification.ease(toFraction) - specification.ease(fromFraction)) / span.toFloat()
        for (index in 0 until out.size) {
            out[index] = (end[index] - start[index]) * deltaEase
        }
    }

    override fun finalValue(out: MutableAnimationVector) {
        end.copyInto(out)
    }
}

private class KeyframesAnimation(
    private val start: MutableAnimationVector,
    private val end: MutableAnimationVector,
    private val spec: KeyframesSpec,
) : VectorAnimation {

    override val durationNanos: Long = spec.durationMillis.coerceAtLeast(0).toLong() * NanosPerMilli
    private val finalFraction: Float = spec.keyframes.lastOrNull()?.value ?: 1f

    override val finalValueIsEnd: Boolean get() = finalFraction == 1f

    override fun isFinished(elapsedNanos: Long): Boolean = elapsedNanos >= durationNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (durationNanos <= 0L) {
            finalValue(out)
            return
        }
        val fraction = spec.fractionAt((elapsedNanos / NanosPerSecond * 1000.0).toFloat())
        lerpVectors(start, end, fraction, out)
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (durationNanos <= 0L) {
            out.reset()
            return
        }
        val durationSeconds = durationNanos / NanosPerSecond
        val seconds = elapsedNanos.coerceAtLeast(0L) / NanosPerSecond
        val delta = max(durationSeconds * 0.001, 1e-5)
        val from = (seconds - delta).coerceAtLeast(0.0)
        val to = (seconds + delta).coerceAtMost(durationSeconds)
        val span = (to - from).coerceAtLeast(1e-9)
        val fromFraction = spec.fractionAt((from * 1000.0).toFloat())
        val toFraction = spec.fractionAt((to * 1000.0).toFloat())
        val deltaFraction = (toFraction - fromFraction) / span.toFloat()
        for (index in 0 until out.size) {
            out[index] = (end[index] - start[index]) * deltaFraction
        }
    }

    override fun finalValue(out: MutableAnimationVector) {
        lerpVectors(start, end, finalFraction, out)
    }
}

private class SnapAnimation(
    private val start: MutableAnimationVector,
    private val end: MutableAnimationVector,
    spec: SnapSpec,
) : VectorAnimation {

    private val delayNanos: Long = spec.delayMillis.coerceAtLeast(0).toLong() * NanosPerMilli

    override val durationNanos: Long get() = delayNanos

    override fun isFinished(elapsedNanos: Long): Boolean = elapsedNanos >= delayNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (elapsedNanos < delayNanos) start.copyInto(out) else end.copyInto(out)
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        out.reset()
    }

    override fun finalValue(out: MutableAnimationVector) {
        end.copyInto(out)
    }
}

private class SpringAnimation(
    private val start: MutableAnimationVector,
    private val end: MutableAnimationVector,
    initialVelocity: MutableAnimationVector,
    spec: SpringSpec,
    threshold: Float,
) : VectorAnimation {

    private val springDamping = spec.dampingRatio.toDouble().coerceAtLeast(0.0)
    private val springStiffness = spec.stiffness.toDouble().coerceAtLeast(1e-6)
    private val omega = sqrt(springStiffness)
    private val thresholdValue = threshold.toDouble()
    private val velocityThreshold = max(thresholdValue * omega * 2.0, 1e-4)
    private val dimensions = start.size
    private val initialDisplacements = DoubleArray(dimensions) { start[it].toDouble() - end[it].toDouble() }
    private val initialVelocities = DoubleArray(dimensions) { initialVelocity[it].toDouble() }

    override val durationNanos: Long = computeSettleNanos()

    private fun computeSettleNanos(): Long {
        for (millis in 0..MaxSpringMillis) {
            val seconds = millis / 1000.0
            var settled = true
            for (index in 0 until dimensions) {
                val displacement = springDisplacement(
                    springDamping, springStiffness, initialDisplacements[index], initialVelocities[index], seconds,
                )
                if (abs(displacement) > thresholdValue) {
                    settled = false
                    break
                }
                val velocity = springVelocity(
                    springDamping, springStiffness, initialDisplacements[index], initialVelocities[index], seconds,
                )
                if (abs(velocity) > velocityThreshold) {
                    settled = false
                    break
                }
            }
            if (settled) return millis.toLong() * NanosPerMilli
        }
        return MaxSpringMillis.toLong() * NanosPerMilli
    }

    override fun isFinished(elapsedNanos: Long): Boolean = elapsedNanos >= durationNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        val seconds = elapsedNanos.coerceAtLeast(0L) / NanosPerSecond
        for (index in 0 until dimensions) {
            val displacement = springDisplacement(
                springDamping, springStiffness, initialDisplacements[index], initialVelocities[index], seconds,
            )
            out[index] = (end[index] + displacement).toFloat()
        }
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        val seconds = elapsedNanos.coerceAtLeast(0L) / NanosPerSecond
        for (index in 0 until dimensions) {
            out[index] = springVelocity(
                springDamping, springStiffness, initialDisplacements[index], initialVelocities[index], seconds,
            ).toFloat()
        }
    }

    override fun finalValue(out: MutableAnimationVector) {
        end.copyInto(out)
    }
}

private class RepeatableAnimation(
    private val start: MutableAnimationVector,
    private val end: MutableAnimationVector,
    initialVelocity: MutableAnimationVector,
    private val spec: RepeatableSpec,
    threshold: Float,
) : VectorAnimation {

    private val iterations: Int = spec.iterations.coerceAtLeast(1)
    private val forwardFirst: VectorAnimation =
        createVectorAnimation(spec.animation, start, end, initialVelocity, threshold)
    private val forwardRest: VectorAnimation = if (initialVelocity.isZero()) {
        forwardFirst
    } else {
        createVectorAnimation(spec.animation, start, end, null, threshold)
    }
    private val backward: VectorAnimation = if (spec.repeatMode == RepeatMode.Reverse) {
        createVectorAnimation(spec.animation, end, start, null, threshold)
    } else {
        forwardFirst
    }
    private val innerDurationNanos: Long = forwardFirst.durationNanos
    private val totalDurationNanos: Long = saturatedMultiply(innerDurationNanos, iterations.toLong())

    override val durationNanos: Long get() = totalDurationNanos

    override val finalValueIsEnd: Boolean
        get() = !(spec.repeatMode == RepeatMode.Reverse && iterations % 2 == 0)

    override fun isFinished(elapsedNanos: Long): Boolean =
        totalDurationNanos <= 0L || elapsedNanos >= totalDurationNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (totalDurationNanos <= 0L || innerDurationNanos <= 0L || elapsedNanos >= totalDurationNanos) {
            finalValue(out)
            return
        }
        val cycleLong = elapsedNanos / innerDurationNanos
        val cycle = cycleLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        if (cycle >= iterations) {
            finalValue(out)
            return
        }
        val local = elapsedNanos - cycleLong * innerDurationNanos
        when {
            spec.repeatMode == RepeatMode.Reverse && cycle % 2 == 1 -> backward.valueAt(local, out)
            cycle == 0 -> forwardFirst.valueAt(local, out)
            else -> forwardRest.valueAt(local, out)
        }
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (totalDurationNanos <= 0L || innerDurationNanos <= 0L || elapsedNanos >= totalDurationNanos) {
            out.reset()
            return
        }
        val cycleLong = elapsedNanos / innerDurationNanos
        val cycle = cycleLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        if (cycle >= iterations) {
            out.reset()
            return
        }
        val local = elapsedNanos - cycleLong * innerDurationNanos
        if (spec.repeatMode == RepeatMode.Reverse && cycle % 2 == 1) {
            backward.velocityAt(local, out)
        } else if (cycle == 0) {
            forwardFirst.velocityAt(local, out)
        } else {
            forwardRest.velocityAt(local, out)
        }
    }

    override fun finalValue(out: MutableAnimationVector) {
        if (spec.repeatMode == RepeatMode.Reverse && iterations % 2 == 0) {
            start.copyInto(out)
        } else {
            end.copyInto(out)
        }
    }
}

internal class InfiniteRepeatEvaluator(
    start: AnimationVector,
    end: AnimationVector,
    initialVelocity: AnimationVector,
    private val spec: InfiniteRepeatableSpec,
    threshold: Float = DefaultVisibilityThreshold,
) {
    private val startVector = start.copyToMutable()
    private val endVector = end.copyToMutable()
    init { normalizeColorVectorSpaces(startVector, endVector) }
    private val forwardFirst = createVectorAnimation(spec.animation, startVector, endVector, initialVelocity, threshold)
    private val forwardRest = if (initialVelocity.isZero()) {
        forwardFirst
    } else {
        createVectorAnimation(spec.animation, startVector, endVector, null, threshold)
    }
    private val backward = if (spec.repeatMode == RepeatMode.Reverse) {
        createVectorAnimation(spec.animation, endVector, startVector, null, threshold)
    } else {
        forwardFirst
    }
    private val innerDurationNanos = forwardFirst.durationNanos
    private val offsetNanos = spec.initialStartOffset.offsetMillis.coerceAtLeast(0).toLong() * NanosPerMilli
    private val fastForward = spec.initialStartOffset.offsetType == StartOffsetType.FastForward

    fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (innerDurationNanos <= 0L) {
            endVector.copyInto(out)
            return
        }
        val active = if (fastForward) {
            elapsedNanos.coerceAtLeast(0L) + offsetNanos
        } else {
            if (elapsedNanos < offsetNanos) {
                startVector.copyInto(out)
                return
            }
            elapsedNanos - offsetNanos
        }
        val cycleLong = active / innerDurationNanos
        val local = active - cycleLong * innerDurationNanos
        val cycle = (cycleLong and 0x7FFFFFFFL).toInt()
        val reverseCycle = spec.repeatMode == RepeatMode.Reverse && cycle % 2 == 1
        when {
            reverseCycle -> backward.valueAt(local, out)
            cycle == 0 -> forwardFirst.valueAt(local, out)
            else -> forwardRest.valueAt(local, out)
        }
    }
}

/** Exponential velocity decay used by [Animatable.animateDecay]. */
internal class ExponentialDecayAnimation(
    private val start: AnimationVector,
    initialVelocity: AnimationVector,
    spec: DecayAnimationSpec,
) : VectorAnimation {

    private val friction = max(spec.frictionMultiplier.coerceAtLeast(0.0001f) * 4.2f, 0.0001f).toDouble()
    private val velocityThreshold = spec.absVelocityThreshold.coerceAtLeast(0.0001f).toDouble()
    private val dimensions = start.size
    private val initialVelocities = DoubleArray(dimensions) { initialVelocity[it].toDouble() }
    private val hasMotion: Boolean = (0 until dimensions).any { abs(initialVelocities[it]) > velocityThreshold }
    private val maxVelocity = (0 until dimensions).maxOfOrNull { abs(initialVelocities[it]) } ?: 0.0

    override val durationNanos: Long = if (!hasMotion) {
        0L
    } else {
        (ln(maxVelocity / velocityThreshold) / friction * NanosPerSecond).toLong().coerceAtLeast(0L)
    }

    override val finalValueIsEnd: Boolean get() = false

    override fun isFinished(elapsedNanos: Long): Boolean = elapsedNanos >= durationNanos

    override fun valueAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (!hasMotion || durationNanos <= 0L) {
            finalValue(out)
            return
        }
        val seconds = elapsedNanos.coerceAtLeast(0L) / NanosPerSecond
        val travel = (1.0 - exp(-friction * seconds)) / friction
        for (index in 0 until dimensions) {
            out[index] = (start[index] + initialVelocities[index] * travel).toFloat()
        }
    }

    override fun velocityAt(elapsedNanos: Long, out: MutableAnimationVector) {
        if (!hasMotion || durationNanos <= 0L) {
            out.reset()
            return
        }
        val seconds = elapsedNanos.coerceAtLeast(0L) / NanosPerSecond
        val decay = exp(-friction * seconds)
        for (index in 0 until dimensions) {
            out[index] = (initialVelocities[index] * decay).toFloat()
        }
    }

    override fun finalValue(out: MutableAnimationVector) {
        if (!hasMotion) {
            start.copyInto(out)
            return
        }
        for (index in 0 until dimensions) {
            out[index] = (start[index] + initialVelocities[index] / friction).toFloat()
        }
    }
}

internal fun createDecayAnimation(
    spec: DecayAnimationSpec,
    start: AnimationVector,
    initialVelocity: AnimationVector,
): VectorAnimation = ExponentialDecayAnimation(start, initialVelocity, spec)

internal fun springDisplacement(
    dampingRatio: Double,
    stiffness: Double,
    initialDisplacement: Double,
    initialVelocity: Double,
    timeSeconds: Double,
): Double {
    if (timeSeconds <= 0.0) return initialDisplacement
    val omega = sqrt(stiffness.coerceAtLeast(1e-9))
    val zeta = dampingRatio.coerceAtLeast(0.0)
    return when {
        zeta < 1.0 - 1e-6 -> {
            val dampedFrequency = omega * sqrt(1.0 - zeta * zeta)
            val amplitude = initialDisplacement
            val phaseTerm = (initialVelocity + zeta * omega * amplitude) / dampedFrequency
            val decay = exp(-zeta * omega * timeSeconds)
            decay * (amplitude * cos(dampedFrequency * timeSeconds) + phaseTerm * sin(dampedFrequency * timeSeconds))
        }
        zeta <= 1.0 + 1e-6 -> {
            val decay = exp(-omega * timeSeconds)
            (initialDisplacement + (initialVelocity + omega * initialDisplacement) * timeSeconds) * decay
        }
        else -> {
            val root = omega * sqrt(zeta * zeta - 1.0)
            val r1 = -zeta * omega + root
            val r2 = -zeta * omega - root
            val c1 = (initialVelocity - r2 * initialDisplacement) / (r1 - r2)
            val c2 = initialDisplacement - c1
            c1 * exp(r1 * timeSeconds) + c2 * exp(r2 * timeSeconds)
        }
    }
}

internal fun springVelocity(
    dampingRatio: Double,
    stiffness: Double,
    initialDisplacement: Double,
    initialVelocity: Double,
    timeSeconds: Double,
): Double {
    if (timeSeconds <= 0.0) return initialVelocity
    val omega = sqrt(stiffness.coerceAtLeast(1e-9))
    val zeta = dampingRatio.coerceAtLeast(0.0)
    return when {
        zeta < 1.0 - 1e-6 -> {
            val dampedFrequency = omega * sqrt(1.0 - zeta * zeta)
            val amplitude = initialDisplacement
            val phaseTerm = (initialVelocity + zeta * omega * amplitude) / dampedFrequency
            val decay = exp(-zeta * omega * timeSeconds)
            val cosTerm = cos(dampedFrequency * timeSeconds)
            val sinTerm = sin(dampedFrequency * timeSeconds)
            decay * (
                (-zeta * omega * amplitude + dampedFrequency * phaseTerm) * cosTerm +
                    (-zeta * omega * phaseTerm - dampedFrequency * amplitude) * sinTerm
                )
        }
        zeta <= 1.0 + 1e-6 -> {
            val decay = exp(-omega * timeSeconds)
            (initialVelocity - omega * (initialVelocity + omega * initialDisplacement) * timeSeconds) * decay
        }
        else -> {
            val root = omega * sqrt(zeta * zeta - 1.0)
            val r1 = -zeta * omega + root
            val r2 = -zeta * omega - root
            val c1 = (initialVelocity - r2 * initialDisplacement) / (r1 - r2)
            val c2 = initialDisplacement - c1
            c1 * r1 * exp(r1 * timeSeconds) + c2 * r2 * exp(r2 * timeSeconds)
        }
    }
}

/** Unit-step spring position used by [SpringSpec.ease]. */
internal fun springUnitPosition(dampingRatio: Double, stiffness: Double, timeSeconds: Double): Double =
    1.0 + springDisplacement(dampingRatio, stiffness, -1.0, 0.0, timeSeconds)

internal fun estimateSpringDurationMillis(dampingRatio: Float, stiffness: Float, threshold: Float): Int {
    val omega = sqrt(stiffness.toDouble().coerceAtLeast(1e-6))
    val zeta = dampingRatio.toDouble().coerceAtLeast(0.05)
    val ratio = (1.0 / threshold.toDouble().coerceAtLeast(0.0001)).coerceAtLeast(2.0)
    val seconds = when {
        zeta < 1.0 -> ln(ratio * 1.5) / (zeta * omega)
        zeta <= 1.0 + 1e-6 -> {
            val estimate = ln(ratio)
            (estimate + ln(estimate + 2.0)) / omega
        }
        else -> ln(ratio * 1.5) / ((zeta - sqrt(zeta * zeta - 1.0)) * omega)
    }.coerceIn(0.001, 10.0)
    return (seconds * 1000.0).roundToInt().coerceIn(1, 10_000)
}

private fun saturatedMultiply(a: Long, b: Long): Long {
    if (a <= 0L || b <= 0L) return 0L
    if (a > Long.MAX_VALUE / b) return Long.MAX_VALUE
    return a * b
}
