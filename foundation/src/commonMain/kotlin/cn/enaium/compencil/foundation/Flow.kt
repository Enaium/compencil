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

import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Placeable
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.SubcomposeLayout
import cn.enaium.compencil.ui.SubcomposeMeasureScope

/** Receiver exposed to an overflow indicator in [FlowRow]. */
interface FlowRowOverflowScope {

    /** Whether the content exceeded the configured [FlowRow] limits. */
    val hasOverflow: Boolean

    /** Number of content items shown before the indicator. */
    val shownItemCount: Int
}

private class FlowRowOverflowScopeImpl(
    override val hasOverflow: Boolean,
    override val shownItemCount: Int,
) : FlowRowOverflowScope

/** Overflow policy for [FlowRow]. */
sealed interface FlowRowOverflow {

    /** Clips items beyond the configured maximum number of lines. */
    data object Clip : FlowRowOverflow

    /** Lays out and displays every item even beyond the configured lines. */
    data object Visible : FlowRowOverflow

    /** Appends a composable indicator when items overflow. */
    class ExpandIndicator(
        val indicator: @Composable FlowRowOverflowScope.() -> Unit,
    ) : FlowRowOverflow

    /** Appends an expand or collapse indicator when items overflow. */
    class ExpandOrCollapseIndicator(
        val expandIndicator: @Composable FlowRowOverflowScope.() -> Unit,
        val collapseIndicator: @Composable FlowRowOverflowScope.() -> Unit = expandIndicator,
        val minRowsToShowCollapse: Int = 1,
        val minHeightToShowCollapse: Dp = 0.dp,
    ) : FlowRowOverflow

    /** Appends custom overflow content when items overflow. */
    class Custom(
        val content: @Composable FlowRowOverflowScope.() -> Unit,
    ) : FlowRowOverflow

    companion object {
        fun expandIndicator(indicator: @Composable FlowRowOverflowScope.() -> Unit): FlowRowOverflow =
            ExpandIndicator(indicator)

        @Composable
        fun expandOrCollapseIndicator(
            expandIndicator: @Composable FlowRowOverflowScope.() -> Unit,
            collapseIndicator: @Composable FlowRowOverflowScope.() -> Unit = expandIndicator,
            minRowsToShowCollapse: Int = 1,
            minHeightToShowCollapse: Dp = 0.dp,
        ): FlowRowOverflow = ExpandOrCollapseIndicator(
            expandIndicator = expandIndicator,
            collapseIndicator = collapseIndicator,
            minRowsToShowCollapse = minRowsToShowCollapse,
            minHeightToShowCollapse = minHeightToShowCollapse,
        )

        fun custom(content: @Composable FlowRowOverflowScope.() -> Unit): FlowRowOverflow = Custom(content)
    }
}

private fun FlowRowOverflow.indicator(): (@Composable FlowRowOverflowScope.() -> Unit)? = when (this) {
    is FlowRowOverflow.ExpandIndicator -> indicator
    is FlowRowOverflow.ExpandOrCollapseIndicator -> expandIndicator
    is FlowRowOverflow.Custom -> content
    FlowRowOverflow.Clip, FlowRowOverflow.Visible -> null
}

