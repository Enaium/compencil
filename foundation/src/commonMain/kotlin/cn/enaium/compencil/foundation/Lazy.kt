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
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.*
import cn.enaium.compencil.ui.key
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Information about one visible lazy-list item. */
data class LazyListItemInfo(
    val index: Int,
    val offset: Int,
    val size: Int,
    val key: Any?,
)

/** The measured viewport and visible items of a [LazyColumn]. */
data class LazyListLayoutInfo(
    val visibleItems: List<LazyListItemInfo> = emptyList(),
    val totalItemsCount: Int = 0,
    val viewportStartOffset: Int = 0,
    val viewportEndOffset: Int = 0,
)

/** Measured extents of the last window. Unknown lines use its average stride. */
private class LineSizes(val start: Int, sizes: IntArray, val spacing: Int) {
    private val prefix = LongArray(sizes.size + 1)
    init {
        for (i in sizes.indices) prefix[i + 1] = prefix[i] + (sizes[i].toLong() + spacing).coerceAtLeast(0)
    }
    val average = (prefix.last() / sizes.size.coerceAtLeast(1)).coerceAtLeast(1)
    fun position(line: Int): Long {
        val measured = (line - start).coerceIn(0, prefix.lastIndex)
        return (line - measured) * average + prefix[measured]
    }
}

