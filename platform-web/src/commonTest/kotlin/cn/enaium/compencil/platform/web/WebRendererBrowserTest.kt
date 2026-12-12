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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebRendererBrowserTest {
    @Test
    fun clippedPathGlyphAndMutableImageSurviveResize() = runTest {
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val gl = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        val bitmap = ImageBitmap(2, 1, intArrayOf(Color.Cyan.toArgb(), Color.Yellow.toArgb()))
        val glyph = ImageBitmap(2, 1, intArrayOf(0, Color.White.toArgb()))
        val layout = TextLayout(2, 1, listOf(TextLine("I", 0, 0, 1, 2)), glyph, 1, TextDecoration.None, 2)
        val builder = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 20f), Brush.Solid(Color.Red))
            pushClip(Rect(0f, 0f, 12f, 12f), CornerRadius.all(5f))
            drawRect(Rect(0f, 0f, 16f, 16f), Brush.Solid(Color.Green))
            popClip()
            pushTransform(Matrix.translation(12f, 0f))
            drawPath(Path().addRect(Rect(0f, 0f, 10f, 10f)).addRect(Rect(2f, 2f, 8f, 8f)),
                Brush.Solid(Color.Black), fillType = PathFillType.EvenOdd)
            popTransform()
            drawText(Offset(1f, 15f), layout, Color.Magenta)
            drawImage(bitmap, Rect(16f, 12f, 20f, 16f), Rect(1f, 0f, 2f, 1f), filterQuality = FilterQuality.Nearest)
            pushAlpha(0.5f)
            drawRect(Rect(24f, 0f, 32f, 8f), Brush.Solid(Color.Blue))
            popAlpha()
            drawRect(Rect(24f, 12f, 32f, 20f), Brush.Linear(Offset(24.5f, 12f), Offset(30.5f, 12f),
                listOf(Color.Red, Color.Green, Color.Blue), listOf(0f, 0.5f, 1f)))
        }
        val scene = builder.build()
        try {
            for (backend in WebRenderBackend.entries) {
                val renderer = WebDisplayListRenderer(canvas, backend)
                try {
                    var pixels = Uint8Array(0)
                    suspend fun capture(width: Int) {
                        canvas.width = width
                        canvas.height = 20
                        renderer.render(scene)
                        var active = canvas.getAttribute("data-compencil-renderer")
                        if (backend == WebRenderBackend.WebGPU && gl != null) {
                            // WebGPU device and pipeline selection is asynchronous. A browser
                            // without an adapter can still render this scene through WebGL2.
                            val deadline = window.performance.now() + 5000
                            while (active == "software" && window.performance.now() < deadline) {
                                suspendCoroutine { next -> window.requestAnimationFrame { next.resume(Unit) } }
                                renderer.render(scene)
                                active = canvas.getAttribute("data-compencil-renderer")
                            }
                            assertTrue(active == "webgpu" || active == "webgl2", active)
                        } else if (backend != WebRenderBackend.WebGPU) {
                            assertEquals(if (backend == WebRenderBackend.WebGL2 && gl != null) "webgl2" else "software", active)
                        }
                        // Read the drawable in the same animation callback as the draw.
                        // The browser can recycle a WebGPU swap-chain texture afterwards.
                        pixels = suspendCoroutine { next ->
                            window.requestAnimationFrame {
                                renderer.render(scene)
                                val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                                    else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                                val output = document.createElement("canvas") as HTMLCanvasElement
                                output.width = width
                                output.height = 20
                                val ctx = output.getContext("2d") as CanvasRenderingContext2D
                                ctx.drawImage(visible, 0.0, 0.0)
                                next.resume(Uint8Array(ctx.getImageData(0.0, 0.0, width.toDouble(), 20.0).data.buffer))
                            }
                        }
                    }
                    fun pixel(x: Int, y: Int, color: Color) {
                        val offset = (y * canvas.width + x) * 4
                        for ((i, value) in listOf(color.red, color.green, color.blue, color.alpha).withIndex()) {
                            val actual = pixels[offset + i].toInt() and 255
                            val backendName = canvas.getAttribute("data-compencil-renderer")
                            assertTrue(abs(actual - value) <= 1, "$backend ($backendName) at ($x,$y), expected $color, got RGBA ${List(4) { pixels[offset + it].toInt() and 255 }}")
                        }
                    }
                    bitmap.setPixel(1, 0, Color.Yellow.toArgb())
                    capture(32)
                    pixel(0, 0, Color.Red)
                    pixel(6, 6, Color.Green)
                    pixel(13, 1, Color.Black)
                    pixel(16, 4, Color.Red)
                    pixel(1, 15, Color.Red)
                    pixel(2, 15, Color.Magenta)
                    pixel(17, 14, Color.Yellow)
                    pixel(26, 3, Color.fromArgb(255, 127, 0, 128))
                    pixel(27, 15, Color.Green)
                    bitmap.setPixel(1, 0, Color.Blue.toArgb())
                    capture(40)
                    pixel(17, 14, Color.Blue)
                    pixel(38, 2, Color.Transparent)
                } finally { renderer.close() }
            }
        } finally { container.remove() }
    }
}
