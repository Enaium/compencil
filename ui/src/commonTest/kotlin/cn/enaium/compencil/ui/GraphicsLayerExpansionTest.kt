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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ColorMatrix
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.Composable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphicsLayerExpansionTest {

    private fun render(size: Int = 30, content: @Composable () -> Unit): SoftwareRenderer {
        val renderer = SoftwareRenderer(size, size, Color.White)
        UiComposition().use { ui ->
            ui.setContent(content)
            renderer.render(ui.render(size, size))
        }
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int): Color =
        Color.fromArgb(pixels[y * width + x])

    @Test
    fun graphicsLayerTranslationMovesSubtree() {
        val renderer = render(30) {
            Box(Modifier.size(30.dp)) {
                Box(
                    Modifier.size(10.dp)
                        .graphicsLayer { translationX = 10f; translationY = 5f }
                        .background(Color.Red),
                ) {}
            }
        }
        assertEquals(Color.Red.toArgb(), renderer.pixel(15, 10).toArgb())
        assertEquals(Color.White.toArgb(), renderer.pixel(5, 5).toArgb())
    }

    @Test
    fun graphicsLayerScaleUsesTransformOrigin() {
        val renderer = render(30) {
            Box(Modifier.size(30.dp)) {
                Box(
                    Modifier.size(10.dp)
                        .graphicsLayer { scaleX = 2f; scaleY = 2f }
                        .background(Color.Red),
                ) {}
            }
        }
        // Pivot is the layer center (5, 5), so 10x10 scales to [-5, 15).
        assertEquals(Color.Red.toArgb(), renderer.pixel(12, 12).toArgb())
        assertEquals(Color.White.toArgb(), renderer.pixel(17, 17).toArgb())
    }

    @Test
    fun unclippedFilteredLayerUsesContentBoundsInsteadOfParentClip() {
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(200.dp)) {
                    Box(
                        Modifier
                            .offset(20.dp, 20.dp)
                            .size(20.dp)
                            .graphicsLayer { filter = ImageFilter.Blur(1f, 1f) }
                            .background(Color.Red),
                    ) {}
                }
            }
            val displayList = ui.render(200, 200)
            val layers = displayList.commands.filterIsInstance<DrawCommand.DrawLayer>()
            val layer = layers.single()
            assertEquals(Rect(20f, 20f, 40f, 40f), layer.bounds)
            assertTrue(layer.bounds.width < 100f && layer.bounds.height < 100f)
        }
    }

    @Test
    fun clippedLayerWithoutEffectsUsesClipCommand() {
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(40.dp)) {
                    Box(
                        Modifier.size(20.dp)
                            .graphicsLayer {
                                clip = true
                                shape = CircleShape
                                translationX = 4f
                            }
                            .background(Color.Red),
                    ) {}
                }
            }
            val displayList = ui.render(40, 40)
            assertTrue(
                displayList.commands.none { it is DrawCommand.DrawLayer },
                "Clip-only layer should not allocate an offscreen texture",
            )
            assertTrue(displayList.commands.any { it is DrawCommand.PushClip })
            assertTrue(displayList.commands.any { it is DrawCommand.PushTransform })
        }
    }

    @Test
    fun graphicsLayerBlendModeRoutesThroughLayerCommandAndRenders() {
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(20.dp)) {
                    Box(Modifier.size(10.dp).background(Color.Blue)) {}
                    Box(
                        Modifier.size(10.dp)
                            .graphicsLayer { blendMode = BlendMode.Multiply }
                            .background(Color.Red),
                    ) {}
                }
            }
            val list = ui.render(20, 20)
            val layer = list.commands.filterIsInstance<DrawCommand.DrawLayer>().single()
            assertEquals(BlendMode.Multiply, layer.blendMode)
            val renderer = SoftwareRenderer(20, 20, Color.White)
            renderer.render(list)
            assertEquals(Color.Black.toArgb(), renderer.pixel(5, 5).toArgb())
        }
    }

    @Test
    fun graphicsLayerColorFilterIsEmittedAsAFilteredLayer() {
        val swapRedBlue = ColorMatrix(
            floatArrayOf(
                0f, 0f, 1f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                1f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(10.dp)
                        .graphicsLayer { colorFilter = ColorFilter.colorMatrix(swapRedBlue) }
                        .background(Color.Red),
                ) {}
            }
            val list = ui.render(10, 10)
            val layer = list.commands.filterIsInstance<DrawCommand.DrawLayer>().single()
            val filter = layer.filter as ImageFilter.Color
            assertEquals(ColorFilter.Matrix(swapRedBlue), filter.colorFilter)
            val renderer = SoftwareRenderer(10, 10, Color.White)
            renderer.render(list)
            assertEquals(Color.Blue.toArgb(), renderer.pixel(5, 5).toArgb())
        }
    }

    @Test
    fun graphicsLayerClipAppliesShape() {
        val renderer = render(20) {
            Box(Modifier.size(20.dp)) {
                Box(
                    Modifier.size(10.dp)
                        .graphicsLayer { shape = CircleShape; clip = true }
                        .background(Color.Red),
                ) {}
            }
        }
        assertEquals(Color.Red.toArgb(), renderer.pixel(5, 5).toArgb())
        assertEquals(Color.White.toArgb(), renderer.pixel(0, 0).toArgb())
    }
}
