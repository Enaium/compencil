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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.*
import cn.enaium.compencil.ui.key
import kotlin.math.max
import kotlin.math.roundToLong

/** Item DSL exposed by staggered grids. */
interface LazyStaggeredGridScope : LazyItemsScope

/** Item scope received by staggered-grid item content. */
typealias LazyStaggeredGridItemScope = LazyItemScope

/** A measured item in a staggered grid. */
data class LazyStaggeredGridItemInfo(
    val index: Int,
    val lane: Int,
    val offset: Int,
    val size: Int,
    val key: Any? = null,
    val contentType: Any? = null,
    val mainAxisSize: Int = size,
    val crossAxisSize: Int = 0,
)

/** Layout information for a staggered grid viewport. */
data class LazyStaggeredGridLayoutInfo(
    val visibleItems: List<LazyStaggeredGridItemInfo> = emptyList(),
    val totalItemsCount: Int = 0,
    val lanes: Int = 1,
    val viewportStartOffset: Int = 0,
    val viewportEndOffset: Int = 0,
    val orientation: Orientation = Orientation.Vertical,
    val reverseLayout: Boolean = false,
    val viewportSize: IntSize = IntSize.Zero,
    val mainAxisSize: Int = (viewportEndOffset - viewportStartOffset).coerceAtLeast(0),
    val crossAxisSize: Int = 0,
    val beforeContentPadding: Int = 0,
    val afterContentPadding: Int = 0,
    val mainAxisItemSpacing: Int = 0,
) {
    /** Compose-compatible alias for [visibleItems]. */
    val visibleItemsInfo: List<LazyStaggeredGridItemInfo> get() = visibleItems
}

/**
 * Packs items into the currently shortest lane. Sizes are in main-axis pixels;
 * unknown sizes use the latest estimate. A size change before the packed prefix
 * invalidates the prefix and the packer rebuilds lazily.
 */
internal class StaggeredPacker {
    private var sizes = IntArray(0) { -1 }
    private var offsets = IntArray(0)
    private var itemLanes = IntArray(0)
    private var laneHeights = IntArray(0)
    private var packed = 0
    private var lanes = 1
    private var estimate = 48
    private var spacing = 0

    val count: Int get() = sizes.size

    fun configure(count: Int, lanes: Int, estimate: Int, spacing: Int) {
        val newLanes = lanes.coerceAtLeast(1)
        if (this.lanes != newLanes || this.estimate != estimate || this.spacing != spacing ||
            sizes.size != count
        ) {
            if (sizes.size != count) {
                val old = sizes
                sizes = IntArray(count) { if (it < old.size) old[it] else -1 }
            }
            this.lanes = newLanes
            this.estimate = estimate
            this.spacing = spacing
            resetPacking()
        }
    }

    fun size(index: Int): Int = sizes.getOrElse(index) { estimate }.let { if (it < 0) estimate else it }

    fun update(index: Int, size: Int): Boolean {
        if (index !in sizes.indices) return false
        val next = size.coerceAtLeast(0)
        if (sizes[index] == next) return false
        sizes[index] = next
        if (index < packed) resetPacking()
        return true
    }

    private fun resetPacking() {
        if (offsets.size != sizes.size) {
            offsets = IntArray(sizes.size)
            itemLanes = IntArray(sizes.size)
        }
        laneHeights = IntArray(lanes)
        packed = 0
    }

    private fun packOne() {
        var lane = 0
        for (candidate in 1 until lanes) {
            if (laneHeights[candidate] < laneHeights[lane]) lane = candidate
        }
        offsets[packed] = laneHeights[lane]
        itemLanes[packed] = lane
        laneHeights[lane] += size(packed) + spacing
        packed++
    }

    fun ensure(upTo: Int) {
        val end = upTo.coerceIn(0, count)
        while (packed < end) packOne()
    }

    fun ensureAll() = ensure(count)

    fun offset(index: Int): Int {
        if (index !in 0 until count) return 0
        ensure(index + 1)
        return offsets[index]
    }

    fun lane(index: Int): Int {
        if (index !in 0 until count) return 0
        ensure(index + 1)
        return itemLanes[index]
    }

    fun total(): Int {
        ensureAll()
        var result = 0
        for (height in laneHeights) result = max(result, height)
        return if (count == 0) 0 else (result - spacing).coerceAtLeast(0)
    }

