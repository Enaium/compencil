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

import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job

/** Reason an animation stopped. */
enum class AnimationEndReason {
    Finished,
    BoundReached,
}

/** Snapshot of an [Animatable]'s value, target, velocity and running state. */
data class AnimationState<T, V : AnimationVector>(
    val value: T,
    val targetValue: T,
    val velocity: T,
    val isRunning: Boolean,
)

/** Result returned by [Animatable.animateTo] and [Animatable.animateDecay]. */
data class AnimationResult<T, V : AnimationVector>(
    val endState: AnimationState<T, V>,
    val reason: AnimationEndReason = AnimationEndReason.Finished,
)

/**
 * An animatable value driven by a [TwoWayConverter].
 *
 * Starting a new animation or calling [snapTo] cancels the currently running
 * animation; [stop] cancels it while keeping the displayed value. Cancellation
 * propagates a `CancellationException` to the coroutine that started the
 * cancelled animation.
 */
class Animatable<T, V : AnimationVector>(
    initialValue: T,
    val converter: TwoWayConverter<T, V>,
    val label: String = "Animatable",
    visibilityThreshold: T? = null,
) : State<T> {

    val typeConverter: TwoWayConverter<T, V> get() = converter

    private val dimension: Int = converter.convertToVector(initialValue).size
    private val valueState = mutableStateOf(initialValue)
    private val targetState = mutableStateOf(initialValue)
    private val runningState = mutableStateOf(false)
    private val vectorVelocity: MutableAnimationVector = createMutableVector(dimension).also { it.reset() }
    private val zeroVector: MutableAnimationVector = createMutableVector(dimension).also { it.reset() }
    private val zeroVelocityValue: T = converter.convertFromVector(zeroVector.asVector())
    private val threshold: Float = visibilityThreshold
        ?.let { converter.convertToVector(it).maxAbs() }
        ?: DefaultVisibilityThreshold

    private var animationJob: Job? = null
    private var animationGeneration: Long = 0L

    override val value: T get() = valueState.value

    val targetValue: T get() = targetState.value

    val velocity: T get() = converter.convertFromVector(vectorVelocity.asVector())

    val isRunning: Boolean get() = runningState.value

    fun asState(): State<T> = valueState

    fun snapTo(targetValue: T) {
        cancelAnimation()
        vectorVelocity.reset()
        valueState.value = targetValue
        targetState.value = targetValue
        runningState.value = false
    }

    fun stop() {
        cancelAnimation()
        vectorVelocity.reset()
        runningState.value = false
    }

    private fun cancelAnimation() {
        animationGeneration++
        val previous = animationJob
        animationJob = null
        previous?.cancel()
    }

    suspend fun animateTo(
        targetValue: T,
        animationSpec: AnimationSpec = spring(),
        initialVelocity: T = velocity,
    ): AnimationResult<T, V> = coroutineScope {
        val job = coroutineContext.job
        val generation = ++animationGeneration
        val previous = animationJob
        if (previous != null && previous !== job) previous.cancel()
        animationJob = job
        val startVector = converter.convertToVector(valueState.value)
        val endVector = converter.convertToVector(targetValue)
        val initialVelocityVector = converter.convertToVector(initialVelocity)
        val animation = createVectorAnimation(
            animationSpec,
            startVector,
            endVector,
            initialVelocityVector,
            threshold,
            keyframeConverter = { value -> converter.convertToVector(value as T) },
        )
        targetState.value = targetValue
        val out = startVector.copyToMutable()
        val velocityOut = createMutableVector(dimension)
        try {
            if (vectorsEqual(startVector, endVector) && initialVelocityVector.isZero()) {
                valueState.value = targetValue
                vectorVelocity.reset()
                return@coroutineScope AnimationResult(
                    AnimationState(targetValue, targetValue, zeroVelocityValue, false),
                    AnimationEndReason.Finished,
                )
            }
            if (animation.durationNanos <= 0L) {
                if (animation.finalValueIsEnd) {
                    valueState.value = targetValue
                    vectorVelocity.reset()
                    return@coroutineScope AnimationResult(
                        AnimationState(targetValue, targetValue, zeroVelocityValue, false),
                        AnimationEndReason.Finished,
                    )
                }
                animation.finalValue(out)
                val finalValue = converter.convertFromVector(out.asVector())
                valueState.value = finalValue
                vectorVelocity.reset()
                return@coroutineScope AnimationResult(
                    AnimationState(finalValue, targetValue, zeroVelocityValue, false),
                    AnimationEndReason.Finished,
                )
            }
            runningState.value = true
            val startTime = withFrameNanos { it }
            var result: AnimationResult<T, V>? = null
            while (result == null) {
                val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
                if (animation.isFinished(elapsed)) {
                    val finalValue = if (animation.finalValueIsEnd) {
                        targetValue
                    } else {
                        animation.finalValue(out)
                        converter.convertFromVector(out.asVector())
                    }
                    valueState.value = finalValue
                    vectorVelocity.reset()
                    result = AnimationResult(
                        AnimationState(finalValue, targetValue, zeroVelocityValue, false),
                        AnimationEndReason.Finished,
                    )
                } else {
                    animation.valueAt(elapsed, out)
                    valueState.value = converter.convertFromVector(out.asVector())
                    animation.velocityAt(elapsed, velocityOut)
                    velocityOut.copyInto(vectorVelocity)
                    if (vectorVelocity.maxAbs().isNaN()) vectorVelocity.reset()
                }
            }
            return@coroutineScope result
        } finally {
            if (animationGeneration == generation) {
                if (animationJob === job) animationJob = null
                runningState.value = false
            }
        }
    }

    suspend fun animateDecay(
        initialVelocity: T = velocity,
        animationSpec: DecayAnimationSpec = exponentialDecay(),
    ): AnimationResult<T, V> = coroutineScope {
        val job = coroutineContext.job
        val generation = ++animationGeneration
        val previous = animationJob
        if (previous != null && previous !== job) previous.cancel()
        animationJob = job
        val startVector = converter.convertToVector(valueState.value)
        val initialVelocityVector = converter.convertToVector(initialVelocity)
        val animation = createDecayAnimation(animationSpec, startVector, initialVelocityVector)
        val out = startVector.copyToMutable()
        val velocityOut = createMutableVector(dimension)
        animation.finalValue(out)
        val endValue = converter.convertFromVector(out.asVector())
        targetState.value = endValue
        try {
            if (animation.durationNanos <= 0L) {
                valueState.value = endValue
                vectorVelocity.reset()
                return@coroutineScope AnimationResult(
                    AnimationState(endValue, endValue, zeroVelocityValue, false),
                    AnimationEndReason.Finished,
                )
            }
            runningState.value = true
            initialVelocityVector.copyInto(vectorVelocity)
            val startTime = withFrameNanos { it }
            var result: AnimationResult<T, V>? = null
            while (result == null) {
                val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
                if (animation.isFinished(elapsed)) {
                    valueState.value = endValue
                    vectorVelocity.reset()
                    result = AnimationResult(
                        AnimationState(endValue, endValue, zeroVelocityValue, false),
                        AnimationEndReason.Finished,
                    )
                } else {
                    animation.valueAt(elapsed, out)
                    valueState.value = converter.convertFromVector(out.asVector())
                    animation.velocityAt(elapsed, velocityOut)
                    velocityOut.copyInto(vectorVelocity)
                }
            }
            return@coroutineScope result
        } finally {
            if (animationGeneration == generation) {
                if (animationJob === job) animationJob = null
                runningState.value = false
            }
        }
    }

    private fun vectorsEqual(first: AnimationVector, second: AnimationVector): Boolean {
        if (first.size != second.size) return false
        for (index in 0 until first.size) {
            if (first[index] != second[index]) return false
        }
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private fun AnimationVector.asVector(): V = this as V
}
