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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidHarfBuzzTest {
    @Test
    fun rendersColrv1ColorEmoji() {
        val engine = loadAndroidHarfBuzzTextEngine()
        assertNotNull("No supported Android system font was found", engine)
        engine!!.use {
            val layout = it.layout(
                TextMeasureRequest(
                    text = "😀 🚀 🎨 ✨",
                    style = TextStyle(fontSize = 24.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            val mask = layout.colorMask
            assertNotNull("No color emoji mask", mask)
            val colored = mask!!.pixels.count { pixel ->
                (pixel ushr 24) != 0 &&
                    ((pixel ushr 16) and 0xFF) != ((pixel ushr 8) and 0xFF)
            }
            assertTrue("Color emoji mask had no chromatic pixels: $colored", colored > 50)
        }
    }

    @Test
    fun loadsSystemFontsAndRasterizesLatinAndCjk() {
        val engine = loadAndroidHarfBuzzTextEngine()
        assertNotNull("No supported Android system font was found", engine)
        engine!!.use {
            val layout = it.layout(
                TextMeasureRequest(
                    text = "Hello 中文",
                    style = TextStyle(fontSize = 24.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            assertTrue("no text lines", layout.lines.isNotEmpty())
            assertTrue("no glyph mask", layout.mask.pixels.any { pixel -> (pixel ushr 24) != 0 })
        }
    }
}
