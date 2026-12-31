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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

fun interface Easing {

    fun transform(fraction: Float): Float
}

val LinearEasing: Easing = Easing { it }

/** Cubic Bezier easing defined by two control points between (0, 0) and (1, 1). */
class CubicBezierEasing(
    private val a: Float,
    private val b: Float,
    private val c: Float,
    private val d: Float,
) : Easing {

    override fun transform(fraction: Float): Float {
        val x = fraction.coerceIn(0f, 1f)
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        var t = x
        var solved = false
        repeat(8) {
            val estimate = bezier(t, a, c)
            val error = estimate - x
            if (abs(error) < 1e-5f) {
                solved = true
                return@repeat
            }
            val derivative = bezierDerivative(t, a, c)
            if (abs(derivative) < 1e-6f) return@repeat
            t = (t - error / derivative).coerceIn(0f, 1f)
        }
        if (!solved && abs(bezier(t, a, c) - x) > 1e-3f) {
            var low = 0f
            var high = 1f
            repeat(24) {
                val middle = (low + high) * 0.5f
                if (bezier(middle, a, c) < x) low = middle else high = middle
            }
            t = (low + high) * 0.5f
        }
        return bezier(t, b, d)
    }

    override fun equals(other: Any?): Boolean =
        other is CubicBezierEasing && other.a == a && other.b == b && other.c == c && other.d == d

    override fun hashCode(): Int = (((a.hashCode() * 31 + b.hashCode()) * 31 + c.hashCode()) * 31 + d.hashCode())

    override fun toString(): String = "CubicBezierEasing($a, $b, $c, $d)"
}

private fun bezier(t: Float, p1: Float, p2: Float): Float {
    val inverse = 1f - t
    return 3f * inverse * inverse * t * p1 + 3f * inverse * t * t * p2 + t * t * t
}

private fun bezierDerivative(t: Float, p1: Float, p2: Float): Float =
    3f * (1f - t) * (1f - t) * p1 + 6f * (1f - t) * t * (p2 - p1) + 3f * t * t * (1f - p2)

val FastOutSlowInEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

val LinearOutSlowInEasing: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

val FastOutLinearInEasing: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

val EaseOutEasing: Easing = Easing { fraction ->
    val t = fraction.coerceIn(0f, 1f)
    1f - (1f - t).pow(3)
}

/** Shared animation constants matching Compose's animation-core defaults. */
object AnimationConstants {
    const val DefaultDurationMillis: Int = 300
    const val DefaultDelayMillis: Int = 0
    const val UnspecifiedTime: Long = Long.MIN_VALUE
    const val DefaultDisplacement: Float = 0f
    const val DefaultTension: Float = 0f
}

/**
 * Base type of animation specifications.
 *
 * [durationMillis] and [ease] describe fixed-length curves and remain the
 * compatibility contract for custom specs; new specs may also be evaluated by
 * the built-in vector engine with physics or keyframes.
 */
interface AnimationSpec {

    val durationMillis: Int

    fun ease(fraction: Float): Float
}

fun tween(
    durationMillis: Int = 300,
    easing: Easing = FastOutSlowInEasing,
): AnimationSpec = TweenSpec(durationMillis, easing)

fun tween(
    durationMillis: Int = 300,
    delayMillis: Int,
    easing: Easing = FastOutSlowInEasing,
): AnimationSpec = TweenSpec(durationMillis, easing, delayMillis)

data class TweenSpec(
    override val durationMillis: Int = 300,
    val easing: Easing = FastOutSlowInEasing,
    val delayMillis: Int = 0,
) : AnimationSpec {

    /** Compose-compatible positional constructor order: duration, delay, easing. */
    constructor(durationMillis: Int, delayMillis: Int, easing: Easing = FastOutSlowInEasing) :
        this(durationMillis, easing, delayMillis)

    init {
        require(durationMillis >= 0) { "durationMillis must be non-negative" }
        require(delayMillis >= 0) { "delayMillis must be non-negative" }
    }

    override fun ease(fraction: Float): Float = easing.transform(fraction.coerceIn(0f, 1f))
}

internal fun AnimationSpec.totalDurationMillis(): Int = when (this) {
    is TweenSpec -> saturatedDurationAdd(durationMillis, delayMillis)
    is KeyframesSpec<*> -> saturatedDurationAdd(durationMillis, delayMillis)
    else -> durationMillis
}

private fun saturatedDurationAdd(a: Int, b: Int): Int {
    val sum = a.toLong() + b.toLong()
    return sum.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
}