class LazyListState(
    firstVisibleItemIndex: Int = 0,
    firstVisibleItemScrollOffset: Int = 0,
) {
    var firstVisibleItemIndex by mutableStateOf(firstVisibleItemIndex.coerceAtLeast(0))
        private set
    var firstVisibleItemScrollOffset by mutableStateOf(firstVisibleItemScrollOffset.coerceAtLeast(0))
        private set
    var viewportHeight by mutableStateOf(0)
        internal set
    var viewportWidth by mutableStateOf(0)
        internal set
    var layoutInfo by mutableStateOf(LazyListLayoutInfo())
        internal set

    internal var version by mutableStateOf(0)
    internal var count = 0
    internal val isScrolling: Boolean get() = drag.isActive
    internal var viewport = 0
    internal var spacing = 0
    internal var estimate = 48
    internal var backward = false
    internal val drag = ScrollDrag(::consume)
    private var sizes: LineSizes? = null
    private var awaitingAnchorMeasurement = true
    private var pinEnd = false
    private var fraction = 0f
    private var forward by mutableStateOf(false)
    val canScrollForward: Boolean get() = forward
    val canScrollBackward: Boolean get() = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

    internal fun position(line: Int): Long = sizes?.position(line) ?: line.toLong() * estimate
    private fun maximum(): Long = (position(count) - (if (count > 0) spacing else 0) - viewport).coerceAtLeast(0)
    private fun current(): Long = position(firstVisibleItemIndex) + firstVisibleItemScrollOffset

    internal fun lineAt(pixel: Long): Int {
        var lo = 0
        var hi = (count - 1).coerceAtLeast(0)
        while (lo < hi) {
            val mid = lo + ((hi - lo + 1L) / 2).toInt()
            if (position(mid) <= pixel) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun moveTo(pixel: Long) {
        val max = maximum()
        val target = pixel.coerceIn(0, max)
        val index = if (max == 0L) 0 else lineAt(target)
        firstVisibleItemIndex = index
        firstVisibleItemScrollOffset = (target - position(index)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        forward = target < max
    }

    internal fun forgetSizes() {
        sizes = null
        awaitingAnchorMeasurement = true
    }

    internal fun windowOrigin(index: Int): Long {
        val offset = firstVisibleItemScrollOffset.toLong()
        val stride = (position(index + 1) - position(index)).coerceAtLeast(1)
        return position(index) + if (awaitingAnchorMeasurement) minOf(offset, stride - 1) else offset
    }

    internal fun prepareAnchor() {
        if (!awaitingAnchorMeasurement) {
            normalize()
        } else if (count == 0) {
            placeAt(0, 0)
        } else if (firstVisibleItemIndex >= count) {
            placeAt(count - 1, 0)
            pinEnd = true
        }
    }
    internal fun finishEndAdjustment() { pinEnd = false }

    internal fun placeAt(index: Int, offset: Int) {
        firstVisibleItemIndex = index.coerceAtLeast(0)
        firstVisibleItemScrollOffset = offset.coerceAtLeast(0)
    }

    internal fun updateSizes(start: Int, sizes: IntArray) {
        this.sizes = if (sizes.isEmpty()) null else LineSizes(start, sizes, spacing)
        awaitingAnchorMeasurement = false
        normalize()
    }

    private fun normalize() {
        val target = if (count == 0) 0L else current()
        if (target > maximum()) pinEnd = true
        moveTo(if (pinEnd) maximum() else target)
    }

    fun stopFling() = drag.stop()

    fun scrollToItem(index: Int, scrollOffset: Int = 0) {
        stopFling()
        fraction = 0f
        pinEnd = false
        backward = index < firstVisibleItemIndex
        awaitingAnchorMeasurement = true
        placeAt(if (count > 0) index.coerceAtMost(count - 1) else index, scrollOffset)
    }

    fun scrollBy(delta: Float) { scrollByConsuming(delta) }

    internal fun scrollByConsuming(delta: Float): Float {
        stopFling()
        return consume(delta)
    }

    private fun consume(delta: Float): Float {
        if (!delta.isFinite() || count == 0) return 0f
        if (awaitingAnchorMeasurement) {
            normalize()
            awaitingAnchorMeasurement = false
        }
        val old = current()
        val amount = delta.toDouble() + fraction
        val target = old + amount.toLong().coerceIn(-old, maximum() - old)
        pinEnd = delta > 0 && target == maximum()
        backward = delta < 0f
        moveTo(target)
        if ((delta > 0 && target == maximum()) || (delta < 0 && target == 0L)) {
            val consumed = (target - old).toFloat() - fraction
            fraction = 0f
            return if (delta > 0f) consumed.coerceIn(0f, delta) else consumed.coerceIn(delta, 0f)
        }
        fraction = (amount - amount.toLong()).toFloat()
        return delta
    }
}

private val LazyListStateSaver = Saver<LazyListState, List<Any?>>(
    save = { listOf(it.firstVisibleItemIndex, it.firstVisibleItemScrollOffset) },
    restore = { saved ->
        LazyListState(
            (saved.getOrNull(0) as? Number)?.toInt() ?: 0,
            (saved.getOrNull(1) as? Number)?.toInt() ?: 0,
        )
    },
)

@Composable
fun rememberLazyListState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
): LazyListState = rememberSaveable(
    initialFirstVisibleItemIndex,
    initialFirstVisibleItemScrollOffset,
    saver = LazyListStateSaver,
) {
    LazyListState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset)
}

/** The scope used to describe items inside a [LazyColumn]. */
interface LazyListScope {

    fun item(
        key: Any? = null,
        contentType: Any? = null,
        content: @Composable LazyItemScope.() -> Unit,
    )

    fun items(
        count: Int,
        key: ((index: Int) -> Any?)? = null,
        contentType: ((index: Int) -> Any?)? = null,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    )

    fun <T> items(
        items: List<T>,
        key: ((item: T) -> Any?)? = null,
        contentType: ((item: T) -> Any?)? = null,
        itemContent: @Composable LazyItemScope.(item: T) -> Unit,
    )
}

/** Receiver available inside a lazy item's content. */
class LazyItemScope internal constructor(
    private val animationScope: CoroutineScope? = null,
) {

    internal var viewportWidthPx: Int = -1
    internal var viewportHeightPx: Int = -1
    private var scrollOffsetPx: Long = 0L
    private var scrollHorizontal: Boolean = false
    private var scrollReversed: Boolean = false

    internal fun updateViewport(width: Int, height: Int) {
        viewportWidthPx = width
        viewportHeightPx = height
    }

    internal fun updateScroll(offsetPx: Long, horizontal: Boolean, reversed: Boolean) {
        scrollOffsetPx = offsetPx
        scrollHorizontal = horizontal
        scrollReversed = reversed
    }

    private fun normalizeScroll(bounds: Rect): Rect {
        if (scrollOffsetPx == 0L) return bounds
        val delta = if (scrollHorizontal && scrollReversed) -scrollOffsetPx.toFloat() else scrollOffsetPx.toFloat()
        return if (scrollHorizontal) {
            Rect(bounds.left + delta, bounds.top, bounds.right + delta, bounds.bottom)
        } else {
            Rect(bounds.left, bounds.top + delta, bounds.right, bounds.bottom + delta)
        }
    }

    /** Fills the lazy layout's viewport size, scaled by [fraction]. */
    fun Modifier.fillParentMaxSize(fraction: Float = 1f): Modifier =
        then(FillParentMaxElement(this@LazyItemScope, fraction, horizontal = true, vertical = true))

    /** Fills the lazy layout's viewport width, scaled by [fraction]. */
    fun Modifier.fillParentMaxWidth(fraction: Float = 1f): Modifier =
        then(FillParentMaxElement(this@LazyItemScope, fraction, horizontal = true, vertical = false))

    /** Fills the lazy layout's viewport height, scaled by [fraction]. */
    fun Modifier.fillParentMaxHeight(fraction: Float = 1f): Modifier =
        then(FillParentMaxElement(this@LazyItemScope, fraction, horizontal = false, vertical = true))

    /**
     * Fades and scales the item when its logical placed bounds (normalized for
     * lazy scroll offset) change between layout passes. State is remembered for
     * the lifetime of the item's composition and its job is cancelled when the
     * item leaves composition.
     */
    @Composable
    fun Modifier.animateItem(): Modifier {
        val animation = remember { LazyItemAnimationState() }
        DisposableEffect(animation) {
            onDispose { animation.cancel() }
        }
        val tracked = then(OnPlacedElement { bounds ->
            val normalized = normalizeScroll(bounds)
            val previous = animation.lastBounds
            if (previous != null && previous != normalized) {
                launchAnimation(animation)
            }
            animation.lastBounds = normalized
        })
        return tracked.then(GraphicsLayerElement(block = {
            val progress = animation.progress.value
            if (progress < 1f) {
                alpha *= 0.4f + 0.6f * progress
                val scale = 0.92f + 0.08f * progress
                scaleX *= scale
                scaleY *= scale
            }
        }))
    }

    private fun launchAnimation(animation: LazyItemAnimationState) {
        val scope = animationScope ?: return
        animation.job?.cancel()
        animation.progress.value = 0f
        animation.job = scope.launch {
            val start = withFrameNanos { it }
            val durationNanos = 160_000_000L
            while (isActive) {
                val elapsed = withFrameNanos { it } - start
                val fraction = (elapsed.toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
                animation.progress.value = fraction
                if (fraction >= 1f) break
            }
            animation.job = null
        }
    }
}

private class LazyItemAnimationState {
    val progress = mutableStateOf(1f)
    var job: Job? = null
    var lastBounds: Rect? = null

    fun cancel() {
        job?.cancel()
        job = null
    }
}

internal class FillParentMaxElement(
    private val itemScope: LazyItemScope,
    private val fraction: Float,
    private val horizontal: Boolean,
    private val vertical: Boolean,
) : LayoutModifier {

    private fun targetWidth(constraints: Constraints): Int? {
        if (!horizontal) return null
        if (itemScope.viewportWidthPx >= 0) {
            return (itemScope.viewportWidthPx * fraction).roundToIntCompat().coerceAtLeast(0)
        }
        if (constraints.hasBoundedWidth) {
            return (constraints.maxWidth * fraction).roundToIntCompat()
                .coerceIn(constraints.minWidth, constraints.maxWidth)
        }
        return null
    }

    private fun targetHeight(constraints: Constraints): Int? {
        if (!vertical) return null
        if (itemScope.viewportHeightPx >= 0) {
            return (itemScope.viewportHeightPx * fraction).roundToIntCompat().coerceAtLeast(0)
        }
        if (constraints.hasBoundedHeight) {
            return (constraints.maxHeight * fraction).roundToIntCompat()
                .coerceIn(constraints.minHeight, constraints.maxHeight)
        }
        return null
    }

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val width = targetWidth(constraints)
        val height = targetHeight(constraints)
        val inner = Constraints(
            minWidth = width ?: constraints.minWidth,
            maxWidth = width ?: constraints.maxWidth,
            minHeight = height ?: constraints.minHeight,
            maxHeight = height ?: constraints.maxHeight,
        )
        val placeable = measurable.measure(inner)
        return scope.layout(placeable.width, placeable.height) { originX, originY ->
            placeable.place(originX, originY)
        }
    }
}

internal class LazyInterval(
    val start: Int,
    val end: Int,
    val key: ((Int) -> Any?)?,
    val contentType: ((Int) -> Any?)?,
    val span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)?,
    val content: @Composable LazyItemScope.(Int) -> Unit,
)

