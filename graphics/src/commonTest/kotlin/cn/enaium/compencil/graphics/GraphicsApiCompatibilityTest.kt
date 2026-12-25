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
import cn.enaium.compencil.graphics.text.PlatformTextStyle
import cn.enaium.compencil.graphics.text.TextMotion
import cn.enaium.compencil.graphics.text.TextStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GraphicsApiCompatibilityTest {

    @Test
    fun paintAndPathEffectsExposeComposeStyleSurface() {
        val paint = Paint()
        paint.style = PaintingStyle.Stroke
        paint.strokeWidth = 4f
        paint.strokeCap = StrokeCap.Round
        paint.strokeJoin = StrokeJoin.Round
        assertEquals(4f, paint.asStroke().width)
        assertEquals(StrokeCap.Round, paint.asStroke().cap)

        val corner = PathEffect.cornerPathEffect(8f)
        assertIs<PathEffect.Corner>(corner)
        val chain = PathEffect.chainPathEffect(corner, PathEffect.dashPathEffect(floatArrayOf(4f, 2f)))
        assertIs<PathEffect.Chain>(chain)
        val stamped = PathEffect.stampedPathEffect(RectangleShape, 12f)
        assertIs<PathEffect.Stamped>(stamped)
    }

    @Test
    fun textStyleCarriesPlatformHintsAndVerticesProduceTriangles() {
        val style = TextStyle(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            textMotion = TextMotion.Animated,
        )
        assertEquals(false, style.platformStyle?.includeFontPadding)
        assertEquals(TextMotion.Animated, style.textMotion)

        val vertices = Vertices(
            VertexMode.Triangles,
            positions = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(0f, 10f)),
        )
        assertEquals(1, vertices.triangles().size)
        assertEquals(listOf(0, 1, 2), vertices.triangles().first().toList())
    }

    @Test
    fun imageBitmapReadPixelsCopiesRequestedRegion() {
        val bitmap = ImageBitmap(2, 2, intArrayOf(1, 2, 3, 4))
        val out = IntArray(4)
        assertEquals(4, bitmap.readPixels(out))
        assertTrue(out.contentEquals(intArrayOf(1, 2, 3, 4)))
        val region = IntArray(1)
        assertEquals(1, bitmap.readPixels(region, startX = 1, startY = 1, width = 1, height = 1))
        assertEquals(4, region[0])
    }
}
