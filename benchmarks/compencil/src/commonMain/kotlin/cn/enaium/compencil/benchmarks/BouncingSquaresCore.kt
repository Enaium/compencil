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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import kotlin.math.max
import kotlin.math.min

internal const val BouncingSquaresDefaultCount = 5000
internal const val BouncingSquaresWidth = 1280f
internal const val BouncingSquaresHeight = 800f
internal const val BouncingSquaresSeed = 42
internal const val BouncingSquaresBackground = 0xFF1E1E1E.toInt()

/** A 32-bit LCG so every platform consumes the same random sequence. */
private class BouncingSquaresRandom(seed: Int) {
    private var state = seed

    fun next(): Int {
        state = state * 1664525 + 1013904223
        return state
    }

    fun nextFloat(): Float = (next().ushr(8) and 0xFFFFFF) / 16777216f
}

/** Shared simulation state for the bouncing-squares benchmark. */
internal class BouncingSquaresSimulation(
    val count: Int,
    width: Float = BouncingSquaresWidth,
    height: Float = BouncingSquaresHeight,
) {
    var width: Float = width
        private set
    var height: Float = height
        private set
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val size = FloatArray(count)
    val colors = Array(count) { Color.Black }

    init {
        val random = BouncingSquaresRandom(BouncingSquaresSeed)
        for (index in 0 until count) {
            val side = 8f + random.nextFloat() * 64f
            size[index] = side
            x[index] = random.nextFloat() * max(0f, width - side)
            y[index] = random.nextFloat() * max(0f, height - side)
            vx[index] = (random.nextFloat() * 2f - 1f) * 360f
            vy[index] = (random.nextFloat() * 2f - 1f) * 360f
            val rgb = random.next()
            colors[index] = Color.fromArgb((0xFF000000.toInt()) or (rgb and 0xFFFFFF))
        }
    }

    /** Updates the logical bounds after a surface resize and clamps existing positions. */
    fun resize(width: Float, height: Float) {
        this.width = width
        this.height = height
        for (index in 0 until count) {
            x[index] = x[index].coerceIn(0f, max(0f, width - size[index]))
            y[index] = y[index].coerceIn(0f, max(0f, height - size[index]))
        }
    }

    fun update(delta: Float) {
        val step = min(max(delta, 0f), 0.05f)
        for (index in 0 until count) {
            val maxX = max(0f, width - size[index])
            var nextX = x[index] + vx[index] * step
            if (nextX < 0f) {
                nextX = 0f
                vx[index] = -vx[index]
            } else if (nextX > maxX) {
                nextX = maxX
                vx[index] = -vx[index]
            }
            x[index] = nextX

            val maxY = max(0f, height - size[index])
            var nextY = y[index] + vy[index] * step
            if (nextY < 0f) {
                nextY = 0f
                vy[index] = -vy[index]
            } else if (nextY > maxY) {
                nextY = maxY
                vy[index] = -vy[index]
            }
            y[index] = nextY
        }
    }
}

/**
 * Draws all moving squares in one canvas and reports the draw-list build time
 * through [onPaint]. The loop has no per-square UI nodes, so it isolates the
 * display-list and renderer workload shared by desktop and web hosts.
 */
@Composable
internal fun BouncingSquaresCanvas(
    squares: BouncingSquaresSimulation,
    modifier: Modifier = Modifier,
    onPaint: ((Long) -> Unit)? = null,
) {
    Canvas(modifier.fillMaxSize().background(Color.fromArgb(BouncingSquaresBackground))) {
        val start = benchmarkNanoTime()
        val densityScale = density.density
        for (index in 0 until squares.count) {
            val left = squares.x[index] * densityScale
            val top = squares.y[index] * densityScale
            drawRect(
                Rect(
                    left,
                    top,
                    left + squares.size[index] * densityScale,
                    top + squares.size[index] * densityScale,
                ),
                squares.colors[index],
            )
        }
        onPaint?.invoke(benchmarkNanoTime() - start)
    }
}
