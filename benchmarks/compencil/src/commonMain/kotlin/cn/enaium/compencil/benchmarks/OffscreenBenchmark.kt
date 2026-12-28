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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.FramePoolConfig
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFramePool
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.graphics.OffscreenGraphicsApi
import cn.enaium.compencil.platform.sdl.OpenGlOffscreenFramePool
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.ExternalSurface
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size

private data class Options(
    val warmup: Int = 20,
    val samples: Int = 60,
    val width: Int = 1280,
    val height: Int = 720,
    val cpuWidth: Int = 320,
    val cpuHeight: Int = 180,
    val backend: String = "auto",
)

private fun parseOptions(args: Array<String>): Options {
    var options = Options()
    for (arg in args) {
        val separator = arg.indexOf('=')
        if (!arg.startsWith("--") || separator < 0) continue
        val key = arg.substring(2, separator)
        val value = arg.substring(separator + 1)
        options = when (key) {
            "warmup" -> options.copy(warmup = value.toInt())
            "samples" -> options.copy(samples = value.toInt())
            "width" -> options.copy(width = value.toInt())
            "height" -> options.copy(height = value.toInt())
            "cpu-width" -> options.copy(cpuWidth = value.toInt())
            "cpu-height" -> options.copy(cpuHeight = value.toInt())
            "backend" -> options.copy(backend = value)
            else -> options
        }
    }
    return options
}

private fun formatDuration(nanos: Double): String = when {
    nanos >= 1_000_000.0 -> "${formatMillis(nanos / 1_000_000.0)} ms"
    nanos >= 1_000.0 -> "${formatMillis(nanos / 1_000.0)} us"
    else -> "${nanos.toLong()} ns"
}

private fun summarize(name: String, samples: LongArray) {
    if (samples.isEmpty()) return
    val sorted = samples.sortedArray()
    val medianNs = sorted[sorted.size / 2].toDouble()
    val p95Ns = sorted[((sorted.size - 1) * 95 / 100).coerceIn(0, sorted.lastIndex)].toDouble()
    val meanNs = samples.average()
    val fps = if (medianNs > 0.0) 1_000_000_000.0 / medianNs else 0.0
    println(
        "[offscreen] $name median=${formatDuration(medianNs)} " +
            "p95=${formatDuration(p95Ns)} mean=${formatDuration(meanNs)} " +
            "fps=${formatMillis(fps)}",
    )
}

private fun runFramePoolBenchmark(options: Options) {
    val size = OffscreenFrameSize(options.width, options.height)
    val pool = OffscreenFramePool(
        size = size,
        config = FramePoolConfig(initialBufferCount = 3, maxBufferCount = 3),
        createHandle = { index, _, _ ->
            ExternalImageHandle.Custom(OffscreenGraphicsApi.Cpu, resourceId = index.toLong() + 1)
        },
    )
    try {
        fun step(frameIndex: Int) {
            val writer = checkNotNull(pool.acquireWriteFrame())
            writer.publish(OffscreenFrameInfo(size, presentationTimeNanos = frameIndex.toLong()))
            val lease = checkNotNull(pool.acquireLatestFrame())
            lease.release()
        }
        repeat(options.warmup) { step(it) }
        val times = LongArray(options.samples)
        val offset = pool.frameSequence
        for (index in 0 until options.samples) {
            val start = benchmarkNanoTime()
            step((offset + index).toInt())
            times[index] = benchmarkNanoTime() - start
        }
        summarize("frame-pool roundtrip ${options.width}x${options.height}", times)
        println("[offscreen] frame-pool buffers=${pool.bufferCount} stats=${pool.stats}")
    } finally {
        pool.close()
    }
}

