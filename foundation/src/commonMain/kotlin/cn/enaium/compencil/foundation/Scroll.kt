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
import cn.enaium.compencil.ui.PointerEventType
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

/** A scrollable position in pixels. */
class ScrollState(initial: Int = 0) {

    var value by mutableStateOf(initial)

    var maxValue by mutableStateOf(0)
        internal set
    internal var measuredMaxValue = 0

    val canScrollForward: Boolean get() = value < maxValue

    val canScrollBackward: Boolean get() = value > 0

    internal val drag = ScrollDrag(::consume)
    internal var horizontalReverse = false
    private var fraction = 0f

    fun stopFling() = drag.stop()

    fun scrollBy(delta: Float) { scrollByConsuming(delta) }

    internal fun scrollByConsuming(delta: Float): Float {
        stopFling()
        return consume(delta)
    }

    private fun consume(delta: Float): Float {
        if (!delta.isFinite()) return 0f
        val previous = value + fraction.toDouble()
        val target = (previous + delta).coerceIn(0.0, maxValue.toDouble())
        value = target.toInt()
        fraction = (target - value).toFloat()
        return (target - previous).toFloat()
    }

    fun scrollTo(position: Int) {
        stopFling()
        fraction = 0f
        value = position.coerceIn(0, maxValue)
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
        if (horizontal) state.horizontalReverse = scope.layoutDirection.isRtl
        val childConstraints = if (horizontal) {
            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        } else {
            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        }
        val placeable = measurable.measure(childConstraints)
        val viewportWidth = if (horizontal) {
            if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
        } else {
            constraints.constrainWidth(placeable.width)
        }
        val viewportHeight = if (horizontal) {
            constraints.constrainHeight(placeable.height)
        } else {
            if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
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
        if (state.value !in 0..maxScroll) state.scrollTo(state.value)
        state.drag.reverseHorizontal = horizontalReverse
        val offset = state.value
        return scope.layout(viewportWidth, viewportHeight) { originX, originY ->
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

internal class ScrollDrag(private val consume: (Float) -> Float) {
    private var job: Job? = null
    private var tracking = false
    private var sampleTime = 0L
    private var pending = 0f
    private var velocity = 0f

    var reverseHorizontal: Boolean = false

    internal val isActive: Boolean get() = tracking || job?.isActive == true

    fun stop() {
        job?.cancel()
        job = null
        tracking = false
        pending = 0f
        velocity = 0f
    }

    fun handle(change: PointerInputChange, horizontal: Boolean) {
        when (change.type) {
            PointerEventType.Press -> {
                stop()
                tracking = true
                sampleTime = change.uptimeMillis
            }
            PointerEventType.Move -> if (tracking && change.pressed) {
                val raw = if (horizontal) change.previousPosition.x - change.position.x
                    else change.previousPosition.y - change.position.y
                val delta = if (horizontal && reverseHorizontal) -raw else raw
                val consumed = consume(delta)
                if (consumed != 0f) change.consume()
                pending += consumed
                val elapsed = change.uptimeMillis - sampleTime
                if (elapsed > 0) {
                    val sample = (pending * 1000f / elapsed).coerceIn(-12000f, 12000f)
                    velocity = if (velocity == 0f || elapsed > 100 || sample * velocity <= 0f) sample
                        else velocity * 0.3f + sample * 0.7f
                    pending = 0f
                    sampleTime = change.uptimeMillis
                }
            }
            PointerEventType.Release -> if (tracking) {
                tracking = false
                val scope = change.coroutineScope
                if (scope != null && change.uptimeMillis - sampleTime in 0..100 && abs(velocity) >= 40f) {
                    startFling(scope, velocity)
                }
            }
            PointerEventType.Scroll -> stop()
            else -> Unit
        }
    }

    private fun startFling(scope: CoroutineScope, initialVelocity: Float) {
        job?.cancel()
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var speed = initialVelocity
            var previous = withFrameNanos { it }
            while (abs(speed) >= 10f) {
                val now = withFrameNanos { it }
                if (now <= previous) continue
                val seconds = (now - previous) / 1_000_000_000.0
                previous = now
                val decay = exp(-5.0 * seconds).toFloat()
                val delta = speed * (1f - decay) / 5f
                if (abs(consume(delta) - delta) > 0.01f) break
                speed *= decay
            }
        }
    }
}

internal fun Modifier.scrollDrag(drag: ScrollDrag, horizontal: Boolean): Modifier =
    pointerInput { change -> drag.handle(change, horizontal) }

fun Modifier.verticalScroll(state: ScrollState): Modifier =
    clipToBounds().scrollDrag(state.drag, horizontal = false).then(ScrollModifier(state, horizontal = false))

fun Modifier.horizontalScroll(state: ScrollState): Modifier =
    clipToBounds().scrollDrag(state.drag, horizontal = true).then(ScrollModifier(state, horizontal = true))
