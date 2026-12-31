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
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ColorMatrix
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.LinearGradientShader
import cn.enaium.compencil.graphics.Shader
import cn.enaium.compencil.graphics.ShaderBrush
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeviceFrameFastPathTest {

    private fun frame(block: DisplayListBuilder.() -> Unit): DeviceFrame {
        val list = DisplayListBuilder().apply(block).build()
        return DeviceFrame(
            list = list,
            width = 200,
            height = 200,
            table = ParameterTable(),
            enableFastRects = true,
            enableFastBorders = true,
            enableGpuBlur = true,
            enableGpuLayers = true,
            enableFastGradients = true,
        )
    }

    @Test
    fun nestedRectAndRoundedClipsKeepSpecializedDraws() {
        val clip = Rect(20f, 20f, 120f, 120f)
        val radii = CornerRadius(12f)
        val frame = frame {
            pushClip(Rect(0f, 0f, 200f, 200f))
            pushClip(clip, radii)
            drawRoundRect(
                Rect(30f, 30f, 80f, 80f),
                CornerRadius(8f),
                Brush.Solid(Color(0xFF336699UL)),
            )
            drawBorder(
                Rect(24f, 24f, 116f, 116f),
                CornerRadius(10f),
                Color(0xFF99CCFFUL),
                1f,
            )
            drawImage(
                ImageBitmap.filled(4, 4, 0xFF00FF00.toInt()),
                Rect(40f, 40f, 60f, 60f),
            )
            popClip()
            popClip()
        }

        assertEquals(3, frame.draws.size)
        val rounded = assertNotNull(frame.draws[0].rounded)
        assertEquals(clip, rounded.clip)
        assertEquals(radii, rounded.clipRadii)
        val border = assertNotNull(frame.draws[1].border)
        assertEquals(clip, border.clip)
        assertEquals(radii, border.clipRadii)
        val image = assertNotNull(frame.draws[2].imageFast)
        assertEquals(clip, image.clip)
        assertEquals(radii, image.clipRadii)
    }

    @Test
    fun shaderBrushRasterizesOnlyTheShapeBounds() {
        val frame = frame {
            drawRect(
                Rect(20f, 30f, 60f, 70f),
                ShaderBrush(Shader { _, _ -> Color.Red }),
            )
        }
        val draw = frame.draws.single()
        val image = assertNotNull(draw.imageFast)
        assertTrue(image.image.width < 200 && image.image.height < 200)
        assertEquals(Rect(19f, 29f, 61f, 71f), image.rect)
    }

    @Test
    fun sourceInTintLayerStaysOnTheGpuLayerPath() {
        val content = DisplayListBuilder().apply {
            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.Red))
        }.build()
        val frame = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f),
                content,
                ImageFilter.color(ColorFilter.tint(Color.Blue)),
            )
        }
        val layer = assertNotNull(frame.draws.single().layer)
        assertNull(layer.filter)
    }

    @Test
    fun colorMatrixOffsetAndChainFiltersStayOnTheGpuLayerPath() {
        val swapRedBlue = ColorMatrix(
            floatArrayOf(
                0f, 0f, 1f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                1f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val content = DisplayListBuilder().apply {
            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.Red))
        }.build()
        val frame = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f),
                content,
                ImageFilter.chain(
                    outer = ImageFilter.color(ColorFilter.colorMatrix(swapRedBlue)),
                    inner = ImageFilter.offset(2f, 1f),
                ),
            )
        }
        val layer = assertNotNull(frame.draws.single().layer)
        assertNull(layer.filter)
        val matrix = assertNotNull(layer.colorMatrix)
        assertEquals(1f, matrix[2])
        assertEquals(2f, layer.offsetX)
        assertEquals(1f, layer.offsetY)
    }

    @Test
    fun builtInGradientShaderUsesTheNativeGradientPipeline() {
        val frame = frame {
            drawRect(
                Rect(0f, 0f, 100f, 100f),
                ShaderBrush(LinearGradientShader(Offset.Zero, Offset(100f, 0f), listOf(Color.Black, Color.White))),
            )
        }
        val draw = frame.draws.single()
        assertNull(draw.imageFast)
        assertNotNull(draw.gradient)
    }

    @Test
    fun unsupportedBlendModesUseTheExplicitSoftwareReference() {
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue), blendMode = BlendMode.Multiply)
        }.build()
        assertTrue(list.requiresSoftwareBlend())
        val fallback = list.rasterizedFallback(32, 32, Color.Transparent)
        val image = assertNotNull(fallback.commands.filterIsInstance<cn.enaium.compencil.graphics.DrawCommand.DrawImage>().singleOrNull())
        assertEquals(32, image.image.width)
        assertEquals(32, image.image.height)
        // The reference compositor must apply Multiply, not silently draw source-over.
        assertEquals(0xFF000000.toInt(), image.image.pixel(16, 16))
    }

    @Test
    fun nestedRoundedClipsWithContainedInnerUseInnerClip() {
        val inner = Rect(20f, 20f, 120f, 120f)
        val innerRadii = CornerRadius(12f)
        val frame = frame {
            pushClip(Rect(0f, 0f, 180f, 180f), CornerRadius(16f))
            pushClip(inner, innerRadii)
            drawRoundRect(
                Rect(30f, 30f, 80f, 80f),
                CornerRadius(8f),
                Brush.Solid(Color(0xFF336699UL)),
            )
            drawImage(
                ImageBitmap.filled(4, 4, 0xFF00FF00.toInt()),
                Rect(40f, 40f, 60f, 60f),
            )
            popClip()
            popClip()
        }

        assertEquals(2, frame.draws.size)
        val rounded = assertNotNull(frame.draws[0].rounded)
        assertEquals(inner, rounded.clip)
        assertEquals(innerRadii, rounded.clipRadii)
        val image = assertNotNull(frame.draws[1].imageFast)
        assertEquals(inner, image.clip)
        assertEquals(innerRadii, image.clipRadii)
    }

    @Test
    fun overlappingNestedRoundedClipsFallBackToGenericDraws() {
        val frame = frame {
            pushClip(Rect(0f, 0f, 180f, 180f), CornerRadius(16f))
            pushClip(Rect(2f, 2f, 120f, 120f), CornerRadius(12f))
            drawRoundRect(
                Rect(30f, 30f, 80f, 80f),
                CornerRadius(8f),
                Brush.Solid(Color(0xFF336699UL)),
            )
            popClip()
            popClip()
        }

        assertEquals(1, frame.draws.size)
        assertNull(frame.draws[0].rounded)
        assertNull(frame.draws[0].imageFast)
    }
}