/**
 * Lays out children left-to-right, wrapping to a new row when the next child
 * would exceed the available width.
 *
 * Row gaps use [horizontalArrangement]'s spacing and alignment; row separation
 * uses [verticalArrangement]'s spacing. Intrinsic measurements use the
 * unconstrained single-line main axis and wrap the cross axis at the queried
 * dimension.
 */
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    itemVerticalAlignment: Alignment = Alignment.TopCenter,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    maxLines: Int = Int.MAX_VALUE,
    overflow: FlowRowOverflow = FlowRowOverflow.Clip,
    content: @Composable () -> Unit,
) {
    require(maxItemsInEachRow > 0) { "maxItemsInEachRow must be positive" }
    require(maxLines > 0) { "maxLines must be positive" }
    val indicator = overflow.indicator()
    if (indicator != null) {
        val policy = flowRowOverflowPolicy(
            horizontalArrangement,
            verticalArrangement,
            itemVerticalAlignment,
            maxItemsInEachRow,
            maxLines,
            indicator,
            content,
        )
        SubcomposeLayout(modifier, policy)
        return
    }
    val policy = flowRowPolicy(
        horizontalArrangement,
        verticalArrangement,
        itemVerticalAlignment,
        maxItemsInEachRow,
        maxLines,
        visibleOverflow = overflow is FlowRowOverflow.Visible,
    )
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
    itemHorizontalAlignment: Alignment = Alignment.CenterStart,
    maxItemsInEachColumn: Int = Int.MAX_VALUE,
    content: @Composable () -> Unit,
) {
    require(maxItemsInEachColumn > 0) { "maxItemsInEachColumn must be positive" }
    val policy = flowColumnPolicy(horizontalArrangement, verticalArrangement, itemHorizontalAlignment, maxItemsInEachColumn)
    val node = currentUiScope.obtainLayout("FlowColumn", policy)
    node.modifier = modifier
    node.composeChildren(content)
}

private fun flowRowPolicy(
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    itemVerticalAlignment: Alignment,
    maxItemsInEachRow: Int,
    maxLines: Int = Int.MAX_VALUE,
    visibleOverflow: Boolean = false,
): MeasurePolicy {
    val delegate = MeasurePolicy { scope, measurables, constraints ->
        val maxWidth = constraints.maxWidth
        val count = measurables.size
        val placeables = arrayOfNulls<Placeable>(count)
        for (index in 0 until count) {
            placeables[index] = measurables[index].measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
        }
        val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
        val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
        val lineStarts = IntArray(count)
        val lineEnds = IntArray(count)
        val lineWidths = IntArray(count)
        val lineHeights = IntArray(count)
        var lineCount = 0
        var start = 0
        var lineWidth = 0
        var lineHeight = 0
        var lineItems = 0
        for (index in 0 until count) {
            val placeable = placeables[index]!!
            val wouldExceed = lineItems != 0 &&
                maxWidth != Constraints.Infinity &&
                lineWidth + horizontalGap + placeable.width > maxWidth
            if (wouldExceed || lineItems >= maxItemsInEachRow) {
                lineStarts[lineCount] = start
                lineEnds[lineCount] = index
                lineWidths[lineCount] = lineWidth
                lineHeights[lineCount] = lineHeight
                lineCount++
                start = index
                lineWidth = placeable.width
                lineHeight = placeable.height
                lineItems = 1
            } else {
                if (lineItems != 0) lineWidth += horizontalGap
                lineWidth += placeable.width
                if (placeable.height > lineHeight) lineHeight = placeable.height
                lineItems++
            }
        }
        if (lineItems != 0) {
            lineStarts[lineCount] = start
            lineEnds[lineCount] = count
            lineWidths[lineCount] = lineWidth
            lineHeights[lineCount] = lineHeight
            lineCount++
        }
        val shownRows = if (visibleOverflow) lineCount else minOf(lineCount, maxLines)
        var contentWidth = 0
        var contentHeight = 0
        for (row in 0 until shownRows) {
            if (lineWidths[row] > contentWidth) contentWidth = lineWidths[row]
            if (row > 0) contentHeight += verticalGap
            contentHeight += lineHeights[row]
        }
        val width = constraints.constrainWidth(contentWidth)
        val height = constraints.constrainHeight(contentHeight)
        val fastHorizontal = horizontalArrangement === HorizontalArrangement.Start ||
            horizontalArrangement.spacing.value > 0f
        val rtl = scope.layoutDirection.isRtl
        scope.layout(width, height) { originX, originY ->
            var rowTop = 0
            for (row in 0 until shownRows) {
                val rowStart = lineStarts[row]
                val rowEnd = lineEnds[row]
                val rowHeight = lineHeights[row]
                if (fastHorizontal) {
                    var cursor = 0
                    for (itemIndex in rowStart until rowEnd) {
                        val placeable = placeables[itemIndex]!!
                        val x = if (rtl) width - cursor - placeable.width else cursor
                        placeable.place(
                            originX + x,
                            originY + rowTop + verticalOffset(itemVerticalAlignment, placeable.height, rowHeight),
                        )
                        cursor += placeable.width + horizontalGap
                    }
                } else {
                    val sizes = IntArray(rowEnd - rowStart) { placeables[rowStart + it]!!.width }
                    val positions = horizontalArrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
                    for (indexInRow in 0 until rowEnd - rowStart) {
                        val placeable = placeables[rowStart + indexInRow]!!
                        placeable.place(
                            originX + positions[indexInRow],
                            originY + rowTop + verticalOffset(itemVerticalAlignment, placeable.height, rowHeight),
                        )
                    }
                }
                rowTop += rowHeight + verticalGap
            }
        }
    }
    return object : MeasurePolicy {
        override fun measure(
            scope: MeasureScope,
            measurables: List<Measurable>,
            constraints: Constraints,
        ): MeasureResult = delegate.measure(scope, measurables, constraints)

        override fun minIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int =
            measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0

        override fun maxIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int {
            if (measurables.isEmpty()) return 0
            val gap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
            val limit = maxItemsInEachRow.coerceAtLeast(1)
            return maxFlowChunkSum(measurables.size, limit, gap) { measurables[it].maxIntrinsicWidth(height) }
        }

        override fun minIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int =
            flowRowIntrinsicHeight(scope, measurables, width, horizontalArrangement, verticalArrangement,
                maxItemsInEachRow, maxIntrinsic = false)

        override fun maxIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int =
            flowRowIntrinsicHeight(scope, measurables, width, horizontalArrangement, verticalArrangement,
                maxItemsInEachRow, maxIntrinsic = true)
    }
}

