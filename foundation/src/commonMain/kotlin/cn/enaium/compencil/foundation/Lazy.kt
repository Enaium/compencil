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

import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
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
import kotlin.math.roundToLong

/** Information about one visible lazy-list item. */
data class LazyListItemInfo(
    val index: Int,
    val offset: Int,
    val size: Int,
    val key: Any?,
    val contentType: Any? = null,
    val mainAxisSize: Int = size,
    val crossAxisSize: Int = 0,
)

/**
 * The measured viewport and visible items of a [LazyColumn] or [LazyRow].
 * Offsets are in pixels from the viewport start (top/left in normal layout),
 * matching Compose's list layout info.
 */
data class LazyListLayoutInfo(
    val visibleItems: List<LazyListItemInfo> = emptyList(),
    val totalItemsCount: Int = 0,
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
    val visibleItemsInfo: List<LazyListItemInfo> get() = visibleItems
}

/** Measured extents of the last window. Unknown lines use its average stride. */
private class LineSizes(
    val start: Int,
    sizes: IntArray,
    val spacing: Int,
    viewport: Int,
    conservativeInitialWindow: Boolean = false,
    before: IntArray = IntArray(0),
) {
    val count: Int = sizes.size
    private val prefix = LongArray(sizes.size + 1)
    private val beforePrefix = LongArray(before.size + 1)
    private val average: Long
    private val largest: Long
    init {
        var largestSize = 0L
        for (i in sizes.indices) {
            val size = sizes[i].toLong()
            prefix[i + 1] = prefix[i] + (size + spacing).coerceAtLeast(0)
            if (size > largestSize) largestSize = size
        }
        for (i in before.indices) {
            beforePrefix[i + 1] = beforePrefix[i] + (before[i].toLong() + spacing).coerceAtLeast(0)
        }
        largest = largestSize
        average = (prefix[sizes.size] / sizes.size.coerceAtLeast(1)).coerceAtLeast(1)
    }
    // With only one measured line (commonly a short page header) extrapolating
    // that height composes far more items than fit, and every extra item is
    // immediately discarded once measured. Start with a half-viewport stride and
    // let the next measured pass refine it.
    private val beforeCount = beforePrefix.lastIndex
    private val earliestLine = start - beforeCount
    private val startPosition = earliestLine.toLong() * average + beforePrefix[beforeCount]
    private val unmeasuredStride = if (sizes.size <= 1) {
        // A single measured line is usually a page header or section label. Its
        // height says nothing about the items below it, so keep the initial
        // estimate conservative and let the next layout pass measure real items
        // instead of composing an entire page off-screen.
        maxOf(
            average,
            largest * 3L / 2L,
            if (conservativeInitialWindow) (viewport / 2).toLong() else (viewport / 32).toLong(),
            1L,
        )
    } else {
        maxOf(
            average,
            largest * 3L / 2L,
            (viewport / 32).toLong(),
            1L,
        )
    }
    fun stride(line: Int): Long = position(line + 1) - position(line)

    fun matches(sizes: List<Int>, spacing: Int): Boolean {
        if (this.spacing != spacing || count != sizes.size) return false
        for (index in 0 until count) {
            val size = (prefix[index + 1] - prefix[index]).toInt() - spacing
            if (size != sizes[index]) return false
        }
        return true
    }

    fun position(line: Int): Long {
        val relative = line - start
        val measuredLines = prefix.lastIndex
        if (relative < 0) {
            if (line < earliestLine) return line.toLong() * average
            val delta = line - earliestLine
            return earliestLine.toLong() * average +
                (beforePrefix[beforeCount] - beforePrefix[beforeCount - delta])
        }
        if (relative >= measuredLines) {
            val lastBase = startPosition + prefix[measuredLines]
            return lastBase + (relative - measuredLines) * unmeasuredStride
        }
        return startPosition + prefix[relative]
    }

}

