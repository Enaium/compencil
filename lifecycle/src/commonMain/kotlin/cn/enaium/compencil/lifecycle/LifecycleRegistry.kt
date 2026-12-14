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

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Thread-safe lifecycle state holder.
 *
 * Observers are notified synchronously and may add or remove observers from a
 * callback. The registry replays all transitions needed to bring a newly added
 * observer up to [currentState].
 */
class LifecycleRegistry(private val owner: LifecycleOwner) : Lifecycle() {

    private val lock = SynchronizedObject()
    private val observers = LinkedHashMap<LifecycleObserver, ObserverState>()
    private var state = LifecycleState.INITIALIZED

    override val currentState: LifecycleState
        get() = synchronized(lock) { state }

    /** Moves the lifecycle to the target of [event]. [LifecycleEvent.ON_ANY] is ignored. */
    fun handleLifecycleEvent(event: LifecycleEvent) {
        val target = event.targetState ?: return
        setCurrentState(target)
    }

    /** Moves the lifecycle to [target] and replays the intermediate events. */
    fun setCurrentState(target: LifecycleState) {
        if (target == LifecycleState.INITIALIZED) return
        synchronized(lock) {
            if (state == LifecycleState.DESTROYED || state == target) return
            state = target
            // Copy the keys so a callback can remove or add observers without
            // invalidating iteration.
            val snapshot = observers.keys.toList()
            for (observer in snapshot) {
                val entry = observers[observer] ?: continue
                entry.sync(target)
            }
        }
    }

    override fun addObserver(observer: LifecycleObserver) {
        if (observer !is LifecycleEventObserver && observer !is DefaultLifecycleObserver) return
        synchronized(lock) {
            if (observer in observers) return
            val entry = ObserverState(observer)
            observers[observer] = entry
            entry.sync(state, added = true)
        }
    }

    override fun removeObserver(observer: LifecycleObserver) {
        synchronized(lock) { observers.remove(observer) }
    }

    private inner class ObserverState(private val observer: LifecycleObserver) {

        private var observerState = LifecycleState.INITIALIZED

        fun sync(target: LifecycleState, added: Boolean = false) {
            if (observerState == LifecycleState.DESTROYED) return
            if (target == LifecycleState.DESTROYED) {
                if (observerState != LifecycleState.DESTROYED) {
                    observerState = LifecycleState.DESTROYED
                    dispatch(LifecycleEvent.ON_DESTROY)
                }
                return
            }
            if (added && target == LifecycleState.INITIALIZED) return
            while (observerState != target) {
                val event = if (observerState.isAtLeast(target)) {
                    downFrom(observerState)
                } else {
                    upFrom(observerState)
                }
                val next = event.targetState ?: return
                observerState = next
                dispatch(event)
            }
        }

        private fun dispatch(event: LifecycleEvent) {
            when (observer) {
                is LifecycleEventObserver -> observer.onStateChanged(owner, event)
                is DefaultLifecycleObserver -> when (event) {
                    LifecycleEvent.ON_CREATE -> observer.onCreate(owner)
                    LifecycleEvent.ON_START -> observer.onStart(owner)
                    LifecycleEvent.ON_RESUME -> observer.onResume(owner)
                    LifecycleEvent.ON_PAUSE -> observer.onPause(owner)
                    LifecycleEvent.ON_STOP -> observer.onStop(owner)
                    LifecycleEvent.ON_DESTROY -> observer.onDestroy(owner)
                    LifecycleEvent.ON_ANY -> Unit
                }
            }
        }
    }

    private fun upFrom(state: LifecycleState): LifecycleEvent = when (state) {
        LifecycleState.INITIALIZED -> LifecycleEvent.ON_CREATE
        LifecycleState.CREATED -> LifecycleEvent.ON_START
        LifecycleState.STARTED -> LifecycleEvent.ON_RESUME
        else -> error("Cannot move up from $state")
    }

    private fun downFrom(state: LifecycleState): LifecycleEvent = when (state) {
        LifecycleState.RESUMED -> LifecycleEvent.ON_PAUSE
        LifecycleState.STARTED -> LifecycleEvent.ON_STOP
        LifecycleState.CREATED -> LifecycleEvent.ON_DESTROY
        else -> error("Cannot move down from $state")
    }
}
