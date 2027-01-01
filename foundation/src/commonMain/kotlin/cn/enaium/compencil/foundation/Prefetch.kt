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
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.NestedScrollConnection
import cn.enaium.compencil.ui.NestedScrollSource

/**
 * Bounded prefetch scheduler for lazy layouts.
 *
 * Requests are deduplicated and capped at [maxPrefetchCount]; scheduling more
 * requests evicts the oldest one. The default [nestedScrollConnection] can be
 * attached to an ancestor to schedule upcoming indices from wheel or drag
 * deltas without composing anything itself.
 */
class LazyLayoutPrefetchState(val maxPrefetchCount: Int = 2) {

    init {
        require(maxPrefetchCount > 0) { "maxPrefetchCount must be positive: $maxPrefetchCount" }
    }

    private val queue = ArrayDeque<Int>()
    private var scrollPrefetch: (NestedScrollSource, Offset) -> Unit = { _, _ -> }

    /** Indices currently waiting for the next measure pass, oldest first. */
    val scheduledIndices: List<Int> get() = queue.toList()

    /** Cancels a scheduled prefetch request. */
    fun interface PrefetchHandle {
        fun cancel()
    }

    /**
     * Schedules prefetching for [index]. Returns a handle that removes this
     * request. Re-scheduling an already queued index is a no-op.
     */
    fun schedulePrefetch(index: Int): PrefetchHandle {
        if (index !in queue) {
            if (queue.size >= maxPrefetchCount) queue.removeFirst()
            queue.addLast(index)
        }
        return PrefetchHandle { queue.remove(index) }
    }

    /** Removes and returns all currently queued indices. */
    internal fun takeScheduled(): List<Int> {
        if (queue.isEmpty()) return emptyList()
        val result = queue.toList()
        queue.clear()
        return result
    }

    internal fun setScrollPrefetch(block: (NestedScrollSource, Offset) -> Unit) {
        scrollPrefetch = block
    }

    /** Forwards nested-scroll pre-deltas to the installed prefetch policy. */
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            scrollPrefetch(source, available)
            return Offset.Zero
        }
    }
}

/** Snapshot of the visible lazy-item range used by [NestedScrollPrefetchScheduler]. */
data class LazyPrefetchViewport(
    val firstVisibleIndex: Int,
    val lastVisibleIndex: Int,
    val totalItems: Int,
    val horizontal: Boolean,
)

/**
 * Standalone nested-scroll prefetch scheduler for lazy layouts.
 *
 * It converts pre- and post-scroll deltas into bounded, deduplicated
 * lookahead requests on [prefetchState]. Forward scrolls schedule indices
 * after the last visible item; backward scrolls schedule indices before the
 * first visible item. Requests outside [LazyPrefetchViewport] or beyond the
 * state's bounded queue are ignored or evicted in FIFO order.
 */
class NestedScrollPrefetchScheduler(
    private val prefetchState: LazyLayoutPrefetchState,
    private val viewportProvider: () -> LazyPrefetchViewport?,
) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        schedule(available)
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        schedule(Offset(consumed.x + available.x, consumed.y + available.y))
        return Offset.Zero
    }

    private fun schedule(delta: Offset) {
        val viewport = viewportProvider() ?: return
        if (viewport.totalItems <= 0) return
        val axisDelta = if (viewport.horizontal) delta.x else delta.y
        if (axisDelta == 0f) return
        val forward = axisDelta > 0f
        val first = viewport.firstVisibleIndex.coerceIn(0, viewport.totalItems - 1)
        val last = viewport.lastVisibleIndex.coerceIn(first, viewport.totalItems - 1)
        val anchor = if (forward) last else first
        val steps = prefetchState.maxPrefetchCount
        repeat(steps) { stepIndex ->
            val index = if (forward) anchor + stepIndex + 1 else anchor - stepIndex - 1
            if (index in 0 until viewport.totalItems) prefetchState.schedulePrefetch(index)
        }
    }
}

/** Remembers a bounded [LazyLayoutPrefetchState]. */
@Composable
fun rememberLazyLayoutPrefetchState(maxPrefetchCount: Int = 2): LazyLayoutPrefetchState =
    remember(maxPrefetchCount) { LazyLayoutPrefetchState(maxPrefetchCount) }