private fun flowRowOverflowPolicy(
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    itemVerticalAlignment: Alignment,
    maxItemsInEachRow: Int,
    maxLines: Int,
    indicator: @Composable FlowRowOverflowScope.() -> Unit,
    content: @Composable () -> Unit,
): SubcomposeMeasureScope.(Constraints) -> MeasureResult = { constraints ->
    val contentMeasurables = subcompose("content") { content() }
    flowRowOverflowMeasure(
        this,
        contentMeasurables,
        horizontalArrangement,
        verticalArrangement,
        itemVerticalAlignment,
        maxItemsInEachRow,
        maxLines,
        indicator,
        constraints,
    )
}

private fun flowRowOverflowMeasure(
    scope: SubcomposeMeasureScope,
    contentMeasurables: List<Measurable>,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    itemVerticalAlignment: Alignment,
    maxItemsInEachRow: Int,
    maxLines: Int,
    indicator: @Composable FlowRowOverflowScope.() -> Unit,
    constraints: Constraints,
): MeasureResult {
    val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
    val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
    val maxWidth = constraints.maxWidth
    val contentPlaceables = contentMeasurables.map {
        it.measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
    }
    val rows = ArrayList<FlowLine>(4)
    var line = FlowLine()
    contentPlaceables.forEachIndexed { index, placeable ->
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
    val hasOverflow = rows.size > maxLines
    if (!hasOverflow) {
        return placeFlowRows(
            scope,
            rows,
            contentPlaceables,
            horizontalArrangement,
            verticalArrangement,
            itemVerticalAlignment,
            horizontalGap,
            verticalGap,
            constraints,
        )
    }
    val shownRows = rows.take(maxLines).map { source ->
        FlowLine().also {
            it.items.addAll(source.items)
            it.width = source.width
            it.height = source.height
        }
    }.toMutableList()
    val shownCount = shownRows.sumOf { it.items.size }
    val indicatorMeasurables = scope.subcompose("indicator") {
        FlowRowOverflowScopeImpl(true, shownCount).indicator()
    }
    val indicatorPlaceable = indicatorMeasurables.firstOrNull()
        ?.measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
    if (indicatorPlaceable != null) {
        while (shownRows.isNotEmpty()) {
            val last = shownRows.last()
            if (last.items.isEmpty()) {
                shownRows.removeAt(shownRows.lastIndex)
                continue
            }
            val fits = maxWidth == Constraints.Infinity ||
                last.width + horizontalGap + indicatorPlaceable.width <= maxWidth
            if (fits) break
            last.items.removeAt(last.items.lastIndex)
            last.width = last.items.sumOf { index ->
                contentPlaceables[index].width
            } + horizontalGap * (last.items.size - 1).coerceAtLeast(0)
            last.height = last.items.maxOfOrNull { contentPlaceables[it].height } ?: 0
            if (last.items.isEmpty()) shownRows.removeAt(shownRows.lastIndex)
        }
    }
    if (shownRows.isEmpty()) {
        val width = constraints.constrainWidth(indicatorPlaceable?.width ?: 0)
        val height = constraints.constrainHeight(indicatorPlaceable?.height ?: 0)
        return scope.layout(width, height) { originX, originY ->
            indicatorPlaceable?.place(originX, originY)
        }
    }
    val last = shownRows.last()
    val lastWidth = last.width + (indicatorPlaceable?.let { horizontalGap + it.width } ?: 0)
    val lastHeight = maxOf(last.height, indicatorPlaceable?.height ?: 0)
    val contentWidth = shownRows.dropLast(1).maxOfOrNull { it.width } ?: 0
    val totalWidth = maxOf(contentWidth, lastWidth)
    val totalHeight = shownRows.dropLast(1).sumOf { it.height } +
        verticalGap * (shownRows.size - 1).coerceAtLeast(0) + lastHeight
    val width = constraints.constrainWidth(totalWidth)
    val height = constraints.constrainHeight(totalHeight)
    return scope.layout(width, height) { originX, originY ->
        var rowTop = 0
        shownRows.forEachIndexed { rowIndex, row ->
            val sizes = IntArray(row.items.size) { contentPlaceables[row.items[it]].width }
            val positions = horizontalArrangement.arrange(
                if (rowIndex == shownRows.lastIndex) lastWidth else row.width,
                sizes,
                scope.layoutDirection,
                scope.density,
            )
            row.items.forEachIndexed { itemIndex, contentIndex ->
                val placeable = contentPlaceables[contentIndex]
                placeable.place(
                    originX + positions[itemIndex],
                    originY + rowTop + verticalOffset(itemVerticalAlignment, placeable.height, row.height),
                )
            }
            if (rowIndex == shownRows.lastIndex) {
                indicatorPlaceable?.place(
                    originX + row.width + horizontalGap,
                    originY + rowTop + (lastHeight - indicatorPlaceable.height) / 2,
                )
            }
            rowTop += row.height + verticalGap
        }
    }
}

private fun placeFlowRows(
    scope: SubcomposeMeasureScope,
    rows: List<FlowLine>,
    placeables: List<Placeable>,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    itemVerticalAlignment: Alignment,
    horizontalGap: Int,
    verticalGap: Int,
    constraints: Constraints,
): MeasureResult {
    val contentWidth = rows.maxOfOrNull { it.width } ?: 0
    val contentHeight = rows.sumOf { it.height } + verticalGap * (rows.size - 1).coerceAtLeast(0)
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(contentHeight)
    return scope.layout(width, height) { originX, originY ->
        var rowTop = 0
        for (row in rows) {
            if (row.items.isNotEmpty()) {
                val sizes = IntArray(row.items.size) { placeables[row.items[it]].width }
                val positions = horizontalArrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
                row.items.forEachIndexed { itemIndex, contentIndex ->
                    val placeable = placeables[contentIndex]
                    placeable.place(
                        originX + positions[itemIndex],
                        originY + rowTop + verticalOffset(itemVerticalAlignment, placeable.height, row.height),
                    )
                }
            }
            rowTop += row.height + verticalGap
        }
    }
}

private inline fun maxFlowChunkSum(count: Int, maxItems: Int, gap: Int, size: (Int) -> Int): Int {
    var result = 0
    var start = 0
    while (start < count) {
        val remaining = count - start
        val end = if (maxItems >= remaining) count else start + maxItems
        var sum = 0
        for (index in start until end) {
            if (index > start) sum += gap
            sum += size(index)
        }
        if (sum > result) result = sum
        start = end
    }
    return result
}

private fun flowRowIntrinsicHeight(
    scope: MeasureScope,
    measurables: List<Measurable>,
    width: Int,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItems: Int,
    maxIntrinsic: Boolean,
): Int {
    if (measurables.isEmpty()) return 0
    val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
    val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
    var totalHeight = 0
    var rowCount = 0
    var lineWidth = 0
    var lineHeight = 0
    var lineCount = 0
    fun finishRow() {
        if (lineCount == 0) return
        if (rowCount > 0) totalHeight += verticalGap
        totalHeight += lineHeight
        rowCount++
        lineWidth = 0
        lineHeight = 0
        lineCount = 0
    }
    for (measurable in measurables) {
        val childWidth = measurable.maxIntrinsicWidth(Constraints.Infinity)
        val childHeight = if (maxIntrinsic) {
            measurable.maxIntrinsicHeight(width)
        } else {
            measurable.minIntrinsicHeight(width)
        }
        val wouldExceed = lineCount > 0 && width != Constraints.Infinity &&
            lineWidth + horizontalGap + childWidth > width
        if (wouldExceed || lineCount >= maxItems) finishRow()
        if (lineCount > 0) lineWidth += horizontalGap
        lineWidth += childWidth
        lineHeight = maxOf(lineHeight, childHeight)
        lineCount++
    }
    finishRow()
    return totalHeight
}

private fun flowColumnPolicy(
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    itemHorizontalAlignment: Alignment,
    maxItemsInEachColumn: Int,
): MeasurePolicy {
    val delegate = MeasurePolicy { scope, measurables, constraints ->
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
                        val placeable = placeables[itemIndex]
                        placeable.place(
                            originX + columnLeft + horizontalOffset(
                                itemHorizontalAlignment,
                                placeable.width,
                                flowColumn.width,
                                scope.layoutDirection,
                            ),
                            originY + positions[indexInColumn],
                        )
                    }
                }
                columnLeft += flowColumn.width + horizontalGap
            }
        }
    }
    return object : MeasurePolicy {
        override fun measure(
            scope: MeasureScope,
            measurables: List<Measurable>,
            constraints: Constraints,
        ): MeasureResult = delegate.measure(scope, measurables, constraints)

        override fun minIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int =
            measurables.maxOfOrNull { it.minIntrinsicHeight(width) } ?: 0

        override fun maxIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int {
            if (measurables.isEmpty()) return 0
            val gap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
            val limit = maxItemsInEachColumn.coerceAtLeast(1)
            return maxFlowChunkSum(measurables.size, limit, gap) { measurables[it].maxIntrinsicHeight(width) }
        }

        override fun minIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int =
            flowColumnIntrinsicWidth(scope, measurables, height, horizontalArrangement, verticalArrangement,
                maxItemsInEachColumn, maxIntrinsic = false)

        override fun maxIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int =
            flowColumnIntrinsicWidth(scope, measurables, height, horizontalArrangement, verticalArrangement,
                maxItemsInEachColumn, maxIntrinsic = true)
    }
}

