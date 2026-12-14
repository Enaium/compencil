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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable

/** The main axis direction of a [FlexBox]. */
enum class FlexDirection { Row, RowReverse, Column, ColumnReverse }

/** Whether flex lines wrap after the main axis is full. */
enum class FlexWrap { NoWrap, Wrap, WrapReverse }

/** Distribution of free space along the main axis. */
enum class FlexJustifyContent { Start, End, Center, SpaceBetween, SpaceAround, SpaceEvenly }

/** Alignment of items inside a flex line on the cross axis. */
enum class FlexAlignItems { Start, End, Center, Baseline, Stretch }

/** Distribution of extra space between wrapped flex lines. */
enum class FlexAlignContent { Start, End, Center, Stretch, SpaceBetween, SpaceAround }

/** Per-item override of the container's cross-axis alignment. */
enum class FlexAlignSelf { Auto, Start, End, Center, Baseline, Stretch }

/** Initial main-axis size of a flex item before free space is distributed. */
sealed class FlexBasis {
    data object Auto : FlexBasis()
    data class Fixed(val value: Dp) : FlexBasis() {
        init { require(value.value >= 0f && !value.value.isNaN()) { "basis must be non-negative and specified" } }
    }

    data class Percent(val value: Float) : FlexBasis() {
        init { require(value in 0f..1f) { "basis percentage must be in 0f..1f" } }
    }

    companion object {
        fun Dp(value: Dp): FlexBasis = Fixed(value)
        fun Percent(value: Float): FlexBasis = FlexBasis.Percent(value.coerceIn(0f, 1f))
    }
}

/** Container configuration, applied during the measure pass. */
fun interface FlexBoxConfig {

    fun FlexBoxConfigScope.configure()

    infix fun then(other: FlexBoxConfig): FlexBoxConfig = object : FlexBoxConfig {
        override fun FlexBoxConfigScope.configure() {
            val scope: FlexBoxConfigScope = this
            with(this@FlexBoxConfig) { scope.configure() }
            with(other) { scope.configure() }
        }
    }

    companion object : FlexBoxConfig {
        override fun FlexBoxConfigScope.configure() {}
        override fun then(other: FlexBoxConfig): FlexBoxConfig = other
    }
}

/** Item configuration, applied during the measure pass. */
fun interface FlexConfig {

    fun FlexConfigScope.configure()

    infix fun then(other: FlexConfig): FlexConfig = object : FlexConfig {
        override fun FlexConfigScope.configure() {
            val scope: FlexConfigScope = this
            with(this@FlexConfig) { scope.configure() }
            with(other) { scope.configure() }
        }
    }

    companion object : FlexConfig {
        override fun FlexConfigScope.configure() {}
        override fun then(other: FlexConfig): FlexConfig = other
    }
}

/** Container configuration receiver. */
interface FlexBoxConfigScope : Density {
    val constraints: Constraints
    fun direction(value: FlexDirection)
    fun wrap(value: FlexWrap)
    fun justifyContent(value: FlexJustifyContent)
    fun alignItems(value: FlexAlignItems)
    fun alignContent(value: FlexAlignContent)
    fun rowGap(value: Dp)
    fun columnGap(value: Dp)
    fun gap(all: Dp)
    fun gap(row: Dp, column: Dp)
    fun maxItemsInEachLine(value: Int)
}

/** Item configuration receiver. */
interface FlexConfigScope : Density {
    val flexBoxMainAxisMaxPx: Int
    val flexBoxMainAxisMinPx: Int
    val flexBoxCrossAxisMaxPx: Int
    val flexBoxCrossAxisMinPx: Int
    fun grow(value: Float)
    fun shrink(value: Float)
    fun basis(value: FlexBasis)
    fun basis(value: Dp)
    fun basis(value: Float)
    fun alignSelf(value: FlexAlignSelf)
    fun order(value: Int)
}

/** Receives [Modifier.flex] on direct children of a [FlexBox]. */
interface FlexBoxScope {
    fun Modifier.flex(flexConfig: FlexConfig): Modifier
    fun Modifier.flex(flexConfig: FlexConfigScope.() -> Unit): Modifier = flex(FlexConfig(flexConfig))
}

internal class FlexElement(val config: FlexConfig) : ModifierElement

private object FlexBoxScopeImpl : FlexBoxScope {
    override fun Modifier.flex(flexConfig: FlexConfig): Modifier = then(FlexElement(flexConfig))
}

