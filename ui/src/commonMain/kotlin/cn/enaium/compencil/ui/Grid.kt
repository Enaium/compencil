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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import kotlin.jvm.JvmInline
import kotlin.math.roundToInt

/** A fractional unit used by flexible [Grid] tracks. */
@JvmInline
value class Fr(val value: Float) : GridTrackSpec {
    init {
        require(value >= 0f && value.isFinite()) { "Fr must be non-negative and finite" }
    }
}

val Int.fr: Fr get() = Fr(toFloat())
val Float.fr: Fr get() = Fr(this)
val Double.fr: Fr get() = Fr(toFloat())

/** The direction in which auto-placed Grid items flow. */
enum class GridFlow { Row, Column }

/** A track specification accepted by [GridConfigurationScope.columns] and [GridConfigurationScope.rows]. */
interface GridTrackSpec

/** A row or column track size in a [Grid]. */
class GridTrackSize private constructor(
    internal val kind: Kind,
    internal val fixed: Dp = Dp.Zero,
    internal val weight: Fr = Fr(0f),
    internal val percent: Float = 0f,
    internal val minimum: Dp = Dp.Zero,
) : GridTrackSpec {

    internal enum class Kind { Fixed, Flex, MinMax, Percentage, Auto, MinContent, MaxContent }

    companion object {
        fun Fixed(size: Dp): GridTrackSize {
            require(size.isSpecified && size.value >= 0f) { "Fixed track size must be specified and non-negative" }
            return GridTrackSize(Kind.Fixed, fixed = size)
        }

        fun Flex(weight: Fr): GridTrackSize = GridTrackSize(Kind.Flex, weight = weight)

        fun MinMax(min: Dp, max: Fr): GridTrackSize {
            require(min.isSpecified && min.value >= 0f) { "MinMax minimum must be specified and non-negative" }
            return GridTrackSize(Kind.MinMax, weight = max, minimum = min)
        }

        fun Percentage(value: Float): GridTrackSize {
            require(value >= 0f) { "Percentage must be non-negative" }
            return GridTrackSize(Kind.Percentage, percent = value)
        }

        val Auto: GridTrackSize = GridTrackSize(Kind.Auto)
        val MinContent: GridTrackSize = GridTrackSize(Kind.MinContent)
        val MaxContent: GridTrackSize = GridTrackSize(Kind.MaxContent)
    }

    override fun toString(): String = when (kind) {
        Kind.Fixed -> "GridTrackSize.Fixed($fixed)"
        Kind.Flex -> "GridTrackSize.Flex(${weight.value})"
        Kind.MinMax -> "GridTrackSize.MinMax($minimum, ${weight.value})"
        Kind.Percentage -> "GridTrackSize.Percentage($percent)"
        Kind.Auto -> "GridTrackSize.Auto"
        Kind.MinContent -> "GridTrackSize.MinContent"
        Kind.MaxContent -> "GridTrackSize.MaxContent"
    }
}

const val GridIndexUnspecified: Int = 0
const val MaxGridIndex: Int = 1000

/** Configuration receiver for a [Grid]. The block runs during measurement. */
interface GridConfigurationScope : Density {
    val constraints: Constraints
    var flow: GridFlow

    fun column(size: Dp)
    fun column(percentage: Float)
    fun column(weight: Fr)
    fun column(size: GridTrackSize)
    fun columns(vararg sizes: GridTrackSpec) {
        sizes.forEach { size -> when (size) { is GridTrackSize -> column(size); is Fr -> column(size) } }
    }
    fun row(size: Dp)
    fun row(percentage: Float)
    fun row(weight: Fr)
    fun row(size: GridTrackSize)
    fun rows(vararg sizes: GridTrackSpec) {
        sizes.forEach { size -> when (size) { is GridTrackSize -> row(size); is Fr -> row(size) } }
    }

    fun gap(all: Dp)
    fun gap(row: Dp, column: Dp)
    fun rowGap(gap: Dp)
    fun columnGap(gap: Dp)
    fun area(areaId: Any, row: Int = GridIndexUnspecified, column: Int = GridIndexUnspecified, rowSpan: Int = 1, columnSpan: Int = 1)
    fun area(areaId: Any, rows: IntRange, columns: IntRange)
    fun minmax(min: Dp, max: Fr): GridTrackSize = GridTrackSize.MinMax(min, max)
}