internal class LazyIntervals : LazyGridScope {
    private val intervals = ArrayList<LazyInterval>()
    var count = 0
        private set
    var hasSpans = false
        private set

    fun at(index: Int): LazyInterval {
        var lo = 0
        var hi = intervals.lastIndex
        while (lo < hi) {
            val mid = lo + (hi - lo) / 2
            if (index < intervals[mid].end) hi = mid else lo = mid + 1
        }
        return intervals[lo]
    }

    private fun add(
        size: Int,
        key: ((Int) -> Any?)?,
        contentType: ((Int) -> Any?)?,
        span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)?,
        content: @Composable LazyItemScope.(Int) -> Unit,
    ) {
        require(size in 0..(Int.MAX_VALUE - count)) { "Invalid lazy item count: $size" }
        if (size == 0) return
        intervals.add(LazyInterval(count, count + size, key, contentType, span, content))
        count += size
        hasSpans = hasSpans || span != null
    }

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) =
        add(1, key?.let { { _ -> it } }, contentType?.let { { _ -> it } }, null) { content() }

    override fun items(count: Int, key: ((Int) -> Any?)?, contentType: ((Int) -> Any?)?,
                       itemContent: @Composable LazyItemScope.(Int) -> Unit) =
        add(count, key, contentType, null, itemContent)

    private fun <T> List<T>.indexed(selector: ((T) -> Any?)?): ((Int) -> Any?)? =
        selector?.let { select -> { i -> select(this[i]) } }

    override fun <T> items(items: List<T>, key: ((T) -> Any?)?, contentType: ((T) -> Any?)?,
                           itemContent: @Composable LazyItemScope.(T) -> Unit) =
        add(items.size, items.indexed(key), items.indexed(contentType), null) { itemContent(items[it]) }

    override fun item(key: Any?, span: LazyGridItemSpanScope.() -> GridItemSpan, contentType: Any?,
                      content: @Composable LazyItemScope.() -> Unit) =
        add(1, key?.let { { _ -> it } }, contentType?.let { { _ -> it } }, { span() }) { content() }

    override fun items(count: Int, key: ((Int) -> Any?)?, span: LazyGridItemSpanScope.(Int) -> GridItemSpan,
                       contentType: ((Int) -> Any?)?, itemContent: @Composable LazyItemScope.(Int) -> Unit) =
        add(count, key, contentType, span, itemContent)

    override fun <T> items(items: List<T>, key: ((T) -> Any?)?, span: LazyGridItemSpanScope.(T) -> GridItemSpan,
                           contentType: ((T) -> Any?)?, itemContent: @Composable LazyItemScope.(T) -> Unit) =
        add(items.size, items.indexed(key), items.indexed(contentType), { span(items[it]) }) { itemContent(items[it]) }
}

