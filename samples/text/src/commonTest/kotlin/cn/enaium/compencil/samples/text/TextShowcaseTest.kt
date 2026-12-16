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

package cn.enaium.compencil.samples.text

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertTrue

class TextShowcaseTest {
    @Test
    fun rendersSizesColorsAndStyles() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent { TextShowcaseApp() }
            repeat(2) { ui.render(720, 860) }
            val frame = ui.render(720, 860)
            val labels = frame.commands.filterIsInstance<DrawCommand.DrawText>()
            assertTrue(labels.size > 20, "the showcase rendered only ${labels.size} text commands")
            assertTrue(
                labels.any { label -> label.layout.lines.any { line -> "Typography" in line.text } },
                "the showcase title was not laid out",
            )
            assertTrue(
                labels.map { it.color }.distinct().size > 2,
                "the showcase did not use multiple text colors",
            )
            SoftwareRenderer(720, 860, Color.White).use { renderer ->
                renderer.render(frame)
                assertTrue(
                    renderer.pixels.count { it != renderer.pixels.first() } > 1000,
                    "the typography showcase did not paint",
                )
            }
        }
    }
}
