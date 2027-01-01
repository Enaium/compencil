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

package cn.enaium.compencil.contract

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Immutable
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Immutable
private data class StableInput(val value: Int)

private class ParityProbe {
    val trigger = mutableIntStateOf(0)
    val childState = mutableIntStateOf(1)
    val input = mutableStateOf(StableInput(1))
    val capture = mutableIntStateOf(10)
    var childRuns = 0
    var lambdaRuns = 0
    var stableRuns = 0
    var computedRuns = 0
    var objectRuns = 0
    var anyRuns = 0
    var openRuns = 0
    var computedSeen = -1
    var objectSeen = -1
    val childSeen = ArrayList<Int>()
    val stableSeen = ArrayList<Int>()
    val sealedInput = mutableStateOf<StableResult>(StableValue(1))
    var sealedRuns = 0
    var sealedObserved = -1
    var unstableSealedRuns = 0
}

private sealed interface StableResult
private data class StableValue(val value: Int) : StableResult
private data class StableText(val value: String) : StableResult
private object StableNothing : StableResult

private sealed interface MutableResult
private open class MutableResultImpl(var value: Int) : MutableResult

private var parityComputedCounter = 0

private class ParityComputed(private val pad: Int) {
    val next: Int get() = parityComputedCounter + pad
}

private object ParityMutableObject {
    var value = 0
}

private open class OpenInput

private class MutableOpenInput : OpenInput() {
    var value = 0
}

@Composable
private fun parityAnyChild(input: Any) {
    LocalParityProbe.current.anyRuns++
}

@Composable
private fun parityOpenChild(input: OpenInput) {
    LocalParityProbe.current.openRuns++
}

private val LocalParityProbe = staticCompositionLocalOf<ParityProbe> { error("Missing parity probe") }

@Composable
private fun parityChild(content: @Composable () -> Unit) {
    LocalParityProbe.current.childRuns++
    content()
}

@Composable
private fun parityStableChild(input: StableInput) {
    val probe = LocalParityProbe.current
    probe.stableRuns++
    probe.stableSeen.add(input.value)
}

@Composable
private fun parityComputedChild(input: ParityComputed) {
    val probe = LocalParityProbe.current
    probe.computedRuns++
    probe.computedSeen = input.next
}

@Composable
private fun paritySealedChild(input: StableResult) {
    val probe = LocalParityProbe.current
    probe.sealedRuns++
    probe.sealedObserved = when (input) {
        is StableValue -> input.value
        is StableText -> input.value.length
        StableNothing -> 0
    }
}

@Composable
private fun parityUnstableSealedChild(input: MutableResult) {
    LocalParityProbe.current.unstableSealedRuns++
}

@Composable
private fun parityObjectChild(input: ParityMutableObject) {
    val probe = LocalParityProbe.current
    probe.objectRuns++
    probe.objectSeen = input.value
}

private var topLevelScalarRuns = 0
private var topLevelScalarValue = -1

@Composable
private fun topLevelScalarChild(value: Int) {
    topLevelScalarRuns++
    topLevelScalarValue = value
}

class CompilerParityTest {

    @Test
    fun topLevelUnitComposablesWithScalarParametersRestartAndSkip() {
        topLevelScalarRuns = 0
        val trigger = mutableIntStateOf(0)
        val input = mutableIntStateOf(1)
        UiComposition().use { ui ->
            ui.setContent {
                trigger.intValue
                topLevelScalarChild(input.intValue)
            }
            repeat(2) { ui.render(100, 100) }
            val baseline = topLevelScalarRuns
            assertTrue(baseline >= 1)
            assertEquals(1, topLevelScalarValue)

            trigger.intValue++
            ui.render(100, 100)
            assertEquals(baseline, topLevelScalarRuns, "stable scalar input should skip the top-level child")

            input.intValue = 5
            ui.render(100, 100)
            assertEquals(baseline + 1, topLevelScalarRuns, "changed scalar input should restart the top-level child")
            assertEquals(5, topLevelScalarValue)
        }
    }

