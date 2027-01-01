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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AndroidTextColorTest {
    @Test
    fun separatesColorEmojiFromTheTintedTextMask() {
        val layout = AndroidTextEngine().layout(
            TextMeasureRequest(
                text = "😀",
                style = TextStyle(fontSize = 32.sp),
                maxWidth = 200,
                maxHeight = 200,
                density = Density.Default,
                layoutDirection = LayoutDirection.Ltr,
            ),
        )
        val colorMask = layout.colorMask
        assertNotNull("emoji was discarded as a monochrome text mask", colorMask)
        val colored = colorMask!!.pixels.count { pixel ->
            val alpha = pixel ushr 24
            val red = (pixel ushr 16) and 0xFF
            val green = (pixel ushr 8) and 0xFF
            val blue = pixel and 0xFF
            alpha != 0 && (red != green || green != blue)
        }
        assertTrue("emoji color mask has no chromatic pixels", colored > 20)
    }

    @Test
    fun explicitLineHeightCentersGlyphsVertically() {
        val layout = AndroidTextEngine().layout(
            TextMeasureRequest(
                text = "M",
                style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                maxWidth = 200,
                maxHeight = 200,
                density = Density(3f, 1f),
                layoutDirection = LayoutDirection.Ltr,
            ),
        )
        val mask = layout.mask
        var minY = Int.MAX_VALUE
        var maxY = -1
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if ((mask.pixels[y * mask.width + x] ushr 24) != 0) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        assertTrue("expected glyph ink in the text mask", maxY >= minY)
        val inkCenter = (minY + maxY) * 0.5f
        val boxCenter = (layout.lineHeight - 1) * 0.5f
        assertTrue(
            "glyph line-height centering drifted: inkCenter=$inkCenter boxCenter=$boxCenter",
            abs(inkCenter - boxCenter) <= 1.5f,
        )
    }

    @Test
    fun preservesDescendersWithExplicitLineHeight() {
        val layout = AndroidTextEngine().layout(
            TextMeasureRequest(
                text = "jpq",
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                maxWidth = 300,
                maxHeight = 300,
                density = Density(3f, 1f),
                layoutDirection = LayoutDirection.Ltr,
            ),
        )
        val mask = layout.mask
        var maxInkY = -1
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if ((mask.pixels[y * mask.width + x] ushr 24) != 0) {
                    if (y > maxInkY) maxInkY = y
                }
            }
        }
        val baseline = layout.lines.first().baseline
        val info = "height=${layout.height} lineHeight=${layout.lineHeight} " +
            "baseline=$baseline maxInkY=$maxInkY lines=${layout.lines}"
        assertTrue("no glyph ink in text mask: $info", maxInkY >= 0)
        assertTrue(
            "layout height does not reserve the requested line height: $info",
            layout.height >= layout.lines.size * layout.lineHeight,
        )
        assertTrue("descenders are clipped below the baseline: $info", maxInkY > baseline + 5)
    }

    @Test
    fun multiLineExplicitLineHeightPreservesSpacingAndDescenders() {
        val layout = AndroidTextEngine().layout(
            TextMeasureRequest(
                text = "jpq\njpq",
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                maxWidth = 300,
                maxHeight = Int.MAX_VALUE,
                density = Density(3f, 1f),
                layoutDirection = LayoutDirection.Ltr,
            ),
        )
        assertEquals(2, layout.lines.size)
        assertEquals(24 * 3, layout.lineHeight)
        val lineSpacing = layout.lines[1].baseline - layout.lines[0].baseline
        assertTrue(
            "unexpected line baseline spacing $lineSpacing for lineHeight=${layout.lineHeight}",
            abs(lineSpacing - layout.lineHeight) <= 1,
        )
        assertTrue(
            "multi-line layout height does not reserve two line-height bands: height=${layout.height}",
            layout.height >= 2 * layout.lineHeight,
        )
        val mask = layout.mask
        var maxInkY = -1
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if ((mask.pixels[y * mask.width + x] ushr 24) != 0) {
                    if (y > maxInkY) maxInkY = y
                }
            }
        }
        val bottomBaseline = layout.lines[1].baseline
        assertTrue(
            "second line descenders are clipped: baseline=$bottomBaseline maxInkY=$maxInkY height=${layout.height}",
            maxInkY > bottomBaseline + 5,
        )
    }

    @Test
    fun colorEmojiSurvivesDisplayListRendering() {
        val engine = AndroidTextEngine()
        UiComposition().use { ui ->
            ui.density = Density.Default
            ui.textEngine = engine
            ui.setContent {
                Box(Modifier.size(120.dp)) {
                    Text("😀", style = TextStyle(fontSize = 64.sp))
                }
            }
            repeat(2) { ui.render(120, 120) }
            val frame = ui.render(120, 120)
            SoftwareRenderer(120, 120, Color.White).use { raster ->
                raster.render(frame)
                val colored = raster.pixels.count { pixel ->
                    val red = (pixel ushr 16) and 0xFF
                    val green = (pixel ushr 8) and 0xFF
                    val blue = pixel and 0xFF
                    red != green || green != blue
                }
                assertTrue("emoji was tinted black by the display list", colored > 50)
            }
        }
    }
}
