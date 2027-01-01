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

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package cn.enaium.compencil.benchmarks

import cn.enaium.compencil.platform.web.WebApplicationHost
import cn.enaium.compencil.platform.web.WebRenderBackend
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.w3c.dom.HTMLCanvasElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun browserHasWebGpu(): Boolean = js("typeof navigator !== 'undefined' && !!navigator.gpu")

class BouncingSquaresBrowserTest {

    @Test
    fun simulationStaysInsideBoundsAndReversesVelocity() {
        val simulation = BouncingSquaresSimulation(64)
        val initialVx = simulation.vx.copyOf()
        val initialVy = simulation.vy.copyOf()
        repeat(600) { simulation.update(1f / 60f) }
        val tolerance = 1e-3f
        for (index in 0 until simulation.count) {
            val maxX = BouncingSquaresWidth - simulation.size[index]
            val maxY = BouncingSquaresHeight - simulation.size[index]
            assertTrue(
                simulation.x[index] >= -tolerance && simulation.x[index] <= maxX + tolerance,
                "x out of bounds at $index: ${simulation.x[index]} (max $maxX)",
            )
            assertTrue(
                simulation.y[index] >= -tolerance && simulation.y[index] <= maxY + tolerance,
                "y out of bounds at $index: ${simulation.y[index]} (max $maxY)",
            )
        }
        assertTrue(
            simulation.vx.indices.any { simulation.vx[it] != initialVx[it] } ||
                simulation.vy.indices.any { simulation.vy[it] != initialVy[it] },
            "Expected at least one edge collision",
        )
    }

    @Test
    fun browserHostRendersAndCompletesSampledFrames() = runTest {
        val host = WebApplicationHost(WebRenderBackend.Software)
        try {
            val options = BouncingSquaresBrowserOptions(
                warmup = 1,
                samples = 3,
                count = 64,
                backend = WebRenderBackend.Software,
                width = 320,
                height = 200,
            )
            val completion = CompletableDeferred<BouncingSquaresBrowserResult>()
            startBouncingSquaresBrowser(
                options = options,
                host = host,
                onComplete = { completion.complete(it) },
                onError = { completion.completeExceptionally(it) },
            )
            val result = completion.await()
            assertEquals(options.samples, result.samples)
            assertEquals(options.samples, result.intervals.size)
            assertEquals(options.samples, result.updates.size)
            assertEquals(options.samples, result.paints.size)
            assertEquals(options.samples, result.paintedSamples)
            assertEquals(options.width, result.width)
            assertEquals(options.height, result.height)
            assertTrue(result.frameWidth > 0 && result.frameHeight > 0)
            assertEquals("software", result.renderer)
            assertTrue(result.intervals.all { it > 0L })
            assertTrue(result.updates.all { it >= 0L })
            assertTrue(result.paints.all { it >= 0L })
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun simulationUsesConfiguredBounds() {
        val simulation = BouncingSquaresSimulation(32, width = 320f, height = 200f)
        repeat(600) { simulation.update(1f / 60f) }
        val tolerance = 1e-3f
        for (index in 0 until simulation.count) {
            assertTrue(
                simulation.x[index] >= -tolerance &&
                    simulation.x[index] <= 320f - simulation.size[index] + tolerance,
                "x out of custom bounds at $index: ${simulation.x[index]}",
            )
            assertTrue(
                simulation.y[index] >= -tolerance &&
                    simulation.y[index] <= 200f - simulation.size[index] + tolerance,
                "y out of custom bounds at $index: ${simulation.y[index]}",
            )
        }
    }

    @Test
    fun simulationClampsTinyBoundsAndResizes() {
        val simulation = BouncingSquaresSimulation(16, width = 1f, height = 1f)
        repeat(60) { simulation.update(1f / 60f) }
        for (index in 0 until simulation.count) {
            assertEquals(0f, simulation.x[index], "tiny x bound at $index")
            assertEquals(0f, simulation.y[index], "tiny y bound at $index")
        }
        simulation.resize(320f, 200f)
        assertEquals(320f, simulation.width)
        assertEquals(200f, simulation.height)
        repeat(600) { simulation.update(1f / 60f) }
        for (index in 0 until simulation.count) {
            assertTrue(simulation.x[index] >= -1e-3f && simulation.x[index] <= 320f)
            assertTrue(simulation.y[index] >= -1e-3f && simulation.y[index] <= 200f)
        }
    }

    @Test
    fun fillViewportHostResolvesCanvasSize() = runTest {
        val host = WebApplicationHost(WebRenderBackend.Software, fillViewport = true)
        try {
            val completion = CompletableDeferred<BouncingSquaresBrowserResult>()
            startBouncingSquaresBrowser(
                options = BouncingSquaresBrowserOptions(
                    warmup = 0,
                    samples = 1,
                    count = 16,
                    backend = WebRenderBackend.Software,
                    width = 320,
                    height = 200,
                ),
                host = host,
                onComplete = { completion.complete(it) },
                onError = { completion.completeExceptionally(it) },
            )
            val result = completion.await()
            assertEquals(maxOf(1, window.innerWidth), result.width)
            assertEquals(maxOf(1, window.innerHeight), result.height)
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun webgl2RendererRunsWhenAvailable() = runTest {
        val probe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        if (probe == null) return@runTest
        val host = WebApplicationHost(WebRenderBackend.WebGL2)
        try {
            val completion = CompletableDeferred<BouncingSquaresBrowserResult>()
            startBouncingSquaresBrowser(
                options = BouncingSquaresBrowserOptions(
                    warmup = 1,
                    samples = 1,
                    count = 64,
                    backend = WebRenderBackend.WebGL2,
                    width = 320,
                    height = 200,
                ),
                host = host,
                onComplete = { completion.complete(it) },
                onError = { completion.completeExceptionally(it) },
            )
            val result = completion.await()
            assertEquals("webgl2", result.renderer)
            assertEquals(1, result.paintedSamples)
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun webgpuBenchmarkRunsWhenAvailableOrFallsBackToWebgl2() = runTest {
        val webglProbe = (document.createElement("canvas") as HTMLCanvasElement).getContext("webgl2")
        if (webglProbe == null && !browserHasWebGpu()) return@runTest
        val host = WebApplicationHost(WebRenderBackend.WebGPU)
        try {
            val completion = CompletableDeferred<BouncingSquaresBrowserResult>()
            startBouncingSquaresBrowser(
                options = BouncingSquaresBrowserOptions(
                    warmup = 1,
                    samples = 1,
                    count = 64,
                    backend = WebRenderBackend.WebGPU,
                    width = 320,
                    height = 200,
                ),
                host = host,
                onComplete = { completion.complete(it) },
                onError = { completion.completeExceptionally(it) },
            )
            val result = completion.await()
            val expected = when {
                browserHasWebGpu() && webglProbe != null -> setOf("webgpu", "webgl2")
                webglProbe != null -> setOf("webgl2")
                else -> setOf("software")
            }
            assertTrue(result.renderer in expected, "expected $expected, got ${result.renderer}")
            assertEquals(1, result.paintedSamples)
        } finally {
            host.closeAll()
        }
    }

    @Test
    fun browserOptionsParseQueryParameters() {
        val options = parseBouncingSquaresBrowserOptions(
            "?warmup=2&samples=4&count=10&backend=software&width=320&height=200",
        )
        assertEquals(2, options.warmup)
        assertEquals(4, options.samples)
        assertEquals(10, options.count)
        assertEquals(WebRenderBackend.Software, options.backend)
        assertEquals(320, options.width)
        assertEquals(200, options.height)
    }
}
