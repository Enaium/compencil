/*
 * MIT License
 *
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
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyFlingTest {

    @Test
    fun fastBackwardFlingKeepsMeasuredAnchorsInsteadOfSnappingForward() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(count = 100, key = { it }) { index ->
                        val height = when (index % 6) {
                            0 -> 300.dp
                            1 -> 90.dp
                            2 -> 260.dp
                            3 -> 140.dp
                            4 -> 320.dp
                            else -> 70.dp
                        }
                        Box(Modifier.fillMaxWidth().height(height)) {}
                    }
                }
            }
            repeat(3) { ui.render(400, 700) }
            state.scrollToItem(20)
            repeat(3) { ui.render(400, 700) }
            fun pointer(type: PointerEventType, y: Float, time: Long) =
                ui.pointerEvent(PointerEvent(type, Offset(200f, y), uptimeMillis = time))
            // Fast downward drag starts a backward fling.
            pointer(PointerEventType.Press, 180f, 0)
            pointer(PointerEventType.Move, 500f, 12)
            pointer(PointerEventType.Move, 820f, 24)
            pointer(PointerEventType.Release, 820f, 28)
            ui.render(400, 700)

            var time = 40L
            var previous = emptyMap<Int, Int>()
            var rebounds = 0
            repeat(90) {
                ui.sendFrame(time * 1_000_000)
                ui.render(400, 700)
                val offsets = state.layoutInfo.visibleItems.associate { it.index to it.offset }
                for ((key, y) in offsets) {
                    val old = previous[key]
                    if (old != null && y < old - 1) rebounds++
                }
                previous = offsets
                time += 16
            }
            assertEquals(0, rebounds, "backward fling snapped items forward")
            assertTrue(state.firstVisibleItemIndex < 20, "backward fling did not advance")

            repeat(6) {
                state.scrollBy(-1000f)
                ui.render(400, 700)
            }
            assertEquals(0, state.firstVisibleItemIndex, "list did not clamp at the top")
            assertEquals(0, state.firstVisibleItemScrollOffset, "top offset drifted")
            val first = state.layoutInfo.visibleItems.first()
            assertEquals(0, first.index)
            assertEquals(0, first.offset)
        }
    }
}