private fun flowColumnIntrinsicWidth(
    scope: MeasureScope,
    measurables: List<Measurable>,
    height: Int,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItems: Int,
    maxIntrinsic: Boolean,
): Int {
    if (measurables.isEmpty()) return 0
    val horizontalGap = with(scope.density) { horizontalArrangement.spacing.toPx() }.roundToIntCompat()
    val verticalGap = with(scope.density) { verticalArrangement.spacing.toPx() }.roundToIntCompat()
    var totalWidth = 0
    var columnCount = 0
    var lineHeight = 0
    var lineWidth = 0
    var lineCount = 0
    fun finishColumn() {
        if (lineCount == 0) return
        if (columnCount > 0) totalWidth += horizontalGap
        totalWidth += lineWidth
        columnCount++
        lineHeight = 0
        lineWidth = 0
        lineCount = 0
    }
    for (measurable in measurables) {
        val childWidth = if (maxIntrinsic) {
            measurable.maxIntrinsicWidth(height)
        } else {
            measurable.minIntrinsicWidth(height)
        }
        val childHeight = measurable.maxIntrinsicHeight(Constraints.Infinity)
        val wouldExceed = lineCount > 0 && height != Constraints.Infinity &&
            lineHeight + verticalGap + childHeight > height
        if (wouldExceed || lineCount >= maxItems) finishColumn()
        if (lineCount > 0) lineHeight += verticalGap
        lineHeight += childHeight
        lineWidth = maxOf(lineWidth, childWidth)
        lineCount++
    }
    finishColumn()
    return totalWidth
}

