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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.BlurStop
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebProgressiveBlurBrowserTest {

    private fun capture(input: HTMLCanvasElement, container: HTMLElement): Uint8Array {
        val active = container.querySelector("canvas[aria-hidden]") as? HTMLCanvasElement ?: input
        val output = document.createElement("canvas") as HTMLCanvasElement
        output.width = input.width
        output.height = input.height
        val ctx = output.getContext("2d") as CanvasRenderingContext2D
        ctx.drawImage(active, 0.0, 0.0)
        return Uint8Array(ctx.getImageData(0.0, 0.0, input.width.toDouble(), input.height.toDouble()).data.buffer)
    }

    private fun colorAt(pixels: Uint8Array, width: Int, x: Int, y: Int): Int {
        val at = (y * width + x) * 4
        return ((pixels[at].toInt() and 255) shl 16) or
            ((pixels[at + 1].toInt() and 255) shl 8) or
            (pixels[at + 2].toInt() and 255)
    }

    private suspend fun assertProgressiveBlur(backend: WebRenderBackend, expectedRenderer: String) {
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        if (probe == null) return
        val container = document.createElement("div") as HTMLElement
        val input = document.createElement("canvas") as HTMLCanvasElement
        input.width = 32
        input.height = 32
        container.appendChild(input)
        document.body!!.appendChild(container)
        val split = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 16f, 32f), Brush.Solid(Color.Red))
            drawRect(Rect(16f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
        }.build()
        val list = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
            drawLayer(
                Rect(0f, 0f, 32f, 32f), split,
                ImageFilter.ProgressiveBlur(
                    BlurRadiusSpec.verticalGradient(
                        listOf(BlurStop(0f, Dp(0f)), BlurStop(0.5f, Dp(2f)), BlurStop(1f, Dp(6f))),
                    ),
                ),
            )
            drawLayer(
                Rect(0f, 0f, 32f, 32f), DisplayListBuilder().apply {
                    drawRect(Rect(4f, 4f, 28f, 28f), Brush.Solid(Color(0xFFC04020UL)))
                }.build(),
                ImageFilter.ProgressiveBlur(
                    BlurRadiusSpec.uniform(Dp(2f)),
                    grainIntensity = 0.5f,
                ),
            )
        }.build()
        val renderer = WebDisplayListRenderer(input, backend)
        try {
            renderer.render(list)
            if (backend == WebRenderBackend.WebGPU) {
                val deadline = window.performance.now() + 1500
                while (input.getAttribute("data-compencil-renderer") != "webgpu" &&
                    window.performance.now() < deadline
                ) {
                    suspendCoroutine { next -> window.requestAnimationFrame { next.resume(Unit) } }
                    renderer.render(list)
                }
            }
            val active = input.getAttribute("data-compencil-renderer")
            if (backend == WebRenderBackend.WebGL2) {
                assertEquals(expectedRenderer, active)
            } else if (active != expectedRenderer) {
                // WebGPU is optional on hosts without a working adapter.
                return
            }
            val pixels = suspendCoroutine { next ->
                window.requestAnimationFrame {
                    renderer.render(list)
                    next.resume(capture(input, container))
                }
            }
            val reference = SoftwareRenderer(32, 32, Color.Black)
            reference.render(list)
            val left = colorAt(pixels, 32, 12, 24)
            val right = colorAt(pixels, 32, 20, 24)
            assertTrue(((left shr 16) and 255) > 20 && (left and 255) > 20, "bottom-left should mix: ${left.toString(16)}")
            assertTrue(((right shr 16) and 255) > 20 && (right and 255) > 20, "bottom-right should mix: ${right.toString(16)}")
            val topLeft = colorAt(pixels, 32, 12, 1)
            val topRight = colorAt(pixels, 32, 20, 1)
            assertTrue(((topLeft shr 16) and 255) > 200 && (topLeft and 255) < 70, "top-left should stay red: ${topLeft.toString(16)}")
            assertTrue(((topRight and 255)) > 200 && ((topRight shr 16) and 255) < 70, "top-right should stay blue: ${topRight.toString(16)}")
            var grainDifference = 0
            for (x in 8 until 24) {
                grainDifference += abs(colorAt(pixels, 32, x, 16) - colorAt(pixels, 32, x + 1, 16))
            }
            assertTrue(grainDifference > 0, "grain progressive blur produced no variation")
            val cpu = reference.pixels
            var error = 0.0
            var samples = 0
            for (y in listOf(1, 8, 16, 24, 30)) {
                for (x in listOf(12, 20)) {
                    val expected = cpu[y * 32 + x]
                    val actual = colorAt(pixels, 32, x, y)
                    for (shift in listOf(16, 8, 0)) {
                        error += abs(((actual shr shift) and 255) - ((expected shr shift) and 255))
                        samples++
                    }
                }
            }
            assertTrue(error / samples <= 70.0, "$expectedRenderer progressive blur mean error ${error / samples}")
        } finally {
            renderer.close()
            container.remove()
        }
    }

    @Test
    fun multiStopAndGrainProgressiveBlurRunOnWebGl2WhenAvailable() = runTest {
        assertProgressiveBlur(WebRenderBackend.WebGL2, "webgl2")
    }

    @Test
    fun multiStopAndGrainProgressiveBlurRunOnWebGpuWhenAvailable() = runTest {
        assertProgressiveBlur(WebRenderBackend.WebGPU, "webgpu")
    }
}
