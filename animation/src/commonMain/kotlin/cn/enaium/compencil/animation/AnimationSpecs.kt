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

import kotlin.math.roundToInt

/** Standard spring damping ratios and stiffnesses. */
object Spring {

    const val DampingRatioNoBouncy = 1f
    const val DampingRatioLowBouncy = 0.75f
    const val DampingRatioMediumBouncy = 0.5f
    const val DampingRatioHighBouncy = 0.3f

    const val StiffnessVeryLow = 200f
    const val StiffnessLow = 400f
    const val StiffnessMediumLow = 400f
    const val StiffnessMedium = 1500f
    const val StiffnessHigh = 10000f
}

/** Jumps to the target value, optionally after a delay. */
data class SnapSpec(
    val delayMillis: Int = 0,
) : AnimationSpec {

    override val durationMillis: Int get() = delayMillis.coerceAtLeast(0)

    override fun ease(fraction: Float): Float = if (fraction >= 1f) 1f else 0f
}

fun snap(delayMillis: Int = 0): AnimationSpec = SnapSpec(delayMillis)

/** A single keyframe. [value] is a normalized progress fraction (0 = start, 1 = end). */
data class Keyframe(
    val value: Float,
    val timeMillis: Int,
    val easing: Easing = LinearEasing,
)

/** DSL receiver for [keyframes]. */
class KeyframesSpecConfig {

    var durationMillis: Int = 300

    internal val frames = ArrayList<Keyframe>()

    /** Places [this] progress fraction at [timeMillis]. */
    infix fun Float.at(timeMillis: Int): Keyframe {
        val frame = Keyframe(this, timeMillis)
        frames.removeAll { it.timeMillis == timeMillis }
        frames.add(frame)
        return frame
    }

    /** Places [this] progress fraction at a fraction of the total duration. */
    infix fun Float.atFraction(fraction: Float): Keyframe =
        this.at((fraction.coerceIn(0f, 1f) * durationMillis).roundToInt())

    /** Places [this] progress fraction at a fractional position in `0..1` of the duration. */
    infix fun Float.at(timeFraction: Float): Keyframe = atFraction(timeFraction)

    /** Changes the easing used to reach this keyframe. */
    infix fun Keyframe.using(easing: Easing): Keyframe {
        val updated = copy(easing = easing)
        val index = frames.indexOf(this)
        if (index >= 0) frames[index] = updated else frames.add(updated)
        return updated
    }
}

/** Piecewise animation through normalized keyframes. */
class KeyframesSpec(
    override val durationMillis: Int,
    rawKeyframes: List<Keyframe>,
) : AnimationSpec {

    val keyframes: List<Keyframe> = normalizeKeyframes(durationMillis, rawKeyframes)

    /** Evaluates the piecewise curve at [timeMillis]. */
    fun fractionAt(timeMillis: Float): Float {
        if (durationMillis <= 0 || keyframes.isEmpty()) return 1f
        val clamped = timeMillis.coerceIn(0f, durationMillis.toFloat())
        var index = 0
        while (index < keyframes.size - 1 && keyframes[index + 1].timeMillis <= clamped) index++
        val from = keyframes[index]
        if (index >= keyframes.size - 1) return from.value
        val to = keyframes[index + 1]
        val span = (to.timeMillis - from.timeMillis).toFloat()
        if (span <= 0f) return to.value
        val local = ((clamped - from.timeMillis) / span).coerceIn(0f, 1f)
        return from.value + (to.value - from.value) * to.easing.transform(local)
    }

    override fun ease(fraction: Float): Float {
        if (durationMillis <= 0) return 1f
        return fractionAt(fraction.coerceIn(0f, 1f) * durationMillis)
    }

    override fun equals(other: Any?): Boolean =
        other is KeyframesSpec && other.durationMillis == durationMillis && other.keyframes == keyframes

    override fun hashCode(): Int = 31 * durationMillis + keyframes.hashCode()

    override fun toString(): String = "KeyframesSpec(durationMillis=$durationMillis, keyframes=$keyframes)"
}

