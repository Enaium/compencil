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
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.currentUiScope

/**
 * Windowed GPU pressure soak for the moving 5,000-square workload.
 *
 * Unlike the headless software soak, this exercises real presentation, GPU
 * command submission, swapchain/texture rotation, frame pacing, and renderer
 * recovery. It samples retained heap, direct buffers, resident set size, GC
 * counts, frame interval jitter, and paint time around a warm-up boundary.
 */
fun main(args: Array<String>) {
    var warmup = 30
    var frames = 300
    var count = BouncingSquaresDefaultCount
    var maxRetainedGrowthMb = 64.0
    var preference = SdlRendererPreference.Auto
    for (argument in args) {
        when {
            argument.startsWith("--warmup=") -> warmup = argument.substringAfter('=').toInt()
            argument.startsWith("--frames=") -> frames = argument.substringAfter('=').toInt()
            argument.startsWith("--count=") -> count = argument.substringAfter('=').toInt()
            argument.startsWith("--max-retained-growth-mb=") ->
                maxRetainedGrowthMb = argument.substringAfter('=').toDouble()
            argument.startsWith("--backend=") -> {
                val value = argument.substringAfter('=')
                preference = if (value.equals("Auto", ignoreCase = true)) SdlRendererPreference.Auto
                else SdlRendererPreference.entries.firstOrNull { it.name.equals(value, true) }
                    ?: error("Invalid backend: $value")
            }
            argument == "--help" -> {
                println(
                    "Usage: WindowSoakJvmKt [--warmup=N] [--frames=N] [--count=N] " +
                        "[--max-retained-growth-mb=X] [--backend=Auto|Metal|Vulkan|OpenGl|OpenGlEs|Software]",
                )
                return
            }
            else -> error("Unknown argument: $argument")
        }
    }
    require(warmup >= 0 && frames > 0 && count > 0)

    val squares = BouncingSquaresSimulation(count)
    val frameNanos = LongArray(frames)
    val paintNanos = LongArray(warmup + frames + 8)
    val paintCount = IntArray(1)
    var warmupMemory = soakMemorySample()
    var endMemory = warmupMemory
    var gcWarmup = gcCounters()
    var gcEnd = gcWarmup
    var completed = false
    var failure: Throwable? = null
    val host = SdlApplication(preference, unfocusedRefreshRate = 60f)
    host.run(
        WindowConfig(
            "Compencil soak $count squares",
            BouncingSquaresWidth.toInt(),
            BouncingSquaresHeight.toInt(),
            resizable = false,
        ),
    ) {
        val ui = currentUiScope.composition
        BouncingSquaresCanvas(
            squares,
            onPaint = { elapsed ->
                val index = paintCount[0]++
                if (index in paintNanos.indices) paintNanos[index] = elapsed
            },
        )
        LaunchedEffect(Unit) {
            try {
                var previous = 0L
                repeat(warmup) {
                    withFrameNanos { now ->
                        val dt = if (previous == 0L) 1f / 60f else ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        squares.update(dt)
                        previous = now
                        ui.requestFrame()
                    }
                }
                // Force a clean baseline outside the measured interval.
                collectGarbageForBaseline()
                warmupMemory = soakMemorySample()
                gcWarmup = gcCounters()
                val paintBase = paintCount[0]
                // Re-anchor pacing after the explicit collection pause.
                withFrameNanos { now ->
                    squares.update(1f / 60f)
                    previous = now
                    ui.requestFrame()
                }
                for (index in 0 until frames) {
                    withFrameNanos { now ->
                        val elapsed = (now - previous).coerceAtLeast(0L)
                        frameNanos[index] = elapsed
                        val dt = (elapsed / 1_000_000_000f).let { if (it in 1e-6f..0.05f) it else 1f / 60f }
                        squares.update(dt)
                        previous = now
                        ui.requestFrame()
                    }
                }
                check(paintCount[0] - paintBase >= frames) { "Canvas did not redraw every sampled soak frame" }
                completed = true
            } catch (error: Throwable) {
                failure = error
            } finally {
                host.requestExit()
            }
        }
    }
    failure?.let { throw it }
    check(completed) { "Window closed before the GPU soak completed" }
    collectGarbageForBaseline()
    endMemory = soakMemorySample()
    gcEnd = gcCounters()

    val retainedGrowthMb = (endMemory.heapUsedBytes - warmupMemory.heapUsedBytes) / (1024.0 * 1024.0)
    val directGrowthMb = (endMemory.directBytes - warmupMemory.directBytes) / (1024.0 * 1024.0)
    val warmResident = warmupMemory.residentBytes
    val endResident = endMemory.residentBytes
    val residentGrowthMb = if (warmResident != null && endResident != null) {
        (endResident - warmResident) / (1024.0 * 1024.0)
    } else null
    println(
        "configuration mode=window count=$count warmup=$warmup frames=$frames " +
            "backend=${preference.name} renderer=${host.activeRendererName}",
    )
    println(formatMemoryLine("warmup", warmupMemory))
    println(formatMemoryLine("end", endMemory))
    println(
        "retainedGrowthMb=${"%.2f".format(retainedGrowthMb)} maxRetainedGrowthMb=${"%.2f".format(maxRetainedGrowthMb)} " +
            "directGrowthMb=${"%.2f".format(directGrowthMb)} " +
            "residentGrowthMb=${residentGrowthMb?.let { "%.2f".format(it) } ?: "n/a"}",
    )
    val painted = paintCount[0].coerceAtMost(paintNanos.size)
    println(formatFrameMetrics("frame", frameNanos))
    println(formatFrameMetrics("paint", paintNanos.copyOf(painted)))
    println(
        "gcCount=${gcEnd.count - gcWarmup.count} gcTimeMs=${gcEnd.timeMs - gcWarmup.timeMs} " +
            "gcTotalCount=${gcEnd.count} gcTotalTimeMs=${gcEnd.timeMs} " +
            "rendererRecoveries=${host.rendererRecoveryCount} driverAnomalies=${host.rendererRecoveryCount}",
    )
    check(retainedGrowthMb <= maxRetainedGrowthMb) {
        "Retained heap grew by ${"%.2f".format(retainedGrowthMb)} MB (limit ${"%.2f".format(maxRetainedGrowthMb)} MB)"
    }
    println("status=passed")
}
