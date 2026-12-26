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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.fillMaxSize
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeSource

private const val DefaultCount = 5000
private const val Width = 1280f
private const val Height = 800f
private const val Seed = 42
private const val Background = 0xFF1E1E1E.toInt()

// Kotlin/Native has no System.nanoTime; a monotonic TimeSource is available on every target.
private val monotonic = TimeSource.Monotonic.markNow()
private fun nanoTime(): Long = monotonic.elapsedNow().inWholeNanoseconds

/** A 32-bit LCG so the JVM and GPUI workloads consume the same random sequence. */
private class Lcg(seed: Int) {
    private var state = seed

    fun next(): Int {
        state = state * 1664525 + 1013904223
        return state
    }

    fun nextFloat(): Float = (next().ushr(8) and 0xFFFFFF) / 16777216f
}

private class Squares(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val size = FloatArray(count)
    val colors = Array(count) { Color.Black }

    init {
        val random = Lcg(Seed)
        for (index in 0 until count) {
            val side = 8f + random.nextFloat() * 64f
            size[index] = side
            x[index] = random.nextFloat() * (Width - side)
            y[index] = random.nextFloat() * (Height - side)
            vx[index] = (random.nextFloat() * 2f - 1f) * 360f
            vy[index] = (random.nextFloat() * 2f - 1f) * 360f
            val rgb = random.next()
            colors[index] = Color.fromArgb((0xFF000000.toInt()) or (rgb and 0xFFFFFF))
        }
    }

    fun update(delta: Float) {
        val step = min(max(delta, 0f), 0.05f)
        for (index in 0 until count) {
            var nextX = x[index] + vx[index] * step
            if (nextX < 0f) {
                nextX = 0f
                vx[index] = -vx[index]
            } else if (nextX > Width - size[index]) {
                nextX = Width - size[index]
                vx[index] = -vx[index]
            }
            x[index] = nextX

            var nextY = y[index] + vy[index] * step
            if (nextY < 0f) {
                nextY = 0f
                vy[index] = -vy[index]
            } else if (nextY > Height - size[index]) {
                nextY = Height - size[index]
                vy[index] = -vy[index]
            }
            y[index] = nextY
        }
    }
}

/**
 * Independently moving, edge-bouncing rectangles rendered in one canvas.
 * The callback interval and CPU work are recorded separately.
 */
private fun headless(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference) {
    val squares = Squares(count)
    val frames = LongArray(samples)
    val updates = LongArray(samples)
    val builds = LongArray(samples)
    val draws = LongArray(samples)
    var drawPasses = 0
    UiComposition().use { ui ->
        SdlOffscreenWindow(Width.toInt(), Height.toInt(), preference).use { surface ->
            ui.density = Density(surface.width / Width, 1f)
            ui.setContent {
                Canvas(Modifier.fillMaxSize().background(Color.fromArgb(Background))) {
                    drawPasses++
                    val densityScale = density.density
                    for (index in 0 until count) {
                        val left = squares.x[index] * densityScale
                        val top = squares.y[index] * densityScale
                        drawRect(
                            Rect(left, top, left + squares.size[index] * densityScale, top + squares.size[index] * densityScale),
                            squares.colors[index],
                        )
                    }
                }
            }
            repeat(warmup) {
                squares.update(1f / 60f)
                ui.requestFrame()
                surface.render(ui.render(surface.width, surface.height))
            }
            check(drawPasses >= warmup) { "Canvas did not redraw during headless warmup" }
            for (index in 0 until samples) {
                val start = nanoTime()
                val updateStart = nanoTime()
                squares.update(1f / 60f)
                updates[index] = nanoTime() - updateStart
                ui.requestFrame()
                val buildStart = nanoTime()
                val list = ui.render(surface.width, surface.height)
                builds[index] = nanoTime() - buildStart
                val drawStart = nanoTime()
                surface.draw(list)
                draws[index] = nanoTime() - drawStart
                frames[index] = nanoTime() - start
            }
            check(drawPasses >= warmup + samples) { "Canvas draw was skipped during sampled frames" }
            // A single download after the measured frames waits for all submitted GPU work.
            surface.readPixels()
            println("configuration $count ${Width.toInt()} ${Height.toInt()} $Seed")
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
    var count = DefaultCount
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
    val squares = Squares(count)
    val intervals = LongArray(samples)
    val updates = LongArray(samples)
    val paints = LongArray(samples)
    val host = SdlApplication(preference, unfocusedRefreshRate = unfocusedRefreshRate)
    var sample = -1
    var previous = 0L
    var completed = false
    var failure: Throwable? = null
    host.run(WindowConfig("Compencil $count squares", Width.toInt(), Height.toInt(), resizable = false)) {
        val ui = currentUiScope.composition
        Canvas(Modifier.fillMaxSize().background(Color.fromArgb(Background))) {
            val densityScale = density.density
            val start = nanoTime()
            for (index in 0 until count) {
                val left = squares.x[index] * densityScale
                val top = squares.y[index] * densityScale
                drawRect(
                    Rect(left, top, left + squares.size[index] * densityScale, top + squares.size[index] * densityScale),
                    squares.colors[index],
                )
            }
            if (sample in 0 until samples) {
                paints[sample] = nanoTime() - start
            }
        }
        LaunchedEffect(Unit) {
            try {
                val end = warmup + samples
                for (frame in 0..end + 1) {
                    withFrameNanos { now ->
                        if (frame in (warmup + 1)..end) {
                            sample = frame - warmup - 1
                            if (previous != 0L) intervals[sample] = now - previous
                            val start = nanoTime()
                            squares.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            updates[sample] = nanoTime() - start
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
    check(paints.all { it > 0 }) { "Canvas draw was skipped during sampled frames" }
    println("configuration $count ${Width.toInt()} ${Height.toInt()} $Seed")
    println("renderer ${host.activeRendererName}")
    for (index in 0 until samples) {
        println("sample_ns ${intervals[index]}")
        println("update_ns ${updates[index]}")
        println("paint_ns ${paints[index]}")
    }
}
