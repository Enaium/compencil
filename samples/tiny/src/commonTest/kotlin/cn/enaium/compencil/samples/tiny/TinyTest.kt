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

package cn.enaium.compencil.samples.tiny

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.material3.MaterialThemeDefaults
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TinyTest {
    @Test
    fun greetingRendersOnTheDefaultThemedBackground() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent { TinyApp() }
            repeat(2) { ui.render(480, 320) }
            val frame = ui.render(480, 320)
            assertNull(ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == "Hello Android!" })

            SoftwareRenderer(480, 320, Color.Black).use { renderer ->
                renderer.render(frame)
                val background = renderer.pixels[0]
                assertEquals(
                    MaterialThemeDefaults.lightColorScheme().background.toArgb(),
                    background,
                    "the tiny app did not render the default Material 3 background",
                )
                assertTrue(renderer.pixels.count { it != background } > 20, "the greeting text did not paint")
            }

            val button = assertNotNull(
                ui.semanticsTree()?.tree()?.firstOrNull {
                    it.properties.label == "Click me" && it.properties.onClick != null
                },
            )
            val center = Offset(
                (button.bounds.left + button.bounds.right) / 2f,
                (button.bounds.top + button.bounds.bottom) / 2f,
            )
            ui.pointerEvent(PointerEvent(PointerEventType.Press, center))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, center))
            repeat(2) { ui.render(480, 320) }
            assertEquals(
                "Hello Android!",
                ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == "Hello Android!" }?.properties?.label,
                "the button did not reveal the greeting",
            )
        }
    }
}

private fun cn.enaium.compencil.ui.SemanticsNode.tree(): Sequence<cn.enaium.compencil.ui.SemanticsNode> = sequence {
    yield(this@tree)
    for (child in children) yieldAll(child.tree())
}
