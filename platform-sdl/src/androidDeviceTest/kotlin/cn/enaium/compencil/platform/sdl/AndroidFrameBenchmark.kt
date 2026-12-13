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

package cn.enaium.compencil.platform.sdl

import android.os.Bundle
import android.util.Log
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.fillMaxSize
import kotlin.math.max
import kotlin.math.min

private const val BenchmarkWidth = 1220f
private const val BenchmarkHeight = 2542f
private const val BenchmarkSeed = 42
private const val WarmupFrames = 120
private const val SampleFrames = 600

private class AndroidLcg(seed: Int) {
    private var state = seed

    fun next(): Int {
        state = state * 1664525 + 1013904223
        return state
    }

    fun nextFloat(): Float = (next().ushr(8) and 0xFFFFFF) / 16777216f
}

private class AndroidSquares(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val size = FloatArray(count)
    val colors = Array(count) { Color.Black }

    init {
        val random = AndroidLcg(BenchmarkSeed)
        for (index in 0 until count) {
            val side = 8f + random.nextFloat() * 64f
            size[index] = side
            x[index] = random.nextFloat() * (BenchmarkWidth - side)
            y[index] = random.nextFloat() * (BenchmarkHeight - side)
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
            } else if (nextX > BenchmarkWidth - size[index]) {
                nextX = BenchmarkWidth - size[index]
                vx[index] = -vx[index]
            }
            x[index] = nextX

            var nextY = y[index] + vy[index] * step
            if (nextY < 0f) {
                nextY = 0f
                vy[index] = -vy[index]
            } else if (nextY > BenchmarkHeight - size[index]) {
                nextY = BenchmarkHeight - size[index]
                vy[index] = -vy[index]
            }
            y[index] = nextY
        }
    }
}

private class AndroidBenchmarkState(count: Int) {
    val squares = AndroidSquares(count)
    val intervals = LongArray(SampleFrames)
    val updates = LongArray(SampleFrames)
    val paints = LongArray(SampleFrames)
    var sample = -1
}

/**
 * Device-side counterpart to benchmarks/compencil's bouncing-squares test.
 * Launch with `--ei count 10000`; the activity logs one summary line after warmup.
 */
class AndroidFrameBenchmarkActivity : SdlApplicationActivity() {
    override val rendererPreference = SdlRendererPreference.Vulkan
    override val windowConfig = WindowConfig("Compencil benchmark", 480, 900)

    private var count = 5000

    override fun onCreate(savedInstanceState: Bundle?) {
        count = intent?.getIntExtra("count", 5000) ?: 5000
        super.onCreate(savedInstanceState)
    }

    override fun onRendererReady(name: String) {
        rendererName = name
        Log.i("CompencilBench", "renderer $name")
    }

    @Composable
    override fun Content() {
        val ui = currentUiScope.composition
        // The scene, sample arrays and current sample must survive recomposition;
        // otherwise the draw lambda can capture a fresh scene while the frame
        // effect keeps mutating the old one.
        val state = remember { AndroidBenchmarkState(count) }
        Canvas(Modifier.fillMaxSize().background(Color.fromArgb(0xFF1E1E1E.toInt()))) {
            val scale = size.width / BenchmarkWidth
            val squares = state.squares
            val start = System.nanoTime()
            for (index in 0 until count) {
                val left = squares.x[index] * scale
                val top = squares.y[index] * scale
                drawRect(
                    Rect(
                        left,
                        top,
                        left + squares.size[index] * scale,
                        top + squares.size[index] * scale,
                    ),
                    squares.colors[index],
                )
            }
            if (state.sample in 0 until SampleFrames) state.paints[state.sample] = System.nanoTime() - start
        }
        LaunchedEffect(Unit) {
            var frame = 0
            var last = 0L
            while (frame <= WarmupFrames + SampleFrames) {
                withFrameNanos { now ->
                    // The scene is mutated outside the snapshot system; request a
                    // frame explicitly so the platform actually re-runs and draws
                    // the display list instead of only advancing the frame clock.
                    ui.requestFrame()
                    if (last != 0L) {
                        val interval = now - last
                        if (frame in (WarmupFrames + 1)..(WarmupFrames + SampleFrames)) {
                            state.sample = frame - WarmupFrames - 1
                            state.intervals[state.sample] = interval
                            val updateStart = System.nanoTime()
                            state.squares.update(interval / 1_000_000_000f)
                            state.updates[state.sample] = System.nanoTime() - updateStart
                        } else {
                            state.sample = -1
                            state.squares.update(if (last == 0L) 0f else interval / 1_000_000_000f)
                        }
                    }
                    last = now
                    frame++
                }
            }
            state.sample = -1
            val summary = summarize(state.intervals)
            val paintsSummary = summarize(state.paints)
            val updatesSummary = summarize(state.updates)
            Log.i(
                "CompencilBench",
                "result count=$count renderer=$rendererName " +
                    "median=${"%.3f".format(summary[0] / 1_000_000f)} " +
                    "p95=${"%.3f".format(summary[1] / 1_000_000f)} " +
                    "p99=${"%.3f".format(summary[2] / 1_000_000f)} " +
                    "max=${"%.3f".format(summary[3] / 1_000_000f)} " +
                    "paint=${"%.3f".format(paintsSummary[0] / 1_000_000f)} " +
                    "update=${"%.3f".format(updatesSummary[0] / 1_000_000f)}",
            )
        }
    }

    companion object {
        @Volatile
        var rendererName: String? = null

        private fun summarize(values: LongArray): FloatArray {
            val sorted = values.copyOf().apply { sort() }
            fun at(percent: Double): Float =
                sorted[((sorted.size - 1) * percent).toInt().coerceIn(0, sorted.size - 1)].toFloat()
            return floatArrayOf(at(0.5), at(0.95), at(0.99), sorted.last().toFloat())
        }
    }
}
