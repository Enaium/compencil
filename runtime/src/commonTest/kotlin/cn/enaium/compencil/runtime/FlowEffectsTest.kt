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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

class FlowEffectsTest {

    @Test
    fun produceStateRunsProducerAndUpdatesState() {
        val composition = Composition()
        try {
            var state: State<Int>? = null
            var observed = -1
            composition.setContent {
                val produced = produceState(0) { value = 42 }
                state = produced
                observed = produced.value
            }
            assertEquals(42, state!!.value)
            assertEquals(42, observed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun produceStateRestartsOnKeyChange() {
        val composition = Composition()
        try {
            val key = mutableIntStateOf(1)
            val runs = mutableListOf<Int>()
            var state: State<Int>? = null
            composition.setContent {
                val current = key.value
                val produced = produceState(0, current) {
                    runs.add(current)
                    value = current
                }
                state = produced
            }
            assertEquals(listOf(1), runs)
            assertEquals(1, state!!.value)

            key.value = 2
            assertTrue(composition.recomposer.performRecompose())
            assertEquals(listOf(1, 2), runs)
            assertEquals(2, state!!.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun produceStateAwaitDisposeRunsOnDisposal() {
        var disposed = false
        val composition = Composition()
        composition.setContent {
            produceState(0) {
                awaitDispose { disposed = true }
            }
        }
        assertFalse(disposed)
        composition.close()
        assertTrue(disposed)
    }

    @Test
    fun collectAsStateFlowEmitsAndUpdates() {
        val composition = Composition()
        try {
            val flow = MutableStateFlow(1)
            var state: State<Int>? = null
            var observed = -1
            composition.setContent {
                val collected = flow.collectAsState(initial = 0)
                state = collected
                observed = collected.value
            }
            assertEquals(1, state!!.value)
            assertEquals(1, observed)

            flow.value = 2
            composition.recomposer.performRecompose()
            assertEquals(2, state!!.value)
            assertEquals(2, observed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun collectAsStateColdFlowFinishesWithLastValue() {
        val flow = flowOf(1, 2, 3)
        val composition = Composition()
        try {
            var state: State<Int>? = null
            var observed = -1
            composition.setContent {
                val collected = flow.collectAsState(initial = 0)
                state = collected
                observed = collected.value
            }
            assertEquals(3, state!!.value)
            assertEquals(3, observed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun stateFlowCollectAsStateUsesCurrentValueAsInitial() {
        val composition = Composition()
        try {
            val flow: StateFlow<Int> = MutableStateFlow(7)
            var observed = -1
            composition.setContent {
                val collected = flow.collectAsState()
                observed = collected.value
            }
            assertEquals(7, observed)
        } finally {
            composition.close()
        }
    }

    @Test
    fun rememberComposableLambdaRecalculatesOnKeyChange() {
        val composition = Composition()
        try {
            val key = mutableIntStateOf(1)
            var calculations = 0
            var value = 0
            composition.setContent {
                val current = key.value
                val lambda = rememberComposableLambda(current) {
                    calculations++
                    { current * 10 }
                }
                value = lambda()
            }
            assertEquals(10, value)
            assertEquals(1, calculations)

            composition.recomposer.performRecompose()
            assertEquals(1, calculations)

            key.value = 2
            assertTrue(composition.recomposer.performRecompose())
            assertEquals(20, value)
            assertEquals(2, calculations)
        } finally {
            composition.close()
        }
    }
}