/** Grid child configuration helpers. */
interface GridScope {
    fun Modifier.gridItem(
        row: Int = GridIndexUnspecified,
        column: Int = GridIndexUnspecified,
        rowSpan: Int = 1,
        columnSpan: Int = 1,
        alignment: Alignment = Alignment.TopStart,
    ): Modifier

    fun Modifier.gridItem(rows: IntRange, columns: IntRange, alignment: Alignment = Alignment.TopStart): Modifier =
        gridItem(rows.first, columns.first, rows.last - rows.first + 1, columns.last - columns.first + 1, alignment)

    fun Modifier.gridItem(areaId: Any, alignment: Alignment = Alignment.TopStart): Modifier

    companion object {
        const val MaxGridIndex: Int = 1000
        const val GridIndexUnspecified: Int = 0
    }
}

internal data class GridElement(
    val areaId: Any?,
    val row: Int,
    val column: Int,
    val rowSpan: Int,
    val columnSpan: Int,
    val alignment: Alignment,
) : ModifierElement

internal val Modifier.gridValue: GridElement?
    get() = elements().filterIsInstance<GridElement>().lastOrNull()

private object GridScopeImpl : GridScope {
    override fun Modifier.gridItem(
        row: Int,
        column: Int,
        rowSpan: Int,
        columnSpan: Int,
        alignment: Alignment,
    ): Modifier {
        require(rowSpan > 0 && columnSpan > 0) { "Grid spans must be positive" }
        require(row in -MaxGridIndex..MaxGridIndex && column in -MaxGridIndex..MaxGridIndex) {
            "Grid indices are outside the supported range"
        }
        return then(GridElement(null, row, column, rowSpan, columnSpan, alignment))
    }

    override fun Modifier.gridItem(areaId: Any, alignment: Alignment): Modifier =
        then(GridElement(areaId, GridIndexUnspecified, GridIndexUnspecified, 1, 1, alignment))
}

private class GridArea(val row: Int, val column: Int, val rowSpan: Int, val columnSpan: Int)

private class GridConfig(
    override val density: Float,
    override val fontScale: Float,
    override val constraints: Constraints,
) : GridConfigurationScope {
    val columns = ArrayList<GridTrackSize>()
    val rows = ArrayList<GridTrackSize>()
    val areas = HashMap<Any, GridArea>()
    var rowGap = Dp.Zero
    var columnGap = Dp.Zero
    override var flow = GridFlow.Row

    override fun column(size: Dp) { columns.add(GridTrackSize.Fixed(size)) }
    override fun column(percentage: Float) { columns.add(GridTrackSize.Percentage(percentage)) }
    override fun column(weight: Fr) { columns.add(GridTrackSize.Flex(weight)) }
    override fun column(size: GridTrackSize) { columns.add(size) }
    override fun row(size: Dp) { rows.add(GridTrackSize.Fixed(size)) }
    override fun row(percentage: Float) { rows.add(GridTrackSize.Percentage(percentage)) }
    override fun row(weight: Fr) { rows.add(GridTrackSize.Flex(weight)) }
    override fun row(size: GridTrackSize) { rows.add(size) }
    override fun gap(all: Dp) { rowGap = all; columnGap = all }
    override fun gap(row: Dp, column: Dp) { rowGap = row; columnGap = column }
    override fun rowGap(gap: Dp) { rowGap = gap }
    override fun columnGap(gap: Dp) { columnGap = gap }

    override fun area(areaId: Any, row: Int, column: Int, rowSpan: Int, columnSpan: Int) {
        require(rowSpan > 0 && columnSpan > 0) { "Grid area spans must be positive" }
        require(row != GridIndexUnspecified || column != GridIndexUnspecified) {
            "A grid area needs at least one fixed axis"
        }
        areas[areaId] = GridArea(row, column, rowSpan, columnSpan)
    }

    override fun area(areaId: Any, rows: IntRange, columns: IntRange) {
        area(areaId, rows.first, columns.first, rows.last - rows.first + 1, columns.last - columns.first + 1)
    }
}

