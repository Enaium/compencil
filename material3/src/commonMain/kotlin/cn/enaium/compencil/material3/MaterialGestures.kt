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
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BoxScope
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalViewConfiguration
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerInputChange
import cn.enaium.compencil.ui.ViewConfiguration
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.pointerInput
import kotlin.math.abs

private class AxisDragState {
    var active = false
    var dragging = false
    var down = 0f
}

@Composable
private fun touchSlopPx(): Float {
    val configuration = LocalViewConfiguration.current
    val density = LocalDensity.current.density
    return if (configuration === ViewConfiguration.Default && density != 1f) {
        configuration.touchSlop * density
    } else {
        configuration.touchSlop
    }
}

/** The resting or dismissed position of a [SwipeToDismissBox]. */
enum class SwipeToDismissBoxValue { StartToEnd, EndToStart, Settled }

/**
 * State for [SwipeToDismissBox].
 *
 * Dragging updates [offset]; releasing past 40% of the row width calls
 * [confirmValueChange] and settles to the corresponding value. [dismiss] snaps
 * in a direction without requiring a gesture.
 */
class SwipeToDismissBoxState(
    initialValue: SwipeToDismissBoxValue = SwipeToDismissBoxValue.Settled,
    val confirmValueChange: (SwipeToDismissBoxValue) -> Boolean = { true },
) {
    var currentValue by mutableStateOf(initialValue)
        internal set
    var targetValue by mutableStateOf(initialValue)
        internal set
    var offset by mutableStateOf(0f)
        internal set
    internal var containerWidth by mutableStateOf(0f)
    internal var animationTarget by mutableStateOf<Float?>(null)

    fun dismiss(direction: SwipeToDismissBoxValue) {
        if (direction == SwipeToDismissBoxValue.Settled) {
            currentValue = SwipeToDismissBoxValue.Settled
            targetValue = SwipeToDismissBoxValue.Settled
            settle(0f)
            return
        }
        if (!confirmValueChange(direction)) return
        currentValue = direction
        targetValue = direction
        animationTarget = if (direction == SwipeToDismissBoxValue.StartToEnd) {
            containerWidth.toFloat()
        } else {
            -containerWidth.toFloat()
        }
    }

    fun reset() {
        currentValue = SwipeToDismissBoxValue.Settled
        targetValue = SwipeToDismissBoxValue.Settled
        animationTarget = 0f
    }

    internal fun settle(newOffset: Float) {
        animationTarget = newOffset
    }
}

@Composable
fun rememberSwipeToDismissBoxState(
    initialValue: SwipeToDismissBoxValue = SwipeToDismissBoxValue.Settled,
    confirmValueChange: (SwipeToDismissBoxValue) -> Boolean = { true },
): SwipeToDismissBoxState {
    val latestConfirmValueChange = rememberUpdatedState(confirmValueChange)
    return remember(initialValue) {
        SwipeToDismissBoxState(initialValue) { direction -> latestConfirmValueChange.value(direction) }
    }
}

/**
 * A Material 3 swipe-to-dismiss container. The foreground content follows the
 * pointer horizontally and settles at a 40% threshold. The background slot is
 * shown behind the foreground.
 */
@Composable
fun SwipeToDismissBox(
    state: SwipeToDismissBoxState,
    backgroundContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enableDismissFromStartToEnd: Boolean = true,
    enableDismissFromEndToStart: Boolean = true,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val settle = remember { AnimatableFloat(state.offset) }
    val animationTarget = state.animationTarget
    LaunchedEffect(animationTarget) {
        val target = animationTarget ?: return@LaunchedEffect
        settle.snapTo(state.offset)
        settle.animateTo(target, tween(220, FastOutSlowInEasing))
        state.offset = target
        state.animationTarget = null
    }
    val displayedOffset = if (animationTarget != null) settle.value.value else state.offset
    val widthDp = with(density) { displayedOffset.toDp() }
    val touchSlop = touchSlopPx()
    val drag = remember { AxisDragState() }
    Box(modifier.clipToBounds().onPlaced { state.containerWidth = it.size.width.toFloat() }) {
        Box(Modifier.fillMaxSize()) { backgroundContent() }
        Box(
            Modifier.offset(x = widthDp).pointerInput { change ->
                when (change.type) {
                    PointerEventType.Press -> {
                        drag.active = true
                        drag.dragging = false
                        drag.down = change.position.x
                        if (state.animationTarget != null) {
                            state.offset = settle.value.value
                            state.animationTarget = null
                        }
                    }
                    PointerEventType.Move -> if (drag.active && change.pressed) {
                        val delta = if (!drag.dragging) {
                            val dx = change.position.x - drag.down
                            if (dx == 0f || abs(dx) < touchSlop) return@pointerInput
                            drag.dragging = true
                            dx - if (dx > 0f) touchSlop else -touchSlop
                        } else {
                            change.position.x - change.previousPosition.x
                        }
                        val next = state.offset + delta
                        val startLimit = if (enableDismissFromStartToEnd) state.containerWidth else 0f
                        val endLimit = if (enableDismissFromEndToStart) -state.containerWidth else 0f
                        state.offset = next.coerceIn(endLimit, startLimit)
                        change.consume()
                    }
                    PointerEventType.Release -> if (drag.active) {
                        val wasDragging = drag.dragging
                        drag.active = false
                        drag.dragging = false
                        val threshold = state.containerWidth * 0.4f
                        val value = when {
                            state.offset > threshold && enableDismissFromStartToEnd -> SwipeToDismissBoxValue.StartToEnd
                            state.offset < -threshold && enableDismissFromEndToStart -> SwipeToDismissBoxValue.EndToStart
                            else -> SwipeToDismissBoxValue.Settled
                        }
                        if (value == SwipeToDismissBoxValue.Settled) {
                            state.currentValue = SwipeToDismissBoxValue.Settled
                            state.targetValue = SwipeToDismissBoxValue.Settled
                            state.animationTarget = 0f
                        } else if (state.confirmValueChange(value)) {
                            state.currentValue = value
                            state.targetValue = value
                            state.animationTarget = if (value == SwipeToDismissBoxValue.StartToEnd) {
                                state.containerWidth.toFloat()
                            } else {
                                -state.containerWidth.toFloat()
                            }
                        } else {
                            state.animationTarget = 0f
                        }
                        if (wasDragging) change.consume()
                    }
                    else -> Unit
                }
            },
        ) { content() }
    }
}

