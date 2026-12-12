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

import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FluentCollectionsTest {

    @Test
    fun fieldUsesBodyAndCaptionTokensForLabelHintAndError() {
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    Field(
                        label = "Project title",
                        hint = "Shown on the board",
                        validationMessage = "Enter a title",
                        validationState = FluentValidationState.Error,
                        required = true,
                    ) {
                        Text("Control")
                    }
                }
            }
            val display = ui.render(260, 140)
            val colors = lightFluentColorScheme()
            val runs = display.commands.filterIsInstance<DrawCommand.DrawText>()
            val label = runs.single { it.layout.lines.first().text == "Project title" }
            val required = runs.single { it.layout.lines.first().text == "*" }
            val hint = runs.single { it.layout.lines.first().text == "Shown on the board" }
            val error = runs.single { it.layout.lines.first().text == "Enter a title" }
            assertEquals(colors.neutralForeground1, label.color)
            assertEquals(20, label.layout.lineHeight)
            assertEquals(colors.fieldErrorForeground, required.color)
            assertEquals(colors.neutralForeground3, hint.color)
            assertEquals(16, hint.layout.lineHeight)
            assertEquals(colors.fieldErrorForeground, error.color)
            assertTrue(error.origin.y > hint.origin.y)
        }
    }

    @Test
    fun optionExposesSelectedAndDisabledMenuSemantics() {
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    Column {
                        Option("Alpha", selected = false, onClick = {})
                        Option("Beta", selected = true, onClick = {}, disabled = true)
                    }
                }
            }
            ui.render(220, 100)
            val options = ui.nodes().filter { it.properties.role == SemanticsRole.MenuItem }.toList()
            assertEquals(2, options.size)
            val alpha = options.single { it.properties.label == "Alpha" }
            val beta = options.single { it.properties.label == "Beta" }
            assertEquals(false, alpha.properties.selected)
            assertEquals(true, beta.properties.selected)
            assertEquals(true, beta.properties.disabled)
            assertNull(beta.properties.onClick)
            assertTrue(alpha.properties.onClick != null)
        }
    }

    private fun UiComposition.nodes(): Sequence<SemanticsNode> {
        fun SemanticsNode.descendants(): Sequence<SemanticsNode> = sequence {
            yield(this@descendants)
            for (child in children) yieldAll(child.descendants())
        }
        return assertNotNull(semanticsTree()).descendants()
    }
}
