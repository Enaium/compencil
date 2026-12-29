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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeometryApiParityTest {

    @Test
    fun rectFactoriesAndEdgesMatchCompose() {
        assertEquals(Rect(10f, 20f, 30f, 60f), Rect(Offset(10f, 20f), Size(20f, 40f)))
        assertEquals(Rect(1f, 2f, 8f, 10f), Rect(Offset(1f, 2f), Offset(8f, 10f)))
        assertEquals(Rect(-2f, -3f, 8f, 7f), Rect(Offset(3f, 2f), 5f))
        val rect = Rect(10f, 20f, 30f, 40f)
        assertEquals(Offset(20f, 20f), rect.topCenter)
        assertEquals(Offset(10f, 30f), rect.centerLeft)
        assertEquals(Offset(30f, 30f), rect.centerRight)
        assertEquals(Offset(20f, 40f), rect.bottomCenter)
        assertEquals(Rect(5f, 15f, 35f, 45f), rect.inflate(5f))
        assertEquals(Rect(12f, 22f, 28f, 38f), rect.deflate(2f))
        assertTrue(Offset(15f, 25f) in rect)
    }

    @Test
    fun integerGeometryFactoriesAndTransformsMatchCompose() {
        assertEquals(IntRect(2, 3, 8, 11), IntRect(IntOffset(2, 3), IntSize(6, 8)))
        assertEquals(IntRect(0, 0, 10, 10), IntRect(IntOffset(5, 5), 5))
        val rect = IntRect(10, 20, 30, 40)
        assertEquals(IntOffset(10, 20), rect.topLeft)
        assertEquals(IntOffset(30, 40), rect.bottomRight)
        assertEquals(IntOffset(20, 30), rect.center)
        assertEquals(IntSize(20, 20), rect.size)
        assertEquals(IntRect(15, 25, 35, 45), rect.translate(IntOffset(5, 5)))
        assertEquals(IntRect(5, 15, 35, 45), rect.inflate(5))
        assertTrue(rect.overlaps(IntRect(25, 35, 50, 50)))
        assertFalse(rect.overlaps(IntRect(30, 20, 50, 40)))
        assertEquals(IntOffset(2, 4), IntOffset(1, 2) * 2f)
        assertEquals(IntOffset(2, 0), Offset(1.5f, 0.4f).round())
        assertTrue(rect.contains(IntOffset(10, 20)))
    }

    @Test
    fun sizeAndDpHelpersMatchCompose() {
        assertTrue(Size(0f, 10f).isEmpty())
        assertTrue(Size.Unspecified.isEmpty())
        assertEquals(Offset(5f, 7.5f), Size(10f, 15f).center)
        assertEquals(Rect(0f, 0f, 10f, 15f), Size(10f, 15f).toRect())
        assertEquals(Size(20f, 30f), 2 * Size(10f, 15f))
        assertEquals(Size(10f, 15f), Size(10f, 15f) * 1f)
        assertEquals(Dp.Hairline, Dp.Zero)
        assertTrue(!Dp.Infinity.isFinite)
        assertEquals(Dp(6f), 2 * 3.dp)
        assertEquals(Dp(6f), 2f * 3.dp)
        assertEquals(Dp(2f), 5.dp / 2.5f)
        assertEquals(2f, 6.dp / 3.dp)
        assertEquals(min(8.dp, 5.dp), 5.dp)
        assertEquals(max(8.dp, 5.dp), 8.dp)
        assertEquals(Dp(5f), 8.dp.coerceAtMost(5.dp))
        assertEquals(Dp(8f), 5.dp.coerceAtLeast(8.dp))
        assertEquals(DpSize(8.dp, 12.dp), DpSize(2.dp, 3.dp) * 4)
        assertEquals(DpOffset(5.dp, 10.dp), DpSize(10.dp, 20.dp).center)
        assertEquals(DpOffset(3.dp, 4.dp), DpOffset(1.dp, 2.dp) + DpOffset(2.dp, 2.dp))
        assertEquals(DpRect(4.dp, 3.dp, 10.dp, 11.dp), DpRect(DpOffset(4.dp, 3.dp), DpSize(6.dp, 8.dp)))
        val density = Density(2f, 1.5f)
        with(density) {
            assertEquals(Size(10f, 20f), DpSize(5.dp, 10.dp).toSize())
            assertEquals(DpSize(5.dp, 10.dp), Size(10f, 20f).toDpSize())
            assertEquals(Rect(4f, 6f, 12f, 16f), DpRect(2.dp, 3.dp, 6.dp, 8.dp).toRect())
            assertEquals(Sp(2f), 6.toSp())
        }
    }

    @Test
    fun colorFactoriesAndConstantsMatchCompose() {
        assertEquals(Color.Red, Color(0xFFFF0000))
        assertEquals(Color.Red, Color(0xFFFF0000.toInt()))
        assertEquals(Color.Red, Color(255, 0, 0))
        assertEquals(Color.Red, Color(1f, 0f, 0f))
        assertEquals(Color(0xFF444444u), Color.DarkGray)
        assertEquals(Color(0xFF888888u), Color.Gray)
        assertEquals(Color(0xFFCCCCCCu), Color.LightGray)
        val alignment = Alignment(0.5f, -0.25f)
        assertEquals(0.5f, alignment.horizontalBias)
        assertEquals(-0.25f, alignment.verticalBias)
    }

    @Test
    fun alignmentValueEqualityMatchesCompose() {
        assertEquals(Alignment.Center, Alignment(0f, 0f))
        assertEquals(Alignment.BottomEnd, Alignment(1f, 1f))
    }

    @Test
    fun densityValueEqualityMatchesCompose() {
        assertEquals(Density(2f, 1.5f), Density(2f, 1.5f))
        assertEquals(Density.Default, Density(1f, 1f))
        assertTrue(Density(2f) != Density(3f))
        assertTrue(Density(2f, 1f) != Density(2f, 1.5f))
    }
}
