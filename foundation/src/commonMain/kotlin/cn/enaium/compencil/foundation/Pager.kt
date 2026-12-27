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
import cn.enaium.compencil.animation.DecayAnimationSpec
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BoxWithConstraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.NestedScrollConnection
import cn.enaium.compencil.ui.NestedScrollSource
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.nestedScroll
import cn.enaium.compencil.ui.width
import kotlinx.coroutines.flow.collect
import kotlin.math.abs
import kotlin.math.ceil

/** Main-axis page sizing for [HorizontalPager] and [VerticalPager]. */
sealed class PageSize {

    /** Each page is sized to the pager's available main-axis space. */
    data object Fill : PageSize()

    /** Each page uses a fixed main-axis size. */
    data class Fixed(val pageSize: Dp) : PageSize() {
        init {
            require(pageSize.value >= 0f) { "pageSize must be non-negative: $pageSize" }
        }
    }
}

/** Information about one visible page. */
interface PageInfo {
    val index: Int
    val key: Any?
    val offset: Int
}

/** Layout information for a pager viewport. */
interface PagerLayoutInfo {
    val visiblePagesInfo: List<PageInfo>
    val pageSize: Int
    val pageSpacing: Int
    val orientation: Orientation
    val reverseLayout: Boolean
    val viewportStartOffset: Int
    val viewportEndOffset: Int
    val beforeContentPadding: Int
    val afterContentPadding: Int
    val viewportSize: IntSize
    val beyondViewportPageCount: Int
}

/** Limits how many pages a pager fling can traverse in one gesture. */
fun interface PagerSnapDistance {
    fun calculateTargetPage(
        startPage: Int,
        suggestedTargetPage: Int,
        velocity: Float,
        pageSize: Int,
        pageSpacing: Int,
    ): Int

    companion object {
        fun atMost(pages: Int): PagerSnapDistance {
            require(pages >= 0) { "pages must be non-negative: $pages" }
            return PagerSnapDistance { startPage, suggestedTargetPage, _, _, _ ->
                suggestedTargetPage.coerceIn(startPage - pages, startPage + pages)
            }
        }
    }
}

/** Marker receiver for pager page content. */
sealed interface PagerScope

private object DefaultPagerScope : PagerScope

/** Fling callback used by pager and scrollable APIs. */
fun interface FlingBehavior {
    suspend fun ScrollScope.performFling(initialVelocity: Float): Float
}

/** Default pager configuration and helpers. */
object PagerDefaults {
    const val BeyondViewportPageCount: Int = 0

    fun flingBehavior(
        state: PagerState,
        pagerSnapDistance: PagerSnapDistance = PagerSnapDistance.atMost(1),
        decayAnimationSpec: DecayAnimationSpec? = null,
        snapAnimationSpec: AnimationSpec? = null,
        snapPositionalThreshold: Float = 0.5f,
    ): FlingBehavior = FlingBehavior { initialVelocity ->
        val start = state.currentPage
        val offsetFraction = state.currentPageOffsetFraction
        val direction = when {
            initialVelocity > 0f -> 1
            initialVelocity < 0f -> -1
            offsetFraction >= snapPositionalThreshold -> 1
            offsetFraction <= -snapPositionalThreshold -> -1
            else -> 0
        }
        val stride = (state.pageSizePx + state.pageSpacingPx).coerceAtLeast(1)
        val decayPages = if (decayAnimationSpec != null) {
            val threshold = decayAnimationSpec.absVelocityThreshold
            val friction = decayAnimationSpec.frictionMultiplier.coerceAtLeast(0.01f)
            val speed = abs(initialVelocity)
            if (speed > threshold) {
                val distance = (speed - threshold) / (5f * friction)
                ceil(distance / stride).toInt().coerceAtLeast(1)
            } else {
                0
            }
        } else {
            0
        }
        val suggestedTarget = when {
            direction == 0 -> start
            decayPages > 0 -> start + direction * decayPages
            else -> start + direction
        }
        val target = pagerSnapDistance.calculateTargetPage(
            startPage = start,
            suggestedTargetPage = suggestedTarget,
            velocity = initialVelocity,
            pageSize = state.pageSizePx,
            pageSpacing = state.pageSpacingPx,
        ).coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))
        val currentPixel = state.lazyState.firstVisibleItemIndex.toLong() * stride +
            state.lazyState.firstVisibleItemScrollOffset
        val targetPixel = target.toLong() * stride
        val deltaPx = (targetPixel - currentPixel).toFloat()
        if (deltaPx == 0f) {
            0f
        } else {
            val spec = snapAnimationSpec
            val durationNanos = (spec?.durationMillis?.coerceAtLeast(0)?.toLong() ?: 300L) * 1_000_000L
            if (durationNanos <= 0L) {
                scrollBy(deltaPx)
            } else {
                val startTime = withFrameNanos { it }
                var applied = 0f
                while (true) {
                    val now = withFrameNanos { it }
                    val fraction = ((now - startTime).toDouble() / durationNanos.toDouble())
                        .coerceIn(0.0, 1.0)
                    val f = fraction.toFloat()
                    val eased = if (spec != null) {
                        spec.ease(f)
                    } else {
                        val remaining = 1f - f
                        1f - remaining * remaining * remaining
                    }
                    val desired = deltaPx * eased
                    val step = desired - applied
                    if (step != 0f) {
                        val consumed = scrollBy(step)
                        applied = if (consumed == step) desired else applied + consumed
                    }
                    if (fraction >= 1.0) break
                }
                val remaining = deltaPx - applied
                if (remaining != 0f) scrollBy(remaining)
            }
            0f
        }
    }

    fun pageNestedScrollConnection(
        state: PagerState,
        orientation: Orientation,
    ): NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val raw = if (orientation == Orientation.Horizontal) available.x else available.y
            if (raw == 0f) return Offset.Zero
            val consumedByPager = state.consumeScrollDelta(raw)
            return if (orientation == Orientation.Horizontal) {
                Offset(consumedByPager, 0f)
            } else {
                Offset(0f, consumedByPager)
            }
        }
    }
}

