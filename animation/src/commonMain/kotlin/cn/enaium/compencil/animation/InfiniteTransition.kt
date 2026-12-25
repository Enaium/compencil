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
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos

/**
 * A transition whose children repeat forever on the composition frame clock.
 *
 * Each child is driven by the same elapsed time, so multiple properties stay in
 * phase. Children repeat the animation configured by [InfiniteRepeatableSpec].
 */
class InfiniteTransition internal constructor(
    internal val defaultStartOffset: StartOffset,
) {

    internal var elapsedNanos: Long = 0L
        private set

    private val listeners = ArrayList<(Long) -> Unit>()

    internal fun addListener(listener: (Long) -> Unit): () -> Unit {
        listeners.add(listener)
        listener(elapsedNanos)
        return { listeners.remove(listener) }
    }

    internal suspend fun run() {
        val start = withFrameNanos { it }
        elapsedNanos = 0L
        while (true) {
            val now = withFrameNanos { it }
            elapsedNanos = (now - start).coerceAtLeast(0L)
            val current = listeners.toList()
            for (listener in current) listener(elapsedNanos)
        }
    }

    @Composable
    fun animateFloat(
        initialValue: Float,
        targetValue: Float,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "FloatAnimation",
    ): State<Float> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, FloatConverter)

    @Composable
    fun animateInt(
        initialValue: Int,
        targetValue: Int,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "IntAnimation",
    ): State<Int> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, IntConverter)

    @Composable
    fun animateDp(
        initialValue: Dp,
        targetValue: Dp,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "DpAnimation",
    ): State<Dp> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, DpConverter)

    @Composable
    fun animateColor(
        initialValue: Color,
        targetValue: Color,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "ColorAnimation",
    ): State<Color> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, ColorConverter)

    @Composable
    fun animateOffset(
        initialValue: Offset,
        targetValue: Offset,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "OffsetAnimation",
    ): State<Offset> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, OffsetConverter)

    @Composable
    fun animateIntOffset(
        initialValue: IntOffset,
        targetValue: IntOffset,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "IntOffsetAnimation",
    ): State<IntOffset> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, IntOffsetConverter)

    @Composable
    fun animateSize(
        initialValue: Size,
        targetValue: Size,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "SizeAnimation",
    ): State<Size> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, SizeConverter)

    @Composable
    fun animateIntSize(
        initialValue: IntSize,
        targetValue: IntSize,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "IntSizeAnimation",
    ): State<IntSize> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, IntSizeConverter)

    @Composable
    fun animateRect(
        initialValue: Rect,
        targetValue: Rect,
        animationSpec: InfiniteRepeatableSpec,
        label: String = "RectAnimation",
    ): State<Rect> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, RectConverter)

    @Composable
    fun <T, V : AnimationVector> animateValue(
        initialValue: T,
        targetValue: T,
        animationSpec: InfiniteRepeatableSpec,
        converter: TwoWayConverter<T, V>,
        label: String = "ValueAnimation",
    ): State<T> = animateInfiniteVectorValue(initialValue, targetValue, animationSpec, converter)

    @Composable
    fun <T : Any> animateValue(
        initialValue: T,
        targetValue: T,
        animationSpec: InfiniteRepeatableSpec,
        interpolate: (T, T, Float) -> T,
        label: String = "ValueAnimation",
    ): State<T> = animateInfiniteInterpolatedValue(initialValue, targetValue, animationSpec, interpolate)

    @Composable
    private fun <T, V : AnimationVector> animateInfiniteVectorValue(
        initialValue: T,
        targetValue: T,
        animationSpec: InfiniteRepeatableSpec,
        converter: TwoWayConverter<T, V>,
    ): State<T> {
        val effectiveSpec = remember(animationSpec, defaultStartOffset) {
            animationSpec.withDefaultOffset(defaultStartOffset)
        }
        val holder = remember(initialValue, targetValue, effectiveSpec, converter) {
            InfiniteVectorValue(initialValue, targetValue, effectiveSpec, converter)
        }
        DisposableEffect(this, holder) {
            val remove = addListener { elapsed -> holder.update(elapsed) }
            onDispose { remove() }
        }
        return holder.state
    }

    @Composable
    private fun <T : Any> animateInfiniteInterpolatedValue(
        initialValue: T,
        targetValue: T,
        animationSpec: InfiniteRepeatableSpec,
        interpolate: (T, T, Float) -> T,
    ): State<T> {
        val effectiveSpec = remember(animationSpec, defaultStartOffset) {
            animationSpec.withDefaultOffset(defaultStartOffset)
        }
        val holder = remember(initialValue, targetValue, effectiveSpec, interpolate) {
            InfiniteInterpolatedValue(initialValue, targetValue, effectiveSpec, interpolate)
        }
        DisposableEffect(this, holder) {
            val remove = addListener { elapsed -> holder.update(elapsed) }
            onDispose { remove() }
        }
        return holder.state
    }
}