private fun measureAll(measurables: List<Measurable>, constraints: Constraints): List<Placeable> =
    measurables.map { it.measure(constraints) }

private fun verticalOffset(alignment: Alignment, childHeight: Int, lineHeight: Int): Int {
    val free = (lineHeight - childHeight).coerceAtLeast(0)
    return ((free * (alignment.verticalBias + 1f)) * 0.5f).roundToIntCompat()
}

private fun horizontalOffset(
    alignment: Alignment,
    childWidth: Int,
    lineWidth: Int,
    layoutDirection: LayoutDirection,
): Int {
    val free = (lineWidth - childWidth).coerceAtLeast(0)
    val bias = if (layoutDirection == LayoutDirection.Rtl) -alignment.horizontalBias else alignment.horizontalBias
    return ((free * (bias + 1f)) * 0.5f).roundToIntCompat()
}

private class FlowLine {
    val items = ArrayList<Int>()
    var width = 0
    var height = 0
}

/** Receiver scope for [ContextualFlowRow] items. */
interface ContextualFlowRowScope {

    /** Index of the item currently being composed. */
    val index: Int

    /** Maximum number of item slots per row. */
    val maxItemsInEachRow: Int

    /** Makes this item occupy [span] slots of the row. */
    fun Modifier.span(span: Int): Modifier
}

