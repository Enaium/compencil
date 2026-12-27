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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.size

private class Grid(val columns: Int, val rows: Int, val tileWidth: Int, val tileHeight: Int) {
    val width = columns * tileWidth
    val height = rows * tileHeight
    val constraints = Constraints.fixed(width, height)
    val colors = listOf(Color.fromArgb(0xFFE04030.toInt()), Color.fromArgb(0xFF2060C0.toInt()))

    fun columnWidth(column: Int, phase: Int) = if ((phase + column) % 2 == 0) tileWidth - 1 else tileWidth + 1

    fun compose(scene: UiComposition, phase: Int) {
        scene.setContent {
            Column(Modifier.size(width.dp, height.dp)) {
                repeat(rows) { row ->
                    Row(Modifier.size(width.dp, tileHeight.dp)) {
                        repeat(columns) { column ->
                            val color = colors[(row + column) % 2]
                            Box(Modifier.size(columnWidth(column, phase).dp, tileHeight.dp).background(color)) {}
                        }
                    }
                }
            }
        }
    }

    fun verify(scene: UiComposition, phase: Int) {
        val tiles = scene.render(width, height).commands.filterIsInstance<DrawCommand.DrawRect>()
        check(tiles.size == rows * columns) { "Expected ${rows * columns} rectangles, found ${tiles.size}" }
        repeat(rows) { row ->
            var x = 0
            repeat(columns) { column ->
                val tile = tiles[row * columns + column]
                val w = columnWidth(column, phase)
                val y = row * tileHeight
                check(tile.rect == Rect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + tileHeight).toFloat()))
                check(tile.brush == Brush.Solid(colors[(row + column) % 2]))
                x += w
            }
        }
    }
}

internal fun runLayoutBenchmark(args: Array<String>) {
    require(args.size == 6) { "Expected columns rows tile_width tile_height warmup samples" }
    val grid = Grid(args[0].toInt(), args[1].toInt(), args[2].toInt(), args[3].toInt())
    val warmup = args[4].toInt()
    val samples = args[5].toInt()
    require(grid.columns > 0 && grid.columns % 2 == 0 && grid.rows > 0 && grid.tileWidth > 1 && grid.tileHeight > 0)
    require(warmup >= 0 && samples > 0)
    repeat(warmup + samples) { iteration ->
        val phase = iteration % 2
        UiComposition().use { scene ->
            grid.compose(scene, phase)
            val start = benchmarkNanoTime()
            scene.root.measureNode(grid.constraints).place(0, 0)
            val duration = benchmarkNanoTime() - start
            grid.verify(scene, phase)
            if (iteration >= warmup) println("sample_ns $duration")
        }
    }
}
