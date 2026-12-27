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

import kotlin.jvm.JvmName
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    private var state = Lifecycle.State.INITIALIZED
    private val stateFlow = MutableStateFlow(Lifecycle.State.INITIALIZED)

    override var currentState: Lifecycle.State
        get() = synchronized(lock) { state }
        set(value) = setCurrentState(value)

    override val currentStateFlow: StateFlow<Lifecycle.State>
        get() = stateFlow.asStateFlow()

    /** Number of registered observers. */
    val observerCount: Int
        get() = synchronized(lock) { observers.size }

    /** Moves the lifecycle to the target of [event]. [Lifecycle.Event.ON_ANY] is ignored. */
    fun handleLifecycleEvent(event: Lifecycle.Event) {
        val target = event.targetState ?: return
        setCurrentState(target)
    }

    /** Moves the lifecycle to [target] and replays the intermediate events. */
    @JvmName("setLifecycleState")
    fun setCurrentState(target: Lifecycle.State) {
        if (target == Lifecycle.State.INITIALIZED) return
        synchronized(lock) {
            if (state == Lifecycle.State.DESTROYED || state == target) return
            state = target
            stateFlow.value = target
            reconcileObservers()
            if (target == Lifecycle.State.DESTROYED) observers.clear()
        }
    }

    override fun addObserver(observer: LifecycleObserver) {
        if (observer !is LifecycleEventObserver && observer !is DefaultLifecycleObserver) return
        synchronized(lock) {
            if (state == Lifecycle.State.DESTROYED || observer in observers) return
            observers[observer] = ObserverState(
                observer = observer,
                initialState = Lifecycle.State.INITIALIZED,
            )
            reconcileObservers()
        }
    }

    override fun removeObserver(observer: LifecycleObserver) {
        synchronized(lock) { observers.remove(observer) }
    }

    /**
     * Brings every live observer to the registry's latest state. Callbacks may
     * request new lifecycle transitions; each step re-reads [state] so nested
     * requests cannot leave an observer ahead of the registry.
     */
    private fun reconcileObservers() {
        while (true) {
            for (entry in observers.values.toList()) {
                while (observers[entry.observer] === entry &&
                    entry.observerState != Lifecycle.State.DESTROYED
                ) {
                    val target = state
                    if (entry.observerState == target) break
                    if (!entry.step(target)) break
                }
            }
            val settled = observers.values.all {
                it.observerState == Lifecycle.State.DESTROYED || it.observerState == state
            }
            if (settled) return
        }
    }

    private inner class ObserverState(
        val observer: LifecycleObserver,
        initialState: Lifecycle.State,
    ) {

        var observerState: Lifecycle.State = initialState

        fun step(target: Lifecycle.State): Boolean {
            if (observerState == Lifecycle.State.DESTROYED) return false
            if (observerState == target) return false
            if (observerState == Lifecycle.State.INITIALIZED &&
                target == Lifecycle.State.DESTROYED
            ) {
                observerState = Lifecycle.State.DESTROYED
                dispatch(Lifecycle.Event.ON_DESTROY)
                return true
            }
            val event = if (observerState.isAtLeast(target)) {
                downFrom(observerState)
            } else {
                upFrom(observerState)
            }
            val next = event.targetState ?: return false
            observerState = next
            dispatch(event)
            return true
        }

        private fun dispatch(event: Lifecycle.Event) {
            when (observer) {
                is LifecycleEventObserver -> observer.onStateChanged(owner, event)
                is DefaultLifecycleObserver -> when (event) {
                    Lifecycle.Event.ON_CREATE -> observer.onCreate(owner)
                    Lifecycle.Event.ON_START -> observer.onStart(owner)
                    Lifecycle.Event.ON_RESUME -> observer.onResume(owner)
                    Lifecycle.Event.ON_PAUSE -> observer.onPause(owner)
                    Lifecycle.Event.ON_STOP -> observer.onStop(owner)
                    Lifecycle.Event.ON_DESTROY -> observer.onDestroy(owner)
                    Lifecycle.Event.ON_ANY -> Unit
                }
            }
        }
    }

    private fun upFrom(state: Lifecycle.State): Lifecycle.Event = when (state) {
        Lifecycle.State.INITIALIZED -> Lifecycle.Event.ON_CREATE
        Lifecycle.State.CREATED -> Lifecycle.Event.ON_START
        Lifecycle.State.STARTED -> Lifecycle.Event.ON_RESUME
        else -> error("Cannot move up from $state")
    }

    private fun downFrom(state: Lifecycle.State): Lifecycle.Event = when (state) {
        Lifecycle.State.RESUMED -> Lifecycle.Event.ON_PAUSE
        Lifecycle.State.STARTED -> Lifecycle.Event.ON_STOP
        Lifecycle.State.CREATED -> Lifecycle.Event.ON_DESTROY
        else -> error("Cannot move down from $state")
    }

    companion object {
        /** Creates a registry without main-thread checks, matching lifecycle 2.x. */
        fun createUnsafe(owner: LifecycleOwner): LifecycleRegistry = LifecycleRegistry(owner)
    }
}
