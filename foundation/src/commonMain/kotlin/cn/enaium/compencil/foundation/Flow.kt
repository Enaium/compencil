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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Placeable
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.currentUiScope

/**
 * Lays out children left-to-right, wrapping to a new row when the next child
 * would exceed the available width.
 *
 * Row gaps use [horizontalArrangement]'s spacing and alignment; row separation
 * uses [verticalArrangement]'s spacing. Intrinsic measurement is not supported
 * by the flow algorithms.
 */
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    content: @Composable () -> Unit,
) {
    require(maxItemsInEachRow > 0) { "maxItemsInEachRow must be positive" }
    val policy = flowRowPolicy(horizontalArrangement, verticalArrangement, maxItemsInEachRow)
    val node = currentUiScope.obtainLayout("FlowRow", policy)
    node.modifier = modifier
    node.composeChildren(content)
}

/** Lays out children top-to-bottom, wrapping into a new column. */
@Composable
fun FlowColumn(
    modifier: Modifier = Modifier,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    maxItemsInEachColumn: Int = Int.MAX_VALUE,
    content: @Composable () -> Unit,
) {
    require(maxItemsInEachColumn > 0) { "maxItemsInEachColumn must be positive" }
    val policy = flowColumnPolicy(horizontalArrangement, verticalArrangement, maxItemsInEachColumn)
    val node = currentUiScope.obtainLayout("FlowColumn", policy)
    node.modifier = modifier
    node.composeChildren(content)
}

private fun flowRowPolicy(
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItemsInEachRow: Int,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val maxWidth = constraints.maxWidth
    val placeables = measureAll(measurables, Constraints(0, maxWidth, 0, constraints.maxHeight))
    val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
    val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
    val rows = ArrayList<FlowLine>(4)
    var line = FlowLine()
    placeables.forEachIndexed { index, placeable ->
        val wouldExceed = line.items.isNotEmpty() &&
            maxWidth != Constraints.Infinity &&
            line.width + horizontalGap + placeable.width > maxWidth
        if (wouldExceed || line.items.size >= maxItemsInEachRow) {
            rows.add(line)
            line = FlowLine()
        }
        if (line.items.isNotEmpty()) line.width += horizontalGap
        line.items.add(index)
        line.width += placeable.width
        line.height = maxOf(line.height, placeable.height)
    }
    if (line.items.isNotEmpty()) rows.add(line)
    val contentWidth = rows.maxOfOrNull { it.width } ?: 0
    val contentHeight = rows.sumOf { it.height } + verticalGap * (rows.size - 1).coerceAtLeast(0)
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(contentHeight)
    scope.layout(width, height) { originX, originY ->
        var rowTop = 0
        for (row in rows) {
            if (row.items.isNotEmpty()) {
                val sizes = IntArray(row.items.size) { placeables[row.items[it]].width }
                val positions = horizontalArrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
                row.items.forEachIndexed { indexInRow, itemIndex ->
                    placeables[itemIndex].place(originX + positions[indexInRow], originY + rowTop)
                }
            }
            rowTop += row.height + verticalGap
        }
    }
}

private fun flowColumnPolicy(
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItemsInEachColumn: Int,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val maxHeight = constraints.maxHeight
    val placeables = measureAll(measurables, Constraints(0, constraints.maxWidth, 0, maxHeight))
    val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
    val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
    val columns = ArrayList<FlowLine>(4)
    var column = FlowLine()
    placeables.forEachIndexed { index, placeable ->
        val wouldExceed = column.items.isNotEmpty() &&
            maxHeight != Constraints.Infinity &&
            column.height + verticalGap + placeable.height > maxHeight
        if (wouldExceed || column.items.size >= maxItemsInEachColumn) {
            columns.add(column)
            column = FlowLine()
        }
        if (column.items.isNotEmpty()) column.height += verticalGap
        column.items.add(index)
        column.height += placeable.height
        column.width = maxOf(column.width, placeable.width)
    }
    if (column.items.isNotEmpty()) columns.add(column)
    val contentWidth = columns.sumOf { it.width } + horizontalGap * (columns.size - 1).coerceAtLeast(0)
    val contentHeight = columns.maxOfOrNull { it.height } ?: 0
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(contentHeight)
    scope.layout(width, height) { originX, originY ->
        var columnLeft = 0
        for (flowColumn in columns) {
            if (flowColumn.items.isNotEmpty()) {
                val sizes = IntArray(flowColumn.items.size) { placeables[flowColumn.items[it]].height }
                val positions = verticalArrangement.arrange(height, sizes, scope.layoutDirection, scope.density)
                flowColumn.items.forEachIndexed { indexInColumn, itemIndex ->
                    placeables[itemIndex].place(originX + columnLeft, originY + positions[indexInColumn])
                }
            }
            columnLeft += flowColumn.width + horizontalGap
        }
    }
}

private fun measureAll(measurables: List<Measurable>, constraints: Constraints): List<Placeable> =
    measurables.map { it.measure(constraints) }

private class FlowLine {
    val items = ArrayList<Int>()
    var width = 0
    var height = 0
}
