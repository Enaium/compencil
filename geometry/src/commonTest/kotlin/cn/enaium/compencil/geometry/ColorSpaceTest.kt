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

package cn.enaium.compencil.geometry

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ColorSpaceTest {

    @Test
    fun legacySrgbValuesRemainBitCompatible() {
        val packed = Color(0xFF336699u)
        val fromArgb = Color.fromArgb(0xFF336699.toInt())
        val parsed = Color.parse("#336699")
        assertEquals(ColorSpace.Srgb, packed.colorSpace)
        assertEquals(packed, fromArgb)
        assertEquals(packed, parsed)
        assertEquals(0xFF336699.toInt(), parsed.toArgb())
        assertEquals(0uL, parsed.value shr 32)
        assertEquals("Color(#ff336699)", parsed.toString())
        assertEquals(255, parsed.alpha)
        assertEquals(0x33, parsed.red)
        assertEquals(0x66, parsed.green)
        assertEquals(0x99, parsed.blue)
    }

    @Test
    fun wideGamutColorCarriesSpaceMetadataWithoutChangingChannels() {
        val p3Red = Color.fromArgb(alpha = 255, red = 255, green = 0, blue = 0, colorSpace = ColorSpace.DisplayP3)
        assertEquals(ColorSpace.DisplayP3, p3Red.colorSpace)
        assertEquals(255, p3Red.red)
        assertEquals(0, p3Red.green)
        assertEquals(0, p3Red.blue)
        assertEquals(Color.Red.toArgb(), p3Red.toArgb())
        assertNotEquals(Color.Red, p3Red)
        assertEquals(ColorSpace.DisplayP3, p3Red.copy(green = 10).colorSpace)
        assertEquals(ColorSpace.LinearSrgb, p3Red.withAlpha(128).convert(ColorSpace.LinearSrgb).colorSpace)
        assertTrue(p3Red.toString().contains("DisplayP3"))
    }

    @Test
    fun srgbLinearRoundTripStaysWithinQuantization() {
        val samples = listOf(
            Color.fromArgb(0xFF000000.toInt()),
            Color.fromArgb(0xFF336699.toInt()),
            Color.fromArgb(0xFF808080.toInt()),
            Color.fromArgb(0xFFFEDCBA.toInt()),
            Color.fromArgb(0x80112233.toInt()),
        )
        for (color in samples) {
            val roundTrip = color.convert(ColorSpace.LinearSrgb).convert(ColorSpace.Srgb)
            assertEquals(ColorSpace.Srgb, roundTrip.colorSpace)
            // 8-bit linear storage quantizes dark sRGB values coarsely.
            assertChannelClose(color, roundTrip, tolerance = 5)
        }
        val midGrayLinear = Color.fromArgb(0xFF808080.toInt()).convert(ColorSpace.LinearSrgb)
        assertTrue(midGrayLinear.red in 54..56, "linear mid gray was ${midGrayLinear.red}")
        assertEquals(ColorSpace.LinearSrgb, midGrayLinear.colorSpace)
    }

    @Test
    fun p3ConversionsKeepInGamutColorsAndMapPurePrimaries() {
        val srgba = Color.fromArgb(0xFF4080C0.toInt())
        val p3 = srgba.convert(ColorSpace.DisplayP3)
        assertEquals(ColorSpace.DisplayP3, p3.colorSpace)
        val back = p3.convert(ColorSpace.Srgb)
        assertChannelClose(srgba, back, tolerance = 2)

        val p3Green = Color.fromArgb(255, 0, 255, 0, ColorSpace.DisplayP3).convert(ColorSpace.Srgb)
        assertEquals(ColorSpace.Srgb, p3Green.colorSpace)
        assertEquals(255, p3Green.green)
        assertEquals(0, p3Green.red)
        assertEquals(0, p3Green.blue)
    }

    @Test
    fun conversionsBetweenAllStandardSpacesRoundTrip() {
        val color = Color.fromArgb(0xFF6080A0.toInt())
        for (space in ColorSpace.standard) {
            val converted = color.convert(space)
            assertEquals(space, converted.colorSpace)
            val back = converted.convert(ColorSpace.Srgb)
            assertChannelClose(color, back, tolerance = 3)
        }
        assertEquals(color, color.convert(ColorSpace.Srgb))
    }

    @Test
    fun lerpAndCompositeHandleDifferentSpaces() {
        val p3 = Color.fromArgb(255, 0, 0, 255, ColorSpace.DisplayP3)
        val mid = lerp(Color.Red, p3, 0.5f)
        assertEquals(ColorSpace.Srgb, mid.colorSpace)
        assertEquals(255, mid.alpha)
        assertTrue(mid.red in 120..140)
        assertTrue(mid.blue in 120..135)

        val linearOverlay = Color.fromArgb(128, 0, 255, 0, ColorSpace.LinearSrgb)
        val composed = linearOverlay.compositeOver(Color.Red)
        assertEquals(ColorSpace.LinearSrgb, composed.colorSpace)
        assertTrue(composed.green > 0)
    }

    private fun assertChannelClose(expected: Color, actual: Color, tolerance: Int) {
        assertEquals(expected.alpha, actual.alpha)
        assertTrue(abs(expected.red - actual.red) <= tolerance, "red ${expected.red} vs ${actual.red}")
        assertTrue(abs(expected.green - actual.green) <= tolerance, "green ${expected.green} vs ${actual.green}")
        assertTrue(abs(expected.blue - actual.blue) <= tolerance, "blue ${expected.blue} vs ${actual.blue}")
    }
}
