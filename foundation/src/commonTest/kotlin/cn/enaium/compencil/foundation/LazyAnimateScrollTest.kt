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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyAnimateScrollTest {

    @Test
    fun lazyListAnimateScrollToItemInterpolatesAndSettles() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val trigger = mutableStateOf(false)
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) state.animateScrollToItem(10)
                }
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    items(50) { Box(Modifier.size(100.dp, 20.dp)) {} }
                }
            }
            repeat(2) { ui.render(100, 100) }
            trigger.value = true
            ui.render(100, 100)
            val seen = LinkedHashSet<Int>()
            var frame = 16_000_000L
            repeat(60) {
                ui.sendFrame(frame)
                ui.render(100, 100)
                seen += state.firstVisibleItemIndex
                frame += 16_000_000L
            }
            assertTrue(seen.any { it in 1..9 }, "expected intermediate scroll positions, got $seen")
            assertEquals(10, state.firstVisibleItemIndex)
            assertEquals(0, state.firstVisibleItemScrollOffset)
        }
    }

    @Test
    fun requestScrollToItemAppliesOnNextMeasureAndClears() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val request = mutableStateOf(false)
            ui.setContent {
                if (request.value) state.requestScrollToItem(10)
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    items(50) { Box(Modifier.size(100.dp, 20.dp)) {} }
                }
            }
            repeat(2) { ui.render(100, 100) }
            assertEquals(0, state.firstVisibleItemIndex)
            request.value = true
            ui.render(100, 100)
            assertEquals(10, state.firstVisibleItemIndex)
            ui.render(100, 100)
            assertEquals(10, state.firstVisibleItemIndex)
            assertEquals(0, state.firstVisibleItemScrollOffset)
        }
    }

    @Test
    fun requestScrollToItemFromCallbackAppliesOnNextRender() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    items(50) { Box(Modifier.size(100.dp, 20.dp)) {} }
                }
            }
            repeat(2) { ui.render(100, 100) }
            assertEquals(0, state.firstVisibleItemIndex)
            state.requestScrollToItem(10)
            ui.render(100, 100)
            assertEquals(10, state.firstVisibleItemIndex)
        }
    }

    @Test
    fun scrollToItemCancelsRunningAnimation() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val trigger = mutableStateOf(false)
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) state.animateScrollToItem(10)
                }
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    items(50) { Box(Modifier.size(100.dp, 20.dp)) {} }
                }
            }
            repeat(2) { ui.render(100, 100) }
            trigger.value = true
            ui.render(100, 100)
            var frame = 16_000_000L
            repeat(4) {
                ui.sendFrame(frame)
                ui.render(100, 100)
                frame += 16_000_000L
            }
            state.scrollToItem(3)
            repeat(60) {
                ui.sendFrame(frame)
                ui.render(100, 100)
                frame += 16_000_000L
            }
            assertEquals(3, state.firstVisibleItemIndex)
        }
    }

    @Test
    fun scrollStateAnimateScrollToReachesTarget() {
        val state = ScrollState()
        UiComposition().use { ui ->
            val trigger = mutableStateOf(false)
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) state.animateScrollTo(120)
                }
                Box(Modifier.size(100.dp).verticalScroll(state)) {
                    Box(Modifier.size(100.dp, 300.dp)) {}
                }
            }
            repeat(2) { ui.render(100, 100) }
            trigger.value = true
            ui.render(100, 100)
            var frame = 16_000_000L
            val seen = LinkedHashSet<Int>()
            repeat(40) {
                ui.sendFrame(frame)
                ui.render(100, 100)
                seen += state.value
                frame += 16_000_000L
            }
            assertTrue(seen.any { it in 1..119 }, "expected intermediate scroll positions, got $seen")
            assertEquals(120, state.value)
        }
    }
}