    fun firstVisible(scroll: Int): Int {
        ensureAll()
        for (index in 0 until count) {
            if (offsets[index] + size(index) > scroll) return index
        }
        return (count - 1).coerceAtLeast(0)
    }
}

/**
 * Scroll state for [LazyVerticalStaggeredGrid] and [LazyHorizontalStaggeredGrid].
 * The first visible item is the smallest index whose item intersects the viewport.
 */
class LazyStaggeredGridState(
    firstVisibleItemIndex: Int = 0,
    firstVisibleItemScrollOffset: Int = 0,
) : ScrollableState {
    var firstVisibleItemIndex by mutableStateOf(firstVisibleItemIndex.coerceAtLeast(0))
        private set
    var firstVisibleItemScrollOffset by mutableStateOf(firstVisibleItemScrollOffset.coerceAtLeast(0))
        private set
    var layoutInfo by mutableStateOf(LazyStaggeredGridLayoutInfo())
        internal set

    internal var version by mutableStateOf(0)
    internal var scrollOffset by mutableStateOf(0)
    internal var viewportMain = 0
    internal var viewportCross = 0
    internal var laneCount = 1
    internal var count = 0
    internal var spacing = 0
    internal var estimate = 48
    internal var backward = false
    internal var cacheAheadPx = 0
    internal var cacheBehindPx = 0
    internal var contentSizePx by mutableStateOf(0)
    internal var viewportSizePx by mutableStateOf(0)
    internal val isScrolling: Boolean get() = drag.isActive
    internal val packer = StaggeredPacker()
    private var animationGeneration = 0L
    private var animating by mutableStateOf(false)
    internal val drag = ScrollDrag(::consume) { animationGeneration++ }
    private var pendingScrollTo: Pair<Int, Int>? = null
    private var initialPending = true
    private var initialIndex = firstVisibleItemIndex
    private var initialOffset = firstVisibleItemScrollOffset
    private var fraction = 0f

    val lanes: Int get() = layoutInfo.lanes

    val canScrollForward: Boolean get() = packer.total() - viewportMain > scrollOffset
    val canScrollBackward: Boolean get() = scrollOffset > 0
    override val isScrollInProgress: Boolean get() = drag.isActive || animating
    private var pendingRequest by mutableStateOf<Pair<Int, Int>?>(null)

    override fun consumeScrollDelta(delta: Float): Float = scrollByConsuming(delta)

    override suspend fun scroll(block: suspend ScrollScope.() -> Unit) {
        animating = true
        try {
            block(object : ScrollScope {
                override fun scrollBy(pixels: Float): Float = scrollByConsuming(pixels)
            })
        } finally {
            animating = false
        }
    }

    fun stopFling() {
        drag.stop()
        animationGeneration++
    }

    fun scrollToItem(index: Int, scrollOffset: Int = 0) {
        val item = if (count > 0) index.coerceIn(0, count - 1) else index.coerceAtLeast(0)
        stopFling()
        pendingScrollTo = item to scrollOffset.coerceAtLeast(0)
        version++
    }

    /** Requests a staggered grid item scroll during the next measure pass. */
    fun requestScrollToItem(index: Int, scrollOffset: Int = 0) {
        pendingRequest = index to scrollOffset.coerceAtLeast(0)
    }

    internal fun applyPendingScrollRequest() {
        val request = pendingRequest ?: return
        pendingRequest = null
        pendingScrollTo = request
    }

    /** Smoothly scrolls to the staggered grid item at [index]. */
    suspend fun animateScrollToItem(index: Int, scrollOffset: Int = 0) {
        applyPendingScroll()
        if (count <= 0 || viewportMain <= 0) {
            scrollToItem(index, scrollOffset)
            return
        }
        val targetIndex = index.coerceIn(0, count - 1)
        val targetOffset = scrollOffset.coerceAtLeast(0)
        fun maxScroll(): Long = (packer.total() - viewportMain).coerceAtLeast(0).toLong()
        fun targetPixel(): Long = (packer.offset(targetIndex).toLong() + targetOffset).coerceIn(0L, maxScroll())
        stopFling()
        val generation = animationGeneration
        val start = this.scrollOffset.toLong()
        val initialTarget = targetPixel()
        if (start == initialTarget) {
            scrollToItem(targetIndex, targetOffset)
            return
        }
        backward = initialTarget < start
        animating = true
        try {
            animateScrollPixels(
                start = start,
                durationNanos = scrollAnimationDurationNanos(initialTarget - start),
                interrupted = { drag.isActive || animationGeneration != generation },
                target = { targetPixel() },
                apply = { pixel ->
                    val value = pixel.coerceIn(0L, maxScroll()).toInt()
                    this.scrollOffset = value
                    updateVisible(value)
                    version++
                },
            )
        } finally {
            animating = false
        }
        if (!drag.isActive && animationGeneration == generation) scrollToItem(targetIndex, targetOffset)
    }

    fun scrollBy(delta: Float) { scrollByConsuming(delta) }

    suspend fun animateScrollBy(delta: Float): Float {
        if (!delta.isFinite() || count == 0) return 0f
        stopFling()
        val generation = animationGeneration
        fun maxScroll(): Long = (packer.total() - viewportMain).coerceAtLeast(0).toLong()
        val start = scrollOffset.toLong()
        val target = (start + delta.toDouble()).roundToLong().coerceIn(0L, maxScroll())
        if (start == target) return 0f
        animating = true
        try {
            animateScrollPixels(
                start = start,
                durationNanos = scrollAnimationDurationNanos(target - start),
                interrupted = { drag.isActive || animationGeneration != generation },
                target = { target },
                apply = { pixel ->
                    val value = pixel.coerceIn(0L, maxScroll()).toInt()
                    scrollOffset = value
                    updateVisible(value)
                    version++
                },
            )
        } finally {
            animating = false
        }
        if (!drag.isActive && animationGeneration == generation) {
            val value = target.toInt()
            scrollOffset = value
            updateVisible(value)
            version++
        }
        return (scrollOffset - start).toFloat()
    }

    internal fun scrollByConsuming(delta: Float): Float {
        stopFling()
        return consume(delta)
    }

    private fun consume(delta: Float): Float {
        if (!delta.isFinite() || count == 0) return 0f
        applyPendingScroll()
        val max = (packer.total() - viewportMain).coerceAtLeast(0)
        val old = scrollOffset.toLong()
        val amount = delta.toDouble() + fraction
        val target = (old + amount.toLong()).coerceIn(0L, max.toLong())
        backward = delta < 0f
        scrollOffset = target.toInt()
        if ((delta > 0 && target == max.toLong()) || (delta < 0 && target == 0L)) {
            val consumed = (target - old).toFloat() - fraction
            fraction = 0f
            return if (delta > 0f) consumed.coerceIn(0f, delta) else consumed.coerceIn(delta, 0f)
        }
        fraction = (amount - amount.toLong()).toFloat()
        return delta
    }

    internal fun applyPendingScroll() {
        if (initialPending) {
            initialPending = false
            val max = (packer.total() - viewportMain).coerceAtLeast(0)
            scrollOffset = (packer.offset(initialIndex) + initialOffset).coerceIn(0, max)
        }
        pendingScrollTo?.let { (index, offset) ->
            pendingScrollTo = null
            val max = (packer.total() - viewportMain).coerceAtLeast(0)
            scrollOffset = (packer.offset(index) + offset).coerceIn(0, max)
        }
    }

    internal fun window(): IntRange {
        if (count == 0) return 0 until 0
        applyPendingScroll()
        val max = (packer.total() - viewportMain).coerceAtLeast(0)
        if (scrollOffset > max) scrollOffset = max
        val start = packer.firstVisible((scrollOffset - cacheBehindPx).coerceAtLeast(0))
        val limit = scrollOffset + viewportMain + cacheAheadPx
        var to = (start + 1).coerceAtMost(count)
        while (to < count && packer.offset(to) < limit) to++
        return start until to
    }

    internal fun updateVisible(scroll: Int) {
        val first = if (count == 0) 0 else packer.firstVisible(scroll)
        firstVisibleItemIndex = first
        firstVisibleItemScrollOffset = (scroll - packer.offset(first)).coerceAtLeast(0)
    }
}

