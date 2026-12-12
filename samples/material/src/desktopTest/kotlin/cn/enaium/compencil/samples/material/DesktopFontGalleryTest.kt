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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertTrue

class DesktopFontGalleryTest {
    @Test
    fun rendersDesktopGalleryFrame() {
        loadDesktopTextEngine().use { font ->
            UiComposition().use { composition ->
                composition.density = Density(1f, 1f)
                composition.textEngine = font ?: BitmapTextEngine
                composition.setContent { MaterialGalleryApp() }
                // Allow the lazy grid to compose its visible cells after the initial measurement.
                repeat(2) { composition.render(1100, 760) }
                val frame = composition.render(1100, 760)
                val labels = frame.commands.filterIsInstance<DrawCommand.DrawText>()
                val title = labels.first { label -> label.layout.lines.any { "Compencil" in it.text } }.layout
                assertTrue(title.baseline in 1..title.height)
                assertTrue(title.mask.pixels.any { it ushr 24 in 1..254 })
                val masks = labels.fold(1) { hash, label -> 31 * hash + label.layout.mask.pixels.contentHashCode() }
                SoftwareRenderer(1100, 760, Color.White).use { renderer ->
                    renderer.render(frame)
                    assertTrue(renderer.pixels.count { it != renderer.pixels.first() } > 1000)
                    // Compare the two test reports on a single host with the same installed fonts.
                    val engine = if (font == null) "BitmapTextEngine" else "ThorVgTextEngine"
                    println("DesktopFontGallery engine=$engine title=${title.width}x${title.height} baseline=${title.baseline} " +
                        "labels=${labels.size} masks=$masks frame=${renderer.pixels.contentHashCode()}")
                }
            }
        }
    }
}
