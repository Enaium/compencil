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
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebBlendBrowserTest {

    @Test
    fun fixedFunctionBlendModesRenderOnGpuOrReferenceBackends() = runTest {
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val scene = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 16f, 16f), Brush.Solid(Color.Red))
            drawRect(Rect(16f, 0f, 32f, 16f), Brush.Solid(Color.Red))
            drawRect(Rect(0f, 0f, 16f, 16f), Brush.Solid(Color.Blue), blendMode = BlendMode.Multiply)
            drawRect(Rect(16f, 0f, 32f, 16f), Brush.Solid(Color.Blue), blendMode = BlendMode.Screen)
        }.build()
        try {
            for (backend in listOf(WebRenderBackend.WebGL2, WebRenderBackend.Software)) {
                val renderer = WebDisplayListRenderer(canvas, backend)
                try {
                    canvas.width = 32
                    canvas.height = 16
                    renderer.render(scene)
                    val pixels = suspendCoroutine<Uint8Array> { next ->
                        window.requestAnimationFrame {
                            renderer.render(scene)
                            val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                            else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                            val output = document.createElement("canvas") as HTMLCanvasElement
                            output.width = 32
                            output.height = 16
                            val ctx = output.getContext("2d") as CanvasRenderingContext2D
                            ctx.drawImage(visible, 0.0, 0.0)
                            next.resume(Uint8Array(ctx.getImageData(0.0, 0.0, 32.0, 16.0).data.buffer))
                        }
                    }
                    fun rgba(x: Int, y: Int): List<Int> {
                        val offset = (y * 32 + x) * 4
                        return List(4) { pixels[offset + it].toInt() and 255 }
                    }
                    // Multiply: red * blue = black. Screen: red + blue = magenta.
                    assertEquals(listOf(0, 0, 0, 255), rgba(8, 8), "backend=$backend multiply")
                    assertEquals(listOf(255, 0, 255, 255), rgba(24, 8), "backend=$backend screen")
                    val name = canvas.getAttribute("data-compencil-renderer")
                    assertTrue(
                        name == "webgl2" || name == "webgpu" || name == "software",
                        "Unexpected renderer $name for $backend",
                    )
                } finally {
                    renderer.close()
                }
            }
        } finally {
            container.remove()
        }
    }
}