private val LazyStaggeredGridStateSaver = Saver<LazyStaggeredGridState, List<Any?>>(
    save = { listOf(it.firstVisibleItemIndex, it.firstVisibleItemScrollOffset) },
    restore = { saved ->
        LazyStaggeredGridState(
            (saved.getOrNull(0) as? Number)?.toInt() ?: 0,
            (saved.getOrNull(1) as? Number)?.toInt() ?: 0,
        )
    },
)

@Composable
fun rememberLazyStaggeredGridState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
): LazyStaggeredGridState = rememberSaveable(
    initialFirstVisibleItemIndex,
    initialFirstVisibleItemScrollOffset,
    saver = LazyStaggeredGridStateSaver,
) {
    LazyStaggeredGridState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset)
}

@Composable
private fun StaggeredGrid(
    modifier: Modifier,
    state: LazyStaggeredGridState,
    padding: Insets,
    horizontal: Boolean,
    cells: GridCells,
    verticalItemSpacing: Dp,
    horizontalArrangement: HorizontalArrangement,
    verticalArrangement: VerticalArrangement,
    userScrollEnabled: Boolean,
    cacheWindow: LazyLayoutCacheWindow,
    reverseLayout: Boolean,
    content: LazyStaggeredGridScope.() -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current.isRtl
    val items = LazyIntervals().apply(content)
    val animationScope = rememberCoroutineScope()
    val itemScope = remember { LazyItemScope(animationScope) }
    val policy = StaggeredPolicy(
        state, items, padding, horizontal, cells, verticalItemSpacing, horizontalArrangement, verticalArrangement,
        cacheWindow, itemScope, reverseLayout,
    )
    val node = currentUiScope.obtainLayout(if (horizontal) "LazyHorizontalStaggeredGrid" else "LazyVerticalStaggeredGrid", policy)
    val mirror = if (horizontal) rtl != reverseLayout else reverseLayout
    state.drag.reverseHorizontal = horizontal && mirror
    state.drag.reverseVertical = !horizontal && mirror
    val input = if (userScrollEnabled) {
        modifier.then(object : ScrollElement {
            override val isHorizontal = horizontal
            override val horizontalReverse = horizontal && mirror
            override fun scrollBy(delta: Float) = state.scrollBy(delta)
            override fun scrollByConsuming(delta: Float) = state.scrollByConsuming(delta)
        }).scrollDrag(state.drag, horizontal)
    } else modifier
    node.modifier = input.clipToBounds()
    DisposableEffect(state, userScrollEnabled) { onDispose { state.stopFling() } }
    node.composeChildren {
        state.count = items.count
        for (index in policy.windowIndices(items)) {
            val interval = items.at(index)
            val local = index - interval.start
            val itemKeyValue = interval.key?.invoke(local)
            val itemKey = listOf(itemKeyValue != null, itemKeyValue ?: index)
            key(itemKey, interval.contentType?.invoke(local)) {
                Column {
                    holder.SaveableStateProvider(itemKey) {
                        LazyItemContent(interval, itemScope, local)
                    }
                }
            }
        }
    }
}