internal val Modifier.flexValue: FlexElement?
    get() = elements().filterIsInstance<FlexElement>().lastOrNull()

private class ResolvedFlexBoxConfig(
    private val densityValue: Density,
    override val constraints: Constraints,
) : FlexBoxConfigScope {
    var direction = FlexDirection.Row
    var wrap = FlexWrap.NoWrap
    var justifyContent = FlexJustifyContent.Start
    var alignItems = FlexAlignItems.Start
    var alignContent = FlexAlignContent.Start
    var rowGap = Dp.Zero
    var columnGap = Dp.Zero
    var maxItemsInEachLine = Int.MAX_VALUE

    override val density: Float get() = densityValue.density
    override val fontScale: Float get() = densityValue.fontScale

    override fun direction(value: FlexDirection) { direction = value }
    override fun wrap(value: FlexWrap) { wrap = value }
    override fun justifyContent(value: FlexJustifyContent) { justifyContent = value }
    override fun alignItems(value: FlexAlignItems) { alignItems = value }
    override fun alignContent(value: FlexAlignContent) { alignContent = value }
    override fun rowGap(value: Dp) { rowGap = value }
    override fun columnGap(value: Dp) { columnGap = value }
    override fun gap(all: Dp) { rowGap = all; columnGap = all }
    override fun gap(row: Dp, column: Dp) { rowGap = row; columnGap = column }
    override fun maxItemsInEachLine(value: Int) {
        require(value > 0) { "maxItemsInEachLine must be positive" }
        maxItemsInEachLine = value
    }
}

private class ResolvedFlexConfig(
    private val densityValue: Density,
    override val flexBoxMainAxisMaxPx: Int,
    override val flexBoxMainAxisMinPx: Int,
    override val flexBoxCrossAxisMaxPx: Int,
    override val flexBoxCrossAxisMinPx: Int,
) : FlexConfigScope {
    var grow = 0f
    var shrink = 1f
    var basis: FlexBasis = FlexBasis.Auto
    var alignSelf = FlexAlignSelf.Auto
    var order = 0

    override val density: Float get() = densityValue.density
    override val fontScale: Float get() = densityValue.fontScale

    override fun grow(value: Float) {
        require(value >= 0f && value.isFinite()) { "grow must be non-negative and finite" }
        grow = value
    }

    override fun shrink(value: Float) {
        require(value >= 0f && value.isFinite()) { "shrink must be non-negative and finite" }
        shrink = value
    }

    override fun basis(value: FlexBasis) { basis = value }
    override fun basis(value: Dp) { basis = FlexBasis.Fixed(value) }
    override fun basis(value: Float) { basis = FlexBasis.Percent(value.coerceIn(0f, 1f)) }
    override fun alignSelf(value: FlexAlignSelf) { alignSelf = value }
    override fun order(value: Int) { order = value }
}

private class FlexItem(
    val sourceIndex: Int,
    val config: ResolvedFlexConfig,
)

private class FlexLine {
    val items = ArrayList<FlexItem>()
    var base = 0
    var cross = 0
    var main = 0
}

/**
 * A one-dimensional flexbox layout with growth, shrinking, wrapping, ordering,
 * and CSS-compatible alignment. The configuration block is applied during
 * measurement, so read state there to react to constraints without rebuilding
 * the composition.
 */
@Composable
fun FlexBox(
    modifier: Modifier = Modifier,
    config: FlexBoxConfig = FlexBoxConfig,
    content: @Composable FlexBoxScope.() -> Unit,
) {
    val node = currentUiScope.obtainLayout("FlexBox", flexPolicy(config))
    node.modifier = modifier
    node.measurePolicy = flexPolicy(config)
    node.composeChildren { FlexBoxScopeImpl.content() }
}

