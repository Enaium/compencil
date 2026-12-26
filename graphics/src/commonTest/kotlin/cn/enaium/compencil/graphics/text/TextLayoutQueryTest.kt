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

import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TextLayoutQueryTest {

    private val measurer = TextMeasurer(BitmapTextEngine)

    @Test
    fun exposesLineMetricsAndRoundTripsOffsetsAndCursors() {
        val style = TextStyle(fontSize = 16.sp)
        val layout = measurer.measure("hello", style)
        val result = measurer.measureResult("hello", style)
        assertEquals(1, layout.lineCount)
        assertEquals(1, result.lineCount)
        assertEquals(layout.width, result.size.width)
        assertSame(layout.result, layout.asTextLayoutResult())
        assertEquals(0, layout.getLineForOffset(0))
        assertEquals(0, layout.getLineForOffset(4))
        assertEquals(0, layout.getLineForOffset(5))
        assertEquals(0, layout.getLineStart(0))
        assertEquals(5, layout.getLineEnd(0))
        assertEquals(5, layout.getLineEnd(0, visibleEnd = true))
        assertEquals(0f, layout.getLineLeft(0))
        assertEquals(55f, layout.getLineRight(0))
        assertEquals(5 * 11f, layout.size.width.toFloat())
        assertTrue(layout.getLineBaseline(0) > layout.getLineTop(0))
        assertTrue(layout.getLineBaseline(0) < layout.getLineBottom(0))
        assertEquals(layout.lineHeight.toFloat(), layout.getLineHeight(0))
        assertEquals(layout.getLineHeight(0), layout.getLineSize(0).height)

        val y = (layout.getLineTop(0) + layout.getLineBottom(0)) * 0.5f
        for (offset in 0..5) {
            val x = layout.getHorizontalPosition(offset, usePrimaryDirection = true)
            assertEquals(offset * 11f, x)
            assertEquals(offset, layout.getOffsetForPosition(Offset(x, y)))
            val cursor = layout.getCursorRect(offset)
            assertEquals(Rect(x, layout.getLineTop(0), x + 1f, layout.getLineBottom(0)), cursor)
            if (offset < 5) {
                val box = layout.getBoundingBox(offset)
                assertEquals(Rect(x, layout.getLineTop(0), x + 11f, layout.getLineBottom(0)), box)
            }
        }
    }

    @Test
    fun wrappedLinesReportAbsoluteRangesAndPathGeometry() {
        val style = TextStyle(fontSize = 16.sp)
        val layout = measurer.measure("hello world", style, maxWidth = 55)
        assertEquals(2, layout.lineCount)
        assertEquals(listOf("hello", "world"), layout.lines.map { it.text })
        assertEquals(0, layout.getLineStart(0))
        assertEquals(6, layout.getLineEnd(0))
        assertEquals(5, layout.getLineEnd(0, visibleEnd = true))
        assertEquals(6, layout.getLineStart(1))
        assertEquals(11, layout.getLineEnd(1))
        assertEquals(11, layout.getLineEnd(1, visibleEnd = true))
        assertEquals(0, layout.getLineForOffset(5))
        assertEquals(1, layout.getLineForOffset(6))
        assertEquals(1, layout.getLineForVerticalPosition(layout.getLineTop(1)))
        assertEquals(0, layout.getLineForVerticalPosition(layout.getLineTop(1) - 1f))
        assertEquals(layout.getLineBottom(0), layout.getLineTop(1))
        assertEquals(55f, layout.getLineRight(0))
        assertEquals(55f, layout.getLineRight(1))

        val worldStart = layout.getHorizontalPosition(6, usePrimaryDirection = true)
        assertEquals(0f, worldStart)
        val x = layout.getHorizontalPosition(8, usePrimaryDirection = true)
        assertEquals(22f, x)
        assertEquals(8, layout.getOffsetForPosition(Offset(x, layout.getLineTop(1) + 1f)))

        val firstLinePath = layout.getPathForRange(0, 5)
        assertEquals(Rect(0f, 0f, 55f, layout.getLineHeight(0)), firstLinePath.bounds())
        val bothLinesPath = layout.getSelectionPath(0, 11)
        assertEquals(Rect(0f, 0f, 55f, layout.height.toFloat()), bothLinesPath.bounds())
        assertTrue(bothLinesPath.pathNodes().isNotEmpty())
    }

    @Test
    fun ellipsisTruncatesOnGraphemeBoundariesAndReportsOverflow() {
        val ellipsisStyle = TextStyle(fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val layout = measurer.measure("hello world", ellipsisStyle, maxWidth = 55)
        val line = layout.lines.single()
        assertEquals("hell…", line.text)
        assertEquals(0, line.sourceStart)
        assertEquals(4, line.sourceEnd)
        assertEquals(55, line.width)
        assertTrue(layout.isLineEllipsized(0))
        assertEquals(4, layout.getLineEllipsisOffset(0))
        assertEquals(1, layout.getLineEllipsisCount(0))
        assertEquals(4, layout.getLineEnd(0, visibleEnd = true))
        assertEquals(11, layout.getLineEnd(0))
        assertTrue(layout.hasVisualOverflow)
        assertTrue(layout.didOverflowHeight)
        assertEquals(4, layout.lines.single().sourceEnd)

        val graphemeLayout = measurer.measure(
            "a😀b",
            TextStyle(fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis),
            maxWidth = 22,
        )
        assertEquals("a…", graphemeLayout.lines.single().text)
        assertEquals(1, graphemeLayout.lines.single().sourceEnd)
        assertTrue(graphemeLayout.isLineEllipsized(0))

        val clipped = measurer.measure(
            "hello world",
            TextStyle(fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Clip),
            maxWidth = 55,
        )
        assertEquals("hello", clipped.lines.single().text)
        assertFalse(clipped.isLineEllipsized(0))
        assertTrue(clipped.didOverflowHeight)
    }

    @Test
    fun wordBoundariesAreGraphemeSafe() {
        val layout = measurer.measure("hello world", TextStyle(fontSize = 16.sp))
        assertEquals(TextRange(0, 5), layout.getWordBoundary(0))
        assertEquals(TextRange(0, 5), layout.getWordBoundary(4))
        assertEquals(TextRange(0, 5), layout.getWordBoundary(5))
        assertEquals(TextRange(6, 11), layout.getWordBoundary(6))
        assertEquals(TextRange(6, 11), layout.getWordBoundary(11))

        val grapheme = measurer.measure("a😀 b", TextStyle(fontSize = 16.sp))
        assertEquals(TextRange(0, 1), grapheme.getWordBoundary(0))
        assertEquals(TextRange(0, 1), grapheme.getWordBoundary(1))
        assertEquals(TextRange(1, 3), grapheme.getWordBoundary(2))
        assertEquals(TextRange(3, 4), grapheme.getWordBoundary(3))
        assertEquals(TextRange(4, 5), grapheme.getWordBoundary(4))

        val multiline = measurer.measure("hello\nworld", TextStyle(fontSize = 16.sp))
        assertEquals(TextRange(0, 5), multiline.getWordBoundary(5))
        assertEquals(TextRange(6, 11), multiline.getWordBoundary(6))
    }

    @Test
    fun rtlAndCombiningClusterQueriesStayConsistent() {
        val rtlMeasurer = TextMeasurer(BitmapTextEngine, layoutDirection = LayoutDirection.Rtl)
        val rtlLayout = rtlMeasurer.measure("abc", TextStyle(fontSize = 16.sp))
        assertEquals(33f, rtlLayout.getHorizontalPosition(0, usePrimaryDirection = true))
        assertEquals(0f, rtlLayout.getHorizontalPosition(3, usePrimaryDirection = true))
        val y = rtlLayout.getLineHeight(0) * 0.5f
        for (offset in 0..3) {
            val x = rtlLayout.getHorizontalPosition(offset, usePrimaryDirection = true)
            assertEquals(offset, rtlLayout.getOffsetForPosition(Offset(x, y)))
            assertTrue(rtlLayout.isLineRtl(0))
        }

        val combining = measurer.measure("e\u0301x", TextStyle(fontSize = 16.sp))
        assertEquals(1, combining.lineCount)
        assertEquals(0f, combining.getHorizontalPosition(0, usePrimaryDirection = true))
        assertEquals(22f, combining.getHorizontalPosition(2, usePrimaryDirection = true))
        assertEquals(33f, combining.getHorizontalPosition(3, usePrimaryDirection = true))
        assertTrue(combining.getOffsetForPosition(Offset(11f, y)) != 1)

        val wrapped = measurer.measure("e\u0301e\u0301", TextStyle(fontSize = 16.sp), maxWidth = 22)
        assertEquals(listOf("e\u0301", "e\u0301"), wrapped.lines.map { it.text })
        assertEquals(0, wrapped.lines.first().sourceStart)
        assertEquals(2, wrapped.lines.first().sourceEnd)
        assertEquals(2, wrapped.lines.last().sourceStart)
        assertEquals(4, wrapped.lines.last().sourceEnd)
    }

    @Test
    fun lazyLineClustersAreComputedOnlyOnFirstQuery() {
        val clusters = listOf(listOf(TextCluster(0, 5, 0f, 55f)))
        var computations = 0
        val metadata = TextLayoutMetadata(
            sourceText = "hello",
            style = TextStyle(fontSize = 16.sp),
            maxWidth = Int.MAX_VALUE,
            maxHeight = Int.MAX_VALUE,
            isRtl = false,
            ellipsizedLines = emptySet(),
            didOverflowWidth = false,
            didOverflowHeight = false,
            lineClustersProvider = {
                computations++
                clusters
            },
        )
        assertEquals(0, computations)
        assertEquals(1, metadata.lineClusters?.size)
        assertEquals(clusters, metadata.lineClusters)
        assertEquals(1, computations)
        assertEquals(clusters, metadata.lineClusters)
        assertEquals(1, computations)
    }

    @Test
    fun fallbackQueriesWorkWithoutEngineMetadata() {
        val mask = cn.enaium.compencil.graphics.ImageBitmap.transparent(30, 10)
        val layout = TextLayout(
            width = 30,
            height = 10,
            lines = listOf(
                TextLine("ab", 0, 0, 8, 30, 0, 2),
                TextLine("cd", 0, 10, 18, 30, 3, 5),
            ),
            mask = mask,
            lineHeight = 10,
            decoration = TextDecoration.None,
            maxLineWidth = 30,
        )
        assertEquals(2, layout.lineCount)
        assertEquals(0, layout.getLineForOffset(0))
        assertEquals(1, layout.getLineForOffset(3))
        assertEquals(0, layout.getWordBoundary(0).start)
        assertTrue(layout.getSelectionPath(0, 5).pathNodes().isNotEmpty())
        val firstBox = layout.getBoundingBox(0)
        assertTrue(firstBox.width > 0f)
    }
}
