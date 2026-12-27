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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.VerticalArrangement
import kotlin.jvm.JvmInline

/** Cross-axis lane sizing for a lazy grid. */
sealed class GridCells {

    data class Fixed(val count: Int) : GridCells() {
        init {
            require(count > 0) { "count must be positive: $count" }
        }
    }

    data class Adaptive(val minSize: Dp) : GridCells() {
        init {
            require(minSize.value > 0f) { "minSize must be positive: $minSize" }
        }
    }

    data class FixedSize(val size: Dp) : GridCells() {
        init {
            require(size.value > 0f) { "size must be positive: $size" }
        }
    }
}

internal fun GridCells.laneCount(density: Density, crossContent: Int, crossGap: Int): Int = when (this) {
    is GridCells.Fixed -> count
    is GridCells.Adaptive -> {
        val min = with(density) { minSize.toPx().roundToIntCompat() }.coerceAtLeast(1)
        ((crossContent.toLong() + crossGap) / (min.toLong() + crossGap).coerceAtLeast(1))
            .coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
    }
    is GridCells.FixedSize -> {
        val sizePx = with(density) { size.toPx().roundToIntCompat() }.coerceAtLeast(1)
        ((crossContent.toLong() + crossGap) / (sizePx.toLong() + crossGap).coerceAtLeast(1))
            .coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
    }
}

/** Number of cross-axis lanes occupied by a grid cell. */
@JvmInline
value class GridItemSpan(val currentLineSpan: Int) {
    init { require(currentLineSpan > 0) { "Grid spans must be positive" } }
}

class LazyGridItemSpanScope internal constructor(val maxLineSpan: Int) {
    /** Maximum span available from the current position on the line. */
    val maxCurrentLineSpan: Int get() = maxLineSpan
}

interface LazyGridScope : LazyItemsScope {
    fun item(
        key: Any? = null,
        span: (LazyGridItemSpanScope.() -> GridItemSpan)? = null,
        contentType: Any? = null,
        content: @Composable LazyItemScope.() -> Unit,
    )
    fun items(
        count: Int,
        key: ((Int) -> Any?)? = null,
        span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)? = null,
        contentType: ((Int) -> Any?)? = null,
        itemContent: @Composable LazyItemScope.(Int) -> Unit,
    )
    fun <T> items(
        items: List<T>,
        key: ((T) -> Any?)? = null,
        span: (LazyGridItemSpanScope.(T) -> GridItemSpan)? = null,
        contentType: ((T) -> Any?)? = null,
        itemContent: @Composable LazyItemScope.(T) -> Unit,
    )
}

typealias LazyGridItemScope = LazyItemScope

/** A measured cell. Offset and size describe its containing line along the scroll axis. */
data class LazyGridItemInfo(
    val index: Int,
    val row: Int,
    val column: Int,
    val offset: Int,
    val size: Int,
    val span: Int = 1,
    val key: Any? = null,
    val contentType: Any? = null,
    val mainAxisSize: Int = size,
    val crossAxisSize: Int = 0,
) {
    companion object {
        const val UnknownRow: Int = -1
        const val UnknownColumn: Int = -1
    }
}

/** Main-axis line counts are estimates until all custom spans have been packed. */
data class LazyGridLayoutInfo(
    val visibleItems: List<LazyGridItemInfo> = emptyList(),
    val totalItemsCount: Int = 0,
    val columns: Int = 1,
    val viewportStartOffset: Int = 0,
    val viewportEndOffset: Int = 0,
    val rows: Int = 1,
    val orientation: Orientation = Orientation.Vertical,
    val reverseLayout: Boolean = false,
    val viewportSize: IntSize = IntSize.Zero,
    val mainAxisSize: Int = (viewportEndOffset - viewportStartOffset).coerceAtLeast(0),
    val crossAxisSize: Int = 0,
    val beforeContentPadding: Int = 0,
    val afterContentPadding: Int = 0,
    val mainAxisItemSpacing: Int = 0,
) {
    val visibleItemIndices: List<Int> get() = visibleItems.map { it.index }

    /** Compose-compatible alias for [visibleItems]. */
    val visibleItemsInfo: List<LazyGridItemInfo> get() = visibleItems
}

