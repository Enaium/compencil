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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.CompositingStrategy
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.graphicsLayer

/** Standard Fluent 2 control transition (150ms). */
internal val ControlMotion = tween(150)

/** Overlay, dialog and popover enter transition (200ms). */
internal val FluentEnterMotion: AnimationSpec = tween(200, FastOutSlowInEasing)

/** Overlay and disclosure exit transition (150ms). */
internal val FluentExitMotion: AnimationSpec = tween(150, FastOutSlowInEasing)

/** Accordion and navigation disclosure transition (200ms). */
internal val FluentDisclosureMotion: AnimationSpec = tween(200, FastOutSlowInEasing)

/** Tracks whether an interactive control currently has focus, animated through [ControlMotion]. */
@Composable
internal fun animatedFocus(source: MutableInteractionSource, enabled: Boolean = true): Float =
    animateFloatAsState(if (enabled && source.isFocused.value) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)

/**
 * Fades, scales and optionally slides [content] in when it first enters the
 * composition. Overlay hosts call this on their published content.
 */
@Composable
internal fun FluentAppear(
    modifier: Modifier = Modifier,
    scaleFrom: Float = 0.96f,
    offsetFromY: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val progress = remember { AnimatableFloat(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, FluentEnterMotion)
    }
    val progressState = progress.value
    Box(
        modifier.graphicsLayer {
            val value = progressState.value.coerceIn(0f, 1f)
            alpha = value
            val appearScale = scaleFrom + (1f - scaleFrom) * value
            scaleX = appearScale
            scaleY = appearScale
            translationY = offsetFromY.toPx() * (1f - value)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    ) {
        content()
    }
}

/**
 * Collapsible content whose measured height follows [expanded] over
 * [FluentDisclosureMotion]. Content is composed as soon as [expanded] becomes
 * true and remains composed through the collapse animation.
 */
@Composable
internal fun FluentDisclosure(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { AnimatableFloat(if (expanded) 1f else 0f) }
    val present = remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) {
            present.value = true
            progress.animateTo(1f, FluentDisclosureMotion)
        } else if (present.value) {
            progress.animateTo(0f, FluentExitMotion)
            present.value = false
        }
    }
    if (!present.value && !expanded) return
    val fraction = progress.value.value.coerceIn(0f, 1f)
    Layout(modifier.clipToBounds(), disclosurePolicy(fraction)) {
        content()
    }
}

private fun disclosurePolicy(fraction: Float): MeasurePolicy = MeasurePolicy { scope, children, constraints ->
    val child = children.single().measure(constraints)
    val scaled = (child.height * fraction).roundToIntCompat()
    val height = if (child.height > 0) scaled.coerceIn(1, child.height) else 0
    scope.layout(child.width, height) { originX, originY ->
        child.place(originX, originY)
    }
}

/**
 * Tracks [target] directly while [dragging] is true and animates between
 * external value changes once the gesture ends.
 */
@Composable
internal fun animatedSliderFraction(
    target: Float,
    dragging: Boolean,
    spec: AnimationSpec = ControlMotion,
): State<Float> {
    val animation = remember { AnimatableFloat(target) }
    val liveTarget = rememberUpdatedState(target)
    LaunchedEffect(target, dragging) {
        if (dragging) {
            animation.snapTo(target)
        } else if (animation.value.value != target) {
            animation.animateTo(target, spec)
        }
    }
    return if (dragging) liveTarget else animation.value
}
