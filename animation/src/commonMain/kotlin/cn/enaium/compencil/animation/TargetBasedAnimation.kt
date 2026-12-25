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

/**
 * A time-parameterized animation between an initial and a target value.
 *
 * [getValueFromNanos] and [getVelocityVectorFromNanos] sample the animation at
 * an arbitrary play time, which makes target-based animations usable for
 * scrubbing, seeking and custom frame loops in addition to [Animatable].
 */
interface Animation<T, V : AnimationVector> {

    val typeConverter: TwoWayConverter<T, V>

    val initialValue: T

    val targetValue: T

    val durationNanos: Long

    val isInfinite: Boolean get() = false

    fun getValueFromNanos(playTimeNanos: Long): T

    fun getVelocityVectorFromNanos(playTimeNanos: Long): V
}

/**
 * An [Animation] driven by a fixed [AnimationSpec] and a [TwoWayConverter].
 *
 * [initialVelocityVector] is the velocity at play time zero in vector space.
 * Passing no velocity starts the animation from rest. For a finite animation,
 * sampling at or beyond [durationNanos] returns the settled value (either
 * [targetValue] or the final keyframe value when keyframes override it).
 */
class TargetBasedAnimation<T, V : AnimationVector>(
    private val animationSpec: AnimationSpec,
    override val typeConverter: TwoWayConverter<T, V>,
    override val initialValue: T,
    override val targetValue: T,
    initialVelocityVector: V? = null,
) : Animation<T, V> {

    private val startVector: V = typeConverter.convertToVector(initialValue)
    private val endVector: V = typeConverter.convertToVector(targetValue)
    private val vectorAnimation: VectorAnimation = createVectorAnimation(
        animationSpec,
        startVector,
        endVector,
        initialVelocityVector,
        DefaultVisibilityThreshold,
        keyframeConverter = { value -> typeConverter.convertToVector(value as T) },
    )
    private val valueOut: MutableAnimationVector = startVector.copyToMutable()
    private val velocityOut: MutableAnimationVector = createMutableVector(startVector.size)

    override val durationNanos: Long get() = vectorAnimation.durationNanos

    override val isInfinite: Boolean get() = false

    override fun getValueFromNanos(playTimeNanos: Long): T {
        val elapsed = playTimeNanos.coerceAtLeast(0L)
        if (elapsed >= vectorAnimation.durationNanos) {
            if (vectorAnimation.finalValueIsEnd) return targetValue
            vectorAnimation.finalValue(valueOut)
        } else {
            vectorAnimation.valueAt(elapsed, valueOut)
        }
        return typeConverter.convertFromVector(valueOut.asValueVector())
    }

    override fun getVelocityVectorFromNanos(playTimeNanos: Long): V {
        vectorAnimation.velocityAt(playTimeNanos.coerceAtLeast(0L), velocityOut)
        return velocityOut.asValueVector()
    }

    /** Convenience alias for [getValueFromNanos]. */
    fun valueAt(playTimeNanos: Long): T = getValueFromNanos(playTimeNanos)

    /** Velocity at the settled end of the animation. */
    fun getEndVelocityVector(): V = getVelocityVectorFromNanos(durationNanos)

    @Suppress("UNCHECKED_CAST")
    private fun AnimationVector.asValueVector(): V = this as V
}
