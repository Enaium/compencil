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
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.CapturedLayerHolder
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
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
@Composable
fun CapturedAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "CapturedAnimatedVisibility",
    content: @Composable () -> Unit,
) {
    val holder = remember { CapturedLayerHolder() }
    val lastWidth = remember { mutableStateOf(0) }
    val lastHeight = remember { mutableStateOf(0) }
    val alpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) enter.animationSpec else exit.animationSpec,
    ).value
    val density = LocalDensity.current
    val offsetY = animateFloatAsState(
        targetValue = if (visible) 0f else with(density) { exit.targetOffsetY.toPx() },
        animationSpec = if (visible) enter.animationSpec else exit.animationSpec,
    ).value
    val scale = animateFloatAsState(
        targetValue = if (visible) 1f else exit.targetScale,
        animationSpec = if (visible) enter.animationSpec else exit.animationSpec,
    ).value
    val keepSize = !visible && (lastWidth.value > 0 || lastHeight.value > 0)
    val sizeModifier = if (keepSize) {
        with(density) {
            Modifier.size(lastWidth.value.toDp(), lastHeight.value.toDp())
        }
    } else Modifier
    Box(
        modifier
            .onPlaced { frame ->
                if (frame.width > 0) lastWidth.value = frame.width.toInt()
                if (frame.height > 0) lastHeight.value = frame.height.toInt()
            }
            .capturedLayer(holder, visible, alpha, offsetY, scale)
            .then(sizeModifier),
    ) {
        if (visible) content()
    }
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
    visibleState.currentState = visibleState.targetState
    CapturedAnimatedVisibility(visibleState.targetState, modifier, enter, exit, label, content)
}