private class PagerLayoutInfoImpl(
    override val visiblePagesInfo: List<PageInfo>,
    override val pageSize: Int,
    override val pageSpacing: Int,
    override val orientation: Orientation,
    override val reverseLayout: Boolean,
    override val viewportStartOffset: Int,
    override val viewportEndOffset: Int,
    override val beforeContentPadding: Int,
    override val afterContentPadding: Int,
    override val viewportSize: IntSize,
    override val beyondViewportPageCount: Int,
) : PagerLayoutInfo

private data class PageInfoImpl(
    override val index: Int,
    override val key: Any?,
    override val offset: Int,
) : PageInfo

/** Horizontal or vertical pager state backed by a lazy scrolling position. */
class PagerState(
    initialPage: Int = 0,
    pageCount: () -> Int = { 0 },
) : ScrollableState {
    internal var pageCountProvider: () -> Int = pageCount
    internal val lazyState = LazyListState(initialPage.coerceAtLeast(0))
    internal var pageSizePx by mutableStateOf(0)
    internal var pageSpacingPx by mutableStateOf(0)
    internal var horizontal by mutableStateOf(true)
    internal var beyondViewportPageCount by mutableStateOf(0)
    internal var beforeContentPaddingPx by mutableStateOf(0)
    internal var afterContentPaddingPx by mutableStateOf(0)
    internal var initialPageOffsetFraction: Float = 0f
    internal var initialOffsetApplied: Boolean = false
    private var settledPageState by mutableStateOf(initialPage.coerceAtLeast(0))

    /** Number of pages in the pager. */
    val pageCount: Int get() = pageCountProvider().coerceAtLeast(0)

    private val pageStridePx: Int
        get() = (pageSizePx + pageSpacingPx).coerceAtLeast(1)

    /** The page whose origin is currently nearest to the viewport start. */
    val currentPage: Int
        get() {
            val pages = pageCount
            if (pages <= 0) return 0
            val index = lazyState.firstVisibleItemIndex
            val offset = lazyState.firstVisibleItemScrollOffset
            val candidate = index + if (offset > pageStridePx / 2) 1 else 0
            return candidate.coerceIn(0, pages - 1)
        }

    /** Fractional offset from [currentPage], bounded to (-0.5, 0.5]. */
    val currentPageOffsetFraction: Float
        get() {
            val stride = pageStridePx
            val raw = lazyState.firstVisibleItemScrollOffset.toFloat() / stride
            return (if (raw > 0.5f) raw - 1f else raw).coerceIn(-0.5f, 0.5f)
        }

    /** The page that was last settled before the current scroll or animation. */
    val settledPage: Int
        get() = if (lazyState.isScrollInProgress) {
            settledPageState.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        } else {
            currentPage
        }

    /** The page most recently targeted by a scroll or animation. */
    var targetPage: Int by mutableStateOf(initialPage.coerceAtLeast(0))
        private set

    /** Whether a drag, fling, or animation is currently in progress. */
    override val isScrollInProgress: Boolean get() = lazyState.isScrollInProgress

    override fun consumeScrollDelta(delta: Float): Float = lazyState.consumeScrollDelta(delta)

    override suspend fun scroll(block: suspend ScrollScope.() -> Unit) = lazyState.scroll(block)

    val canScrollForward: Boolean get() = lazyState.canScrollForward

    val canScrollBackward: Boolean get() = lazyState.canScrollBackward

    /** Current visible pages and viewport measurements. */
    val layoutInfo: PagerLayoutInfo
        get() {
            val info = lazyState.layoutInfo
            return PagerLayoutInfoImpl(
                visiblePagesInfo = info.visibleItems.map { PageInfoImpl(it.index, it.key, it.offset) },
                pageSize = pageSizePx,
                pageSpacing = pageSpacingPx,
                orientation = if (horizontal) Orientation.Horizontal else Orientation.Vertical,
                reverseLayout = info.reverseLayout,
                viewportStartOffset = info.viewportStartOffset,
                viewportEndOffset = info.viewportEndOffset,
                beforeContentPadding = beforeContentPaddingPx,
                afterContentPadding = afterContentPaddingPx,
                viewportSize = info.viewportSize,
                beyondViewportPageCount = beyondViewportPageCount,
            )
        }

    /** Signed distance in pages from the current page to [page]. */
    fun offsetDistanceInPages(page: Int): Float = page - currentPage - currentPageOffsetFraction

    internal fun onScrollStarted() {
        settledPageState = currentPage
    }

    internal fun onScrollSettled() {
        settledPageState = currentPage
    }

    internal suspend fun animateToSettledPage(page: Int) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        lazyState.animateScrollToItem(target)
    }

    /** Smoothly scrolls by [delta] pixels and returns the consumed pixel delta. */
    suspend fun animateScrollBy(delta: Float): Float = lazyState.animateScrollBy(delta)

    private fun scrollTarget(page: Int, fraction: Float): Pair<Int, Int> {
        val stride = pageStridePx
        val pages = pageCount
        val maxPage = (pages - 1).coerceAtLeast(0)
        val boundedFraction = fraction.coerceIn(-0.5f, 0.5f)
        val raw = page.toDouble() * stride + boundedFraction * stride
        val maxScroll = maxPage.toDouble() * stride
        val pixel = raw.coerceIn(0.0, maxScroll).toFloat().roundToIntCompat()
        val index = (pixel / stride).coerceIn(0, maxPage)
        return index to (pixel - index * stride).coerceAtLeast(0)
    }

    /** Smoothly scrolls to [page]. */
    suspend fun animateScrollToPage(
        page: Int,
        pageOffsetFraction: Float = 0f,
        animationSpec: AnimationSpec? = null,
    ) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (!lazyState.isScrollInProgress) settledPageState = currentPage
        targetPage = target
        val (index, offset) = scrollTarget(target, pageOffsetFraction)
        lazyState.animateScrollToItem(index, offset, animationSpec)
    }

    /** Scrolls to [page] without animation. */
    suspend fun scrollToPage(page: Int, pageOffsetFraction: Float = 0f) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        val (index, offset) = scrollTarget(target, pageOffsetFraction)
        lazyState.scrollToItem(index, offset)
    }

    /** Requests a scroll to [page] during the next measure pass. */
    fun requestScrollToPage(page: Int, pageOffsetFraction: Float = 0f) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        val (index, offset) = scrollTarget(target, pageOffsetFraction)
        lazyState.requestScrollToItem(index, offset)
    }
}

