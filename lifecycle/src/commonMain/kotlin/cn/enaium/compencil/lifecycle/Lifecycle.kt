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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow

/** Receives lifecycle state changes. */
fun interface LifecycleEventObserver : LifecycleObserver {
    fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event)
}

/** Marker interface for lifecycle observers. */
interface LifecycleObserver

/**
 * Convenience observer with named callbacks. Implement this interface directly
 * instead of writing a `when` over [Lifecycle.Event].
 */
interface DefaultLifecycleObserver : LifecycleObserver {
    fun onCreate(owner: LifecycleOwner) {}
    fun onStart(owner: LifecycleOwner) {}
    fun onResume(owner: LifecycleOwner) {}
    fun onPause(owner: LifecycleOwner) {}
    fun onStop(owner: LifecycleOwner) {}
    fun onDestroy(owner: LifecycleOwner) {}
}

/** An owner of a [Lifecycle]. */
interface LifecycleOwner {
    val lifecycle: Lifecycle
}

/** Observable lifecycle state. */
abstract class Lifecycle {

    /**
     * Lifecycle states ordered from least to most active.
     *
     * [DESTROYED] is terminal and sorts below [INITIALIZED] so `isAtLeast`
     * works for every observable transition.
     */
    enum class State {
        DESTROYED,
        INITIALIZED,
        CREATED,
        STARTED,
        RESUMED;

        fun isAtLeast(other: State): Boolean = ordinal >= other.ordinal
    }

    /** A lifecycle transition. [ON_ANY] is a notification-only event, not a target state. */
    enum class Event(val targetState: State?) {
        ON_CREATE(State.CREATED),
        ON_START(State.STARTED),
        ON_RESUME(State.RESUMED),
        ON_PAUSE(State.STARTED),
        ON_STOP(State.CREATED),
        ON_DESTROY(State.DESTROYED),
        ON_ANY(null),
    }

    abstract var currentState: State

    /** Emits the current lifecycle state and updates as the lifecycle transitions. */
    abstract val currentStateFlow: StateFlow<State>

    abstract fun addObserver(observer: LifecycleObserver)

    abstract fun removeObserver(observer: LifecycleObserver)
}

/** Compatibility alias for the canonical [Lifecycle.State] enum. */
typealias LifecycleState = Lifecycle.State

/** Compatibility alias for the canonical [Lifecycle.Event] enum. */
typealias LifecycleEvent = Lifecycle.Event

/**
 * Thrown when a coroutine waiting for a lifecycle state is cancelled because
 * the lifecycle reached [Lifecycle.State.DESTROYED].
 */
class LifecycleDestroyedException : CancellationException(null as String?)
