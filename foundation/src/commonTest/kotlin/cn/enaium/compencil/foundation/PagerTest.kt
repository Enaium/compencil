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
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PagerTest {

    @Test
    fun dragReleaseSnapsToAPage() {
        val state = PagerState(0) { 3 }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(state, Modifier.size(100.dp, 80.dp)) { _ ->
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(90f, 40f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(20f, 40f), uptimeMillis = 20))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(20f, 40f), uptimeMillis = 30))
            var frame = 16_000_000L
            repeat(80) {
                ui.sendFrame(frame)
                ui.render(100, 80)
                frame += 16_000_000L
            }
            assertTrue(state.currentPage in 1..2, "expected snapped page 1 or 2, was ${state.currentPage}")
            assertEquals(0f, state.currentPageOffsetFraction)
        }
    }

    @Test
    fun pageSpacingUsesStrideForSnapThreshold() {
        val state = PagerState(0) { 3 }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(state, Modifier.size(100.dp, 80.dp), pageSpacing = 20.dp) {
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(90f, 40f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(30f, 40f), uptimeMillis = 300))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(30f, 40f), uptimeMillis = 500))
            var frame = 16_000_000L
            repeat(80) {
                ui.sendFrame(frame)
                ui.render(100, 80)
                frame += 16_000_000L
            }
            assertEquals(0, state.currentPage)
            assertEquals(0f, state.currentPageOffsetFraction)
        }
    }

    @Test
    fun requestScrollToPageFromCallbackAppliesOnNextRender() {
        val state = PagerState(0) { 3 }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                HorizontalPager(state, Modifier.size(100.dp, 80.dp)) {
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            state.requestScrollToPage(2)
            repeat(3) { ui.render(100, 80) }
            assertEquals(2, state.currentPage)
        }
    }

    @Test
    fun animateScrollToPageUpdatesPagerPage() {
        val state = PagerState(0) { 3 }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val trigger = mutableStateOf(false)
            ui.setContent {
                LaunchedEffect(trigger.value) {
                    if (trigger.value) state.animateScrollToPage(2)
                }
                HorizontalPager(state, Modifier.size(100.dp, 80.dp)) { page ->
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            repeat(2) { ui.render(100, 80) }
            assertEquals(0, state.currentPage)
            trigger.value = true
            ui.render(100, 80)
            var frame = 16_000_000L
            repeat(50) {
                ui.sendFrame(frame)
                ui.render(100, 80)
                frame += 16_000_000L
            }
            assertEquals(2, state.currentPage)
            assertEquals(0f, state.currentPageOffsetFraction)
        }
    }
}