/** Evaluates target-value [KeyframesSpec] at an elapsed time relative to its start. */
internal fun <T> KeyframesSpec<T>.valueAtElapsed(
    elapsedNanos: Long,
    start: T,
    end: T,
    interpolate: (T, T, Float) -> T,
): T = valueAtElapsed(
    elapsedNanos = elapsedNanos,
    start = start,
    end = end,
    interpolate = interpolate,
    resolved = resolveKeyframeList(keyframes, start, end, durationMillis),
)

internal fun <T> KeyframesSpec<T>.valueAtElapsed(
    elapsedNanos: Long,
    start: T,
    end: T,
    interpolate: (T, T, Float) -> T,
    resolved: List<Keyframe<T>>,
): T {
    val delayNanos = delayMillis.toLong() * 1_000_000L
    if (elapsedNanos < delayNanos) return start
    val activeMillis = ((elapsedNanos - delayNanos) / 1_000_000.0).toFloat()
    return evaluateKeyframes(resolved, durationMillis, activeMillis, interpolate)
}

/**
 * A physical damped spring.
 *
 * [dampingRatio] 1 is critically damped, below 1 overshoots and above 1 is
 * overdamped. [stiffness] controls the oscillation frequency. The optional
 * [visibilityThreshold] is the settling distance in vector/value units and
 * defaults to 0.01.
 */
data class SpringSpec(
    val dampingRatio: Float = Spring.DampingRatioNoBouncy,
    val stiffness: Float = Spring.StiffnessMedium,
    val visibilityThreshold: Float? = null,
) : AnimationSpec {

    init {
        require(dampingRatio >= 0f) { "dampingRatio must be non-negative" }
        require(stiffness > 0f) { "stiffness must be positive" }
    }

    override val durationMillis: Int
        get() = estimateSpringDurationMillis(dampingRatio, stiffness, visibilityThreshold ?: DefaultVisibilityThreshold)

    override fun ease(fraction: Float): Float {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped <= 0f) return 0f
        if (clamped >= 1f) return 1f
        val durationSeconds = durationMillis / 1000.0
        if (durationSeconds <= 0.0) return 1f
        val end = springUnitPosition(dampingRatio.toDouble(), stiffness.toDouble(), durationSeconds)
        val value = springUnitPosition(dampingRatio.toDouble(), stiffness.toDouble(), clamped * durationSeconds)
        if (end.isNaN() || end < 0.5) return clamped
        val normalized = value / end
        return if (normalized.isNaN()) clamped else normalized.toFloat()
    }
}

/** Legacy fixed-duration spring approximation retained for [spring] callers with a millisecond duration. */
internal data class LegacySpringSpec(override val durationMillis: Int) : AnimationSpec {

    // A damped oscillator starting at rest. One full period ends at rest again.
    override fun ease(fraction: Float): Float {
        if (fraction <= 0f) return 0f
        if (fraction >= 1f) return 1f
        val t = fraction.toDouble()
        val phase = 2.0 * PI * t
        val displacement = exp(-6.0 * t) * (cos(phase) + (3.0 / PI) * sin(phase))
        return ((1.0 - displacement) / springTravel).toFloat()
    }
}

private val springTravel = 1.0 - exp(-6.0)

/** Creates a physical spring animation. */
fun spring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
    visibilityThreshold: Float? = null,
): AnimationSpec = SpringSpec(dampingRatio, stiffness, visibilityThreshold)

/** Creates the legacy duration-based spring used by existing callers. */
fun spring(durationMillis: Int): AnimationSpec {
    require(durationMillis >= 0) { "durationMillis must be non-negative" }
    return LegacySpringSpec(durationMillis)
}

/** Samples the interior of a finite animation. The caller applies the exact endpoint on return. */
internal suspend inline fun AnimationSpec.animateFrames(update: (Float) -> Unit) {
    val animation = createVectorAnimation(
        this,
        AnimationVector1D(0f),
        AnimationVector1D(1f),
        AnimationVector1D(0f),
        DefaultVisibilityThreshold,
    )
    if (animation.durationNanos <= 0L) return
    val startTime = withFrameNanos { it }
    val out = AnimationVector1D()
    while (true) {
        val elapsed = withFrameNanos { it } - startTime
        if (animation.isFinished(elapsed)) return
        animation.valueAt(elapsed.coerceAtLeast(0L), out)
        update(out.value)
    }
}

/**
 * Legacy float animatable.
 *
 * Prefer the generic [Animatable] for new code. This class delegates to
 * `Animatable<Float, AnimationVector1D>` and keeps its original `value` state
 * and cancellation semantics.
 */
class AnimatableFloat(initialValue: Float) {

    private val delegate = Animatable(initialValue, FloatConverter)

    val value: State<Float> get() = delegate.asState()

