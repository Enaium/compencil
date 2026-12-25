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

/**
 * A single keyframe at [timeMillis] (milliseconds from the start of the active
 * duration) whose animation value is [value]. [easing] applies to the interval
 * that starts at this keyframe, matching Compose's keyframes semantics.
 */
data class Keyframe<T>(
    val value: T,
    val timeMillis: Int,
    val easing: Easing = LinearEasing,
)

/** DSL receiver for [keyframes]. Keyframe values are target values of type [T]. */
class KeyframesSpecConfig<T> {

    var durationMillis: Int = AnimationConstants.DefaultDurationMillis

    /** Time waited before the keyframe curve starts. */
    var delayMillis: Int = 0

    internal val frames = ArrayList<Keyframe<T>>()

    /** Places the receiver target value at [timeMillis] milliseconds. */
    infix fun T.at(timeMillis: Int): Keyframe<T> {
        val clamped = timeMillis.coerceAtLeast(0)
        val frame = Keyframe(this, clamped)
        frames.removeAll { it.timeMillis == clamped }
        frames.add(frame)
        return frame
    }

    /** Places the receiver target value at [fraction] of [durationMillis]. */
    infix fun T.atFraction(fraction: Float): Keyframe<T> =
        at((fraction.coerceIn(0f, 1f) * durationMillis.coerceAtLeast(0)).roundToInt())

    /** Legacy fractional timestamp placement using the receiver target value. */
    @Deprecated("Use atFraction for a fraction of the duration", ReplaceWith("atFraction(timeFraction)"))
    infix fun T.at(timeFraction: Float): Keyframe<T> = atFraction(timeFraction)

    /**
     * Applies [easing] to the interval that starts at this keyframe. The final
     * keyframe's easing is unused because no interval starts there.
     */
    infix fun Keyframe<T>.using(easing: Easing): Keyframe<T> {
        val updated = copy(easing = easing)
        val index = frames.indexOf(this)
        if (index >= 0) frames[index] = updated else frames.add(updated)
        return updated
    }
}

/**
 * Piecewise animation between target-value keyframes.
 *
 * Keyframes are defined at millisecond timestamps. If no keyframe exists at
 * time `0` or [durationMillis], the animation's initial and target values are
 * used for those endpoints. The easing stored on a keyframe applies to the
 * interval starting at that keyframe. The optional [delayMillis] delays the
 * start of the curve without changing [durationMillis].
 */
class KeyframesSpec<T>(
    override val durationMillis: Int,
    rawKeyframes: List<Keyframe<T>>,
    val delayMillis: Int = 0,
) : AnimationSpec {

    init {
        require(durationMillis >= 0) { "durationMillis must be non-negative" }
        require(delayMillis >= 0) { "delayMillis must be non-negative" }
    }

    /** Explicit keyframes, sorted by time and clamped to the active duration. */
    val keyframes: List<Keyframe<T>> = normalizeKeyframes(durationMillis, rawKeyframes)

    /**
     * Legacy normalized evaluation for Float keyframes. The target values act
     * as normalized progress values between implicit `0f` and `1f` endpoints.
     */
    @Suppress("UNCHECKED_CAST")
    fun fractionAt(timeMillis: Float): Float {
        if (durationMillis <= 0) return 1f
        val floatKeyframes = keyframes as List<Keyframe<Float>>
        val resolved = resolveKeyframeList(floatKeyframes, 0f, 1f, durationMillis)
        return evaluateKeyframes(resolved, durationMillis, timeMillis) { from, to, fraction ->
            from + (to - from) * fraction
        }
    }

    override fun ease(fraction: Float): Float {
        val clamped = fraction.coerceIn(0f, 1f)
        if (keyframes.all { it.value is Float }) {
            return fractionAt(clamped * durationMillis)
        }
        // Non-Float keyframes only define value-domain curves; progress-based
        // consumers such as crossfades keep their linear timing.
        return if (durationMillis <= 0) 1f else clamped
    }

    override fun equals(other: Any?): Boolean =
        other is KeyframesSpec<*> &&
            other.durationMillis == durationMillis &&
            other.delayMillis == delayMillis &&
            other.keyframes == keyframes

    override fun hashCode(): Int =
        31 * (31 * durationMillis + delayMillis) + keyframes.hashCode()

    override fun toString(): String =
        "KeyframesSpec(durationMillis=$durationMillis, delayMillis=$delayMillis, keyframes=$keyframes)"
}

