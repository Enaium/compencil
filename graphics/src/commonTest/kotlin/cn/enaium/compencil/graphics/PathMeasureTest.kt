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

import cn.enaium.compencil.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PathMeasureTest {

    @Test
    fun lineMeasureReturnsLengthPositionAndTangent() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(10f, 0f)
            lineTo(10f, 10f)
        }
        val measure = PathMeasure()
        assertTrue(measure.setPath(path, forceClosed = false))
        assertEquals(20f, measure.length)
        assertEquals(Offset(5f, 0f), measure.getPosition(5f))
        assertEquals(Offset(10f, 5f), measure.getPosition(15f))
        assertEquals(Offset(1f, 0f), measure.getTangent(5f))
        assertEquals(Offset(0f, 1f), measure.getTangent(15f))
    }

    @Test
    fun segmentExtractsMiddleOfAPolyline() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(10f, 0f)
            lineTo(10f, 10f)
        }
        val measure = PathMeasure().apply { setPath(path, forceClosed = false) }
        val segment = Path()
        assertTrue(measure.getSegment(5f, 15f, segment))
        assertEquals(10f, segment.bounds().width + segment.bounds().height)
        val empty = Path()
        assertFalse(measure.getSegment(15f, 5f, empty))
    }

    @Test
    fun nextContourAdvancesTheMeasuredSubpath() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(4f, 0f)
            moveTo(0f, 10f)
            lineTo(0f, 13f)
        }
        val measure = PathMeasure().apply { assertTrue(setPath(path, forceClosed = false)) }
        assertEquals(4f, measure.length)
        assertTrue(measure.nextContour())
        assertEquals(3f, measure.length)
        assertFalse(measure.nextContour())
    }
}