    fun snapTo(target: Float) = delegate.snapTo(target)

    suspend fun animateTo(
        target: Float,
        spec: AnimationSpec = tween(),
    ) {
        delegate.animateTo(target, spec)
    }
}

@Composable
private fun <T, V : AnimationVector> animateConvertedValueAsState(
    targetValue: T,
    converter: TwoWayConverter<T, V>,
    animationSpec: AnimationSpec,
    visibilityThreshold: T? = null,
    label: String = "ValueAnimation",
    finishedListener: ((T) -> Unit)? = null,
): State<T> {
    // Keep the displayed value in a plain holder read by composition only to
    // skip static targets. Animation frames update the snapshot state without
    // reading it here, so layout and draw consumers redraw without recomposing.
    val state = remember { mutableStateOf(targetValue) }
    val displayed = remember { DisplayedValue(targetValue) }
    if (displayed.value != targetValue) {
        val latestFinished = rememberUpdatedState(finishedListener)
        LaunchedEffect(targetValue, animationSpec, visibilityThreshold) {
            val start = displayed.value
            if (start != targetValue) {
                val threshold = visibilityThreshold
                    ?.let { converter.convertToVector(it).maxAbs() }
                    ?: DefaultVisibilityThreshold
                val animation = createVectorAnimation(
                    animationSpec,
                    converter.convertToVector(start),
                    converter.convertToVector(targetValue),
                    null,
                    threshold,
                    keyframeConverter = { value -> converter.convertToVector(value as T) },
                )
                val output = converter.convertToVector(start).copyToMutable()
                @Suppress("UNCHECKED_CAST")
                val typedOutput = output as V
                if (animation.durationNanos > 0L) {
                    val startTime = withFrameNanos { it }
                    while (true) {
                        val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
                        if (animation.isFinished(elapsed)) break
                        animation.valueAt(elapsed, output)
                        val next = converter.convertFromVector(typedOutput)
                        displayed.value = next
                        state.value = next
                    }
                }
                val finalValue = if (animation.finalValueIsEnd) {
                    targetValue
                } else {
                    animation.finalValue(output)
                    converter.convertFromVector(typedOutput)
                }
                displayed.value = finalValue
                state.value = finalValue
                latestFinished.value?.invoke(finalValue)
            }
        }
    }
    return state
}

private class DisplayedValue<T>(var value: T)

