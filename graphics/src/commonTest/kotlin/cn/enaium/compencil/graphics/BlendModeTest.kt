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

package cn.enaium.compencil.graphics

import cn.enaium.compencil.geometry.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlendModeTest {

    @Test
    fun porterDuffModesFollowTheSourceAndDestinationAlpha() {
        val halfRed = Color.fromArgb(0x80FF0000.toInt())
        assertEquals(0, ColorFilter.tint(Color.Blue, BlendMode.Clear).apply(halfRed).toArgb())
        assertEquals(halfRed.toArgb(), ColorFilter.tint(Color.Blue, BlendMode.Dst).apply(halfRed).toArgb())
        assertEquals(0x800000FF.toInt(), ColorFilter.tint(Color.Blue, BlendMode.SrcIn).apply(halfRed).toArgb())
        val opaqueRed = Color.fromArgb(0xFFFF0000.toInt())
        assertEquals(0xFF0000FF.toInt(), ColorFilter.tint(Color.Blue, BlendMode.SrcOver).apply(opaqueRed).toArgb())
        assertEquals(0x400000FF, ColorFilter.tint(Color.Blue, BlendMode.SrcOut).apply(halfRed).toArgb())
    }

    @Test
    fun separableAndNonSeparableModesProduceOpaqueColors() {
        val backdrop = Color.fromArgb(0xFF804020.toInt())
        val source = Color.fromArgb(0xFF2060C0.toInt())
        val modes = listOf(
            BlendMode.Multiply,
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
            BlendMode.Hue,
            BlendMode.Saturation,
            BlendMode.Color,
            BlendMode.Luminosity,
        )
        for (mode in modes) {
            val result = ColorFilter.tint(source, mode).apply(backdrop)
            assertEquals(255, result.alpha, "$mode lost alpha")
        }
        assertTrue(BlendMode.entries.size >= 29)
    }
}