/** Remembers a [PagerState] while keeping its page-count provider current. */
@Composable
fun rememberPagerState(
    initialPage: Int = 0,
    initialPageOffsetFraction: Float = 0f,
    pageCount: () -> Int,
): PagerState {
    val state = rememberSaveable(initialPage, initialPageOffsetFraction, saver = PagerStateSaver) {
        PagerState(initialPage, pageCount).also {
            it.initialPageOffsetFraction = initialPageOffsetFraction.coerceIn(-0.5f, 0.5f)
        }
    }
    state.pageCountProvider = pageCount
    return state
}

private val PagerStateSaver = Saver<PagerState, List<Any?>>(
    save = { listOf(it.currentPage, it.currentPageOffsetFraction) },
    restore = { saved ->
        PagerState((saved.getOrNull(0) as? Number)?.toInt() ?: 0) { 0 }.also { state ->
            state.initialPageOffsetFraction =
                ((saved.getOrNull(1) as? Number)?.toFloat() ?: 0f).coerceIn(-0.5f, 0.5f)
        }
    },
)

/** A horizontally paged lazy container. */
@Composable
fun HorizontalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = Dp.Zero,
    contentPadding: Insets = Insets.Zero,
    beyondViewportPageCount: Int = PagerDefaults.BeyondViewportPageCount,
    userScrollEnabled: Boolean = true,
    verticalAlignment: Alignment = Alignment.CenterStart,
    key: ((page: Int) -> Any?)? = null,
    pageSize: PageSize = PageSize.Fill,
    reverseLayout: Boolean = false,
    flingBehavior: FlingBehavior? = null,
    nestedScrollConnection: NestedScrollConnection? = null,
    content: @Composable PagerScope.(page: Int) -> Unit,
) {
    Pager(
        state = state,
        modifier = modifier,
        horizontal = true,
        pageSpacing = pageSpacing,
        contentPadding = contentPadding,
        beyondViewportPageCount = beyondViewportPageCount,
        userScrollEnabled = userScrollEnabled,
        alignment = verticalAlignment,
        key = key,
        pageSize = pageSize,
        reverseLayout = reverseLayout,
        flingBehavior = flingBehavior,
        nestedScrollConnection = nestedScrollConnection,
        content = content,
    )
}

