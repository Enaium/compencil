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
import cn.enaium.compencil.graphics.compositeBlend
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
    fun nonSeparableBlendModesMatchReferenceOnGpuOrFallback() = runTest {
        val modes = listOf(
            BlendMode.Overlay, BlendMode.Darken, BlendMode.Lighten, BlendMode.ColorDodge,
            BlendMode.ColorBurn, BlendMode.HardLight, BlendMode.SoftLight, BlendMode.Difference,
            BlendMode.Exclusion, BlendMode.Hue, BlendMode.Saturation, BlendMode.Color,
            BlendMode.Luminosity,
        )
        val backdrop = Color(0xFF305070UL)
        val source = Color(0xFFC08040UL)
        val second = Color(0xFF40C080UL)
        val height = modes.size * 8 + 16
        val overlapRow = modes.size * 8
        val layerRow = overlapRow + 8
        val layerContent = DisplayListBuilder().apply {
            drawRect(Rect(4f, layerRow + 1f, 28f, layerRow + 7f), Brush.Solid(source))
        }.build()
        val scene = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 32f, height.toFloat()), Brush.Solid(backdrop))
            modes.forEachIndexed { index, mode ->
                drawRect(
                    Rect(4f, index * 8f + 1f, 28f, index * 8f + 7f),
                    Brush.Solid(source),
                    blendMode = mode,
                )
            }
            drawRect(
                Rect(2f, overlapRow + 1f, 20f, overlapRow + 7f),
                Brush.Solid(source),
                blendMode = BlendMode.Overlay,
            )
            drawRect(
                Rect(12f, overlapRow + 1f, 30f, overlapRow + 7f),
                Brush.Solid(second),
                blendMode = BlendMode.Overlay,
            )
            drawLayer(
                Rect(4f, layerRow + 1f, 28f, layerRow + 7f),
                layerContent,
                blendMode = BlendMode.Overlay,
            )
        }.build()
        val container = document.createElement("div")
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        container.appendChild(canvas)
        document.body!!.appendChild(container)
        try {
            for (backend in listOf(WebRenderBackend.WebGL2, WebRenderBackend.WebGPU, WebRenderBackend.Software)) {
                val renderer = WebDisplayListRenderer(canvas, backend)
                try {
                    canvas.width = 32
                    canvas.height = height
                    renderer.render(scene)
                    val deadline = window.performance.now() + 1500
                    while (backend == WebRenderBackend.WebGPU &&
                        canvas.getAttribute("data-compencil-renderer") != "webgpu" &&
                        window.performance.now() < deadline
                    ) {
                        suspendCoroutine { next -> window.requestAnimationFrame { next.resume(Unit) } }
                        renderer.render(scene)
                    }
                    val pixels = suspendCoroutine<Uint8Array> { next ->
                        window.requestAnimationFrame {
                            renderer.render(scene)
                            val visible = if (canvas.getAttribute("data-compencil-renderer") == "software") canvas
                            else container.querySelector("canvas[aria-hidden]") as HTMLCanvasElement
                            val output = document.createElement("canvas") as HTMLCanvasElement
                            output.width = 32
                            output.height = height
                            val ctx = output.getContext("2d") as CanvasRenderingContext2D
                            ctx.drawImage(visible, 0.0, 0.0)
                            next.resume(Uint8Array(ctx.getImageData(0.0, 0.0, 32.0, height.toDouble()).data.buffer))
                        }
                    }
                    fun checkPixel(x: Int, y: Int, expectedColor: Color, label: String) {
                        val at = (y * 32 + x) * 4
                        val actual = (pixels[at].toInt() and 255) shl 16 or
                            ((pixels[at + 1].toInt() and 255) shl 8) or
                            (pixels[at + 2].toInt() and 255)
                        val expected = (expectedColor.red shl 16) or
                            (expectedColor.green shl 8) or expectedColor.blue
                        fun channelDelta(shift: Int) =
                            kotlin.math.abs(((actual shr shift) and 255) - ((expected shr shift) and 255))
                        assertTrue(
                            channelDelta(16) <= 3 && channelDelta(8) <= 3 && channelDelta(0) <= 3,
                            "backend=$backend $label actual=${actual.toString(16)} " +
                                "expected=${expected.toString(16)}",
                        )
                    }
                    modes.forEachIndexed { index, mode ->
                        checkPixel(16, index * 8 + 4, compositeBlend(source, backdrop, mode), "mode=$mode")
                    }
                    val firstComposite = compositeBlend(source, backdrop, BlendMode.Overlay)
                    val secondComposite = compositeBlend(second, firstComposite, BlendMode.Overlay)
                    checkPixel(14, overlapRow + 4, secondComposite, "overlap")
                    checkPixel(4, overlapRow + 4, firstComposite, "single")
                    checkPixel(28, overlapRow + 4, compositeBlend(second, backdrop, BlendMode.Overlay), "single2")
                    checkPixel(16, layerRow + 4, firstComposite, "layer")
                } finally {
                    renderer.close()
                }
            }
        } finally {
            container.remove()
        }
    }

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