/** Default-span runs can be skipped arithmetically, even after a full-span header. */
internal class GridLines(val items: LazyIntervals, val lanes: Int) {
    private class Run(val line: Int, val item: Int, val stride: Int)
    private val runs = ArrayList<Run>()
    private val spanScope = LazyGridItemSpanScope(lanes)
    private var itemSpans = IntArray(0)
    private var nextItem = 0
    private var nextLine = 0
    private val dependencies = HashSet<Any>()
    private var dirty by mutableStateOf(false)

    val estimatedCount: Int get() = if (items.hasSpans) nextLine + (items.count - nextItem)
        else if (items.count == 0) 0 else 1 + (items.count - 1) / lanes

    fun observeSpans(): ObserverHandle = Snapshot.observe(writeObserver = { state ->
        if (state in dependencies) dirty = true
    })

    fun refresh(): Boolean {
        if (!dirty) return false
        dependencies.clear()
        runs.clear()
        itemSpans = IntArray(0)
        nextLine = 0
        nextItem = 0
        dirty = false
        return true
    }

    private fun extend(line: Int = -1, item: Int = -1) {
        if ((line < nextLine && item < nextItem) || nextItem == items.count) return
        // Only reads made while packing custom spans affect the line index.
        val reads = Snapshot.observe(readObserver = { dependencies.add(it) })
        try {
            while ((line >= nextLine || item >= nextItem) && nextItem < items.count) advance()
        } finally {
            reads.close()
        }
    }

    private fun evaluateSpan(item: Int, remaining: Int): Int {
        val interval = items.at(item)
        val span = interval.span ?: return 1
        val scope = LazyGridItemSpanScope(remaining.coerceAtLeast(1))
        val result = span.invoke(scope, item - interval.start).currentLineSpan
        return result.coerceIn(1, lanes)
    }

    fun span(item: Int): Int {
        val interval = items.at(item)
        if (interval.span == null) return 1
        if (item >= 0 && item < itemSpans.size && itemSpans[item] > 0) return itemSpans[item]
        return interval.span.invoke(spanScope, item - interval.start).currentLineSpan.coerceIn(1, lanes)
    }

    private fun recordRun(item: Int, stride: Int) {
        if (runs.lastOrNull()?.stride != stride) runs.add(Run(nextLine, item, stride))
    }
    private fun advance() {
        val interval = items.at(nextItem)
        val fullLines = if (interval.span == null) (interval.end - nextItem) / lanes else 0
        if (fullLines > 0) {
            recordRun(nextItem, lanes)
            nextItem += fullLines * lanes
            nextLine += fullLines
            // A trailing default-span interval has no later custom span that
            // could share its final partial line. Pack it now so the line
            // count used for scroll bounds is exact at the bottom.
            if (interval.span == null && interval.end == items.count && nextItem < items.count) {
                val remainder = items.count - nextItem
                recordRun(nextItem, remainder)
                nextItem = items.count
                nextLine++
            }
        } else {
            val start = nextItem
            var left = lanes
            while (nextItem < items.count && left > 0) {
                val used = evaluateSpan(nextItem, left)
                if (used > left) break
                if (itemSpans.size < items.count) itemSpans = itemSpans.copyOf(items.count)
                itemSpans[nextItem] = used
                left -= used
                nextItem++
            }
            recordRun(start, nextItem - start)
            nextLine++
        }
    }

    fun start(line: Int): Int {
        if (!items.hasSpans) return (line.toLong() * lanes).coerceAtMost(items.count.toLong()).toInt()
        extend(line = line)
        if (line >= nextLine) return items.count
        val at = runs.binarySearchBy(line) { it.line }
        val run = runs[if (at >= 0) at else -at - 2]
        return run.item + (line - run.line) * run.stride
    }

    fun lineOf(index: Int): Int {
        if (items.count == 0) return 0
        val item = index.coerceIn(0, items.count - 1)
        if (!items.hasSpans) return item / lanes
        extend(item = item)
        val at = runs.binarySearchBy(item) { it.item }
        val run = runs[if (at >= 0) at else -at - 2]
        return run.line + (item - run.item) / run.stride
    }
}

