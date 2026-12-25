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

import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlin.coroutines.coroutineContext

/**
 * State for a [Transition] whose progress can be seeked or animated externally.
 *
 * [fraction] is the progress from `currentState` (`0f`) to [targetState] (`1f`).
 * While a transition is in progress, [currentState] remains the start state;
 * once [fraction] reaches `1f`, [currentState] becomes [targetState].
 *
 * The state must be attached to a [Transition] via
 * `updateTransition(this)` for child animations to follow it. Calls made before
 * the next composition still update [fraction]/[currentState], and the attached
 * transition samples the new target after composition retargets its children.
 */
class SeekableTransitionState<S>(initialState: S) {

    internal var startState: S = initialState
        private set

    private var currentStateHolder by mutableStateOf(initialState)
    private var targetStateHolder by mutableStateOf(initialState)
    private var fractionHolder by mutableStateOf(1f)
    private var runningHolder by mutableStateOf(false)

    internal var transition: Transition<S>? = null
        private set

    private var animationJob: Job? = null
    private var animationGeneration: Long = 0L

    /** The state rendered at the current [fraction]. */
    val currentState: S get() = currentStateHolder

    /** The target state that [fraction] approaches. */
    var targetState: S
        get() = targetStateHolder
        set(value) = changeTarget(value)

    /** Progress from `startState` to [targetState] in `0..1`. */
    var fraction: Float
        get() = fractionHolder
        set(value) {
            require(value in 0f..1f) { "Expecting fraction between 0 and 1. Got $value" }
            cancelAnimation()
            applyFraction(value, notifyTransition = true)
        }

    /** Whether an [animateTo] timeline is currently running. */
    val isRunning: Boolean get() = runningHolder

    internal fun attach(transition: Transition<S>) {
        this.transition?.let { previous ->
            if (previous !== transition) {
                throw IllegalStateException(
                    "SeekableTransitionState can only be attached to one Transition at a time",
                )
            }
            return
        }
        this.transition = transition
    }

    internal fun detach(transition: Transition<S>) {
        if (this.transition === transition) {
            this.transition = null
        }
    }

    private fun cancelAnimation() {
        animationGeneration++
        animationJob?.cancel()
        animationJob = null
        runningHolder = false
    }

    private fun changeTarget(value: S) {
        if (value == targetStateHolder) return
        val wasSettled = fractionHolder >= 1f && startState == targetStateHolder
        if (wasSettled) {
            startState = targetStateHolder
            targetStateHolder = value
            fractionHolder = 0f
            currentStateHolder = startState
        } else if (value == startState) {
            // Reverse direction while preserving the displayed progress.
            val previousTarget = targetStateHolder
            startState = previousTarget
            targetStateHolder = value
            fractionHolder = 1f - fractionHolder
            currentStateHolder = startState
        } else {
            startState = targetStateHolder
            targetStateHolder = value
            fractionHolder = 0f
            currentStateHolder = startState
        }
        runningHolder = startState != targetStateHolder
    }

    private fun applyFraction(value: Float, notifyTransition: Boolean) {
        fractionHolder = value.coerceIn(0f, 1f)
        currentStateHolder = if (fractionHolder >= 1f) targetStateHolder else startState
        if (fractionHolder >= 1f) {
            runningHolder = false
        }
        if (notifyTransition) {
            transition?.seekChildren(fractionHolder)
        }
    }

    /** Internal hook used when the attached transition and this state must stay in sync. */
    internal fun applyFractionFromTransition(value: Float) {
        applyFraction(value, notifyTransition = false)
    }

    /**
     * Seeks this transition to [fraction], optionally changing the target state.
     * [fraction] must be in `0..1`. When [targetState] differs from the current
     * target, a new transition starts from the previous target state.
     */
    fun seekTo(fraction: Float, targetState: S = this.targetState) {
        require(fraction in 0f..1f) { "Expecting fraction between 0 and 1. Got $fraction" }
        cancelAnimation()
        changeTarget(targetState)
        applyFraction(fraction, notifyTransition = true)
        if (fraction >= 1f) {
            currentStateHolder = targetStateHolder
        }
    }

    /** Immediately settles at [targetState]. */
    fun snapTo(targetState: S) {
        if (currentStateHolder == targetState && targetStateHolder == targetState) return
        cancelAnimation()
        startState = targetState
        targetStateHolder = targetState
        fractionHolder = 1f
        currentStateHolder = targetState
        runningHolder = false
        transition?.seekChildren(1f)
    }

    /**
     * Animates to [targetState] on the composition frame clock.
     *
     * When [animationSpec] is `null`, the remaining part of the attached
     * transition's duration is traversed linearly. Otherwise the spec is applied
     * to the fraction timeline.
     */
    suspend fun animateTo(
        targetState: S = this.targetState,
        animationSpec: AnimationSpec? = null,
    ) {
        val job = coroutineContext.job
        val generation = ++animationGeneration
        val previous = animationJob
        if (previous != null && previous !== job) previous.cancel()
        animationJob = job
        try {
            changeTarget(targetState)
            if (startState == targetStateHolder) {
                applyFraction(1f, notifyTransition = true)
                return
            }
            val startFraction = fractionHolder.coerceIn(0f, 1f)
            if (startFraction >= 1f) return
            val transition = transition
            val totalNanos = transition?.totalDurationNanos() ?: 0L
            val spec = animationSpec
            val animation: VectorAnimation
            if (spec != null) {
                animation = createVectorAnimation(
                    spec,
                    AnimationVector1D(startFraction),
                    AnimationVector1D(1f),
                    null,
                    DefaultVisibilityThreshold,
                    keyframeConverter = { value -> AnimationVector1D(value as Float) },
                )
            } else {
                val durationNanos = if (totalNanos > 0L) {
                    (totalNanos * (1f - startFraction)).toLong()
                } else {
                    AnimationConstants.DefaultDurationMillis.toLong() * 1_000_000L
                }
                animation = createVectorAnimation(
                    TweenSpec(
                        durationMillis = (durationNanos / 1_000_000L).toInt().coerceAtLeast(0),
                        easing = LinearEasing,
                    ),
                    AnimationVector1D(startFraction),
                    AnimationVector1D(1f),
                    null,
                    DefaultVisibilityThreshold,
                )
            }
            runningHolder = true
            if (animation.durationNanos <= 0L) {
                applyFraction(1f, notifyTransition = true)
                currentStateHolder = targetStateHolder
                runningHolder = false
                return
            }
            val out = AnimationVector1D()
            val startTime = withFrameNanos { it }
            while (true) {
                val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
                if (animation.isFinished(elapsed)) break
                animation.valueAt(elapsed, out)
                applyFraction(out.value, notifyTransition = true)
                runningHolder = true
            }
            applyFraction(1f, notifyTransition = true)
            currentStateHolder = targetStateHolder
            runningHolder = false
        } finally {
            if (animationGeneration == generation) {
                if (animationJob === job) animationJob = null
                runningHolder = false
            }
        }
    }
}
