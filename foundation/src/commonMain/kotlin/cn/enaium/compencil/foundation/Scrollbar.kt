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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.BoxWithConstraints
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.detectDragGestures
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.pointerInput
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/** Maps a visual scrollbar position to a scrollable container. */
interface ScrollbarAdapter {

    /** Current scroll position in pixels from the logical start. */
    val scrollOffset: Double

    /** Total main-axis content size in pixels. */
    val contentSize: Double

    /** Visible main-axis viewport size in pixels. */
    val viewportSize: Double

    /** Smoothly moves the scroll position to [scrollOffset]. */
    suspend fun scrollTo(scrollOffset: Double)

    /** Moves the scroll position to [scrollOffset] without animation. */
    suspend fun snapTo(scrollOffset: Double) {
        scrollTo(scrollOffset)
    }
}

/** Visual configuration for [Scrollbar]. */
data class ScrollbarStyle(
    /** Minimum main-axis length of the draggable thumb. */
    val minimalHeight: Dp = 16.dp,
    /** Cross-axis thickness of the thumb. */
    val thickness: Dp = 8.dp,
    /** Thumb color while the pointer is not hovering the scrollbar. */
    val unhoverColor: Color = Color.Black.withAlpha(0.2f),
    /** Thumb color while the pointer hovers the scrollbar. */
    val hoverColor: Color = Color.Black.withAlpha(0.5f),
)

/** The style used by [Scrollbar] when none is supplied. */
val LocalScrollbarStyle = compositionLocalOf { ScrollbarStyle() }

private class ScrollStateAdapter(private val state: ScrollState) : ScrollbarAdapter {
    override val scrollOffset: Double get() = state.value.toDouble()
    override val contentSize: Double
        get() = max(state.contentSizePx, state.viewportSizePx).toDouble()
    override val viewportSize: Double get() = state.viewportSizePx.toDouble()
    override suspend fun scrollTo(scrollOffset: Double) =
        state.animateScrollTo(scrollOffset.coerceAtLeast(0.0).toInt())
    override suspend fun snapTo(scrollOffset: Double) =
        state.scrollTo(scrollOffset.coerceAtLeast(0.0).toInt())
}

private class LazyListScrollbarAdapter(private val state: LazyListState) : ScrollbarAdapter {
    override val scrollOffset: Double
        get() = (state.position(state.firstVisibleItemIndex) + state.firstVisibleItemScrollOffset).toDouble()
    override val contentSize: Double
        get() = max(state.contentSizePx, state.viewportSizePx).toDouble()
    override val viewportSize: Double get() = state.viewportSizePx.toDouble()

    private fun target(scrollOffset: Double): Pair<Int, Int> {
        if (state.count <= 0) return 0 to 0
        val maxScroll = (state.contentSizePx - state.viewportSizePx).coerceAtLeast(0)
        val pixel = scrollOffset.coerceIn(0.0, maxScroll.toDouble()).roundToLong()
        val index = state.lineAt(pixel).coerceIn(0, state.count - 1)
        val offset = (pixel - state.position(index)).coerceAtLeast(0L).toInt()
        return index to offset
    }

    override suspend fun scrollTo(scrollOffset: Double) {
        val (index, offset) = target(scrollOffset)
        state.animateScrollToItem(index, offset)
    }

    override suspend fun snapTo(scrollOffset: Double) {
        val (index, offset) = target(scrollOffset)
        state.scrollToItem(index, offset)
    }
}

/** Remembers a scrollbar adapter for a [ScrollState]. */
@Composable
fun rememberScrollbarAdapter(scrollState: ScrollState): ScrollbarAdapter =
    remember(scrollState) { ScrollStateAdapter(scrollState) }

/** Remembers a scrollbar adapter for a [LazyListState]. */
@Composable
fun rememberScrollbarAdapter(scrollState: LazyListState): ScrollbarAdapter =
    remember(scrollState) { LazyListScrollbarAdapter(scrollState) }

/** Remembers a scrollbar adapter for a [LazyGridState]. */
@Composable
fun rememberScrollbarAdapter(scrollState: LazyGridState): ScrollbarAdapter =
    remember(scrollState) { LazyListScrollbarAdapter(scrollState.lineState) }

/** Remembers a scrollbar adapter for a [LazyStaggeredGridState]. */
@Composable
fun rememberScrollbarAdapter(scrollState: LazyStaggeredGridState): ScrollbarAdapter =
    remember(scrollState) { StaggeredGridScrollbarAdapter(scrollState) }

