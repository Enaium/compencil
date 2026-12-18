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

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.key
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.scale

/** The animation used when a component becomes visible. */
data class EnterTransition(
    val animationSpec: AnimationSpec = tween(300),
    val initialOffsetY: Dp = Dp.Zero,
    val initialScale: Float = 1f,
)

/** The animation used when a component leaves the composition. */
data class ExitTransition(
    val animationSpec: AnimationSpec = tween(200),
    val targetOffsetY: Dp = Dp.Zero,
    val targetScale: Float = 1f,
)

fun fadeIn(animationSpec: AnimationSpec = tween(300)): EnterTransition =
    EnterTransition(animationSpec)

fun fadeOut(animationSpec: AnimationSpec = tween(200)): ExitTransition =
    ExitTransition(animationSpec)

fun slideInVertically(
    initialOffsetY: Dp = 24.dp,
    animationSpec: AnimationSpec = tween(300),
): EnterTransition = EnterTransition(animationSpec, initialOffsetY)

fun slideOutVertically(
    targetOffsetY: Dp = 24.dp,
    animationSpec: AnimationSpec = tween(200),
): ExitTransition = ExitTransition(animationSpec, targetOffsetY)

fun scaleIn(
    initialScale: Float = 0.8f,
    animationSpec: AnimationSpec = tween(300),
): EnterTransition = EnterTransition(animationSpec, initialScale = initialScale)

fun scaleOut(
    targetScale: Float = 0.8f,
    animationSpec: AnimationSpec = tween(200),
): ExitTransition = ExitTransition(animationSpec, targetScale = targetScale)

/**
 * Shows or hides [content] with a fade and an optional vertical slide.
 *
 * The content remains composed during the exit animation and is removed once
 * the animation reaches zero, so layout space is released only at the end.
 */
@Composable
fun AnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    content: @Composable () -> Unit,
) {
    val animation = remember { VisibilityAnimation(visible) }
    LaunchedEffect(visible, enter, exit) {
        animation.animateTo(visible, enter, exit)
    }
    if (animation.present) {
        Box(
            modifier.graphicsLayer {
                alpha = animation.alpha
                val currentScale = animation.scale
                scaleX = currentScale
                scaleY = currentScale
                translationY = with(this) { animation.offsetY.toPx() }
            },
        ) {
            content()
        }
    }
}

private class VisibilityAnimation(initialVisible: Boolean) {

    var present by mutableStateOf(initialVisible)
        private set

    var alpha by mutableStateOf(if (initialVisible) 1f else 0f)
        private set
    var offsetY by mutableStateOf(Dp.Zero)
        private set
    var scale by mutableStateOf(1f)
        private set

    suspend fun animateTo(visible: Boolean, enter: EnterTransition, exit: ExitTransition) {
        if (!present) {
            if (!visible) return
            offsetY = enter.initialOffsetY
            scale = enter.initialScale
            present = true
        }
        val startAlpha = alpha
        val startOffset = offsetY
        val startScale = scale
        val endAlpha = if (visible) 1f else 0f
        val endOffset = if (visible) Dp.Zero else exit.targetOffsetY
        val endScale = if (visible) 1f else exit.targetScale
        if (startAlpha != endAlpha || startOffset != endOffset || startScale != endScale) {
            val spec = if (visible) enter.animationSpec else exit.animationSpec
            spec.animateFrames { fraction ->
                alpha = (startAlpha + (endAlpha - startAlpha) * fraction).coerceIn(0f, 1f)
                offsetY = startOffset + (endOffset - startOffset) * fraction
                scale = startScale + (endScale - startScale) * fraction
            }
        }
        alpha = endAlpha
        offsetY = endOffset
        scale = endScale
        present = visible
    }
}

/**
 * Cross-fades between [content] for successive [targetState] values.
 *
 * Both the outgoing and incoming content are composed while the transition is
 * running, keyed separately so the current subtree keeps its slot identity.
 */
@Composable
fun <T> Crossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    animationSpec: AnimationSpec = tween(300),
    content: @Composable (T) -> Unit,
) {
    val animation = remember { CrossfadeAnimation(targetState) }
    LaunchedEffect(targetState, animationSpec) {
        animation.animateTo(targetState, animationSpec)
    }
    Box(modifier) {
        for (layer in animation.layers) {
            key(layer.state) {
                Box(Modifier.alpha(layer.alpha(animation.progress))) {
                    content(layer.state)
                }
            }
        }
    }
}

private class CrossfadeLayer<T>(val state: T, val from: Float, val to: Float) {
    fun alpha(fraction: Float): Float = (from + (to - from) * fraction).coerceIn(0f, 1f)
}

private class CrossfadeAnimation<T>(initial: T) {
    var layers by mutableStateOf(listOf(CrossfadeLayer(initial, 1f, 1f)))
        private set
    var progress by mutableStateOf(1f)
        private set

    suspend fun animateTo(target: T, spec: AnimationSpec) {
        if (layers.size == 1 && layers[0].state == target && layers[0].from == 1f) return
        if (spec.durationMillis > 0) {
            // Keep paint order and each layer's displayed opacity on reversal or a third target.
            val interrupted = layers
            val displayed = progress
            layers = buildList {
                for (layer in interrupted) {
                    val alpha = layer.alpha(displayed)
                    if (layer.state == target || alpha > 0f) {
                        add(CrossfadeLayer(layer.state, alpha, if (layer.state == target) 1f else 0f))
                    }
                }
                if (none { it.state == target }) add(CrossfadeLayer(target, 0f, 1f))
            }
            if (layers.size > 1 || layers[0].from < 1f) {
                progress = 0f
                spec.animateFrames { progress = it }
            }
        }
        layers = listOf(CrossfadeLayer(target, 1f, 1f))
        progress = 1f
    }
}

/** Animates an integer toward [targetValue]. */
@Composable
fun animateIntAsState(
    targetValue: Int,
    animationSpec: AnimationSpec = tween(),
): State<Int> = animateValueAsState(targetValue, animationSpec, ::interpolateInt)