/** A two-dimensional Grid layout with explicit and implicit tracks. */
@Composable
fun Grid(
    config: GridConfigurationScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable GridScope.() -> Unit,
) {
    val node = currentUiScope.obtainLayout("Grid", gridPolicy(config))
    node.modifier = modifier
    node.measurePolicy = gridPolicy(config)
    node.composeChildren { GridScopeImpl.content() }
}

private class GridPlacement(
    val index: Int,
    val area: GridArea?,
    val element: GridElement?,
) {
    var row = 0
    var column = 0
    var rowSpan = 1
    var columnSpan = 1
}

private fun gridPolicy(configBlock: GridConfigurationScope.() -> Unit): MeasurePolicy =
    MeasurePolicy { scope, measurables, constraints ->
        val config = GridConfig(scope.density.density, scope.density.fontScale, constraints)
        config.configBlock()
        val placements = placeItems(measurables, config)
        val columnCount = (placements.maxOfOrNull { it.column + it.columnSpan - 1 } ?: 0)
            .coerceAtLeast(config.columns.size).coerceAtLeast(1)
        val rowCount = (placements.maxOfOrNull { it.row + it.rowSpan - 1 } ?: 0)
            .coerceAtLeast(config.rows.size).coerceAtLeast(1)
        val columnGap = with(scope.density) { config.columnGap.roundToPx() }
        val rowGap = with(scope.density) { config.rowGap.roundToPx() }
        val natural = measurables.map { it.measure(Constraints(0, constraints.maxWidth, 0, constraints.maxHeight)) }
        val columns = sizeTracks(
            explicit = config.columns,
            count = columnCount,
            gap = columnGap,
            total = constraints.maxWidth,
            natural = IntArray(columnCount) { column ->
                placements.filter { it.column - 1 == column && it.columnSpan == 1 }
                    .maxOfOrNull { natural[it.index].width } ?: 0
            },
            density = scope.density,
        )
        val rows = sizeTracks(
            explicit = config.rows,
            count = rowCount,
            gap = rowGap,
            total = constraints.maxHeight,
            natural = IntArray(rowCount) { row ->
                placements.filter { it.row - 1 == row && it.rowSpan == 1 }
                    .maxOfOrNull { natural[it.index].height } ?: 0
            },
            density = scope.density,
        )
        val columnOffsets = offsets(columns, columnGap)
        val rowOffsets = offsets(rows, rowGap)
        val contentWidth = (columns.sum() + columnGap * (columnCount - 1).coerceAtLeast(0))
        val contentHeight = (rows.sum() + rowGap * (rowCount - 1).coerceAtLeast(0))
        val width = constraints.constrainWidth(maxOf(contentWidth, constraints.minWidth))
        val height = constraints.constrainHeight(maxOf(contentHeight, constraints.minHeight))

        scope.layout(width, height) { originX, originY ->
            for (placement in placements) {
                val startColumn = placement.column - 1
                val startRow = placement.row - 1
                val cellWidth = (startColumn until startColumn + placement.columnSpan).sumOf { columns[it] } +
                    columnGap * (placement.columnSpan - 1)
                val cellHeight = (startRow until startRow + placement.rowSpan).sumOf { rows[it] } +
                    rowGap * (placement.rowSpan - 1)
                val cellX = columnOffsets[startColumn]
                val cellY = rowOffsets[startRow]
                val child = measurables[placement.index].measure(Constraints(0, cellWidth, 0, cellHeight))
                val offset = (placement.element?.alignment ?: Alignment.TopStart)
                    .align(IntSize(child.width, child.height), IntSize(cellWidth, cellHeight), scope.layoutDirection)
                child.place(originX + cellX + offset.x, originY + cellY + offset.y)
            }
        }
    }

