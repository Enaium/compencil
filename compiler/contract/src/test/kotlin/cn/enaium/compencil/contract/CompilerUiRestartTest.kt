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
import cn.enaium.compencil.runtime.MutableIntState
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.runtime.rememberSaveableStateHolder
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.semantics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

private class Probe {
    val runs = IntArray(2)
    val value = mutableIntStateOf(1)
    lateinit var draft: MutableIntState
}

private val LocalProbe = staticCompositionLocalOf<Probe> { error("Missing probe") }

@Composable
private fun probeLabel(index: Int) {
    val probe = LocalProbe.current
    probe.runs[index]++
    val text = if (index == 0) "value ${probe.value.intValue}" else "sibling"
    Text(text, Modifier.semantics { label = text })
    if (index == 0) Text("unit", Modifier.semantics { label = "unit" })
}

@Composable
private fun probePair() {
    probeLabel(0)
    probeLabel(1)
}

@Composable
private fun draftContent() {
    val draft = rememberSaveable { mutableIntStateOf(0) }
    LocalProbe.current.draft = draft
    Text(draft.intValue.toString())
}

@Composable
private fun nestedDraft() = draftContent()

class CompilerUiRestartTest {
    private fun labels(ui: UiComposition): List<String> = buildList {
        ui.render(150, 120)
        fun visit(node: SemanticsNode) {
            node.properties.label?.let(::add)
            node.children.forEach(::visit)
        }
        ui.semanticsTree()?.let(::visit)
    }

    @Test
    fun skippedSiblingsRemainPlacedAndDirtyChildRestartsInItsUiParent() {
        val probe = Probe()
        val prefix = mutableStateOf(false)
        val pass = mutableIntStateOf(0)
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalProbe provides probe) {
                    Column {
                        pass.intValue
                        if (prefix.value) Text("prefix", Modifier.semantics { label = "prefix" })
                        probePair()
                    }
                }
            }
            assertEquals(listOf("value 1", "unit", "sibling"), labels(ui))
            val initial = probe.runs.toList()
            pass.intValue++
            assertEquals(listOf("value 1", "unit", "sibling"), labels(ui))
            assertEquals(initial, probe.runs.toList())
            probe.value.intValue = 2
            assertEquals(listOf("value 2", "unit", "sibling"), labels(ui))
            assertEquals(listOf(initial[0] + 1, initial[1]), probe.runs.toList())
            prefix.value = true
            assertEquals(listOf("prefix", "value 2", "unit", "sibling"), labels(ui))
            prefix.value = false
            assertEquals(listOf("value 2", "unit", "sibling"), labels(ui))
        }
    }

    @Test
    fun movedProviderRestoresStateAcrossGeneratedChildScopes() {
        val probe = Probe()
        val nested = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalProbe provides probe) {
                    val holder = rememberSaveableStateHolder()
                    val item: @Composable () -> Unit = { holder.SaveableStateProvider("draft") { nestedDraft() } }
                    if (nested.value) Box { item() } else item()
                }
            }
            val original = probe.draft
            original.intValue = 23
            nested.value = true
            ui.render(100, 100)
            assertNotSame(original, probe.draft)
            assertEquals(23, probe.draft.intValue)
        }
    }
}
