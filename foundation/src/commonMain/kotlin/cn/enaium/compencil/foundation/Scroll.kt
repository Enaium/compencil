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

import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalViewConfiguration
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.ViewConfiguration
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.ScrollElement
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.then
import kotlin.math.max
import cn.enaium.compencil.ui.PointerInputChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

internal fun scrollAnimationDurationNanos(distance: Long): Long {
    val pixels = abs(distance).coerceAtMost(1_200L)
    return (150_000_000L + pixels * 200_000L).coerceAtMost(400_000_000L)
}

internal suspend fun animateScrollPixels(
    start: Long,
    durationNanos: Long,
    interrupted: () -> Boolean,
    target: () -> Long,
    apply: (Long) -> Unit,
    ease: (Float) -> Float = { fraction ->
        val remaining = 1f - fraction
        1f - remaining * remaining * remaining
    },
) {
    val startTime = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        if (interrupted()) return
        val fraction = ((now - startTime).toDouble() / durationNanos.coerceAtLeast(1L).toDouble())
            .coerceIn(0.0, 1.0)
        val eased = ease(fraction.toFloat()).toDouble()
        val goal = target()
        apply((start + (goal - start) * eased).toLong())
        if (fraction >= 1.0) return
    }
}

/** A scrollable position in pixels. */
class ScrollState(initial: Int = 0) : ScrollableState {

    private val valueState = mutableStateOf(initial)
    private var plainValue = initial

    /** Current scroll offset; reads are observable in composition and placement. */
    var value: Int
        get() = valueState.value
        set(newValue) {
            plainValue = newValue
            valueState.value = newValue
        }

    /** Last offset without registering a snapshot read dependency. */
    internal val layoutValue: Int get() = plainValue

    var maxValue by mutableStateOf(0)
        internal set
    internal var measuredMaxValue = 0

    /** Main-axis size of the scroll viewport in pixels. */
    var viewportSizePx by mutableStateOf(0)
        internal set

    /** Main-axis size of the scrollable content in pixels. */
    var contentSizePx by mutableStateOf(0)
        internal set

    private var animating by mutableStateOf(false)

    val canScrollForward: Boolean get() = value < maxValue

    val canScrollBackward: Boolean get() = value > 0

    /** Whether a drag, fling, or animation is currently controlling this scroll position. */
    override val isScrollInProgress: Boolean get() = drag.isActive || animating

    private var animationGeneration = 0L

    internal val drag = ScrollDrag(::consume) { animationGeneration++ }
    internal var horizontalReverse = false
    private var fraction = 0f

    fun stopFling() {
        drag.stop()
        animationGeneration++
    }

    fun scrollBy(delta: Float) { scrollByConsuming(delta) }

    internal fun scrollByConsuming(delta: Float): Float {
        stopFling()
        return consume(delta)
    }

    override fun consumeScrollDelta(delta: Float): Float = scrollByConsuming(delta)

    override suspend fun scroll(block: suspend ScrollScope.() -> Unit) {
        animating = true
        try {
            block(object : ScrollScope {
                override fun scrollBy(pixels: Float): Float = scrollByConsuming(pixels)
            })
        } finally {
            animating = false
        }
    }

    private fun consume(delta: Float): Float {
        if (!delta.isFinite()) return 0f
        val previous = value + fraction.toDouble()
        val target = (previous + delta).coerceIn(0.0, maxValue.toDouble())
        value = target.toInt()
        fraction = (target - value).toFloat()
        return (target - previous).toFloat()
    }

    private fun applyScrollValue(position: Int) {
        fraction = 0f
        value = position.coerceIn(0, maxValue)
    }

    fun scrollTo(position: Int) {
        stopFling()
        applyScrollValue(position)
    }

    /** Smoothly scrolls by [delta] pixels and returns the consumed pixel delta. */
    suspend fun animateScrollBy(delta: Float): Float {
        if (!delta.isFinite() || maxValue <= 0) return 0f
        val start = value + fraction.toDouble()
        val target = (start + delta).coerceIn(0.0, maxValue.toDouble()).toInt()
        animateScrollTo(target)
        return (value - start).toFloat()
    }

    /** Smoothly scrolls to [value], clamped to the measured scroll range. */
    suspend fun animateScrollTo(value: Int) {
        val target = value.coerceIn(0, maxValue)
        if (target == this.value) {
            scrollTo(target)
            return
        }
        stopFling()
        val generation = animationGeneration
        val start = this.value.toLong()
        animating = true
        try {
            animateScrollPixels(
                start = start,
                durationNanos = scrollAnimationDurationNanos(target - start),
                interrupted = { drag.isActive || animationGeneration != generation },
                target = { target.toLong() },
                apply = { pixel -> applyScrollValue(pixel.toInt()) },
            )
        } finally {
            animating = false
        }
        if (!drag.isActive && animationGeneration == generation) applyScrollValue(target)
    }
}

