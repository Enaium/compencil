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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.ScrollElement
import cn.enaium.compencil.ui.then

/**
 * Rejects scrollable containers measured with infinite constraints on their
 * scrolling axis, which would make the scroll range indeterminate.
 */
fun checkScrollableContainerConstraints(constraints: Constraints, orientation: Orientation) {
    when (orientation) {
        Orientation.Vertical -> check(constraints.maxHeight != Constraints.Infinity) {
            "Vertically scrollable component was measured with an infinity maximum height constraint"
        }
        Orientation.Horizontal -> check(constraints.maxWidth != Constraints.Infinity) {
            "Horizontally scrollable component was measured with an infinity maximum width constraint"
        }
    }
}

/** Called with the amount scrolled by a programmatic scroll operation. */
fun interface ScrollScope {

    /** Scrolls by [pixels] and returns the amount consumed. */
    fun scrollBy(pixels: Float): Float
}

/**
 * A scrollable offset that can be attached to a gesture with [scrollable].
 * Implementations decide how much of a requested delta can be consumed.
 */
interface ScrollableState {

    /** Whether a drag, fling, or programmatic scroll is currently active. */
    val isScrollInProgress: Boolean

    /** Consumes [delta] pixels and returns how much was actually consumed. */
    fun consumeScrollDelta(delta: Float): Float

    /** Dispatches a raw delta outside of a scroll gesture. */
    fun dispatchRawDelta(delta: Float): Float = consumeScrollDelta(delta)

    /**
     * Runs [block] against this state while marking scrolling as in progress.
     * The default implementation does not track activity; stateful
     * implementations override it to drive [isScrollInProgress].
     */
    suspend fun scroll(block: suspend ScrollScope.() -> Unit) {
        block(object : ScrollScope {
            override fun scrollBy(pixels: Float): Float = dispatchRawDelta(pixels)
        })
    }
}

internal class ScrollableStateImpl(
    private val consume: (Float) -> Float,
) : ScrollableState {

    private var scrollActive by mutableStateOf(false)
    private var animating by mutableStateOf(false)

    internal val drag = ScrollDrag(
        consume = { delta -> consume(delta) },
        onActiveChanged = { active -> scrollActive = active },
    )

    override val isScrollInProgress: Boolean get() = scrollActive || animating

    override fun consumeScrollDelta(delta: Float): Float = consume(delta)

    override suspend fun scroll(block: suspend ScrollScope.() -> Unit) {
        animating = true
        try {
            block(object : ScrollScope {
                override fun scrollBy(pixels: Float): Float = consumeScrollDelta(pixels)
            })
        } finally {
            animating = false
        }
    }
}

/**
 * Remembers a [ScrollableState] backed by [consumeScrollDelta]. The lambda is
 * always read through the latest composition value without restarting drags.
 */
@Composable
fun rememberScrollableState(consumeScrollDelta: (Float) -> Float): ScrollableState {
    val latest = rememberUpdatedState(consumeScrollDelta)
    return remember { ScrollableStateImpl { delta -> latest.value(delta) } }
}

private class ScrollableElement(
    private val state: ScrollableState,
    private val horizontal: Boolean,
    private val reverseDirection: Boolean,
) : ScrollElement {

    override val isHorizontal: Boolean get() = horizontal

    override val horizontalReverse: Boolean get() = horizontal && reverseDirection

    override fun scrollBy(delta: Float) {
        scrollByConsuming(delta)
    }

    override fun scrollByConsuming(delta: Float): Float {
        // Horizontal reverse direction is already applied by the input
        // dispatcher before reaching the element; vertical reverse is local.
        return if (!horizontal && reverseDirection) {
            -state.dispatchRawDelta(-delta)
        } else {
            state.dispatchRawDelta(delta)
        }
    }
}

/**
 * Makes this node respond to drag and wheel gestures along [orientation] and
 * reports consumed deltas to [state]. The node's content placement is not
 * changed; use `verticalScroll`/`horizontalScroll` or a lazy layout when the
 * content itself should move.
 */
fun Modifier.scrollable(
    state: ScrollableState,
    orientation: Orientation,
    enabled: Boolean = true,
    reverseDirection: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
): Modifier {
    if (!enabled) return this
    val horizontal = orientation == Orientation.Horizontal
    val drag = (state as? ScrollableStateImpl)?.drag ?: ScrollDrag(
        consume = { delta -> state.dispatchRawDelta(delta) },
    )
    drag.reverseHorizontal = horizontal && reverseDirection
    drag.reverseVertical = !horizontal && reverseDirection
    val element = ScrollableElement(state, horizontal, reverseDirection)
    return scrollDrag(drag, horizontal).then(element)
}
