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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageShader
import cn.enaium.compencil.graphics.Shader
import cn.enaium.compencil.graphics.ShaderBrush
import cn.enaium.compencil.graphics.SolidShader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ShaderRenderTest {

    @Test
    fun rasterizedShaderShapeIsBoundedAndPreservesShaderColors() {
        val shader = Shader { x, _ -> if (x < 25f) Color.Red else Color.Blue }
        val result = rasterizeShaderShape(Rect(10f, 20f, 30f, 40f)) {
            drawRect(Rect(10f, 20f, 30f, 40f), ShaderBrush(shader))
        }
        assertEquals(22, result.image.width)
        assertEquals(22, result.image.height)
        assertEquals(9f, result.destination.left)
        assertEquals(19f, result.destination.top)
        val left = Color.fromArgb(result.image.pixels[12 * result.image.width + 6])
        val right = Color.fromArgb(result.image.pixels[12 * result.image.width + 18])
        assertTrue(left.red > left.blue)
        assertTrue(right.blue > right.red)
    }


    @Test
    fun immutableShaderShapesReuseTheCachedRasterization() {
        val shader = SolidShader(Color.Red)
        val rect = Rect(10f, 20f, 30f, 40f)
        val key = ShaderShapeCacheKey(shader, "rect")
        val first = rasterizeShaderShape(rect, key) { drawRect(rect, ShaderBrush(shader)) }
        val second = rasterizeShaderShape(rect, key) { drawRect(rect, ShaderBrush(shader)) }
        assertSame(first, second)
        val moved = rasterizeShaderShape(Rect(20f, 20f, 40f, 40f), key) {
            drawRect(Rect(20f, 20f, 40f, 40f), ShaderBrush(shader))
        }
        assertNotSame(first, moved)
        val customShader = Shader { _, _ -> Color.Blue }
        val customKey = ShaderShapeCacheKey(customShader, "rect")
        val customFirst = rasterizeShaderShape(rect, customKey) { drawRect(rect, ShaderBrush(customShader)) }
        val customSecond = rasterizeShaderShape(rect, customKey) { drawRect(rect, ShaderBrush(customShader)) }
        assertNotSame(customFirst, customSecond)
    }

    @Test
    fun mutableImageShaderRasterizationIsNotReusedFromStalePixels() {
        val image = ImageBitmap.filled(1, 1, Color.Red.toArgb())
        val shader = ImageShader(image, filterQuality = FilterQuality.Nearest)
        val rect = Rect(2f, 2f, 10f, 10f)
        val key = ShaderShapeCacheKey(shader, "rect")
        val first = rasterizeShaderShape(rect, key) { drawRect(rect, ShaderBrush(shader)) }
        val firstCenter = (first.image.height / 2) * first.image.width + first.image.width / 2
        assertTrue(Color.fromArgb(first.image.pixels[firstCenter]).red > 200)
        image.pixels[0] = Color.Blue.toArgb()
        val second = rasterizeShaderShape(rect, key) { drawRect(rect, ShaderBrush(shader)) }
        assertNotSame(first, second)
        val secondCenter = (second.image.height / 2) * second.image.width + second.image.width / 2
        val center = Color.fromArgb(second.image.pixels[secondCenter])
        assertTrue(center.blue > 200 && center.red < 50, "expected refreshed blue image shader, was $center")
    }

    @Test
    fun softwareRendererSamplesProceduralShaderPerPixel() {
        val renderer = SoftwareRenderer(100, 20, Color.Transparent)
        val shader = Shader { x, _ -> if (x < 50f) Color.Red else Color.Blue }
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 100f, 20f), ShaderBrush(shader))
        }.build()
        renderer.render(list)
        assertEquals(Color.Red.toArgb(), renderer.pixels[10 * 100 + 10])
        assertEquals(Color.Blue.toArgb(), renderer.pixels[10 * 100 + 90])
    }

    @Test
    fun softwareRendererBlendsShaderAlphaCorrectly() {
        val renderer = SoftwareRenderer(4, 4, Color.White)
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 4f, 4f), Brush.Shader(SolidShader(Color.Black), alpha = 0.5f))
        }.build()
        renderer.render(list)
        val pixel = Color.fromArgb(renderer.pixels[2 * 4 + 2])
        assertEquals(255, pixel.alpha)
        assertTrue(pixel.red in 125..130, "expected half-transparent black over white, was $pixel")
    }
}
