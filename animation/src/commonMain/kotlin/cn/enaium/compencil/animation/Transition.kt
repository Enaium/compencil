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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Remembers a transition whose child properties share a frame clock and settle together. */
@Composable
fun <S> updateTransition(targetState: S, label: String = "Transition"): Transition<S> {
    val scope = rememberCoroutineScope()
    val transition = remember { Transition(targetState, scope) }
    DisposableEffect(transition) { onDispose { transition.dispose() } }
    transition.update(targetState)
    return transition
}

class Transition<S> internal constructor(initialState: S, private val scope: CoroutineScope) {
    /** The last state reached by all participating properties. */
    var currentState: S by mutableStateOf(initialState)
        private set

    var targetState: S by mutableStateOf(initialState)
        private set

    var isRunning: Boolean by mutableStateOf(false)
        private set

    private val children = mutableListOf<PropertyAnimation<*>>()
    private var job: Job? = null
    private var updatingTarget = false
    private var disposed = false

    @Composable
    internal fun update(target: S) {
        if (targetState != target) {
            updatingTarget = true
            targetState = target
            // All child calls, including those in independently observing scopes, update before effects run.
            SideEffect {
                updatingTarget = false
                reconcile()
            }
        }
    }

    @Composable
    fun animateFloat(animationSpec: AnimationSpec = tween(), targetValue: (S) -> Float): State<Float> =
        animate(animationSpec, targetValue) { start, end, fraction -> start + (end - start) * fraction }

    @Composable
    fun animateInt(animationSpec: AnimationSpec = tween(), targetValue: (S) -> Int): State<Int> =
        animate(animationSpec, targetValue, ::interpolateInt)

    @Composable
    fun animateDp(animationSpec: AnimationSpec = tween(), targetValue: (S) -> Dp): State<Dp> =
        animate(animationSpec, targetValue) { start, end, fraction -> start + (end - start) * fraction }

    @Composable
    fun animateColor(animationSpec: AnimationSpec = tween(), targetValue: (S) -> Color): State<Color> =
        animate(animationSpec, targetValue, ::interpolateColor)

    /** Segment receiver used to choose an animation spec for the active state transition. */
    class Segment<S> internal constructor() {
        internal var initialState: S? = null
        internal var targetState: S? = null

        fun isTransitioningTo(targetState: S, startingState: S): Boolean =
            this.targetState == targetState && initialState == startingState
    }

    private fun resolveTransitionSpec(
        transitionSpec: Segment<S>.() -> AnimationSpec,
    ): AnimationSpec {
        val segment = Segment<S>()
        segment.initialState = currentState
        segment.targetState = targetState
        return segment.transitionSpec()
    }

    @Composable
    fun animateFloat(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Float,
    ): State<Float> = animateFloat(resolveTransitionSpec(transitionSpec), targetValue)

    @Composable
    fun animateInt(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Int,
    ): State<Int> = animateInt(resolveTransitionSpec(transitionSpec), targetValue)

    @Composable
    fun animateDp(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Dp,
    ): State<Dp> = animateDp(resolveTransitionSpec(transitionSpec), targetValue)

    @Composable
    fun animateColor(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Color,
    ): State<Color> = animateColor(resolveTransitionSpec(transitionSpec), targetValue)

    @Composable
    fun <T : Any> animateValue(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> T,
        interpolate: (T, T, Float) -> T,
    ): State<T> = animate(animationSpec, targetValue, interpolate)

    @Composable
    fun <T : Any> animateValue(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> T,
        interpolate: (T, T, Float) -> T,
    ): State<T> = animate(resolveTransitionSpec(transitionSpec), targetValue, interpolate)

    @Composable
    fun <T : Any, V : AnimationVector> animateValue(
        typeConverter: TwoWayConverter<T, V>,
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> T,
    ): State<T> = animate(animationSpec, targetValue, convertedInterpolator(typeConverter))

    @Composable
    fun <T : Any, V : AnimationVector> animateValue(
        typeConverter: TwoWayConverter<T, V>,
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> T,
    ): State<T> = animate(resolveTransitionSpec(transitionSpec), targetValue, convertedInterpolator(typeConverter))

    @Composable
    fun animateOffset(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> Offset,
    ): State<Offset> = animate(animationSpec, targetValue, ::interpolateOffset)

    @Composable
    fun animateOffset(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Offset,
    ): State<Offset> = animate(resolveTransitionSpec(transitionSpec), targetValue, ::interpolateOffset)

    @Composable
    fun animateIntOffset(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> IntOffset,
    ): State<IntOffset> = animate(animationSpec, targetValue, ::interpolateIntOffset)

    @Composable
    fun animateIntOffset(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> IntOffset,
    ): State<IntOffset> = animate(resolveTransitionSpec(transitionSpec), targetValue, ::interpolateIntOffset)

    @Composable
    fun animateSize(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> Size,
    ): State<Size> = animate(animationSpec, targetValue, ::interpolateSizeValue)

    @Composable
    fun animateSize(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Size,
    ): State<Size> = animate(resolveTransitionSpec(transitionSpec), targetValue, ::interpolateSizeValue)

    @Composable
    fun animateIntSize(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> IntSize,
    ): State<IntSize> = animate(animationSpec, targetValue, ::interpolateIntSize)

    @Composable
    fun animateIntSize(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> IntSize,
    ): State<IntSize> = animate(resolveTransitionSpec(transitionSpec), targetValue, ::interpolateIntSize)

    @Composable
    fun animateRect(
        animationSpec: AnimationSpec = tween(),
        targetValue: (S) -> Rect,
    ): State<Rect> = animate(animationSpec, targetValue, ::interpolateRect)

