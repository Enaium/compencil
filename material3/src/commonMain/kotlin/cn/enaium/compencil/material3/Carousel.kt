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

package cn.enaium.compencil.material3

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalViewConfiguration
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Placeable
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.ViewConfiguration
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.semantics
import kotlin.math.abs

/**
 * Scroll position of a [HorizontalMultiBrowseCarousel].
 *
 * [itemCount] is fixed when the state is remembered. Programmatic changes go
 * through [scrollTo], [next] and [previous]; dragging the carousel updates
 * [currentIndex] when the gesture ends.
 */
class CarouselState(itemCount: Int, initialIndex: Int = 0) {

    private val initialCount = itemCount.coerceAtLeast(0)
    private val initialSelection = initialIndex

    var itemCount: Int by mutableStateOf(initialCount)
        private set

    var currentIndex: Int by mutableStateOf(initialSelection.coerceIn(0, (initialCount - 1).coerceAtLeast(0)))
        private set

    val canScrollForward: Boolean get() = currentIndex < itemCount - 1

    val canScrollBackward: Boolean get() = currentIndex > 0

    /** Snaps to [index], clamped to the available items. */
    fun scrollTo(index: Int) {
        currentIndex = index.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    }

    fun next() {
        if (canScrollForward) scrollTo(currentIndex + 1)
    }

    fun previous() {
        if (canScrollBackward) scrollTo(currentIndex - 1)
    }

    /** Updates the number of items and clamps the current selection. */
    fun updateItemCount(count: Int) {
        val resolved = count.coerceAtLeast(0)
        itemCount = resolved
        currentIndex = currentIndex.coerceIn(0, (resolved - 1).coerceAtLeast(0))
    }
}

/** Remembers a [CarouselState] for [itemCount] items starting at [initialIndex]. */
@Composable
fun rememberCarouselState(itemCount: Int, initialIndex: Int = 0): CarouselState =
    remember(itemCount) { CarouselState(itemCount, initialIndex) }

/**
 * One item of a [HorizontalMultiBrowseCarousel].
 *
 * The carousel sizes the item with the large, medium or small multi-browse
 * width based on its distance from the leading keyline. The item clips its
 * content to [shape] and paints a default container color.
 */
@Composable
fun CarouselItem(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(scheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface) { content() }
    }
}

/**
 * A horizontal, non-lazy Material 3 multi-browse carousel.
 *
 * The carousel uses 16dp side padding and 8dp gaps between items. The item at
 * the leading keyline is the large item (half the viewport width, clamped
 * between 168dp and 320dp); the next item is medium (two thirds of the large
 * width) and the remaining items are small (one third of the large width).
 * Sizes blend continuously as an item crosses the keyline.
 *
 * Dragging moves the content and, on release, snaps to the nearest valid index.
 * The height is the bounded parent height, or 232dp when the parent does not
 * constrain it.
 */