private fun InfiniteRepeatableSpec.withDefaultOffset(offset: StartOffset): InfiniteRepeatableSpec =
    if (initialStartOffset.offsetMillis == 0 && offset.offsetMillis != 0) {
        copy(initialStartOffset = offset)
    } else {
        this
    }

@Composable
fun rememberInfiniteTransition(
    label: String = "InfiniteTransition",
    initialStartOffset: StartOffset? = null,
): InfiniteTransition {
    val offset = initialStartOffset ?: StartOffset(0)
    val transition = remember(label, offset) { InfiniteTransition(offset) }
    LaunchedEffect(transition) { transition.run() }
    return transition
}

private class InfiniteVectorValue<T, V : AnimationVector>(
    initialValue: T,
    targetValue: T,
    spec: InfiniteRepeatableSpec,
    private val converter: TwoWayConverter<T, V>,
) {
    private val startVector = converter.convertToVector(initialValue).copyToMutable()
    private val endVector = converter.convertToVector(targetValue).copyToMutable()
    private val zero = createMutableVector(startVector.size).also { it.reset() }
    private val evaluator = InfiniteRepeatEvaluator(
        startVector,
        endVector,
        zero,
        spec,
        DefaultVisibilityThreshold,
        keyframeConverter = { value -> converter.convertToVector(value as T) },
    )
    private val out = startVector.copyToMutable()
    private val mutableState = mutableStateOf(initialValue).also { state ->
        evaluator.valueAt(0L, out)
        state.value = converter.convertFromVector(out.asValueVector())
    }
    val state: State<T> get() = mutableState

    fun update(elapsedNanos: Long) {
        evaluator.valueAt(elapsedNanos, out)
        mutableState.value = converter.convertFromVector(out.asValueVector())
    }

    @Suppress("UNCHECKED_CAST")
    private fun AnimationVector.asValueVector(): V = this as V
}

private class InfiniteInterpolatedValue<T : Any>(
    initialValue: T,
    private val targetValue: T,
    spec: InfiniteRepeatableSpec,
    private val interpolate: (T, T, Float) -> T,
) {
    private val startValue = initialValue
    private val zero = AnimationVector1D(0f)
    private val evaluator = InfiniteRepeatEvaluator(
        AnimationVector1D(0f),
        AnimationVector1D(1f),
        zero,
        spec,
        DefaultVisibilityThreshold,
    )
    private val out = AnimationVector1D()
    private val mutableState = mutableStateOf(initialValue).also { state ->
        evaluator.valueAt(0L, out)
        state.value = interpolate(startValue, targetValue, out.value)
    }
    val state: State<T> get() = mutableState

    fun update(elapsedNanos: Long) {
        evaluator.valueAt(elapsedNanos, out)
        mutableState.value = interpolate(startValue, targetValue, out.value)
    }
}
