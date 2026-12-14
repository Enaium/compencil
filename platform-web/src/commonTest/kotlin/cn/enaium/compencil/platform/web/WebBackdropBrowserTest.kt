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
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.Path
import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import kotlin.coroutines.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class WebBackdropBrowserTest {

    @Test
    fun backdropBlurRunsOnWebGl2WithoutSoftwareFallback() = runTest {
        // Karma's ChromeHeadless may disable WebGL on CI machines. The real
        // browser GPU paths are exercised by dedicated harnesses when a context
        // is available; do not fake a GPU result when the context is missing.
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        if (probe == null) return@runTest
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGL2)
        try {
            canvas.width = 32
            canvas.height = 20
            val scene = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 16f, 20f), Brush.Solid(Color.Red))
                drawRect(Rect(16f, 0f, 32f, 20f), Brush.Solid(Color.Blue))
                drawBackdropBlur(Rect(0f, 0f, 32f, 20f), 4f, 4f)
                drawRect(Rect(0f, 0f, 4f, 4f), Brush.Solid(Color.Green))
                drawBackdropBlur(Rect(16f, 0f, 16f, 20f), 8f, 8f)
                drawRect(Rect(6f, 10f, 10f, 14f), Brush.Solid(Color.Yellow))
                drawPath(Path().addRect(Rect(24f, 0f, 28f, 4f)), Brush.Solid(Color.Magenta))
            }.build()
            renderer.render(scene)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val pixels = suspendCancellableCoroutine<Uint8Array> { continuation ->
                kotlinx.browser.window.requestAnimationFrame {
                    renderer.render(scene)
                    val visible = container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                    val output = document.createElement("canvas") as HTMLCanvasElement
                    output.width = 32
                    output.height = 20
                    val context = output.getContext("2d") as CanvasRenderingContext2D
                    context.drawImage(visible, 0.0, 0.0)
                    continuation.resume(Uint8Array(context.getImageData(0.0, 0.0, 32.0, 20.0).data.buffer))
                }
            }
            fun rgba(x: Int, y: Int): List<Int> {
                val offset = (y * 32 + x) * 4
                return List(4) { pixels[offset + it].toInt() and 255 }
            }
            val mixed = rgba(16, 10)
            assertTrue(mixed[0] in 1..254 && mixed[2] in 1..254, "backdrop was not blurred: $mixed")
            assertEquals(listOf(0, 255, 0, 255), rgba(1, 1))
            assertEquals(listOf(255, 255, 0, 255), rgba(7, 11))
            assertEquals(listOf(255, 0, 255, 255), rgba(25, 1))
            assertNotEquals(0, rgba(24, 10)[2])
        } finally {
            renderer.close()
            container.remove()
        }
    }
}