@Composable
fun HorizontalMultiBrowseCarousel(
    state: CarouselState,
    modifier: Modifier = Modifier,
    content: @Composable (index: Int) -> Unit,
) {
    val metrics = remember { CarouselMetrics() }
    val scroll = remember { mutableStateOf<Float?>(null) }
    val dragging = remember { mutableStateOf(false) }
    val settling = remember { mutableStateOf(false) }
    val settleRequest = remember { mutableStateOf(0) }
    val settle = remember { AnimatableFloat(0f) }
    val drag = remember { CarouselDragState() }
    val touchSlop = LocalViewConfiguration.current.let { configuration ->
        val density = LocalDensity.current.density
        if (configuration === ViewConfiguration.Default && density != 1f) {
            configuration.touchSlop * density
        } else {
            configuration.touchSlop
        }
    }
    val observedScroll = if (settling.value) settle.value.value else scroll.value

    LaunchedEffect(state.currentIndex, settleRequest.value, dragging.value) {
        if (dragging.value || !metrics.initialized) return@LaunchedEffect
        val target = metrics.rest(state.currentIndex)
        val start = scroll.value ?: target
        if (abs(target - start) < 0.5f) {
            scroll.value = target
            settling.value = false
            return@LaunchedEffect
        }
        settle.snapTo(start)
        settling.value = true
        settle.animateTo(target, tween(260, FastOutSlowInEasing))
        scroll.value = target
        settling.value = false
    }

    val gesture = Modifier.pointerInput { change ->
        when (change.type) {
            PointerEventType.Press -> {
                if (settling.value) {
                    scroll.value = settle.value.value
                    settling.value = false
                }
                dragging.value = true
                drag.active = true
                drag.dragging = false
                drag.downX = change.position.x
                if (scroll.value == null) scroll.value = metrics.rest(state.currentIndex)
            }
            PointerEventType.Move -> if (drag.active && change.pressed) {
                val delta = if (!drag.dragging) {
                    val dx = change.position.x - drag.downX
                    if (dx == 0f || abs(dx) < touchSlop) return@pointerInput
                    drag.dragging = true
                    dx - if (dx > 0f) touchSlop else -touchSlop
                } else {
                    change.position.x - change.previousPosition.x
                }
                val current = scroll.value ?: metrics.rest(state.currentIndex)
                scroll.value = metrics.clamp(current - delta)
                change.consume()
            }
            PointerEventType.Release -> if (drag.active) {
                val wasDragging = drag.dragging
                drag.active = false
                drag.dragging = false
                if (wasDragging) {
                    val resolved = scroll.value ?: metrics.rest(state.currentIndex)
                    val target = metrics.nearest(resolved)
                    dragging.value = false
                    scroll.value = resolved
                    settleRequest.value += 1
                    state.scrollTo(target)
                    change.consume()
                } else {
                    dragging.value = false
                }
            }
            else -> Unit
        }
    }

    Layout(
        modifier
            .clipToBounds()
            .semantics {
                stateDescription = "${state.currentIndex + 1} of ${state.itemCount}"
            }
            .then(gesture),
        MeasurePolicy { scope, children, constraints ->
            val density = scope.density
            val padding = with(density) { 16.dp.roundToPx() }
            val gap = with(density) { 8.dp.roundToPx() }
            val viewport = if (constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                with(density) { 360.dp.roundToPx() }
            }
            val large = (viewport * 0.5f).coerceIn(
                with(density) { 168.dp.toPx() },
                with(density) { 320.dp.toPx() },
            )
            val medium = large * 2f / 3f
            val small = large / 3f
            val preferredHeight = with(density) { 232.dp.roundToPx() }
            val height = when {
                constraints.hasBoundedHeight && constraints.minHeight == constraints.maxHeight -> constraints.maxHeight
                constraints.hasBoundedHeight -> minOf(preferredHeight, constraints.maxHeight)
                else -> preferredHeight
            }
            metrics.update(children.size, large, medium, small, gap.toFloat(), padding.toFloat(), viewport.toFloat())
            val requested = observedScroll ?: metrics.rest(state.currentIndex)
            val offset = requested.coerceIn(0f, metrics.maxScrollAt(requested))
            metrics.maxScroll = metrics.maxScrollAt(offset)

            val starts = FloatArray(children.size)
            val placeables = ArrayList<Placeable>(children.size)
            var start = 0f
            children.forEachIndexed { index, child ->
                starts[index] = start
                val itemWidth = metrics.widthAt(start, offset)
                placeables.add(
                    child.measure(Constraints.fixed(itemWidth.roundToIntCompat(), height)),
                )
                start += itemWidth + metrics.gap
            }
            metrics.starts = starts
            scope.layout(viewport, height) { originX, originY ->
                placeables.forEachIndexed { index, placeable ->
                    val x = padding + starts[index] - offset
                    placeable.place(originX + x.roundToIntCompat(), originY)
                }
            }
        },
    ) {
        for (index in 0 until state.itemCount) content(index)
    }
}

private class CarouselDragState {
    var active = false
    var dragging = false
    var downX = 0f
}

private class CarouselMetrics {

    var initialized = false
    var large = 1f
    var medium = 1f
    var small = 1f
    var gap = 1f
    var padding = 0f
    var viewport = 0f
    var maxScroll = 0f
    var starts = FloatArray(0)

    fun update(
        count: Int,
        large: Float,
        medium: Float,
        small: Float,
        gap: Float,
        padding: Float,
        viewport: Float,
    ) {
        this.count = count
        this.large = large
        this.medium = medium
        this.small = small
        this.gap = gap
        this.padding = padding
        this.viewport = viewport
        initialized = true
    }

    private var count = 0

    fun widthAt(start: Float, scroll: Float): Float {
        if (large <= 0f) return 0f
        val distance = abs(start - scroll) / large
        return when {
            distance <= 0.5f -> large
            distance <= 1.25f -> large + (medium - large) * ((distance - 0.5f) / 0.75f)
            distance <= 2f -> medium + (small - medium) * ((distance - 1.25f) / 0.75f)
            else -> small
        }
    }

    fun startsAt(scroll: Float): FloatArray {
        val result = FloatArray(count)
        var start = 0f
        for (index in 0 until count) {
            result[index] = start
            start += widthAt(start, scroll) + gap
        }
        return result
    }

    fun totalWidth(scroll: Float): Float {
        if (count <= 0) return 0f
        val result = startsAt(scroll)
        return result[count - 1] + widthAt(result[count - 1], scroll)
    }

    fun rest(index: Int): Float {
        if (!initialized || count <= 0) return 0f
        val target = index.coerceIn(0, count - 1)
        var scroll = target * (large + gap)
        repeat(12) {
            var start = 0f
            for (slot in 0 until target) {
                start += widthAt(start, scroll) + gap
            }
            if (abs(start - scroll) < 0.25f) return start.coerceIn(0f, maxScrollAt(start))
            scroll = start
        }
        return scroll.coerceIn(0f, maxScrollAt(scroll))
    }

    fun nearest(scroll: Float): Int {
        if (count <= 0) return 0
        val positions = startsAt(scroll)
        var best = 0
        var bestDistance = Float.MAX_VALUE
        for (index in positions.indices) {
            val distance = abs(positions[index] - scroll)
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        return best
    }

    fun clamp(scroll: Float): Float = scroll.coerceIn(0f, maxScroll)

    fun maxScrollAt(scroll: Float): Float =
        (totalWidth(scroll) + 2f * padding - viewport).coerceAtLeast(0f)
}
