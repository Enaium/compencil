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

/**
 * State used by [rememberDeferredTransition] to hold a target state while a
 * gesture controls the visual transformation and then hand playback to the
 * normal transition pipeline.
 */
class DeferredTransitionState<S>(initialState: S) {
    var currentState: S by mutableStateOf(initialState)
        private set
    var targetState: S by mutableStateOf(initialState)
        private set

    var isDeferred: Boolean by mutableStateOf(false)
        private set

    fun defer(state: S) {
        targetState = state
        isDeferred = true
    }

    fun animateTo(state: S) {
        targetState = state
        currentState = state
        isDeferred = false
    }

    fun snapTo(state: S) {
        currentState = state
        targetState = state
        isDeferred = false
    }
}

/** A transition handle created by [rememberDeferredTransition]. */
class DeferredTransition<S> internal constructor(val state: DeferredTransitionState<S>) {
    val currentState: S get() = state.currentState
    val targetState: S get() = state.targetState
    val isRunning: Boolean get() = state.isDeferred
    val isDeferred: Boolean get() = state.isDeferred
}

@Composable
fun <S> rememberDeferredTransition(state: DeferredTransitionState<S>): DeferredTransition<S> =
    remember(state) { DeferredTransition(state) }

/** Convenience bridge between a deferred transition and a visibility animation. */
@Composable
fun <T> DeferredTransition<T>.DeferredAnimatedVisibility(
    visible: (T) -> Boolean,
    modifier: cn.enaium.compencil.ui.Modifier = cn.enaium.compencil.ui.Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(visible(if (isDeferred) currentState else targetState), modifier, enter, exit) { content() }
}

/** Bridges a deferred transition to [AnimatedContent] for simple state changes. */
@Composable
fun <S> DeferredTransition<S>.DeferredAnimatedContent(
    modifier: cn.enaium.compencil.ui.Modifier = cn.enaium.compencil.ui.Modifier,
    animationSpec: AnimationSpec = tween(300),
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    AnimatedContent(if (isDeferred) currentState else targetState, modifier, animationSpec, content = content)
}