private val ScrollStateSaver = Saver<ScrollState, Int>(
    save = { it.value },
    restore = { ScrollState(it) },
)

@Composable
fun rememberScrollState(initial: Int = 0): ScrollState =
    rememberSaveable(initial, saver = ScrollStateSaver) { ScrollState(initial) }

private data class ScrollModifier(
    private val state: ScrollState,
    private val horizontal: Boolean,
) : LayoutModifier, ScrollElement {

    override val isHorizontal: Boolean get() = horizontal
    override val horizontalReverse: Boolean get() = horizontal && state.horizontalReverse

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        checkScrollableContainerConstraints(
            constraints,
            if (horizontal) Orientation.Horizontal else Orientation.Vertical,
        )
        if (horizontal) state.horizontalReverse = scope.layoutDirection.isRtl
        val childConstraints = if (horizontal) {
            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        } else {
            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        }
        val placeable = measurable.measure(childConstraints)
        // The scroll viewport wraps its content on the main axis and stays
        // inside the incoming constraints so bounded popup/scroll containers do
        // not stretch to the full window when their content is shorter.
        val viewportWidth = constraints.constrainWidth(placeable.width)
        val viewportHeight = constraints.constrainHeight(placeable.height)
        if (horizontal) {
            state.contentSizePx = placeable.width
            state.viewportSizePx = viewportWidth
        } else {
            state.contentSizePx = placeable.height
            state.viewportSizePx = viewportHeight
        }
        val maxScroll = if (horizontal) {
            max(0, placeable.width - viewportWidth)
        } else {
            max(0, placeable.height - viewportHeight)
        }
        if (state.measuredMaxValue != maxScroll) {
            state.measuredMaxValue = maxScroll
            state.maxValue = maxScroll
        }
        val rawValue = state.layoutValue
        if (rawValue !in 0..maxScroll) state.scrollTo(rawValue)
        state.drag.reverseHorizontal = horizontalReverse
        return scope.layout(viewportWidth, viewportHeight) { originX, originY ->
            val offset = state.value
            if (horizontal) {
                val x = if (horizontalReverse) offset - maxScroll else -offset
                placeable.place(originX + x, originY)
            } else {
                placeable.place(originX, originY - offset)
            }
        }
    }

    override fun scrollBy(delta: Float) {
        state.scrollBy(delta)
    }

    override fun scrollByConsuming(delta: Float): Float = state.scrollByConsuming(delta)
}

