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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathNode
import cn.enaium.compencil.graphics.linearGradient
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImageVectorPainterTest {

    @Test
    fun bitmapPainterAppliesAndCachesImageFilter() {
        val image = ImageBitmap.filled(4, 4, Color.Red.toArgb())
        val painter = BitmapPainter(image, ImageFilter.color(ColorFilter.tint(Color.Blue)))
        val renderer = SoftwareRenderer(4, 4, Color.White)
        UiComposition().use { ui ->
            ui.setContent { Image(painter, null, Modifier.size(4.dp)) }
            renderer.render(ui.render(4, 4))
            val center = Color.fromArgb(renderer.pixels[2 * 4 + 2])
            assertTrue(center.blue > center.red, "filtered image should be blue, was $center")
        }
        renderer.close()
    }

    @Test
    fun bitmapPainterRefreshesFilteredCacheWhenSourcePixelsChange() {
        val image = ImageBitmap.filled(4, 4, Color.Red.toArgb())
        val painter = BitmapPainter(image, ImageFilter.offset(0f, 0f))
        val renderer = SoftwareRenderer(4, 4, Color.White)
        UiComposition().use { ui ->
            ui.setContent { Image(painter, null, Modifier.size(4.dp)) }
            renderer.render(ui.render(4, 4))
            assertTrue(Color.fromArgb(renderer.pixels[2 * 4 + 2]).red > 200)
            image.pixels.fill(Color.Blue.toArgb())
            ui.requestFrame()
            renderer.render(ui.render(4, 4))
            val refreshed = Color.fromArgb(renderer.pixels[2 * 4 + 2])
            assertTrue(refreshed.blue > 200 && refreshed.red < 50, "expected refreshed blue cache, was $refreshed")
        }
        renderer.close()
    }

    @Test
    fun painterWithoutIntrinsicSizeFillsItsLayoutBounds() {
        val painter = object : Painter() {
            override fun draw(
                scope: DrawScope,
                bounds: Rect,
                alpha: Float,
                colorFilter: ColorFilter?,
                filterQuality: cn.enaium.compencil.graphics.FilterQuality,
            ) {
                scope.drawRect(bounds, Color.Red, alpha)
            }
        }
        val renderer = SoftwareRenderer(10, 10, Color.White)
        UiComposition().use { ui ->
            ui.setContent { Image(painter, null, Modifier.size(10.dp)) }
            renderer.render(ui.render(10, 10))
            assertEquals(Color.Red.toArgb(), renderer.pixels[5 * 10 + 5])
        }
        renderer.close()
    }

    @Test
    fun gradientPathAtAnOffsetUsesLocalBrushCoordinates() {
        val renderer = SoftwareRenderer(40, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(40.dp, 20.dp)) {
                    Canvas(Modifier.offset(x = 10.dp).size(20.dp)) {
                        drawPath(
                            Path().addRect(Rect(0f, 0f, 20f, 20f)),
                            linearGradient(Offset.Zero, Offset(20f, 0f), listOf(Color.Red, Color.Blue)),
                        )
                    }
                }
            }
            renderer.render(ui.render(40, 20))
            val left = Color.fromArgb(renderer.pixels[10 * 40 + 12])
            assertTrue(left.red > 200, "gradient start moved with the node: $left")
            assertTrue(left.blue < 55, "gradient start moved with the node: $left")
        }
        renderer.close()
    }

    @Test
    fun contentScaleMatchesComposeGeometry() {
        val source = Size(100f, 50f)
        assertEquals(
            Rect(0f, 50f, 200f, 150f),
            destinationRect(source, 200, 200, ContentScale.Fit),
        )
        assertEquals(
            Rect(-100f, 0f, 300f, 200f),
            destinationRect(source, 200, 200, ContentScale.Crop),
        )
        assertEquals(
            Rect(0f, 0f, 200f, 200f),
            destinationRect(source, 200, 200, ContentScale.FillBounds),
        )
        assertEquals(
            Rect(50f, 75f, 150f, 125f),
            destinationRect(source, 200, 200, ContentScale.Inside),
        )
        assertEquals(
            Rect(0f, 50f, 200f, 150f),
            destinationRect(source, 200, 200, ContentScale.FillWidth),
        )
        assertEquals(
            Rect(-100f, 0f, 300f, 200f),
            destinationRect(source, 200, 200, ContentScale.FillHeight),
        )
        assertEquals(
            Rect(50f, 75f, 150f, 125f),
            destinationRect(source, 200, 200, ContentScale.None),
        )
        assertEquals(
            Rect(100f, 0f, 200f, 50f),
            destinationRect(
                source,
                200,
                200,
                ContentScale.None,
                Alignment.TopStart,
                LayoutDirection.Rtl,
            ),
        )
    }


    @Test
    fun bitmapPainterAppliesTintAndAlignment() {
        val bitmap = ImageBitmap(2, 1, intArrayOf(Color.Red.toArgb(), Color.Red.toArgb()))
        val renderer = SoftwareRenderer(8, 8, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Image(
                    image = bitmap,
                    contentDescription = null,
                    modifier = Modifier.size(8.dp),
                    alignment = Alignment.BottomEnd,
                    contentScale = ContentScale.None,
                    colorFilter = ColorFilter.tint(Color.Blue),
                )
            }
            ui.render(8, 8).let(renderer::render)
            assertEquals(Color.White.toArgb(), renderer.pixels[1 * 8 + 1])
            assertEquals(Color.Blue.toArgb(), renderer.pixels[7 * 8 + 6])
        }
        renderer.close()
    }

    @Test
    fun vectorPainterDrawsFillsGroupsAndStrokes() {
        val image = ImageVector.Builder("Vector", 12.dp, 12.dp, 12f, 12f).apply {
            path(fill = Brush.Solid(Color.Red)) {
                moveTo(1f, 1f)
                lineTo(3f, 1f)
                lineTo(3f, 3f)
                lineTo(1f, 3f)
                close()
            }
            group(translationX = 4f) {
                path(fill = Brush.Solid(Color.Blue)) {
                    moveTo(1f, 1f)
                    lineTo(3f, 1f)
                    lineTo(3f, 3f)
                    lineTo(1f, 3f)
                    close()
                }
            }
            path(
                stroke = Brush.Solid(Color.Green),
                strokeLineWidth = 2f,
            ) {
                moveTo(1f, 8f)
                lineTo(11f, 8f)
            }
        }.build()
        val renderer = SoftwareRenderer(12, 12, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Image(rememberVectorPainter(image), null, Modifier.size(12.dp))
            }
            ui.render(12, 12).let(renderer::render)
            assertEquals(Color.Red.toArgb(), renderer.pixels[2 * 12 + 2])
            assertEquals(Color.Blue.toArgb(), renderer.pixels[2 * 12 + 6])
            assertEquals(Color.Green.toArgb(), renderer.pixels[8 * 12 + 6])
        }
        renderer.close()
    }

    @Test
    fun vectorClipPathUsesExactGeometry() {
        val clip = listOf(
            PathNode.MoveTo(4f, 4f),
            PathNode.LineTo(12f, 4f),
            PathNode.LineTo(12f, 12f),
            PathNode.LineTo(4f, 12f),
            PathNode.Close,
        )
        val image = ImageVector.Builder("Clipped", 16.dp, 16.dp, 16f, 16f).apply {
            group(clipPathData = clip) {
                path(fill = Brush.Solid(Color.Red)) {
                    moveTo(0f, 0f)
                    lineTo(16f, 0f)
                    lineTo(16f, 16f)
                    lineTo(0f, 16f)
                    close()
                }
            }
        }.build()
        val renderer = SoftwareRenderer(16, 16, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Image(rememberVectorPainter(image), null, Modifier.size(16.dp))
            }
            ui.render(16, 16).let(renderer::render)
            assertEquals(Color.White.toArgb(), renderer.pixels[2 * 16 + 2])
            assertEquals(Color.Red.toArgb(), renderer.pixels[8 * 16 + 8])
            assertEquals(Color.White.toArgb(), renderer.pixels[13 * 16 + 13])
        }
        renderer.close()
    }

    @Test
    fun evenOddFillRuleAndGroupAlphaAreObserved() {
        val image = ImageVector.Builder("Hole", 12.dp, 12.dp, 12f, 12f).apply {
            group(alpha = 0.5f) {
                path(
                    fill = Brush.Solid(Color.Red),
                    pathFillType = cn.enaium.compencil.graphics.PathFillType.EvenOdd,
                ) {
                    moveTo(1f, 1f)
                    lineTo(11f, 1f)
                    lineTo(11f, 11f)
                    lineTo(1f, 11f)
                    close()
                    moveTo(4f, 4f)
                    lineTo(8f, 4f)
                    lineTo(8f, 8f)
                    lineTo(4f, 8f)
                    close()
                }
            }
        }.build()
        val renderer = SoftwareRenderer(12, 12, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Image(rememberVectorPainter(image), null, Modifier.size(12.dp))
            }
            ui.render(12, 12).let(renderer::render)
            val edge = cn.enaium.compencil.geometry.Color.fromArgb(renderer.pixels[6 * 12 + 2])
            assertEquals(255, edge.red)
            assertEquals(128, edge.green)
            assertEquals(Color.White.toArgb(), renderer.pixels[6 * 12 + 6])
        }
        renderer.close()
    }

    @Test
    fun trimAndColorFilterApplyToVectorPaths() {
        val image = ImageVector.Builder("Trimmed", 12.dp, 12.dp, 12f, 12f).apply {
            path(
                stroke = Brush.Solid(Color.Black),
                strokeLineWidth = 4f,
                trimPathStart = 0f,
                trimPathEnd = 0.5f,
            ) {
                moveTo(0f, 4f)
                lineTo(12f, 4f)
            }
        }.build()
        val renderer = SoftwareRenderer(12, 12, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Image(
                    rememberVectorPainter(image),
                    null,
                    Modifier.size(12.dp),
                    colorFilter = ColorFilter.tint(Color.Red),
                )
            }
            ui.render(12, 12).let(renderer::render)
            assertEquals(Color.Red.toArgb(), renderer.pixels[4 * 12 + 2])
            assertEquals(Color.White.toArgb(), renderer.pixels[4 * 12 + 10])
        }
        renderer.close()
    }
}
