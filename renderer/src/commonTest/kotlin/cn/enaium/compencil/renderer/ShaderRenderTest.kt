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
import cn.enaium.compencil.graphics.Shader
import cn.enaium.compencil.graphics.ShaderBrush
import cn.enaium.compencil.graphics.SolidShader
import kotlin.test.Test
import kotlin.test.assertEquals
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
