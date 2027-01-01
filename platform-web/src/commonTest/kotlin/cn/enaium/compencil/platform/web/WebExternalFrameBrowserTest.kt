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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.OffscreenColorInfo
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.graphics.OffscreenGraphicsApi
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebExternalFrameBrowserTest {

    @Test
    fun canvasBackedExternalFrameRendersOnSoftwareBackend() = runTest {
        val source = document.createElement("canvas") as HTMLCanvasElement
        source.width = 2
        source.height = 2
        val sourceContext = source.getContext("2d") as CanvasRenderingContext2D
        val sourceData = sourceContext.createImageData(2.0, 2.0)
        val rgba = Uint8Array(sourceData.data.buffer)
        for (pixel in 0 until 4) {
            rgba.set(pixel * 4, 0)
            rgba.set(pixel * 4 + 1, 255.toByte())
            rgba.set(pixel * 4 + 2, 0)
            rgba.set(pixel * 4 + 3, 255.toByte())
        }
        sourceContext.putImageData(sourceData, 0.0, 0.0)
        val frame = ExternalFrame(
            OffscreenFrameInfo(
                OffscreenFrameSize(2, 2),
                colorInfo = OffscreenColorInfo(),
            ),
            ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, 42L, source),
        )
        val scene = DisplayListBuilder().apply {
            drawExternalFrame(frame, Rect(0f, 0f, 16f, 16f))
        }.build()
        for (backend in listOf(WebRenderBackend.Software)) {
            val container = document.createElement("div")
            val canvas = document.createElement("canvas") as HTMLCanvasElement
            container.appendChild(canvas)
            document.body!!.appendChild(container)
            try {
                val renderer = WebDisplayListRenderer(canvas, backend)
                try {
                    canvas.width = 16
                    canvas.height = 16
                    renderer.render(scene)
                    val pixels = suspendCoroutine<Uint8Array> { next ->
                        window.requestAnimationFrame {
                            try {
                                renderer.render(scene)
                                val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                                else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                                val output = document.createElement("canvas") as HTMLCanvasElement
                                output.width = 16
                                output.height = 16
                                val ctx = output.getContext("2d") as CanvasRenderingContext2D
                                ctx.drawImage(visible, 0.0, 0.0)
                                next.resume(Uint8Array(ctx.getImageData(0.0, 0.0, 16.0, 16.0).data.buffer))
                            } catch (error: Throwable) {
                                next.resumeWithException(error)
                            }
                        }
                    }
                    fun rgba(x: Int, y: Int): List<Int> {
                        val offset = (y * 16 + x) * 4
                        return List(4) { pixels[offset + it].toInt() and 255 }
                    }
                    val pixel = rgba(8, 8)
                    assertEquals(Color.Green.red, pixel[0], "backend=$backend red")
                    assertEquals(Color.Green.green, pixel[1], "backend=$backend green")
                    assertEquals(Color.Green.blue, pixel[2], "backend=$backend blue")
                    assertTrue(pixel[3] > 250, "backend=$backend alpha=${pixel[3]}")
                } finally {
                    renderer.close()
                }
            } finally {
                container.remove()
            }
        }
    }

    @Test
    fun canvasBackedExternalFrameUploadsDomMediaWithTopLeftOrientation() = runTest {
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val source = document.createElement("canvas") as HTMLCanvasElement
        source.width = 2
        source.height = 2
        val sourceContext = source.getContext("2d") as CanvasRenderingContext2D
        val sourceData = sourceContext.createImageData(2.0, 2.0)
        val rgba = Uint8Array(sourceData.data.buffer)
        fun pixel(point: Int, red: Int, green: Int, blue: Int, alpha: Int) {
            val offset = point * 4
            rgba.set(offset, red.toByte())
            rgba.set(offset + 1, green.toByte())
            rgba.set(offset + 2, blue.toByte())
            rgba.set(offset + 3, alpha.toByte())
        }
        pixel(0, 255, 0, 0, 255)
        pixel(1, 0, 255, 0, 255)
        pixel(2, 0, 0, 255, 255)
        pixel(3, 255, 255, 255, 255)
        sourceContext.putImageData(sourceData, 0.0, 0.0)
        val frame = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(2, 2), colorInfo = OffscreenColorInfo()),
            ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, 43L, source),
        )
        val scene = DisplayListBuilder().apply {
            drawExternalFrame(frame, Rect(0f, 0f, 16f, 16f), filterQuality = FilterQuality.Nearest)
        }.build()
        try {
            val hasWebGl = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2") != null
            val backend = if (hasWebGl) WebRenderBackend.WebGL2 else WebRenderBackend.Software
            val renderer = WebDisplayListRenderer(canvas, backend)
            try {
                canvas.width = 16
                canvas.height = 16
                renderer.render(scene)
                val pixels = suspendCoroutine<Uint8Array> { next ->
                    window.requestAnimationFrame {
                        renderer.render(scene)
                        val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                        else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                        val output = document.createElement("canvas") as HTMLCanvasElement
                        output.width = 16
                        output.height = 16
                        val ctx = output.getContext("2d") as CanvasRenderingContext2D
                        ctx.drawImage(visible, 0.0, 0.0)
                        next.resume(Uint8Array(ctx.getImageData(0.0, 0.0, 16.0, 16.0).data.buffer))
                    }
                }
                fun rgb(x: Int, y: Int): Triple<Int, Int, Int> {
                    val offset = (y * 16 + x) * 4
                    return Triple(
                        pixels[offset].toInt() and 255,
                        pixels[offset + 1].toInt() and 255,
                        pixels[offset + 2].toInt() and 255,
                    )
                }
                assertEquals(Triple(255, 0, 0), rgb(4, 4), "top-left")
                assertEquals(Triple(0, 255, 0), rgb(12, 4), "top-right")
                assertEquals(Triple(0, 0, 255), rgb(4, 12), "bottom-left")
                assertEquals(Triple(255, 255, 255), rgb(12, 12), "bottom-right")
            } finally {
                renderer.close()
            }
        } finally {
            container.remove()
        }
    }
}
