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
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyGridTest {

    @Test
    fun fixedGridVirtualizesRowsAndScrolls() {
        val state = LazyGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.size(300.dp, 300.dp),
                    state = state,
                ) {
                    items(300) { index ->
                        Box(Modifier.fillMaxWidth().height(40.dp)) {}
                    }
                }
            }
            composition.render(300, 300)
            composition.render(300, 300)
            assertEquals(3, state.columns)
            val visible = state.layoutInfo.visibleItems
            assertTrue(visible.isNotEmpty())
            assertEquals(0, visible.first().index)
            assertEquals(visible.first().index, 0)
            assertTrue(visible.size < 40, "composed ${visible.size} grid items")
            assertTrue(visible.map { it.column }.toSet().containsAll((0..2).toList()))

            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(150f, 150f),
                    scrollDelta = 200f,
                ),
            )
            composition.render(300, 300)
            composition.render(300, 300)
            assertTrue(state.firstVisibleItemIndex > 0, "grid did not scroll")
        } finally {
            composition.close()
        }
    }

    @Test
    fun adaptiveGridSettlesAfterMeasuringTheViewport() {
        val state = LazyGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(80.dp),
                    modifier = Modifier.size(300.dp, 300.dp),
                    state = state,
                ) {
                    items(100) { index ->
                        Box(Modifier.fillMaxWidth().height(40.dp)) {}
                    }
                }
            }
            composition.render(300, 300)
            composition.render(300, 300)
            assertEquals(3, state.columns)
            assertTrue(state.layoutInfo.visibleItems.isNotEmpty())
        } finally {
            composition.close()
        }
    }

    @Test
    fun scrollToItemSelectsTheContainingRow() {
        val state = LazyGridState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(300.dp, 300.dp),
                    state = state,
                ) {
                    items(100) { index ->
                        Box(Modifier.fillMaxWidth().height(40.dp)) {}
                    }
                }
            }
            composition.render(300, 300)
            composition.render(300, 300)
            state.scrollToItem(20)
            composition.render(300, 300)
            composition.render(300, 300)
            val first = state.layoutInfo.visibleItems.firstOrNull()
            assertTrue(first != null)
            assertTrue(first.index >= 18 && first.index <= 20, "first item ${first.index}")
        } finally {
            composition.close()
        }
    }

    @Test
    fun trailingPartialRowReportsExactRowsAndScrollsToBottomWithoutRebound() {
        val state = LazyGridState()
        val ui = UiComposition()
        try {
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.size(300.dp, 200.dp), state) {
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(24.dp)) {}
                    }
                    items(41) { Box(Modifier.fillMaxWidth().height(40.dp)) {} }
                }
            }
            repeat(2) { ui.render(300, 200) }
            assertEquals(15, state.layoutInfo.rows, "header plus ceil(41 / 3) result rows")
            ui.pointerEvent(PointerEvent(PointerEventType.Scroll, Offset(150f, 100f), scrollDelta = 10_000f))
            ui.render(300, 200)
            assertEquals(15, state.layoutInfo.rows)
            val bottom = state.layoutInfo.visibleItems
            assertTrue(bottom.any { it.index == 41 }, "the last result row must stay visible at the bottom")
            val settled = state.firstVisibleItemScrollOffset
            ui.render(300, 200)
            assertEquals(15, state.layoutInfo.rows)
            assertEquals(settled, state.firstVisibleItemScrollOffset)
            assertTrue(state.layoutInfo.visibleItems.any { it.index == 41 })
        } finally {
            ui.close()
        }
    }

    @Test
    fun horizontalGridPacksSpansAndScrollsAlongWidth() {
        val state = LazyGridState()
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyHorizontalGrid(GridCells.Fixed(3), Modifier.size(65.dp, 90.dp), state) {
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.size(30.dp)) {} }
                    items(listOf(2, 2, 1), span = { GridItemSpan(it) }) { Box(Modifier.size(30.dp)) {} }
                    items(100) { Box(Modifier.size(30.dp)) {} }
                }
            }
            repeat(3) { ui.render(65, 90) }
            val cells = state.layoutInfo.visibleItems
            assertEquals(listOf(0, 1, 2, 3), cells.map { it.index })
            assertEquals(listOf(0, 1, 2, 2), cells.map { it.column })
            assertEquals(listOf(0, 0, 0, 2), cells.map { it.row })
            assertEquals(listOf(3, 2, 2, 1), cells.map { it.span })
            assertEquals(listOf(0, 30, 60, 60), cells.map { it.offset })
            ui.pointerEvent(PointerEvent(PointerEventType.Scroll, Offset(20f, 20f), scrollDelta = 30f))
            repeat(2) { ui.render(65, 90) }
            assertEquals(1, state.firstVisibleItemIndex)
            state.scrollToItem(99)
            repeat(3) { ui.render(65, 90) }
            assertTrue(99 in state.layoutInfo.visibleItemIndices)
        } finally { ui.close() }
    }

    @Test
    fun diagonalWheelRoutesEachAxisToItsOwnViewport() {
        val parent = ScrollState()
        val grid = LazyGridState()
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(parent)) {
                    Box(Modifier.size(100.dp, 240.dp)) {
                        LazyHorizontalGrid(GridCells.Fixed(1), Modifier.size(100.dp, 80.dp), grid) {
                            items(100) { Box(Modifier.size(20.dp)) {} }
                        }
                    }
                }
            }
            repeat(3) { ui.render(100, 100) }
            fun wheel(dx: Float, dy: Float) {
                ui.pointerEvent(PointerEvent(PointerEventType.Scroll, Offset(10f, 20f), scrollDelta = dy, scrollDeltaX = dx))
                repeat(2) { ui.render(100, 100) }
            }
            wheel(0f, 12f)
            assertEquals(12, parent.value)
            assertEquals(0, grid.firstVisibleItemIndex)
            wheel(60f, 7f)
            assertEquals(19, parent.value)
            assertEquals(3, grid.firstVisibleItemIndex)
            wheel(-20f, 0f)
            assertEquals(19, parent.value)
            assertEquals(2, grid.firstVisibleItemIndex)
        }
    }

    @Test
    fun adaptiveRegroupingKeepsCellStateAndClearsOldCrossAxisMeasurements() {
        val state = LazyGridState()
        val edits = mutableMapOf<Int, MutableIntState>()
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyVerticalGrid(GridCells.Adaptive(40.dp), Modifier.fillMaxSize(), state) {
                    items(100, key = { it }) { id ->
                        edits[id] = rememberSaveable { mutableIntStateOf(0) }
                        Layout(measurePolicy = MeasurePolicy { scope, _, constraints ->
                            scope.layout(constraints.maxWidth, constraints.maxWidth / 2)
                        }) {}
                    }
                }
            }
            repeat(3) { ui.render(120, 60) }
            edits.getValue(4).value = 42
            repeat(3) { ui.render(100, 60) }
            assertEquals(2, state.columns)
            val cell = state.layoutInfo.visibleItems.first { it.index == 4 }
            assertEquals(2, cell.row)
            assertEquals(25, cell.size)
            state.scrollToItem(80)
            repeat(3) { ui.render(100, 60) }
            edits.clear()
            state.scrollToItem(4)
            repeat(3) { ui.render(100, 60) }
            assertEquals(42, edits.getValue(4).value)
        } finally { ui.close() }
    }

    @Test
    fun jumpsReusePackedLinesAndReactiveSpansInvalidateThem() {
        val state = LazyGridState()
        var wide by mutableStateOf(false)
        var spanReads = 0
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), state) {
                    item(span = { GridItemSpan(if (wide) 3 else 1) }) { Box(Modifier.height(20.dp)) {} }
                    items(2_000, span = { spanReads++; GridItemSpan(1) }) { Box(Modifier.height(20.dp)) {} }
                }
            }
            repeat(3) { ui.render(120, 60) }
            state.scrollToItem(1500)
            repeat(3) { ui.render(120, 60) }
            assertEquals(1500, state.firstVisibleItemIndex)
            spanReads = 0
            state.scrollToItem(1512)
            repeat(3) { ui.render(120, 60) }
            assertTrue(spanReads < 80, "Revisited $spanReads spans for a four-line jump")
            wide = true
            repeat(3) { ui.render(120, 60) }
            val item = state.layoutInfo.visibleItems.first { it.index == 1512 }
            assertEquals(504, item.row)
            assertEquals(2, item.column)
        } finally { ui.close() }
    }
}
