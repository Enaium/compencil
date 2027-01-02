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

package cn.enaium.compencil.benchmarks

import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.WindowSession
import cn.enaium.compencil.platform.web.WebApplicationHost
import cn.enaium.compencil.platform.web.WebRenderBackend
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.currentUiScope
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CancellationException
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import kotlin.math.max
import kotlin.math.min

internal data class BouncingSquaresBrowserOptions(
    val warmup: Int = 30,
    val samples: Int = 120,
    val count: Int = BouncingSquaresDefaultCount,
    val backend: WebRenderBackend = WebRenderBackend.WebGPU,
    val width: Int = BouncingSquaresWidth.toInt(),
    val height: Int = BouncingSquaresHeight.toInt(),
)

internal data class BouncingSquaresBrowserResult(
    val warmup: Int,
    val samples: Int,
    val count: Int,
    val width: Int,
    val height: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val backend: WebRenderBackend,
    val renderer: String,
    val intervals: LongArray,
    val updates: LongArray,
    val paints: LongArray,
    val paintedSamples: Int,
)

private fun queryInt(params: Map<String, String>, key: String, default: Int, minimum: Int): Int {
    val parsed = params[key]?.toIntOrNull() ?: return default
    return maxOf(minimum, parsed)
}

internal fun parseBouncingSquaresBrowserOptions(search: String): BouncingSquaresBrowserOptions {
    val params = search
        .removePrefix("?")
        .split('&')
        .filter { it.isNotEmpty() }
        .associate { part ->
            val separator = part.indexOf('=')
            if (separator < 0) part to "" else part.substring(0, separator) to part.substring(separator + 1)
        }
    val backend = when (params["backend"]?.lowercase()) {
        "webgl2", "gl", "opengles" -> WebRenderBackend.WebGL2
        "software", "cpu" -> WebRenderBackend.Software
        else -> WebRenderBackend.WebGPU
    }
    return BouncingSquaresBrowserOptions(
        warmup = queryInt(params, "warmup", 30, minimum = 0),
        samples = queryInt(params, "samples", 120, minimum = 1),
        count = queryInt(params, "count", BouncingSquaresDefaultCount, minimum = 1),
        backend = backend,
        width = queryInt(params, "width", BouncingSquaresWidth.toInt(), minimum = 1),
        height = queryInt(params, "height", BouncingSquaresHeight.toInt(), minimum = 1),
    )
}

private fun resolveLogicalSize(options: BouncingSquaresBrowserOptions): Pair<Int, Int> {
    // Mirrors WebApplicationHost's viewport capping for its non-fullscreen window.
    val logicalWidth = min(options.width, max(320, window.innerWidth))
    val logicalHeight = min(options.height, max(240, window.innerHeight))
    return logicalWidth to logicalHeight
}

private fun parseCssPixels(value: String?): Int? {
    val raw = value?.trim()?.removeSuffix("px") ?: return null
    return raw.toDoubleOrNull()?.toInt()?.takeIf { it > 0 }
}

private fun canvasLogicalSize(
    canvas: HTMLCanvasElement?,
    fallbackWidth: Int,
    fallbackHeight: Int,
): Pair<Int, Int> {
    if (canvas == null) return fallbackWidth to fallbackHeight
    val width = parseCssPixels(canvas.style.width) ?: fallbackWidth
    val height = parseCssPixels(canvas.style.height) ?: fallbackHeight
    return width to height
}

private fun rendererName(canvas: HTMLCanvasElement?, fallback: WebRenderBackend): String =
    canvas?.getAttribute("data-compencil-renderer")?.takeIf { it.isNotBlank() }
        ?: fallback.name.lowercase()

/**
 * Starts the bouncing-squares workload in [host] and reports the measured
 * frames through [onComplete] or [onError] after the current animation frame
 * has finished rendering.
 *
 * Asynchronous WebGPU initialization or a window resize restarts the warmup
 * instead of mixing renderers or surface sizes in one sample set.
 */