class LazyListState(
    firstVisibleItemIndex: Int = 0,
    firstVisibleItemScrollOffset: Int = 0,
) : ScrollableState {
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
    internal var contentSizePx by mutableStateOf(0)
    internal var viewportSizePx by mutableStateOf(0)

    internal var version by mutableStateOf(0)
    internal var count = 0
        set(value) {
            if (field != value) {
                field = value
                measuredSizes.clear()
            }
        }
    private val measuredSizes = LinkedHashMap<Int, Int>()
    internal val isScrolling: Boolean get() = drag.isActive

    /** Whether a user drag, fling, or animation is currently moving this list. */
    override val isScrollInProgress: Boolean get() = isScrolling || animating
    internal var viewport = 0
    internal var spacing = 0
    internal var estimate = 48
    internal var backward = false
    internal var hasScrolled = false
    private var animationGeneration = 0L
    private var animating by mutableStateOf(false)
    internal val drag = ScrollDrag(::consume) { animationGeneration++ }
    private var sizes: LineSizes? = null
    private var sizesCount: Int = -1
    private var awaitingAnchorMeasurement = true
    private var pinEnd = false
    private var fraction = 0f
    private var forward by mutableStateOf(false)
    private var pendingRequest by mutableStateOf<Pair<Int, Int>?>(null)
    val canScrollForward: Boolean get() = forward
    val canScrollBackward: Boolean get() = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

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
        measuredSizes.clear()
    }

    private fun rememberSize(index: Int, size: Int) {
        val existing = measuredSizes[index]
        if (existing == size) return
        if (existing != null) measuredSizes.remove(index)
        measuredSizes[index] = size
        if (measuredSizes.size > 2048) {
            val iterator = measuredSizes.entries.iterator()
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            }
        }
    }

    internal fun windowOrigin(index: Int): Long {
        val offset = firstVisibleItemScrollOffset.toLong()
        val stride = (position(index + 1) - position(index)).coerceAtLeast(1)
        return position(index) + if (awaitingAnchorMeasurement) minOf(offset, stride - 1) else offset
    }

    internal fun prepareAnchor() {
        if (count == 0) {
            placeAt(0, 0)
        } else if (firstVisibleItemIndex >= count) {
            placeAt(count - 1, 0)
            pinEnd = true
        } else if (!awaitingAnchorMeasurement && pinEnd) {
            normalize()
        }
    }
    internal fun finishEndAdjustment() { pinEnd = false }

    internal fun measuredSizeAt(index: Int): Int? = measuredSizes[index]

    internal fun placeAt(index: Int, offset: Int) {
        firstVisibleItemIndex = index.coerceAtLeast(0)
        firstVisibleItemScrollOffset = offset.coerceAtLeast(0)
    }

    internal fun hasReusableSizes(count: Int, spacing: Int): Boolean =
        sizes?.let { it.spacing == spacing && this.count == count } == true

    internal fun updateSizesList(start: Int, sizes: List<Int>, conservativeInitialWindow: Boolean = false) {
        val cached = this.sizes
        val awaiting = awaitingAnchorMeasurement
        if (!awaiting && !pinEnd && cached != null && sizesCount == count &&
            cached.start == start && cached.matches(sizes, spacing)
        ) {
            // Same measured window and values: reuse the prefix sum and cached
            // previous-line array instead of rebuilding them every scroll frame.
            var relative = firstVisibleItemIndex - start
            if (relative in sizes.indices) {
                var offset = firstVisibleItemScrollOffset
                var advance = false
                while (relative < sizes.size) {
                    val stride = (sizes[relative] + spacing).coerceAtLeast(0)
                    if (offset < stride) break
                    offset -= stride
                    relative++
                    advance = true
                }
                if (relative < sizes.size) {
                    if (advance) placeAt(start + relative, offset)
                } else {
                    normalize()
                }
            }
            return
        }
        updateSizes(start, sizes.toIntArray(), conservativeInitialWindow)
    }

    internal fun updateSizes(start: Int, sizes: IntArray, conservativeInitialWindow: Boolean = false) {
        val awaiting = awaitingAnchorMeasurement
        val previous = this.sizes
        val cachedFirst = measuredSizes.containsKey(firstVisibleItemIndex)
        if (sizes.isNotEmpty()) {
            for (index in sizes.indices) rememberSize(start + index, sizes[index])
        }
        sizesCount = if (sizes.isEmpty()) -1 else count
        this.sizes = if (sizes.isEmpty()) {
            null
        } else {
            val before = IntArray(64)
            var beforeCount = 0
            var index = start - 1
            while (index >= 0 && beforeCount < before.size) {
                val size = measuredSizes[index] ?: break
                before[beforeCount++] = size
                index--
            }
            LineSizes(
                start, sizes, spacing, viewport, conservativeInitialWindow,
                if (beforeCount == 0) IntArray(0) else before.copyOf(beforeCount),
            )
        }
        awaitingAnchorMeasurement = false
        if (count == 0) {
            placeAt(0, 0)
            return
        }
        if (firstVisibleItemIndex >= count) {
            placeAt(count - 1, 0)
            pinEnd = true
        }
        if (awaiting || pinEnd) {
            normalize()
            return
        }
        // A normal measure pass must keep the item anchor stable. Recomputing
        // an absolute target from the new window average would multiply the
        // index by the changed average and make fast flings snap backwards.
        if (!cachedFirst && previous != null) {
            val index = firstVisibleItemIndex
            if (index in start until start + sizes.size) {
                val estimated = previous.stride(index)
                val actual = sizes[index - start].toLong() + spacing
                val corrected = firstVisibleItemScrollOffset + actual - estimated
                if (corrected in 0 until (sizes[index - start].toLong() + spacing)) {
                    placeAt(index, corrected.toInt())
                }
            }
        }
        preserveAnchor(start, sizes)
    }

    private fun preserveAnchor(start: Int, sizes: IntArray) {
        if (sizes.isEmpty()) return
        val index = firstVisibleItemIndex
        if (index < start || index >= start + sizes.size) return
        var relative = index - start
        var offset = firstVisibleItemScrollOffset
        var advance = false
        while (relative < sizes.size) {
            val stride = (sizes[relative] + spacing).coerceAtLeast(0)
            if (offset < stride) break
            offset -= stride
            relative++
            advance = true
        }
        if (relative < sizes.size) {
            if (advance) placeAt(start + relative, offset)
        } else {
            normalize()
        }
    }

    private fun normalize() {
        val target = if (count == 0) 0L else current()
        if (target > maximum()) pinEnd = true
        moveTo(if (pinEnd) maximum() else target)
    }

    fun stopFling() {
        drag.stop()
        animationGeneration++
    }

    fun scrollToItem(index: Int, scrollOffset: Int = 0) {
        stopFling()
        fraction = 0f
        pinEnd = false
        hasScrolled = true
        backward = index < firstVisibleItemIndex
        awaitingAnchorMeasurement = true
        placeAt(if (count > 0) index.coerceAtMost(count - 1) else index, scrollOffset)
    }

    /**
     * Requests a scroll to [index] during the next measure pass. Use this from
     * composition; prefer [scrollToItem] or [animateScrollToItem] in coroutines.
     */
    fun requestScrollToItem(index: Int, scrollOffset: Int = 0) {
        pendingRequest = index to scrollOffset.coerceAtLeast(0)
    }

    internal fun applyPendingScrollRequest() {
        val request = pendingRequest ?: return
        pendingRequest = null
        scrollToItem(request.first, request.second)
    }

    /** Smoothly scrolls by [delta] pixels and returns the consumed pixel delta. */
    suspend fun animateScrollBy(delta: Float): Float {
        if (!delta.isFinite() || count == 0) return 0f
        stopFling()
        val generation = animationGeneration
        if (awaitingAnchorMeasurement) {
            normalize()
            awaitingAnchorMeasurement = false
        }
        val start = current()
        val target = (start + delta.toDouble()).roundToLong().coerceIn(0L, maximum())
        if (start == target) return 0f
        hasScrolled = true
        pinEnd = false
        backward = target < start
        animating = true
        try {
            animateScrollPixels(
                start = start,
                durationNanos = scrollAnimationDurationNanos(target - start),
                interrupted = { drag.isActive || animationGeneration != generation },
                target = { target },
                apply = { moveTo(it) },
            )
        } finally {
            animating = false
        }
        if (!drag.isActive && animationGeneration == generation) moveTo(target)
        return (current() - start).toFloat()
    }

    /** Smoothly scrolls to the item at [index] and aligns its start with [scrollOffset]. */
    suspend fun animateScrollToItem(
        index: Int,
        scrollOffset: Int = 0,
        animationSpec: AnimationSpec? = null,
    ) {
        if (count <= 0 || viewport <= 0 || sizes == null) {
            scrollToItem(index, scrollOffset)
            return
        }
        val targetIndex = index.coerceIn(0, count - 1)
        val targetOffset = scrollOffset.coerceAtLeast(0)
        if (animationSpec != null && animationSpec.durationMillis <= 0) {
            scrollToItem(targetIndex, targetOffset)
            return
        }
        stopFling()
        val generation = animationGeneration
        if (awaitingAnchorMeasurement) {
            normalize()
            awaitingAnchorMeasurement = false
        }
        fun targetPixel(): Long =
            (position(targetIndex) + targetOffset.toLong()).coerceIn(0L, maximum())
        val start = current()
        val initialTarget = targetPixel()
        if (start == initialTarget) {
            scrollToItem(targetIndex, targetOffset)
            return
        }
        hasScrolled = true
        pinEnd = false
        backward = initialTarget < start
        animating = true
        val durationNanos = animationSpec?.let { it.durationMillis.toLong() * 1_000_000L }
            ?: scrollAnimationDurationNanos(initialTarget - start)
        val ease: (Float) -> Float = if (animationSpec != null) {
            { fraction -> animationSpec.ease(fraction) }
        } else {
            { fraction ->
                val remaining = 1f - fraction
                1f - remaining * remaining * remaining
            }
        }
        try {
            animateScrollPixels(
                start = start,
                durationNanos = durationNanos,
                interrupted = { drag.isActive || animationGeneration != generation },
                target = { targetPixel() },
                apply = { pixel -> moveTo(pixel) },
                ease = ease,
            )
        } finally {
            animating = false
        }
        if (!drag.isActive && animationGeneration == generation) scrollToItem(targetIndex, targetOffset)
    }

    fun scrollBy(delta: Float) { scrollByConsuming(delta) }

    internal fun scrollByConsuming(delta: Float): Float {
        stopFling()
        return consume(delta)
    }

    /** Consumes a fling step without cancelling the active fling job. */
    internal fun consumeForFling(delta: Float): Float = consume(delta)

    private fun consume(delta: Float): Float {
        if (!delta.isFinite() || count == 0) return 0f
        hasScrolled = true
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

/** Shared item DSL for lazy list, grid, and staggered grid scopes. */
interface LazyItemsScope {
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

/** The scope used to describe items inside a [LazyColumn]. */
interface LazyListScope : LazyItemsScope {
    /** Adds a header that remains pinned at the viewport start while its section is visible. */
    fun stickyHeader(
        key: Any? = null,
        contentType: Any? = null,
        content: @Composable LazyItemScope.() -> Unit,
    ) = item(key, contentType, content)
}

/** Receiver available inside a lazy item's content. */
@Immutable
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
        val tracked = then(OnPlacedElement { coordinates ->
            val normalized = normalizeScroll(coordinates.boundsInRoot())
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

internal data class FillParentMaxElement(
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

@Immutable
internal class LazyInterval(
    val start: Int,
    val end: Int,
    val key: ((Int) -> Any?)?,
    val contentType: ((Int) -> Any?)?,
    val span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)?,
    val content: @Composable LazyItemScope.(Int) -> Unit,
    val sticky: Boolean = false,
) {
    private val keyTags = IntArray(128) { -1 }
    private val keyValues = arrayOfNulls<Any?>(128)
    private val keyNull = BooleanArray(128)
    private val typeTags = IntArray(128) { -1 }
    private val typeValues = arrayOfNulls<Any?>(128)
    private val typeNull = BooleanArray(128)

    fun keyAt(index: Int): Any? {
        val fn = key ?: return null
        val local = index - start
        val slot = local and 127
        if (keyTags[slot] == local) return if (keyNull[slot]) null else keyValues[slot]
        val value = fn(local)
        keyTags[slot] = local
        keyValues[slot] = value
        keyNull[slot] = value == null
        return value
    }

    fun contentTypeAt(index: Int): Any? {
        val fn = contentType ?: return null
        val local = index - start
        val slot = local and 127
        if (typeTags[slot] == local) return if (typeNull[slot]) null else typeValues[slot]
        val value = fn(local)
        typeTags[slot] = local
        typeValues[slot] = value
        typeNull[slot] = value == null
        return value
    }
}

internal class LazyIntervals : LazyListScope, LazyGridScope, LazyStaggeredGridScope {
    private val intervals = ArrayList<LazyInterval>()
    private val stickyIndices = ArrayList<Int>()
    var count = 0
        private set
    var hasSpans = false
        private set

    fun stickyAtOrBefore(index: Int): Int? {
        var result: Int? = null
        for (sticky in stickyIndices) {
            if (sticky <= index) result = sticky else break
        }
        return result
    }

    fun nextStickyAfter(index: Int): Int? = stickyIndices.firstOrNull { it > index }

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

    override fun stickyHeader(
        key: Any?,
        contentType: Any?,
        content: @Composable LazyItemScope.() -> Unit,
    ) {
        intervals.add(
            LazyInterval(
                start = count,
                end = count + 1,
                key = key?.let { { _ -> it } },
                contentType = contentType?.let { { _ -> it } },
                span = null,
                content = { content() },
                sticky = true,
            ),
        )
        stickyIndices.add(count)
        count++
    }

    override fun items(count: Int, key: ((Int) -> Any?)?, contentType: ((Int) -> Any?)?,
                       itemContent: @Composable LazyItemScope.(Int) -> Unit) =
        add(count, key, contentType, null, itemContent)

    private fun <T> List<T>.indexed(selector: ((T) -> Any?)?): ((Int) -> Any?)? =
        selector?.let { select -> { i -> select(this[i]) } }

    override fun <T> items(items: List<T>, key: ((T) -> Any?)?, contentType: ((T) -> Any?)?,
                           itemContent: @Composable LazyItemScope.(T) -> Unit) =
        add(items.size, items.indexed(key), items.indexed(contentType), null) { itemContent(items[it]) }

    override fun item(
        key: Any?,
        span: (LazyGridItemSpanScope.() -> GridItemSpan)?,
        contentType: Any?,
        content: @Composable LazyItemScope.() -> Unit,
    ) = add(1, key?.let { { _ -> it } }, contentType?.let { { _ -> it } }, span?.let { select ->
        { select.invoke(this) }
    }) { content() }

    override fun items(
        count: Int,
        key: ((Int) -> Any?)?,
        span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)?,
        contentType: ((Int) -> Any?)?,
        itemContent: @Composable LazyItemScope.(Int) -> Unit,
    ) = add(count, key, contentType, span, itemContent)

    override fun <T> items(
        items: List<T>,
        key: ((T) -> Any?)?,
        span: (LazyGridItemSpanScope.(T) -> GridItemSpan)?,
        contentType: ((T) -> Any?)?,
        itemContent: @Composable LazyItemScope.(T) -> Unit,
    ) = add(
        items.size,
        items.indexed(key),
        items.indexed(contentType),
        span?.let { select -> { value -> select.invoke(this, items[value]) } },
    ) { itemContent(items[it]) }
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
    reverseLayout: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val intervals = LazyIntervals().apply(content)
    LazyLayout(
        modifier, state, contentPadding, false, horizontalAlignment, verticalArrangement,
        HorizontalArrangement.Start, userScrollEnabled, intervals, cacheWindow = cacheWindow,
        reverseLayout = reverseLayout,
    )
}

@Composable
fun LazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: Insets = Insets.Zero,
    verticalAlignment: Alignment = Alignment.CenterStart,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val intervals = LazyIntervals().apply(content)
    LazyLayout(
        modifier, state, contentPadding, true, verticalAlignment, VerticalArrangement.Top,
        horizontalArrangement, userScrollEnabled, intervals, cacheWindow = cacheWindow,
        reverseLayout = reverseLayout,
    )
}

private data class Window(val start: Int, val end: Int)
private data class Cell(
    val index: Int,
    val line: Int,
    val lane: Int,
    val span: Int,
    val key: Any?,
    val contentType: Any? = null,
) {
    val itemKey: List<Any?> = listOf(key != null, key ?: index)
}

private class LazyAnchorHolder {
    var index = -1
    var hasKey = false
    var key: Any? = null
    var visibleCount = 0
}

/**
 * Lazy list layout for plain columns and rows. Items are composed and
 * measured on demand during the measure pass, so a page change composes only
 * the visible window instead of expanding it across several recomposition
 * passes.
 */
@Composable
private fun LazySubcomposeList(
    modifier: Modifier,
    state: LazyListState,
    padding: Insets,
    horizontal: Boolean,
    alignment: Alignment,
    verticalArrangement: VerticalArrangement,
    horizontalArrangement: HorizontalArrangement,
    enabled: Boolean,
    items: LazyIntervals,
    cacheWindow: LazyLayoutCacheWindow,
    reverseLayout: Boolean,
) {
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current.isRtl
    val mirror = if (horizontal) rtl != reverseLayout else reverseLayout
    val animationScope = rememberCoroutineScope()
    val itemScope = remember { LazyItemScope(animationScope) }
    val anchorHolder = remember { LazyAnchorHolder() }
    val prefetchState = remember { LazyLayoutPrefetchState() }
    val prefetchScheduler = remember(prefetchState, state, horizontal) {
        NestedScrollPrefetchScheduler(prefetchState) {
            val count = state.count
            if (count <= 0) return@NestedScrollPrefetchScheduler null
            val visible = state.layoutInfo.visibleItems
            val first = visible.firstOrNull()?.index ?: state.firstVisibleItemIndex
            val last = visible.lastOrNull()?.index ?: first
            LazyPrefetchViewport(
                firstVisibleIndex = first,
                lastVisibleIndex = last,
                totalItems = count,
                horizontal = horizontal,
            )
        }
    }
    val input = if (enabled) modifier.then(object : ScrollElement {
        override val isHorizontal = horizontal
        override val horizontalReverse = horizontal && mirror
        override fun scrollBy(delta: Float) = state.scrollBy(delta)
        override fun scrollByConsuming(delta: Float) = state.scrollByConsuming(delta)
    }).scrollDrag(state.drag, horizontal).nestedScroll(prefetchScheduler) else modifier
    DisposableEffect(state, enabled) { onDispose { state.stopFling() } }
    SubcomposeLayout(input.clipToBounds()) listMeasure@{ constraints ->
        val insets = padding.toPx(density)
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
        val crossContent = if (crossBounded) (crossMax - crossPadding).coerceAtLeast(0)
        else (crossMin - crossPadding).coerceAtLeast(0)
        val crossLimit = if (!crossBounded) Constraints.Infinity else crossContent
        val crossMinimum = (crossMin - crossPadding).coerceAtLeast(0)
        val mainGap = with(density) {
            (if (horizontal) horizontalArrangement.spacing else verticalArrangement.spacing).toPx()
        }.roundToIntCompat()
        val count = items.count
        state.spacing = mainGap
        state.estimate = (with(density) { 48.dp.toPx() }.roundToIntCompat() + mainGap).coerceAtLeast(1)
        state.count = count
        state.drag.reverseHorizontal = horizontal && mirror
        state.drag.reverseVertical = !horizontal && mirror
        state.applyPendingScrollRequest()
        val boundedViewport = if (mainMax == Constraints.Infinity) {
            state.viewport.coerceAtLeast(0)
        } else {
            (mainMax - mainPadding).coerceAtLeast(0)
        }
        state.viewport = boundedViewport
        state.prepareAnchor()

        if (count == 0) {
            state.updateSizes(0, IntArray(0))
            state.viewportWidth = if (horizontal) boundedViewport else crossContent
            state.viewportHeight = if (horizontal) crossContent else boundedViewport
            state.contentSizePx = 0
            state.viewportSizePx = boundedViewport
            val width = constraints.constrainWidth((if (horizontal) boundedViewport else crossContent) + left + right)
            val height = constraints.constrainHeight((if (horizontal) crossContent else boundedViewport) + top + bottom)
            state.layoutInfo = LazyListLayoutInfo(
                visibleItems = emptyList(),
                totalItemsCount = 0,
                viewportStartOffset = 0,
                viewportEndOffset = boundedViewport,
                orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                reverseLayout = reverseLayout,
                viewportSize = IntSize(width, height),
                mainAxisSize = boundedViewport,
                crossAxisSize = crossContent,
                beforeContentPadding = if (horizontal) left else top,
                afterContentPadding = if (horizontal) right else bottom,
                mainAxisItemSpacing = mainGap,
            )
            anchorHolder.index = -1
            anchorHolder.hasKey = false
            anchorHolder.key = null
            anchorHolder.visibleCount = 0
            return@listMeasure layout(width, height) { _, _ -> }
        }

        // Restore the keyed anchor when item data changes under the same index.
        if (anchorHolder.hasKey && anchorHolder.index == state.firstVisibleItemIndex) {
            val anchorIndex = anchorHolder.index
            if (anchorIndex in 0 until count) {
                val interval = items.at(anchorIndex)
                val key = interval.keyAt(anchorIndex)
                if (key != anchorHolder.key) {
                    val radius = maxOf(16, anchorHolder.visibleCount)
                    val searchStart = (anchorIndex - radius).coerceAtLeast(0)
                    val searchEnd = minOf(count.toLong(), anchorIndex.toLong() + radius + 1).toInt()
                    var found = -1
                    for (candidate in searchStart until searchEnd) {
                        val candidateInterval = items.at(candidate)
                        if (candidateInterval.keyAt(candidate) == anchorHolder.key) {
                            found = candidate
                            break
                        }
                    }
                    if (found >= 0) state.placeAt(found, state.firstVisibleItemScrollOffset)
                }
            }
        }

        val aheadPx = with(cacheWindow) {
            with(density) {
                if (isNonScrollCachingEnabled || state.isScrolling || state.hasScrolled) {
                    calculateAheadWindow(boundedViewport.coerceAtLeast(1))
                } else {
                    0
                }
            }
        }
        val scheduledPrefetch = prefetchState.takeScheduled()
        val prefetchEnd = scheduledPrefetch.maxOrNull() ?: -1
        var visibleIndex = state.firstVisibleItemIndex
        var visibleOffset = state.firstVisibleItemScrollOffset
        val childConstraints = if (horizontal) {
            Constraints(0, Constraints.Infinity, 0, crossLimit)
        } else {
            Constraints(0, crossLimit, 0, Constraints.Infinity)
        }
        var finalFirst = visibleIndex.coerceIn(0, count - 1)
        var finalFirstOffset = visibleOffset
        var finalSizes = ArrayList<Int>(8)
        var finalPlaceables = ArrayList<Placeable?>(8)
        var finalVisibleItems = ArrayList<LazyListItemInfo>(8)
        var finalItemCross = 0
        var finalMain = boundedViewport
        var finalCross = crossMinimum
        var finalFirstKey: Any? = null
        var finalFirstHasKey = false
        var iterations = 0
        while (true) {
            val first = visibleIndex.coerceIn(0, count - 1)
            val firstOffset = visibleOffset
            val sizesList = ArrayList<Int>(8)
            val placeables = ArrayList<Placeable?>(8)
            val visibleItems = ArrayList<LazyListItemInfo>(8)
            var itemCross = 0
            var lastMeasuredMain = 0
            var topRelative = -firstOffset
            var index = first
            var firstKey: Any? = null
            var firstHasKey = false
            while (index < count) {
                val interval = items.at(index)
                val local = index - interval.start
                val keyValue = interval.keyAt(index)
                val contentType = interval.contentTypeAt(index)
                if (index == first) {
                    firstKey = keyValue
                    firstHasKey = keyValue != null
                }
                val itemKey: Any = when (keyValue) {
                    null -> listOf(false, index)
                    is String -> keyValue
                    else -> listOf(true, keyValue)
                }
                val __cached = cachedMeasurables(itemKey)
                val __wasNew = __cached == null
                val measurables = __cached ?: subcompose(itemKey) {
                    key(itemKey, contentType) {
                        Column {
                            holder.SaveableStateProvider(itemKey) {
                                LazyItemContent(interval, itemScope, local)
                            }
                        }
                    }
                }
                val measurable = if (measurables.isNotEmpty()) measurables[0] else null
                val __defer = __wasNew && !mirror && boundedViewport > 0 &&
                    topRelative >= boundedViewport && !horizontal
                val placeable = if (__defer) null else measurable?.measure(childConstraints)
                val itemMain = when {
                    placeable == null -> if (__defer) {
                        requestRemeasure()
                        if (lastMeasuredMain > 0) lastMeasuredMain else {
                            state.measuredSizeAt(index - 1)
                                ?: (state.estimate - mainGap).coerceAtLeast(1)
                        }
                    } else 0
                    horizontal -> placeable.width.also { lastMeasuredMain = it }
                    else -> placeable.height.also { lastMeasuredMain = it }
                }
                val itemCrossSize = when {
                    placeable == null -> 0
                    horizontal -> placeable.height
                    else -> placeable.width
                }
                if (itemCrossSize > itemCross) itemCross = itemCrossSize
                sizesList.add(itemMain)
                placeables.add(placeable)
                if (topRelative < boundedViewport && topRelative + itemMain > 0) {
                    visibleItems.add(
                        LazyListItemInfo(
                            index = index,
                            offset = if (mirror) topRelative else (if (horizontal) left else top) + topRelative,
                            size = itemMain,
                            key = keyValue,
                            contentType = contentType,
                            mainAxisSize = itemMain,
                            crossAxisSize = itemCrossSize,
                        ),
                    )
                }
                val nextTop = topRelative + itemMain + mainGap
                if (index == count - 1 || (nextTop >= boundedViewport + aheadPx && index >= prefetchEnd)) break
                topRelative = nextTop
                index++
            }
            val used = (sizesList.sumOf { it.toLong() } + (sizesList.size - 1).coerceAtLeast(0).toLong() * mainGap)
                .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
            val main = if (mainMax == Constraints.Infinity) used else boundedViewport
            val cross = maxOf(itemCross, crossMinimum)
            state.viewport = main
            state.viewportWidth = if (horizontal) main else cross
            state.viewportHeight = if (horizontal) cross else main
            state.updateSizesList(first, sizesList)
            finalFirst = first
            finalFirstOffset = firstOffset
            finalSizes = sizesList
            finalPlaceables = placeables
            finalVisibleItems = visibleItems
            finalItemCross = itemCross
            finalMain = main
            finalCross = cross
            finalFirstKey = firstKey
            finalFirstHasKey = firstHasKey
            visibleIndex = state.firstVisibleItemIndex
            visibleOffset = state.firstVisibleItemScrollOffset
            val stable = visibleIndex == first && visibleOffset == firstOffset
            if (stable || iterations++ >= 2) break
        }
        val stickyIndex = if (mirror) null else items.stickyAtOrBefore(finalFirst)
        val stickyPlaceable: Placeable? = when {
            stickyIndex == null -> null
            stickyIndex == finalFirst -> finalPlaceables.firstOrNull()
            else -> {
                val interval = items.at(stickyIndex)
                val local = stickyIndex - interval.start
                val keyValue = interval.keyAt(stickyIndex)
                val itemKey: Any = when (keyValue) {
                    null -> listOf(false, stickyIndex)
                    is String -> keyValue
                    else -> listOf(true, keyValue)
                }
                val contentType = interval.contentTypeAt(stickyIndex)
                (cachedMeasurables(itemKey) ?: subcompose(itemKey) {
                    key(itemKey, contentType) {
                        Column {
                            holder.SaveableStateProvider(itemKey) {
                                LazyItemContent(interval, itemScope, local)
                            }
                        }
                    }
                }).firstOrNull()?.measure(childConstraints)
            }
        }
        val stickySize = stickyPlaceable?.let { if (horizontal) it.width else it.height } ?: 0
        val nextStickyIndex = if (stickyIndex != null) items.nextStickyAfter(stickyIndex) else null
        val used = (finalSizes.sumOf { it.toLong() } +
            (finalSizes.size - 1).coerceAtLeast(0).toLong() * mainGap)
            .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        val arranged = if (finalFirst == 0 && finalPlaceables.size == count &&
            finalFirstOffset == 0 && used <= finalMain
        ) {
            if (horizontal) {
                horizontalArrangement.arrange(finalMain, finalSizes.toIntArray(), layoutDirection, density)
            } else {
                verticalArrangement.arrange(finalMain, finalSizes.toIntArray(), layoutDirection, density)
            }
        } else {
            null
        }
        if (arranged != null) {
            val bias = if (horizontal) left else top
            for (i in finalVisibleItems.indices) {
                val info = finalVisibleItems[i]
                if (info.index in arranged.indices) {
                    val mainPos = if (reverseLayout) {
                        finalMain - arranged[info.index] - finalSizes[info.index]
                    } else {
                        arranged[info.index]
                    }
                    finalVisibleItems[i] = info.copy(offset = bias + mainPos)
                }
            }
        } else if (mirror) {
            val bias = if (horizontal) left else top
            for (i in finalVisibleItems.indices) {
                val info = finalVisibleItems[i]
                finalVisibleItems[i] = info.copy(offset = bias + finalMain - info.offset - info.size)
            }
        }
        state.viewport = finalMain
        state.viewportWidth = if (horizontal) finalMain else finalCross
        state.viewportHeight = if (horizontal) finalCross else finalMain
        state.contentSizePx = used
        state.viewportSizePx = finalMain
        itemScope.updateScroll(
            state.position(visibleIndex) + visibleOffset,
            horizontal,
            mirror,
        )
        val width = constraints.constrainWidth((if (horizontal) finalMain else finalCross) + left + right)
        val height = constraints.constrainHeight((if (horizontal) finalCross else finalMain) + top + bottom)
        state.layoutInfo = LazyListLayoutInfo(
            visibleItems = finalVisibleItems,
            totalItemsCount = count,
            viewportStartOffset = 0,
            viewportEndOffset = finalMain,
            orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
            reverseLayout = reverseLayout,
            viewportSize = IntSize(width, height),
            mainAxisSize = finalMain,
            crossAxisSize = finalCross,
            beforeContentPadding = if (horizontal) left else top,
            afterContentPadding = if (horizontal) right else bottom,
            mainAxisItemSpacing = mainGap,
        )
        anchorHolder.index = finalFirst
        anchorHolder.hasKey = finalFirstHasKey
        anchorHolder.key = finalFirstKey
        anchorHolder.visibleCount = finalVisibleItems.size
        return@listMeasure layout(width, height) { originX, originY ->
            if (arranged != null) {
                for (i in finalPlaceables.indices) {
                    val placeable = finalPlaceables[i] ?: continue
                    val aligned = alignment.align(
                        IntSize(placeable.width, placeable.height),
                        if (horizontal) IntSize(placeable.width, finalCross) else IntSize(finalCross, placeable.height),
                        layoutDirection,
                    )
                    val mainPos = if (reverseLayout) {
                        finalMain - arranged[i] - finalSizes[i]
                    } else {
                        arranged[i]
                    }
                    if (horizontal) {
                        placeable.place(originX + left + mainPos, originY + top + aligned.y)
                    } else {
                        placeable.place(originX + left + aligned.x, originY + top + mainPos)
                    }
                }
                return@layout
            }
            fun physical(pos: Int, size: Int): Int = if (mirror) finalMain - pos - size else pos
            fun stickyOffset(): Int {
                val next = nextStickyIndex ?: return 0
                val nextRelative = next - finalFirst
                if (nextRelative !in finalSizes.indices) return 0
                var nextTop = -finalFirstOffset
                for (i in 0 until nextRelative) nextTop += finalSizes[i] + mainGap
                return minOf(0, nextTop - stickySize)
            }
            val pinned = stickyOffset()
            var topPos = -finalFirstOffset
            for (i in finalPlaceables.indices) {
                val placeable = finalPlaceables[i]
                val itemMain = finalSizes[i]
                if (placeable != null) {
                    val aligned = alignment.align(
                        IntSize(placeable.width, placeable.height),
                        if (horizontal) IntSize(placeable.width, finalCross) else IntSize(finalCross, placeable.height),
                        layoutDirection,
                    )
                    val pinnedItem = i == 0 && stickyIndex == finalFirst
                    val visibleItem = pinnedItem || (topPos < finalMain && topPos + itemMain > 0)
                    if (visibleItem) {
                        val pinnedSize = if (horizontal) placeable.width else placeable.height
                        val mainPos = if (pinnedItem) {
                            physical(pinned, pinnedSize)
                        } else {
                            physical(topPos, itemMain)
                        }
                        if (horizontal) {
                            placeable.place(originX + left + mainPos, originY + top + aligned.y)
                        } else {
                            placeable.place(originX + left + aligned.x, originY + top + mainPos)
                        }
                    }
                }
                topPos += itemMain + mainGap
            }
            if (stickyPlaceable != null && stickyIndex != finalFirst) {
                val aligned = alignment.align(
                    IntSize(stickyPlaceable.width, stickyPlaceable.height),
                    if (horizontal) IntSize(stickyPlaceable.width, finalCross) else IntSize(finalCross, stickyPlaceable.height),
                    layoutDirection,
                )
                val stickyPinned = physical(pinned, stickySize)
                if (horizontal) {
                    stickyPlaceable.place(originX + left + stickyPinned, originY + top + aligned.y)
                } else {
                    stickyPlaceable.place(originX + left + aligned.x, originY + top + stickyPinned)
                }
            }
        }
    }
}

@Composable
internal fun LazyLayout(
    modifier: Modifier, state: LazyListState, padding: Insets, horizontal: Boolean, alignment: Alignment,
    verticalArrangement: VerticalArrangement, horizontalArrangement: HorizontalArrangement, enabled: Boolean,
    items: LazyIntervals, cells: GridCells? = null, grid: LazyGridState? = null,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
) {
    if (cells == null && grid == null) {
        LazySubcomposeList(
            modifier, state, padding, horizontal, alignment, verticalArrangement, horizontalArrangement,
            enabled, items, cacheWindow, reverseLayout,
        )
        return
    }
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current.isRtl
    val animationScope = rememberCoroutineScope()
    val itemScope = remember { LazyItemScope(animationScope) }
    val policy = LazyPolicy(
        state, padding, horizontal, alignment, verticalArrangement, horizontalArrangement, items,
        cells, grid, cacheWindow, itemScope, reverseLayout,
    )
    DisposableEffect(policy) { onDispose { policy.dispose() } }
    val mirror = if (horizontal) rtl != reverseLayout else reverseLayout
    val input = if (enabled) modifier.then(object : ScrollElement {
        override val isHorizontal = horizontal
        override val horizontalReverse = horizontal && mirror
        override fun scrollBy(delta: Float) = state.scrollBy(delta)
        override fun scrollByConsuming(delta: Float) = state.scrollByConsuming(delta)
    }).scrollDrag(state.drag, horizontal) else modifier
    val clipped = input.clipToBounds()
    SubcomposeLayout(clipped) gridMeasure@{ constraints ->
        policy.measureGrid(this, constraints, holder)
    }
}

@NonRestartableComposable
@Composable
internal fun LazyItemContent(interval: LazyInterval, itemScope: LazyItemScope, local: Int) {
    interval.content(itemScope, local)
}

private class LazyPolicy(
    val state: LazyListState, val padding: Insets, val horizontal: Boolean, val alignment: Alignment,
    val verticalArrangement: VerticalArrangement, val horizontalArrangement: HorizontalArrangement,
    val items: LazyIntervals, val gridCells: GridCells?, val grid: LazyGridState?,
    val cacheWindow: LazyLayoutCacheWindow,
    val itemScope: LazyItemScope,
    val reverseLayout: Boolean,
) {
    private var firstPass = true
    private var lanes = 1
    private var crossGap = 0
    private var window = Window(0, 0)
    private var cells = ArrayList<Cell>()
    private var densityValue: Density? = null
    private var gridLines: GridLines? = null
    private var gridLinesLanes = -1
    private var spanObserver: ObserverHandle? = null
    private var cachedWindowViewport = -1
    private var cachedWindowScrolling = false
    private var cachedWindowDensity: Density? = null
    private var cachedWindowResult: Pair<Int, Int> = 0 to 0

    fun dispose() {
        spanObserver?.close()
        spanObserver = null
        gridLines = null
        gridLinesLanes = -1
    }

    private fun linesFor(lanes: Int): GridLines {
        val existing = gridLines
        if (existing != null && gridLinesLanes == lanes) return existing
        spanObserver?.close()
        val created = GridLines(items, lanes)
        gridLines = created
        gridLinesLanes = lanes
        spanObserver = if (items.hasSpans) created.observeSpans() else null
        return created
    }

    private fun updateCacheWindow(): Pair<Int, Int> {
        val viewport = state.viewport.coerceAtLeast(1)
        val density = densityValue ?: return 0 to 0
        val scrolling = with(cacheWindow) { isNonScrollCachingEnabled } ||
            state.isScrolling || state.hasScrolled
        if (viewport == cachedWindowViewport && scrolling == cachedWindowScrolling &&
            density == cachedWindowDensity
        ) return cachedWindowResult
        val result = with(cacheWindow) {
            with(density) {
                val ahead = if (scrolling) calculateAheadWindow(viewport) else 0
                ahead to calculateBehindWindow(viewport)
            }
        }
        cachedWindowViewport = viewport
        cachedWindowScrolling = scrolling
        cachedWindowDensity = density
        cachedWindowResult = result
        return result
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
            return interval.keyAt(i) == key
        }
        if (matches(index)) return
        // Search around the retained window. An index jump never searches the dataset for a key.
        val radius = maxOf(16, grid?.layoutInfo?.visibleItems?.size ?: state.layoutInfo.visibleItems.size)
        val end = minOf(items.count.toLong(), index.toLong() + radius + 1).toInt()
        val found = ((index - radius).coerceAtLeast(0) until end).firstOrNull(::matches) ?: return
        if (grid == null) state.placeAt(found, state.firstVisibleItemScrollOffset)
        else grid.scrollToItem(found, state.firstVisibleItemScrollOffset)
    }

    fun measureGrid(
        scope: SubcomposeMeasureScope,
        constraints: Constraints,
        holder: SaveableStateHolder,
    ): MeasureResult {
        val density = scope.density
        densityValue = density
        val insets = padding.toPx(density)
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
        val crossContent = if (crossBounded) (crossMax - crossPadding).coerceAtLeast(0)
        else (crossMin - crossPadding).coerceAtLeast(0)
        val crossLimit = if (grid == null && !crossBounded) Constraints.Infinity else crossContent
        val mainGap = with(density) {
            (if (horizontal) horizontalArrangement.spacing else verticalArrangement.spacing).toPx()
        }.roundToIntCompat()
        crossGap = with(density) {
            (if (horizontal) verticalArrangement.spacing else horizontalArrangement.spacing).toPx()
        }.roundToIntCompat()
        state.spacing = mainGap
        state.estimate = (with(density) { 48.dp.toPx() }.roundToIntCompat() + mainGap).coerceAtLeast(1)
        val newLanes = gridCells?.laneCount(density, crossContent, crossGap) ?: 1
        val previousLanes = lanes
        if (previousLanes != newLanes) cells = ArrayList()
        lanes = newLanes
        val lines = linesFor(newLanes)
        val previousItem = grid?.firstVisibleItemIndex
        val regroup = lines.refresh()
        if (regroup) cells = ArrayList()
        grid?.attach(lines, if (regroup) previousItem else null)
        grid?.applyPendingScrollRequest()
        val newCount = lines.estimatedCount
        if (firstPass || previousLanes != newLanes) {
            if (firstPass) restoreAnchor()
            val reusable = previousLanes == newLanes && state.hasReusableSizes(newCount, mainGap)
            if (!reusable) state.forgetSizes()
            firstPass = false
        }
        state.count = newCount
        state.prepareAnchor()
        val boundedViewport = if (mainMax == Constraints.Infinity) {
            state.viewport.coerceAtLeast(0)
        } else {
            (mainMax - mainPadding).coerceAtLeast(0)
        }
        state.viewport = boundedViewport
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
        if (desired != window || cells.isEmpty()) {
            val result = ArrayList<Cell>(desired.end - desired.start)
            for (line in desired.start until desired.end) {
                var lane = 0
                for (index in lines.start(line) until lines.start(line + 1)) {
                    val interval = items.at(index)
                    val span = if (items.hasSpans) lines.span(index) else 1
                    result.add(
                        Cell(
                            index,
                            line,
                            lane,
                            span,
                            interval.keyAt(index),
                            interval.contentTypeAt(index),
                        ),
                    )
                    lane += span
                }
            }
            cells = result
            window = desired
        }
        val result = cells
        val laneSizes: IntArray = when (val cellsSpec = gridCells) {
            is GridCells.FixedSize -> {
                val cellPx = with(density) { cellsSpec.size.toPx().roundToIntCompat() }.coerceAtLeast(1)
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
        val lanePositions: IntArray = if (gridCells != null) {
            if (horizontal) {
                verticalArrangement.arrange(crossContent, laneSizes, LayoutDirection.Ltr, density)
            } else {
                horizontalArrangement.arrange(crossContent, laneSizes, LayoutDirection.Ltr, density)
            }
        } else {
            IntArray(0)
        }
        fun laneStart(lane: Int): Int = when {
            lanePositions.isEmpty() -> 0
            lane <= 0 -> lanePositions[0]
            lane >= lanes -> {
                val last = lanes - 1
                lanePositions.getOrElse(last) { 0 } + laneSizes.getOrElse(last) { 0 }
            }
            else -> lanePositions.getOrElse(lane) { crossContent }
        }
        fun cellCrossAt(lane: Int, span: Int): Int {
            if (lanePositions.isEmpty()) return crossContent
            val safeLane = lane.coerceIn(0, (lanes - 1).coerceAtLeast(0))
            val start = lanePositions.getOrElse(safeLane) { 0 }
            val lastLane = (lane + span.coerceAtLeast(1) - 1).coerceIn(0, (lanes - 1).coerceAtLeast(0))
            val end = lanePositions.getOrElse(lastLane) { start } + laneSizes.getOrElse(lastLane) { 0 }
            return (end - start).coerceAtLeast(0)
        }
        val sizes = IntArray(window.end - window.start)
        var itemCross = 0
        val placeables = ArrayList<Placeable?>(result.size)
        for (cell in result) {
            val interval = items.at(cell.index)
            val local = cell.index - interval.start
            val itemKey = cell.itemKey
            val contentType = interval.contentTypeAt(cell.index)
            val measurables = scope.cachedMeasurables(itemKey) ?: scope.subcompose(itemKey) {
                key(itemKey, contentType) {
                    Column {
                        holder.SaveableStateProvider(itemKey) {
                            LazyItemContent(interval, itemScope, local)
                        }
                    }
                }
            }
            val cellCross = cellCrossAt(cell.lane, cell.span)
            val child = if (grid == null) {
                if (horizontal) Constraints(0, Constraints.Infinity, 0, crossLimit)
                else Constraints(0, crossLimit, 0, Constraints.Infinity)
            } else {
                if (horizontal) Constraints(0, Constraints.Infinity, cellCross, cellCross)
                else Constraints(cellCross, cellCross, 0, Constraints.Infinity)
            }
            val p = checkNotNull(measurables.firstOrNull()) { "Lazy item content produced no measure target" }
                .measure(child)
            val line = cell.line - window.start
            sizes[line] = maxOf(sizes[line], if (horizontal) p.width else p.height)
            itemCross = maxOf(itemCross, if (horizontal) p.height else p.width)
            placeables.add(p)
        }
        val used = (sizes.sumOf { it.toLong() } + (sizes.size - 1).coerceAtLeast(0).toLong() * state.spacing)
            .coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        val main = if (mainMax == Constraints.Infinity) used else (mainMax - mainPadding).coerceAtLeast(0)
        val crossMinimum = (crossMin - crossPadding).coerceAtLeast(0)
        val cross = if (grid != null) crossContent else maxOf(itemCross, crossMinimum)
        state.viewport = main
        state.viewportWidth = if (horizontal) main else cross
        state.viewportHeight = if (horizontal) cross else main
        state.contentSizePx = used
        state.viewportSizePx = main
        state.updateSizes(window.start, sizes, cacheWindow === DefaultLazyCacheWindow)
        val rtl = horizontal && scope.layoutDirection.isRtl
        val mirror = if (horizontal) rtl != reverseLayout else reverseLayout
        state.drag.reverseHorizontal = horizontal && mirror
        state.drag.reverseVertical = !horizontal && mirror
        val anchor = state.position(state.firstVisibleItemIndex) + state.firstVisibleItemScrollOffset
        itemScope.updateScroll(anchor, horizontal, mirror)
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
                val physical = if (mirror) main - pos - sizes[n] else pos
                val offset = (if (horizontal) left else top) + physical
                val p = placeables[i]
                val itemCrossSize = when {
                    p == null -> 0
                    horizontal -> p.height
                    else -> p.width
                }
                if (cell.lane == 0) {
                    visible.add(
                        LazyListItemInfo(
                            index = cell.line,
                            offset = offset,
                            size = sizes[n],
                            key = cell.key,
                            contentType = cell.contentType,
                            mainAxisSize = sizes[n],
                            crossAxisSize = itemCrossSize,
                        ),
                    )
                }
                gridVisible?.add(
                    LazyGridItemInfo(
                        index = cell.index,
                        row = if (horizontal) cell.lane else cell.line,
                        column = if (horizontal) cell.line else cell.lane,
                        offset = offset,
                        size = sizes[n],
                        span = cell.span,
                        key = cell.key,
                        contentType = cell.contentType,
                        mainAxisSize = sizes[n],
                        crossAxisSize = if (grid != null) {
                            cellCrossAt(cell.lane, cell.span)
                        } else {
                            itemCrossSize
                        },
                    ),
                )
            }
        }
        val width = constraints.constrainWidth((if (horizontal) main else cross) + left + right)
        val height = constraints.constrainHeight((if (horizontal) cross else main) + top + bottom)
        state.layoutInfo = LazyListLayoutInfo(
            visibleItems = visible,
            totalItemsCount = state.count,
            viewportStartOffset = 0,
            viewportEndOffset = main,
            orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
            reverseLayout = reverseLayout,
            viewportSize = IntSize(width, height),
            mainAxisSize = main,
            crossAxisSize = cross,
            beforeContentPadding = if (horizontal) left else top,
            afterContentPadding = if (horizontal) right else bottom,
            mainAxisItemSpacing = mainGap,
        )
        if (grid != null && gridVisible != null) {
            grid.layoutInfo = LazyGridLayoutInfo(
                visibleItems = gridVisible,
                totalItemsCount = items.count,
                columns = if (horizontal) state.count else lanes,
                viewportStartOffset = 0,
                viewportEndOffset = main,
                rows = if (horizontal) lanes else state.count,
                orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                reverseLayout = reverseLayout,
                viewportSize = IntSize(width, height),
                mainAxisSize = main,
                crossAxisSize = cross,
                beforeContentPadding = if (horizontal) left else top,
                afterContentPadding = if (horizontal) right else bottom,
                mainAxisItemSpacing = mainGap,
            )
        }
        if (window() != window) state.version++ else state.finishEndAdjustment()
        return scope.layout(width, height) { x, y ->
            for (i in cells.indices) {
                val cell = cells[i]
                val p = checkNotNull(placeables[i])
                val line = cell.line - window.start
                val logicalMain = positions[line] + startOffset
                val mainPos = if (mirror) main - logicalMain - sizes[line] else logicalMain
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