@Composable
fun LazyVerticalStaggeredGrid(
    columns: GridCells = GridCells.Fixed(2),
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: Insets = Insets.Zero,
    verticalItemSpacing: Dp = Dp.Zero,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyStaggeredGridScope.() -> Unit,
) = StaggeredGrid(
    modifier, state, contentPadding, false, columns, verticalItemSpacing, horizontalArrangement,
    VerticalArrangement.Top, userScrollEnabled, cacheWindow, reverseLayout, content,
)

@Composable
fun LazyHorizontalStaggeredGrid(
    rows: GridCells = GridCells.Fixed(2),
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: Insets = Insets.Zero,
    horizontalItemSpacing: Dp = Dp.Zero,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyStaggeredGridScope.() -> Unit,
) = StaggeredGrid(
    modifier, state, contentPadding, true, rows, horizontalItemSpacing, HorizontalArrangement.Start,
    verticalArrangement, userScrollEnabled, cacheWindow, reverseLayout, content,
)

private class StaggeredPolicy(
    private val state: LazyStaggeredGridState,
    private val items: LazyIntervals,
    private val padding: Insets,
    private val horizontal: Boolean,
    private val cells: GridCells,
    private val itemSpacing: Dp,
    private val horizontalArrangement: HorizontalArrangement,
    private val verticalArrangement: VerticalArrangement,
    private val cacheWindow: LazyLayoutCacheWindow,
    private val itemScope: LazyItemScope,
    private val reverseLayout: Boolean,
) : MeasurePolicy {
    private var windowStart = 0
    private var windowEnd = 0

    private fun updateCacheWindow(density: Density) {
        with(cacheWindow) {
            with(density) {
                val viewport = state.viewportMain.coerceAtLeast(1)
                state.cacheAheadPx = if (isNonScrollCachingEnabled || state.isScrolling) calculateAheadWindow(viewport) else 0
                state.cacheBehindPx = calculateBehindWindow(viewport)
            }
        }
    }

    @Composable
    fun windowIndices(items: LazyIntervals): List<Int> {
        state.version
        val density = LocalDensity.current
        val gap = with(density) { itemSpacing.toPx() }.roundToIntCompat()
        val arrangementGap = with(density) {
            (if (horizontal) verticalArrangement.spacing else horizontalArrangement.spacing).toPx()
        }.roundToIntCompat()
        val cross = state.viewportCross
        val lanes = cells.laneCount(density, cross, arrangementGap)
        state.laneCount = lanes
        state.spacing = gap
        state.estimate = (with(density) { 48.dp.toPx() }.roundToIntCompat() + gap).coerceAtLeast(1)
        updateCacheWindow(density)
        state.packer.configure(items.count, lanes, state.estimate, gap)
        state.applyPendingScrollRequest()
        state.applyPendingScroll()
        val range = state.window()
        windowStart = range.first
        windowEnd = range.last + 1
        return (windowStart until windowEnd).toList()
    }

    override fun measure(scope: MeasureScope, measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val insets = padding.toPx(scope.density)
        val left = insets.left.roundToIntCompat()
        val right = insets.right.roundToIntCompat()
        val top = insets.top.roundToIntCompat()
        val bottom = insets.bottom.roundToIntCompat()
        val viewportWidthPx = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - left - right).coerceAtLeast(0)
        } else {
            -1
        }
        val viewportHeightPx = if (constraints.hasBoundedHeight) {
            (constraints.maxHeight - top - bottom).coerceAtLeast(0)
        } else {
            -1
        }
        itemScope.updateViewport(viewportWidthPx, viewportHeightPx)
        val mainMax = if (horizontal) constraints.maxWidth else constraints.maxHeight
        val crossMax = if (horizontal) constraints.maxHeight else constraints.maxWidth
        val crossMin = if (horizontal) constraints.minWidth else constraints.minHeight
        val crossPadding = if (horizontal) top + bottom else left + right
        val crossContent = if (crossMax != Constraints.Infinity) (crossMax - crossPadding).coerceAtLeast(0)
        else (crossMin - crossPadding).coerceAtLeast(0)
        val crossGap = with(scope.density) {
            (if (horizontal) verticalArrangement.spacing else horizontalArrangement.spacing).toPx()
        }.roundToIntCompat()
        val mainPaddingPx = if (horizontal) left + right else top + bottom
        val computedLanes = cells.laneCount(scope.density, crossContent, crossGap).coerceAtLeast(1)
        if (computedLanes != state.laneCount) {
            state.laneCount = computedLanes
            state.version++
        }
        val lanes = computedLanes
        val laneSizes: IntArray = when (cells) {
            is GridCells.FixedSize -> {
                val cellPx = with(scope.density) { cells.size.toPx().roundToIntCompat() }.coerceAtLeast(1)
                if (cellPx >= crossContent) {
                    IntArray(1) { crossContent }
                } else {
                    IntArray(lanes) { cellPx }
                }
            }
            else -> {
                val distributable = (crossContent.toLong() - (lanes - 1L) * crossGap).coerceAtLeast(0)
                IntArray(lanes) { lane ->
                    (distributable * (lane + 1) / lanes - distributable * lane / lanes).toInt()
                }
            }
        }
        val lanePositions = if (horizontal) {
            verticalArrangement.arrange(crossContent, laneSizes, LayoutDirection.Ltr, scope.density)
        } else {
            horizontalArrangement.arrange(crossContent, laneSizes, LayoutDirection.Ltr, scope.density)
        }
        fun laneStart(lane: Int): Int = lanePositions.getOrElse(lane) {
            if (lane <= 0) 0 else crossContent
        }
        fun laneSize(lane: Int): Int = laneSizes.getOrElse(lane) { 0 }
        val composedStart = windowStart
        val main = if (mainMax == Constraints.Infinity) state.packer.total()
        else (mainMax - mainPaddingPx).coerceAtLeast(0)
        if (main > 0) {
            val measured = ArrayList<Placeable>(measurables.size)
            for (i in measurables.indices) {
                val index = composedStart + i
                val lane = state.packer.lane(index)
                val size = laneSize(lane)
                val childConstraints = if (horizontal) {
                    Constraints(0, Constraints.Infinity, size, size)
                } else {
                    Constraints(size, size, 0, Constraints.Infinity)
                }
                val placeable = measurables[i].measure(childConstraints)
                state.packer.update(index, if (horizontal) placeable.width else placeable.height)
                measured.add(placeable)
            }
            state.packer.ensureAll()
            val contentMain = state.packer.total()
            state.viewportMain = if (mainMax == Constraints.Infinity) contentMain else main
            state.viewportCross = if (crossMax == Constraints.Infinity) {
                var widest = 0
                for (p in measured) widest = max(widest, if (horizontal) p.height else p.width)
                widest
            } else (crossMax - crossPadding).coerceAtLeast(0)
            state.applyPendingScroll()
            updateCacheWindow(scope.density)
            val maxScroll = (contentMain - state.viewportMain).coerceAtLeast(0)
            if (state.scrollOffset > maxScroll) state.scrollOffset = maxScroll
            val scroll = state.scrollOffset
            val rtl = horizontal && scope.layoutDirection.isRtl
            val mirror = if (horizontal) rtl != reverseLayout else reverseLayout
            itemScope.updateScroll(scroll.toLong(), horizontal, mirror)
            state.updateVisible(scroll)
            state.contentSizePx = contentMain
            state.viewportSizePx = state.viewportMain
            val visible = ArrayList<LazyStaggeredGridItemInfo>()
            for (i in measured.indices) {
                val index = composedStart + i
                val size = if (horizontal) measured[i].width else measured[i].height
                val offset = state.packer.offset(index)
                if (offset < scroll + state.viewportMain && offset + size > scroll) {
                    val interval = items.at(index)
                    val lane = state.packer.lane(index)
                    val logical = offset - scroll
                    val physical = if (mirror) state.viewportMain - logical - size else logical
                    val viewportOffset = physical + (if (horizontal) left else top)
                    visible.add(
                        LazyStaggeredGridItemInfo(
                            index = index,
                            lane = lane,
                            offset = viewportOffset,
                            size = size,
                            key = interval.key?.invoke(index - interval.start),
                            contentType = interval.contentType?.invoke(index - interval.start),
                            mainAxisSize = size,
                            crossAxisSize = laneSize(lane),
                        ),
                    )
                }
            }
            val width = constraints.constrainWidth((if (horizontal) state.viewportMain else state.viewportCross) + left + right)
            val height = constraints.constrainHeight((if (horizontal) state.viewportCross else state.viewportMain) + top + bottom)
            state.layoutInfo = LazyStaggeredGridLayoutInfo(
                visibleItems = visible,
                totalItemsCount = state.count,
                lanes = computedLanes,
                viewportStartOffset = 0,
                viewportEndOffset = state.viewportMain,
                orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                reverseLayout = reverseLayout,
                viewportSize = IntSize(width, height),
                mainAxisSize = state.viewportMain,
                crossAxisSize = state.viewportCross,
                beforeContentPadding = if (horizontal) left else top,
                afterContentPadding = if (horizontal) right else bottom,
                mainAxisItemSpacing = state.spacing,
            )
            val desired = state.window()
            if (desired.first != composedStart || desired.last + 1 != windowEnd) {
                windowStart = desired.first
                windowEnd = desired.last + 1
                state.version++
            }
            return scope.layout(width, height) { x, y ->
                for (i in measured.indices) {
                    val index = composedStart + i
                    val p = measured[i]
                    val logical = state.packer.offset(index) - scroll
                    val mainSize = if (horizontal) p.width else p.height
                    val mainPos = if (mirror) state.viewportMain - logical - mainSize else logical
                    val lane = state.packer.lane(index)
                    val crossPos = if (!horizontal && scope.layoutDirection.isRtl) {
                        state.viewportCross - laneStart(lane) - p.width
                    } else {
                        laneStart(lane)
                    }
                    if (horizontal) {
                        p.place(x + left + mainPos, y + top + crossPos)
                    } else {
                        p.place(x + left + crossPos, y + top + mainPos)
                    }
                }
            }
        }
        state.viewportMain = main
        state.viewportCross = crossContent
        state.contentSizePx = state.packer.total()
        state.viewportSizePx = main
        return scope.layout(
            constraints.constrainWidth((if (horizontal) main else crossContent) + left + right),
            constraints.constrainHeight((if (horizontal) crossContent else main) + top + bottom),
        )
    }
}
