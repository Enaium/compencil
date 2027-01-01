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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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

import cn.enaium.compencil.graphics.BlendMode
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorGlyphPaintTest {
    @Test
    fun mapsAllColrCompositeModes() {
        val expected = listOf(
            BlendMode.Clear,
            BlendMode.Src,
            BlendMode.SrcOver,
            BlendMode.SrcIn,
            BlendMode.SrcOut,
            BlendMode.SrcAtop,
            BlendMode.Xor,
            BlendMode.Plus,
            BlendMode.Screen,
            BlendMode.Overlay,
            BlendMode.Darken,
            BlendMode.Lighten,
            BlendMode.ColorDodge,
            BlendMode.ColorBurn,
            BlendMode.HardLight,
            BlendMode.SoftLight,
            BlendMode.Difference,
            BlendMode.Exclusion,
            BlendMode.Multiply,
            BlendMode.Hue,
            BlendMode.Saturation,
            BlendMode.Color,
            BlendMode.Luminosity,
        )
        for ((mode, blendMode) in expected.withIndex()) {
            assertEquals(blendMode, harfBuzzCompositeBlendMode(mode), "mode=$mode")
        }
        assertEquals(BlendMode.SrcOver, harfBuzzCompositeBlendMode(-1))
        assertEquals(BlendMode.SrcOver, harfBuzzCompositeBlendMode(99))
    }
}