/** Receiver scope for [ContextualFlowColumn] items. */
interface ContextualFlowColumnScope {

    /** Index of the item currently being composed. */
    val index: Int

    /** Maximum number of item slots per column. */
    val maxItemsInEachColumn: Int

    /** Makes this item occupy [span] slots of the column. */
    fun Modifier.span(span: Int): Modifier
}

private class ContextualFlowRowScopeImpl(
    override val index: Int,
    override val maxItemsInEachRow: Int,
    private val spans: IntArray,
) : ContextualFlowRowScope {
    override fun Modifier.span(span: Int): Modifier {
        spans[index] = span.coerceAtLeast(1)
        return this
    }
}

private class ContextualFlowColumnScopeImpl(
    override val index: Int,
    override val maxItemsInEachColumn: Int,
    private val spans: IntArray,
) : ContextualFlowColumnScope {
    override fun Modifier.span(span: Int): Modifier {
        spans[index] = span.coerceAtLeast(1)
        return this
    }
}

/**
 * Flow row variant with indexed content and per-item slot spans. Items are
 * composed by index and may declare `Modifier.span(count)` inside the content
 * lambda to occupy multiple slots of a row.
 */
@NonRestartableComposable
@Composable
fun ContextualFlowRow(
    itemsCount: Int,
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    maxLines: Int = Int.MAX_VALUE,
    content: @Composable ContextualFlowRowScope.(index: Int) -> Unit,
) {
    require(maxItemsInEachRow > 0) { "maxItemsInEachRow must be positive" }
    require(maxLines > 0) { "maxLines must be positive" }
    val spans = remember(itemsCount) { IntArray(itemsCount) { 1 } }
    val policy = contextualFlowRowPolicy(spans, horizontalArrangement, verticalArrangement, maxItemsInEachRow, maxLines)
    Layout(modifier, policy) {
        for (index in 0 until itemsCount) {
            val scope = ContextualFlowRowScopeImpl(index, maxItemsInEachRow, spans)
            Box {
                scope.content(index)
            }
        }
    }
}