@Composable
fun LazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: Insets = Insets.Zero,
    horizontalAlignment: Alignment = Alignment.CenterStart,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    content: LazyListScope.() -> Unit,
) = LazyLayout(modifier, state, contentPadding, false, horizontalAlignment, verticalArrangement,
    HorizontalArrangement.Start, userScrollEnabled, LazyIntervals().apply(content), cacheWindow = cacheWindow)

@Composable
fun LazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: Insets = Insets.Zero,
    verticalAlignment: Alignment = Alignment.CenterStart,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    content: LazyListScope.() -> Unit,
) = LazyLayout(modifier, state, contentPadding, true, verticalAlignment, VerticalArrangement.Top,
    horizontalArrangement, userScrollEnabled, LazyIntervals().apply(content), cacheWindow = cacheWindow)

private data class Window(val start: Int, val end: Int)
private data class Cell(val index: Int, val line: Int, val lane: Int, val span: Int, val key: Any?)

@Composable
internal fun LazyLayout(
    modifier: Modifier, state: LazyListState, padding: Insets, horizontal: Boolean, alignment: Alignment,
    verticalArrangement: VerticalArrangement, horizontalArrangement: HorizontalArrangement, enabled: Boolean,
    items: LazyIntervals, cells: GridCells? = null, grid: LazyGridState? = null,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
) {
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current.isRtl
    val animationScope = rememberCoroutineScope()
    val itemScope = remember { LazyItemScope(animationScope) }
    val policy = LazyPolicy(state, padding, horizontal, alignment, verticalArrangement, horizontalArrangement, items, cells, grid, cacheWindow, itemScope)
    val node = currentUiScope.obtainLayout(if (horizontal) "LazyRow" else "LazyColumn", policy)
    currentUiScope.composition.enableNodeRecycling()
    val input = if (enabled) modifier.then(object : ScrollElement {
        override val isHorizontal = horizontal
        override val horizontalReverse = horizontal && rtl
        override fun scrollBy(delta: Float) = state.scrollBy(delta)
        override fun scrollByConsuming(delta: Float) = state.scrollByConsuming(delta)
    }).scrollDrag(state.drag, horizontal) else modifier
    node.modifier = input.clipToBounds()
    DisposableEffect(state, enabled) { onDispose { state.stopFling() } }
    node.composeChildren {
        for (cell in policy.windowCells()) {
            val itemKey = listOf(cell.key != null, cell.key ?: cell.index)
            val interval = items.at(cell.index)
            val local = cell.index - interval.start
            key(itemKey, interval.contentType?.invoke(local)) {
                Column {
                    holder.SaveableStateProvider(itemKey) {
                        interval.content(itemScope, local)
                    }
                }
            }
        }
    }
}

