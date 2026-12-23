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

class ImageFilterTest {

    @Test
    fun blurPreservesDimensionsAndOpaqueColor() {
        val image = ImageBitmap(5, 5, IntArray(25) { Color.Red.toArgb() })
        val blurred = image.filtered(ImageFilter.blur(1f))
        assertEquals(5, blurred.width)
        assertEquals(5, blurred.height)
        assertEquals(Color.Red.toArgb(), blurred.pixels[2 * 5 + 2])
    }

    @Test
    fun colorFilterWrapperAppliesTint() {
        val image = ImageBitmap(1, 1, intArrayOf(Color.Red.toArgb()))
        val filtered = image.filtered(ImageFilter.color(ColorFilter.tint(Color.Blue)))
        assertEquals(Color.Blue.toArgb(), filtered.pixels[0])
    }

    @Test
    fun zeroSigmaReturnsAnIndependentCopy() {
        val image = ImageBitmap(1, 1, intArrayOf(Color.Green.toArgb()))
        val filtered = image.filtered(ImageFilter.blur(0f))
        assertEquals(Color.Green.toArgb(), filtered.pixels[0])
        assertEquals(false, filtered === image)
    }

    @Test
    fun offsetTranslatesAndClipsPixels() {
        val image = ImageBitmap(3, 3, intArrayOf(
            0, 0, 0,
            0, Color.Red.toArgb(), 0,
            0, 0, 0,
        ))
        val shifted = image.filtered(ImageFilter.offset(1f, 0f))
        assertEquals(Color.Red.toArgb(), shifted.pixels[1 * 3 + 2])
        assertEquals(0, shifted.pixels[1 * 3 + 1])
        assertEquals(0, shifted.pixels[1 * 3 + 0])
        val outside = image.filtered(ImageFilter.offset(3f, 0f))
        assertEquals(0, outside.pixels.count { it != 0 })
        val fractional = image.filtered(ImageFilter.offset(0.5f, 0f))
        val left = Color.fromArgb(fractional.pixels[1 * 3 + 1])
        val right = Color.fromArgb(fractional.pixels[1 * 3 + 2])
        assertTrue(left.alpha in 120..135 && right.alpha in 120..135)
        assertEquals(255, left.red)
        assertEquals(255, right.red)
    }

    @Test
    fun chainAppliesInnerFilterBeforeOuterFilter() {
        val image = ImageBitmap(3, 3, intArrayOf(
            0, 0, 0,
            0, Color.Red.toArgb(), 0,
            0, 0, 0,
        ))
        val chained = image.filtered(
            ImageFilter.chain(
                outer = ImageFilter.offset(0f, 1f),
                inner = ImageFilter.offset(1f, 0f),
            ),
        )
        assertEquals(Color.Red.toArgb(), chained.pixels[2 * 3 + 2])
        val tinted = image.filtered(
            ImageFilter.chain(
                outer = ImageFilter.color(ColorFilter.tint(Color.Blue)),
                inner = ImageFilter.offset(1f, 0f),
            ),
        )
        assertEquals(Color.Blue.toArgb(), tinted.pixels[1 * 3 + 2])
        assertEquals(ImageFilter.offset(1f, 2f), ImageFilter.offset(1f, 2f))
        assertEquals(
            ImageFilter.chain(ImageFilter.offset(1f, 0f), ImageFilter.blur(1f)),
            ImageFilter.chain(ImageFilter.offset(1f, 0f), ImageFilter.blur(1f)),
        )
    }
}