@Composable
fun animateFloatAsState(
    targetValue: Float,
    animationSpec: AnimationSpec = tween(),
    label: String = "FloatAnimation",
    finishedListener: ((Float) -> Unit)? = null,
): State<Float> = animateConvertedValueAsState(targetValue, FloatConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateColorAsState(
    targetValue: Color,
    animationSpec: AnimationSpec = tween(),
    label: String = "ColorAnimation",
    finishedListener: ((Color) -> Unit)? = null,
): State<Color> = animateConvertedValueAsState(targetValue, ColorConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateDpAsState(
    targetValue: Dp,
    animationSpec: AnimationSpec = tween(),
    label: String = "DpAnimation",
    finishedListener: ((Dp) -> Unit)? = null,
): State<Dp> = animateConvertedValueAsState(targetValue, DpConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateIntAsState(
    targetValue: Int,
    animationSpec: AnimationSpec = tween(),
    label: String = "IntAnimation",
    finishedListener: ((Int) -> Unit)? = null,
): State<Int> = animateConvertedValueAsState(targetValue, IntConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateOffsetAsState(
    targetValue: Offset,
    animationSpec: AnimationSpec = tween(),
    label: String = "OffsetAnimation",
    finishedListener: ((Offset) -> Unit)? = null,
): State<Offset> = animateConvertedValueAsState(targetValue, OffsetConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateSizeAsState(
    targetValue: Size,
    animationSpec: AnimationSpec = tween(),
    label: String = "SizeAnimation",
    finishedListener: ((Size) -> Unit)? = null,
): State<Size> = animateConvertedValueAsState(targetValue, SizeConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateRectAsState(
    targetValue: Rect,
    animationSpec: AnimationSpec = tween(),
    label: String = "RectAnimation",
    finishedListener: ((Rect) -> Unit)? = null,
): State<Rect> = animateConvertedValueAsState(targetValue, RectConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateIntOffsetAsState(
    targetValue: IntOffset,
    animationSpec: AnimationSpec = tween(),
    label: String = "IntOffsetAnimation",
    finishedListener: ((IntOffset) -> Unit)? = null,
): State<IntOffset> = animateConvertedValueAsState(targetValue, IntOffsetConverter, animationSpec, label = label, finishedListener = finishedListener)

@Composable
fun animateIntSizeAsState(
    targetValue: IntSize,
    animationSpec: AnimationSpec = tween(),
    label: String = "IntSizeAnimation",
    finishedListener: ((IntSize) -> Unit)? = null,
): State<IntSize> = animateConvertedValueAsState(targetValue, IntSizeConverter, animationSpec, label = label, finishedListener = finishedListener)

/**
 * Animates any value through a [TwoWayConverter].
 *
 * [visibilityThreshold] is converted to a vector threshold and controls spring
 * settlement. The callback runs once the animation reaches its final value.
 */
@Composable
fun <T, V : AnimationVector> animateValueAsState(
    targetValue: T,
    typeConverter: TwoWayConverter<T, V>,
    animationSpec: AnimationSpec = tween(),
    visibilityThreshold: T? = null,
    label: String = "ValueAnimation",
    finishedListener: ((T) -> Unit)? = null,
): State<T> = animateConvertedValueAsState(
    targetValue,
    typeConverter,
    animationSpec,
    visibilityThreshold,
    label,
    finishedListener,
)

@Suppress("UNCHECKED_CAST")
private suspend fun <T> animateTargetKeyframes(
    spec: KeyframesSpec<*>,
    start: T,
    end: T,
    interpolate: (T, T, Float) -> T,
    onValue: (T) -> Unit,
): T {
    val typedSpec = spec as KeyframesSpec<T>
    val resolved = resolveKeyframeList(typedSpec.keyframes, start, end, typedSpec.durationMillis)
    val delayNanos = typedSpec.delayMillis.toLong() * 1_000_000L
    val activeNanos = typedSpec.durationMillis.toLong() * 1_000_000L
    val totalNanos = delayNanos + activeNanos
    if (totalNanos <= 0L) {
        val finalValue = evaluateKeyframes(
            resolved,
            typedSpec.durationMillis,
            typedSpec.durationMillis.toFloat(),
            interpolate,
        )
        onValue(finalValue)
        return finalValue
    }
    val startTime = withFrameNanos { it }
    while (true) {
        val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
        if (elapsed >= totalNanos) break
        val value = if (elapsed < delayNanos) {
            start
        } else {
            val activeMillis = ((elapsed - delayNanos) / 1_000_000.0).toFloat()
            evaluateKeyframes(resolved, typedSpec.durationMillis, activeMillis, interpolate)
        }
        onValue(value)
    }
    val finalValue = evaluateKeyframes(
        resolved,
        typedSpec.durationMillis,
        typedSpec.durationMillis.toFloat(),
        interpolate,
    )
    onValue(finalValue)
    return finalValue
}

/**
 * Animates any immutable value between successive [targetValue]s.
 *
 * The state is initialized to the first target, so the first composition never
 * plays an animation. [interpolate] receives the previous displayed value, the
 * target and the eased fraction (which may overshoot for springs).
 */
@Composable
fun <T : Any> animateValueAsState(
    targetValue: T,
    animationSpec: AnimationSpec,
    interpolate: (T, T, Float) -> T,
    label: String = "ValueAnimation",
    finishedListener: ((T) -> Unit)? = null,
): State<T> {
    val state = remember { mutableStateOf(targetValue) }
    val latestFinished = rememberUpdatedState(finishedListener)
    if (state.value != targetValue) {
        LaunchedEffect(targetValue, animationSpec) {
            val start = state.value
            if (start != targetValue) {
                val keyframeSpec = animationSpec as? KeyframesSpec<*>
                if (keyframeSpec != null) {
                    val finalValue = animateTargetKeyframes(
                        spec = keyframeSpec,
                        start = start,
                        end = targetValue,
                        interpolate = interpolate,
                    ) { state.value = it }
                    latestFinished.value?.invoke(finalValue)
                } else {
                    val animation = createVectorAnimation(
                        animationSpec,
                        AnimationVector1D(0f),
                        AnimationVector1D(1f),
                        null,
                        DefaultVisibilityThreshold,
                    )
                    val out = AnimationVector1D()
                    if (animation.durationNanos > 0L) {
                        val startTime = withFrameNanos { it }
                        while (true) {
                            val elapsed = withFrameNanos { it } - startTime
                            if (animation.isFinished(elapsed)) break
                            animation.valueAt(elapsed.coerceAtLeast(0L), out)
                            state.value = interpolate(start, targetValue, out.value)
                        }
                    }
                    val finalValue = if (animation.finalValueIsEnd) {
                        targetValue
                    } else {
                        animation.finalValue(out)
                        interpolate(start, targetValue, out.value)
                    }
                    state.value = finalValue
                    latestFinished.value?.invoke(finalValue)
                }
            }
        }
    }
    return state
}
