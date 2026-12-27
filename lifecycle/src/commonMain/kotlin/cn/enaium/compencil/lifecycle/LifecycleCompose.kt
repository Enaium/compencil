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

package cn.enaium.compencil.lifecycle

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.collectAsState
import cn.enaium.compencil.runtime.remember

/** Collects this lifecycle's current state into a Compose [State]. */
@Composable
fun Lifecycle.currentStateAsState(): State<Lifecycle.State> =
    currentStateFlow.collectAsState()

/**
 * Wraps [block] so it only runs while [lifecycleOwner] is at least
 * [Lifecycle.State.STARTED].
 */
@Composable
fun dropUnlessStarted(
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    block: () -> Unit,
): () -> Unit = dropUnlessStateIsAtLeast(Lifecycle.State.STARTED, lifecycleOwner, block)

/**
 * Wraps [block] so it only runs while [lifecycleOwner] is at least
 * [Lifecycle.State.RESUMED].
 */
@Composable
fun dropUnlessResumed(
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    block: () -> Unit,
): () -> Unit = dropUnlessStateIsAtLeast(Lifecycle.State.RESUMED, lifecycleOwner, block)

@Composable
private fun dropUnlessStateIsAtLeast(
    state: Lifecycle.State,
    lifecycleOwner: LifecycleOwner,
    block: () -> Unit,
): () -> Unit {
    require(state != Lifecycle.State.DESTROYED) {
        "Target state is not allowed to be `Lifecycle.State.DESTROYED` because Compose disposes " +
            "of the composition before `Lifecycle.Event.ON_DESTROY` observers are invoked."
    }
    return {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(state)) {
            block()
        }
    }
}

/**
 * Remembers a child [LifecycleOwner] capped by both the parent lifecycle and
 * [maxLifecycle]. Passing an explicit null [parent] creates a root owner that
 * starts in [Lifecycle.State.RESUMED] until it leaves composition.
 */
@Composable
fun rememberLifecycleOwner(
    maxLifecycle: Lifecycle.State = Lifecycle.State.RESUMED,
    parent: LifecycleOwner? = LocalLifecycleOwner.current,
): LifecycleOwner {
    val localLifecycleOwner = remember(parent) { ComposeLifecycleOwner(maxLifecycle) }
    SideEffect {
        localLifecycleOwner.maxLifecycleState = maxLifecycle
    }

    DisposableEffect(localLifecycleOwner, parent) {
        val observer = LifecycleEventObserver { _, event ->
            localLifecycleOwner.handleLifecycleEvent(event)
        }
        parent?.lifecycle?.addObserver(observer)
        if (parent == null) {
            localLifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        } else if (parent.lifecycle.currentState == Lifecycle.State.DESTROYED) {
            localLifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        onDispose {
            parent?.lifecycle?.removeObserver(observer)
            localLifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
    return localLifecycleOwner
}

private class ComposeLifecycleOwner(maxLifecycle: Lifecycle.State) : LifecycleOwner {

    private val registry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle get() = registry

    private var parentLifecycleState: Lifecycle.State = Lifecycle.State.INITIALIZED

    var maxLifecycleState: Lifecycle.State = maxLifecycle
        set(value) {
            field = value
            updateLifecycleState()
        }

    fun handleLifecycleEvent(event: Lifecycle.Event) {
        val target = event.targetState ?: return
        parentLifecycleState = target
        updateLifecycleState()
    }

    private fun updateLifecycleState() {
        val target = if (parentLifecycleState.ordinal < maxLifecycleState.ordinal) {
            parentLifecycleState
        } else {
            maxLifecycleState
        }
        registry.currentState = target
    }
}
