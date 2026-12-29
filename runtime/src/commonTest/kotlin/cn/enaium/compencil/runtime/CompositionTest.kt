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

package cn.enaium.compencil.runtime

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CompositionTest {

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun stateChangesRecomposeTheReadingScope() {
        val recomposer = Recomposer()
        try {
            val state = mutableIntStateOf(0)
            var executions = 0
            var seen = -1
            val scope = recomposer.createScope {
                executions++
                seen = state.value
            }
            scope.recomposeNow()
            assertEquals(1, executions)
            state.value = 1
            assertTrue(recomposer.performRecompose())
            assertEquals(2, executions)
            assertEquals(1, seen)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun rememberPersistsAcrossRecompositions() {
        val recomposer = Recomposer()
        try {
            var calculations = 0
            val scope = recomposer.createScope {
                remember {
                    calculations++
                    "value"
                }
            }
            scope.recomposeNow()
            scope.recomposeNow()
            scope.recomposeNow()
            assertEquals(1, calculations)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun rememberWithKeysRecalculatesWhenKeyChanges() {
        val recomposer = Recomposer()
        try {
            var key = 1
            var seen = 0
            val scope = recomposer.createScope {
                seen = remember(key) { key * 10 }
            }
            scope.recomposeNow()
            assertEquals(10, seen)
            key = 2
            scope.recomposeNow()
            assertEquals(20, seen)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun onlyScopesDependingOnAStateAreInvalidated() {
        val recomposer = Recomposer()
        try {
            val state = mutableIntStateOf(0)
            var firstExecutions = 0
            var secondExecutions = 0
            val first = recomposer.createScope {
                firstExecutions++
                state.value
            }
            val second = recomposer.createScope {
                secondExecutions++
            }
            first.recomposeNow()
            second.recomposeNow()
            state.value = 1
            assertTrue(recomposer.performRecompose())
            assertEquals(2, firstExecutions)
            assertEquals(1, secondExecutions)
            first.dispose()
            second.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun nestedScopeTracksItsOwnDependencies() {
        val recomposer = Recomposer()
        try {
            val state = mutableIntStateOf(0)
            var parentExecutions = 0
            var childExecutions = 0
            lateinit var child: RecomposeScope
            val parent = recomposer.createScope {
                parentExecutions++
                child = recomposer.createScope {
                    childExecutions++
                    state.value
                }
                child.recomposeNow()
            }
            parent.recomposeNow()
            assertEquals(1, parentExecutions)
            assertEquals(1, childExecutions)
            state.value = 1
            assertTrue(recomposer.performRecompose())
            assertEquals(1, parentExecutions)
            assertEquals(2, childExecutions)
            child.dispose()
            parent.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun disposableEffectRunsAndDisposes() {
        val recomposer = Recomposer()
        try {
            var disposed = false
            val scope = recomposer.createScope {
                DisposableEffect(Unit) {
                    onDispose { disposed = true }
                }
            }
            scope.recomposeNow()
            recomposer.performRecompose()
            assertFalse(disposed)
            scope.dispose()
            assertTrue(disposed)
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun disposableEffectStartsAfterComposition() {
        val recomposer = Recomposer()
        try {
            var phase = ""
            var started = 0
            val scope = recomposer.createScope {
                phase = "composing"
                DisposableEffect(Unit) {
                    started++
                    onDispose {}
                }
                phase = "composed"
            }
            scope.recomposeNow()
            assertEquals("composed", phase)
            assertEquals(0, started)
            recomposer.performRecompose()
            assertEquals(1, started)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun disposableEffectDisposesOldInstanceWhenKeysChange() {
        val recomposer = Recomposer()
        try {
            var currentKey = 0
            var starts = 0
            var disposals = 0
            val scope = recomposer.createScope {
                DisposableEffect(currentKey) {
                    starts++
                    onDispose { disposals++ }
                }
            }
            scope.recomposeNow()
            recomposer.performRecompose()
            assertEquals(1, starts)
            assertEquals(0, disposals)
            currentKey = 1
            scope.recomposeNow()
            assertEquals(1, disposals)
            recomposer.performRecompose()
            assertEquals(2, starts)
            scope.dispose()
            assertEquals(2, disposals)
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun disposableEffectDoesNotStartWhenForgottenBeforeApply() {
        val recomposer = Recomposer()
        try {
            var started = 0
            var disposals = 0
            val scope = recomposer.createScope {
                DisposableEffect(Unit) {
                    started++
                    onDispose { disposals++ }
                }
            }
            scope.recomposeNow()
            scope.dispose()
            recomposer.performRecompose()
            assertEquals(0, started)
            assertEquals(0, disposals)
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun sideEffectRunsAfterRecomposition() {
        val recomposer = Recomposer()
        try {
            var effects = 0
            val scope = recomposer.createScope {
                SideEffect { effects++ }
            }
            scope.recomposeNow()
            assertEquals(0, effects)
            recomposer.performRecompose()
            assertEquals(1, effects)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun launchedEffectStartsAfterComposition() {
        val recomposer = Recomposer()
        try {
            var launched = false
            val scope = recomposer.createScope {
                LaunchedEffect(Unit) { launched = true }
            }
            scope.recomposeNow()
            recomposer.performRecompose()
            assertTrue(launched)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun compositionLocalsAreProvidedAndRestored() {
        val local = compositionLocalOf { "default" }
        val recomposer = Recomposer()
        try {
            var inside = ""
            var outside = ""
            val scope = recomposer.createScope {
                outside = local.current
                CompositionLocalProvider(local provides "provided") {
                    inside = local.current
                }
            }
            scope.recomposeNow()
            assertEquals("default", outside)
            assertEquals("provided", inside)
            assertEquals("default", local.current)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun compositionLocalProviderReusesContextForUnchangedValues() {
        val local = compositionLocalOf { "default" }
        val trigger = mutableStateOf(0)
        val value = mutableStateOf("provided")
        val contexts = ArrayList<CompositionLocalContext>()
        var observed = ""
        val recomposer = Recomposer()
        try {
            val scope = recomposer.createScope {
                trigger.value
                CompositionLocalProvider(local provides value.value) {
                    contexts.add(currentCompositionLocalContext)
                    observed = local.current
                }
            }
            scope.recomposeNow()
            val first = contexts.last()
            assertEquals(1, contexts.size)
            assertEquals("provided", observed)

            trigger.value = 1
            scope.recomposeNow()
            assertEquals(2, contexts.size)
            assertSame(first, contexts.last())
            assertEquals("provided", observed)

            value.value = "updated"
            scope.recomposeNow()
            assertTrue(first !== contexts.last())
            assertEquals("updated", observed)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun providedNullCompositionLocalDoesNotFallBackToDefault() {
        val local = compositionLocalOf<String?> { "default" }
        val recomposer = Recomposer()
        try {
            var inside: String? = "unset"
            val nullValue: String? = null
            val scope = recomposer.createScope {
                CompositionLocalProvider(local provides nullValue) {
                    inside = local.current
                }
            }
            scope.recomposeNow()
            assertNull(inside)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun keyScopesKeepRememberSeparate() {
        val recomposer = Recomposer()
        try {
            val values = mutableListOf<Int>()
            val scope = recomposer.createScope {
                for (index in 0 until 3) {
                    key(index) {
                        values.add(remember { index })
                    }
                }
            }
            scope.recomposeNow()
            scope.recomposeNow()
            assertEquals(listOf(0, 1, 2, 0, 1, 2), values)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun unmaterializedLoopOccurrenceDisposesStateAndKeepsOrdinal() {
        val recomposer = Recomposer()
        try {
            val trigger = mutableIntStateOf(0)
            val flags = booleanArrayOf(true, true)
            val tokens = ArrayList<Any?>()
            val forgotten = ArrayList<Any>()
            val scope = recomposer.createScope {
                trigger.intValue
                tokens.clear()
                for (index in 0 until 2) {
                    val composer = currentComposer
                    composer.startCallGroup("item")
                    try {
                        if (flags[index]) {
                            tokens.add(composer.remember {
                                object : RememberObserver {
                                    override fun onForgotten() {
                                        forgotten.add(this)
                                    }
                                }
                            })
                        } else {
                            tokens.add(null)
                        }
                    } finally {
                        composer.endCallGroup()
                    }
                }
            }
            scope.recomposeNow()
            val firstToken = tokens[0]!!
            val secondToken = tokens[1]!!
            assertTrue(firstToken !== secondToken)

            flags[0] = false
            trigger.intValue++
            assertTrue(recomposer.performRecompose())
            assertNull(tokens[0])
            assertSame(secondToken, tokens[1])
            assertEquals(listOf(firstToken), forgotten)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun sideEffectIsSkippedWhenScopeIsDisposedBeforeApply() {
        val recomposer = Recomposer()
        try {
            var effects = 0
            val scope = recomposer.createScope {
                SideEffect { effects++ }
            }
            scope.recomposeNow()
            scope.dispose()
            recomposer.performRecompose()
            assertEquals(0, effects)
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun sideEffectIsSkippedAfterFailedComposition() {
        val recomposer = Recomposer()
        try {
            var fail = true
            var effects = 0
            val scope = recomposer.createScope {
                SideEffect { effects++ }
                if (fail) error("boom")
            }
            assertFailsWith<IllegalStateException> { scope.recomposeNow() }
            assertEquals(0, effects)
            fail = false
            scope.recomposeNow()
            recomposer.performRecompose()
            assertEquals(1, effects)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun frameClockDeliversTimeToSuspendedCoroutines() = runTest {
        val clock = BroadcastFrameClock()
        val result = async(clock) {
            withFrameNanos { it }
        }
        runCurrent()
        clock.sendFrame(1_000_000L)
        assertEquals(1_000_000L, result.await())
    }
}