private fun runDisplayListBenchmark(options: Options) {
    val size = OffscreenFrameSize(options.width, options.height)
    val pool = OffscreenFramePool(
        size = size,
        config = FramePoolConfig(initialBufferCount = 3, maxBufferCount = 3),
        createHandle = { index, _, _ ->
            ExternalImageHandle.Custom(OffscreenGraphicsApi.Cpu, resourceId = index.toLong() + 1)
        },
    )
    val ui = UiComposition()
    try {
        ui.density = Density(1f, 1f)
        var compositions = 0
        var lastSequence = 0L
        fun publish() {
            val writer = checkNotNull(pool.acquireWriteFrame())
            writer.publish(OffscreenFrameInfo(size, presentationTimeNanos = writer.handle.resourceId))
            lastSequence = pool.frameSequence
        }
        publish()
        ui.setContent {
            compositions++
            ExternalSurface(pool, modifier = Modifier.fillMaxSize())
        }
        fun renderList(): Int {
            val list = ui.render(options.width, options.height)
            val external = list.commands.filterIsInstance<DrawCommand.DrawExternalFrame>()
            check(external.size == 1) { "Expected one external frame command, got ${external.size}" }
            check(external.single().frame.sequence == lastSequence) {
                "Display list used sequence ${external.single().frame.sequence}, expected $lastSequence"
            }
            return list.commands.size
        }
        renderList()
        val initialCompositions = compositions
        repeat(options.warmup) {
            publish()
            renderList()
        }
        val times = LongArray(options.samples)
        var commands = 0
        for (index in 0 until options.samples) {
            val start = benchmarkNanoTime()
            publish()
            commands = renderList()
            times[index] = benchmarkNanoTime() - start
        }
        check(compositions == initialCompositions) {
            "Frame publication recomposed the UI ${compositions - initialCompositions} times"
        }
        summarize("ui-display-list ${options.width}x${options.height} commands=$commands", times)
    } finally {
        ui.close()
        pool.close()
    }
}

private fun runCpuFallbackBenchmark(options: Options) {
    val width = options.cpuWidth
    val height = options.cpuHeight
    val size = OffscreenFrameSize(width, height)
    val pool = OffscreenFramePool(size = size)
    val renderer = SoftwareRenderer(width, height, Color.Black)
    val ui = UiComposition()
    try {
        ui.density = Density(1f, 1f)
        var compositions = 0
        fun publish(color: Color) {
            val writer = checkNotNull(pool.acquireWriteFrame())
            val image = (writer.handle as ExternalImageHandle.Cpu).image
            image.pixels.fill(color.toArgb())
            writer.publish(OffscreenFrameInfo(size))
        }
        publish(Color.Red)
        ui.setContent {
            compositions++
            ExternalSurface(pool, modifier = Modifier.size(width.dp, height.dp))
        }
        fun drawFrame() {
            renderer.render(ui.render(width, height))
        }
        drawFrame()
        val initialCompositions = compositions
        repeat(options.warmup) {
            publish(if (it and 1 == 0) Color.Blue else Color.Red)
            drawFrame()
        }
        val times = LongArray(options.samples)
        for (index in 0 until options.samples) {
            val start = benchmarkNanoTime()
            publish(if (index and 1 == 0) Color.Green else Color.Blue)
            drawFrame()
            times[index] = benchmarkNanoTime() - start
        }
        check(compositions == initialCompositions) {
            "CPU fallback frame publication recomposed the UI ${compositions - initialCompositions} times"
        }
        summarize("cpu-fallback software-render ${width}x${height}", times)
    } finally {
        ui.close()
        renderer.close()
        pool.close()
    }
}

