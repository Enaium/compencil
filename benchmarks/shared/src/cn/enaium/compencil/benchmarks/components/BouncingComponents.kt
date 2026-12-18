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

package cn.enaium.compencil.benchmarks.components

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.size
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeSource

private const val DefaultCount = 3000
private const val Width = 1280f
private const val Height = 800f
private const val Seed = 42
private const val Background = 0xFF1E1E1E.toInt()

private val monotonic = TimeSource.Monotonic.markNow()
private fun nanoTime(): Long = monotonic.elapsedNow().inWholeNanoseconds

private class Lcg(seed: Int) {
    private var state = seed

    fun next(): Int {
        state = state * 1664525 + 1013904223
        return state
    }

    fun nextFloat(): Float = (next().ushr(8) and 0xFFFFFF) / 16777216f
}

private class Blocks(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val size = FloatArray(count)
    val colors = Array(count) { Color.Black }

    init {
        val random = Lcg(Seed)
        for (index in 0 until count) {
            val side = 8f + random.nextFloat() * 48f
            size[index] = side
            x[index] = random.nextFloat() * (Width - side)
            y[index] = random.nextFloat() * (Height - side)
            vx[index] = (random.nextFloat() * 2f - 1f) * 360f
            vy[index] = (random.nextFloat() * 2f - 1f) * 360f
            val rgb = random.next()
            colors[index] = Color.fromArgb(0xFF000000.toInt() or (rgb and 0xFFFFFF))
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

@Composable
private fun BouncingBlock(blocks: Blocks, index: Int, tick: Int) {
    if (tick < 0) return
    val side = blocks.size[index]
    val shape = RoundedCornerShape(minOf(12f, side / 4f).dp)
    Box(
        Modifier
            .offset(blocks.x[index].dp, blocks.y[index].dp)
            .size(side.dp)
            .background(blocks.colors[index], shape)
            .border(1.dp, Color.White.withAlpha(0.18f), shape),
    ) {}
}

@Composable
private fun ComponentField(
    blocks: Blocks,
    tick: () -> Int,
    onComposed: ((Int, Long) -> Unit)? = null,
) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(Background))) {
        val currentTick = tick()
        val start = nanoTime()
        for (index in 0 until blocks.count) {
            key(index) {
                BouncingBlock(blocks, index, currentTick)
            }
        }
        if (onComposed != null) onComposed(currentTick, nanoTime() - start)
    }
}

/**
 * Thousands of real UI nodes bouncing off the window edges. Unlike
 * [BouncingSquaresKt][cn.enaium.compencil.benchmarks.main], every moving
 * rectangle is an offset/size/background/border component that must be
 * composed, measured, placed and recorded into the display list each frame.
 */
private fun headless(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference) {
    val blocks = Blocks(count)
    val tick = mutableStateOf(0)
    val frames = LongArray(samples)
    val updates = LongArray(samples)
    val compose = LongArray(samples)
    val renders = LongArray(samples)
    val draws = LongArray(samples)
    UiComposition().use { ui ->
        SdlOffscreenWindow(Width.toInt(), Height.toInt(), preference).use { surface ->
            ui.density = Density(surface.width / Width, 1f)
            ui.setContent {
                ComponentField(blocks, tick = { tick.value })
            }
            var frameTime = 0L
            repeat(warmup) {
                blocks.update(1f / 60f)
                tick.value++
                frameTime += 16_666_667L
                ui.sendFrame(frameTime)
                surface.render(ui.render(surface.width, surface.height))
            }
            for (index in 0 until samples) {
                val start = nanoTime()
                val updateStart = nanoTime()
                blocks.update(1f / 60f)
                updates[index] = nanoTime() - updateStart
                tick.value++
                frameTime += 16_666_667L
                val composeStart = nanoTime()
                ui.sendFrame(frameTime)
                val composeEnd = nanoTime()
                compose[index] = composeEnd - composeStart
                val renderStart = nanoTime()
                val list = ui.render(surface.width, surface.height)
                val renderEnd = nanoTime()
                renders[index] = renderEnd - renderStart
                val drawStart = nanoTime()
                surface.draw(list)
                draws[index] = nanoTime() - drawStart
                frames[index] = nanoTime() - start
            }
            surface.readPixels()
            println("configuration components $count ${Width.toInt()} ${Height.toInt()} $Seed")
            println("renderer ${surface.rendererName}")
            println("framebuffer ${surface.width} ${surface.height}")
            for (index in 0 until samples) {
                println("frame_ns ${frames[index]}")
                println("update_ns ${updates[index]}")
                println("compose_ns ${compose[index]}")
                println("render_ns ${renders[index]}")
                println("draw_ns ${draws[index]}")
            }
        }
    }
}

private fun windowed(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference, unfocusedRefreshRate: Float) {
    val blocks = Blocks(count)
    val intervals = LongArray(samples)
    val updates = LongArray(samples)
    val composes = LongArray(samples)
    val host = SdlApplication(preference, unfocusedRefreshRate = unfocusedRefreshRate)
    var sample = -1
    var previous = 0L
    var completed = false
    var failure: Throwable? = null
    host.run(WindowConfig("Compencil $count component bounce", Width.toInt(), Height.toInt(), resizable = false)) {
        val tick = remember { mutableStateOf(0) }
        ComponentField(blocks, tick = { tick.value }) { _, elapsed ->
            if (sample in 0 until samples) composes[sample] = elapsed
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
                            blocks.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                            updates[sample] = nanoTime() - start
                        } else {
                            sample = -1
                            blocks.update(if (previous == 0L) 0f else (now - previous) / 1_000_000_000f)
                        }
                        previous = now
                        tick.value++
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
    println("configuration components $count ${Width.toInt()} ${Height.toInt()} $Seed")
    println("renderer ${host.activeRendererName}")
    for (index in 0 until samples) {
        println("sample_ns ${intervals[index]}")
        println("update_ns ${updates[index]}")
        println("compose_ns ${composes[index]}")
    }
}

fun main(args: Array<String>) {
    require(args.size >= 2) { "Usage: BouncingComponentsKt <warmup> <samples> [headless] [count]" }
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
    } else {
        windowed(warmup, samples, count, preference, unfocusedRefreshRate)
    }
}