private class LazyPolicy(
    val state: LazyListState, val padding: Insets, val horizontal: Boolean, val alignment: Alignment,
    val verticalArrangement: VerticalArrangement, val horizontalArrangement: HorizontalArrangement,
    val items: LazyIntervals, val gridCells: GridCells?, val grid: LazyGridState?,
    val cacheWindow: LazyLayoutCacheWindow,
    val itemScope: LazyItemScope,
) : MeasurePolicy {
    private var firstPass = true
    private var lanes = 1
    private var crossGap = 0
    private var window = Window(0, 0)
    private var cells = ArrayList<Cell>()
    private var densityValue: Density? = null

    private fun updateCacheWindow(): Pair<Int, Int> {
        val viewport = state.viewport.coerceAtLeast(1)
        val density = densityValue ?: return 0 to 0
        return with(cacheWindow) {
            with(density) {
                val ahead = if (isNonScrollCachingEnabled || state.isScrolling) calculateAheadWindow(viewport) else 0
                ahead to calculateBehindWindow(viewport)
            }
        }
    }

    private fun window(): Window {
        if (state.count == 0) return Window(0, 0)
        val first = state.firstVisibleItemIndex.coerceIn(0, state.count - 1)
        val top = state.windowOrigin(first)
        val viewport = state.viewport.coerceAtLeast(1)
        val last = state.lineAt(top + viewport - 1)
        val format = updateCacheWindow()
        val start = if (state.backward) maxOf(state.lineAt(top - format.second), 0) else first
        val end = if (state.backward) last else state.lineAt(top + viewport + format.first - 1)
        return Window(start, end + 1)
    }

    private fun restoreAnchor() {
        val anchor = grid?.layoutInfo?.visibleItems?.firstOrNull()?.let { it.index to it.key }
            ?: state.layoutInfo.visibleItems.firstOrNull()?.let { it.index to it.key } ?: return
        val (index, key) = anchor
        if (key == null || index != (grid?.firstVisibleItemIndex ?: state.firstVisibleItemIndex) || index !in 0 until items.count) return
        fun matches(i: Int): Boolean {
            val interval = items.at(i)
            return interval.key?.invoke(i - interval.start) == key
        }
        if (matches(index)) return
        // Search around the retained window. An index jump never searches the dataset for a key.
        val radius = maxOf(16, grid?.layoutInfo?.visibleItems?.size ?: state.layoutInfo.visibleItems.size)
        val end = minOf(items.count.toLong(), index.toLong() + radius + 1).toInt()
        val found = ((index - radius).coerceAtLeast(0) until end).firstOrNull(::matches) ?: return
        if (grid == null) state.placeAt(found, state.firstVisibleItemScrollOffset)
        else grid.scrollToItem(found, state.firstVisibleItemScrollOffset)
    }

    @Composable
    fun windowCells(): List<Cell> {
        state.version
        val density = LocalDensity.current
        densityValue = density
        val mainGap = with(density) { (if (horizontal) horizontalArrangement.spacing else verticalArrangement.spacing).toPx() }.roundToIntCompat()
        crossGap = with(density) { (if (horizontal) verticalArrangement.spacing else horizontalArrangement.spacing).toPx() }.roundToIntCompat()
        val cross = if (horizontal) state.viewportHeight else state.viewportWidth
        val newLanes = when (gridCells) {
            is GridCells.Fixed -> gridCells.count
            is GridCells.Adaptive -> {
                val min = with(density) { gridCells.minSize.toPx() }.roundToIntCompat().coerceAtLeast(1)
                ((cross.toLong() + crossGap) / (min.toLong() + crossGap).coerceAtLeast(1)).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
            }
            null -> 1
        }
        if (firstPass || lanes != newLanes) {
            if (firstPass) restoreAnchor()
            state.forgetSizes()
            firstPass = false
        }
        lanes = newLanes
        state.spacing = mainGap
        state.estimate = (with(density) { 48.dp.toPx() }.roundToIntCompat() + mainGap).coerceAtLeast(1)
        val lines = remember(items, lanes) { GridLines(items, lanes) }
        if (items.hasSpans) {
            DisposableEffect(lines) {
                val observer = lines.observeSpans()
                onDispose { observer.close() }
            }
        }
        val previousItem = grid?.firstVisibleItemIndex
        val regroup = lines.refresh()
        grid?.attach(lines, if (regroup) previousItem else null)
        state.count = lines.estimatedCount
        state.prepareAnchor()
        // Packing custom spans tightens the upper bound on the number of lines.
        var desired = window()
        while (true) {
            lines.start(desired.end)
            if (state.count == lines.estimatedCount) break
            state.count = lines.estimatedCount
            state.prepareAnchor()
            val next = window()
            if (next == desired) break
            desired = next
        }
        window = desired
        val result = ArrayList<Cell>()
        for (line in desired.start until desired.end) {
            var lane = 0
            for (index in lines.start(line) until lines.start(line + 1)) {
                val interval = items.at(index)
                val span = if (items.hasSpans) lines.span(index) else 1
                result.add(Cell(index, line, lane, span, interval.key?.invoke(index - interval.start)))
                lane += span
            }
        }
        cells = result
        return result
    }

    override fun measure(scope: MeasureScope, measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        densityValue = scope.density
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
        val mainPadding = if (horizontal) left + right else top + bottom
        val crossPadding = if (horizontal) top + bottom else left + right
        val mainMax = if (horizontal) constraints.maxWidth else constraints.maxHeight
        val crossMax = if (horizontal) constraints.maxHeight else constraints.maxWidth
        val crossMin = if (horizontal) constraints.minHeight else constraints.minWidth
        val crossBounded = crossMax != Constraints.Infinity
        // In an unbounded cross axis (for example a LazyRow inside a vertically
        // scrolling column) items must be measured with an unbounded cross-axis
        // maximum. The list then wraps to the tallest/widest item instead of
        // forcing every item to a zero-sized viewport.
        val crossContent = if (crossBounded) (crossMax - crossPadding).coerceAtLeast(0)
        else (crossMin - crossPadding).coerceAtLeast(0)
        val crossLimit = if (grid == null && !crossBounded) Constraints.Infinity else crossContent
        val distributable = (crossContent.toLong() - (lanes - 1L) * crossGap).coerceAtLeast(0)
        fun laneStart(lane: Int): Int = (distributable * lane / lanes + lane.toLong() * crossGap).toInt()
        val sizes = IntArray(window.end - window.start)
        var itemCross = 0
        val placeables = measurables.mapIndexed { i, measurable ->
            val cell = cells[i]
            val cellCross = (laneStart(cell.lane + cell.span) - laneStart(cell.lane) - crossGap).coerceAtLeast(0)
            val child = if (grid == null) {
                if (horizontal) Constraints(0, Constraints.Infinity, 0, crossLimit)
                else Constraints(0, crossLimit, 0, Constraints.Infinity)
            } else {
                val min = cellCross
                if (horizontal) Constraints(0, Constraints.Infinity, min, cellCross)
                else Constraints(min, cellCross, 0, Constraints.Infinity)
            }
            val p = measurable.measure(child)
            val line = cell.line - window.start
            sizes[line] = maxOf(sizes[line], if (horizontal) p.width else p.height)
            itemCross = maxOf(itemCross, if (horizontal) p.height else p.width)
            p
        }
        val used = (sizes.sumOf { it.toLong() } + (sizes.size - 1).coerceAtLeast(0).toLong() * state.spacing)
            .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        val main = if (mainMax == Constraints.Infinity) used else (mainMax - mainPadding).coerceAtLeast(0)
        val crossMinimum = (crossMin - crossPadding).coerceAtLeast(0)
        val cross = if (grid != null) crossContent else maxOf(itemCross, crossMinimum)
        state.viewport = main
        state.viewportWidth = if (horizontal) main else cross
        state.viewportHeight = if (horizontal) cross else main
        state.updateSizes(window.start, sizes)
        val rtl = horizontal && scope.layoutDirection.isRtl
        state.drag.reverseHorizontal = rtl
        val anchor = state.position(state.firstVisibleItemIndex) + state.firstVisibleItemScrollOffset
        itemScope.updateScroll(anchor, horizontal, rtl)
        val startOffset = (state.position(window.start) - anchor).toInt()
        val positions = if (used <= main && window.start == 0 && window.end == state.count) {
            val arranged = if (horizontal) horizontalArrangement.arrange(main, sizes, scope.layoutDirection, scope.density)
            else verticalArrangement.arrange(main, sizes, scope.layoutDirection, scope.density)
            if (horizontal && rtl) IntArray(arranged.size) { main - arranged[it] - sizes[it] } else arranged
        } else IntArray(sizes.size) { i -> (state.position(window.start + i) - state.position(window.start)).toInt() }
        val visible = ArrayList<LazyListItemInfo>()
        val gridVisible = if (grid != null) ArrayList<LazyGridItemInfo>() else null
        for (i in cells.indices) {
            val cell = cells[i]
            val n = cell.line - window.start
            val pos = positions[n] + startOffset
            if (pos < main && pos + sizes[n] > 0) {
                val offset = (if (horizontal) left else top) + pos
                if (cell.lane == 0) visible.add(LazyListItemInfo(cell.line, offset, sizes[n], cell.key))
                gridVisible?.add(LazyGridItemInfo(cell.index, if (horizontal) cell.lane else cell.line,
                    if (horizontal) cell.line else cell.lane, offset, sizes[n], cell.span, cell.key))
            }
        }
        state.layoutInfo = LazyListLayoutInfo(visible, state.count, 0, main)
        if (grid != null && gridVisible != null) grid.layoutInfo = LazyGridLayoutInfo(gridVisible, items.count,
            if (horizontal) state.count else lanes, 0, main, if (horizontal) lanes else state.count)
        if (window() != window) state.version++ else state.finishEndAdjustment()
        val width = constraints.constrainWidth((if (horizontal) main else cross) + left + right)
        val height = constraints.constrainHeight((if (horizontal) cross else main) + top + bottom)
        return scope.layout(width, height) { x, y ->
            for (i in cells.indices) {
                val cell = cells[i]
                val p = placeables[i]
                val line = cell.line - window.start
                val logicalMain = positions[line] + startOffset
                val mainPos = if (rtl) main - logicalMain - sizes[line] else logicalMain
                val crossPos = if (grid != null) {
                    if (!horizontal && scope.layoutDirection.isRtl) cross - laneStart(cell.lane) - p.width else laneStart(cell.lane)
                } else {
                    val aligned = alignment.align(IntSize(p.width, p.height),
                        if (horizontal) IntSize(p.width, cross) else IntSize(cross, p.height), scope.layoutDirection)
                    if (horizontal) aligned.y else aligned.x
                }
                p.place(x + left + (if (horizontal) mainPos else crossPos), y + top + (if (horizontal) crossPos else mainPos))
            }
        }
    }
}
