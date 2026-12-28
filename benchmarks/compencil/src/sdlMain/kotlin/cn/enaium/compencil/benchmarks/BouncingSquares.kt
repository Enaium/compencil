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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.currentUiScope

/**
 * Independently moving, edge-bouncing rectangles rendered in one canvas.
 * The callback interval and CPU work are recorded separately.
 */
private fun headless(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference) {
    val squares = BouncingSquaresSimulation(count)
    val frames = LongArray(samples)
    val updates = LongArray(samples)
    val builds = LongArray(samples)
    val draws = LongArray(samples)
    var drawPasses = 0
    UiComposition().use { ui ->
        SdlOffscreenWindow(BouncingSquaresWidth.toInt(), BouncingSquaresHeight.toInt(), preference).use { surface ->
            ui.density = Density(surface.width / BouncingSquaresWidth, 1f)
            ui.setContent {
                BouncingSquaresCanvas(squares, onPaint = { drawPasses++ })
            }
            repeat(warmup) {
                squares.update(1f / 60f)
                ui.requestFrame()
                surface.render(ui.render(surface.width, surface.height))
            }
            check(drawPasses >= warmup) { "Canvas did not redraw during headless warmup" }
            for (index in 0 until samples) {
                val start = benchmarkNanoTime()
                val updateStart = benchmarkNanoTime()
                squares.update(1f / 60f)
                updates[index] = benchmarkNanoTime() - updateStart
                ui.requestFrame()
                val buildStart = benchmarkNanoTime()
                val list = ui.render(surface.width, surface.height)
                builds[index] = benchmarkNanoTime() - buildStart
                val drawStart = benchmarkNanoTime()
                surface.draw(list)
                draws[index] = benchmarkNanoTime() - drawStart
                frames[index] = benchmarkNanoTime() - start
            }
            check(drawPasses >= warmup + samples) { "Canvas draw was skipped during sampled frames" }
            // A single download after the measured frames waits for all submitted GPU work.
            surface.readPixels()
            println("configuration $count ${BouncingSquaresWidth.toInt()} ${BouncingSquaresHeight.toInt()} $BouncingSquaresSeed")
            println("renderer ${surface.rendererName}")
            println("framebuffer ${surface.width} ${surface.height}")
            for (index in 0 until samples) {
                println("frame_ns ${frames[index]}")
                println("update_ns ${updates[index]}")
                println("build_ns ${builds[index]}")
                println("draw_ns ${draws[index]}")
            }
        }
    }
}

fun main(args: Array<String>) {
    require(args.size >= 2) { "Usage: BouncingSquaresKt <warmup> <samples> [headless] [count]" }
    val warmup = args[0].toInt()
    val samples = args[1].toInt()
    var headlessMode = false
    var count = BouncingSquaresDefaultCount
    var preference = SdlRendererPreference.Metal
    var unfocusedRefreshRate = 30f
    for (argument in args.drop(2)) {
        when {
            argument == "headless" -> headlessMode = true
            argument.startsWith("--backend=") -> {
                val value = argument.substringAfter('=')
                preference = SdlRendererPreference.entries.firstOrNull { it.name.equals(value, true) }
                    ?: error("Invalid backend: $value")
            }
            argument.startsWith("--unfocused=") -> {
                unfocusedRefreshRate = argument.substringAfter('=').toFloatOrNull()
                    ?: error("Invalid unfocused refresh rate: $argument")
            }
            else -> count = argument.toIntOrNull() ?: error("Invalid count: $argument")
        }
    }
    require(warmup >= 0 && samples > 0 && count > 0)
    if (headlessMode) {
        headless(warmup, samples, count, preference)
        return
    }
    val squares = BouncingSquaresSimulation(count)
    val intervals = LongArray(samples)
    val updates = LongArray(samples)
    val paints = LongArray(samples)
    val painted = BooleanArray(samples)
    val host = SdlApplication(preference, unfocusedRefreshRate = unfocusedRefreshRate)
    var sample = -1
    var previous = 0L
    var completed = false
    var failure: Throwable? = null
    host.run(
        WindowConfig(
            "Compencil $count squares",
            BouncingSquaresWidth.toInt(),
            BouncingSquaresHeight.toInt(),
            resizable = false,
        ),
    ) {
        val ui = currentUiScope.composition
        BouncingSquaresCanvas(
            squares,
            onPaint = { elapsed ->
                if (sample in 0 until samples) {
                    paints[sample] = elapsed
                    painted[sample] = true
                }
            },
        )
        LaunchedEffect(Unit) {
            try {
                val end = warmup + samples
                for (frame in 0..end + 1) {
                    withFrameNanos { now ->
                        if (frame in (warmup + 1)..end) {
                            sample = frame - warmup - 1
                            if (previous != 0L) intervals[sample] = now - previous
                            val start = benchmarkNanoTime()
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            updates[sample] = benchmarkNanoTime() - start
                            ui.requestFrame()
                        } else {
                            sample = -1
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            ui.requestFrame()
                        }
                        previous = now
                    }
                }
                completed = true
            } catch (error: Throwable) {
                failure = error
            } finally {
                host.requestExit()
            }
        }
    }
    failure?.let { throw it }
    check(completed) { "Window closed before the benchmark completed" }
    check(painted.all { it }) { "Canvas draw was skipped during sampled frames" }
    println("configuration $count ${BouncingSquaresWidth.toInt()} ${BouncingSquaresHeight.toInt()} $BouncingSquaresSeed")
    println("renderer ${host.activeRendererName}")
    for (index in 0 until samples) {
        println("sample_ns ${intervals[index]}")
        println("update_ns ${updates[index]}")
        println("paint_ns ${paints[index]}")
    }
}
