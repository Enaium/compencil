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
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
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

fun spring(durationMillis: Int = 400): AnimationSpec = SpringSpec(durationMillis)

data class SpringSpec(
    override val durationMillis: Int = 400,
) : AnimationSpec {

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

internal val AnimationSpec.durationNanos: Long get() = durationMillis * 1_000_000L

/** Samples the interior of a finite animation. The caller applies the exact endpoint on return. */
internal suspend inline fun AnimationSpec.animateFrames(update: (Float) -> Unit) {
    val duration = durationNanos
    if (duration <= 0L) return
    val startTime = withFrameNanos { it }
    while (true) {
        val elapsed = withFrameNanos { it } - startTime
        if (elapsed >= duration) return
        update(ease(elapsed / duration.toFloat()))
    }
}

class AnimatableFloat(initialValue: Float) {

    private val state = mutableStateOf(initialValue)
    private var animationJob: Job? = null

    val value: State<Float> get() = state

    fun snapTo(target: Float) {
        animationJob?.cancel()
        animationJob = null
        state.value = target
    }

    suspend fun animateTo(
        target: Float,
        spec: AnimationSpec = tween(),
    ) {
        animationJob?.cancel()
        val start = state.value
        if (start == target || spec.durationMillis <= 0) {
            state.value = target
            return
        }
        coroutineScope {
            val job = coroutineContext.job
            animationJob = job
            try {
                spec.animateFrames { state.value = start + (target - start) * it }
                state.value = target
            } finally {
                if (animationJob === job) animationJob = null
            }
        }
    }
}

@Composable
fun animateFloatAsState(
    targetValue: Float,
    animationSpec: AnimationSpec = tween(),
): State<Float> = animateValueAsState(targetValue, animationSpec) { start, end, fraction ->
    start + (end - start) * fraction
}

@Composable
fun animateColorAsState(
    targetValue: Color,
    animationSpec: AnimationSpec = tween(),
): State<Color> = animateValueAsState(targetValue, animationSpec, ::lerp)

@Composable
fun animateDpAsState(
    targetValue: Dp,
    animationSpec: AnimationSpec = tween(),
): State<Dp> = animateValueAsState(targetValue, animationSpec) { start, end, fraction ->
    start + (end - start) * fraction
}

/**
 * Animates any immutable value between successive [targetValue]s.
 *
 * The state is initialized to the first target, so the first composition never
 * plays an animation. [interpolate] receives the previous displayed value, the
 * target and the eased fraction in `[0, 1]`.
 */
@Composable
fun <T : Any> animateValueAsState(
    targetValue: T,
    animationSpec: AnimationSpec,
    interpolate: (T, T, Float) -> T,
): State<T> {
    val state = remember { mutableStateOf(targetValue) }
    LaunchedEffect(targetValue, animationSpec) {
        val start = state.value
        if (start != targetValue) {
            animationSpec.animateFrames { state.value = interpolate(start, targetValue, it) }
            state.value = targetValue
        }
    }
    return state
}
