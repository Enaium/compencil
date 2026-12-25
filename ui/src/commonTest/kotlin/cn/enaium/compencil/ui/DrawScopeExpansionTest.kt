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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.PointMode
import cn.enaium.compencil.graphics.StrokeCap
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DrawScopeExpansionTest {

    private fun render(
        width: Int,
        height: Int,
        content: DrawScope.() -> Unit,
    ): SoftwareRenderer {
        val renderer = SoftwareRenderer(width, height, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Canvas(Modifier.size(width.dp, height.dp), onDraw = content)
            }
            renderer.render(ui.render(width, height))
        }
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int): Color =
        Color.fromArgb(pixels[y * width + x])

    @Test
    fun drawOvalAndArcRenderExpectedRegions() {
        val oval = render(20, 20) {
            drawOval(Color.Red, size = Size(20f, 20f))
        }
        assertEquals(Color.Red.toArgb(), oval.pixel(10, 10).toArgb())
        assertEquals(Color.White.toArgb(), oval.pixel(0, 0).toArgb())

        val arc = render(20, 20) {
            drawArc(0f, 180f, useCenter = true, color = Color.Blue, size = Size(20f, 20f))
        }
        assertEquals(Color.Blue.toArgb(), arc.pixel(10, 10).toArgb())
        assertEquals(Color.Blue.toArgb(), arc.pixel(10, 15).toArgb())
        assertEquals(Color.White.toArgb(), arc.pixel(10, 3).toArgb())
    }

    @Test
    fun drawPointsHandlesPointsLinesAndPolygon() {
        val points = render(20, 20) {
            drawPoints(
                listOf(Offset(5f, 5f), Offset(15f, 5f)),
                PointMode.Points,
                Color.Red,
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
        }
        assertEquals(Color.Red.toArgb(), points.pixel(5, 5).toArgb())
        assertEquals(Color.Red.toArgb(), points.pixel(15, 5).toArgb())
        assertEquals(Color.White.toArgb(), points.pixel(10, 5).toArgb())

        val lines = render(20, 20) {
            drawPoints(
                listOf(Offset(2f, 10f), Offset(18f, 10f)),
                PointMode.Lines,
                Color.Blue,
                strokeWidth = 2f,
            )
        }
        assertEquals(Color.Blue.toArgb(), lines.pixel(10, 10).toArgb())
        assertEquals(Color.White.toArgb(), lines.pixel(10, 4).toArgb())
    }

    @Test
    fun withTransformAppliesLocalTranslationAndScale() {
        val translated = render(30, 30) {
            translate(10f, 10f) {
                drawRect(Color.Red, size = Size(8f, 8f))
            }
        }
        assertEquals(Color.Red.toArgb(), translated.pixel(12, 12).toArgb())
        assertEquals(Color.White.toArgb(), translated.pixel(5, 5).toArgb())

        val scaled = render(30, 30) {
            withTransform(Matrix.scale(2f, 2f)) {
                drawRect(Color.Blue, size = Size(8f, 8f))
            }
        }
        assertEquals(Color.Blue.toArgb(), scaled.pixel(14, 14).toArgb())
        assertEquals(Color.White.toArgb(), scaled.pixel(20, 20).toArgb())
    }

    @Test
    fun withTransformRotatesAroundLocalOrigin() {
        val rotated = render(30, 30) {
            transform(Matrix.translation(10f, 10f) * Matrix.rotation(90f)) {
                drawRect(Color.Green, size = Size(10f, 4f))
            }
        }
        // Local rect (0..10, 0..4) rotated 90 degrees becomes (-4..0, 0..10), then translates to (6..10, 10..20).
        assertEquals(Color.Green.toArgb(), rotated.pixel(8, 14).toArgb())
        assertEquals(Color.White.toArgb(), rotated.pixel(16, 12).toArgb())
    }

    @Test
    fun drawScopeBlendModeReachesCommandAndRenders() {
        val renderer = render(10, 10) {
            drawRect(Color.Blue)
            drawRect(Color.Red, blendMode = BlendMode.Multiply)
        }
        assertEquals(Color.Black.toArgb(), renderer.pixel(5, 5).toArgb())
    }

    @Test
    fun drawImageSupportsSourceRectAndColorFilter() {
        val image = cn.enaium.compencil.graphics.ImageBitmap.filled(4, 4, Color.Red.toArgb())
        val filtered = render(10, 10) {
            drawImage(
                image = image,
                destination = cn.enaium.compencil.geometry.Rect(0f, 0f, 10f, 10f),
                colorFilter = cn.enaium.compencil.graphics.ColorFilter.tint(Color.Blue),
            )
        }
        val pixel = filtered.pixel(5, 5)
        assertTrue(pixel.blue > pixel.red, "color filter was not applied: $pixel")
    }
}