class LazyGridState(firstVisibleItemIndex: Int = 0, firstVisibleItemScrollOffset: Int = 0) {
    internal val lineState = LazyListState(0, firstVisibleItemScrollOffset)
    private var lines: GridLines? = null
    private var pendingItem: Int? = firstVisibleItemIndex
    val firstVisibleItemIndex: Int get() = lines?.start(lineState.firstVisibleItemIndex) ?: pendingItem ?: 0
    val firstVisibleItemScrollOffset: Int get() = lineState.firstVisibleItemScrollOffset
    val canScrollForward: Boolean get() = lineState.canScrollForward
    val canScrollBackward: Boolean get() = lineState.canScrollBackward
    val isScrollInProgress: Boolean get() = lineState.isScrollInProgress
    private var pendingRequest by mutableStateOf<Pair<Int, Int>?>(null)
    var layoutInfo by mutableStateOf(LazyGridLayoutInfo())
        internal set
    val columns: Int get() = layoutInfo.columns
    val rows: Int get() = layoutInfo.rows

    internal fun attach(newLines: GridLines, previousItem: Int?) {
        if (newLines === lines && previousItem == null) return
        val item = pendingItem ?: previousItem ?: firstVisibleItemIndex
        lines = newLines
        if (newLines.items.count > 0) pendingItem = null
        lineState.placeAt(newLines.lineOf(item), firstVisibleItemScrollOffset)
        lineState.count = newLines.estimatedCount
    }

    fun scrollToItem(index: Int, scrollOffset: Int = 0) {
        val current = lines
        if (current == null || current.items.count == 0) {
            pendingItem = index.coerceAtLeast(0)
            lineState.placeAt(0, scrollOffset)
        } else {
            val line = current.lineOf(index)
            lineState.count = current.estimatedCount
            lineState.scrollToItem(line, scrollOffset)
        }
    }

    /** Smoothly scrolls to the grid item at [index]. */
    suspend fun animateScrollToItem(index: Int, scrollOffset: Int = 0) {
        val current = lines
        if (current == null || current.items.count == 0) {
            scrollToItem(index, scrollOffset)
            return
        }
        val line = current.lineOf(index)
        lineState.count = current.estimatedCount
        lineState.animateScrollToItem(line, scrollOffset)
    }
    /** Requests a grid item scroll during the next measure pass. */
    fun requestScrollToItem(index: Int, scrollOffset: Int = 0) {
        pendingRequest = index to scrollOffset.coerceAtLeast(0)
    }

    internal fun applyPendingScrollRequest() {
        val request = pendingRequest ?: return
        pendingRequest = null
        scrollToItem(request.first, request.second)
    }

    fun scrollBy(delta: Float) = lineState.scrollBy(delta)

    suspend fun animateScrollBy(delta: Float): Float = lineState.animateScrollBy(delta)
    fun stopFling() = lineState.stopFling()
}

private val LazyGridStateSaver = Saver<LazyGridState, List<Any?>>(
    save = { listOf(it.firstVisibleItemIndex, it.firstVisibleItemScrollOffset) },
    restore = { saved ->
        LazyGridState(
            (saved.getOrNull(0) as? Number)?.toInt() ?: 0,
            (saved.getOrNull(1) as? Number)?.toInt() ?: 0,
        )
    },
)

@Composable
fun rememberLazyGridState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
): LazyGridState = rememberSaveable(
    initialFirstVisibleItemIndex,
    initialFirstVisibleItemScrollOffset,
    saver = LazyGridStateSaver,
) {
    LazyGridState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset)
}

@Composable
fun LazyVerticalGrid(
    columns: GridCells = GridCells.Fixed(2),
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: Insets = Insets.Zero,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyGridScope.() -> Unit,
) {
    val intervals = LazyIntervals().apply(content)
    LazyLayout(modifier, state.lineState, contentPadding, false, Alignment.TopStart, verticalArrangement,
        horizontalArrangement, userScrollEnabled, intervals, columns, state, cacheWindow, reverseLayout)
}

@Composable
fun LazyHorizontalGrid(
    rows: GridCells = GridCells.Fixed(2),
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: Insets = Insets.Zero,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyGridScope.() -> Unit,
) {
    val intervals = LazyIntervals().apply(content)
    LazyLayout(modifier, state.lineState, contentPadding, true, Alignment.TopStart, verticalArrangement,
        horizontalArrangement, userScrollEnabled, intervals, rows, state, cacheWindow, reverseLayout)
}
