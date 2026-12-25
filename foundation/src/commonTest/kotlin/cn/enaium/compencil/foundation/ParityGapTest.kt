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
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.NestedScrollSource
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParityGapTest {

    @Test
    fun lazyColumnAndRowReverseLayoutMirrorAndExposeLayoutInfo() {
        val bounds = arrayOfNulls<Rect>(3)
        val rowBounds = arrayOfNulls<Rect>(3)
        val rtlReverseBounds = arrayOfNulls<Rect>(3)
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 200.dp), state = state, reverseLayout = true) {
                    items(3) { index ->
                        Box(Modifier.fillMaxWidth().height(50.dp).onPlaced { bounds[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(2) { ui.render(100, 200) }
            assertEquals(150f, bounds[0]!!.top)
            assertEquals(100f, bounds[1]!!.top)
            assertEquals(50f, bounds[2]!!.top)
            assertTrue(state.layoutInfo.reverseLayout)
            assertEquals(Orientation.Vertical, state.layoutInfo.orientation)
            assertEquals(200, state.layoutInfo.mainAxisSize)
            assertEquals(150, state.layoutInfo.visibleItems.first { it.index == 0 }.offset)
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyRow(Modifier.size(200.dp, 50.dp), reverseLayout = true) {
                    items(3) { index ->
                        Box(Modifier.size(50.dp, 50.dp).onPlaced { rowBounds[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(2) { ui.render(200, 50) }
            assertEquals(150f, rowBounds[0]!!.left)
            assertEquals(100f, rowBounds[1]!!.left)
            assertEquals(50f, rowBounds[2]!!.left)
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                LazyRow(Modifier.size(200.dp, 50.dp), reverseLayout = true) {
                    items(3) { index ->
                        Box(Modifier.size(50.dp, 50.dp).onPlaced { rtlReverseBounds[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(2) { ui.render(200, 50) }
            assertEquals(0f, rtlReverseBounds[0]!!.left)
            assertEquals(50f, rtlReverseBounds[1]!!.left)
            assertEquals(100f, rtlReverseBounds[2]!!.left)
        }
    }

    @Test
    fun lazyGridAndStaggeredGridReverseLayoutPlaceFromTheEnd() {
        val gridBounds = arrayOfNulls<Rect>(4)
        val gridState = LazyGridState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(100.dp, 100.dp),
                    state = gridState,
                    reverseLayout = true,
                ) {
                    items(4) { index ->
                        Box(Modifier.fillMaxWidth().height(40.dp).onPlaced { gridBounds[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(2) { ui.render(100, 100) }
            assertEquals(60f, gridBounds[0]!!.top)
            assertEquals(20f, gridBounds[2]!!.top)
            assertTrue(gridState.layoutInfo.reverseLayout)
            assertEquals(Orientation.Vertical, gridState.layoutInfo.orientation)
        }
        val staggeredBounds = arrayOfNulls<Rect>(4)
        val staggeredState = LazyStaggeredGridState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(100.dp, 200.dp),
                    state = staggeredState,
                    reverseLayout = true,
                ) {
                    items(4) { index ->
                        Box(Modifier.fillMaxWidth().height(50.dp).onPlaced { staggeredBounds[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(2) { ui.render(100, 200) }
            assertEquals(150f, staggeredBounds[0]!!.top)
            assertEquals(150f, staggeredBounds[1]!!.top)
            assertEquals(100f, staggeredBounds[2]!!.top)
            assertTrue(staggeredState.layoutInfo.reverseLayout)
        }
    }

    @Test
    fun pagerSupportsFixedPageSizeBoundedOffsetsAndSettledPage() {
        val state = PagerState(0) { 6 }
        val bounds = arrayOfNulls<Rect>(6)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(
                    state = state,
                    modifier = Modifier.size(200.dp, 80.dp),
                    pageSize = PageSize.Fixed(50.dp),
                ) { page ->
                    Box(Modifier.fillMaxSize().onPlaced { bounds[page] = it.boundsInRoot() }) {}
                }
            }
            repeat(3) { ui.render(200, 80) }
            assertEquals(50, state.pageSizePx)
            assertEquals(0f, bounds[0]!!.left)
            assertEquals(50f, bounds[1]!!.left)
            assertEquals(100f, bounds[2]!!.left)
            assertEquals(150f, bounds[3]!!.left)

            state.requestScrollToPage(2)
            repeat(3) { ui.render(200, 80) }
            assertEquals(2, state.currentPage)
            assertEquals(2, state.settledPage)
            assertEquals(2, state.targetPage)
            assertEquals(0f, bounds[2]!!.left)
        }
    }

    @Test
    fun pagerReverseLayoutAndPaginatedFractionalOffsetsAreBounded() {
        val reverseState = PagerState(0) { 6 }
        val reverseBounds = arrayOfNulls<Rect>(6)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(
                    state = reverseState,
                    modifier = Modifier.size(100.dp, 80.dp),
                    pageSize = PageSize.Fixed(50.dp),
                    reverseLayout = true,
                ) { page ->
                    Box(Modifier.fillMaxSize().onPlaced { reverseBounds[page] = it.boundsInRoot() }) {}
                }
            }
            repeat(3) { ui.render(100, 80) }
            assertEquals(50f, reverseBounds[0]!!.left)
            assertEquals(0f, reverseBounds[1]!!.left)
            reverseState.requestScrollToPage(2)
            repeat(3) { ui.render(100, 80) }
            assertEquals(2, reverseState.currentPage)
            assertEquals(50f, reverseBounds[2]!!.left)
        }

        val state = PagerState(0) { 3 }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(state, Modifier.size(100.dp, 80.dp)) { _ ->
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            state.requestScrollToPage(1, 0.25f)
            repeat(3) { ui.render(100, 80) }
            assertEquals(1, state.currentPage)
            assertEquals(0.25f, state.currentPageOffsetFraction, 0.01f)

            state.requestScrollToPage(1, -0.25f)
            repeat(3) { ui.render(100, 80) }
            assertEquals(1, state.currentPage)
            assertEquals(-0.25f, state.currentPageOffsetFraction, 0.01f)

            state.requestScrollToPage(2, 5f)
            repeat(3) { ui.render(100, 80) }
            assertEquals(2, state.currentPage)
            assertEquals(0f, state.currentPageOffsetFraction, 0.01f)
        }
    }

    @Test
    fun scrollbarAdapterReportsBoundsAndThumbDragScrolls() {
        val scrollState = ScrollState()
        var adapter: ScrollbarAdapter? = null
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Box(Modifier.size(120.dp, 100.dp)) {
                    Column(Modifier.size(100.dp, 100.dp).verticalScroll(scrollState)) {
                        Spacer(Modifier.height(300.dp))
                    }
                    val scrollbarAdapter = rememberScrollbarAdapter(scrollState)
                    adapter = scrollbarAdapter
                    VerticalScrollbar(
                        scrollbarAdapter,
                        Modifier.size(12.dp, 100.dp).align(Alignment.CenterEnd),
                    )
                }
            }
            repeat(2) { ui.render(120, 100) }
            assertEquals(300.0, adapter!!.contentSize, 0.1)
            assertEquals(100.0, adapter!!.viewportSize, 0.1)
            assertEquals(0.0, adapter!!.scrollOffset, 0.1)

            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(114f, 20f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(114f, 60f), uptimeMillis = 100))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(114f, 60f), uptimeMillis = 200))
            repeat(2) { ui.render(120, 100) }
            assertTrue(scrollState.value > 0, "dragging the thumb should advance scroll state")
            assertTrue(adapter!!.scrollOffset > 0.0)
        }
    }

    @Test
    fun scrollableConsumesDragAndWheelAndTracksInProgress() {
        val deltas = mutableListOf<Float>()
        var stateRef: ScrollableState? = null
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                val scrollableState = rememberScrollableState { delta ->
                    deltas += delta
                    delta
                }
                stateRef = scrollableState
                Box(Modifier.size(100.dp, 100.dp).scrollable(scrollableState, Orientation.Vertical)) {}
            }
            repeat(2) { ui.render(100, 100) }
            assertTrue(!stateRef!!.isScrollInProgress)

            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 80f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 30f), uptimeMillis = 500))
            assertTrue(deltas.isNotEmpty(), "drag should dispatch a scroll delta")
            assertTrue(deltas.sum() > 0f)
            assertTrue(stateRef!!.isScrollInProgress)
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 30f), uptimeMillis = 1000))
            repeat(2) { ui.render(100, 100) }
            assertTrue(!stateRef!!.isScrollInProgress)

            deltas.clear()
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = 30f,
                ),
            )
            assertEquals(30f, deltas.single(), 0.01f)
        }
    }

    @Test
    fun contextualFlowRowHonorsSpans() {
        val bounds = arrayOfNulls<Rect>(3)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                ContextualFlowRow(
                    itemsCount = 3,
                    modifier = Modifier.size(100.dp, 100.dp),
                    maxItemsInEachRow = 2,
                ) { index ->
                    Box(
                        Modifier.span(if (index == 0) 2 else 1)
                            .size(10.dp, 10.dp)
                            .onPlaced { bounds[index] = it.boundsInRoot() },
                    ) {}
                }
            }
            repeat(2) { ui.render(100, 100) }
            assertEquals(0f, bounds[0]!!.top)
            assertEquals(10f, bounds[1]!!.top)
            assertEquals(0f, bounds[1]!!.left)
            assertEquals(10f, bounds[2]!!.top)
            assertEquals(50f, bounds[2]!!.left)
        }
    }

    @Test
    fun dragAndDropSourceDeliversCallbacksToTarget() {
        val events = mutableListOf<String>()
        var payload: Any? = null
        val target = object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                events += "started"
            }

            override fun onEntered(event: DragAndDropEvent) {
                events += "entered"
            }

            override fun onMove(event: DragAndDropEvent) {
                events += "move"
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                events += "drop"
                payload = event.payload
                return true
            }
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Row(Modifier.size(200.dp, 100.dp)) {
                    Box(Modifier.size(100.dp, 100.dp).dragAndDropSource(payload = { "payload" })) {}
                    Box(
                        Modifier.size(100.dp, 100.dp)
                            .dragAndDropTarget(shouldStartDragAndDrop = { true }, target = target),
                    ) {}
                }
            }
            repeat(2) { ui.render(200, 100) }
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 50f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(150f, 50f), uptimeMillis = 100))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(150f, 50f), uptimeMillis = 200))
            assertTrue(events.contains("entered"), "target should be entered, got $events")
            assertTrue(events.contains("move"))
            assertTrue(events.contains("drop"))
            assertEquals("payload", payload)
        }
    }

    @Test
    fun prefetchSchedulerIsBoundedAndUsesNestedScrollHook() {
        val scheduler = LazyLayoutPrefetchState(maxPrefetchCount = 2)
        val handle = scheduler.schedulePrefetch(1)
        scheduler.schedulePrefetch(2)
        scheduler.schedulePrefetch(2)
        scheduler.schedulePrefetch(3)
        assertEquals(listOf(2, 3), scheduler.scheduledIndices)
        handle.cancel()
        assertEquals(listOf(2, 3), scheduler.scheduledIndices)
        scheduler.setScrollPrefetch { _, _ -> scheduler.schedulePrefetch(9) }
        scheduler.nestedScrollConnection.onPreScroll(Offset(0f, 10f), NestedScrollSource.Wheel)
        assertEquals(listOf(3, 9), scheduler.scheduledIndices)
    }
}