private fun placeItems(measurables: List<Measurable>, config: GridConfig): List<GridPlacement> {
    val items = measurables.mapIndexed { index, measurable ->
        GridPlacement(index, (measurable as? ChildMeasurable)?.node?.modifier?.gridValue?.areaId?.let { config.areas[it] },
            (measurable as? ChildMeasurable)?.node?.modifier?.gridValue)
    }
    val explicitColumns = config.columns.size
    val explicitRows = config.rows.size
    var columnCount = explicitColumns.coerceAtLeast(1)
    var rowCount = explicitRows.coerceAtLeast(1)
    val occupied = HashSet<Int>()
    fun key(row: Int, column: Int) = (row - 1) * (MaxGridIndex + 1) + (column - 1)
    fun isFree(row: Int, column: Int, rowSpan: Int, columnSpan: Int): Boolean {
        if (row < 1 || column < 1 || row + rowSpan - 1 > MaxGridIndex || column + columnSpan - 1 > MaxGridIndex) return false
        for (r in row until row + rowSpan) for (c in column until column + columnSpan) if (key(r, c) in occupied) return false
        return true
    }
    fun occupy(row: Int, column: Int, rowSpan: Int, columnSpan: Int) {
        for (r in row until row + rowSpan) for (c in column until column + columnSpan) occupied.add(key(r, c))
        rowCount = maxOf(rowCount, row + rowSpan - 1)
        columnCount = maxOf(columnCount, column + columnSpan - 1)
    }
    fun resolveIndex(index: Int, explicit: Int): Int = when {
        index == GridIndexUnspecified -> GridIndexUnspecified
        index > 0 -> index
        else -> (explicit + index + 1).coerceAtLeast(1)
    }

    // Explicitly placed items establish occupancy first.
    for (item in items) {
        val area = item.area
        val element = item.element
        if (area != null) {
            if (area.row == GridIndexUnspecified || area.column == GridIndexUnspecified) continue
            item.row = resolveIndex(area.row, explicitRows)
            item.column = resolveIndex(area.column, explicitColumns)
            item.rowSpan = area.rowSpan
            item.columnSpan = area.columnSpan
            occupy(item.row, item.column, item.rowSpan, item.columnSpan)
        } else if (element != null && element.row != GridIndexUnspecified && element.column != GridIndexUnspecified) {
            item.row = resolveIndex(element.row, explicitRows)
            item.column = resolveIndex(element.column, explicitColumns)
            item.rowSpan = element.rowSpan
            item.columnSpan = element.columnSpan
            occupy(item.row, item.column, item.rowSpan, item.columnSpan)
        }
    }

    // Areas with one fixed axis are constrained placement jobs.
    for (item in items) {
        if (item.row != 0 && item.column != 0) continue
        val area = item.area
        val element = item.element
        val fixedRow = area?.row?.takeUnless { it == GridIndexUnspecified } ?: element?.row?.takeUnless { it == GridIndexUnspecified }
        val fixedColumn = area?.column?.takeUnless { it == GridIndexUnspecified } ?: element?.column?.takeUnless { it == GridIndexUnspecified }
        val rowSpan = area?.rowSpan ?: element?.rowSpan ?: 1
        val columnSpan = area?.columnSpan ?: element?.columnSpan ?: 1
        if (fixedRow != null && fixedColumn != null) continue
        if (fixedRow != null) {
            val row = resolveIndex(fixedRow, explicitRows)
            var column = 1
            while (column <= columnCount + 1) {
                if (isFree(row, column, rowSpan, columnSpan)) break
                column++
            }
            item.row = row; item.column = column; item.rowSpan = rowSpan; item.columnSpan = columnSpan
            occupy(row, column, rowSpan, columnSpan)
        } else if (fixedColumn != null) {
            val column = resolveIndex(fixedColumn, explicitColumns)
            var row = 1
            while (row <= rowCount + 1) {
                if (isFree(row, column, rowSpan, columnSpan)) break
                row++
            }
            item.row = row; item.column = column; item.rowSpan = rowSpan; item.columnSpan = columnSpan
            occupy(row, column, rowSpan, columnSpan)
        }
    }

    // Remaining items flow in document order.
    for (item in items) {
        if (item.row != 0 && item.column != 0) continue
        val area = item.area
        val element = item.element
        val rowSpan = area?.rowSpan ?: element?.rowSpan ?: 1
        val columnSpan = area?.columnSpan ?: element?.columnSpan ?: 1
        var placed = false
        if (config.flow == GridFlow.Row) {
            val flowColumns = explicitColumns.coerceAtLeast(1)
            var row = 1
            while (!placed) {
                var column = 1
                while (column <= flowColumns) {
                    if (isFree(row, column, rowSpan, columnSpan)) {
                        item.row = row; item.column = column; item.rowSpan = rowSpan; item.columnSpan = columnSpan
                        occupy(row, column, rowSpan, columnSpan); placed = true; break
                    }
                    column++
                }
                if (!placed) row++
            }
        } else {
            val flowRows = explicitRows.coerceAtLeast(1)
            var column = 1
            while (!placed) {
                var row = 1
                while (row <= flowRows) {
                    if (isFree(row, column, rowSpan, columnSpan)) {
                        item.row = row; item.column = column; item.rowSpan = rowSpan; item.columnSpan = columnSpan
                        occupy(row, column, rowSpan, columnSpan); placed = true; break
                    }
                    row++
                }
                if (!placed) column++
            }
        }
    }
    // Fill any remaining explicit-axis items (defensive; every item should have a cell).
    for (item in items) {
        if (item.row == 0 || item.column == 0) {
            item.row = 1; item.column = 1; item.rowSpan = 1; item.columnSpan = 1
        }
    }
    return items
}

