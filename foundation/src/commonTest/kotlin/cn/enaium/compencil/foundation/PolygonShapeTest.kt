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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.foundation.shape.CornerRounding
import cn.enaium.compencil.foundation.shape.MorphPolygonShape
import cn.enaium.compencil.foundation.shape.PolygonShape
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertTrue

class PolygonShapeTest {

    private fun outline(shape: cn.enaium.compencil.graphics.Shape) =
        shape.createOutline(Size(100f, 100f), LayoutDirection.Ltr, Density.Default)

    @Test
    fun polygonAndStarFitTheirBounds() {
        val circle = outline(PolygonShape.circle(12))
        assertTrue(circle.bounds.width in 99f..101f)
        assertTrue(circle.bounds.height in 99f..101f)

        val rectangle = outline(PolygonShape.rectangle(CornerRounding.dp(2.dp)))
        assertTrue(rectangle.bounds.width > 0f)

        val star = outline(PolygonShape.star(5, 0.5f, CornerRounding.dp(2.dp)))
        assertTrue(star.bounds.width in 80f..101f)
        assertTrue(star.bounds.height in 80f..101f)
    }

    @Test
    fun polygonTransformsAndCopiesAreIndependent() {
        val shape = PolygonShape.regularPolygon(6)
        val before = outline(shape).bounds
        val copy = shape.copy()
        shape.transform { translate(10f, 4f) }
        val after = outline(shape).bounds
        assertTrue(after.left > before.left)
        assertTrue(outline(copy).bounds.left == before.left)
        assertTrue(outline(PolygonShape.pillStar(6)).bounds.width > 0f)
    }

    @Test
    fun morphPolygonResolvesIntermediateOutline() {
        val morph = MorphPolygonShape(PolygonShape.circle(8), PolygonShape.star(5)) { 0.5f }
        val result = outline(morph)
        assertTrue(result.bounds.width > 0f)
        assertTrue(result.bounds.height > 0f)
    }
}
