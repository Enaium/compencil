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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Keeps ThorVG-decoded assets and the Compencil display-list renderer aligned
 * on shared geometry and color coverage. Rasterizers are not expected to match
 * pixel for pixel, only in coverage and representative colors.
 */
class ThorVgConformanceTest {

    @Test
    fun softwareRendererMatchesThorVgCoverageForSharedCircleGeometry() {
        val size = 64
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64">
              <rect width="64" height="64" fill="#FFFFFF"/>
              <rect x="8" y="8" width="48" height="48" fill="#0000FF"/>
              <circle cx="32" cy="32" r="18" fill="#FF0000"/>
            </svg>
        """.trimIndent()
        val thorVg = ThorVg.renderSvg(svg, size, size)
        val software = SoftwareRenderer(size, size, Color.White)
        software.render(
            DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 64f, 64f), Brush.Solid(Color.White))
                drawRect(Rect(8f, 8f, 56f, 56f), Brush.Solid(Color.Blue))
                drawCircle(Offset(32f, 32f), 18f, Brush.Solid(Color.Red))
            }.build(),
        )
        fun counts(pixels: IntArray): Triple<Int, Int, Int> {
            var red = 0
            var blue = 0
            var white = 0
            for (argb in pixels) {
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                if (r > 180 && g < 80 && b < 80) red++
                if (b > 180 && r < 80 && g < 80) blue++
                if (r > 220 && g > 220 && b > 220) white++
            }
            return Triple(red, blue, white)
        }
        val (thorRed, thorBlue, thorWhite) = counts(thorVg.pixels)
        val (softRed, softBlue, softWhite) = counts(software.pixels)
        val total = size * size
        assertTrue(abs(thorRed - softRed) <= total / 100, "red coverage differs: thor=$thorRed software=$softRed")
        assertTrue(abs(thorBlue - softBlue) <= total / 100, "blue coverage differs: thor=$thorBlue software=$softBlue")
        assertTrue(abs(thorWhite - softWhite) <= total / 100, "white coverage differs: thor=$thorWhite software=$softWhite")
        software.close()
    }
}