private fun flexPolicy(config: FlexBoxConfig): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val resolvedConfig = ResolvedFlexBoxConfig(scope.density, constraints)
    with(config) { resolvedConfig.configure() }
    val horizontal = resolvedConfig.direction == FlexDirection.Row || resolvedConfig.direction == FlexDirection.RowReverse
    require(resolvedConfig.maxItemsInEachLine > 0)
    val mainMax = if (horizontal) constraints.maxWidth else constraints.maxHeight
    val mainMin = if (horizontal) constraints.minWidth else constraints.minHeight
    val crossMax = if (horizontal) constraints.maxHeight else constraints.maxWidth
    val crossMin = if (horizontal) constraints.minHeight else constraints.minWidth
    val mainGap = with(scope.density) { (if (horizontal) resolvedConfig.columnGap else resolvedConfig.rowGap).roundToPx() }
    val crossGap = with(scope.density) { (if (horizontal) resolvedConfig.rowGap else resolvedConfig.columnGap).roundToPx() }

    val items = measurables.mapIndexed { index, measurable ->
        val element = (measurable as? ChildMeasurable)?.node?.modifier?.flexValue
        val resolved = ResolvedFlexConfig(
            scope.density,
            mainMax,
            mainMin,
            crossMax,
            crossMin,
        )
        with(element?.config ?: FlexConfig) { resolved.configure() }
        FlexItem(index, resolved)
    }
    val ordered = items.sortedWith(compareBy<FlexItem> { it.config.order }.thenBy { it.sourceIndex })
    val initial = HashMap<Int, Placeable>()
    for (item in ordered) {
        initial[item.sourceIndex] = measurables[item.sourceIndex].measure(
            if (horizontal) Constraints(0, mainMax, 0, crossMax)
            else Constraints(0, crossMax, 0, mainMax),
        )
    }
    val naturalMain = HashMap<Int, Int>()
    val naturalCross = HashMap<Int, Int>()
    val bases = HashMap<Int, Int>()
    for (item in ordered) {
        val placeable = initial.getValue(item.sourceIndex)
        val natural = if (horizontal) placeable.width else placeable.height
        naturalMain[item.sourceIndex] = natural
        naturalCross[item.sourceIndex] = if (horizontal) placeable.height else placeable.width
        val mainMaxForPercent = if (mainMax == Constraints.Infinity) natural else mainMax
        bases[item.sourceIndex] = when (val basis = item.config.basis) {
            FlexBasis.Auto -> natural
            is FlexBasis.Fixed -> with(scope.density) { basis.value.roundToPx() }
            is FlexBasis.Percent -> (mainMaxForPercent * basis.value).roundToIntCompat()
        }.coerceAtLeast(0)
    }

    val lines = ArrayList<FlexLine>()
    var line = FlexLine()
    for (item in ordered) {
        val base = bases.getValue(item.sourceIndex)
        val cross = naturalCross.getValue(item.sourceIndex)
        val wouldOverflow = resolvedConfig.wrap != FlexWrap.NoWrap && line.items.isNotEmpty() &&
            mainMax != Constraints.Infinity && line.base + mainGap + base > mainMax
        val tooMany = resolvedConfig.wrap != FlexWrap.NoWrap && line.items.size >= resolvedConfig.maxItemsInEachLine
        if (wouldOverflow || tooMany) {
            if (line.items.isNotEmpty()) lines.add(line)
            line = FlexLine()
        }
        if (line.items.isNotEmpty()) line.base += mainGap
        line.base += base
        line.items.add(item)
        line.cross = maxOf(line.cross, cross)
    }
    if (line.items.isNotEmpty()) lines.add(line)

    val contentMain = lines.maxOfOrNull { it.base } ?: 0
    val mainSize = if (horizontal) constraints.constrainWidth(maxOf(contentMain, mainMin))
        else constraints.constrainHeight(maxOf(contentMain, mainMin))

    for (flexLine in lines) {
        val gaps = mainGap * (flexLine.items.size - 1).coerceAtLeast(0)
        val available = maxOf(flexLine.base, mainSize)
        val sizes = IntArray(flexLine.items.size) { bases.getValue(flexLine.items[it].sourceIndex) }
        var free = available - gaps - sizes.sum()
        if (free > 0) {
            val growTotal = flexLine.items.sumOf { it.config.grow.toDouble() }.toFloat()
            if (growTotal > 0f) {
                for (i in sizes.indices) sizes[i] += (free * flexLine.items[i].config.grow / growTotal).toInt()
            }
        } else if (free < 0) {
            val shrinkTotal = flexLine.items.sumOf { (it.config.shrink * sizes[flexLine.items.indexOf(it)]).toDouble() }.toFloat()
            if (shrinkTotal > 0f) {
                for (i in sizes.indices) {
                    val share = (-free) * (flexLine.items[i].config.shrink * sizes[i] / shrinkTotal)
                    sizes[i] = (sizes[i] - share.toInt()).coerceAtLeast(0)
                }
            }
        }
        flexLine.main = available
        for (i in flexLine.items.indices) {
            val item = flexLine.items[i]
            val align = alignOf(item, resolvedConfig)
            val stretchCross = if (resolvedConfig.wrap == FlexWrap.NoWrap) maxOf(flexLine.cross, crossMin) else flexLine.cross
            val crossLimit = if (align == FlexAlignItems.Stretch) stretchCross else crossMax
            val childConstraints = if (horizontal) Constraints(sizes[i], sizes[i], 0, crossLimit)
            else Constraints(0, crossLimit, sizes[i], sizes[i])
            val placeable = measurables[item.sourceIndex].measure(childConstraints)
            flexLine.cross = maxOf(flexLine.cross, if (horizontal) placeable.height else placeable.width)
        }
    }

    // A single non-wrapping line occupies the full cross-axis constraint, matching
    // the behavior of Row/Column and CSS align-content with one line.
    if (resolvedConfig.wrap == FlexWrap.NoWrap && lines.size == 1) {
        lines[0].cross = maxOf(lines[0].cross, crossMin)
    }
    var contentCross = lines.sumOf { it.cross } + crossGap * (lines.size - 1).coerceAtLeast(0)
    val crossSize = if (horizontal) constraints.constrainHeight(maxOf(contentCross, crossMin))
        else constraints.constrainWidth(maxOf(contentCross, crossMin))
    val extraCross = crossSize - contentCross

    val lineOffsets = IntArray(lines.size)
    if (lines.isNotEmpty() && extraCross > 0 && resolvedConfig.wrap != FlexWrap.NoWrap) {
        when (resolvedConfig.alignContent) {
            FlexAlignContent.Start -> Unit
            FlexAlignContent.End -> lineOffsets[0] = extraCross
            FlexAlignContent.Center -> lineOffsets[0] = extraCross / 2
            FlexAlignContent.Stretch -> for (i in lines.indices) if (lines[i].cross > 0) lines[i].cross += extraCross / lines.size
            FlexAlignContent.SpaceBetween -> {
                if (lines.size > 1) for (i in 1 until lines.size) lineOffsets[i] = extraCross * i / (lines.size - 1)
            }
            FlexAlignContent.SpaceAround -> {
                val unit = extraCross / lines.size
                for (i in lines.indices) lineOffsets[i] = unit * i + unit / 2
            }
        }
    }
    contentCross = lines.sumOf { it.cross } + crossGap * (lines.size - 1).coerceAtLeast(0)
    for (i in 1 until lines.size) {
        lineOffsets[i] += lineOffsets[i - 1] + lines[i - 1].cross + crossGap
    }

    val width = if (horizontal) mainSize else crossSize
    val height = if (horizontal) crossSize else mainSize
    val mirrorMain = when (resolvedConfig.direction) {
        FlexDirection.RowReverse, FlexDirection.ColumnReverse -> true
        else -> false
    } xor (horizontal && scope.layoutDirection.isRtl)
    val mirrorCross = resolvedConfig.wrap == FlexWrap.WrapReverse
    val crossStartForDirection = !horizontal && scope.layoutDirection.isRtl

    scope.layout(width, height) { originX, originY ->
        for (lineIndex in lines.indices) {
            val flexLine = lines[lineIndex]
            val lineCross = flexLine.cross
            val crossOffset = if (mirrorCross) (if (horizontal) height else width) - lineOffsets[lineIndex] - lineCross
            else lineOffsets[lineIndex]
            val sizes = IntArray(flexLine.items.size) { bases.getValue(flexLine.items[it].sourceIndex) }
            val gaps = mainGap * (flexLine.items.size - 1).coerceAtLeast(0)
            var free = flexLine.main - gaps - sizes.sum()
            if (free > 0) {
                val growTotal = flexLine.items.sumOf { it.config.grow.toDouble() }.toFloat()
                if (growTotal > 0f) for (i in sizes.indices) sizes[i] += (free * flexLine.items[i].config.grow / growTotal).toInt()
            } else if (free < 0) {
                val shrinkTotal = flexLine.items.sumOf { (it.config.shrink * sizes[flexLine.items.indexOf(it)]).toDouble() }.toFloat()
                if (shrinkTotal > 0f) for (i in sizes.indices) {
                    sizes[i] = (sizes[i] - (-free) * (flexLine.items[i].config.shrink * sizes[i] / shrinkTotal)).toInt().coerceAtLeast(0)
                }
            }
            val positions = arrangeMain(resolvedConfig.justifyContent, flexLine.main, sizes, mainGap)
            for (i in flexLine.items.indices) {
                val item = flexLine.items[i]
                val measured = measureForPlacement(measurables[item.sourceIndex], sizes[i], lineCross, horizontal, crossMax, item, resolvedConfig)
                val itemCross = if (horizontal) measured.height else measured.width
                val align = alignOf(item, resolvedConfig)
                var crossOffsetInLine = when (align) {
                    FlexAlignItems.Start, FlexAlignItems.Stretch, FlexAlignItems.Baseline -> 0
                    FlexAlignItems.End -> lineCross - itemCross
                    FlexAlignItems.Center -> (lineCross - itemCross) / 2
                }
                if (crossStartForDirection) crossOffsetInLine = lineCross - itemCross - crossOffsetInLine
                val mirroredMainPosition = if (mirrorMain) flexLine.main - positions[i] - sizes[i] else positions[i]
                if (horizontal) {
                    measured.place(originX + mirroredMainPosition, originY + crossOffset + crossOffsetInLine)
                } else {
                    measured.place(originX + crossOffset + crossOffsetInLine, originY + mirroredMainPosition)
                }
            }
        }
    }
}

