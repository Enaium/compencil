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

package cn.enaium.compencil.graphics.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BitmapTextEngineTest {

    private val measurer = TextMeasurer(BitmapTextEngine)

    @Test
    fun unsupportedGlyphsRenderDeterministicReplacementInsteadOfQuestionMark() {
        val style = TextStyle(fontSize = 16.sp)
        val unknown = measurer.measure("😀", style)
        val question = measurer.measure("?", style)
        val ellipsis = measurer.measure("…", style)

        assertFalse(unknown.mask.pixels.contentEquals(question.mask.pixels), "missing glyph reused the question mark")
        assertTrue(unknown.mask.pixels.any { it ushr 24 != 0 })
        assertTrue(ellipsis.mask.pixels.any { it ushr 24 != 0 }, "ellipsis has no built-in bitmap glyph")
        assertFalse(ellipsis.mask.pixels.contentEquals(unknown.mask.pixels))

        val again = measurer.measure("😀", style)
        assertTrue(unknown.mask.pixels.contentEquals(again.mask.pixels), "fallback rasterization is not deterministic")

        fun firstOccupiedRow(image: cn.enaium.compencil.graphics.ImageBitmap): Int =
            (0 until image.height).first { y ->
                (0 until image.width).any { x -> (image.pixel(x, y) ushr 24) != 0 }
            }
        assertEquals((unknown.height - 16) / 2, firstOccupiedRow(unknown.mask), "replacement tofu should touch the glyph top")
        assertTrue(firstOccupiedRow(ellipsis.mask) > 10, "ellipsis dots should sit near the baseline")
    }

    @Test
    fun fontSynthesisNoneSuppressesSyntheticWeightAndSlant() {
        val normal = measurer.measure("a", TextStyle(fontSize = 16.sp))
        val bold = measurer.measure("a", TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold))
        val italic = measurer.measure("a", TextStyle(fontSize = 16.sp, fontStyle = FontStyle.Italic))
        assertFalse(normal.mask.pixels.contentEquals(bold.mask.pixels))
        assertFalse(normal.mask.pixels.contentEquals(italic.mask.pixels))

        val noWeight = measurer.measure(
            "a",
            TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.None),
        )
        val noStyle = measurer.measure(
            "a",
            TextStyle(fontSize = 16.sp, fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.None),
        )
        val weightOnly = measurer.measure(
            "a",
            TextStyle(fontSize = 16.sp, fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.Weight),
        )
        val styleOnly = measurer.measure(
            "a",
            TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.Style),
        )
        assertTrue(normal.mask.pixels.contentEquals(noWeight.mask.pixels))
        assertTrue(normal.mask.pixels.contentEquals(noStyle.mask.pixels))
        assertTrue(normal.mask.pixels.contentEquals(weightOnly.mask.pixels))
        assertTrue(normal.mask.pixels.contentEquals(styleOnly.mask.pixels))
    }

    @Test
    fun letterSpacingAndLineHeightStayConsistentAcrossLayoutAndAdvance() {
        val base = TextStyle(fontSize = 16.sp)
        val tracked = TextStyle(fontSize = 16.sp, letterSpacing = 2.sp, lineHeight = 40.sp)
        assertEquals(33f, measurer.measureAdvance("abc", base))
        assertEquals(37f, measurer.measureAdvance("abc", tracked))
        val layout = measurer.measure("abc", tracked)
        assertEquals(1, layout.lineCount)
        assertEquals(37, layout.lines.single().width)
        assertEquals(40, layout.lineHeight)
        assertEquals(40, layout.height)
        assertEquals(0f, layout.getHorizontalPosition(0, true))
        assertEquals(37f, layout.getHorizontalPosition(3, true))
    }

    @Test
    fun fontFamiliesFallBackToTheBuiltInBitmapFace() {
        val default = measurer.measure(
            "abc",
            TextStyle(fontSize = 16.sp),
        )
        val families = listOf(
            FontFamily.SansSerif,
            FontFamily.Serif,
            FontFamily.Monospace,
            FontFamily.Cursive,
            FontFamily.Custom(listOf(Font("missing-face", data = byteArrayOf(1, 2, 3)))),
        )
        for (family in families) {
            val layout = measurer.measure("abc", TextStyle(fontSize = 16.sp, fontFamily = family))
            assertEquals(default.width, layout.width, "family $family changed metrics")
            assertEquals(default.height, layout.height, "family $family changed metrics")
            assertTrue(default.mask.pixels.contentEquals(layout.mask.pixels), "family $family changed glyphs")
        }
    }

    @Test
    fun paragraphRoundingStaysWebAndAndroidCompatible() {
        val style = TextStyle(fontSize = 16.sp, lineHeight = 20.sp)
        val layout = measurer.measure("one\ntwo\nthree", style)
        assertEquals(listOf("one", "two", "three"), layout.lines.map { it.text })
        assertEquals(listOf(0, 4, 8), layout.lines.map { it.sourceStart })
        assertEquals(listOf(3, 7, 13), layout.lines.map { it.sourceEnd })
        assertEquals(listOf(0, 20, 40), layout.lines.map { it.top })
        assertEquals(60, layout.height)
    }
}