    @Test
    fun stableParametersAndMemoizedLambdasSkipButStateAndInputsRestart() {
        val probe = ParityProbe()
        parityComputedCounter = 1
        ParityMutableObject.value = 1
        val computed = ParityComputed(5)
        val openInput = MutableOpenInput()
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalParityProbe provides probe) {
                    probe.trigger.intValue
                    val label = probe.capture.intValue
                    parityChild {
                        val current = LocalParityProbe.current
                        current.lambdaRuns++
                        current.childSeen.add(current.childState.intValue + label)
                    }
                    parityStableChild(probe.input.value)
                    parityComputedChild(computed)
                    parityObjectChild(ParityMutableObject)
                    parityAnyChild(openInput)
                    parityOpenChild(openInput)
                }
            }
            ui.render(100, 100)
            // The first render updates LocalWindowSize, which may cause one
            // preparatory pass. Capture baselines after the frame settles.
            assertTrue(probe.childRuns >= 1)
            assertEquals(probe.childRuns, probe.lambdaRuns)
            assertEquals(11, probe.childSeen.last())
            assertTrue(probe.stableRuns >= 1)
            assertEquals(1, probe.stableSeen.last())
            val childBaseline = probe.childRuns
            val stableBaseline = probe.stableRuns
            assertEquals(6, probe.computedSeen)
            assertEquals(1, probe.objectSeen)

            probe.trigger.intValue++
            ui.render(100, 100)
            assertEquals(childBaseline, probe.childRuns)
            assertEquals(childBaseline, probe.lambdaRuns)
            assertEquals(stableBaseline, probe.stableRuns)

            probe.childState.intValue = 2
            ui.render(100, 100)
            assertEquals(childBaseline + 1, probe.childRuns)
            assertEquals(childBaseline + 1, probe.lambdaRuns)
            assertEquals(stableBaseline, probe.stableRuns)
            assertEquals(12, probe.childSeen.last())

            probe.input.value = StableInput(2)
            ui.render(100, 100)
            assertEquals(stableBaseline + 1, probe.stableRuns)
            assertEquals(2, probe.stableSeen.last())

            probe.capture.intValue = 20
            ui.render(100, 100)
            assertEquals(childBaseline + 2, probe.childRuns)
            assertEquals(childBaseline + 2, probe.lambdaRuns)
            assertEquals(22, probe.childSeen.last())

            // Computed getters and mutable singleton objects are not stable inputs.
            val computedBefore = probe.computedRuns
            val objectBefore = probe.objectRuns
            parityComputedCounter = 100
            ParityMutableObject.value = 2
            probe.trigger.intValue++
            ui.render(100, 100)
            assertEquals(computedBefore + 1, probe.computedRuns)
            assertEquals(objectBefore + 1, probe.objectRuns)
            assertEquals(105, probe.computedSeen)
            assertEquals(2, probe.objectSeen)

            // Any and open classes cannot be stable skip inputs even when the
            // reference itself is unchanged.
            val anyBefore = probe.anyRuns
            val openBefore = probe.openRuns
            openInput.value++
            probe.trigger.intValue++
            ui.render(100, 100)
            assertEquals(anyBefore + 1, probe.anyRuns)
            assertEquals(openBefore + 1, probe.openRuns)
        }
    }

    @Test
    fun sealedParametersWithOnlyStableFinalSubclassesAreSkipInputs() {
        val probe = ParityProbe()
        val mutable = MutableResultImpl(1)
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalParityProbe provides probe) {
                    probe.trigger.intValue
                    paritySealedChild(probe.sealedInput.value)
                    parityUnstableSealedChild(mutable)
                }
            }
            ui.render(100, 100)
            val sealedBaseline = probe.sealedRuns
            val unstableBaseline = probe.unstableSealedRuns
            assertTrue(sealedBaseline >= 1)
            assertEquals(1, probe.sealedObserved)

            probe.trigger.intValue++
            ui.render(100, 100)
            assertEquals(sealedBaseline, probe.sealedRuns, "stable sealed parameter should skip")
            assertEquals(unstableBaseline + 1, probe.unstableSealedRuns, "sealed with a non-final subclass is unstable")

            probe.sealedInput.value = StableText("changed")
            ui.render(100, 100)
            assertEquals(sealedBaseline + 1, probe.sealedRuns)
            assertEquals(7, probe.sealedObserved)

            probe.sealedInput.value = StableNothing
            ui.render(100, 100)
            assertEquals(sealedBaseline + 2, probe.sealedRuns)
            assertEquals(0, probe.sealedObserved)
        }
    }
 }
