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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CanvasTextBrowserTest {
    private val measure = TextMeasurer(CanvasTextEngine())

    @Test
    fun chineseGetsRealGlyphCoverageAndComplexClustersWrapAsUnits() {
        val first = measure.measure("铅")
        val second = measure.measure("笔")
        assertTrue(first.mask.pixels.any { it ushr 24 > 0 })
        assertFalse(first.mask.pixels.contentEquals(second.mask.pixels))
        assertFalse(first.mask.pixels.contentEquals(measure.measure("?").mask.pixels))
        val layout = measure.measure("e\u0301👩‍💻\n𠮷", maxWidth = 1)
        assertEquals(listOf("e\u0301", "👩‍💻", "𠮷"), layout.lines.map { it.text })
        assertEquals(listOf(0 to 2, 2 to 7, 8 to 10), layout.lines.map { it.sourceStart to it.sourceEnd })
    }

    @Test
    fun clippedLinesRespectBaselinesEllipsisAndRtlStart() {
        val style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val rtl = TextMeasurer(CanvasTextEngine(), Density.Default, LayoutDirection.Rtl)
        val layout = rtl.measure("ألف\nباء\nجيم", style, maxWidth = 110, maxHeight = 40)
        assertEquals(40, layout.height)
        assertEquals(2, layout.lines.size)
        assertTrue(layout.lines.last().text.endsWith("…"))
        assertEquals(4 to 7, layout.lines.last().let { it.sourceStart to it.sourceEnd })
        assertEquals(20, layout.lines.last().baseline - layout.lines.first().baseline)
        for (line in layout.lines) assertEquals(110, line.left + line.width)
        assertEquals(0, rtl.measure("foo", maxWidth = 0, maxHeight = 0).height)
    }
}
