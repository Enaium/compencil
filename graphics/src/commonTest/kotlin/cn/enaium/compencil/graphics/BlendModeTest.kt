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

    @Test
    fun compositeBlendMatchesPorterDuffAndSeparableFormulas() {
        val backdrop = Color.fromArgb(0xFF804020.toInt())
        val source = Color.fromArgb(0xFF2060C0.toInt())
        assertEquals(0, compositeBlend(source, backdrop, BlendMode.Clear).alpha)
        assertEquals(backdrop.toArgb(), compositeBlend(source, backdrop, BlendMode.Dst).toArgb())
        assertEquals(source.toArgb(), compositeBlend(source, backdrop, BlendMode.Src).toArgb())
        assertEquals(source.toArgb(), compositeBlend(source, backdrop, BlendMode.SrcOver).toArgb())

        val multiply = compositeBlend(source, backdrop, BlendMode.Multiply)
        assertEquals((0x20 * 0x80 / 255), multiply.red)
        assertEquals((0x60 * 0x40 / 255), multiply.green)
        assertEquals((0xC0 * 0x20 / 255), multiply.blue)
        assertEquals(255, multiply.alpha)

        val screen = compositeBlend(source, backdrop, BlendMode.Screen)
        assertEquals(255 - (255 - 0x20) * (255 - 0x80) / 255, screen.red)
        assertEquals(255 - (255 - 0x60) * (255 - 0x40) / 255, screen.green)
        assertEquals(255 - (255 - 0xC0) * (255 - 0x20) / 255, screen.blue)

        val difference = compositeBlend(source, backdrop, BlendMode.Difference)
        assertEquals(kotlin.math.abs(0x20 - 0x80), difference.red)

        val halfSource = Color.fromArgb(0x80FF0000.toInt())
        val dstOver = compositeBlend(halfSource, Color.Blue, BlendMode.DstOver)
        assertTrue(dstOver.blue > 200, "DstOver should keep the opaque backdrop visible: $dstOver")
        val xor = compositeBlend(halfSource, Color.fromArgb(0x800000FF.toInt()), BlendMode.Xor)
        assertTrue(xor.alpha in 126..128, "XOR of two half-transparent sources should stay half transparent: $xor")
    }

    @Test
    fun compositeBlendCoverageInterpolatesTowardBackdrop() {
        val backdrop = Color.Red
        val source = Color.Blue
        val full = compositeBlend(source, backdrop, BlendMode.Src, coverage = 1f)
        assertEquals(source, full)
        val half = compositeBlend(source, backdrop, BlendMode.Src, coverage = 0.5f)
        assertEquals(255, half.alpha)
        assertEquals(128, half.red)
        assertEquals(128, half.blue)
        assertEquals(backdrop, compositeBlend(source, backdrop, BlendMode.Clear, coverage = 0f))
    }

    @Test
    fun nonSeparableModesKeepOpaqueAlphaAndDifferFromSourceOver() {
        val backdrop = Color.fromArgb(0xFF336699.toInt())
        val source = Color.fromArgb(0xFFCC6622.toInt())
        val luminosity = compositeBlend(source, backdrop, BlendMode.Luminosity)
        val hue = compositeBlend(source, backdrop, BlendMode.Hue)
        assertEquals(255, luminosity.alpha)
        assertEquals(255, hue.alpha)
        assertTrue(luminosity.toArgb() != source.toArgb() && luminosity.toArgb() != backdrop.toArgb())
    }
}