/**
 * Flow column variant with indexed content and per-item slot spans. Items are
 * composed by index and may declare `Modifier.span(count)` inside the content
 * lambda to occupy multiple slots of a column.
 */
@NonRestartableComposable
@Composable
fun ContextualFlowColumn(
    itemsCount: Int,
    modifier: Modifier = Modifier,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    maxItemsInEachColumn: Int = Int.MAX_VALUE,
    maxLines: Int = Int.MAX_VALUE,
    content: @Composable ContextualFlowColumnScope.(index: Int) -> Unit,
) {
    require(maxItemsInEachColumn > 0) { "maxItemsInEachColumn must be positive" }
    require(maxLines > 0) { "maxLines must be positive" }
    val spans = remember(itemsCount) { IntArray(itemsCount) { 1 } }
    val policy = contextualFlowColumnPolicy(spans, horizontalArrangement, verticalArrangement,
        maxItemsInEachColumn, maxLines)
    Layout(modifier, policy) {
        for (index in 0 until itemsCount) {
            val scope = ContextualFlowColumnScopeImpl(index, maxItemsInEachColumn, spans)
            Box {
                scope.content(index)
            }
        }
    }
}

private fun contextualFlowRowPolicy(
    spans: IntArray,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItemsInEachRow: Int,
    maxLines: Int,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val count = measurables.size
    if (count == 0) {
        return@MeasurePolicy scope.layout(constraints.constrainWidth(0), constraints.constrainHeight(0))
    }
    val gap = with(scope.density) { horizontalArrangement.spacing.roundToPx() }
    val lineGap = with(scope.density) { verticalArrangement.spacing.roundToPx() }
    val slots = if (maxItemsInEachRow == Int.MAX_VALUE) maxOf(count, 1) else maxItemsInEachRow
    val bounded = constraints.hasBoundedWidth
    val cellWidth = if (bounded) {
        ((constraints.maxWidth - gap * (slots - 1)) / slots).coerceAtLeast(0)
    } else {
        0
    }
    val lines = ArrayList<MutableList<Pair<Int, Int>>>()
    var line = ArrayList<Pair<Int, Int>>()
    var usedSlots = 0
    for (index in 0 until count) {
        val span = spans.getOrElse(index) { 1 }.coerceIn(1, slots)
        if (line.isNotEmpty() && usedSlots + span > slots) {
            lines.add(line)
            line = ArrayList()
            usedSlots = 0
        }
        line.add(index to span)
        usedSlots += span
    }
    if (line.isNotEmpty()) lines.add(line)
    val placeables = arrayOfNulls<Placeable>(count)
    val lineHeights = IntArray(lines.size)
    val lineWidths = IntArray(lines.size)
    for (lineIndex in lines.indices) {
        val entries = lines[lineIndex]
        var lineWidth = gap * (entries.size - 1).coerceAtLeast(0)
        var lineHeight = 0
        for ((item, span) in entries) {
            val p = if (bounded) {
                val spanned = (cellWidth * span + gap * (span - 1)).coerceAtLeast(0)
                measurables[item].measure(Constraints(spanned, spanned, 0, constraints.maxHeight))
            } else {
                measurables[item].measure(Constraints(0, Constraints.Infinity, 0, constraints.maxHeight))
            }
            placeables[item] = p
            lineWidth += p.width
            lineHeight = maxOf(lineHeight, p.height)
        }
        lineWidths[lineIndex] = lineWidth
        lineHeights[lineIndex] = lineHeight
    }
    val shownLines = lines.size.coerceAtMost(maxLines)
    var contentWidth = 0
    var contentHeight = 0
    for (lineIndex in 0 until shownLines) {
        contentWidth = maxOf(contentWidth, lineWidths[lineIndex])
        if (lineIndex > 0) contentHeight += lineGap
        contentHeight += lineHeights[lineIndex]
    }
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(contentHeight)
    scope.layout(width, height) { originX, originY ->
        var y = 0
        for (lineIndex in 0 until shownLines) {
            val entries = lines[lineIndex]
            val sizes = IntArray(entries.size) { placeables[entries[it].first]!!.width }
            val positions = horizontalArrangement.arrange(lineWidths[lineIndex], sizes, scope.layoutDirection, scope.density)
            for (entryIndex in entries.indices) {
                val item = entries[entryIndex].first
                placeables[item]?.place(originX + positions[entryIndex], originY + y)
            }
            y += lineHeights[lineIndex] + lineGap
        }
        for (lineIndex in shownLines until lines.size) {
            for ((item, _) in lines[lineIndex]) {
                placeables[item]?.place(originX + width, originY)
            }
        }
    }
}

