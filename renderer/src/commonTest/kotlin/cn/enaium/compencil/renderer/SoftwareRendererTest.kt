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
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ColorMatrix
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.compositeBlend
import cn.enaium.compencil.graphics.filtered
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
    fun semiTransparentImagesMatchAcrossAlignedAndScaledPaths() {
        val image = ImageBitmap.filled(2, 2, 0x80FF0000.toInt())
        val aligned = SoftwareRenderer(2, 2, Color.Black).apply {
            render(DisplayListBuilder().apply {
                drawImage(image, Rect(0f, 0f, 2f, 2f))
            }.build())
        }
        val scaled = SoftwareRenderer(4, 4, Color.Black).apply {
            render(DisplayListBuilder().apply {
                drawImage(
                    image,
                    Rect(0f, 0f, 4f, 4f),
                    filterQuality = cn.enaium.compencil.graphics.FilterQuality.Nearest,
                )
            }.build())
        }
        val alignedPixel = Color.fromArgb(aligned.pixels[0])
        val scaledPixel = Color.fromArgb(scaled.pixels[0])
        assertEquals(alignedPixel, scaledPixel)
        assertTrue(alignedPixel.red in 120..136, "source alpha applied more than once: $alignedPixel")
        assertEquals(255, alignedPixel.alpha)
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
    fun translatedAndRotatedImagesHonorTheActiveMatrix() {
        val image = ImageBitmap(
            2,
            2,
            intArrayOf(
                Color.Red.toArgb(), Color.Green.toArgb(),
                Color.Blue.toArgb(), Color.White.toArgb(),
            ),
        )
        val renderer = renderer(100, 100)
        renderer.render(DisplayListBuilder().apply {
            pushTransform(Matrix.translation(40f, 30f))
            drawImage(image, Rect(0f, 0f, 20f, 20f), filterQuality = cn.enaium.compencil.graphics.FilterQuality.Nearest)
            popTransform()
        }.build())
        assertEquals(Color.Red, renderer.pixel(42, 32))
        assertEquals(Color.Green, renderer.pixel(53, 32))
        assertEquals(Color.Blue, renderer.pixel(42, 43))
        assertEquals(Color.White, renderer.pixel(53, 43))
        assertEquals(Color.Transparent, renderer.pixel(5, 5))

        val rotated = renderer(100, 100)
        rotated.render(DisplayListBuilder().apply {
            pushTransform(Matrix.translation(60f, 10f) * Matrix.rotation(90f))
            drawImage(image, Rect(0f, 0f, 20f, 20f), filterQuality = cn.enaium.compencil.graphics.FilterQuality.Nearest)
            popTransform()
        }.build())
        val pixels = rotated.pixels.toSet()
        assertTrue(Color.Red.toArgb() in pixels)
        assertTrue(Color.Green.toArgb() in pixels)
        assertTrue(Color.Blue.toArgb() in pixels)
        assertTrue(Color.White.toArgb() in pixels)
        assertEquals(Color.Transparent, rotated.pixel(55, 5))
    }

    @Test
    fun translatedAndRotatedTextHonorTheActiveMatrix() {
        val layout = TextMeasurer(BitmapTextEngine, Density.Default).measure("A", maxWidth = 200)
        val mask = layout.mask
        val translated = renderer(200, 100)
        translated.render(DisplayListBuilder().apply {
            pushTransform(Matrix.translation(30f, 20f))
            drawText(Offset.Zero, layout, Color.White)
            popTransform()
        }.build())
        var translatedPixels = 0
        var originPixels = 0
        for (y in 0 until translated.height) {
            for (x in 0 until translated.width) {
                if ((translated.pixels[y * translated.width + x] ushr 24) == 0) continue
                if (x in 30 until 30 + mask.width && y in 20 until 20 + mask.height) translatedPixels++
                if (x < mask.width && y < mask.height) originPixels++
            }
        }
        assertTrue(translatedPixels > 20, "translated text produced $translatedPixels pixels")
        assertEquals(0, originPixels)

        val rotated = renderer(200, 100)
        rotated.render(DisplayListBuilder().apply {
            pushTransform(Matrix.translation(60f, 30f) * Matrix.rotation(90f))
            drawText(Offset.Zero, layout, Color.White)
            popTransform()
        }.build())
        var rotatedPixels = 0
        var unrotatedOriginPixels = 0
        for (y in 0 until rotated.height) {
            for (x in 0 until rotated.width) {
                if ((rotated.pixels[y * rotated.width + x] ushr 24) == 0) continue
                if (x in 60 - mask.height until 60 && y in 30 until 30 + mask.width) rotatedPixels++
                if (x < mask.width && y < mask.height) unrotatedOriginPixels++
            }
        }
        assertTrue(rotatedPixels > 20, "rotated text produced $rotatedPixels pixels")
        assertEquals(0, unrotatedOriginPixels)
    }

    @Test
    fun transformedGradientsSampleInLocalCoordinates() {
        val translated = renderer(140, 20)
        translated.render(DisplayListBuilder().apply {
            pushTransform(Matrix.translation(30f, 0f))
            drawRect(
                Rect(0f, 0f, 100f, 20f),
                Brush.Linear(Offset.Zero, Offset(100f, 0f), listOf(Color.Black, Color.White)),
            )
            popTransform()
        }.build())
        assertTrue(translated.pixel(35, 10).red < 30)
        assertTrue(translated.pixel(125, 10).red > 220)
        assertEquals(Color.Transparent, translated.pixel(10, 10))

        val scaled = renderer(100, 20)
        scaled.render(DisplayListBuilder().apply {
            pushTransform(Matrix.scale(2f, 2f))
            drawRect(
                Rect(0f, 0f, 50f, 10f),
                Brush.Linear(Offset.Zero, Offset(50f, 0f), listOf(Color.Black, Color.White)),
            )
            popTransform()
        }.build())
        assertTrue(scaled.pixel(20, 10).red < 140, "scaled gradient started late: ${scaled.pixel(20, 10)}")
        assertTrue(scaled.pixel(90, 10).red > 200, "scaled gradient ended early: ${scaled.pixel(90, 10)}")
    }

    @Test
    fun perDrawBlendModesMatchReferenceComposition() {
        val backdrop = Color.fromArgb(0xFF804020.toInt())
        val source = Color.fromArgb(0xFF2060C0.toInt())
        val modes = listOf(
            BlendMode.Clear,
            BlendMode.Src,
            BlendMode.Dst,
            BlendMode.SrcIn,
            BlendMode.DstIn,
            BlendMode.SrcOut,
            BlendMode.DstOut,
            BlendMode.SrcAtop,
            BlendMode.DstAtop,
            BlendMode.Xor,
            BlendMode.Plus,
            BlendMode.Modulate,
            BlendMode.Multiply,
            BlendMode.Screen,
            BlendMode.Overlay,
            BlendMode.Darken,
            BlendMode.Lighten,
            BlendMode.ColorDodge,
            BlendMode.ColorBurn,
            BlendMode.HardLight,
            BlendMode.SoftLight,
            BlendMode.Difference,
            BlendMode.Exclusion,
            BlendMode.Hue,
            BlendMode.Saturation,
            BlendMode.Color,
            BlendMode.Luminosity,
        )
        val rendered = modes.associateWith { mode ->
            val renderer = renderer(8, 8)
            renderer.render(DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(backdrop))
                drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(source), blendMode = mode)
            }.build())
            renderer.pixel(4, 4)
        }
        for (mode in modes) {
            val expected = compositeBlend(source, backdrop, mode)
            assertEquals(expected.toArgb(), rendered.getValue(mode).toArgb(), "mode $mode diverged")
        }
        assertTrue(
            rendered.getValue(BlendMode.Multiply).toArgb() != rendered.getValue(BlendMode.Screen).toArgb(),
            "Multiply and Screen produced identical pixels",
        )
        assertTrue(
            rendered.getValue(BlendMode.Multiply).toArgb() != compositeBlend(source, backdrop, BlendMode.SrcOver).toArgb(),
            "Multiply silently behaved like SrcOver",
        )
    }

    @Test
    fun layerBlendModeCompositesTheWholeSubtree() {
        val renderer = renderer(8, 8)
        val content = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(Color.Blue))
            drawRect(Rect(0f, 0f, 4f, 8f), Brush.Solid(Color.Red))
        }.build()
        renderer.render(DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(Color(0xFF808080)))
            drawLayer(Rect(0f, 0f, 8f, 8f), content, alpha = 1f, blendMode = BlendMode.Multiply)
        }.build())
        // Blue multiply over mid-gray yields a darker blue; red multiply yields a darker red.
        assertTrue(renderer.pixel(6, 4).blue < 200 && renderer.pixel(6, 4).red < 10)
        assertTrue(renderer.pixel(2, 4).red < 200 && renderer.pixel(2, 4).blue < 10)
        val sourceOver = renderer(8, 8)
        sourceOver.render(DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(Color(0xFF808080)))
            drawLayer(Rect(0f, 0f, 8f, 8f), content)
        }.build())
        assertTrue(
            renderer.pixel(6, 4).toArgb() != sourceOver.pixel(6, 4).toArgb(),
            "layer blend mode was ignored",
        )
    }

    @Test
    fun colorMatrixOffsetAndChainFiltersApplyToLayers() {
        val swapRedBlue = ColorMatrix(
            floatArrayOf(
                0f, 0f, 1f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                1f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val content = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 4f, 4f), Brush.Solid(Color.Red))
        }.build()

        val matrixRenderer = renderer(10, 10)
        matrixRenderer.render(DisplayListBuilder().apply {
            drawLayer(Rect(0f, 0f, 10f, 10f), content, ImageFilter.color(ColorFilter.colorMatrix(swapRedBlue)))
        }.build())
        assertEquals(Color.Blue, matrixRenderer.pixel(1, 1))

        val offsetRenderer = renderer(10, 10)
        offsetRenderer.render(DisplayListBuilder().apply {
            drawLayer(Rect(0f, 0f, 10f, 10f), content, ImageFilter.offset(3f, 0f))
        }.build())
        assertEquals(Color.Transparent, offsetRenderer.pixel(1, 1))
        assertEquals(Color.Red, offsetRenderer.pixel(4, 1))
        assertEquals(Color.Transparent, offsetRenderer.pixel(8, 1))

        val chainRenderer = renderer(10, 10)
        chainRenderer.render(DisplayListBuilder().apply {
            drawLayer(
                Rect(0f, 0f, 10f, 10f),
                content,
                ImageFilter.chain(
                    outer = ImageFilter.color(ColorFilter.colorMatrix(swapRedBlue)),
                    inner = ImageFilter.offset(2f, 1f),
                ),
            )
        }.build())
        assertEquals(Color.Transparent, chainRenderer.pixel(1, 2))
        assertEquals(Color.Blue, chainRenderer.pixel(3, 2))
    }

    @Test
    fun blurLayerEdgeModesAreRelativeToLayerBounds() {
        val content = DisplayListBuilder().apply {
            drawRect(Rect(10f, 10f, 30f, 30f), Brush.Solid(Color.Red))
        }.build()

        val clamped = renderer(40, 40)
        clamped.render(DisplayListBuilder().apply {
            drawLayer(Rect(10f, 10f, 30f, 30f), content, ImageFilter.Blur(3f, 3f, TileMode.Clamp))
        }.build())
        assertEquals(255, clamped.pixel(10, 20).alpha)
        assertEquals(255, clamped.pixel(29, 20).alpha)
        assertEquals(0, clamped.pixel(8, 20).alpha)

        val decal = renderer(40, 40)
        decal.render(DisplayListBuilder().apply {
            drawLayer(Rect(10f, 10f, 30f, 30f), content, ImageFilter.Blur(3f, 3f, TileMode.Decal))
        }.build())
        val halo = decal.pixel(7, 20)
        assertTrue(halo.alpha in 1..254, "expected blur halo outside layer bounds, alpha=${halo.alpha}")
        assertTrue(halo.red > 250)
        assertTrue(decal.pixel(20, 20).alpha >= 240)
    }

    @Test
    fun backdropBlurMatchesFullFrameReferenceInsideBounds() {
        val width = 48
        val height = 40
        fun background(builder: DisplayListBuilder) = with(builder) {
            drawRect(Rect(0f, 0f, 24f, 40f), Brush.Solid(Color(0xFFAA3311)))
            drawRect(Rect(24f, 0f, 48f, 40f), Brush.Solid(Color(0xFF1155CC)))
            drawRect(Rect(10f, 8f, 30f, 26f), Brush.Solid(Color(0xFF22CC44)))
        }
        val base = renderer(width, height)
        base.render(DisplayListBuilder().apply { background(this) }.build())
        val blurredFull = ImageBitmap(width, height, base.pixels.copyOf())
            .filtered(ImageFilter.Blur(3f, 3f, TileMode.Clamp))
        val expected = base.pixels.copyOf()
        for (y in 10 until 28) {
            for (x in 14 until 34) expected[y * width + x] = blurredFull.pixels[y * width + x]
        }
        val actual = renderer(width, height)
        actual.render(DisplayListBuilder().apply {
            background(this)
            drawBackdropBlur(Rect(14f, 10f, 34f, 28f), 3f, 3f)
        }.build())
        assertTrue(expected.contentEquals(actual.pixels), "localized backdrop blur diverged from full-frame reference")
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
