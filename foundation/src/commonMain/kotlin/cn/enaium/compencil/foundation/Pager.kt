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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BoxWithConstraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.width
import kotlinx.coroutines.flow.collect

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

/** Horizontal or vertical pager state backed by a lazy scrolling position. */
class PagerState(
    initialPage: Int = 0,
    internal var pageCountProvider: () -> Int = { 0 },
) {
    internal val lazyState = LazyListState(initialPage.coerceAtLeast(0))
    internal var pageSizePx by mutableStateOf(0)
    internal var pageSpacingPx by mutableStateOf(0)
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
    var targetPage: Int by mutableStateOf(initialPage)
        private set

    /** Whether a drag, fling, or animation is currently in progress. */
    val isScrollInProgress: Boolean get() = lazyState.isScrollInProgress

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
    suspend fun animateScrollToPage(page: Int, pageOffsetFraction: Float = 0f) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (!lazyState.isScrollInProgress) settledPageState = currentPage
        targetPage = target
        val (index, offset) = scrollTarget(target, pageOffsetFraction)
        lazyState.animateScrollToItem(index, offset)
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
    pageCount: () -> Int,
): PagerState {
    val state = rememberSaveable(initialPage, saver = PagerStateSaver) {
        PagerState(initialPage, pageCount)
    }
    state.pageCountProvider = pageCount
    return state
}

private val PagerStateSaver = Saver<PagerState, Int>(
    save = { it.currentPage },
    restore = { PagerState(it) { 0 } },
)

/** A horizontally paged lazy container. */
@Composable
fun HorizontalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = Dp.Zero,
    contentPadding: Insets = Insets.Zero,
    beyondViewportPageCount: Int = 0,
    userScrollEnabled: Boolean = true,
    verticalAlignment: Alignment = Alignment.CenterStart,
    key: ((page: Int) -> Any?)? = null,
    pageSize: PageSize = PageSize.Fill,
    reverseLayout: Boolean = false,
    content: @Composable (page: Int) -> Unit,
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
    beyondViewportPageCount: Int = 0,
    userScrollEnabled: Boolean = true,
    horizontalAlignment: Alignment = Alignment.TopStart,
    key: ((page: Int) -> Any?)? = null,
    pageSize: PageSize = PageSize.Fill,
    reverseLayout: Boolean = false,
    content: @Composable (page: Int) -> Unit,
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
    content: @Composable (page: Int) -> Unit,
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
        if (horizontal) {
            LazyRow(
                modifier = Modifier.fillMaxSize(),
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
                        latestContent.value(page)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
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
                        latestContent.value(page)
                    }
                }
            }
        }
    }
}
