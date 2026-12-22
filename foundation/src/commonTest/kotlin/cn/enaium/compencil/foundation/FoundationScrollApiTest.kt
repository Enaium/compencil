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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.NestedScrollConnection
import cn.enaium.compencil.ui.NestedScrollSource
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.nestedScroll
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoundationScrollApiTest {

    @Test
    fun scrollStateAndLazyStateAnimateScrollBy() {
        val scroll = ScrollState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val trigger = mutableStateOf(false)
            val consumed = mutableListOf<Float>()
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) consumed += scroll.animateScrollBy(120f)
                }
                Column(Modifier.size(100.dp, 50.dp).verticalScroll(scroll)) {
                    Spacer(Modifier.height(200.dp))
                }
            }
            repeat(2) { ui.render(100, 50) }
            trigger.value = true
            ui.render(100, 50)
            var frame = 16_000_000L
            repeat(60) {
                ui.sendFrame(frame)
                ui.render(100, 50)
                frame += 16_000_000L
            }
            assertEquals(120, scroll.value)
            assertEquals(120f, consumed.single(), 0.1f)
        }

        val lazy = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val trigger = mutableStateOf(false)
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) lazy.animateScrollBy(60f)
                }
                LazyColumn(Modifier.size(100.dp, 50.dp), state = lazy) {
                    items(10) { Box(Modifier.size(100.dp, 20.dp)) {} }
                }
            }
            repeat(2) { ui.render(100, 50) }
            trigger.value = true
            ui.render(100, 50)
            var frame = 16_000_000L
            repeat(60) {
                ui.sendFrame(frame)
                ui.render(100, 50)
                frame += 16_000_000L
            }
            assertTrue(lazy.firstVisibleItemIndex > 0 || lazy.firstVisibleItemScrollOffset > 0)
        }
    }

    @Test
    fun nestedScrollReceivesWheelPreAndPostScroll() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = ScrollState()
            val events = mutableListOf<Pair<NestedScrollSource, Offset>>()
            val connection = object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    events += source to available
                    return if (available.y > 0f) Offset(0f, 10f) else Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    events += source to available
                    return Offset.Zero
                }
            }
            ui.setContent {
                Column(Modifier.size(100.dp, 50.dp).nestedScroll(connection).verticalScroll(state)) {
                    Spacer(Modifier.height(200.dp))
                }
            }
            repeat(2) { ui.render(100, 50) }
            ui.pointerEvent(PointerEvent(PointerEventType.Scroll, Offset(20f, 20f), scrollDelta = 30f))
            assertEquals(20, state.value)
            assertTrue(events.any { it.first == NestedScrollSource.Wheel })
            assertTrue(events.any { it.second == Offset(0f, 30f) })
        }
    }

    @Test
    fun pagerContentPaddingAndBeyondViewportPagesAreApplied() {
        val state = PagerState(0) { 3 }
        val seen = mutableSetOf<Int>()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(
                    state = state,
                    modifier = Modifier.size(100.dp, 80.dp),
                    contentPadding = Insets(left = 10.dp),
                    beyondViewportPageCount = 1,
                ) { page ->
                    remember(page) { seen += page }
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            assertTrue(seen.contains(0))
            assertTrue(seen.contains(1))
        }
    }
}
