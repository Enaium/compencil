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

import cn.enaium.compencil.runtime.Composition
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableIntStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LifecycleFlowTest {

    @Test
    fun repeatOnLifecycleRestartsBlockOnReentry() = runTest {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        var starts = 0
        var stops = 0
        val job = launch {
            owner.repeatOnLifecycle(LifecycleState.STARTED) {
                starts++
                try {
                    awaitCancellation()
                } finally {
                    stops++
                }
            }
        }
        runCurrent()
        assertEquals(0, starts)

        owner.setCurrentState(LifecycleState.STARTED)
        runCurrent()
        assertEquals(1, starts)
        assertEquals(0, stops)

        owner.setCurrentState(LifecycleState.CREATED)
        runCurrent()
        assertEquals(1, starts)
        assertEquals(1, stops)

        owner.setCurrentState(LifecycleState.STARTED)
        runCurrent()
        assertEquals(2, starts)

        job.cancel()
        runCurrent()
        assertEquals(2, stops)
    }

    @Test
    fun lifecycleEventEffectListensAndRemovesObserver() {
        val owner = MutableLifecycleOwner(LifecycleState.INITIALIZED)
        val events = mutableListOf<LifecycleEvent>()
        val composition = Composition()
        try {
            composition.setContent {
                LifecycleEventEffect(LifecycleEvent.ON_START, lifecycleOwner = owner) {
                    events.add(it)
                }
            }
            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(listOf(LifecycleEvent.ON_START), events)
            owner.setCurrentState(LifecycleState.RESUMED)
            assertEquals(listOf(LifecycleEvent.ON_START), events)

            composition.close()
            owner.setCurrentState(LifecycleState.CREATED)
            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(listOf(LifecycleEvent.ON_START), events)
        } finally {
            composition.close()
        }
    }

    @Test
    fun lifecycleStartEffectRunsOnStartAndDisposesOnStopAndKeyChange() {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        val key = mutableIntStateOf(1)
        var starts = 0
        var stops = 0
        val composition = Composition()
        try {
            composition.setContent {
                val currentKey = key.value
                LifecycleStartEffect(currentKey, lifecycleOwner = owner) {
                    starts++
                    onStopOrDispose { stops++ }
                }
            }
            assertEquals(0, starts)
            assertEquals(0, stops)

            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(1, starts)
            assertEquals(0, stops)

            owner.setCurrentState(LifecycleState.RESUMED)
            assertEquals(1, starts)

            owner.setCurrentState(LifecycleState.CREATED)
            assertEquals(1, stops)

            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(2, starts)

            key.value = 2
            assertTrue(composition.recomposer.performRecompose())
            assertEquals(2, stops)
            assertEquals(3, starts)
        } finally {
            composition.close()
        }
        assertEquals(3, stops)
    }

    @Test
    fun lifecycleResumeEffectRunsOnResumeAndStopsOnPause() {
        val owner = MutableLifecycleOwner(LifecycleState.STARTED)
        var resumes = 0
        var pauses = 0
        val composition = Composition()
        try {
            composition.setContent {
                LifecycleResumeEffect(key1 = "resume", lifecycleOwner = owner) {
                    resumes++
                    onPauseOrDispose { pauses++ }
                }
            }
            assertEquals(0, resumes)

            owner.setCurrentState(LifecycleState.RESUMED)
            assertEquals(1, resumes)
            assertEquals(0, pauses)

            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(1, pauses)

            owner.setCurrentState(LifecycleState.RESUMED)
            assertEquals(2, resumes)

            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(2, pauses)

            owner.setCurrentState(LifecycleState.RESUMED)
            assertEquals(3, resumes)

            composition.close()
        } finally {
            composition.close()
        }
        assertEquals(3, pauses)
    }

    @Test
    fun lifecycleStartEffectDisposesWhenLifecycleStopsDuringStart() {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        var starts = 0
        var stops = 0
        val composition = Composition()
        try {
            composition.setContent {
                LifecycleStartEffect(key1 = "reentrant", lifecycleOwner = owner) {
                    starts++
                    owner.setCurrentState(LifecycleState.CREATED)
                    onStopOrDispose { stops++ }
                }
            }
            owner.setCurrentState(LifecycleState.STARTED)
            assertEquals(1, starts)
            assertEquals(1, stops)
        } finally {
            composition.close()
        }
        assertEquals(1, stops)
    }

    @Test
    fun flowWithLifecycleOnlyCollectsWhileStartedAndCompletesOnDestroy() = runTest {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        val upstream = MutableStateFlow(1)
        val received = mutableListOf<Int>()
        val job = launch {
            upstream.flowWithLifecycle(owner.lifecycle).collect { received.add(it) }
        }
        runCurrent()
        assertTrue(received.isEmpty())

        owner.setCurrentState(LifecycleState.STARTED)
        runCurrent()
        assertEquals(listOf(1), received)

        upstream.value = 2
        runCurrent()
        assertEquals(listOf(1, 2), received)

        owner.setCurrentState(LifecycleState.CREATED)
        runCurrent()
        upstream.value = 3
        runCurrent()
        assertEquals(listOf(1, 2), received)

        owner.setCurrentState(LifecycleState.STARTED)
        runCurrent()
        assertEquals(listOf(1, 2, 3), received)

        owner.setCurrentState(LifecycleState.DESTROYED)
        runCurrent()
        assertTrue(job.isCompleted)
    }

    @Test
    fun lifecycleScopeCancelsWhenOwnerIsDestroyed() {
        val owner = MutableLifecycleOwner(LifecycleState.STARTED)
        val scope = owner.lifecycleScope
        val job = scope.launch(start = CoroutineStart.LAZY) {
            awaitCancellation()
        }
        assertTrue(!job.isCancelled)

        owner.setCurrentState(LifecycleState.DESTROYED)
        assertTrue(job.isCancelled)
        assertTrue(scope.coroutineContext[kotlinx.coroutines.Job]?.isCancelled == true)
    }

    @Test
    fun collectAsStateWithLifecycleOnlyCollectsWhileStarted() {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        val flow = MutableStateFlow(1)
        var state: State<Int>? = null
        var observed = -1
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    val collected = flow.collectAsStateWithLifecycle(initialValue = 0)
                    state = collected
                    observed = collected.value
                }
            }
            assertEquals(0, state!!.value)
            assertEquals(0, observed)

            flow.value = 2
            composition.recomposer.performRecompose()
            assertEquals(0, state!!.value)

            owner.setCurrentState(LifecycleState.STARTED)
            composition.recomposer.performRecompose()
            assertEquals(2, state!!.value)
            assertEquals(2, observed)

            flow.value = 3
            composition.recomposer.performRecompose()
            assertEquals(3, state!!.value)
            assertEquals(3, observed)

            owner.setCurrentState(LifecycleState.CREATED)
            flow.value = 4
            composition.recomposer.performRecompose()
            assertEquals(3, state!!.value)
            assertEquals(3, observed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun stateFlowCollectAsStateWithLifecycleUsesCurrentValue() {
        val owner = MutableLifecycleOwner(LifecycleState.RESUMED)
        val flow: StateFlow<Int> = MutableStateFlow(9)
        var state: State<Int>? = null
        val composition = Composition()
        try {
            composition.setContent {
                state = flow.collectAsStateWithLifecycle(lifecycleOwner = owner)
            }
            assertEquals(9, state!!.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun currentStateFlowAndAsStateTrackLifecycleTransitions() {
        val owner = MutableLifecycleOwner(LifecycleState.INITIALIZED)
        assertEquals(LifecycleState.INITIALIZED, owner.lifecycle.currentStateFlow.value)
        owner.setCurrentState(LifecycleState.CREATED)
        assertEquals(LifecycleState.CREATED, owner.lifecycle.currentStateFlow.value)

        var state: State<LifecycleState>? = null
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    state = owner.lifecycle.currentStateAsState()
                }
            }
            assertEquals(LifecycleState.CREATED, state!!.value)
            owner.setCurrentState(LifecycleState.STARTED)
            composition.recomposer.performRecompose()
            assertEquals(LifecycleState.STARTED, state!!.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun withStateHelpersWaitForTargetAndFailWhenDestroyed() = runTest {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        var resumed = false
        val job = launch {
            owner.withResumed { resumed = true }
        }
        runCurrent()
        assertFalse(resumed)
        owner.setCurrentState(LifecycleState.RESUMED)
        runCurrent()
        assertTrue(resumed)
        job.join()

        val destroyed = MutableLifecycleOwner(LifecycleState.DESTROYED)
        assertFailsWith<LifecycleDestroyedException> {
            destroyed.withStarted { }
        }

        val waiting = MutableLifecycleOwner(LifecycleState.CREATED)
        val cancelled = launch { waiting.withStarted { } }
        runCurrent()
        assertEquals(1, waiting.lifecycle.observerCount)
        cancelled.cancel()
        runCurrent()
        assertEquals(0, waiting.lifecycle.observerCount)
    }

    @Test
    fun dropUnlessHelpersRespectCurrentLifecycleState() {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        var started = 0
        var resumed = 0
        var startAction: (() -> Unit)? = null
        var resumeAction: (() -> Unit)? = null
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    startAction = dropUnlessStarted { started++ }
                    resumeAction = dropUnlessResumed { resumed++ }
                }
            }
            startAction!!()
            resumeAction!!()
            assertEquals(0, started)
            assertEquals(0, resumed)

            owner.setCurrentState(LifecycleState.STARTED)
            startAction!!()
            resumeAction!!()
            assertEquals(1, started)
            assertEquals(0, resumed)

            owner.setCurrentState(LifecycleState.RESUMED)
            startAction!!()
            resumeAction!!()
            assertEquals(2, started)
            assertEquals(1, resumed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun rememberLifecycleOwnerCapsStateAndDestroysWhenLeavingComposition() {
        val parent = MutableLifecycleOwner(LifecycleState.CREATED)
        var child: LifecycleOwner? = null
        val composition = Composition()
        try {
            composition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides parent) {
                    child = rememberLifecycleOwner(maxLifecycle = LifecycleState.STARTED)
                }
            }
            assertEquals(LifecycleState.CREATED, child!!.lifecycle.currentState)
            parent.setCurrentState(LifecycleState.STARTED)
            assertEquals(LifecycleState.STARTED, child!!.lifecycle.currentState)
            parent.setCurrentState(LifecycleState.RESUMED)
            assertEquals(LifecycleState.STARTED, child!!.lifecycle.currentState)
        } finally {
            composition.close()
        }
        assertEquals(LifecycleState.DESTROYED, child!!.lifecycle.currentState)
    }

    @Test
    fun rememberLifecycleOwnerHandlesDestroyedParentsAndInitializedDisposal() {
        var destroyedChild: LifecycleOwner? = null
        val destroyedParent = MutableLifecycleOwner(LifecycleState.DESTROYED)
        val destroyedComposition = Composition()
        try {
            destroyedComposition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides destroyedParent) {
                    destroyedChild = rememberLifecycleOwner()
                }
            }
            assertEquals(LifecycleState.DESTROYED, destroyedChild!!.lifecycle.currentState)
        } finally {
            destroyedComposition.close()
        }

        var initializedChild: LifecycleOwner? = null
        val initializedParent = MutableLifecycleOwner(LifecycleState.INITIALIZED)
        val initializedComposition = Composition()
        try {
            initializedComposition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides initializedParent) {
                    initializedChild = rememberLifecycleOwner()
                }
            }
            assertEquals(LifecycleState.INITIALIZED, initializedChild!!.lifecycle.currentState)
        } finally {
            initializedComposition.close()
        }
        assertEquals(LifecycleState.DESTROYED, initializedChild!!.lifecycle.currentState)
    }

    @Test
    fun lifecycleEventEffectRejectsDestroyEvent() {
        val owner = MutableLifecycleOwner(LifecycleState.CREATED)
        val composition = Composition()
        try {
            assertFailsWith<IllegalArgumentException> {
                composition.setContent {
                    LifecycleEventEffect(LifecycleEvent.ON_DESTROY, owner) {}
                }
            }
        } finally {
            composition.close()
        }
    }
}
