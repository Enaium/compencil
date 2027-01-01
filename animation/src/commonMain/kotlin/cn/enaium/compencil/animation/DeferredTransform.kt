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
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.ui.TransformOrigin

/**
 * Scope for manually manipulating the visual transformation of content during
 * a deferred transition such as a predictive back gesture.
 */
interface TransformScope {
    var alpha: Float
    var scale: Float
    var transformOrigin: TransformOrigin
    var offset: IntOffset
    var veil: Color
}

/** Snapshot of values configured through a [TransformScope]. */
data class TransformValues(
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val transformOrigin: TransformOrigin = TransformOrigin.Center,
    val offset: IntOffset = IntOffset.Zero,
    val veil: Color = Color.Transparent,
)

/**
 * Holds a deferred transformation block for one side of a transition.
 * Every evaluation starts from resting values, matching Compose's deferred
 * transition contract.
 */
class MutableTransform internal constructor() {

    private var block: (TransformScope.(IntSize) -> Unit)? = null

    internal fun update(block: TransformScope.(IntSize) -> Unit) {
        this.block = block
    }

    internal fun evaluate(fullSize: IntSize): TransformValues {
        val scope = MutableTransformScope()
        block?.invoke(scope, fullSize)
        return scope.values
    }
}

private class MutableTransformScope : TransformScope {
    override var alpha: Float = 1f
    override var scale: Float = 1f
    override var transformOrigin: TransformOrigin = TransformOrigin.Center
    override var offset: IntOffset = IntOffset.Zero
    override var veil: Color = Color.Transparent

    val values: TransformValues
        get() = TransformValues(alpha, scale, transformOrigin, offset, veil)
}

/**
 * Allows manual manipulation of both entering and exiting content during a
 * predictive transition.
 */
class MutableContentTransform(
    internal val initialTransform: MutableTransform = MutableTransform(),
    internal val targetTransform: MutableTransform = MutableTransform(),
) {

    private var sharedElementProgressProvider: (() -> Float)? = null

    /** Defines the visual transformation applied to exiting (initial) content. */
    fun initialContentTransform(block: TransformScope.(fullSize: IntSize) -> Unit) {
        initialTransform.update(block)
    }

    /** Defines the visual transformation applied to entering (target) content. */
    fun targetContentTransform(block: TransformScope.(fullSize: IntSize) -> Unit) {
        targetTransform.update(block)
    }

    /** Configures shared-element interpolation progress. */
    fun sharedElementProgress(progress: () -> Float) {
        sharedElementProgressProvider = progress
    }

    internal fun sharedElementProgressValue(): Float =
        sharedElementProgressProvider?.invoke()?.coerceIn(0f, 1f) ?: 0f

    /** Evaluates the exiting-content transform for [fullSize]. */
    fun initialValues(fullSize: IntSize): TransformValues = initialTransform.evaluate(fullSize)

    /** Evaluates the entering-content transform for [fullSize]. */
    fun targetValues(fullSize: IntSize): TransformValues = targetTransform.evaluate(fullSize)
}

/** Builds a [MutableContentTransform] with the given configuration block. */
fun MutableContentTransform(block: MutableContentTransform.() -> Unit): MutableContentTransform =
    MutableContentTransform().apply(block)
