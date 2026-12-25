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
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ImageBitmapMetadataTest {

    @Test
    fun constructorsExposeComposeLikeMetadataDefaults() {
        val legacy = ImageBitmap(2, 2, IntArray(4))
        assertEquals(BitmapConfig.Argb8888, legacy.config)
        assertEquals(ColorSpace.Srgb, legacy.colorSpace)
        assertEquals(false, legacy.premultiplied)
        assertSame(legacy, legacy.asImageBitmap())

        val metadataOnly = ImageBitmap(4, 3, config = BitmapConfig.Rgb565, colorSpace = ColorSpace.DisplayP3)
        assertEquals(4, metadataOnly.width)
        assertEquals(3, metadataOnly.height)
        assertEquals(BitmapConfig.Rgb565, metadataOnly.config)
        assertEquals(ColorSpace.DisplayP3, metadataOnly.colorSpace)

        val pixels = intArrayOf(Color.Red.toArgb())
        val full = ImageBitmap(1, 1, pixels, BitmapConfig.Alpha8, ColorSpace.LinearSrgb, premultiplied = true)
        assertEquals(BitmapConfig.Alpha8, full.config)
        assertEquals(ColorSpace.LinearSrgb, full.colorSpace)
        assertTrue(full.premultiplied)
    }

    @Test
    fun copyAndFilterPreserveMetadata() {
        val bitmap = ImageBitmap(
            2,
            2,
            IntArray(4) { Color(0x80FF8040u).toArgb() },
            BitmapConfig.Argb8888,
            ColorSpace.DisplayP3,
            premultiplied = false,
        )
        val copy = bitmap.copy()
        assertEquals(BitmapConfig.Argb8888, copy.config)
        assertEquals(ColorSpace.DisplayP3, copy.colorSpace)
        val filtered = bitmap.filtered(ImageFilter.offset(1f, 0f))
        assertEquals(ColorSpace.DisplayP3, filtered.colorSpace)
        val tinted = bitmap.colorFiltered(ColorFilter.tint(Color.Blue))
        assertEquals(ColorSpace.DisplayP3, tinted.colorSpace)
        assertEquals(bitmap.premultiplied, tinted.premultiplied)
    }

    @Test
    fun premultipliedFilteringNormalizesAlphaEncoding() {
        val straight = ImageBitmap(2, 2, IntArray(4) { Color(0x80FF8040u).toArgb() })
        val premultiplied = straight.toPremultiplied()
        val integerOffset = premultiplied.filtered(ImageFilter.offset(1f, 0f))
        assertTrue(integerOffset.premultiplied)
        assertEquals(premultiplied.pixels[0], integerOffset.pixels[1])

        val fractionalOffset = premultiplied.filtered(ImageFilter.offset(0.5f, 0f))
        assertTrue(!fractionalOffset.premultiplied)
        val blurred = premultiplied.filtered(ImageFilter.blur(1f))
        assertTrue(!blurred.premultiplied)
        val tinted = premultiplied.colorFiltered(ColorFilter.tint(Color.Blue))
        assertTrue(!tinted.premultiplied)
        assertEquals(0x80, (tinted.pixels[0] ushr 24) and 0xFF)
        assertEquals(0xFF, tinted.pixels[0] and 0xFF)
    }

    @Test
    fun premultipliedRoundTripAndConfigConversion() {
        val straight = ImageBitmap(1, 1, intArrayOf(Color(0x80FF8040u).toArgb()))
        val premultiplied = straight.toPremultiplied()
        assertTrue(premultiplied.premultiplied)
        val p = Color.fromArgb(premultiplied.pixels[0])
        assertEquals(0x80, p.alpha)
        assertEquals(0x80, p.red)
        assertEquals(0x40, p.green)
        assertEquals(0x20, p.blue)
        val roundTrip = premultiplied.toStraight()
        assertTrue(!roundTrip.premultiplied)
        val s = Color.fromArgb(roundTrip.pixels[0])
        assertEquals(0xFF, s.red)
        assertEquals(0x80, s.green)
        assertEquals(0x40, s.blue)

        val alphaOnly = straight.convert(config = BitmapConfig.Alpha8)
        assertEquals(BitmapConfig.Alpha8, alphaOnly.config)
        assertEquals(0x80000000.toInt(), alphaOnly.pixels[0])

        val rgb565 = ImageBitmap(1, 1, intArrayOf(Color(0xFFFF0000u).toArgb()))
            .convert(config = BitmapConfig.Rgb565)
        val quantized = Color.fromArgb(rgb565.pixels[0])
        assertEquals(0xFF, quantized.alpha)
        assertTrue(quantized.red >= 245)
        assertEquals(0, quantized.green)
        assertEquals(0, quantized.blue)
    }
}
