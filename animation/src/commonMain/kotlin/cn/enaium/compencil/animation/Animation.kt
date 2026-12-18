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
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

fun interface Easing {

    fun transform(fraction: Float): Float
}

val LinearEasing: Easing = Easing { it }

val FastOutSlowInEasing: Easing = Easing { fraction ->
    // Invert x(t) of the Material cubic Bezier (0.4, 0), (0.2, 1), then sample y(t).
    val x = fraction.coerceIn(0f, 1f)
    var t = x
    repeat(4) {
        val error = t * (1.2f + t * (-1.8f + 1.6f * t)) - x
        t -= error / (1.2f + t * (-3.6f + 4.8f * t))
    }
    t * t * (3f - 2f * t)
}

val EaseOutEasing: Easing = Easing { fraction ->
    val t = fraction.coerceIn(0f, 1f)
    1f - (1f - t).pow(3)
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

data class TweenSpec(
    override val durationMillis: Int = 300,
    val easing: Easing = FastOutSlowInEasing,
) : AnimationSpec {

    override fun ease(fraction: Float): Float = easing.transform(fraction.coerceIn(0f, 1f))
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
): State<T> {
    // Static targets are the common case. Keep only the displayed value state
    // here and allocate the animation engine and effect only when the target
    // actually differs from what is displayed.
    val state = remember { mutableStateOf(targetValue) }
    if (state.value != targetValue) {
        LaunchedEffect(targetValue, animationSpec) {
            val start = state.value
            if (start != targetValue) {
                val animation = createVectorAnimation(
                    animationSpec,
                    converter.convertToVector(start),
                    converter.convertToVector(targetValue),
                    null,
                    DefaultVisibilityThreshold,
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
                        state.value = converter.convertFromVector(typedOutput)
                    }
                }
                state.value = if (animation.finalValueIsEnd) {
                    targetValue
                } else {
                    animation.finalValue(output)
                    converter.convertFromVector(typedOutput)
                }
            }
        }
    }
    return state
}

@Composable
fun animateFloatAsState(
    targetValue: Float,
    animationSpec: AnimationSpec = tween(),
): State<Float> = animateConvertedValueAsState(targetValue, FloatConverter, animationSpec)

@Composable
fun animateColorAsState(
    targetValue: Color,
    animationSpec: AnimationSpec = tween(),
): State<Color> = animateConvertedValueAsState(targetValue, ColorConverter, animationSpec)

@Composable
fun animateDpAsState(
    targetValue: Dp,
    animationSpec: AnimationSpec = tween(),
): State<Dp> = animateConvertedValueAsState(targetValue, DpConverter, animationSpec)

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
): State<T> {
    val state = remember { mutableStateOf(targetValue) }
    if (state.value != targetValue) {
        LaunchedEffect(targetValue, animationSpec) {
            val start = state.value
            if (start != targetValue) {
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
                state.value = if (animation.finalValueIsEnd) {
                    targetValue
                } else {
                    animation.finalValue(out)
                    interpolate(start, targetValue, out.value)
                }
            }
        }
    }
    return state
}
