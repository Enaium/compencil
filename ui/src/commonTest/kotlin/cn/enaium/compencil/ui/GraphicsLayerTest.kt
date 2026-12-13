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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphicsLayerTest {

    @Test
    fun graphicsLayerAppliesFilterToChildren() {
        val renderer = SoftwareRenderer(8, 8, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(8.dp)
                        .graphicsLayer(filter = ImageFilter.color(ColorFilter.tint(Color.Blue)))
                        .background(Color.Red),
                ) {}
            }
            renderer.render(ui.render(8, 8))
            val pixel = Color.fromArgb(renderer.pixels[4 * 8 + 4])
            assertTrue(pixel.blue > pixel.red, "layer filter did not tint the subtree: $pixel")
        }
        renderer.close()
    }

    @Test
    fun graphicsLayerAlphaCompositesTheWholeSubtree() {
        val renderer = SoftwareRenderer(8, 8, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(8.dp)
                        .graphicsLayer(alpha = 0.5f)
                        .background(Color.Red),
                ) {}
            }
            renderer.render(ui.render(8, 8))
            val pixel = Color.fromArgb(renderer.pixels[4 * 8 + 4])
            assertEquals(255, pixel.red)
            assertEquals(128, pixel.green)
            assertEquals(128, pixel.blue)
        }
        renderer.close()
    }
}
