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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.BlurStop
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ColorMatrix
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.LinearGradientShader
import cn.enaium.compencil.graphics.Shader
import cn.enaium.compencil.graphics.ShaderBrush
import cn.enaium.compencil.graphics.TileMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun roundedChildClipsTouchingOuterRoundedCornersStaySpecialized() {
        val outer = Rect(20f, 20f, 180f, 180f)
        val outerRadii = CornerRadius(24f)
        val card = Rect(20f, 120f, 180f, 180f)
        val cardRadii = CornerRadius(24f)
        val avatar = Rect(44f, 120f, 100f, 180f)
        val avatarRadii = CornerRadius(28f)
        val frame = frame {
            pushClip(outer, outerRadii)
            pushClip(card, cardRadii)
            drawRoundRect(Rect(40f, 130f, 160f, 160f), CornerRadius(8f), Brush.Solid(Color(0xFF336699UL)))
            popClip()
            pushClip(avatar, avatarRadii)
            drawImage(ImageBitmap.filled(4, 4, 0xFF00FF00.toInt()), Rect(48f, 124f, 96f, 176f))
            popClip()
            popClip()
        }

        assertEquals(2, frame.draws.size)
        val rounded = assertNotNull(frame.draws[0].rounded)
        assertEquals(card, rounded.clip)
        assertEquals(cardRadii, rounded.clipRadii)
        val image = assertNotNull(frame.draws[1].imageFast)
        assertEquals(avatar, image.clip)
        assertEquals(avatarRadii, image.clipRadii)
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
    fun largeAndAnisotropicBlurUseTheGpuLayerPathWhileOutOfRangeBlurFallsBack() {
        val content = DisplayListBuilder().apply {
            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.Red))
        }.build()
        val large = frame {
            drawLayer(Rect(0f, 0f, 32f, 32f), content, ImageFilter.blur(4f, 4f))
        }
        val largeLayer = assertNotNull(large.draws.single().layer)
        assertNotNull(largeLayer.filter)
        assertTrue(largeLayer.blurPasses > 6)
        val anisotropic = frame {
            drawLayer(Rect(0f, 0f, 32f, 32f), content, ImageFilter.blur(4f, 1f))
        }
        val anisotropicLayer = assertNotNull(anisotropic.draws.single().layer)
        assertNotNull(anisotropicLayer.filter)
        val extended = frame {
            drawLayer(Rect(0f, 0f, 32f, 32f), content, ImageFilter.blur(12f, 1f))
        }
        val extendedLayer = assertNotNull(extended.draws.single().layer)
        assertNotNull(extendedLayer.filter)
        val tooLarge = frame {
            drawLayer(Rect(0f, 0f, 32f, 32f), content, ImageFilter.blur(33f, 1f))
        }
        assertNull(tooLarge.draws.single().layer)
        val repeating = frame {
            drawLayer(Rect(0f, 0f, 32f, 32f), content, ImageFilter.blur(1f, 1f, TileMode.Repeat))
        }
        val repeatingLayer = assertNotNull(repeating.draws.single().layer)
        assertNotNull(repeatingLayer.blurParams)
        assertEquals(16f, repeatingLayer.blurParams!![0])
    }

    @Test
    fun progressiveBlurUsesGpuStepEncodingWithLutAndFallbackAboveLimit() {
        val content = DisplayListBuilder().apply {
            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.Red))
        }.build()
        val vertical = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.verticalGradient(Dp(0f), Dp(4f))),
            )
        }
        val verticalLayer = assertNotNull(vertical.draws.single().layer)
        assertNull(verticalLayer.filter)
        assertNotNull(verticalLayer.progressive)
        assertEquals(2, verticalLayer.blurPasses)
        assertTrue(verticalLayer.blurSeparable)
        val verticalParams = assertNotNull(verticalLayer.blurParams)
        assertEquals(2f, verticalParams[0])
        assertEquals(1f, verticalParams[3])
        val uniform = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.uniform(Dp(2f))),
            )
        }
        val uniformLayer = assertNotNull(uniform.draws.single().layer)
        assertNotNull(uniformLayer.blurParams)
        assertEquals(0f, uniformLayer.blurParams!![0])
        assertFalse(uniformLayer.blurSeparable)
        val radial = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(
                    BlurRadiusSpec.radialGradient(
                        listOf(BlurStop(0f, Dp(0f)), BlurStop(1f, Dp(3f))),
                        center = cn.enaium.compencil.geometry.DpOffset(Dp(16f), Dp(16f)),
                        fallOffRadius = Dp(16f),
                    ),
                ),
            )
        }
        val radialLayer = assertNotNull(radial.draws.single().layer)
        assertEquals(4f, radialLayer.blurParams!![0])
        val multiStop = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(
                    BlurRadiusSpec.verticalGradient(
                        listOf(BlurStop(0f, Dp(0f)), BlurStop(0.5f, Dp(1f)), BlurStop(1f, Dp(2f))),
                    ),
                ),
            )
        }
        val multiStopLayer = assertNotNull(multiStop.draws.single().layer)
        assertNotNull(multiStopLayer.progressive)
        assertNotNull(multiStopLayer.blurStops)
        assertEquals(BLUR_LUT_SIZE * 4, multiStopLayer.blurStops!!.size)
        assertEquals(6f, multiStopLayer.blurParams!![0])
        assertEquals(2, multiStopLayer.blurPasses)
        val grain = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(
                    BlurRadiusSpec.verticalGradient(Dp(0f), Dp(2f)),
                    grainIntensity = 0.25f,
                ),
            )
        }
        val grainLayer = assertNotNull(grain.draws.single().layer)
        assertNotNull(grainLayer.blurStops)
        assertEquals(6f, grainLayer.blurParams!![0])
        val uniformGrain = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.uniform(Dp(2f)), grainIntensity = 0.25f),
            )
        }
        val uniformGrainLayer = assertNotNull(uniformGrain.draws.single().layer)
        assertNotNull(uniformGrainLayer.blurStops)
        assertEquals(9f, uniformGrainLayer.blurParams!![0])
        val nine = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.uniform(Dp(9f))),
            )
        }
        val nineLayer = assertNotNull(nine.draws.single().layer)
        assertNotNull(nineLayer.blurParams)
        assertNull(nineLayer.blurStops)
        val tooLarge = frame {
            drawLayer(
                Rect(0f, 0f, 32f, 32f), content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.uniform(Dp(33f))),
            )
        }
        assertNull(tooLarge.draws.single().layer)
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
    fun supportedBlendModesUseGpuPipelinesAndOthersUseTheExplicitSoftwareReference() {
        val supported = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue), blendMode = BlendMode.Multiply)
        }.build()
        assertFalse(supported.requiresSoftwareBlend())
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue), blendMode = BlendMode.Overlay)
        }.build()
        assertTrue(list.requiresSoftwareBlend())
        val fallback = list.rasterizedFallback(32, 32, Color.Transparent)
        val image = assertNotNull(fallback.commands.filterIsInstance<cn.enaium.compencil.graphics.DrawCommand.DrawImage>().singleOrNull())
        assertEquals(32, image.image.width)
        assertEquals(32, image.image.height)
        // The reference compositor must apply Overlay (red remains red over blue),
        // not silently draw source-over.
        assertEquals(0xFFFF0000.toInt(), image.image.pixel(16, 16))
    }

    @Test
    fun nonSeparableDrawsAreIsolatedIntoGpuBlendLayersInOrder() {
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
            drawRect(Rect(4f, 4f, 28f, 28f), Brush.Solid(Color.Blue), blendMode = BlendMode.Overlay)
            drawRoundRect(
                Rect(8f, 8f, 24f, 24f), CornerRadius.all(4f),
                Brush.Solid(Color.Green), blendMode = BlendMode.Difference,
            )
            drawRect(Rect(0f, 0f, 16f, 16f), Brush.Solid(Color.White), blendMode = BlendMode.Multiply)
        }.build()
        val isolated = list.isolateSoftwareBlends()
        assertEquals(4, isolated.commands.size)
        assertTrue(isolated.commands[0] is cn.enaium.compencil.graphics.DrawCommand.DrawRect)
        val overlay = assertNotNull(
            isolated.commands[1] as? cn.enaium.compencil.graphics.DrawCommand.DrawLayer,
        )
        assertEquals(BlendMode.Overlay, overlay.blendMode)
        assertEquals(Rect(4f, 4f, 28f, 28f), overlay.bounds)
        val overlaySource = overlay.content.commands.single() as cn.enaium.compencil.graphics.DrawCommand.DrawRect
        assertEquals(BlendMode.SrcOver, overlaySource.blendMode)
        assertEquals(Rect(4f, 4f, 28f, 28f), overlaySource.rect)
        val difference = assertNotNull(
            isolated.commands[2] as? cn.enaium.compencil.graphics.DrawCommand.DrawLayer,
        )
        assertEquals(BlendMode.Difference, difference.blendMode)
        assertTrue(
            difference.content.commands.single() is cn.enaium.compencil.graphics.DrawCommand.DrawRoundRect,
        )
        val multiply = isolated.commands[3] as cn.enaium.compencil.graphics.DrawCommand.DrawRect
        assertEquals(BlendMode.Multiply, multiply.blendMode)
    }

    @Test
    fun nonSeparableLayersAndNestedContentAreIsolatedRecursively() {
        val nested = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 16f, 16f), Brush.Solid(Color.Blue), blendMode = BlendMode.Hue)
        }.build()
        val list = DisplayListBuilder().apply {
            drawLayer(
                Rect(0f, 0f, 32f, 32f),
                DisplayListBuilder().apply {
                    drawRect(Rect(2f, 2f, 30f, 30f), Brush.Solid(Color.White))
                    drawLayer(Rect(4f, 4f, 20f, 20f), nested)
                }.build(),
                blendMode = BlendMode.ColorDodge,
            )
        }.build()
        val isolated = list.isolateSoftwareBlends()
        val outer = isolated.commands.single() as cn.enaium.compencil.graphics.DrawCommand.DrawLayer
        assertEquals(BlendMode.ColorDodge, outer.blendMode)
        val filteredLayer = outer.content.commands.single() as cn.enaium.compencil.graphics.DrawCommand.DrawLayer
        assertEquals(BlendMode.SrcOver, filteredLayer.blendMode)
        val innerLayer = filteredLayer.content.commands[1] as cn.enaium.compencil.graphics.DrawCommand.DrawLayer
        val innerHue = innerLayer.content.commands.single() as cn.enaium.compencil.graphics.DrawCommand.DrawLayer
        assertEquals(BlendMode.Hue, innerHue.blendMode)
        val hueSource = innerHue.content.commands.single() as cn.enaium.compencil.graphics.DrawCommand.DrawRect
        assertEquals(BlendMode.SrcOver, hueSource.blendMode)
    }

    @Test
    fun nonSeparableCpuFilteredLayerKeepsGpuBlendLayerContract() {
        val content = DisplayListBuilder().apply {
            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.White))
        }.build()
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
            drawLayer(
                Rect(0f, 0f, 32f, 32f),
                content,
                ImageFilter.ProgressiveBlur(BlurRadiusSpec.uniform(Dp(33f))),
                blendMode = BlendMode.Overlay,
            )
        }.build()
        val isolated = list.isolateSoftwareBlends()
        val frame = DeviceFrame(
            list = isolated,
            width = 32,
            height = 32,
            table = ParameterTable(),
            enableGpuBlur = true,
            enableGpuLayers = true,
        )
        assertEquals(2, frame.draws.size)
        val draw = frame.draws.single { it.layer != null }
        val layer = assertNotNull(draw.layer)
        assertEquals(BlendMode.Overlay, layer.blendMode)
        assertEquals(BlendMode.Overlay, draw.blendMode)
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
            pushClip(Rect(0f, 0f, 120f, 120f), CornerRadius(12f))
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

    @Test
    fun gpuYuvExternalFrameUsesExternalDrawOnlyWhenBackendOptsIn() {
        val handle = cn.enaium.compencil.graphics.ExternalImageHandle.Yuv(
            8, 8, cn.enaium.compencil.graphics.OffscreenPixelFormat.NV12,
            listOf(ByteArray(64), ByteArray(32)),
        )
        val external = cn.enaium.compencil.graphics.ExternalFrame(
            cn.enaium.compencil.graphics.OffscreenFrameInfo(
                cn.enaium.compencil.graphics.OffscreenFrameSize(8, 8),
                format = cn.enaium.compencil.graphics.OffscreenPixelFormat.NV12,
            ),
            handle,
        )
        val list = DisplayListBuilder().apply {
            drawExternalFrame(external, Rect(0f, 0f, 8f, 8f))
        }.build()
        val gpu = DeviceFrame(list, 8, 8, ParameterTable(), enableGpuYuv = true).draws.single()
        assertEquals(external, gpu.external)
        val cpu = DeviceFrame(list, 8, 8, ParameterTable()).draws.single()
        assertNull(cpu.external)
        assertTrue(cpu.imageFast != null || cpu.image != null)
    }
}