internal fun startBouncingSquaresBrowser(
    options: BouncingSquaresBrowserOptions,
    host: WebApplicationHost,
    onComplete: (BouncingSquaresBrowserResult) -> Unit,
    onError: (Throwable) -> Unit = {},
): WindowSession {
    val (initialWidth, initialHeight) = resolveLogicalSize(options)
    val squares = BouncingSquaresSimulation(
        count = options.count,
        width = initialWidth.toFloat(),
        height = initialHeight.toFloat(),
    )
    val intervals = LongArray(options.samples)
    val updates = LongArray(options.samples)
    val paints = LongArray(options.samples)
    val painted = BooleanArray(options.samples)
    var sample = -1
    var previous = 0L
    var paintCalls = 0
    var activeRenderer: String? = null
    var logicalWidth = initialWidth
    var logicalHeight = initialHeight
    var remainingWarmup = options.warmup
    var sampleIndex = 0
    var finished = false
    var rendererCanvas: HTMLCanvasElement? = null
    val canvasesBefore = document.querySelectorAll("canvas[data-compencil-renderer]").length
    val session = host.openWindow(
        WindowConfig(
            "Compencil ${options.count} squares",
            options.width,
            options.height,
            resizable = false,
        ),
    ) {
        val ui = currentUiScope.composition
        BouncingSquaresCanvas(
            squares,
            onPaint = { elapsed ->
                paintCalls++
                if (sample in 0 until options.samples) {
                    paints[sample] = elapsed
                    painted[sample] = true
                }
            },
        )
        LaunchedEffect(Unit) {
            fun resetRun(renderer: String, width: Int, height: Int) {
                activeRenderer = renderer
                logicalWidth = width
                logicalHeight = height
                if (width.toFloat() != squares.width || height.toFloat() != squares.height) {
                    squares.resize(width.toFloat(), height.toFloat())
                }
                remainingWarmup = options.warmup
                sampleIndex = 0
                previous = 0L
                sample = -1
                paintCalls = 0
                intervals.fill(0L)
                updates.fill(0L)
                paints.fill(0L)
                painted.fill(false)
            }
            try {
                while (!finished) {
                    withFrameNanos { now ->
                        val canvas = rendererCanvas
                        val currentRenderer = canvas?.getAttribute("data-compencil-renderer")
                            ?.takeIf { it.isNotBlank() }
                            ?: options.backend.name.lowercase()
                        if (currentRenderer == "pending") {
                            sample = -1
                            previous = 0L
                            paintCalls = 0
                            ui.requestFrame()
                            return@withFrameNanos
                        }
                        val (currentWidth, currentHeight) = canvasLogicalSize(
                            canvas,
                            logicalWidth,
                            logicalHeight,
                        )
                        if (activeRenderer != currentRenderer ||
                            currentWidth != logicalWidth ||
                            currentHeight != logicalHeight
                        ) {
                            resetRun(currentRenderer, currentWidth, currentHeight)
                            squares.update(0f)
                            sample = -1
                            ui.requestFrame()
                            previous = now
                            return@withFrameNanos
                        }
                        if (remainingWarmup > 0) {
                            remainingWarmup--
                            sample = -1
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            ui.requestFrame()
                            previous = now
                        } else if (sampleIndex < options.samples) {
                            val index = sampleIndex
                            sample = index
                            if (previous != 0L) intervals[index] = now - previous
                            val start = benchmarkNanoTime()
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            updates[index] = benchmarkNanoTime() - start
                            ui.requestFrame()
                            previous = now
                            sampleIndex++
                        } else {
                            sample = -1
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            ui.requestFrame()
                            finished = true
                        }
                    }
                }
                check(paintCalls >= options.warmup + options.samples) {
                    "Canvas draw was skipped during sampled frames"
                }
                check(painted.all { it }) { "Canvas draw was skipped during sampled frames" }
                val canvas = rendererCanvas
                val result = BouncingSquaresBrowserResult(
                    warmup = options.warmup,
                    samples = options.samples,
                    count = options.count,
                    width = logicalWidth,
                    height = logicalHeight,
                    frameWidth = canvas?.width ?: logicalWidth,
                    frameHeight = canvas?.height ?: logicalHeight,
                    backend = options.backend,
                    renderer = activeRenderer ?: rendererName(canvas, options.backend),
                    intervals = intervals,
                    updates = updates,
                    paints = paints,
                    paintedSamples = painted.count { it },
                )
                // Wait for the current render call to return before notifying
                // callers that may close the session or update the DOM.
                window.requestAnimationFrame { onComplete(result) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                window.requestAnimationFrame { onError(error) }
            }
        }
    }
    val canvases = document.querySelectorAll("canvas[data-compencil-renderer]")
    if (canvases.length > canvasesBefore) {
        rendererCanvas = canvases.item(canvases.length - 1) as? HTMLCanvasElement
    }
    return session
}

private fun summary(prefix: String, values: LongArray): String {
    if (values.isEmpty()) return "$prefix MedianMs=0.000 P95Ms=0.000 P99Ms=0.000 MaxMs=0.000"
    val sorted = values.copyOf().also { it.sort() }
    fun at(percentile: Double): Double {
        val index = kotlin.math.ceil(percentile * sorted.size).toInt().coerceIn(1, sorted.size) - 1
        return sorted[index] / 1_000_000.0
    }
    return "$prefix MedianMs=${formatMillis(at(0.50))} P95Ms=${formatMillis(at(0.95))} " +
        "P99Ms=${formatMillis(at(0.99))} MaxMs=${formatMillis(sorted.last() / 1_000_000.0)}"
}

private fun formatResult(result: BouncingSquaresBrowserResult): List<String> = buildList {
    add("configuration ${result.count} ${result.width} ${result.height} $BouncingSquaresSeed")
    add("renderer ${result.renderer}")
    add("framebuffer ${result.frameWidth} ${result.frameHeight}")
    add("platform browser-${result.backend.name.lowercase()}")
    add("status complete")
    add(summary("frame", result.intervals))
    add(summary("update", result.updates))
    add(summary("paint", result.paints))
    for (index in 0 until result.samples) {
        add("sample_ns ${result.intervals[index]}")
        add("update_ns ${result.updates[index]}")
        add("paint_ns ${result.paints[index]}")
    }
}

private fun formatError(options: BouncingSquaresBrowserOptions, error: Throwable): List<String> = listOf(
    "status error",
    "renderer ${options.backend.name.lowercase()}",
    "error ${error.message ?: error::class.simpleName ?: "unknown"}",
)

private fun publishOutput(lines: List<String>) {
    lines.forEach(::println)
    val output = (document.getElementById("benchmark-output") as? HTMLElement)
        ?: (document.createElement("pre") as HTMLElement).also { element ->
            element.id = "benchmark-output"
            document.body?.appendChild(element)
        }
    output.textContent = lines.joinToString("\n")
}

internal fun runBouncingSquaresBrowserMain() {
    val options = parseBouncingSquaresBrowserOptions(window.location.search)
    val host = WebApplicationHost(options.backend)
    try {
        startBouncingSquaresBrowser(
            options = options,
            host = host,
            onComplete = { result ->
                publishOutput(formatResult(result))
                host.closeAll()
            },
            onError = { error ->
                publishOutput(formatError(options, error))
                host.closeAll()
            },
        )
    } catch (error: Throwable) {
        publishOutput(formatError(options, error))
        host.closeAll()
    }
}
