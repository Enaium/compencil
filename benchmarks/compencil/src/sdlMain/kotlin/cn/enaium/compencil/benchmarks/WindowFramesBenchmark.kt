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

import cn.enaium.compencil.foundation.ScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.size
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

private const val Width = 384
private const val Height = 240
private const val Rows = 32
private const val RowHeight = 20

private fun offset(frame: Int) = frame * 2 % (Rows * RowHeight - Height)

internal fun runWindowFramesBenchmark(args: Array<String>) {
    require(args.size >= 3) {
        "Usage: WindowFramesBenchmarkKt <warmup> <samples> <captureDir> [--verify-only] [--backend=Auto|Vulkan|OpenGl|OpenGlEs|Metal|Software]"
    }
    val warmup = args[0].toInt()
    val samples = args[1].toInt()
    val captureDir = args[2]
    var verifyOnly = false
    var backend = SdlRendererPreference.Auto
    for (argument in args.drop(3)) {
        when {
            argument == "--verify-only" -> verifyOnly = true
            argument.startsWith("--backend=") -> {
                val value = argument.substringAfter('=')
                backend = SdlRendererPreference.entries.firstOrNull { it.name.equals(value, true) }
                    ?: error("Invalid backend: $value")
            }
            else -> error("Unknown argument: $argument")
        }
    }
    val end = warmup + samples
    val durations = LongArray(if (verifyOnly) 0 else samples)
    val scroll = ScrollState()
    val host = SdlApplication(backend)
    val colors = listOf(Color.fromArgb(0xFFE04030.toInt()), Color.fromArgb(0xFF2060C0.toInt()))
    var complete = false
    var failure: Throwable? = null
    host.run(WindowConfig("Compencil scroll benchmark", Width, Height, resizable = false)) {
        val ui = currentUiScope.composition
        Column(Modifier.size(Width.dp, Height.dp).verticalScroll(scroll)) {
            repeat(Rows) { row ->
                Row(Modifier.size(Width.dp, RowHeight.dp)) {
                    repeat(16) { col ->
                        val width = if (col % 2 == 0) 23 else 25
                        Box(Modifier.size(width.dp, RowHeight.dp).background(colors[(row + col) % 2])) {}
                    }
                }
            }
        }
        LaunchedEffect(Unit) {
            try {
                check(host.activeRendererName.isNotBlank()) { "No renderer selected" }
                var previous = 0L
                if (verifyOnly) withFrameNanos { /* Let the host measure the initial content before scrolling. */ }
                val first = if (verifyOnly) end else 0
                for (frame in first..end + 2) {
                    withFrameNanos {
                        val now = benchmarkNanoTime()
                        if (!verifyOnly && frame > warmup && frame <= end) durations[frame - warmup - 1] = now - previous
                        previous = now
                        if (frame > end) {
                            val index = frame - end - 1
                            val pixels = checkNotNull(host.readPixels()) { "No completed frame available for verification" }
                            val capture = Path(captureDir, "capture$index.rgba")
                            val sink = SystemFileSystem.sink(capture).buffered()
                            try {
                                sink.write(pixels.rgba, 0, pixels.rgba.size)
                            } finally {
                                sink.close()
                            }
                            println("capture $index ${pixels.width} ${pixels.height} ${offset(frame - 1)}")
                        }
                        if (frame <= end + 1) {
                            scroll.scrollTo(with(ui.density) { offset(frame).dp.roundToPx() })
                        }
                    }
                }
                complete = true
            } catch (error: Throwable) {
                failure = error
            } finally {
                host.requestExit()
            }
        }
    }
    failure?.let { throw it }
    check(complete) { "Window closed before the benchmark completed" }
    println("renderer ${host.activeRendererName}")
    for (ns in durations) println("sample_ns $ns")
}
