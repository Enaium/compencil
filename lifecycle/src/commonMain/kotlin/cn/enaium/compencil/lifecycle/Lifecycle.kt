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

/**
 * Lifecycle states ordered from least to most active.
 *
 * [DESTROYED] is terminal and sorts below [INITIALIZED] so `isAtLeast` works
 * for every observable transition.
 */
enum class LifecycleState {
    DESTROYED,
    INITIALIZED,
    CREATED,
    STARTED,
    RESUMED;

    fun isAtLeast(other: LifecycleState): Boolean = ordinal >= other.ordinal
}

/** A lifecycle transition. [ON_ANY] is a notification-only event, not a target state. */
enum class LifecycleEvent(val targetState: LifecycleState?) {
    ON_CREATE(LifecycleState.CREATED),
    ON_START(LifecycleState.STARTED),
    ON_RESUME(LifecycleState.RESUMED),
    ON_PAUSE(LifecycleState.STARTED),
    ON_STOP(LifecycleState.CREATED),
    ON_DESTROY(LifecycleState.DESTROYED),
    ON_ANY(null),
}

/** Receives lifecycle state changes. */
fun interface LifecycleEventObserver : LifecycleObserver {
    fun onStateChanged(source: LifecycleOwner, event: LifecycleEvent)
}

/** Marker interface for lifecycle observers. */
interface LifecycleObserver

/**
 * Convenience observer with named callbacks. Implement this interface directly
 * instead of writing a `when` over [LifecycleEvent].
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

    abstract val currentState: LifecycleState

    abstract fun addObserver(observer: LifecycleObserver)

    abstract fun removeObserver(observer: LifecycleObserver)
}