    @Composable
    fun animateRect(
        transitionSpec: Segment<S>.() -> AnimationSpec,
        targetValue: (S) -> Rect,
    ): State<Rect> = animate(resolveTransitionSpec(transitionSpec), targetValue, ::interpolateRect)

    @Composable
    private fun <T : Any> animate(
        spec: AnimationSpec,
        targetValue: (S) -> T,
        interpolate: (T, T, Float) -> T,
    ): State<T> {
        val child = remember(this) { PropertyAnimation(targetValue(currentState), spec, interpolate) }
        DisposableEffect(child) {
            children.add(child)
            onDispose {
                children.remove(child)
                if (!updatingTarget) reconcile()
            }
        }
        if (child.retarget(targetValue(targetState), spec) && !updatingTarget) {
            SideEffect { reconcile() }
        }
        return child
    }

    private fun reconcile() {
        if (disposed) return
        if (children.none { it.running }) {
            job?.cancel()
            job = null
            isRunning = false
            currentState = targetState
        } else if (job == null) {
            isRunning = true
            job = scope.launch {
                do {
                    val now = withFrameNanos { it }
                    var running = false
                    for (child in children) {
                        child.advance(now)
                        if (child.running) running = true
                    }
                } while (running)
                job = null
                isRunning = false
                currentState = targetState
            }
        }
    }

    internal fun dispose() {
        disposed = true
        job?.cancel()
        job = null
        isRunning = false
        children.clear()
    }
}

/** A sampled property. Retargeting starts a new timeline at the last displayed value. */
internal class PropertyAnimation<T : Any>(
    initial: T,
    initialSpec: AnimationSpec,
    private val interpolate: (T, T, Float) -> T,
) : State<T> {
    override var value: T by mutableStateOf(initial)
        private set
    var spec = initialSpec
        private set
    var target: T = initial
        private set
    var running = false
        private set
    private var start = initial
    private var startTime: Long? = null
    private var animation: VectorAnimation? = null
    private val scalarOut = AnimationVector1D()

    fun retarget(end: T, animationSpec: AnimationSpec, constrainedStart: T? = null): Boolean {
        if (end == target && animationSpec == spec && constrainedStart == null) return false
        target = end
        spec = animationSpec
        start = constrainedStart ?: value
        startTime = null
        if (start == end) {
            animation = null
            running = false
            value = end
            return true
        }
        val created = createVectorAnimation(
            animationSpec,
            AnimationVector1D(0f),
            AnimationVector1D(1f),
            null,
            DefaultVisibilityThreshold,
        )
        animation = created
        running = created.durationNanos > 0L
        value = if (running) start else end
        return true
    }

    fun advance(now: Long) {
        if (!running) return
        val first = startTime
        if (first == null) {
            startTime = now
            return
        }
        val elapsed = now - first
        val current = animation
        if (current == null) {
            value = target
            running = false
            return
        }
        if (current.isFinished(elapsed)) {
            value = if (current.finalValueIsEnd) {
                target
            } else {
                current.finalValue(scalarOut)
                interpolate(start, target, scalarOut.value)
            }
            running = false
        } else {
            current.valueAt(elapsed.coerceAtLeast(0L), scalarOut)
            value = interpolate(start, target, scalarOut.value)
        }
    }
}

internal fun interpolateInt(start: Int, end: Int, fraction: Float): Int =
    (start + (end.toDouble() - start) * fraction).roundToInt()

internal fun interpolateColor(start: Color, end: Color, fraction: Float): Color {
    val space = start.colorSpace
    val target = if (end.colorSpace == space) end else end.convert(space)
    return Color.fromArgb(
        channel(start.alpha, target.alpha, fraction),
        channel(start.red, target.red, fraction),
        channel(start.green, target.green, fraction),
        channel(start.blue, target.blue, fraction),
        colorSpace = space,
    )
}

private fun channel(start: Int, end: Int, fraction: Float): Int =
    (start + (end - start) * fraction).roundToInt().coerceIn(0, 255)

private fun interpolateOffset(start: Offset, end: Offset, fraction: Float): Offset =
    Offset(start.x + (end.x - start.x) * fraction, start.y + (end.y - start.y) * fraction)

private fun interpolateIntOffset(start: IntOffset, end: IntOffset, fraction: Float): IntOffset =
    IntOffset(interpolateInt(start.x, end.x, fraction), interpolateInt(start.y, end.y, fraction))

private fun interpolateSizeValue(start: Size, end: Size, fraction: Float): Size =
    Size(start.width + (end.width - start.width) * fraction, start.height + (end.height - start.height) * fraction)

private fun interpolateIntSize(start: IntSize, end: IntSize, fraction: Float): IntSize =
    IntSize(interpolateInt(start.width, end.width, fraction), interpolateInt(start.height, end.height, fraction))

private fun interpolateRect(start: Rect, end: Rect, fraction: Float): Rect = Rect(
    start.left + (end.left - start.left) * fraction,
    start.top + (end.top - start.top) * fraction,
    start.right + (end.right - start.right) * fraction,
    start.bottom + (end.bottom - start.bottom) * fraction,
)

private fun <T, V : AnimationVector> convertedInterpolator(
    converter: TwoWayConverter<T, V>,
): (T, T, Float) -> T = { start, end, fraction ->
    val startVector = converter.convertToVector(start)
    val endVector = converter.convertToVector(end)
    val out = startVector.copyToMutable()
    lerpVectors(startVector, endVector, fraction, out)
    @Suppress("UNCHECKED_CAST")
    converter.convertFromVector(out as V)
}
