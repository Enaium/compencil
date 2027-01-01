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
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.UiComposition
import java.lang.management.ManagementFactory

/**
 * Bounded long-soak run for the 5,000-square window stress workload.
 *
 * The benchmark samples heap after forced collections at a warm-up boundary
 * and at the end of the run, and reports peak used heap plus frame-time
 * percentiles. It is intentionally finite so CI can run a short budget while
 * release qualification can pass a larger frame count or duration.
 */
fun main(args: Array<String>) {
    var warmup = 30
    var frames = 300
    var count = 5000
    var gcEvery = 60
    var maxRetainedGrowthMb = 32.0
    for (argument in args) {
        when {
            argument.startsWith("--warmup=") -> warmup = argument.substringAfter('=').toInt()
            argument.startsWith("--frames=") -> frames = argument.substringAfter('=').toInt()
            argument.startsWith("--count=") -> count = argument.substringAfter('=').toInt()
            argument.startsWith("--gc-every=") -> gcEvery = argument.substringAfter('=').toInt()
            argument.startsWith("--max-retained-growth-mb=") ->
                maxRetainedGrowthMb = argument.substringAfter('=').toDouble()
            argument == "--help" -> {
                println("Usage: SoakJvmKt [--warmup=N] [--frames=N] [--count=N] [--gc-every=N] [--max-retained-growth-mb=X]")
                return
            }
            else -> error("Unknown argument: $argument")
        }
    }
    require(warmup >= 0 && frames > 0 && count > 0)
    val runtime = Runtime.getRuntime()
    val memory = ManagementFactory.getMemoryMXBean()
    fun usedHeap(): Long = runtime.totalMemory() - runtime.freeMemory()
    fun collect() {
        repeat(3) {
            System.gc()
            Thread.sleep(15)
        }
    }

    val squares = BouncingSquaresSimulation(count)
    val frameNanos = LongArray(frames)
    val drawPasses = IntArray(1)
    var heapPeak = 0L
    var heapAfterWarmup = 0L
    var heapEnd = 0L
    var framesRun = 0
    val width = BouncingSquaresWidth.toInt()
    val height = BouncingSquaresHeight.toInt()
    UiComposition().use { ui ->
        val renderer = SoftwareRenderer(width, height)
        ui.density = Density(1f, 1f)
        ui.setContent {
            BouncingSquaresCanvas(squares, onPaint = { drawPasses[0]++ })
        }
        repeat(warmup) {
            squares.update(1f / 60f)
            ui.requestFrame()
            renderer.render(ui.render(width, height))
            heapPeak = maxOf(heapPeak, usedHeap())
        }
        collect()
        heapAfterWarmup = usedHeap()
        for (frame in 0 until frames) {
            val start = benchmarkNanoTime()
            squares.update(1f / 60f)
            ui.requestFrame()
            renderer.render(ui.render(width, height))
            frameNanos[frame] = benchmarkNanoTime() - start
            heapPeak = maxOf(heapPeak, usedHeap())
            if (gcEvery > 0 && (frame + 1) % gcEvery == 0) collect()
            framesRun++
        }
        collect()
        heapEnd = usedHeap()
    }
    check(drawPasses[0] >= framesRun) { "Canvas did not redraw every soak frame" }
    val sorted = frameNanos.sortedArray()
    val medianMs = sorted[sorted.size / 2] / 1_000_000.0
    val p95Ms = sorted[(sorted.size * 0.95).toInt().coerceAtMost(sorted.lastIndex)] / 1_000_000.0
    val retainedGrowthMb = (heapEnd - heapAfterWarmup) / (1024.0 * 1024.0)
    val peakHeapMb = heapPeak / (1024.0 * 1024.0)
    val gcCount = ManagementFactory.getGarbageCollectorMXBeans().sumOf { it.collectionCount }
    println("configuration count=$count warmup=$warmup frames=$frames gcEvery=$gcEvery")
    println("heapPeakMb=${"%.2f".format(peakHeapMb)} heapAfterWarmupMb=${"%.2f".format(heapAfterWarmup / (1024.0 * 1024.0))} heapEndMb=${"%.2f".format(heapEnd / (1024.0 * 1024.0))} retainedGrowthMb=${"%.2f".format(retainedGrowthMb)} maxRetainedGrowthMb=${"%.2f".format(maxRetainedGrowthMb)}")
    println("frameMedianMs=${"%.3f".format(medianMs)} frameP95Ms=${"%.3f".format(p95Ms)} gcCount=$gcCount")
    check(retainedGrowthMb <= maxRetainedGrowthMb) {
        "Retained heap grew by ${"%.2f".format(retainedGrowthMb)} MB (limit ${"%.2f".format(maxRetainedGrowthMb)} MB)"
    }
}
