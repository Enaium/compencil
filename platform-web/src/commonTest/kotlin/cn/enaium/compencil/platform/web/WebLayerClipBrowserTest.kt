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
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.TileMode
import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebLayerClipBrowserTest {

    private suspend fun renderPixels(
        renderer: WebDisplayListRenderer,
        canvas: HTMLCanvasElement,
        container: org.w3c.dom.Element,
        list: cn.enaium.compencil.graphics.DisplayList,
    ): Uint8Array = suspendCancellableCoroutine { continuation ->
        kotlinx.browser.window.requestAnimationFrame {
            renderer.render(list)
            val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
            val output = document.createElement("canvas") as HTMLCanvasElement
            output.width = canvas.width
            output.height = canvas.height
            val context = output.getContext("2d") as CanvasRenderingContext2D
            context.drawImage(visible, 0.0, 0.0)
            continuation.resume(Uint8Array(context.getImageData(0.0, 0.0, canvas.width.toDouble(), canvas.height.toDouble()).data.buffer))
        }
    }

    private fun rgba(pixels: Uint8Array, width: Int, x: Int, y: Int): List<Int> {
        val offset = (y * width + x) * 4
        return List(4) { pixels[offset + it].toInt() and 255 }
    }

    @Test
    fun pathClipAndLayerCompositeRunOnWebGl2() = runTest {
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2") ?: return@runTest
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGL2)
        try {
            canvas.width = 32
            canvas.height = 32
            val layerContent = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 8f, 8f), Brush.Solid(Color.Yellow))
            }.build()
            val list = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
                pushClipPath(Path().moveTo(4f, 4f).lineTo(28f, 4f).lineTo(16f, 28f).close())
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
                popClip()
                pushTransform(Matrix.translation(16f, 16f))
                drawLayer(Rect(0f, 0f, 8f, 8f), layerContent, alpha = 0.5f)
                popTransform()
            }.build()
            renderer.render(list)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val pixels = renderPixels(renderer, canvas, container, list)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            assertEquals(listOf(0, 0, 255, 255), rgba(pixels, 32, 16, 10))
            assertEquals(listOf(255, 0, 0, 255), rgba(pixels, 32, 2, 2))
            assertEquals(listOf(255, 0, 0, 255), rgba(pixels, 32, 8, 20))
            val composite = rgba(pixels, 32, 20, 20)
            assertTrue(composite[0] in 253..255 && composite[1] in 125..129 && composite[2] in 0..1, "layer composite: $composite")
        } finally {
            renderer.close()
            container.remove()
        }
    }

    @Test
    fun nestedLayersCompositeOnWebGl2() = runTest {
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2") ?: return@runTest
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGL2)
        try {
            canvas.width = 32
            canvas.height = 32
            val innerContent = DisplayListBuilder().apply {
                drawRect(Rect(12f, 12f, 20f, 20f), Brush.Solid(Color.Yellow))
            }.build()
            val outerContent = DisplayListBuilder().apply {
                drawRect(Rect(4f, 4f, 28f, 28f), Brush.Solid(Color.Blue))
                drawLayer(Rect(12f, 12f, 20f, 20f), innerContent, alpha = 0.5f)
            }.build()
            val list = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
                drawLayer(Rect(4f, 4f, 28f, 28f), outerContent)
            }.build()
            renderer.render(list)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val pixels = renderPixels(renderer, canvas, container, list)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            assertEquals(listOf(255, 0, 0, 255), rgba(pixels, 32, 2, 2))
            assertEquals(listOf(0, 0, 255, 255), rgba(pixels, 32, 6, 6))
            val nested = rgba(pixels, 32, 16, 16)
            assertTrue(nested[0] in 125..130 && nested[1] in 125..130 && nested[2] in 125..130, "nested layer: $nested")
        } finally {
            renderer.close()
            container.remove()
        }
    }

    @Test
    fun pathClipAndLayerCompositeRenderWithWebGpuBackend() = runTest {
        val gpuProbe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        if (gpuProbe == null) return@runTest
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGPU)
        try {
            canvas.width = 32
            canvas.height = 32
            val layerContent = DisplayListBuilder().apply {
                drawRect(Rect(16f, 16f, 24f, 24f), Brush.Solid(Color.Yellow))
            }.build()
            val list = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
                pushClipPath(Path().moveTo(4f, 4f).lineTo(28f, 4f).lineTo(16f, 28f).close())
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue))
                popClip()
                drawLayer(Rect(16f, 16f, 24f, 24f), layerContent, alpha = 0.5f)
            }.build()
            val deadline = kotlinx.browser.window.performance.now() + 1500
            while (true) {
                renderer.render(list)
                val active = canvas.getAttribute("data-compencil-renderer")
                if (active != null && active != "software") break
                if (kotlinx.browser.window.performance.now() >= deadline) break
                kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
                    kotlinx.browser.window.requestAnimationFrame { continuation.resume(Unit) }
                }
            }
            val active = canvas.getAttribute("data-compencil-renderer")
            if (active == "software") return@runTest
            assertTrue(active == "webgpu" || active == "webgl2", "GPU backend unavailable: $active")
            val pixels = renderPixels(renderer, canvas, container, list)
            assertTrue(canvas.getAttribute("data-compencil-renderer") in setOf("webgpu", "webgl2"))
            assertEquals(listOf(0, 0, 255, 255), rgba(pixels, 32, 16, 10))
            assertEquals(listOf(255, 0, 0, 255), rgba(pixels, 32, 2, 2))
            assertEquals(listOf(255, 0, 0, 255), rgba(pixels, 32, 8, 20))
            val composite = rgba(pixels, 32, 20, 20)
            assertTrue(composite[0] in 253..255 && composite[1] in 125..129, "WebGPU layer composite: $composite")
        } finally {
            renderer.close()
            container.remove()
        }
    }

    @Test
    fun blendModeUsesWebGl2WhenAvailableWithMatchingPixels() = runTest {
        val webgl2 = (document.createElement("canvas") as HTMLCanvasElement)
            .getContext("webgl2") != null
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGL2)
        try {
            canvas.width = 32
            canvas.height = 32
            val list = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Red))
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Blue), blendMode = BlendMode.Multiply)
            }.build()
            renderer.render(list)
            assertEquals(if (webgl2) "webgl2" else "software", canvas.getAttribute("data-compencil-renderer"))
            val pixels = renderPixels(renderer, canvas, container, list)
            assertEquals(listOf(0, 0, 0, 255), rgba(pixels, 32, 16, 16))
        } finally {
            renderer.close()
            container.remove()
        }
    }

    @Test
    fun blurAndColorFilteredLayersStayOnWebGl2() = runTest {
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2") ?: return@runTest
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        val renderer = WebDisplayListRenderer(canvas, WebRenderBackend.WebGL2)
        try {
            canvas.width = 32
            canvas.height = 32
            val layerContent = DisplayListBuilder().apply {
                drawRect(Rect(12f, 12f, 20f, 20f), Brush.Solid(Color.Red))
            }.build()
            val blurred = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(8f, 8f, 24f, 24f), layerContent, ImageFilter.Blur(2f, 2f, TileMode.Decal))
            }.build()
            renderer.render(blurred)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val pixels = renderPixels(renderer, canvas, container, blurred)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            assertTrue(rgba(pixels, 32, 16, 16)[0] > 200, "blur center: ${rgba(pixels, 32, 16, 16)}")
            assertTrue(rgba(pixels, 32, 10, 16)[0] > 0, "blur halo: ${rgba(pixels, 32, 10, 16)}")

            val filtered = DisplayListBuilder().apply {
                drawRect(Rect(0f, 0f, 32f, 32f), Brush.Solid(Color.Black))
                drawLayer(Rect(8f, 8f, 24f, 24f), layerContent,
                    ImageFilter.color(ColorFilter.tint(Color.Blue)))
            }.build()
            renderer.render(filtered)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val filteredPixels = renderPixels(renderer, canvas, container, filtered)
            assertEquals("webgl2", canvas.getAttribute("data-compencil-renderer"))
            val colorPixel = rgba(filteredPixels, 32, 16, 16)
            assertTrue(colorPixel[2] > 200 && abs(colorPixel[0]) <= 1, "color filter: $colorPixel")
        } finally {
            renderer.close()
            container.remove()
        }
    }
}
