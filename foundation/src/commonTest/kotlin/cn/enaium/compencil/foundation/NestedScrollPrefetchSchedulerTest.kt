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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.NestedScrollSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NestedScrollPrefetchSchedulerTest {

    @Test
    fun forwardScrollSchedulesAfterVisibleRange() {
        val state = LazyLayoutPrefetchState(maxPrefetchCount = 2)
        val scheduler = NestedScrollPrefetchScheduler(state) {
            LazyPrefetchViewport(firstVisibleIndex = 3, lastVisibleIndex = 5, totalItems = 10, horizontal = false)
        }
        scheduler.onPreScroll(Offset(0f, 24f), NestedScrollSource.Drag)
        assertEquals(listOf(6, 7), state.takeScheduled())
    }

    @Test
    fun backwardAndHorizontalScrollScheduleBeforeVisibleRange() {
        val state = LazyLayoutPrefetchState(maxPrefetchCount = 2)
        val scheduler = NestedScrollPrefetchScheduler(state) {
            LazyPrefetchViewport(firstVisibleIndex = 2, lastVisibleIndex = 4, totalItems = 10, horizontal = true)
        }
        scheduler.onPostScroll(Offset(-20f, 0f), Offset.Zero, NestedScrollSource.Drag)
        assertEquals(listOf(1, 0), state.takeScheduled())
        state.schedulePrefetch(9)
        scheduler.onPreScroll(Offset(20f, 0f), NestedScrollSource.Drag)
        assertEquals(listOf(5, 6), state.takeScheduled())
    }

    @Test
    fun boundsAndEmptyViewportAreRespected() {
        val state = LazyLayoutPrefetchState(maxPrefetchCount = 3)
        var viewport: LazyPrefetchViewport? = null
        val scheduler = NestedScrollPrefetchScheduler(state) { viewport }
        scheduler.onPreScroll(Offset(0f, 10f), NestedScrollSource.Drag)
        assertTrue(state.scheduledIndices.isEmpty())

        viewport = LazyPrefetchViewport(firstVisibleIndex = 0, lastVisibleIndex = 0, totalItems = 2, horizontal = false)
        scheduler.onPreScroll(Offset(0f, -10f), NestedScrollSource.Drag)
        assertTrue(state.scheduledIndices.isEmpty())
        scheduler.onPreScroll(Offset(0f, 10f), NestedScrollSource.Drag)
        assertEquals(listOf(1), state.takeScheduled())
    }

    @Test
    fun queueDeduplicatesAndEvictsOldestBeyondCapacity() {
        val state = LazyLayoutPrefetchState(maxPrefetchCount = 2)
        state.schedulePrefetch(4)
        state.schedulePrefetch(4)
        state.schedulePrefetch(5)
        state.schedulePrefetch(6)
        assertEquals(listOf(5, 6), state.scheduledIndices)
    }
}
