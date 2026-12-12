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
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.thorvg.ThorVG
import cn.enaium.thorvg.TvgText
import cn.enaium.thorvg.require
import java.io.File
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ThorVgTextEngineTest {

    @Test
    fun advancesAndBaselinesIncludeWhitespaceAndPreservePaintOrigin() = withFont { engine ->
        val style = TextStyle(fontSize = 24.sp, lineHeight = 48.sp, decoration = TextDecoration.Underline)
        val request = request("g", style)
        val glyph = engine.layout(request)
        val spaces = engine.measureAdvance(request.copy(text = "  "))
        val padded = engine.layout(request.copy(text = "  g  "))
        assertTrue(spaces > 0f)
        assertEquals(engine.measureAdvance(request) + 2 * spaces, engine.measureAdvance(request.copy(text = "  g  ")), 0.02f)
        assertEquals(engine.measureAdvance(request.copy(text = "  g  ")).roundToInt(), padded.lines.single().width)
        fun firstInkX(mask: ImageBitmap): Int =
            (0 until mask.width).first { x -> (0 until mask.height).any { y -> mask.pixel(x, y) ushr 24 != 0 } }
        assertEquals(spaces, (firstInkX(padded.mask) - firstInkX(glyph.mask)).toFloat(), 1f)
        val rows = (0 until glyph.mask.height).filter { y -> (0 until glyph.mask.width).any { x -> glyph.mask.pixel(x, y) ushr 24 != 0 } }
        assertTrue(rows.first() > 0)
        assertTrue(rows.first() < glyph.baseline && rows.last() >= glyph.baseline)
        assertEquals(48, glyph.lineHeight)
        val aligned = engine.layout(request.copy(text = "  g  ", maxWidth = 200, style = style.copy(textAlign = TextAlign.Center)))
        assertEquals((200 - aligned.lines.single().width) / 2, aligned.lines.single().left)
        assertEquals(aligned.lines.single().left, firstInkX(aligned.mask) - firstInkX(padded.mask))
        val tracked = request.copy(text = "AVA", style = style.copy(letterSpacing = 2.sp))
        assertEquals(engine.measureAdvance(request.copy(text = "AVA")) + 4f, engine.measureAdvance(tracked), 0.02f)
        assertTrue(engine.layout(tracked).mask.pixels.any { it ushr 24 != 0 })
    }

    @Test
    fun wrapsAndEllipsizesWithSourceRangesAndBlankLines() = withFont { engine ->
        val request = request("Aa Aa\r\n\nAa\n")
        val width = ceil(engine.measureAdvance(request.copy(text = "Aa "))).toInt()
        val layout = engine.layout(request.copy(maxWidth = width))
        assertEquals(listOf("Aa ", "Aa", "", "Aa", ""), layout.lines.map { it.text })
        assertEquals(listOf(0, 3, 7, 8, 11), layout.lines.map { it.sourceStart })
        assertEquals(listOf(3, 5, 7, 10, 11), layout.lines.map { it.sourceEnd })
        layout.lines.forEachIndexed { index, line ->
            assertEquals(request.text.substring(line.sourceStart, line.sourceEnd), line.text)
            assertEquals(layout.baseline + index * layout.lineHeight, line.baseline)
            assertEquals(engine.measureAdvance(request.copy(text = line.text)).roundToInt(), line.width)
        }
        val capped = engine.layout(request.copy(maxWidth = width, maxHeight = layout.lineHeight,
            style = request.style.copy(overflow = TextOverflow.Ellipsis)))
        val last = capped.lines.single()
        assertTrue(last.text.endsWith("…"))
        assertEquals(request.text.substring(last.sourceStart, last.sourceEnd), last.text.dropLast(1))
        assertTrue(last.width <= width)
        val empty = engine.layout(request.copy(text = ""))
        assertEquals(0, empty.lines.single().width)
        assertEquals(0, empty.lines.single().sourceEnd)
        assertTrue(empty.lineHeight > 0)
        assertFalse(empty.mask.pixels.any { it ushr 24 != 0 })
        assertEquals(0, engine.layout(request.copy(maxWidth = 0, maxHeight = 0)).height)
        assertEquals(0, engine.layout(request.copy(maxWidth = 0)).width)
        val ellipsisWidth = ceil(engine.measureAdvance(request.copy(text = "a lon…"))).toInt()
        val partialWord = engine.layout(request.copy(text = "a longword after", maxWidth = ellipsisWidth,
            style = request.style.copy(maxLines = 1, overflow = TextOverflow.Ellipsis))).lines.single()
        assertEquals("a lon…", partialWord.text)
        assertEquals(5, partialWord.sourceEnd)
    }

    @Test
    fun paintsLongUnboundedRunsAndAlignsRightToLeftLines() = withFont { engine ->
        val long = engine.layout(request("W".repeat(256)))
        assertTrue(long.width > 4096)
        assertTrue((4096 until long.mask.width).any { x -> (0 until long.mask.height).any { y -> long.mask.pixel(x, y) ushr 24 != 0 } })
        val layout = engine.layout(request("中文\nאבג").copy(maxWidth = 160, layoutDirection = LayoutDirection.Rtl))
        assertEquals(listOf("中文", "אבג"), layout.lines.map { it.text })
        for (line in layout.lines) {
            assertEquals(160, line.left + line.width)
            assertTrue(line.width > 0)
            assertTrue((line.top until minOf(layout.mask.height, line.top + layout.lineHeight)).any { y ->
                (line.left until layout.mask.width).any { x -> layout.mask.pixel(x, y) ushr 24 != 0 }
            })
        }
    }

    @Test
    fun independentFontsWithSamePublicNameKeepDistinctMetrics() = withFont { proportional ->
        val mono = fixture("/System/Library/Fonts/Supplemental/Courier New.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf", "C:/Windows/Fonts/cour.ttf")
        val request = request("iiii")
        val narrow = proportional.measureAdvance(request)
        ThorVgTextEngine(mono.readBytes(), "test-font").use { fixed ->
            assertTrue(narrow < fixed.measureAdvance(request))
            assertEquals(fixed.measureAdvance(request), fixed.measureAdvance(request.copy(text = "WWWW")), 0.02f)
            assertEquals(narrow, proportional.measureAdvance(request))
            val metrics = ThorVG.use {
                ThorVG.loadFontData("test-mono-native-metrics", mono.readBytes()).require("load test face")
                TvgText().use { paint ->
                    paint.setFont("test-mono-native-metrics").require("select test face")
                    paint.setSize(18f).require("set 24px size in points")
                    paint.metrics
                }
            }
            val layout = fixed.layout(request)
            assertEquals(metrics.advance.roundToInt(), layout.lineHeight)
            assertEquals((metrics.ascent + (layout.lineHeight - metrics.advance) / 2f).roundToInt(), layout.baseline)
            fixed.close()
            fixed.close()
            assertFailsWith<IllegalStateException> { fixed.layout(request) }
            assertTrue(layout.mask.pixels.any { it ushr 24 != 0 })
        }
        assertEquals(narrow, proportional.measureAdvance(request))
    }

    @Test
    fun desktopLoaderTriesAnotherFaceAfterARejectedFont() {
        val mono = fixture("/System/Library/Fonts/Supplemental/Courier New.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf", "C:/Windows/Fonts/cour.ttf")
        val engine = loadDesktopFont("Windows 11", "D:/Windows") { path ->
            when (path) {
                "D:/Windows/Fonts/arial.ttf" -> ByteArray(128)
                "D:/Windows/Fonts/segoeui.ttf" -> mono.readBytes()
                else -> null
            }
        }
        requireNotNull(engine).use {
            val advance = it.measureAdvance(request("iiii"))
            assertTrue(advance > 0f)
            assertEquals(advance, it.measureAdvance(request("WWWW")), 0.02f)
        }
        assertEquals(null, loadDesktopFont("Linux", null) { null })
    }

    private fun request(text: String, style: TextStyle = TextStyle(fontSize = 24.sp)) =
        TextMeasureRequest(text, style, Int.MAX_VALUE, Int.MAX_VALUE, Density.Default, LayoutDirection.Ltr)

    private fun withFont(test: (ThorVgTextEngine) -> Unit) {
        val font = fixture("/System/Library/Fonts/Supplemental/Arial Unicode.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "C:/Windows/Fonts/arial.ttf")
        ThorVgTextEngine(font.readBytes(), "test-font").use(test)
    }

    private fun fixture(vararg paths: String): File {
        val file = paths.map(::File).firstOrNull { it.isFile }
        assumeTrue(file != null, "Install one of the test fonts: ${paths.joinToString()}")
        return requireNotNull(file)
    }
}