private fun normalizeKeyframes(durationMillis: Int, input: List<Keyframe>): List<Keyframe> {
    if (durationMillis <= 0) {
        return listOf(Keyframe(0f, 0), Keyframe(1f, 0))
    }
    val byTime = LinkedHashMap<Int, Keyframe>()
    for (frame in input) {
        val time = frame.timeMillis.coerceIn(0, durationMillis)
        if (time >= durationMillis) continue
        byTime[time] = frame.copy(timeMillis = time)
    }
    if (!byTime.containsKey(0)) byTime[0] = Keyframe(0f, 0)
    val endEasing = input.lastOrNull { it.timeMillis >= durationMillis }?.easing ?: LinearEasing
    byTime[durationMillis] = Keyframe(1f, durationMillis, endEasing)
    return byTime.values.sortedBy { it.timeMillis }
}

/** Builds a keyframes animation. [KeyframesSpecConfig.durationMillis] sets the length. */
fun keyframes(block: KeyframesSpecConfig.() -> Unit): KeyframesSpec {
    val config = KeyframesSpecConfig().apply(block)
    return KeyframesSpec(config.durationMillis, config.frames.toList())
}

/** Compatibility overload that supplies the duration before the builder runs. */
fun keyframes(durationMillis: Int, block: KeyframesSpecConfig.() -> Unit): KeyframesSpec {
    val config = KeyframesSpecConfig().apply {
        this.durationMillis = durationMillis
        block()
    }
    return KeyframesSpec(config.durationMillis, config.frames.toList())
}

enum class RepeatMode {
    Restart,
    Reverse,
}

data class RepeatableSpec(
    val iterations: Int,
    val animation: AnimationSpec,
    val repeatMode: RepeatMode = RepeatMode.Restart,
) : AnimationSpec {

    override val durationMillis: Int
        get() = (animation.durationMillis.toLong() * iterations.coerceAtLeast(0))
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

    override fun ease(fraction: Float): Float {
        if (iterations <= 0) return 1f
        val scaled = fraction.coerceIn(0f, 1f) * iterations
        val cycle = scaled.toInt().coerceAtMost(iterations - 1)
        val local = scaled - cycle
        val inner = animation.ease(local)
        return if (repeatMode == RepeatMode.Reverse && cycle % 2 == 1) 1f - inner else inner
    }
}

fun repeatable(
    iterations: Int,
    animation: AnimationSpec,
    repeatMode: RepeatMode = RepeatMode.Restart,
): RepeatableSpec {
    require(iterations > 0) { "iterations must be positive" }
    return RepeatableSpec(iterations, animation, repeatMode)
}

enum class StartOffsetType {
    Delay,
    FastForward,
}

data class StartOffset(
    val offsetMillis: Int = 0,
    val offsetType: StartOffsetType = StartOffsetType.Delay,
)

data class InfiniteRepeatableSpec(
    val animation: AnimationSpec,
    val repeatMode: RepeatMode = RepeatMode.Restart,
    val initialStartOffset: StartOffset = StartOffset(0),
) : AnimationSpec {

    override val durationMillis: Int get() = animation.durationMillis

    override fun ease(fraction: Float): Float = animation.ease(fraction)
}

fun infiniteRepeatable(
    animation: AnimationSpec,
    repeatMode: RepeatMode = RepeatMode.Restart,
    initialStartOffset: StartOffset = StartOffset(0),
): InfiniteRepeatableSpec = InfiniteRepeatableSpec(animation, repeatMode, initialStartOffset)

/** Describes velocity decay for [Animatable.animateDecay]. */
interface DecayAnimationSpec {
    val frictionMultiplier: Float
    val absVelocityThreshold: Float
}

data class ExponentialDecaySpec(
    override val frictionMultiplier: Float = 1f,
    override val absVelocityThreshold: Float = 0.1f,
) : DecayAnimationSpec

fun exponentialDecay(
    frictionMultiplier: Float = 1f,
    absVelocityThreshold: Float = 0.1f,
): DecayAnimationSpec = ExponentialDecaySpec(frictionMultiplier, absVelocityThreshold)
