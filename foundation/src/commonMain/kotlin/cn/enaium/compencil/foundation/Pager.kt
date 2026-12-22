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

/** Horizontal or vertical pager state backed by a lazy scrolling position. */
class PagerState(
    initialPage: Int = 0,
    internal var pageCountProvider: () -> Int = { 0 },
) {
    internal val lazyState = LazyListState(initialPage.coerceAtLeast(0))
    internal var pageSizePx by mutableStateOf(0)
    internal var pageSpacingPx by mutableStateOf(0)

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

    /** Fractional offset from [currentPage], in the range (-0.5, 0.5]. */
    val currentPageOffsetFraction: Float
        get() {
            val stride = pageStridePx
            val raw = lazyState.firstVisibleItemScrollOffset.toFloat() / stride
            return if (raw > 0.5f) raw - 1f else raw
        }

    /** The page most recently targetted by a scroll or animation. */
    var targetPage: Int by mutableStateOf(initialPage)
        private set

    /** Whether a drag or fling is currently in progress. */
    val isScrollInProgress: Boolean get() = lazyState.isScrollInProgress

    /** Smoothly scrolls to [page]. */
    suspend fun animateScrollToPage(page: Int) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        lazyState.animateScrollToItem(target)
    }

    /** Scrolls to [page] without animation. */
    suspend fun scrollToPage(page: Int) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        lazyState.scrollToItem(target)
    }

    /** Requests a scroll to [page] during the next measure pass. */
    fun requestScrollToPage(page: Int) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        targetPage = target
        lazyState.requestScrollToItem(target)
    }
}

/** Remembers a [PagerState] while keeping its page-count provider current. */
@Composable
fun rememberPagerState(
    initialPage: Int = 0,
    pageCount: () -> Int,
): PagerState {
    val state = remember(initialPage) { PagerState(initialPage, pageCount) }
    state.pageCountProvider = pageCount
    return state
}

/** A horizontally paged lazy container. */
@Composable
fun HorizontalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = Dp.Zero,
    userScrollEnabled: Boolean = true,
    verticalAlignment: Alignment = Alignment.CenterStart,
    content: @Composable (page: Int) -> Unit,
) {
    Pager(
        state = state,
        modifier = modifier,
        horizontal = true,
        pageSpacing = pageSpacing,
        userScrollEnabled = userScrollEnabled,
        alignment = verticalAlignment,
        content = content,
    )
}

/** A vertically paged lazy container. */
@Composable
fun VerticalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageSpacing: Dp = Dp.Zero,
    userScrollEnabled: Boolean = true,
    horizontalAlignment: Alignment = Alignment.TopStart,
    content: @Composable (page: Int) -> Unit,
) {
    Pager(
        state = state,
        modifier = modifier,
        horizontal = false,
        pageSpacing = pageSpacing,
        userScrollEnabled = userScrollEnabled,
        alignment = horizontalAlignment,
        content = content,
    )
}

@Composable
private fun Pager(
    state: PagerState,
    modifier: Modifier,
    horizontal: Boolean,
    pageSpacing: Dp,
    userScrollEnabled: Boolean,
    alignment: Alignment,
    content: @Composable (page: Int) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val pageMainSize = if (horizontal) maxWidth else maxHeight
        val pageSizePx = with(density) { pageMainSize.toPx() }.roundToIntCompat().coerceAtLeast(1)
        val spacingPx = with(density) { pageSpacing.toPx() }.roundToIntCompat().coerceAtLeast(0)
        state.pageSizePx = pageSizePx
        state.pageSpacingPx = spacingPx
        val count = state.pageCount
        val lazy = state.lazyState
        val latestContent = rememberUpdatedState(content)
        LaunchedEffect(state, count, pageSizePx) {
            var wasScrolling = false
            snapshotFlow { lazy.isScrollInProgress }.collect { scrolling ->
                if (wasScrolling && !scrolling) {
                    val index = lazy.firstVisibleItemIndex
                    val offset = lazy.firstVisibleItemScrollOffset
                    val stride = (state.pageSizePx + state.pageSpacingPx).coerceAtLeast(1)
                    if (state.pageSizePx > 0) {
                        val next = (index + if (offset > stride / 2) 1 else 0)
                            .coerceIn(0, (count - 1).coerceAtLeast(0))
                        if (next != index || offset != 0) lazy.animateScrollToItem(next)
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
                verticalAlignment = alignment,
                horizontalArrangement = HorizontalArrangement.spacedBy(pageSpacing),
                userScrollEnabled = userScrollEnabled,
            ) {
                items(count, key = { it }) { page ->
                    Box(Modifier.width(pageMainSize).fillMaxHeight()) {
                        latestContent.value(page)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = lazy,
                horizontalAlignment = alignment,
                verticalArrangement = VerticalArrangement.spacedBy(pageSpacing),
                userScrollEnabled = userScrollEnabled,
            ) {
                items(count, key = { it }) { page ->
                    Box(Modifier.height(pageMainSize).fillMaxWidth()) {
                        latestContent.value(page)
                    }
                }
            }
        }
    }
}