/** State of the pull distance for [PullToRefreshBox]. */
class PullToRefreshState {
    var distance by mutableStateOf(0f)
        internal set

    /** Pull distance as a fraction of the 80dp refresh threshold. */
    var distanceFraction by mutableStateOf(0f)
        internal set

    /** Whether a pull gesture currently exceeds the refresh threshold. */
    val isBeyondThreshold: Boolean get() = distanceFraction >= 1f

    internal var dragging: Boolean = false
}

/** Remembers a [PullToRefreshState]. */
@Composable
fun rememberPullToRefreshState(): PullToRefreshState = remember { PullToRefreshState() }

/** Defaults and indicator for [PullToRefreshBox]. */
object PullToRefreshDefaults {

    /** Draws the default circular indicator above pull-to-refresh content. */
    @Composable
    fun Indicator(
        state: PullToRefreshState,
        isRefreshing: Boolean,
        modifier: Modifier = Modifier,
        color: cn.enaium.compencil.geometry.Color = MaterialTheme.colorScheme.primary,
        containerColor: cn.enaium.compencil.geometry.Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        val density = LocalDensity.current
        val threshold = with(density) { 80.dp.toPx() }
        val animated = animateFloatAsState(
            if (isRefreshing) threshold.coerceAtLeast(1f) else state.distance,
            tween(220),
        ).value
        val pull = if (state.dragging) state.distance else animated
        if (!isRefreshing && pull <= 0.001f) return
        val y = with(density) { (pull - threshold * 0.55f).coerceAtLeast(0f).toDp() }
        Box(
            modifier.offset(y = y).size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = color,
                trackColor = containerColor,
            )
        }
    }
}

/**
 * A Material 3 pull-to-refresh container. Dragging down accumulates distance;
 * releasing beyond 80dp invokes [onRefresh]. The content translates with the
 * gesture and the [indicator] slot is composed above it.
 */
@Composable
fun PullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    contentAlignment: Alignment = Alignment.TopStart,
    indicator: @Composable BoxScope.() -> Unit = {
        PullToRefreshDefaults.Indicator(
            state = state,
            isRefreshing = isRefreshing,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    },
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { 80.dp.toPx() }
    val animated = animateFloatAsState(if (isRefreshing) threshold.coerceAtLeast(1f) else state.distance,
        tween(220)).value
    val distance = if (state.dragging) state.distance else animated
    val offsetDp = with(density) { distance.toDp() }
    val touchSlop = touchSlopPx()
    val drag = remember { AxisDragState() }
    Box(modifier.pointerInput { change ->
        when (change.type) {
            PointerEventType.Press -> {
                drag.active = true
                drag.dragging = false
                drag.down = change.position.y
                state.dragging = true
            }
            PointerEventType.Move -> if (drag.active && change.pressed) {
                val pull = change.position.y - drag.down
                if (!drag.dragging) {
                    if (pull <= 0f || pull < touchSlop) return@pointerInput
                    drag.dragging = true
                }
                 state.distance = (pull - touchSlop).coerceAtLeast(0f) * 0.55f
                 state.distanceFraction = (state.distance / threshold).coerceAtLeast(0f)
                 change.consume()
            }
            PointerEventType.Release -> if (drag.active) {
                val wasDragging = drag.dragging
                drag.active = false
                drag.dragging = false
                state.dragging = false
                 if (wasDragging && state.distance >= threshold) onRefresh()
                 state.distance = 0f
                 state.distanceFraction = 0f
            }
            else -> Unit
        }
    }) {
        Box(
            Modifier.fillMaxSize().offset(y = offsetDp),
            contentAlignment = contentAlignment,
        ) { content() }
        indicator()
    }
}

private fun Float.coerceAtLeast(minimum: Float): Float = if (this < minimum) minimum else this