private fun measureForPlacement(
    measurable: Measurable,
    main: Int,
    cross: Int,
    horizontal: Boolean,
    crossMax: Int,
    item: FlexItem,
    config: ResolvedFlexBoxConfig,
): Placeable {
    val align = alignOf(item, config)
    val childConstraints = if (horizontal) {
        Constraints(main, main, 0, if (align == FlexAlignItems.Stretch) cross else crossMax)
    } else {
        Constraints(0, if (align == FlexAlignItems.Stretch) cross else crossMax, main, main)
    }
    return measurable.measure(childConstraints)
}

private fun alignOf(item: FlexItem, config: ResolvedFlexBoxConfig): FlexAlignItems = when (item.config.alignSelf) {
    FlexAlignSelf.Auto -> config.alignItems
    FlexAlignSelf.Start -> FlexAlignItems.Start
    FlexAlignSelf.End -> FlexAlignItems.End
    FlexAlignSelf.Center -> FlexAlignItems.Center
    FlexAlignSelf.Baseline -> FlexAlignItems.Baseline
    FlexAlignSelf.Stretch -> FlexAlignItems.Stretch
}

private fun arrangeMain(content: FlexJustifyContent, total: Int, sizes: IntArray, gap: Int): IntArray {
    val positions = IntArray(sizes.size)
    if (sizes.isEmpty()) return positions
    val used = sizes.sum() + gap * (sizes.size - 1).coerceAtLeast(0)
    val free = (total - used).coerceAtLeast(0)
    fun extra(index: Int): Int = when (content) {
        FlexJustifyContent.Start -> 0
        FlexJustifyContent.End -> free
        FlexJustifyContent.Center -> free / 2
        FlexJustifyContent.SpaceBetween -> if (sizes.size > 1) free * index / (sizes.size - 1) else 0
        FlexJustifyContent.SpaceAround -> free / sizes.size * index + free / sizes.size / 2
        FlexJustifyContent.SpaceEvenly -> free / (sizes.size + 1) * (index + 1)
    }
    var cursor = 0
    for (i in sizes.indices) {
        positions[i] = cursor + extra(i)
        cursor += sizes[i]
        if (i < sizes.lastIndex) cursor += gap
    }
    return positions
}

/** Combines two container configurations. */
fun FlexBoxConfig(first: FlexBoxConfig, second: FlexBoxConfig): FlexBoxConfig = first then second

/** Combines several container configurations in order. */
fun FlexBoxConfig(vararg configs: FlexBoxConfig): FlexBoxConfig {
    if (configs.isEmpty()) return FlexBoxConfig
    return configs.reduce { left, right -> left then right }
}

/** Combines two item configurations. */
fun FlexConfig(first: FlexConfig, second: FlexConfig): FlexConfig = first then second

/** Combines several item configurations in order. */
fun FlexConfig(vararg configs: FlexConfig): FlexConfig {
    if (configs.isEmpty()) return FlexConfig
    return configs.reduce { left, right -> left then right }
}