internal class ScrollDrag(
    private val consume: (Float) -> Float,
    private val onActiveChanged: (Boolean) -> Unit = {},
    private val onInteraction: () -> Unit = {},
) {
    private var job: Job? = null
    private var tracking = false
    private var dragging = false
    private var active by mutableStateOf(false)

    private fun updateActive(value: Boolean) {
        if (active != value) {
            active = value
            onActiveChanged(value)
        }
    }
    private var sampleTime = 0L
    private var lastMoveTime = 0L
    private var pending = 0f
    private var velocity = 0f
    private var downX = 0f
    private var downY = 0f
    private var pointerId = -1

    /** Optional gesture fling hook supplied by higher-level scroll containers. */
    var customFling: (suspend (Float) -> Unit)? = null

    var reverseHorizontal: Boolean = false

    var reverseVertical: Boolean = false

    internal val isActive: Boolean get() = active

    fun stop() {
        val previous = job
        job = null
        previous?.cancel()
        tracking = false
        dragging = false
        updateActive(false)
        pending = 0f
        velocity = 0f
        sampleTime = 0L
        lastMoveTime = 0L
        pointerId = -1
    }

    fun handle(change: PointerInputChange, horizontal: Boolean, touchSlop: Float) {
        when (change.type) {
            PointerEventType.Press -> {
                stop()
                onInteraction()
                tracking = true
                downX = change.position.x
                downY = change.position.y
                pointerId = change.id
                sampleTime = change.uptimeMillis
                lastMoveTime = change.uptimeMillis
            }
            PointerEventType.Move -> {
                if (!tracking || !change.pressed || change.id != pointerId) return
                if (change.isConsumed) {
                    stop()
                    return
                }
                lastMoveTime = change.uptimeMillis
                val slop = touchSlop.coerceAtLeast(0f)
                val delta: Float
                if (!dragging) {
                    val displacement = if (horizontal) change.position.x - downX else change.position.y - downY
                    val distance = abs(displacement)
                    if (distance <= 0f || distance < slop) return
                    dragging = true
                    val fromDown = if (horizontal) downX - change.position.x else downY - change.position.y
                    val overSlop = fromDown - if (fromDown > 0f) slop else -slop
                    delta = if ((horizontal && reverseHorizontal) || (!horizontal && reverseVertical)) {
                        -overSlop
                    } else {
                        overSlop
                    }
                } else {
                    val raw = if (horizontal) change.previousPosition.x - change.position.x
                        else change.previousPosition.y - change.position.y
                    delta = if ((horizontal && reverseHorizontal) || (!horizontal && reverseVertical)) {
                        -raw
                    } else {
                        raw
                    }
                }
                val consumed = consume(delta)
                if (consumed != 0f) updateActive(true)
                // Once a scroll owns the pointer, keep consuming even at an edge so
                // the same gesture cannot turn into a click.
                if (consumed != 0f || active) change.consume()
                pending += consumed
                val elapsed = change.uptimeMillis - sampleTime
                if (elapsed > 0) accumulateVelocity(change.uptimeMillis, elapsed)
            }
            PointerEventType.Release -> if (tracking && change.id == pointerId) {
                val wasActive = active
                tracking = false
                dragging = false
                pointerId = -1
                // A fast sample batch can end on the same millisecond as the
                // previous sample. Flush the final displacement so the finger's
                // last movement still contributes to the fling velocity.
                if (pending != 0f) {
                    val elapsed = change.uptimeMillis - sampleTime
                    if (elapsed > 0L) {
                        accumulateVelocity(change.uptimeMillis, elapsed)
                    } else if (elapsed == 0L) {
                        accumulateVelocity(change.uptimeMillis, 1L)
                    }
                }
                val scope = change.coroutineScope
                val shouldFling = customFling != null ||
                    (change.uptimeMillis - lastMoveTime in 0..100 && abs(velocity) >= 40f)
                if (wasActive && scope != null && shouldFling) {
                    startFling(scope, velocity)
                } else {
                    updateActive(false)
                }
            }
            PointerEventType.Scroll -> {
                onInteraction()
                stop()
            }
            else -> Unit
        }
    }

    private fun accumulateVelocity(nowMillis: Long, elapsedMillis: Long) {
        if (elapsedMillis <= 0L) return
        val sample = (pending * 1000f / elapsedMillis).coerceIn(-12000f, 12000f)
        velocity = if (velocity == 0f || elapsedMillis > 100 || sample * velocity <= 0f) {
            sample
        } else {
            velocity * 0.3f + sample * 0.7f
        }
        pending = 0f
        sampleTime = nowMillis
    }

    private fun startFling(scope: CoroutineScope, initialVelocity: Float) {
        val previous = job
        job = null
        previous?.cancel()
        var started: Job? = null
        val custom = customFling
        started = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                if (custom != null) {
                    custom(initialVelocity)
                } else {
                    var speed = initialVelocity
                    var previousTime = withFrameNanos { it }
                    while (abs(speed) >= 10f) {
                        val now = withFrameNanos { it }
                        if (now <= previousTime) continue
                        val seconds = (now - previousTime) / 1_000_000_000.0
                        previousTime = now
                        val decay = exp(-5.0 * seconds).toFloat()
                        val delta = speed * (1f - decay) / 5f
                        if (abs(consume(delta) - delta) > 0.01f) break
                        speed *= decay
                    }
                }
            } finally {
                if (job === started) {
                    job = null
                    if (!tracking) updateActive(false)
                }
            }
        }
        job = started
        updateActive(started.isActive)
    }
}

internal fun Modifier.scrollDrag(drag: ScrollDrag, horizontal: Boolean): Modifier {
    val viewConfiguration = LocalViewConfiguration.current
    val density = LocalDensity.current.density
    val touchSlop = if (viewConfiguration === ViewConfiguration.Default && density != 1f) {
        viewConfiguration.touchSlop * density
    } else {
        viewConfiguration.touchSlop
    }
    return pointerInput { change -> drag.handle(change, horizontal, touchSlop) }
}

fun Modifier.verticalScroll(state: ScrollState): Modifier =
    clipToBounds().scrollDrag(state.drag, horizontal = false).then(ScrollModifier(state, horizontal = false))

fun Modifier.horizontalScroll(state: ScrollState): Modifier =
    clipToBounds().scrollDrag(state.drag, horizontal = true).then(ScrollModifier(state, horizontal = true))
