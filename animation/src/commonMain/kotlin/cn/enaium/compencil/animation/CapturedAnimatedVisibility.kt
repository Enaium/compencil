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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.CapturedLayerHolder
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.capturedLayer
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size
import kotlin.math.max

/** A small transition-state holder used by the captured visibility overload. */
class MutableTransitionState<T>(initialState: T) {
    var currentState by mutableStateOf(initialState)
    var targetState by mutableStateOf(initialState)

    val isIdle: Boolean get() = currentState == targetState
}

/**
 * Animates content out from a captured frame. The content is removed from
 * composition as soon as visibility becomes false, so callers can release the
 * data it reads immediately.
 */
private data class CapturedVisibilityVisual(
    val alpha: Float,
    val offsetY: Float,
    val scale: Float,
    val settled: Boolean,
)

@Composable
private fun capturedVisibilityVisual(
    visible: Boolean,
    enter: EnterTransition,
    exit: ExitTransition,
): CapturedVisibilityVisual {
    val density = LocalDensity.current
    val targetAlpha = if (visible) 1f else 0f
    val targetOffsetY = if (visible) 0f else with(density) { exit.targetOffsetY.toPx() }
    val targetScale = if (visible) 1f else exit.targetScale
    val spec = if (visible) enter.animationSpec else exit.animationSpec
    val alpha = animateFloatAsState(targetAlpha, spec).value
    val offsetY = animateFloatAsState(targetOffsetY, spec).value
    val scale = animateFloatAsState(targetScale, spec).value
    return CapturedVisibilityVisual(
        alpha = alpha,
        offsetY = offsetY,
        scale = scale,
        settled = alpha == targetAlpha && offsetY == targetOffsetY && scale == targetScale,
    )
}

@Composable
fun CapturedAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "CapturedAnimatedVisibility",
    content: @Composable () -> Unit,
) {
    val visual = capturedVisibilityVisual(visible, enter, exit)
    CapturedVisibilityContent(visible, visual, modifier, content)
}

@Composable
fun CapturedAnimatedVisibility(
    visibleState: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "CapturedAnimatedVisibility",
    content: @Composable () -> Unit,
) {
    val visible = visibleState.targetState
    val visual = capturedVisibilityVisual(visible, enter, exit)
    SideEffect {
        if (visual.settled && visibleState.currentState != visible) {
            visibleState.currentState = visible
        }
    }
    CapturedVisibilityContent(visible, visual, modifier, content)
}

@Composable
private fun CapturedVisibilityContent(
    visible: Boolean,
    visual: CapturedVisibilityVisual,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val holder = remember { CapturedLayerHolder() }
    val lastWidth = remember { mutableStateOf(0) }
    val lastHeight = remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val keepSize = !visible && (lastWidth.value > 0 || lastHeight.value > 0)
    val sizeModifier = if (keepSize) {
        with(density) {
            Modifier.size(lastWidth.value.toDp(), lastHeight.value.toDp())
        }
    } else Modifier
    Box(
        modifier
            .onPlaced { coordinates ->
                val frame = coordinates.boundsInRoot()
                if (frame.width > 0) lastWidth.value = frame.width.toInt()
                if (frame.height > 0) lastHeight.value = frame.height.toInt()
            }
            .capturedLayer(holder, visible, visual.alpha, visual.offsetY, visual.scale)
            .then(sizeModifier),
    ) {
        if (visible) content()
    }
}