private fun runOpenGlBenchmark(options: Options): Boolean {
    val requestedWidth = options.width
    val requestedHeight = options.height
    val window = try {
        SdlOffscreenWindow(requestedWidth, requestedHeight, SdlRendererPreference.OpenGl)
    } catch (error: Throwable) {
        println("[offscreen] OpenGL backend unavailable: ${error.message ?: error::class.simpleName}")
        return false
    }
    try {
        val surfaceWidth = window.width
        val surfaceHeight = window.height
        println("[offscreen] OpenGL renderer='${window.rendererName}' surface=${surfaceWidth}x${surfaceHeight}")
        val size = OffscreenFrameSize(surfaceWidth, surfaceHeight)
        val pool = OpenGlOffscreenFramePool(size)
        val ui = UiComposition()
        try {
            ui.density = Density(1f, 1f)
            var compositions = 0
            fun publish(color: Color) {
                val writer = checkNotNull(pool.acquireWriteFrame())
                pool.clearTarget(writer, color)
                writer.publish(OffscreenFrameInfo(size))
            }
            publish(Color.Red)
            ui.setContent {
                compositions++
                ExternalSurface(pool, modifier = Modifier.fillMaxSize())
            }
            fun drawFrame() {
                window.draw(ui.render(surfaceWidth, surfaceHeight))
            }
            drawFrame()
            val initial = window.readPixels()
            val center = ((surfaceHeight / 2) * surfaceWidth + surfaceWidth / 2) * 4
            val red = initial.rgba[center].toInt() and 255
            val green = initial.rgba[center + 1].toInt() and 255
            val blue = initial.rgba[center + 2].toInt() and 255
            check(red > 200 && green < 80 && blue < 80) {
                "OpenGL offscreen frame readback was not red: rgba=($red,$green,$blue,${initial.rgba[center + 3].toInt() and 255})"
            }
            val initialCompositions = compositions
            repeat(options.warmup) { index ->
                publish(if (index and 1 == 0) Color.Blue else Color.Red)
                drawFrame()
            }
            val times = LongArray(options.samples)
            val publishTimes = LongArray(options.samples)
            val acquireTimes = LongArray(options.samples)
            val renderTimes = LongArray(options.samples)
            val drawTimes = LongArray(options.samples)
            for (index in 0 until options.samples) {
                val frameStart = benchmarkNanoTime()
                val publishStart = benchmarkNanoTime()
                val writer = checkNotNull(pool.acquireWriteFrame())
                acquireTimes[index] = benchmarkNanoTime() - publishStart
                pool.clearTarget(writer, if (index and 1 == 0) Color.Green else Color.Blue)
                writer.publish(OffscreenFrameInfo(size))
                publishTimes[index] = benchmarkNanoTime() - publishStart
                val renderStart = benchmarkNanoTime()
                val list = ui.render(surfaceWidth, surfaceHeight)
                renderTimes[index] = benchmarkNanoTime() - renderStart
                val drawStart = benchmarkNanoTime()
                window.draw(list)
                drawTimes[index] = benchmarkNanoTime() - drawStart
                times[index] = benchmarkNanoTime() - frameStart
            }
            check(compositions == initialCompositions) {
                "OpenGL frame publication recomposed the UI ${compositions - initialCompositions} times"
            }
            summarize("opengl-zero-copy draw ${surfaceWidth}x${surfaceHeight}", times)
            summarize("opengl-clear-publish ${surfaceWidth}x${surfaceHeight}", publishTimes)
            summarize("opengl-acquire-wait ${surfaceWidth}x${surfaceHeight}", acquireTimes)
            summarize("opengl-ui-display-list ${surfaceWidth}x${surfaceHeight}", renderTimes)
            summarize("opengl-gpu-submit ${surfaceWidth}x${surfaceHeight}", drawTimes)
            val result = window.readPixels()
            val finalIndex = ((surfaceHeight / 2) * surfaceWidth + surfaceWidth / 2) * 4
            val alpha = result.rgba[finalIndex + 3].toInt() and 255
            check(alpha == 255) { "OpenGL offscreen result alpha=$alpha" }
        } finally {
            ui.close()
            pool.close()
        }
    } finally {
        window.close()
    }
    return true
}

internal fun runOffscreenBenchmark(args: Array<String>) {
    val options = parseOptions(args)
    println(
        "[offscreen] warmup=${options.warmup} samples=${options.samples} " +
            "surface=${options.width}x${options.height} cpu=${options.cpuWidth}x${options.cpuHeight} " +
            "backend=${options.backend}",
    )
    runFramePoolBenchmark(options)
    runDisplayListBenchmark(options)
    runCpuFallbackBenchmark(options)
    when (options.backend) {
        "none" -> println("[offscreen] OpenGL backend skipped (--backend=none)")
        "opengl", "auto" -> runOpenGlBenchmark(options)
        else -> error("Unknown --backend=${options.backend} (expected auto, opengl, or none)")
    }
}