/** A vertically paged lazy container. */
@Composable
fun VerticalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = Dp.Zero,
    contentPadding: Insets = Insets.Zero,
    beyondViewportPageCount: Int = PagerDefaults.BeyondViewportPageCount,
    userScrollEnabled: Boolean = true,
    horizontalAlignment: Alignment = Alignment.TopStart,
    key: ((page: Int) -> Any?)? = null,
    pageSize: PageSize = PageSize.Fill,
    reverseLayout: Boolean = false,
    flingBehavior: FlingBehavior? = null,
    nestedScrollConnection: NestedScrollConnection? = null,
    content: @Composable PagerScope.(page: Int) -> Unit,
) {
    Pager(
        state = state,
        modifier = modifier,
        horizontal = false,
        pageSpacing = pageSpacing,
        contentPadding = contentPadding,
        beyondViewportPageCount = beyondViewportPageCount,
        userScrollEnabled = userScrollEnabled,
        alignment = horizontalAlignment,
        key = key,
        pageSize = pageSize,
        reverseLayout = reverseLayout,
        flingBehavior = flingBehavior,
        nestedScrollConnection = nestedScrollConnection,
        content = content,
    )
}

@Composable
private fun Pager(
    state: PagerState,
    modifier: Modifier,
    horizontal: Boolean,
    pageSpacing: Dp,
    contentPadding: Insets,
    beyondViewportPageCount: Int,
    userScrollEnabled: Boolean,
    alignment: Alignment,
    key: ((page: Int) -> Any?)?,
    pageSize: PageSize,
    reverseLayout: Boolean,
    flingBehavior: FlingBehavior?,
    nestedScrollConnection: NestedScrollConnection?,
    content: @Composable PagerScope.(page: Int) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        // Lazy layout sizes pages against the content area left after padding.
        val mainPadding = if (horizontal) contentPadding.horizontal else contentPadding.vertical
        val availableMain = ((if (horizontal) maxWidth else maxHeight) - mainPadding).coerceAtLeast(Dp.Zero)
        val pageMainSize = when (pageSize) {
            PageSize.Fill -> availableMain
            is PageSize.Fixed -> pageSize.pageSize.coerceAtLeast(Dp.Zero)
        }
        val pageSizePx = with(density) { pageMainSize.toPx() }.roundToIntCompat().coerceAtLeast(1)
        val spacingPx = with(density) { pageSpacing.toPx() }.roundToIntCompat().coerceAtLeast(0)
        state.pageSizePx = pageSizePx
        state.pageSpacingPx = spacingPx
        state.horizontal = horizontal
        state.beyondViewportPageCount = beyondViewportPageCount
        state.beforeContentPaddingPx = with(density) {
            (if (horizontal) contentPadding.left else contentPadding.top).roundToPx()
        }
        state.afterContentPaddingPx = with(density) {
            (if (horizontal) contentPadding.right else contentPadding.bottom).roundToPx()
        }
        val count = state.pageCount
        val lazy = state.lazyState
        val beyond = beyondViewportPageCount.coerceAtLeast(0).toFloat()
        val cacheWindow = if (beyond > 0f) {
            LazyLayoutCacheWindow(
                ahead = pageMainSize * beyond,
                behind = pageMainSize * beyond,
            )
        } else {
            DefaultLazyCacheWindow
        }
        val latestContent = rememberUpdatedState(content)
        DisposableEffect(lazy, flingBehavior) {
            val handler: (suspend (Float) -> Unit)? = flingBehavior?.let { behavior ->
                { velocity: Float ->
                    val scope = object : ScrollScope {
                        override fun scrollBy(pixels: Float): Float = lazy.consumeForFling(pixels)
                    }
                    with(behavior) { scope.performFling(velocity) }.let { }
                }
            }
            lazy.drag.customFling = handler
            onDispose {
                if (lazy.drag.customFling === handler) lazy.drag.customFling = null
            }
        }
        LaunchedEffect(state, count, pageSizePx) {
            var wasScrolling = false
            snapshotFlow { lazy.isScrolling }.collect { scrolling ->
                if (scrolling && !wasScrolling) {
                    state.onScrollStarted()
                }
                if (wasScrolling && !scrolling) {
                    val index = lazy.firstVisibleItemIndex
                    val offset = lazy.firstVisibleItemScrollOffset
                    val stride = (state.pageSizePx + state.pageSpacingPx).coerceAtLeast(1)
                    if (state.pageSizePx > 0) {
                        val next = (index + if (offset > stride / 2) 1 else 0)
                            .coerceIn(0, (count - 1).coerceAtLeast(0))
                        if (next != index || offset != 0) state.animateToSettledPage(next)
                        state.onScrollSettled()
                    }
                }
                wasScrolling = scrolling
            }
        }
        if (count <= 0) {
            Box(Modifier.fillMaxSize()) {}
            return@BoxWithConstraints
        }
        SideEffect {
            if (!state.initialOffsetApplied) {
                state.initialOffsetApplied = true
                val fraction = state.initialPageOffsetFraction.coerceIn(-0.5f, 0.5f)
                if (fraction != 0f) {
                    val stride = (pageSizePx + spacingPx).coerceAtLeast(1)
                    val base = lazy.firstVisibleItemIndex.coerceIn(0, count - 1)
                    val index = if (fraction < 0f && base > 0) base - 1 else base
                    val offsetPx = when {
                        fraction >= 0f -> (fraction * stride).roundToIntCompat()
                        base > 0 -> ((1f + fraction) * stride).roundToIntCompat()
                        else -> 0
                    }
                    lazy.requestScrollToItem(index, offsetPx.coerceAtLeast(0))
                }
            }
        }
        if (horizontal) {
            LazyRow(
                modifier = Modifier.fillMaxSize().let { base ->
                    if (nestedScrollConnection != null) base.nestedScroll(nestedScrollConnection) else base
                },
                state = lazy,
                contentPadding = contentPadding,
                verticalAlignment = alignment,
                horizontalArrangement = HorizontalArrangement.spacedBy(pageSpacing),
                userScrollEnabled = userScrollEnabled,
                cacheWindow = cacheWindow,
                reverseLayout = reverseLayout,
            ) {
                items(count, key = key) { page ->
                    Box(Modifier.width(pageMainSize).fillMaxHeight()) {
                        latestContent.value.invoke(DefaultPagerScope, page)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().let { base ->
                    if (nestedScrollConnection != null) base.nestedScroll(nestedScrollConnection) else base
                },
                state = lazy,
                contentPadding = contentPadding,
                horizontalAlignment = alignment,
                verticalArrangement = VerticalArrangement.spacedBy(pageSpacing),
                userScrollEnabled = userScrollEnabled,
                cacheWindow = cacheWindow,
                reverseLayout = reverseLayout,
            ) {
                items(count, key = key) { page ->
                    Box(Modifier.height(pageMainSize).fillMaxWidth()) {
                        latestContent.value.invoke(DefaultPagerScope, page)
                    }
                }
            }
        }
    }
}
