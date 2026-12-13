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

import cn.enaium.compencil.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PathOperationTest {

    private fun rectangle(left: Float, top: Float, right: Float, bottom: Float): Path =
        Path().addRect(Rect(left, top, right, bottom))

    @Test
    fun unionAndIntersectionUseExactOverlapBounds() {
        val first = rectangle(0f, 0f, 10f, 10f)
        val second = rectangle(5f, 0f, 15f, 10f)

        val union = Path()
        assertTrue(union.op(first, second, PathOperation.Union))
        assertEquals(Rect(0f, 0f, 15f, 10f), union.bounds())
        assertTrue(contains(union, 2f, 5f))
        assertTrue(contains(union, 7f, 5f))
        assertTrue(contains(union, 12f, 5f))

        val intersection = Path()
        assertTrue(intersection.op(first, second, PathOperation.Intersect))
        assertEquals(Rect(5f, 0f, 10f, 10f), intersection.bounds())
        assertFalse(contains(intersection, 2f, 5f))
        assertTrue(contains(intersection, 7f, 5f))
        assertFalse(contains(intersection, 12f, 5f))
    }

    @Test
    fun differenceAndXorProduceExpectedRegions() {
        val first = rectangle(0f, 0f, 10f, 10f)
        val second = rectangle(5f, 0f, 15f, 10f)

        val difference = Path()
        assertTrue(difference.op(first, second, PathOperation.Difference))
        assertEquals(Rect(0f, 0f, 5f, 10f), difference.bounds())
        assertTrue(contains(difference, 2f, 5f))
        assertFalse(contains(difference, 7f, 5f))

        val xor = Path()
        assertTrue(xor.op(first, second, PathOperation.Xor))
        assertEquals(Rect(0f, 0f, 15f, 10f), xor.bounds())
        assertTrue(contains(xor, 2f, 5f))
        assertFalse(contains(xor, 7f, 5f))
        assertTrue(contains(xor, 12f, 5f))
    }

    private fun contains(path: Path, x: Float, y: Float): Boolean {
        var winding = 0
        for (contour in path.flatten()) {
            for (index in 0 until contour.size - 3 step 2) {
                val x0 = contour[index]
                val y0 = contour[index + 1]
                val x1 = contour[index + 2]
                val y1 = contour[index + 3]
                if ((y0 > y) == (y1 > y)) continue
                val crossing = x0 + (x1 - x0) * (y - y0) / (y1 - y0)
                if (crossing > x) winding += if (y1 > y0) 1 else -1
            }
        }
        return winding != 0
    }

    @Test
    fun evenOddHolesSurviveBooleanOperations() {
        val outer = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, 10f, 10f))
            addRect(Rect(3f, 3f, 7f, 7f))
        }
        val result = Path()
        assertTrue(result.op(outer, Path(), PathOperation.Union))
        assertTrue(contains(result, 1f, 1f))
        assertFalse(contains(result, 5f, 5f))
    }

    @Test
    fun emptyIntersectionsClearTheDestination() {
        val destination = rectangle(0f, 0f, 2f, 2f)
        assertFalse(destination.op(rectangle(0f, 0f, 1f, 1f), rectangle(5f, 5f, 6f, 6f), PathOperation.Intersect))
        assertTrue(destination.isEmpty)
    }
}
