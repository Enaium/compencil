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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FluentInteractionTest {
    @Test
    fun accordionHeaderClickExpandsThePanel() {
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    Accordion {
                        AccordionItem {
                            AccordionHeader { Text("Shipping") }
                            AccordionPanel { Text("Carrier details") }
                        }
                    }
                }
            }
            repeat(2) { ui.render(400, 300) }
            assertNull(ui.findLabel("Carrier details"))
            ui.clickLabel("Shipping")
            assertNotNull(ui.findLabel("Carrier details"))
        }
    }

    @Test
    fun spinButtonArrowsChangeTheValue() {
        UiComposition().use { ui ->
            val value = mutableStateOf(5)
            ui.setContent { FluentTheme { SpinButton(value.value, { value.value = it }) } }
            repeat(2) { ui.render(320, 120) }
            ui.clickLabel("Increase value")
            assertEquals(6, value.value)
            ui.clickLabel("Decrease value")
            assertEquals(5, value.value)
        }
    }

    @Test
    fun ratingStarsSelectTheValue() {
        UiComposition().use { ui ->
            val value = mutableStateOf(3)
            ui.setContent { FluentTheme { Rating(value.value, { value.value = it }) } }
            repeat(2) { ui.render(320, 120) }
            ui.clickLabel("4 of 5")
            assertEquals(4, value.value)
        }
    }

    @Test
    fun carouselDotsMoveTheSelectedIndex() {
        UiComposition().use { ui ->
            val selected = mutableStateOf(0)
            ui.setContent {
                FluentTheme {
                    Carousel(
                        itemCount = 3,
                        selectedIndex = selected.value,
                        onSelectedIndexChange = { selected.value = it },
                    ) { index ->
                        Card(Modifier.width(120.dp)) { Text("Item ${index + 1}") }
                    }
                }
            }
            repeat(2) { ui.render(400, 220) }
            ui.clickLabel("Go to item 3")
            assertEquals(2, selected.value)
        }
    }

    @Test
    fun menuButtonPopupWrapsItsContentInsideTheWindow() {
        UiComposition().use { ui ->
            val open = mutableStateOf(false)
            ui.setContent {
                FluentTheme {
                    Box(Modifier.width(200.dp)) {
                        MenuButton(
                            open = open.value,
                            onOpenChange = { open.value = it },
                            content = { Text("Open options") },
                            menuContent = {
                                MenuItem("Show completed", {})
                                MenuItem("Comfortable", {})
                                MenuItem("Compact", {})
                            },
                        )
                    }
                }
            }
            repeat(2) { ui.render(400, 300) }
            ui.clickLabel("Open options")
            val menu = assertNotNull(
                ui.semanticsTree()?.tree()?.firstOrNull { it.properties.role == SemanticsRole.Menu },
            )
            assertTrue(menu.bounds.height < 160f, "menu stretched to ${menu.bounds.height}px")
            assertTrue(menu.bounds.top >= 0f && menu.bounds.bottom <= 300f, "menu escaped window: ${menu.bounds}")
            assertNotNull(ui.findLabel("Show completed"))
        }
    }

    private fun UiComposition.findLabel(label: String): SemanticsNode? =
        semanticsTree()?.tree()?.firstOrNull { it.properties.label == label }

    private fun UiComposition.clickLabel(label: String) {
        val node = findLabel(label)
        checkNotNull(node) { "missing $label" }
        val at = Offset(
            node.bounds.left + node.bounds.width / 2f,
            node.bounds.top + node.bounds.height / 2f,
        )
        pointerEvent(PointerEvent(PointerEventType.Press, at))
        pointerEvent(PointerEvent(PointerEventType.Release, at))
        repeat(2) { render(400, 300) }
    }

    private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
        yield(this@tree)
        for (child in children) yieldAll(child.tree())
    }
}
