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
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyStaggeredGridTest {

    @Test
    fun variableHeightsPackIntoTheShortestLane() {
        val state = LazyStaggeredGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(200.dp, 300.dp),
                    state = state,
                ) {
                    items(4) { index ->
                        Box(Modifier.fillMaxWidth().height((20 + index * 20).dp)) {}
                    }
                }
            }
            repeat(3) { composition.render(200, 300) }
            val items = state.layoutInfo.visibleItems.associateBy { it.index }
            assertEquals(2, state.layoutInfo.lanes)
            assertEquals(0, items.getValue(0).lane)
            assertEquals(0, items.getValue(0).offset)
            assertEquals(1, items.getValue(1).lane)
            assertEquals(0, items.getValue(1).offset)
            assertEquals(0, items.getValue(2).lane)
            assertEquals(20, items.getValue(2).offset)
            assertEquals(1, items.getValue(3).lane)
            assertEquals(40, items.getValue(3).offset)
        } finally {
            composition.close()
        }
    }

    @Test
    fun staggeredGridKeepsTheFirstItemWithNoAheadWindow() {
        val state = LazyStaggeredGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(200.dp, 200.dp),
                    state = state,
                    cacheWindow = LazyLayoutCacheWindow(
                        aheadFraction = 0f,
                        isNonScrollCachingEnabled = false,
                    ),
                ) {
                    items(1) { index ->
                        Box(Modifier.fillMaxWidth().height(20.dp)) { }
                    }
                }
            }
            composition.render(200, 200)
            assertEquals(listOf(0), state.layoutInfo.visibleItems.map { it.index })
        } finally {
            composition.close()
        }
    }

    @Test
    fun staggeredGridVirtualizesAndScrolls() {
        val state = LazyStaggeredGridState()
        val composed = HashSet<Int>()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(200.dp, 200.dp),
                    state = state,
                ) {
                    items(200) { index ->
                        composed += index
                        Box(Modifier.fillMaxWidth().height((30 + (index % 3) * 20).dp)) {}
                    }
                }
            }
            repeat(3) { composition.render(200, 200) }
            assertTrue(state.layoutInfo.visibleItems.isNotEmpty())
            assertTrue(composed.size < 40, "composed ${composed.size} items")
            composition.pointerEvent(
                PointerEvent(PointerEventType.Scroll, Offset(100f, 100f), scrollDelta = 160f),
            )
            repeat(3) { composition.render(200, 200) }
            assertTrue(state.firstVisibleItemIndex > 0, "staggered grid did not scroll")
            state.scrollToItem(120)
            repeat(3) { composition.render(200, 200) }
            assertTrue(state.layoutInfo.visibleItems.any { it.index >= 120 }, "scrollToItem did not reach the item")
        } finally {
            composition.close()
        }
    }

    @Test
    fun crossAndMainSpacingUseTheirOwnAxes() {
        val state = LazyStaggeredGridState()
        val placed = mutableMapOf<Int, cn.enaium.compencil.geometry.Rect>()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(220.dp, 300.dp),
                    state = state,
                    verticalItemSpacing = 10.dp,
                    horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(20.dp),
                ) {
                    items(4) { index ->
                        Box(Modifier.fillMaxWidth().height(20.dp).onPlaced { placed[index] = it.boundsInRoot() }) {}
                    }
                }
            }
            repeat(3) { composition.render(220, 300) }
            assertEquals(0f, placed.getValue(0).left)
            assertEquals(120f, placed.getValue(1).left)
            assertEquals(30, state.layoutInfo.visibleItems.first { it.index == 2 }.offset)
        } finally {
            composition.close()
        }
    }

    @Test
    fun adaptiveStaggeredGridSettlesOnTheAvailableWidth() {
        val state = LazyStaggeredGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Adaptive(80.dp),
                    modifier = Modifier.size(300.dp, 200.dp),
                    state = state,
                ) {
                    items(30) { Box(Modifier.fillMaxWidth().height(40.dp)) {} }
                }
            }
            repeat(4) { composition.render(300, 200) }
            assertEquals(3, state.layoutInfo.lanes)
            assertTrue(state.layoutInfo.visibleItems.isNotEmpty())
        } finally {
            composition.close()
        }
    }

    @Test
    fun horizontalStaggeredGridPacksVariedWidths() {
        val state = LazyStaggeredGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyHorizontalStaggeredGrid(
                    rows = GridCells.Fixed(2),
                    modifier = Modifier.size(300.dp, 120.dp),
                    state = state,
                ) {
                    items(4) { index ->
                        Box(Modifier.size((30 + index * 10).dp, 40.dp)) {}
                    }
                }
            }
            repeat(3) { composition.render(300, 120) }
            val items = state.layoutInfo.visibleItems.associateBy { it.index }
            assertEquals(2, state.layoutInfo.lanes)
            assertEquals(0, items.getValue(0).lane)
            assertEquals(1, items.getValue(1).lane)
            assertEquals(0, items.getValue(0).offset)
            assertEquals(0, items.getValue(1).offset)
            assertEquals(0, items.getValue(2).lane)
            assertEquals(30, items.getValue(2).offset)
            assertEquals(1, items.getValue(3).lane)
            assertEquals(40, items.getValue(3).offset)
        } finally {
            composition.close()
        }
    }
}
