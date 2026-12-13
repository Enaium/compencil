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

package cn.enaium.compencil.renderer

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextMeasurer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoftwareRendererTest {

    private fun renderer(width: Int = 100, height: Int = 100): SoftwareRenderer =
        SoftwareRenderer(width, height, Color.Transparent)

    private fun SoftwareRenderer.pixel(x: Int, y: Int): Color =
        Color.fromArgb(pixels[y * width + x])

    @Test
    fun fillsRectangle() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawRect(Rect(10f, 10f, 50f, 50f), Brush.Solid(Color.Red))
        }.build()
        renderer.render(list)
        assertEquals(Color.Red, renderer.pixel(20, 20))
        assertEquals(Color.Red, renderer.pixel(49, 49))
        assertEquals(Color.Transparent, renderer.pixel(5, 5))
        assertEquals(Color.Transparent, renderer.pixel(60, 20))
    }

    @Test
    fun roundedCornersAreTransparent() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawRoundRect(
                Rect(10f, 10f, 90f, 90f),
                CornerRadius.all(20f),
                Brush.Solid(Color.Blue),
            )
        }.build()
        renderer.render(list)
        assertEquals(Color.Transparent, renderer.pixel(11, 11))
        assertEquals(Color.Blue, renderer.pixel(50, 50))
    }

    @Test
    fun clippingRestrictsDrawing() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            pushClip(Rect(0f, 0f, 50f, 50f))
            drawRect(Rect(0f, 0f, 100f, 100f), Brush.Solid(Color.Green))
            popClip()
        }.build()
        renderer.render(list)
        assertEquals(Color.Green, renderer.pixel(25, 25))
        assertEquals(Color.Transparent, renderer.pixel(75, 75))
    }

    @Test
    fun alphaBlendingCompositesOverBackground() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 100f, 100f), Brush.Solid(Color.Red))
            drawRect(Rect(0f, 0f, 100f, 100f), Brush.Solid(Color(0x80FFFFFFu)))
        }.build()
        renderer.render(list)
        val pixel = renderer.pixel(10, 10)
        assertTrue(pixel.red > 200)
        assertTrue(pixel.green in 100..160)
        assertTrue(pixel.blue in 100..160)
    }

    @Test
    fun linearGradientVariesAcrossAxis() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawRect(
                Rect(0f, 0f, 100f, 100f),
                Brush.Linear(Offset.Zero, Offset(100f, 0f), listOf(Color.Black, Color.White)),
            )
        }.build()
        renderer.render(list)
        assertTrue(renderer.pixel(5, 50).red < 30)
        assertTrue(renderer.pixel(95, 50).red > 220)
    }

    @Test
    fun drawsTextMask() {
        val renderer = SoftwareRenderer(200, 100, Color.Transparent)
        val measurer = TextMeasurer(BitmapTextEngine, Density.Default)
        val layout = measurer.measure("A", maxWidth = 200)
        val list = DisplayListBuilder().apply {
            drawText(Offset(10f, 10f), layout, Color.White)
        }.build()
        renderer.render(list)
        var colored = 0
        for (pixel in renderer.pixels) {
            if ((pixel ushr 24) != 0) colored++
        }
        assertTrue(colored > 20, "Expected rendered glyph pixels, got $colored")
    }

    @Test
    fun drawsScaledImage() {
        val image = ImageBitmap(2, 2, intArrayOf(Color.Red.toArgb(), Color.Green.toArgb(), Color.Blue.toArgb(), Color.White.toArgb()))
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawImage(image, Rect(0f, 0f, 100f, 100f))
        }.build()
        renderer.render(list)
        assertEquals(Color.Red, renderer.pixel(10, 10))
        assertEquals(Color.White, renderer.pixel(90, 90))
    }

    @Test
    fun borderDrawsOnlyOutline() {
        val renderer = renderer()
        val list = DisplayListBuilder().apply {
            drawBorder(Rect(10f, 10f, 90f, 90f), CornerRadius.Zero, Color.Black, width = 4f)
        }.build()
        renderer.render(list)
        assertEquals(Color.Black, renderer.pixel(10, 50))
        assertEquals(Color.Transparent, renderer.pixel(50, 50))
    }

    @Test
    fun resizePreservesRendererContract() {
        val renderer = renderer(10, 10)
        renderer.resize(30, 20)
        assertEquals(30, renderer.width)
        assertEquals(20, renderer.height)
        assertEquals(600, renderer.pixels.size)
        renderer.render(DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 30f, 20f), Brush.Solid(Color.Magenta))
        }.build())
        assertEquals(Color.Magenta, renderer.pixel(29, 19))
    }

    @Test
    fun pathFillsPolygon() {
        val path = cn.enaium.compencil.graphics.Path().apply {
            moveTo(10f, 10f)
            lineTo(90f, 10f)
            lineTo(50f, 90f)
            close()
        }
        val renderer = renderer()
        renderer.render(DisplayListBuilder().apply {
            drawPath(path, Brush.Solid(Color.Cyan))
        }.build())
        assertEquals(Color.Cyan, renderer.pixel(50, 30))
        assertEquals(Color.Transparent, renderer.pixel(10, 80))
    }

    @Test
    fun transformMovesGeometry() {
        val renderer = renderer()
        renderer.render(DisplayListBuilder().apply {
            pushTransform(cn.enaium.compencil.geometry.Matrix.translation(30f, 20f))
            drawRect(Rect(0f, 0f, 20f, 20f), Brush.Solid(Color.Yellow))
            popTransform()
        }.build())
        assertEquals(Color.Yellow, renderer.pixel(35, 25))
        assertEquals(Color.Transparent, renderer.pixel(5, 5))
    }
    @Test
    fun arbitraryPathClipRestrictsRendering() {
        val list = cn.enaium.compencil.graphics.DisplayListBuilder().apply {
            drawRect(cn.enaium.compencil.geometry.Rect(0f, 0f, 16f, 16f), cn.enaium.compencil.graphics.Brush.Solid(cn.enaium.compencil.geometry.Color.Black))
            pushClipPath(cn.enaium.compencil.graphics.Path().addRect(cn.enaium.compencil.geometry.Rect(4f, 4f, 12f, 12f)))
            drawRect(cn.enaium.compencil.geometry.Rect(0f, 0f, 16f, 16f), cn.enaium.compencil.graphics.Brush.Solid(cn.enaium.compencil.geometry.Color.Red))
            popClip()
        }.build()
        SoftwareRenderer(16, 16, cn.enaium.compencil.geometry.Color.White).use { renderer ->
            renderer.render(list)
            assertEquals(cn.enaium.compencil.geometry.Color.Red.toArgb(), renderer.pixels[8 * 16 + 8])
            assertEquals(cn.enaium.compencil.geometry.Color.Black.toArgb(), renderer.pixels[2 * 16 + 2])
            assertEquals(cn.enaium.compencil.geometry.Color.Black.toArgb(), renderer.pixels[13 * 16 + 13])
        }
    }

}
