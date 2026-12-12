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

class StrokeOutlineTest {

    @Test
    fun openLineProducesRoundCappedOutline() {
        val path = Path().apply {
            moveTo(1f, 2f)
            lineTo(9f, 2f)
        }
        val outline = path.strokeOutline(Stroke(2f, cap = StrokeCap.Round))
        assertFalse(outline.isEmpty)
        val bounds = outline.bounds()
        assertTrue(bounds.left <= 0f)
        assertTrue(bounds.right >= 10f)
        assertTrue(bounds.top <= 1f)
        assertTrue(bounds.bottom >= 3f)
    }

    @Test
    fun closedCircleStrokeStaysClosed() {
        val path = Path().addCircle(Offset(5f, 5f), 3f)
        val outline = path.strokeOutline(Stroke(1f, join = StrokeJoin.Round))
        assertFalse(outline.isEmpty)
        val bounds = outline.bounds()
        assertTrue(bounds.left < 3.6f)
        assertTrue(bounds.right > 6.4f)
    }

    @Test
    fun trimKeepsRequestedEndpoints() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(10f, 0f)
        }
        val trimmed = path.trimPath(0.2f, 0.6f).flatten().single()
        assertEquals(2f, trimmed.first())
        assertEquals(6f, trimmed[trimmed.size - 2])
    }

    @Test
    fun trimCanEndAtTheFullPathLength() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(10f, 0f)
        }
        val trimmed = path.trimPath(0.75f, 1f).flatten().single()
        assertEquals(7.5f, trimmed.first())
        assertEquals(10f, trimmed[trimmed.size - 2])
    }

    @Test
    fun dashPatternSplitsContours() {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(20f, 0f)
        }
        val outline = path.strokeOutline(
            Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
            ),
        )
        assertTrue(outline.flatten().size >= 2)
    }
}
