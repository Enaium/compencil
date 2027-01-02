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

package cn.enaium.compencil.material3

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos

/** Runs a one-shot frame-clock animation and reports each displayed value. */
internal suspend fun animateMaterialFloat(
    from: Float,
    to: Float,
    spec: AnimationSpec = ControlMotion,
    onFrame: (Float) -> Unit,
) {
    if (from == to || spec.durationMillis <= 0) {
        onFrame(to)
        return
    }
    val duration = spec.durationMillis * 1_000_000L
    val start = withFrameNanos { it }
    while (true) {
        val elapsed = withFrameNanos { it } - start
        if (elapsed >= duration) {
            onFrame(to)
            return
        }
        val fraction = elapsed.toFloat() / duration.toFloat()
        onFrame(from + (to - from) * spec.ease(fraction))
    }
}

/**
 * Tracks [target] directly while [dragging] is true and animates between
 * external value changes once the gesture ends.
 */
@Composable
internal fun animatedSliderFractionState(
    target: Float,
    dragging: Boolean,
    spec: AnimationSpec = ControlMotion,
): State<Float> {
    val animation = remember { AnimatableFloat(target) }
    val dragged = remember { mutableStateOf(target) }
    if (dragging) dragged.value = target
    LaunchedEffect(target, dragging) {
        if (dragging) {
            animation.snapTo(target)
        } else if (animation.value.value != target) {
            animation.animateTo(target, spec)
        }
    }
    return if (dragging) dragged else animation.value
}

@Composable
internal fun animatedSliderFraction(
    target: Float,
    dragging: Boolean,
    spec: AnimationSpec = ControlMotion,
): Float = animatedSliderFractionState(target, dragging, spec).value

/** Returns the shortest signed angular delta from [from] to [to] in degrees. */
internal fun shortestAngleDelta(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}

/** Animates an angle along the shortest arc so clock hands never spin the long way. */
@Composable
internal fun animatedAngle(target: Float, spec: AnimationSpec = ControlMotion): Float {
    val animation = remember { AnimatableFloat(target) }
    LaunchedEffect(target) {
        val next = animation.value.value + shortestAngleDelta(animation.value.value, target)
        if (animation.value.value != next) animation.animateTo(next, spec)
    }
    return animation.value.value
}