private class StaggeredGridScrollbarAdapter(
    private val state: LazyStaggeredGridState,
) : ScrollbarAdapter {
    override val scrollOffset: Double get() = state.scrollOffset.toDouble()
    override val contentSize: Double
        get() = max(state.contentSizePx, state.viewportSizePx).toDouble()
    override val viewportSize: Double get() = state.viewportSizePx.toDouble()

    private fun target(scrollOffset: Double): Int {
        val maxScroll = (state.contentSizePx - state.viewportSizePx).coerceAtLeast(0)
        return scrollOffset.coerceIn(0.0, maxScroll.toDouble()).toInt()
    }

    override suspend fun scrollTo(scrollOffset: Double) {
        state.scrollBy(target(scrollOffset).toFloat() - state.scrollOffset)
    }

    override suspend fun snapTo(scrollOffset: Double) {
        state.scrollBy(target(scrollOffset).toFloat() - state.scrollOffset)
    }
}

private fun thumbLength(
    track: Float,
    minThumb: Float,
    viewport: Float,
    content: Float,
): Float {
    if (track <= 0f || content <= 0f || viewport <= 0f) return 0f
    if (content <= viewport) return 0f
    return max(minThumb, track * viewport / content).coerceAtMost(track)
}

/**
 * Draws a draggable scrollbar thumb for [adapter]. The composable fills the
 * space offered by [modifier]; place it at the edge of the scrollable content
 * (usually inside a [Box]) and give it an explicit width/height or fill size.
 */
@Composable
fun Scrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Vertical,
    style: ScrollbarStyle = LocalScrollbarStyle.current,
    interactionSource: MutableInteractionSource? = null,
) {
    val vertical = orientation == Orientation.Vertical
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestAdapter = rememberUpdatedState(adapter)
    BoxWithConstraints(modifier.hoverable(interactionSource = source)) {
        val mainPx = (if (vertical) constraints.maxHeight else constraints.maxWidth)
            .takeIf { it != Constraints.Infinity }?.toFloat() ?: 0f
        val crossPx = (if (vertical) constraints.maxWidth else constraints.maxHeight)
            .takeIf { it != Constraints.Infinity }?.toFloat() ?: 0f
        val thicknessPx = with(density) { style.thickness.toPx() }.coerceIn(0f, crossPx.coerceAtLeast(0f))
        val minThumbPx = with(density) { style.minimalHeight.toPx() }.coerceAtLeast(0f)
        val viewport = adapter.viewportSize.toFloat()
        val content = max(adapter.contentSize.toFloat(), viewport)
        val offset = adapter.scrollOffset.toFloat()
        val thumb = thumbLength(mainPx, minThumbPx, viewport, content)
        val maxOffset = (content - viewport).coerceAtLeast(0f)
        val travel = (mainPx - thumb).coerceAtLeast(0f)
        val thumbStart = if (thumb > 0f && maxOffset > 0f) {
            (offset.coerceIn(0f, maxOffset) / maxOffset * travel)
        } else {
            0f
        }
        val color = if (source.hovered) style.hoverColor else style.unhoverColor
        val dragModifier = Modifier.pointerInput(adapter, orientation, mainPx, minThumbPx) {
            detectDragGestures(
                orientationLock = if (vertical) Orientation.Vertical else Orientation.Horizontal,
            ) { change, dragAmount ->
                val current = latestAdapter.value
                val view = current.viewportSize.toFloat()
                val total = max(current.contentSize.toFloat(), view)
                val range = (total - view).coerceAtLeast(0f)
                val currentThumb = thumbLength(mainPx, minThumbPx, view, total)
                val scrollableTrack = (mainPx - currentThumb).coerceAtLeast(0f)
                if (range > 0f && scrollableTrack > 0f) {
                    val delta = (if (vertical) dragAmount.y else dragAmount.x) * range / scrollableTrack
                    val target = (current.scrollOffset + delta).coerceIn(0.0, range.toDouble())
                    scope.launch { current.snapTo(target) }
                }
                change.consume()
            }
        }
        Canvas(dragModifier.fillMaxSize()) {
            if (thumb <= 0f || thicknessPx <= 0f) return@Canvas
            val radius = CornerRadius.all(min(thicknessPx, thumb) * 0.5f)
            if (vertical) {
                val left = size.width - thicknessPx
                drawRoundRect(
                    Rect(left, thumbStart, size.width, thumbStart + thumb),
                    radius,
                    color,
                )
            } else {
                val top = size.height - thicknessPx
                drawRoundRect(
                    Rect(thumbStart, top, thumbStart + thumb, size.height),
                    radius,
                    color,
                )
            }
        }
    }
}

/** A vertical [Scrollbar] using [orientation] Vertical. */
@Composable
fun VerticalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    style: ScrollbarStyle = LocalScrollbarStyle.current,
    interactionSource: MutableInteractionSource? = null,
) {
    Scrollbar(adapter, modifier, Orientation.Vertical, style, interactionSource)
}

/** A horizontal [Scrollbar]. */
@Composable
fun HorizontalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    style: ScrollbarStyle = LocalScrollbarStyle.current,
    interactionSource: MutableInteractionSource? = null,
) {
    Scrollbar(adapter, modifier, Orientation.Horizontal, style, interactionSource)
}
