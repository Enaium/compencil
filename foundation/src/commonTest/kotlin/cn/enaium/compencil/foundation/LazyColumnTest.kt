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
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyColumnTest {

    @Test
    fun composesOnlyTheVisibleWindowAndScrolls() {
        val state = LazyListState()
        val composed = HashSet<Int>()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(count = 500, key = { it }) { index ->
                        composed += index
                        Box(Modifier.fillMaxWidth().height(50.dp)) {}
                    }
                }
            }
            composition.render(300, 400)
            composition.render(300, 400)

            val window = state.layoutInfo.visibleItems
            assertTrue(window.isNotEmpty(), "lazy list must lay out visible items")
            assertEquals(0, window.first().index)
            assertTrue(window.size < 20, "enough items must be virtualized")
            assertTrue(composed.size < 50, "composed ${composed.size} of 500 items")

            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(150f, 200f),
                    scrollDelta = 120f,
                ),
            )
            composition.render(300, 400)
            composition.render(300, 400)

            assertTrue(
                state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0,
                "scroll state did not advance",
            )
            val scrolled = state.layoutInfo.visibleItems
            assertTrue(scrolled.isNotEmpty())
            assertTrue(scrolled.first().index >= state.firstVisibleItemIndex)
            assertTrue(scrolled.first().index > 0, "visible window did not move")
        } finally {
            composition.close()
        }
    }

    @Test
    fun preciseWheelScrollsLazyColumnSmoothly() {
        val state = LazyListState()
        UiComposition().use { composition ->
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(count = 100, key = { it }) { _ ->
                        Box(Modifier.fillMaxWidth().height(50.dp)) {}
                    }
                }
            }
            composition.render(300, 400)
            composition.render(300, 400)
            fun offset(): Int = state.firstVisibleItemIndex * 50 + state.firstVisibleItemScrollOffset
            composition.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(150f, 200f),
                    scrollDelta = 120f,
                    isPreciseWheel = true,
                ),
            )
            assertEquals(0, offset(), "precise wheel must not jump before the next frame")
            composition.sendFrame(16_000_000)
            val first = offset()
            assertTrue(first in 1..60, "precise wheel should ease into the delta: $first")
            composition.sendFrame(32_000_000)
            val second = offset()
            assertTrue(second > first, "precise wheel stopped instead of gliding: $first -> $second")
            var frameTime = 48_000_000L
            repeat(30) {
                composition.sendFrame(frameTime)
                frameTime += 16_000_000L
            }
            assertTrue(offset() in 119..120, "precise wheel did not settle at the target: ${offset()}")
        }
    }

    @Test
    fun lazyItemClickSurvivesJitterBelowTouchSlop() {
        UiComposition().use { composition ->
            composition.density = Density(1f, 1f)
            val state = LazyListState()
            var clicks = 0
            composition.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(20) {
                        Box(Modifier.fillMaxWidth().height(50.dp).clickable { clicks++ }) {}
                    }
                }
            }
            composition.render(300, 400)
            composition.render(300, 400)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(150f, 25f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(150f, 26f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(150f, 26f)))
            assertEquals(1, clicks)
            assertEquals(0, state.firstVisibleItemIndex)
        }
    }

    @Test
    fun dragScrollsLazyColumn() {
        val state = LazyListState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(100) { index ->
                        Box(Modifier.fillMaxWidth().height(50.dp)) {}
                    }
                }
            }
            composition.render(300, 400)
            composition.render(300, 400)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(150f, 250f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(150f, 100f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(150f, 100f)))
            composition.render(300, 400)
            composition.render(300, 400)
            assertTrue(
                state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0,
                "drag did not scroll the lazy column",
            )
        } finally {
            composition.close()
        }
    }

    @Test
    fun lazyRowWrapsItsCrossAxisInsideAVerticalColumn() {
        val state = LazyListState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                Column(Modifier.fillMaxSize()) {
                    LazyRow(Modifier.fillMaxWidth(), state = state) {
                        items(3) { Box(Modifier.size(40.dp, 32.dp)) {} }
                    }
                }
            }
            repeat(3) { composition.render(200, 200) }
            assertEquals(32, state.viewportHeight, "an unconstrained LazyRow must wrap to its item height")
            assertTrue(state.layoutInfo.visibleItems.isNotEmpty())
        } finally {
            composition.close()
        }
    }

    @Test
    fun lazyRowScrollsAcrossTheMainAxis() {
        val state = LazyListState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyRow(Modifier.size(300.dp, 100.dp), state = state) {
                    items(100) { index ->
                        Box(Modifier.size(80.dp, 50.dp)) {}
                    }
                }
            }
            composition.render(300, 100)
            composition.render(300, 100)
            assertTrue(state.layoutInfo.visibleItems.isNotEmpty())
            assertTrue(state.layoutInfo.visibleItems.size < 15)
            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(150f, 50f),
                    scrollDelta = 100f,
                ),
            )
            composition.render(300, 100)
            composition.render(300, 100)
            assertTrue(
                state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0,
                "lazy row scroll did not advance",
            )
        } finally {
            composition.close()
        }
    }

    @Test
    fun scrollToItemPositionsAnIndex() {
        val state = LazyListState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(100) { index ->
                        Box(Modifier.fillMaxWidth().height(40.dp)) {}
                    }
                }
            }
            composition.render(300, 300)
            composition.render(300, 300)
            state.scrollToItem(20, 0)
            composition.render(300, 300)
            composition.render(300, 300)
            val first = state.layoutInfo.visibleItems.firstOrNull()
            assertTrue(first != null)
            assertEquals(20, first.index)
        } finally {
            composition.close()
        }
    }

    @Test
    fun billionItemJumpUsesLocalIntervalIndicesAndOnlyKeysTheViewport() {
        val state = LazyListState()
        val composed = mutableSetOf<Int>()
        var keys = 0
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state) {
                    item { Box(Modifier.height(20.dp)) {} }
                    items(listOf("a", "b"), key = { it }) { Box(Modifier.height(20.dp)) {} }
                    items(1_000_000_000, key = {
                        check(++keys < 200) { "Key enumeration reached index $it" }
                        it
                    }) { local ->
                        composed.add(local)
                        Box(Modifier.height(20.dp)) {}
                    }
                }
            }
            repeat(3) { ui.render(80, 100) }
            composed.clear()
            state.scrollToItem(900_000_003)
            repeat(3) { ui.render(80, 100) }
            assertEquals((900_000_000..900_000_004).toList(), state.layoutInfo.visibleItems.map { it.key })
            assertTrue(900_000_000 in composed)
            assertTrue(composed.max() in 900_000_005..900_000_007, "prefetched $composed")
            composed.clear()
            repeat(3) { ui.render(80, 400) }
            assertEquals(20, state.layoutInfo.visibleItems.size)
            assertTrue(composed.max() in 900_000_020..900_000_040, "prefetched $composed")
        } finally { ui.close() }
    }

    @Test
    fun endUsesMeasuredSpacingAndShrinkingDataClampsBothDirections() {
        val state = LazyListState()
        var count by mutableStateOf(10)
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state, verticalArrangement = VerticalArrangement.spacedBy(5.dp)) {
                    items(count) { Box(Modifier.height(20.dp)) {} }
                }
            }
            repeat(3) { ui.render(80, 52) }
            state.scrollToItem(9, 1000)
            repeat(3) { ui.render(80, 52) }
            assertEquals(7, state.firstVisibleItemIndex)
            assertEquals(18, state.firstVisibleItemScrollOffset)
            assertEquals(32, state.layoutInfo.visibleItems.last().offset)
            assertEquals(0f, state.scrollByConsuming(500f))
            assertTrue(!state.canScrollForward)
            assertEquals(-193f, state.scrollByConsuming(-500f))
            state.scrollToItem(8)
            count = 2
            repeat(3) { ui.render(80, 52) }
            assertEquals(listOf(0, 25), state.layoutInfo.visibleItems.map { it.offset })
            assertTrue(!state.canScrollForward && !state.canScrollBackward)
            count = 0
            repeat(2) { ui.render(80, 52) }
            assertEquals(0, state.firstVisibleItemIndex)
            assertTrue(state.layoutInfo.visibleItems.isEmpty())
        } finally { ui.close() }
    }

    @Test
    fun reorderedKeysRetainEditsAcrossEvictionAndUseNewMeasuredSizes() {
        var data by mutableStateOf((0 until 30).toList())
        var tall by mutableStateOf(false)
        val state = LazyListState()
        val edits = mutableMapOf<Int, MutableState<String>>()
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state) {
                    items(data, key = { it }) { id ->
                        edits[id] = rememberSaveable { mutableStateOf("") }
                        Box(Modifier.height(if (id == 3 && tall) 50.dp else 20.dp)) {}
                    }
                }
            }
            repeat(3) { ui.render(80, 60) }
            state.scrollToItem(3)
            repeat(3) { ui.render(80, 60) }
            edits.getValue(3).value = "edited"
            data = listOf(5, 4, 3, 2, 1, 0) + (6 until 30)
            tall = true
            repeat(3) { ui.render(80, 60) }
            assertEquals(3, state.layoutInfo.visibleItems.first().key)
            assertEquals(50, state.layoutInfo.visibleItems.first().size)
            assertEquals(2, state.firstVisibleItemIndex)
            state.scrollToItem(24)
            repeat(3) { ui.render(80, 60) }
            edits.clear()
            state.scrollToItem(2)
            repeat(3) { ui.render(80, 60) }
            assertEquals("edited", edits.getValue(3).value)
            assertEquals("", edits.getValue(2).value)
        } finally { ui.close() }
    }

    @Test
    fun lazyFlingAdvancesOnFramesAndIndexJumpCancelsIt() {
        val state = LazyListState()
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state) { items(200) { Box(Modifier.height(20.dp)) {} } }
            }
            repeat(3) { ui.render(100, 100) }
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 90f), uptimeMillis = 10))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 30f), uptimeMillis = 40))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 30f), uptimeMillis = 40))
            assertEquals(2, state.firstVisibleItemIndex)
            ui.sendFrame(50_000_000)
            ui.sendFrame(70_000_000)
            assertTrue(state.firstVisibleItemIndex > 3)
            state.scrollToItem(80)
            ui.sendFrame(90_000_000)
            assertEquals(80, state.firstVisibleItemIndex)
            assertEquals(0, state.firstVisibleItemScrollOffset)
        } finally { ui.close() }
    }

    @Test
    fun separateLazyContainersKeepSameKeyedItemsIndependent() {
        val a = LazyListState()
        val b = LazyListState()
        val fields = mutableMapOf<String, MutableIntState>()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Column(Modifier.size(200.dp, 80.dp)) {
                    LazyRow(Modifier.fillMaxWidth().height(40.dp), a) {
                        items(100, key = { it }) { id ->
                            fields["a$id"] = rememberSaveable { mutableIntStateOf(0) }
                            Box(Modifier.size(20.dp)) {}
                        }
                    }
                    LazyRow(Modifier.fillMaxWidth().height(40.dp), b) {
                        items(100, key = { it }) { id ->
                            fields["b$id"] = rememberSaveable { mutableIntStateOf(0) }
                            Box(Modifier.size(20.dp)) {}
                        }
                    }
                }
            }
            fun render() = repeat(3) { ui.render(200, 80) }
            a.scrollToItem(6)
            b.scrollToItem(6)
            render()
            fields.getValue("a6").intValue = 42
            fields.getValue("b6").intValue = 99
            a.scrollToItem(80)
            render()
            b.scrollToItem(80)
            render()
            a.scrollToItem(6)
            render()
            assertEquals(42, fields.getValue("a6").intValue)
            b.scrollToItem(6)
            render()
            assertEquals(99, fields.getValue("b6").intValue)
        }
    }

    @Test
    fun lazyColumnHonorsHorizontalAlignmentForNarrowItems() {
        val ui = UiComposition()
        val renderer = SoftwareRenderer(100, 100, Color.White)
        try {
            ui.setContent {
                LazyColumn(
                    Modifier.size(100.dp, 100.dp),
                    horizontalAlignment = Alignment.CenterEnd,
                ) {
                    item { Box(Modifier.size(20.dp).background(Color.Red)) {} }
                }
            }
            repeat(3) { ui.render(100, 100) }
            renderer.render(ui.render(100, 100))
            assertEquals(Color.Red, Color.fromArgb(renderer.pixels[10 * 100 + 85]))
            assertEquals(Color.White, Color.fromArgb(renderer.pixels[10 * 100 + 10]))
        } finally {
            renderer.close()
            ui.close()
        }
    }

    @Test
    fun lazyRowStartsAtTheLogicalEdgeInRtl() {
        val ui = UiComposition()
        val renderer = SoftwareRenderer(100, 20, Color.White)
        try {
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                LazyRow(Modifier.size(100.dp, 20.dp)) {
                    items(10) { index ->
                        Box(Modifier.size(50.dp).background(if (index == 0) Color.Red else Color.Blue)) {}
                    }
                }
            }
            repeat(3) { ui.render(100, 20) }
            renderer.render(ui.render(100, 20))
            assertEquals(Color.Red, Color.fromArgb(renderer.pixels[10 * 100 + 75]))
            assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[10 * 100 + 25]))
        } finally {
            renderer.close()
            ui.close()
        }
    }

    @Test
    fun indexJumpMeasuresTheTargetBeforeInterpretingItsPixelOffset() {
        val state = LazyListState()
        val ui = UiComposition()
        try {
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state) {
                    items(100) { Box(Modifier.height(if (it == 80) 200.dp else 10.dp)) {} }
                }
            }
            repeat(3) { ui.render(100, 100) }
            state.scrollToItem(80, 90)
            repeat(3) { ui.render(100, 100) }
            assertEquals(80, state.firstVisibleItemIndex)
            assertEquals(90, state.firstVisibleItemScrollOffset)
            assertEquals(-90, state.layoutInfo.visibleItems.single().offset)
        } finally { ui.close() }
    }
}
