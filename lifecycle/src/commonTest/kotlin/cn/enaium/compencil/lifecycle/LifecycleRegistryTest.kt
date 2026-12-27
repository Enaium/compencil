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

import kotlin.test.Test
import kotlin.test.assertEquals

class LifecycleRegistryTest {

    @Test
    fun observerReplaysTransitionsAndReceivesFutureEvents() {
        val owner = TestOwner()
        val events = mutableListOf<LifecycleEvent>()
        val observer = LifecycleEventObserver { _, event -> events.add(event) }
        owner.lifecycle.setCurrentState(LifecycleState.RESUMED)
        owner.lifecycle.addObserver(observer)

        assertEquals(
            listOf(LifecycleEvent.ON_CREATE, LifecycleEvent.ON_START, LifecycleEvent.ON_RESUME),
            events,
        )

        val registry = owner.lifecycle
        registry.handleLifecycleEvent(LifecycleEvent.ON_PAUSE)
        registry.handleLifecycleEvent(LifecycleEvent.ON_STOP)
        registry.handleLifecycleEvent(LifecycleEvent.ON_DESTROY)

        assertEquals(
            listOf(
                LifecycleEvent.ON_CREATE,
                LifecycleEvent.ON_START,
                LifecycleEvent.ON_RESUME,
                LifecycleEvent.ON_PAUSE,
                LifecycleEvent.ON_STOP,
                LifecycleEvent.ON_DESTROY,
            ),
            events,
        )
        assertEquals(LifecycleState.DESTROYED, registry.currentState)
    }

    @Test
    fun removedObserverIsNotNotified() {
        val owner = TestOwner()
        var calls = 0
        val observer = LifecycleEventObserver { _, _ -> calls++ }
        owner.lifecycle.addObserver(observer)
        owner.lifecycle.removeObserver(observer)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_CREATE)
        assertEquals(0, calls)
    }

    @Test
    fun nestedTransitionFromObserverConvergesToLatestState() {
        val owner = TestOwner()
        val events = mutableListOf<LifecycleEvent>()
        val observer = LifecycleEventObserver { _, event ->
            events.add(event)
            if (event == LifecycleEvent.ON_CREATE) {
                owner.lifecycle.setCurrentState(LifecycleState.STARTED)
            }
        }
        owner.lifecycle.addObserver(observer)
        owner.lifecycle.setCurrentState(LifecycleState.RESUMED)
        assertEquals(LifecycleState.STARTED, owner.lifecycle.currentState)
        assertEquals(listOf(LifecycleEvent.ON_CREATE, LifecycleEvent.ON_START), events)
    }

    @Test
    fun observersAddedAfterDestructionAreIgnored() {
        val owner = TestOwner()
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_DESTROY)
        var calls = 0
        val observer = LifecycleEventObserver { _, _ -> calls++ }
        owner.lifecycle.addObserver(observer)

        assertEquals(0, owner.lifecycle.observerCount)
        assertEquals(0, calls)
    }

    @Test
    fun defaultObserverGetsNamedCallbacks() {
        val owner = TestOwner()
        val callbacks = mutableListOf<String>()
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) { callbacks.add("create") }
            override fun onStart(owner: LifecycleOwner) { callbacks.add("start") }
            override fun onResume(owner: LifecycleOwner) { callbacks.add("resume") }
            override fun onPause(owner: LifecycleOwner) { callbacks.add("pause") }
            override fun onStop(owner: LifecycleOwner) { callbacks.add("stop") }
            override fun onDestroy(owner: LifecycleOwner) { callbacks.add("destroy") }
        })
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_CREATE)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_START)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_RESUME)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_PAUSE)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_STOP)
        owner.lifecycle.handleLifecycleEvent(LifecycleEvent.ON_DESTROY)
        assertEquals(listOf("create", "start", "resume", "pause", "stop", "destroy"), callbacks)
    }

    private class TestOwner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }
}
