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
import cn.enaium.compencil.geometry.DpOffset
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.*
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLPoint
import kotlin.test.assertEquals

/** Exercises the selected driver in a process that owns the platform's main thread. */
fun main(args: Array<String>) {
    val backend = SdlRendererPreference.valueOf(args.single())
    SDL.setMainReady()
    gpuCheck(SDL.init(SDLInitFlags.VIDEO), "SDL video initialization")
    try {
        SdlDeviceWindow.openExact(WindowConfig("Compencil device readback",64,48),backend).use { surface ->
            val windowId = surface.window.id
            val clippedBorderList = DisplayListBuilder().apply {
                drawRoundRect(Rect(0f, 0f, 32f, 32f), CornerRadius.all(2f), Brush.Solid(Color.Black))
                pushClip(Rect(0f, 0f, 32f, 32f), CornerRadius.Zero)
                pushClip(Rect(0f, 0f, 15f, 32f), CornerRadius.Zero)
                drawBorder(Rect(2f, 2f, 30f, 30f), CornerRadius.all(4f), Color.White, 2f)
                popClip()
                popClip()
            }.build()
            surface.drawOffscreen(clippedBorderList, 32, 32)
            val clippedRgba = surface.renderer.readPixels().rgba
            fun clippedRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((clippedRgba[at].toInt() and 255) shl 16) or
                    ((clippedRgba[at + 1].toInt() and 255) shl 8) or
                    (clippedRgba[at + 2].toInt() and 255)
            }
            assertEquals(
                0,
                clippedRgb(14, 16),
                "clipped border leaked a seam along the clip boundary: " +
                    "center=${clippedRgb(14, 16)} left=${clippedRgb(13, 16)} right=${clippedRgb(15, 16)} " +
                    "up=${clippedRgb(14, 15)} down=${clippedRgb(14, 17)} corner=${clippedRgb(10, 2)}",
            )
            check((clippedRgb(10, 2) and 255) > 180) { "clipped border top edge was lost: ${clippedRgb(10, 2)}" }
            fun checkCrispStroke(rect: Rect, height: Int) {
                val list = DisplayListBuilder().apply {
                    drawRoundRect(Rect(0f, 0f, 500f, height.toFloat()), CornerRadius.all(2f), Brush.Solid(Color.Blue))
                    drawPath(Path().addRect(rect).strokeOutline(Stroke(6f)), Brush.Solid(Color.Red), 1f)
                }.build()
                surface.drawOffscreen(list, 500, height)
                val pixels = surface.renderer.readPixels().rgba
                fun rgb(x: Int, y: Int): Int {
                    val at = (y * 500 + x) * 4
                    return ((pixels[at].toInt() and 255) shl 16) or
                        ((pixels[at + 1].toInt() and 255) shl 8) or
                        (pixels[at + 2].toInt() and 255)
                }
                val y = (rect.top + rect.bottom).toInt() / 2
                val ring = (37..42).map { rgb(it, y) }
                check(ring.all { ((it shr 16) and 255) > 200 && (it and 255) < 60 }) {
                    "stroked path blurred: mid=${ring.map { it.toString(16) }}"
                }
                val outside = listOf(rgb(36, y), rgb(43, y))
                check(outside.all { (it and 255) > 200 && ((it shr 16) and 255) < 60 }) {
                    "stroked path widened: outside=${outside.map { it.toString(16) }}"
                }
            }
            checkCrispStroke(Rect(40f, 40f, 200f, 120f), 160)
            checkCrispStroke(Rect(40f, 40f, 440f, 160f), 200)
            val image = ImageBitmap.filled(1,1,0xFF00FF00.toInt())
            val ramp = ImageBitmap(2, 1, intArrayOf(0xff000000.toInt(), -1))
            val glyph = TextLayout(3, 3, listOf(TextLine("I", 0, 0, 3, 3)),
                ImageBitmap.filled(3, 3, -1), 6, TextDecoration.Underline, 3)
            for (frame in 0..3) {
                if (frame == 1) {
                    surface.window.size = SDLPoint(80,60)
                    SDL.pumpEvents()
                    image.pixels[0] = 0xFF0000FF.toInt()
                }
                if (frame == 3) {
                    val before = surface.renderer
                    surface.recover(SdlDeviceLost("Injected device reset"))
                    check(surface.renderer !== before && surface.renderer.name == before.name)
                    assertEquals(windowId, surface.window.id, "Recovery must preserve the host window")
                }
                val size = surface.window.sizeInPixels
                val renderer = surface.renderer
                val list = DisplayListBuilder().apply {
                    drawRect(Rect(0f,0f,64f,48f),Brush.Solid(Color.Black))
                    drawRect(Rect(2f,2f,14f,14f),Brush.Solid(Color(0xFFFF0000UL)))
                    pushTransform(Matrix.translation(18f,2f))
                    pushClip(Rect(0f,0f,16f,16f),CornerRadius.all(8f))
                    drawImage(image,Rect(0f,0f,16f,16f))
                    popClip(); popTransform()
                    drawPath(Path().addRect(Rect(38f,2f,56f,18f)).addRect(Rect(42f,6f,52f,14f)),
                        Brush.Solid(Color.White),fillType=PathFillType.EvenOdd)
                    pushAlpha(0.5f)
                    drawRect(Rect(2f,22f,22f,34f), Brush.Linear(Offset(2f,0f),Offset(22f,0f),listOf(Color.Black,Color.White)))
                    popAlpha()
                    drawBorder(Rect(28f,22f,40f,34f),CornerRadius.all(3f),Color.White,8f)
                    drawText(Offset(2f, 38f), glyph, Color(0xFFFF00FFUL))
                    drawLine(Offset(12f, 39f), Offset(20f, 39f), Color.White, 3f)
                    drawCircle(Offset(32f, 40f), 4f, Brush.Radial(Offset(32f, 40f), 4f, listOf(Color.White, Color.Black)))
                    drawShadow(Rect(42f, 36f, 46f, 40f), CornerRadius.Zero, Color.White,
                        blurRadius = 2f, offsetX = 4f, offsetY = 3f)
                    // Sample one bitmap with alternating filters, including across intervening geometry.
                    drawImage(ramp, Rect(54f, 20f, 62f, 24f), filterQuality = FilterQuality.Nearest)
                    drawRect(Rect(52f, 28f, 54f, 32f), Brush.Solid(Color.White))
                    drawImage(ramp, Rect(54f, 24f, 62f, 28f), filterQuality = FilterQuality.Bilinear)
                    drawImage(ramp, Rect(54f, 28f, 62f, 32f), filterQuality = FilterQuality.Nearest)
                    val overlap = Rect(54f, 36f, 62f, 44f)
                    repeat(35) { drawRect(overlap, Brush.Solid(Color(0xffff0000UL))) }
                    drawRect(overlap, Brush.Solid(Color(0xff0000ffUL)), alpha = 0.5f)
                }
                surface.drawFrame(list.build(), size.x, size.y)
                val snapshot = renderer.readPixels()
                val bytes = snapshot.rgba
                fun rgb(x: Int,y: Int) : Int {
                    val at = (y * snapshot.width + x) * 4
                    return ((bytes[at].toInt() and 255) shl 16) or ((bytes[at+1].toInt() and 255) shl 8) or (bytes[at+2].toInt() and 255)
                }
                assertEquals(0xff0000,rgb(8,8),"solid")
                assertEquals(if (frame==0) 0x00ff00 else 0x0000ff,rgb(25,9),"transformed mutable image")
                assertEquals(0,rgb(18,2),"rounded clip corner")
                assertEquals(0xffffff,rgb(39,9),"outer path")
                assertEquals(0,rgb(46,9),"path hole")
                check((rgb(12,26) and 255) in 64..70) { "gradient with alpha: ${rgb(12,26)}" }
                assertEquals(0xffffff,rgb(34,28),"wide rounded border")
                assertEquals(0xff00ff, rgb(3, 39), "tinted text mask")
                assertEquals(0xff00ff, rgb(3, 43), "text decoration")
                assertEquals(0xffffff, rgb(16, 39), "line stroke")
                check((rgb(32, 40) and 255) > (rgb(34, 40) and 255)) { "radial brush" }
                check((rgb(48, 41) and 255) > 80 && rgb(42, 36) == 0) { "offset shadow" }
                assertEquals(0, rgb(57, 22), "nearest sampling before a filter change")
                check((rgb(57, 26) and 255) in 92..100) { "bilinear ramp: ${rgb(57, 26)}" }
                assertEquals(0, rgb(57, 30), "nearest sampling after a filter change")
                val blended = rgb(58, 38)
                check((blended shr 16) in 126..129 && (blended and 0xff00) == 0 && (blended and 255) in 126..129) {
                    "Painter's order across batches: $blended"
                }
                println("${renderer.name} ${renderer.width}x${renderer.height} frame $frame: pixel readback and presentation passed")
            }
            val smallFrame = ImageBitmap.filled(480, 270, 0xFF00FF00.toInt())
            val largePhoto = ImageBitmap.filled(1536, 1004, 0xFFFF0000.toInt())
            surface.drawFrame(DisplayListBuilder().apply {
                drawImage(smallFrame, Rect(0f, 0f, 32f, 32f))
            }.build(), 64, 48)
            fun probeRgb(bytes: ByteArray, width: Int, x: Int, y: Int): Int {
                val at = (y * width + x) * 4
                return ((bytes[at].toInt() and 255) shl 16) or
                    ((bytes[at + 1].toInt() and 255) shl 8) or
                    (bytes[at + 2].toInt() and 255)
            }
            assertEquals(0x00FF00, probeRgb(surface.renderer.readPixels().rgba, 64, 16, 16), "first atlas frame")
            surface.drawFrame(DisplayListBuilder().apply {
                drawImage(largePhoto, Rect(0f, 0f, 32f, 32f))
            }.build(), 64, 48)
            assertEquals(0xFF0000, probeRgb(surface.renderer.readPixels().rgba, 64, 16, 16), "rebuilt atlas frame")
            val premultiplied = ImageBitmap.filled(32, 32, 0x80FF0000.toInt()).toPremultiplied()
            surface.drawFrame(DisplayListBuilder().apply {
                drawImage(premultiplied, Rect(0f, 0f, 32f, 32f))
            }.build(), 64, 48)
            val premultipliedPixel = probeRgb(surface.renderer.readPixels().rgba, 64, 16, 16)
            check((premultipliedPixel shr 16) > 240) {
                "premultiplied image was double-multiplied: $premultipliedPixel"
            }
            val pathClip = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                pushClipPath(Path().addRect(Rect(8f, 8f, 24f, 24f)))
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color(0xFF00FF00UL)))
                popClip()
            }.build()
            surface.drawFrame(pathClip, 32, 32)
            val pathRgba = surface.renderer.readPixels().rgba
            fun pathRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((pathRgba[at].toInt() and 255) shl 16) or ((pathRgba[at + 1].toInt() and 255) shl 8) or
                    (pathRgba[at + 2].toInt() and 255)
            }
            assertEquals(0x00ff00, pathRgb(16, 16), "path clip inside")
            assertEquals(0, pathRgb(2, 2), "path clip outside")
            assertEquals(0, pathRgb(28, 28), "path clip outside")
            val layerContent = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
            }.build()
            val layerList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 32f, 32f), layerContent,
                    cn.enaium.compencil.graphics.ImageFilter.color(
                        cn.enaium.compencil.graphics.ColorFilter.tint(Color.Blue)))
            }.build()
            surface.drawFrame(layerList, 32, 32)
            val layerRgba = surface.renderer.readPixels().rgba
            val layerPixel = ((layerRgba[(16 * 32 + 16) * 4].toInt() and 255) shl 16) or
                ((layerRgba[(16 * 32 + 16) * 4 + 1].toInt() and 255) shl 8) or
                (layerRgba[(16 * 32 + 16) * 4 + 2].toInt() and 255)
            assertEquals(0x0000ff, layerPixel, "graphics layer filter")
            val blurContent = DisplayListBuilder().apply {
                drawRect(Rect(12f, 12f, 20f, 20f), Brush.Solid(Color.Red))
            }.build()
            val blurList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 32f, 32f), blurContent,
                    cn.enaium.compencil.graphics.ImageFilter.blur(2f))
            }.build()
            surface.drawFrame(blurList, 32, 32)
            val blurRgba = surface.renderer.readPixels().rgba
            fun blurRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((blurRgba[at].toInt() and 255) shl 16) or ((blurRgba[at + 1].toInt() and 255) shl 8) or
                    (blurRgba[at + 2].toInt() and 255)
            }
            check((blurRgb(16, 16) shr 16) > 200) { "blurred layer center: ${blurRgb(16, 16)}" }
            check((blurRgb(11, 16) shr 16) > 0) { "GPU blur did not spread outside the source rect" }
            val splitContent = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 16f, 32f), Brush.Solid(Color(0xFFFF0000UL)))
                drawRect(Rect(16f, 0f, 32f, 32f), Brush.Solid(Color(0xFF0000FFUL)))
            }.build()
            val progressiveList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), splitContent,
                    ImageFilter.ProgressiveBlur(BlurRadiusSpec.verticalGradient(Dp(0f), Dp(6f))),
                )
            }.build()
            surface.drawFrame(progressiveList, 32, 32)
            val progressiveRgba = surface.renderer.readPixels().rgba
            fun progressiveRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((progressiveRgba[at].toInt() and 255) shl 16) or
                    ((progressiveRgba[at + 1].toInt() and 255) shl 8) or
                    (progressiveRgba[at + 2].toInt() and 255)
            }
            val topSharpLeft = progressiveRgb(15, 1)
            val topSharpRight = progressiveRgb(16, 1)
            val bottomBlurredLeft = progressiveRgb(15, 30)
            val bottomBlurredRight = progressiveRgb(16, 30)
            val softwareReference = cn.enaium.compencil.renderer.SoftwareRenderer(32, 32, Color.Black)
            softwareReference.render(progressiveList)
            fun referenceRgb(x: Int, y: Int): Int {
                val pixel = softwareReference.pixels[y * 32 + x]
                return ((pixel ushr 16) and 255) shl 16 or (((pixel ushr 8) and 255) shl 8) or (pixel and 255)
            }
            fun channelTolerance(actual: Int, expected: Int, label: String, tolerance: Int = 32) {
                val differences = listOf(
                    ((actual shr 16) and 255) - ((expected shr 16) and 255),
                    ((actual shr 8) and 255) - ((expected shr 8) and 255),
                    (actual and 255) - (expected and 255),
                )
                check(differences.all { kotlin.math.abs(it) <= tolerance }) {
                    "$label GPU=${actual.toString(16)} CPU ref=${expected.toString(16)}"
                }
            }
            check((topSharpLeft shr 16) > 200 && (topSharpLeft and 255) < 60) {
                "progressive blur top should stay sharp red: ${topSharpLeft.toString(16)}"
            }
            check((topSharpRight and 255) > 200 && (topSharpRight shr 16) < 60) {
                "progressive blur top should stay sharp blue: ${topSharpRight.toString(16)}"
            }
            check((bottomBlurredLeft shr 16) in 40..220 && (bottomBlurredLeft and 255) in 40..220) {
                "progressive blur bottom left should mix: ${bottomBlurredLeft.toString(16)}"
            }
            check((bottomBlurredRight shr 16) in 40..220 && (bottomBlurredRight and 255) in 40..220) {
                "progressive blur bottom right should mix: ${bottomBlurredRight.toString(16)}"
            }
            for (y in listOf(1, 8, 16, 30)) {
                channelTolerance(progressiveRgb(15, y), referenceRgb(15, y), "progressive left y=$y")
                channelTolerance(progressiveRgb(16, y), referenceRgb(16, y), "progressive right y=$y")
            }
            val radialContent = DisplayListBuilder().apply {
                drawRect(Rect(0f, 16f, 32f, 32f), Brush.Solid(Color(0xFFFF0000UL)))
            }.build()
            val radialList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), radialContent,
                    ImageFilter.ProgressiveBlur(
                        BlurRadiusSpec.radialGradient(
                            0f.dp, 6f.dp, DpOffset(Dp(16f), Dp(16f)), 12f.dp,
                        ),
                    ),
                )
            }.build()
            surface.drawFrame(radialList, 32, 32)
            val radialRgba = surface.renderer.readPixels().rgba
            fun radialRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((radialRgba[at].toInt() and 255) shl 16) or
                    ((radialRgba[at + 1].toInt() and 255) shl 8) or
                    (radialRgba[at + 2].toInt() and 255)
            }
            val radialReachable = radialRgb(16, 20)
            check((radialReachable shr 16) in 1..254 && (radialReachable and 255) < 200) {
                "radial progressive blur should mix around the center: ${radialReachable.toString(16)}"
            }
            val largeBlurList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 64f, 64f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 64f, 64f), DisplayListBuilder().apply {
                    drawRect(Rect(26f, 26f, 38f, 38f), Brush.Solid(Color.Red))
                }.build(), ImageFilter.blur(6f, 6f))
            }.build()
            surface.drawFrame(largeBlurList, 64, 64)
            val largeRgba = surface.renderer.readPixels().rgba
            fun largeRgb(x: Int, y: Int): Int {
                val at = (y * 64 + x) * 4
                return ((largeRgba[at].toInt() and 255) shl 16) or
                    ((largeRgba[at + 1].toInt() and 255) shl 8) or
                    (largeRgba[at + 2].toInt() and 255)
            }
            check((largeRgb(32, 32) shr 16) in 50..254) { "large blur center: ${largeRgb(32, 32).toString(16)}" }
            check(largeRgb(16, 32) shr 16 in 1..150) {
                "large blur did not spread to a 6px sigma tail: ${largeRgb(16, 32).toString(16)}"
            }
            val large10List = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 64f, 64f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 64f, 64f), DisplayListBuilder().apply {
                    drawRect(Rect(26f, 26f, 38f, 38f), Brush.Solid(Color.Red))
                }.build(), ImageFilter.blur(10f, 10f))
            }.build()
            surface.drawFrame(large10List, 64, 64)
            val large10Rgba = surface.renderer.readPixels().rgba
            fun large10Rgb(x: Int, y: Int): Int {
                val at = (y * 64 + x) * 4
                return ((large10Rgba[at].toInt() and 255) shl 16) or
                    ((large10Rgba[at + 1].toInt() and 255) shl 8) or
                    (large10Rgba[at + 2].toInt() and 255)
            }
            check((large10Rgb(32, 32) shr 16) in 50..254) {
                "large 10px blur center: ${large10Rgb(32, 32).toString(16)}"
            }
            check(large10Rgb(16, 32) shr 16 in 1..180) {
                "large 10px blur did not spread to a 10px sigma tail: ${large10Rgb(16, 32).toString(16)}"
            }
            val multiStopList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), splitContent,
                    ImageFilter.ProgressiveBlur(
                        BlurRadiusSpec.verticalGradient(
                            listOf(
                                BlurStop(0f, Dp(0f)),
                                BlurStop(0.4f, Dp(1.5f)),
                                BlurStop(0.75f, Dp(4f)),
                                BlurStop(1f, Dp(6f)),
                            ),
                        ),
                    ),
                )
            }.build()
            surface.drawFrame(multiStopList, 32, 32)
            val multiStopRgba = surface.renderer.readPixels().rgba
            fun multiStopRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((multiStopRgba[at].toInt() and 255) shl 16) or
                    ((multiStopRgba[at + 1].toInt() and 255) shl 8) or
                    (multiStopRgba[at + 2].toInt() and 255)
            }
            val multiStopReference = cn.enaium.compencil.renderer.SoftwareRenderer(32, 32, Color.Black)
            multiStopReference.render(multiStopList)
            fun multiStopRefRgb(x: Int, y: Int): Int {
                val pixel = multiStopReference.pixels[y * 32 + x]
                return ((pixel ushr 16) and 255) shl 16 or (((pixel ushr 8) and 255) shl 8) or (pixel and 255)
            }
            check((multiStopRgb(15, 1) shr 16) > 180 && (multiStopRgb(15, 1) and 255) < 80) {
                "multi-stop progressive blur top should stay mostly red: ${multiStopRgb(15, 1).toString(16)}"
            }
            check((multiStopRgb(15, 30) shr 16) in 30..230 && (multiStopRgb(15, 30) and 255) in 30..230) {
                "multi-stop progressive blur bottom should mix: ${multiStopRgb(15, 30).toString(16)}"
            }
            for (y in listOf(1, 9, 17, 30)) {
                channelTolerance(multiStopRgb(15, y), multiStopRefRgb(15, y), "multi-stop left y=$y", tolerance = 48)
                channelTolerance(multiStopRgb(16, y), multiStopRefRgb(16, y), "multi-stop right y=$y", tolerance = 48)
            }
            val grainList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color(0xFF202020UL)))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), DisplayListBuilder().apply {
                        drawRect(Rect(4f, 4f, 28f, 28f), Brush.Solid(Color(0xFFC04020UL)))
                    }.build(),
                    ImageFilter.ProgressiveBlur(
                        BlurRadiusSpec.uniform(2f.dp),
                        grainIntensity = 0.5f,
                    ),
                )
            }.build()
            surface.drawFrame(grainList, 32, 32)
            val grainRgba = surface.renderer.readPixels().rgba
            fun grainChannel(x: Int, y: Int, channel: Int): Int {
                val at = (y * 32 + x) * 4 + channel
                return grainRgba[at].toInt() and 255
            }
            val grainReference = cn.enaium.compencil.renderer.SoftwareRenderer(32, 32, Color(0xFF202020UL))
            grainReference.render(grainList)
            fun grainRefChannel(x: Int, y: Int, channel: Int): Int {
                val pixel = grainReference.pixels[y * 32 + x]
                return when (channel) {
                    0 -> (pixel ushr 16) and 255
                    1 -> (pixel ushr 8) and 255
                    else -> pixel and 255
                }
            }
            var grainDelta = 0
            var grainSamples = 0
            for (y in 8..24 step 4) for (x in 8..24 step 4) {
                for (channel in 0..2) {
                    val actual = grainChannel(x, y, channel)
                    val expected = grainRefChannel(x, y, channel)
                    grainDelta += kotlin.math.abs(actual - expected)
                    grainSamples++
                }
            }
            val grainMeanError = grainDelta.toDouble() / grainSamples
            check(grainMeanError <= 40.0) {
                "grain progressive blur diverged from CPU reference: mean=$grainMeanError"
            }
            var grainVariation = 0
            for (x in 8 until 24) {
                grainVariation += kotlin.math.abs(grainChannel(x, 16, 0) - grainChannel(x + 1, 16, 0))
            }
            check(grainVariation > 0) { "grain progressive blur produced no visible grain variation" }
            val wrapContent = DisplayListBuilder().apply {
                drawRect(Rect(0f, 8f, 4f, 24f), Brush.Solid(Color.Red))
            }.build()
            val wrapList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), wrapContent,
                    ImageFilter.blur(2f, 2f, TileMode.Repeat),
                )
            }.build()
            surface.drawFrame(wrapList, 32, 32)
            val wrapRgba = surface.renderer.readPixels().rgba
            val wrapAt = ((16 * 32 + 30) * 4)
            val wrapRed = wrapRgba[wrapAt].toInt() and 255
            check(wrapRed > 4) { "repeat tile blur did not wrap across the texture edge: $wrapRed" }
            fun checkYuvFrame(
                label: String,
                format: OffscreenPixelFormat,
                colorInfo: OffscreenColorInfo,
                rotation: Int = 0,
                tolerance: Int = 8,
            ) {
                val width = 32
                val height = 32
                val y8 = ByteArray(width * height) { i ->
                    val x = i % width
                    val y = i / width
                    ((x * 6 + y * 3) % 220 + (if (colorInfo.range == OffscreenColorRange.FULL) 0 else 16)).toByte()
                }
                val uvWidth = width
                val uvHeight = (height + 1) / 2
                val uv8 = ByteArray(uvWidth * uvHeight) { i ->
                    val x = i % uvWidth
                    val y = i / uvWidth
                    val u = (90 + (x * 7 + y * 11) % 70)
                    val v = (150 + (y * 5 + x * 3) % 80)
                    if (x % 2 == 0) u.toByte() else v.toByte()
                }
                val handle = when (format) {
                    OffscreenPixelFormat.NV12 -> ExternalImageHandle.Yuv(width, height, format, listOf(y8, uv8))
                    OffscreenPixelFormat.I420 -> {
                        val cw = (width + 1) / 2
                        val ch = (height + 1) / 2
                        val u = ByteArray(cw * ch) { i -> (90 + (i * 5) % 70).toByte() }
                        val v = ByteArray(cw * ch) { i -> (160 + (i * 7) % 70).toByte() }
                        ExternalImageHandle.Yuv(width, height, format, listOf(y8, u, v))
                    }
                    OffscreenPixelFormat.P010 -> {
                        val p010Y = ByteArray(width * height * 2)
                        for (i in 0 until width * height) {
                            val value = (i % width * 28 + i / width * 12 + 64) % 940 + 64
                            p010Y[i * 2] = (value and 0xFF).toByte()
                            p010Y[i * 2 + 1] = ((value shr 8) and 0x03).toByte()
                        }
                        val p010Uv = ByteArray(width * uvHeight * 2)
                        for (y in 0 until uvHeight) for (x in 0 until width / 2) {
                            val u = 400 + (x * 13 + y * 9) % 200
                            val v = 500 + (y * 11 + x * 7) % 200
                            val at = (y * width + x * 2) * 2
                            p010Uv[at] = (u and 0xFF).toByte()
                            p010Uv[at + 1] = ((u shr 8) and 0x03).toByte()
                            p010Uv[at + 2] = (v and 0xFF).toByte()
                            p010Uv[at + 3] = ((v shr 8) and 0x03).toByte()
                        }
                        ExternalImageHandle.Yuv(width, height, format, listOf(p010Y, p010Uv))
                    }
                    else -> error("Unsupported probe YUV format $format")
                }
                val frame = ExternalFrame(
                    OffscreenFrameInfo(
                        OffscreenFrameSize(width, height),
                        format = format,
                        colorInfo = colorInfo,
                        rotationDegrees = rotation,
                    ),
                    handle,
                )
                val expected = checkNotNull(frame.toImageBitmap()) { "$label CPU reference decode failed" }
                val list = DisplayListBuilder().apply {
                    drawRect(Rect(0f, 0f, width.toFloat(), height.toFloat()), Brush.Solid(Color.Black))
                    drawExternalFrame(frame, Rect(0f, 0f, width.toFloat(), height.toFloat()))
                }.build()
                surface.drawFrame(list, width, height)
                val actual = surface.renderer.readPixels().rgba
                var maxDiff = 0
                for (index in expected.pixels.indices) {
                    val argb = expected.pixels[index]
                    val at = index * 4
                    val diffs = listOf(
                        (actual[at].toInt() and 255) - ((argb ushr 16) and 255),
                        (actual[at + 1].toInt() and 255) - ((argb ushr 8) and 255),
                        (actual[at + 2].toInt() and 255) - (argb and 255),
                    ).map { kotlin.math.abs(it) }
                    val diff = diffs.maxOrNull() ?: 0
                    if (diff > maxDiff) maxDiff = diff
                }
                check(maxDiff <= tolerance) { "$label GPU YUV differs from CPU reference: max=$maxDiff" }
            }
            checkYuvFrame(
                "NV12 BT709 full sRGB",
                OffscreenPixelFormat.NV12,
                OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT709,
                    transfer = OffscreenTransferFunction.SRGB,
                    range = OffscreenColorRange.FULL,
                ),
                tolerance = 6,
            )
            checkYuvFrame(
                "I420 limited BT601 sRGB",
                OffscreenPixelFormat.I420,
                OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT601,
                    transfer = OffscreenTransferFunction.SRGB,
                    range = OffscreenColorRange.LIMITED,
                ),
                tolerance = 6,
            )
            checkYuvFrame(
                "P010 BT2020 PQ",
                OffscreenPixelFormat.P010,
                OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT2020,
                    transfer = OffscreenTransferFunction.PQ,
                    range = OffscreenColorRange.FULL,
                ),
                tolerance = 16,
            )
            checkYuvFrame(
                "NV12 BT2020 HLG limited rotated",
                OffscreenPixelFormat.NV12,
                OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT2020,
                    transfer = OffscreenTransferFunction.HLG,
                    range = OffscreenColorRange.LIMITED,
                ),
                rotation = 90,
                tolerance = 16,
            )
            val alphaLayerContent = DisplayListBuilder().apply {
                drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color.Red))
            }.build()
            val alphaLayerList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 32f, 32f), alphaLayerContent, alpha = 0.5f)
            }.build()
            surface.drawFrame(alphaLayerList, 32, 32)
            val alphaRgba = surface.renderer.readPixels().rgba
            fun alphaRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((alphaRgba[at].toInt() and 255) shl 16) or
                    ((alphaRgba[at + 1].toInt() and 255) shl 8) or
                    (alphaRgba[at + 2].toInt() and 255)
            }
            val composited = alphaRgb(16, 16)
            check((composited shr 16) in 120..136 && (composited and 0x00ffff) == 0) {
                "unfiltered layer alpha composite: $composited"
            }
            check(alphaRgb(4, 4) == 0) { "unfiltered layer leaked outside its content: ${alphaRgb(4, 4)}" }
            val asymmetricContent = DisplayListBuilder().apply {
                drawRect(Rect(8f, 8f, 24f, 16f), Brush.Solid(Color(0xFF00FF00UL)))
            }.build()
            val asymmetricList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(0f, 0f, 32f, 32f), asymmetricContent)
            }.build()
            surface.drawFrame(asymmetricList, 32, 32)
            val asymmetricRgba = surface.renderer.readPixels().rgba
            fun asymmetricRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((asymmetricRgba[at].toInt() and 255) shl 16) or
                    ((asymmetricRgba[at + 1].toInt() and 255) shl 8) or
                    (asymmetricRgba[at + 2].toInt() and 255)
            }
            assertEquals(0x00ff00, asymmetricRgb(16, 10), "layer texture top/bottom orientation")
            assertEquals(0, asymmetricRgb(16, 22), "layer texture flipped vertically")
            val backdropList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 16f, 32f), Brush.Solid(Color.Red))
                drawRect(Rect(16f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
                drawBackdropBlur(Rect(0f, 0f, 32f, 32f), 4f, 4f)
                drawRect(Rect(0f, 0f, 4f, 4f), Brush.Solid(Color.Green))
            }.build()
            surface.drawFrame(backdropList, 32, 32)
            val backdropRgba = surface.renderer.readPixels().rgba
            fun backdropRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((backdropRgba[at].toInt() and 255) shl 16) or
                    ((backdropRgba[at + 1].toInt() and 255) shl 8) or
                    (backdropRgba[at + 2].toInt() and 255)
            }
            val mixed = backdropRgb(16, 16)
            check((mixed shr 16) in 1..254 && (mixed and 255) in 1..254) { "backdrop blur: $mixed" }
            check(backdropRgb(2, 2) == 0x00ff00) { "content after backdrop was not drawn: ${backdropRgb(2, 2)}" }
            val partialList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 16f, 32f), Brush.Solid(Color.Red))
                drawRect(Rect(16f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
                drawBackdropBlur(Rect(0f, 0f, 16f, 32f), 4f, 4f)
            }.build()
            surface.drawFrame(partialList, 32, 32)
            val partialRgba = surface.renderer.readPixels().rgba
            fun partialRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((partialRgba[at].toInt() and 255) shl 16) or
                    ((partialRgba[at + 1].toInt() and 255) shl 8) or
                    (partialRgba[at + 2].toInt() and 255)
            }
            check(partialRgb(24, 16) == 0x0000ff) { "backdrop leaked outside its bounds: ${partialRgb(24, 16)}" }
            val orientationList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 16f), Brush.Solid(Color(0xFFFF0000UL)))
                drawRect(Rect(0f, 16f, 32f, 32f), Brush.Solid(Color(0xFF0000FFUL)))
                drawBackdropBlur(Rect(8f, 8f, 24f, 24f), 2f, 2f)
            }.build()
            surface.drawFrame(orientationList, 32, 32)
            val orientationRgba = surface.renderer.readPixels().rgba
            fun orientationRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((orientationRgba[at].toInt() and 255) shl 16) or
                    ((orientationRgba[at + 1].toInt() and 255) shl 8) or
                    (orientationRgba[at + 2].toInt() and 255)
            }
            val topBackdrop = orientationRgb(16, 10)
            val bottomBackdrop = orientationRgb(16, 22)
            check((topBackdrop shr 16) > 200 && (topBackdrop and 255) < 50) {
                "localized backdrop blur flipped vertically at top: $topBackdrop"
            }
            check((bottomBackdrop and 255) > 200 && (bottomBackdrop shr 16) < 50) {
                "localized backdrop blur flipped vertically at bottom: $bottomBackdrop"
            }
            assertEquals(0xFF0000, orientationRgb(2, 2), "localized backdrop blurred outside bounds")
            assertEquals(0x0000FF, orientationRgb(2, 30), "localized backdrop blurred outside bounds")
            val layeredList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 16f, 32f), Brush.Solid(Color.Red))
                drawRect(Rect(16f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
                drawBackdropBlur(Rect(0f, 0f, 32f, 32f), 2f, 2f)
                drawRect(Rect(0f, 0f, 4f, 4f), Brush.Solid(Color.Green))
                drawBackdropBlur(Rect(16f, 0f, 16f, 32f), 8f, 8f)
                drawRect(Rect(6f, 10f, 10f, 14f), Brush.Solid(Color.Yellow))
            }.build()
            surface.drawFrame(layeredList, 32, 32)
            val layeredRgba = surface.renderer.readPixels().rgba
            fun layeredRgb(x: Int, y: Int): Int {
                val at = (y * 32 + x) * 4
                return ((layeredRgba[at].toInt() and 255) shl 16) or
                    ((layeredRgba[at + 1].toInt() and 255) shl 8) or
                    (layeredRgba[at + 2].toInt() and 255)
            }
            check(layeredRgb(1, 1) == 0x00ff00) { "first content after backdrop: ${layeredRgb(1, 1)}" }
            check(layeredRgb(7, 11) == 0xffff00) { "second content after backdrop: ${layeredRgb(7, 11)}" }
            val nonSeparableModes = listOf(
                BlendMode.Overlay, BlendMode.Darken, BlendMode.Lighten, BlendMode.ColorDodge,
                BlendMode.ColorBurn, BlendMode.HardLight, BlendMode.SoftLight, BlendMode.Difference,
                BlendMode.Exclusion, BlendMode.Hue, BlendMode.Saturation, BlendMode.Color,
                BlendMode.Luminosity,
            )
            val backdropColor = Color(0xFF305070UL)
            val sourceColor = Color(0xFFC08040UL)
            for (mode in nonSeparableModes) {
                val list = DisplayListBuilder().apply {
                    drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(backdropColor))
                    drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(sourceColor), blendMode = mode)
                }.build()
                surface.drawFrame(list, 32, 32)
                val pixels = surface.renderer.readPixels().rgba
                val at = (16 * 32 + 16) * 4
                val actual = ((pixels[at].toInt() and 255) shl 16) or
                    ((pixels[at + 1].toInt() and 255) shl 8) or
                    (pixels[at + 2].toInt() and 255)
                val expectedColor = compositeBlend(sourceColor, backdropColor, mode)
                val expected = (expectedColor.red shl 16) or (expectedColor.green shl 8) or expectedColor.blue
                val dr = kotlin.math.abs(((actual shr 16) and 255) - ((expected shr 16) and 255))
                val dg = kotlin.math.abs(((actual shr 8) and 255) - ((expected shr 8) and 255))
                val db = kotlin.math.abs((actual and 255) - (expected and 255))
                check(dr <= 3 && dg <= 3 && db <= 3) {
                    "$mode GPU blend mismatch: actual=${actual.toString(16)} expected=${expected.toString(16)}"
                }
                val untouched = (8 * 32 + 4) * 4
                val corner = ((pixels[untouched].toInt() and 255) shl 16) or
                    ((pixels[untouched + 1].toInt() and 255) shl 8) or
                    (pixels[untouched + 2].toInt() and 255)
                check(corner == 0x305070) { "$mode altered backdrop outside source: ${corner.toString(16)}" }
            }
            val coverageList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(backdropColor))
                pushTransform(Matrix.translation(2f, 1f))
                pushClip(Rect(0f, 0f, 28f, 28f), CornerRadius.all(4f))
                drawRoundRect(
                    Rect(4f, 4f, 26f, 26f), CornerRadius.all(6f),
                    Brush.Solid(Color(0xFFE0A050UL)), alpha = 0.8f,
                    blendMode = BlendMode.Overlay,
                )
                popClip()
                popTransform()
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color(0x40FFFFFFUL)), blendMode = BlendMode.Exclusion)
                drawImage(
                    ImageBitmap.filled(4, 4, 0xFFFF0000.toInt()),
                    Rect(0f, 28f, 4f, 32f),
                )
            }.build()
            surface.drawFrame(coverageList, 32, 32)
            val coveragePixels = surface.renderer.readPixels().rgba
            val reference = cn.enaium.compencil.renderer.SoftwareRenderer(32, 32, Color.Black)
            reference.render(coverageList)
            var totalError = 0
            var maxError = 0
            var samples = 0
            var worst = "none"
            for (y in 0 until 32) for (x in 0 until 32) {
                val at = (y * 32 + x) * 4
                val actual = ((coveragePixels[at].toInt() and 255) shl 16) or
                    ((coveragePixels[at + 1].toInt() and 255) shl 8) or
                    (coveragePixels[at + 2].toInt() and 255)
                val expected = reference.pixels[y * 32 + x]
                for (shift in listOf(16, 8, 0)) {
                    val delta = kotlin.math.abs(((actual shr shift) and 255) - ((expected shr shift) and 255))
                    totalError += delta
                    if (delta > maxError) {
                        maxError = delta
                        worst = "($x,$y) actual=${actual.toString(16)} expected=${expected.toString(16)}"
                    }
                    samples++
                }
            }
            val meanError = totalError.toDouble() / samples
            check(meanError <= 4.0 && maxError <= 40) {
                "non-separable coverage parity failed: mean=$meanError max=$maxError worst=$worst"
            }
            println("${surface.renderer.name}: non-separable blend parity mean=$meanError max=$maxError")
            val blurredBlendContent = DisplayListBuilder().apply {
                drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color(0xFFE0C080UL)))
            }.build()
            val blurredBlendList = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color(0xFF204060UL)))
                drawLayer(
                    Rect(0f, 0f, 32f, 32f), blurredBlendContent,
                    ImageFilter.blur(2f, 2f, TileMode.Decal),
                    blendMode = BlendMode.Difference,
                )
            }.build()
            surface.drawFrame(blurredBlendList, 32, 32, direct = true)
            val blurredBlendPixels = surface.renderer.readPixels().rgba
            val blurredBlendReference = cn.enaium.compencil.renderer.SoftwareRenderer(32, 32, Color.Black)
            blurredBlendReference.render(blurredBlendList)
            var blurredError = 0
            var blurredSamples = 0
            var blurredMax = 0
            for (y in 0 until 32) for (x in 0 until 32) {
                val at = (y * 32 + x) * 4
                val actual = ((blurredBlendPixels[at].toInt() and 255) shl 16) or
                    ((blurredBlendPixels[at + 1].toInt() and 255) shl 8) or
                    (blurredBlendPixels[at + 2].toInt() and 255)
                val expected = blurredBlendReference.pixels[y * 32 + x]
                for (shift in listOf(16, 8, 0)) {
                    val delta = kotlin.math.abs(((actual shr shift) and 255) - ((expected shr shift) and 255))
                    blurredError += delta
                    if (delta > blurredMax) blurredMax = delta
                    blurredSamples++
                }
            }
            val blurredMean = blurredError.toDouble() / blurredSamples
            check(blurredMean <= 5.0 && blurredMax <= 48) {
                "blurred non-separable layer parity failed: mean=$blurredMean max=$blurredMax"
            }
            println("${surface.renderer.name}: blurred non-separable layer parity mean=$blurredMean max=$blurredMax")
            val previous = surface.renderer.name
            surface.recover(SdlDeviceLost("Injected repeated device loss"))
            check(surface.renderer.name != previous) { "A repeatedly lost driver should be retired" }
            assertEquals(windowId, surface.window.id)
            val rect = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 4f, 4f), Brush.Solid(Color.White))
            }
            surface.drawFrame(rect.build(), surface.renderer.width, surface.renderer.height)
            val rgba = surface.renderer.readPixels().rgba
            check((0..3).all { rgba[it].toInt() and 255 == 255 }) { "Fallback framebuffer pixel" }
            println("Repeated device loss: $previous -> ${surface.renderer.name}, fallback pixel passed")
        }
    } finally { SDL.quit() }
}