internal fun <T> normalizeKeyframes(durationMillis: Int, input: List<Keyframe<T>>): List<Keyframe<T>> {
    if (durationMillis <= 0) return input.map { it.copy(timeMillis = 0) }
    val byTime = LinkedHashMap<Int, Keyframe<T>>()
    for (frame in input) {
        val time = frame.timeMillis.coerceIn(0, durationMillis)
        byTime[time] = frame.copy(timeMillis = time)
    }
    return byTime.values.sortedBy { it.timeMillis }
}

internal fun <T> resolveKeyframeList(
    keyframes: List<Keyframe<T>>,
    start: T,
    end: T,
    durationMillis: Int,
): List<Keyframe<T>> {
    if (durationMillis <= 0) {
        val explicitAtZero = keyframes.lastOrNull { it.timeMillis <= 0 }
        return listOf(explicitAtZero ?: Keyframe(end, 0))
    }
    val byTime = LinkedHashMap<Int, Keyframe<T>>()
    for (frame in keyframes) {
        val time = frame.timeMillis.coerceIn(0, durationMillis)
        byTime[time] = frame.copy(timeMillis = time)
    }
    if (!byTime.containsKey(0)) byTime[0] = Keyframe(start, 0)
    if (!byTime.containsKey(durationMillis)) byTime[durationMillis] = Keyframe(end, durationMillis)
    return byTime.values.sortedBy { it.timeMillis }
}

internal fun <T> evaluateKeyframes(
    resolved: List<Keyframe<T>>,
    durationMillis: Int,
    timeMillis: Float,
    interpolate: (T, T, Float) -> T,
): T {
    if (resolved.isEmpty()) {
        throw IllegalStateException("Keyframes must contain at least one resolved keyframe")
    }
    if (durationMillis <= 0) return resolved.last().value
    val clamped = timeMillis.coerceIn(0f, durationMillis.toFloat())
    if (clamped <= 0f) return resolved.first().value
    if (clamped >= durationMillis) return resolved.last().value
    for (frame in resolved) {
        if (frame.timeMillis.toFloat() == clamped) return frame.value
    }
    var index = 0
    while (index < resolved.size - 1 && resolved[index + 1].timeMillis.toFloat() <= clamped) index++
    val from = resolved[index]
    val to = resolved[index + 1]
    val span = (to.timeMillis - from.timeMillis).toFloat()
    if (span <= 0f) return to.value
    val local = ((clamped - from.timeMillis) / span).coerceIn(0f, 1f)
    return interpolate(from.value, to.value, from.easing.transform(local))
}

/** Builds a target-value keyframes animation. */
fun <T> keyframes(block: KeyframesSpecConfig<T>.() -> Unit): KeyframesSpec<T> {
    val config = KeyframesSpecConfig<T>().apply(block)
    return KeyframesSpec(config.durationMillis, config.frames.toList(), config.delayMillis)
}

/** Compatibility overload that supplies the duration before the builder runs. */
fun <T> keyframes(durationMillis: Int, block: KeyframesSpecConfig<T>.() -> Unit): KeyframesSpec<T> {
    val config = KeyframesSpecConfig<T>().apply {
        this.durationMillis = durationMillis
        block()
    }
    return KeyframesSpec(config.durationMillis, config.frames.toList(), config.delayMillis)
}

enum class RepeatMode {
    Restart,
    Reverse,
}

data class RepeatableSpec(
    val iterations: Int,
    val animation: AnimationSpec,
    val repeatMode: RepeatMode = RepeatMode.Restart,
    val initialStartOffset: StartOffset = StartOffset(),
) : AnimationSpec {

    override val durationMillis: Int
        get() = RepeatableTimeline.totalDurationMillis(
            iterations = iterations,
            animation = animation,
            initialStartOffset = initialStartOffset,
        )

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
    initialStartOffset: StartOffset = StartOffset(),
): RepeatableSpec {
    require(iterations > 0) { "iterations must be positive" }
    return RepeatableSpec(iterations, animation, repeatMode, initialStartOffset)
}

/** Shared duration math for finite repeatable animations. */
internal object RepeatableTimeline {

    fun totalDurationMillis(
        iterations: Int,
        animation: AnimationSpec,
        initialStartOffset: StartOffset,
    ): Int {
        val repeatMillis = animation.totalDurationMillis().toLong() * iterations.coerceAtLeast(0)
        val offset = initialStartOffset.offsetMillis.coerceAtLeast(0).toLong()
        val total = when (initialStartOffset.offsetType) {
            StartOffsetType.Delay -> repeatMillis + offset
            StartOffsetType.FastForward -> (repeatMillis - offset).coerceAtLeast(0L)
        }
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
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
