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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShaderBrushTest {

    @Test
    fun customShaderBrushSamplesProceduralColors() {
        val shader = Shader { x, y -> if (x < 5f) Color.Red else Color.Blue }
        val brush = ShaderBrush(shader)
        assertEquals(Color.Red, sampleBrush(brush, 2f, 50f))
        assertEquals(Color.Blue, sampleBrush(brush, 9f, 50f))
    }

    @Test
    fun shaderBrushAppliesAlpha() {
        val brush = Brush.Shader(SolidShader(Color.White), alpha = 0.5f)
        val sampled = sampleBrush(brush, 0f, 0f)
        assertTrue(sampled.alpha in 127..128, "alpha was ${sampled.alpha}")
        assertEquals(255, sampled.red)
    }

    @Test
    fun gradientShadersMatchGradientBrushes() {
        val colors = listOf(Color.Black, Color.White)
        val linear = LinearGradientShader(Offset.Zero, Offset(100f, 0f), colors)
        val radial = RadialGradientShader(Offset.Zero, 100f, colors)
        val sweep = SweepGradientShader(Offset.Zero, colors)
        val linearBrush = Brush.Linear(Offset.Zero, Offset(100f, 0f), colors)
        val radialBrush = Brush.Radial(Offset.Zero, 100f, colors)
        val sweepBrush = Brush.Sweep(Offset.Zero, colors)
        for (point in listOf(Offset(10f, 20f), Offset(50f, 0f), Offset(90f, -5f))) {
            assertEquals(sampleBrush(linearBrush, point.x, point.y), sampleBrush(ShaderBrush(linear), point.x, point.y))
            assertEquals(sampleBrush(radialBrush, point.x, point.y), sampleBrush(ShaderBrush(radial), point.x, point.y))
            assertEquals(sampleBrush(sweepBrush, point.x, point.y), sampleBrush(ShaderBrush(sweep), point.x, point.y))
        }
    }

    @Test
    fun imageShaderSamplesTilesAndFilters() {
        val image = ImageBitmap(
            2,
            2,
            intArrayOf(
                Color.Red.toArgb(), Color.Green.toArgb(),
                Color.Blue.toArgb(), Color.White.toArgb(),
            ),
        )
        val nearest = ImageShader(image, filterQuality = FilterQuality.Nearest)
        assertEquals(Color.Red, nearest.colorAt(0.5f, 0.5f))
        assertEquals(Color.Green, nearest.colorAt(1.5f, 0.5f))
        assertEquals(Color.Blue, nearest.colorAt(0.5f, 1.5f))
        assertEquals(Color.White, nearest.colorAt(1.5f, 1.5f))
        assertEquals(Color.Red, nearest.colorAt(-10f, -10f))
        assertEquals(Color.Green, nearest.colorAt(2.5f, 0.5f))

        val repeat = ImageShader(image, tileModeX = TileMode.Repeat, tileModeY = TileMode.Clamp, filterQuality = FilterQuality.Nearest)
        assertEquals(Color.Red, repeat.colorAt(2.5f, 0.5f))
        assertEquals(Color.Green, repeat.colorAt(3.5f, 0.5f))

        val decal = ImageShader(image, tileModeX = TileMode.Decal, tileModeY = TileMode.Decal, filterQuality = FilterQuality.Nearest)
        assertEquals(Color.Transparent, decal.colorAt(-0.5f, 0.5f))

        val bilinear = ImageShader(image, filterQuality = FilterQuality.Bilinear)
        val midpoint = bilinear.colorAt(1f, 0.5f)
        assertTrue(midpoint.red in 120..135, "red was ${midpoint.red}")
        assertTrue(midpoint.green in 120..135, "green was ${midpoint.green}")
    }

    @Test
    fun imageShaderBilinearInterpolatesPremultipliedChannels() {
        val image = ImageBitmap(2, 1, intArrayOf(Color.Transparent.toArgb(), Color.White.toArgb()))
        val midpoint = ImageShader(image, filterQuality = FilterQuality.Bilinear).colorAt(1f, 0.5f)
        assertTrue(midpoint.alpha in 126..130, "alpha was ${midpoint.alpha}")
        assertTrue(midpoint.red >= 245, "transparent edge darkened red: $midpoint")
        assertTrue(midpoint.green >= 245, "transparent edge darkened green: $midpoint")
        assertTrue(midpoint.blue >= 245, "transparent edge darkened blue: $midpoint")
    }

    @Test
    fun decalGradientsReturnTransparentOutsideTheirDomain() {
        val colors = listOf(Color.Black, Color.White)
        val linear = Brush.Linear(Offset.Zero, Offset(100f, 0f), colors, tileMode = TileMode.Decal)
        assertEquals(Color.Transparent, sampleBrush(linear, -1f, 0f))
        assertEquals(Color.Transparent, sampleBrush(linear, 101f, 0f))
        assertEquals(Color.Black, sampleBrush(linear, 0f, 0f))
        assertEquals(Color.White, sampleBrush(linear, 100f, 0f))

        val radial = Brush.Radial(Offset.Zero, 10f, colors, tileMode = TileMode.Decal)
        assertEquals(Color.Transparent, sampleBrush(radial, 11f, 0f))
        assertTrue(sampleBrush(radial, 5f, 0f).red in 100..155)

        val linearShader = LinearGradientShader(Offset.Zero, Offset(100f, 0f), colors, tileMode = TileMode.Decal)
        assertEquals(Color.Transparent, linearShader.colorAt(-1f, 0f))
        assertEquals(Color.Transparent, linearShader.colorAt(101f, 0f))
        assertEquals(Color.Transparent, sampleBrush(ShaderBrush(linearShader), -5f, 0f))

        val radialShader = RadialGradientShader(Offset.Zero, 10f, colors, tileMode = TileMode.Decal)
        assertEquals(Color.Transparent, radialShader.colorAt(11f, 0f))
        assertTrue(radialShader.colorAt(5f, 0f).red in 100..155)
    }

    @Test
    fun shaderBrushAlphaClampsOutOfRangeValues() {
        val bright = Brush.Shader(SolidShader(Color.White), alpha = 2.5f)
        assertTrue(bright.isOpaque)
        assertEquals(255, sampleBrush(bright, 0f, 0f).alpha)

        val negative = Brush.Shader(SolidShader(Color.White), alpha = -1f)
        assertTrue(!negative.isOpaque)
        assertEquals(0, sampleBrush(negative, 0f, 0f).alpha)

        val nan = Brush.Shader(SolidShader(Color.White), alpha = Float.NaN)
        assertTrue(!nan.isOpaque)
        assertEquals(0, sampleBrush(nan, 0f, 0f).alpha)

        val half = Brush.Shader(SolidShader(Color.White), alpha = 0.5f)
        assertTrue(!half.isOpaque)
        assertTrue(sampleBrush(half, 0f, 0f).alpha in 127..128)
    }

    @Test
    fun shaderBrushesSupportColorFilterAndTransform() {
        val filtered = Brush.Shader(SolidShader(Color.Red)).colorFiltered(ColorFilter.tint(Color.Blue))
        val filteredColor = sampleBrush(filtered, 0f, 0f)
        assertTrue(filteredColor.blue >= filteredColor.red, "tint did not apply: $filteredColor")

        val gradient = ShaderBrush(LinearGradientShader(Offset.Zero, Offset(10f, 0f), listOf(Color.Black, Color.White)))
        val moved = gradient.transformed(Matrix.translation(20f, 0f))
        assertTrue(sampleBrush(moved, 25f, 0f).red in 100..155)
        assertEquals(Color.Black, sampleBrush(moved, 5f, 0f))
    }

    @Test
    fun shaderOpaqueFlagsAndBrushHelpers() {
        assertTrue(SolidShader(Color.Red).isOpaque)
        assertTrue(ShaderBrush(SolidShader(Color.Red)).isOpaque)
        assertTrue(!ShaderBrush(SolidShader(Color.Red)).copy(alpha = 0.5f).isOpaque)
        val brush = linearGradientShaderBrush()
        assertTrue(brush is Brush.Shader)
        assertTrue(Brush.shader(SolidShader(Color.Red)).isOpaque)
    }

    private fun linearGradientShaderBrush(): Brush =
        ShaderBrush(LinearGradientShader(Offset.Zero, Offset(1f, 0f), listOf(Color.Red, Color.Blue)))
}