private fun sizeTracks(
    explicit: List<GridTrackSize>,
    count: Int,
    gap: Int,
    total: Int,
    natural: IntArray,
    density: Density,
): IntArray {
    val sizes = IntArray(count)
    var fixedTotal = 0
    var flexTotal = 0f
    val trackSpecs = List(count) { explicit.getOrNull(it) ?: GridTrackSize.Auto }
    for (i in 0 until count) {
        val spec = trackSpecs[i]
        when (spec.kind) {
            GridTrackSize.Kind.Fixed -> sizes[i] = with(density) { spec.fixed.roundToPx() }
            GridTrackSize.Kind.Percentage -> sizes[i] = if (total == Constraints.Infinity) 0
                else ((total - gap * (count - 1).coerceAtLeast(0)) * spec.percent).roundToInt().coerceAtLeast(0)
            GridTrackSize.Kind.Flex -> { flexTotal += spec.weight.value; sizes[i] = 0 }
            GridTrackSize.Kind.MinMax -> {
                sizes[i] = with(density) { spec.minimum.roundToPx() }
                flexTotal += spec.weight.value
            }
            GridTrackSize.Kind.Auto, GridTrackSize.Kind.MinContent, GridTrackSize.Kind.MaxContent -> {
                sizes[i] = natural[i].coerceAtLeast(0)
            }
        }
        fixedTotal += sizes[i]
    }
    if (total != Constraints.Infinity) {
        val available = (total - gap * (count - 1).coerceAtLeast(0) - fixedTotal).coerceAtLeast(0)
        if (flexTotal > 0f) {
            for (i in 0 until count) {
                val spec = trackSpecs[i]
                if (spec.kind == GridTrackSize.Kind.Flex || spec.kind == GridTrackSize.Kind.MinMax) {
                    sizes[i] += (available * spec.weight.value / flexTotal).roundToInt()
                }
            }
        }
    }
    return sizes
}

private fun offsets(sizes: IntArray, gap: Int): IntArray {
    val result = IntArray(sizes.size)
    var cursor = 0
    for (i in sizes.indices) {
        result[i] = cursor
        cursor += sizes[i] + if (i < sizes.lastIndex) gap else 0
    }
    return result
}

/** Adds multiple columns to a [Grid] configuration. */
fun GridConfigurationScope.columns(vararg specs: GridTrackSpec) {
    specs.forEach { spec ->
        when (spec) {
            is GridTrackSize -> column(spec)
            is Fr -> column(spec)
        }
    }
}

/** Adds multiple rows to a [Grid] configuration. */
fun GridConfigurationScope.rows(vararg specs: GridTrackSpec) {
    specs.forEach { spec ->
        when (spec) {
            is GridTrackSize -> row(spec)
            is Fr -> row(spec)
        }
    }
}