private fun contextualFlowColumnPolicy(
    spans: IntArray,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    maxItemsInEachColumn: Int,
    maxLines: Int,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val count = measurables.size
    if (count == 0) {
        return@MeasurePolicy scope.layout(constraints.constrainWidth(0), constraints.constrainHeight(0))
    }
    val gap = with(scope.density) { verticalArrangement.spacing.roundToPx() }
    val columnGap = with(scope.density) { horizontalArrangement.spacing.roundToPx() }
    val slots = if (maxItemsInEachColumn == Int.MAX_VALUE) maxOf(count, 1) else maxItemsInEachColumn
    val bounded = constraints.hasBoundedHeight
    val cellHeight = if (bounded) {
        ((constraints.maxHeight - gap * (slots - 1)) / slots).coerceAtLeast(0)
    } else {
        0
    }
    val columns = ArrayList<MutableList<Pair<Int, Int>>>()
    var column = ArrayList<Pair<Int, Int>>()
    var usedSlots = 0
    for (index in 0 until count) {
        val span = spans.getOrElse(index) { 1 }.coerceIn(1, slots)
        if (column.isNotEmpty() && usedSlots + span > slots) {
            columns.add(column)
            column = ArrayList()
            usedSlots = 0
        }
        column.add(index to span)
        usedSlots += span
    }
    if (column.isNotEmpty()) columns.add(column)
    val placeables = arrayOfNulls<Placeable>(count)
    val columnHeights = IntArray(columns.size)
    val columnWidths = IntArray(columns.size)
    for (columnIndex in columns.indices) {
        val entries = columns[columnIndex]
        var columnHeight = gap * (entries.size - 1).coerceAtLeast(0)
        var columnWidth = 0
        for ((item, span) in entries) {
            val p = if (bounded) {
                val spanned = (cellHeight * span + gap * (span - 1)).coerceAtLeast(0)
                measurables[item].measure(Constraints(0, constraints.maxWidth, spanned, spanned))
            } else {
                measurables[item].measure(Constraints(0, constraints.maxWidth, 0, Constraints.Infinity))
            }
            placeables[item] = p
            columnHeight += p.height
            columnWidth = maxOf(columnWidth, p.width)
        }
        columnHeights[columnIndex] = columnHeight
        columnWidths[columnIndex] = columnWidth
    }
    val shownColumns = columns.size.coerceAtMost(maxLines)
    var contentHeight = 0
    var contentWidth = 0
    for (columnIndex in 0 until shownColumns) {
        contentHeight = maxOf(contentHeight, columnHeights[columnIndex])
        if (columnIndex > 0) contentWidth += columnGap
        contentWidth += columnWidths[columnIndex]
    }
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(contentHeight)
    scope.layout(width, height) { originX, originY ->
        var x = 0
        for (columnIndex in 0 until shownColumns) {
            val entries = columns[columnIndex]
            val sizes = IntArray(entries.size) { placeables[entries[it].first]!!.height }
            val positions = verticalArrangement.arrange(columnHeights[columnIndex], sizes, scope.layoutDirection, scope.density)
            for (entryIndex in entries.indices) {
                val item = entries[entryIndex].first
                placeables[item]?.place(originX + x, originY + positions[entryIndex])
            }
            x += columnWidths[columnIndex] + columnGap
        }
        for (columnIndex in shownColumns until columns.size) {
            for ((item, _) in columns[columnIndex]) {
                placeables[item]?.place(originX, originY + height)
            }
        }
    }
}
