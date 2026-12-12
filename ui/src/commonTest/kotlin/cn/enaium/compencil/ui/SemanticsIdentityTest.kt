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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SemanticsIdentityTest {
    @Test
    fun reorderedControlKeepsItsIdAndFocusAndRetiredActionsStopWorking() {
        UiComposition().use { ui ->
            val order = mutableStateOf(listOf("one", "two"))
            val enabled = mutableStateOf(true)
            val clicks = mutableListOf<String>()
            ui.setContent {
                Column {
                    for (label in order.value) key(label) {
                        Box(Modifier.size(80.dp, 20.dp).clickable(enabled.value) { clicks.add(label) }.semantics { this.label = label }) {}
                    }
                }
            }
            fun controls() = assertNotNull(ui.semanticsTree()).children.single().children
            ui.render(80, 40)
            val first = controls().first()
            val focus = assertNotNull(first.requestFocus)
            val click = assertNotNull(first.properties.onClick)
            focus()
            order.value = listOf("two", "one")
            ui.render(80, 40)
            val moved = controls().last()
            assertEquals(first.id, moved.id)
            assertEquals(first.bounds.top + 20f, moved.bounds.top)
            assertEquals(first.id, ui.focusedSemanticsId)
            click()
            assertEquals(listOf("one"), clicks)
            enabled.value = false
            ui.render(80, 40)
            assertNull(ui.focusedNode)
            click()
            assertEquals(listOf("one"), clicks)
            enabled.value = true
            order.value = listOf("two")
            ui.render(80, 40)
            assertFalse(controls().any { it.id == first.id })
            focus()
            click()
            assertNull(ui.focusedNode)
            assertEquals(listOf("one"), clicks)
        }
    }
}
