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

import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.DecayAnimationSpec
import cn.enaium.compencil.animation.exponentialDecay
import cn.enaium.compencil.animation.spring
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Orientation
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.awaitEachGesture
import cn.enaium.compencil.ui.awaitFirstDown
import cn.enaium.compencil.ui.pointerInput
import kotlin.math.abs
import kotlin.math.exp

/** Collects anchor values and their pixel positions. */
class DraggableAnchorsConfig<T> {

    internal val values = LinkedHashMap<T, Float>()

    /** Adds an anchor at [position] pixels. Later calls for the same anchor replace it. */
    fun at(anchor: T, position: Float) {
        require(position.isFinite()) { "Anchor position must be finite" }
        values[anchor] = position
    }
}

/** An immutable set of anchor values and pixel positions. */
class DraggableAnchors<T> internal constructor(
    private val values: Map<T, Float>,
) {
    internal val entries: List<Pair<T, Float>> get() = values.entries.map { it.key to it.value }

    val size: Int get() = values.size

    operator fun contains(anchor: T): Boolean = values.containsKey(anchor)

    fun hasAnchorFor(anchor: T): Boolean = values.containsKey(anchor)

    fun positionOf(anchor: T): Float =
        values[anchor] ?: error("Anchor $anchor does not exist in $this")

    val minPosition: Float get() = values.values.minOrNull() ?: Float.NaN

    val maxPosition: Float get() = values.values.maxOrNull() ?: Float.NaN

    /**
     * Finds the closest anchor to [position]. When [minFlingVelocity] is finite
     * and a fling is above it, the anchor in the fling direction wins.
     */
    fun closestAnchor(position: Float, minFlingVelocity: Float = Float.NaN): T? {
        if (values.isEmpty()) return null
        val sorted = values.entries.sortedBy { it.value }
        if (minFlingVelocity.isFinite() && abs(minFlingVelocity) > 0f) {
            val candidate = if (minFlingVelocity > 0f) {
                sorted.firstOrNull { it.value > position } ?: sorted.last()
            } else {
                sorted.lastOrNull { it.value < position } ?: sorted.first()
            }
            return candidate.key
        }
        return sorted.minByOrNull { abs(it.value - position) }?.key
    }

    /**
     * Resolves a settled anchor using a positional threshold and fling
     * velocity. The threshold is evaluated against the distance between the
     * two anchors surrounding [position].
     */
    fun closestAnchor(
        position: Float,
        velocity: Float,
        positionalThreshold: (totalDistance: Float) -> Float,
        minFlingVelocity: Float,
    ): T? {
        if (values.isEmpty()) return null
        val sorted = values.entries.sortedBy { it.value }
        if (sorted.size == 1) return sorted.first().key
        val index = sorted.indexOfLast { it.value <= position }.coerceAtLeast(0)
        val lower = sorted[index]
        val upper = sorted.getOrNull(index + 1) ?: return lower.key
        if (position <= lower.value) return lower.key
        if (position >= upper.value) return upper.key
        if (abs(velocity) >= minFlingVelocity) {
            return if (velocity > 0f) upper.key else lower.key
        }
        val distance = upper.value - lower.value
        val threshold = positionalThreshold(distance).coerceIn(0f, distance)
        return if (position - lower.value >= threshold) upper.key else lower.key
    }

    override fun toString(): String = "DraggableAnchors($values)"
}

/** Builds an immutable [DraggableAnchors] set. */
fun <T> DraggableAnchors(config: DraggableAnchorsConfig<T>.() -> Unit): DraggableAnchors<T> =
    DraggableAnchors(DraggableAnchorsConfig<T>().apply(config).values.toMap())

/** Iterates every anchor and its pixel position. */
fun <T> DraggableAnchors<T>.forEach(block: (anchor: T, position: Float) -> Unit) {
    for ((anchor, position) in entries) block(anchor, position)
}

/**
 * State for a component that snaps between anchors.
 *
 * The state owns the current pixel [offset], the [currentValue] closest to
 * that offset, the [targetValue] being animated toward, and the settled value
 * after an animation completes. Anchors can be updated during layout without
 * restarting the component.
 */
class AnchoredDraggableState<T>(
    initialValue: T,
    val positionalThreshold: (totalDistance: Float) -> Float = { it * 0.5f },
    val velocityThreshold: () -> Float = { 125f },
    val snapAnimationSpec: AnimationSpec = spring(),
    val decayAnimationSpec: DecayAnimationSpec = exponentialDecay(),
    val confirmValueChange: (newValue: T) -> Boolean = { true },
) : State<T> {

    constructor(initialValue: T, anchors: DraggableAnchors<T>) : this(initialValue) {
        updateAnchors(anchors, initialValue)
    }

    constructor(
        initialValue: T,
        anchors: DraggableAnchors<T>,
        confirmValueChange: (newValue: T) -> Boolean,
    ) : this(initialValue, confirmValueChange = confirmValueChange) {
        updateAnchors(anchors, initialValue)
    }

    private val currentValueState = mutableStateOf(initialValue)
    private val targetValueState = mutableStateOf(initialValue)
    private val settledValueState = mutableStateOf(initialValue)
    private val offsetState = mutableStateOf(Float.NaN)
    private var animating by mutableStateOf(false)
    private var velocityValue: Float = 0f
    private var animationGeneration: Long = 0L

    private var anchorsValue: DraggableAnchors<T> = DraggableAnchors {}

    override val value: T get() = currentValueState.value

    val currentValue: T get() = currentValueState.value

    val targetValue: T get() = targetValueState.value

    val settledValue: T get() = settledValueState.value

    /** The current offset in pixels, or NaN before anchors are known. */
    val offset: Float get() = offsetState.value

    val isAnimationRunning: Boolean get() = animating

    val velocity: Float get() = velocityValue

    val anchors: DraggableAnchors<T> get() = anchorsValue

    /** Normalized progress across the anchor range, clamped to 0..1. */
    val progress: Float
        get() {
            val current = offset
            val min = anchorsValue.minPosition
            val max = anchorsValue.maxPosition
            if (!current.isFinite() || !min.isFinite() || !max.isFinite() || max <= min) return 0f
            return ((current - min) / (max - min)).coerceIn(0f, 1f)
        }

    /** Returns [offset], failing when anchors have not been installed yet. */
    fun requireOffset(): Float {
        val current = offset
        check(current.isFinite()) { "The offset was read before anchors were updated" }
        return current
    }

    /** Replaces the available anchors and snaps to [newTarget] when needed. */
    fun updateAnchors(
        newAnchors: DraggableAnchors<T>,
        newTarget: T = when {
            newAnchors.hasAnchorFor(currentValue) -> currentValue
            else -> newAnchors.closestAnchor(offset.takeIf { it.isFinite() } ?: 0f) ?: currentValue
        },
    ) {
        anchorsValue = newAnchors
        if (newAnchors.size == 0) {
            animationGeneration++
            animating = false
            offsetState.value = Float.NaN
            return
        }
        if (newAnchors.hasAnchorFor(newTarget)) {
            targetValueState.value = newTarget
            currentValueState.value = newTarget
            settledValueState.value = newTarget
            offsetState.value = newAnchors.positionOf(newTarget)
        } else {
            val closest = newAnchors.closestAnchor(offset.takeIf { it.isFinite() } ?: 0f)
            if (closest != null) {
                currentValueState.value = closest
                targetValueState.value = closest
                settledValueState.value = closest
                offsetState.value = newAnchors.positionOf(closest)
            }
        }
    }

    /** Updates the offset during a drag and returns the consumed delta. */
    fun dispatchRawDelta(delta: Float): Float {
        if (!delta.isFinite()) return 0f
        val anchors = anchorsValue
        if (anchors.size == 0) return 0f
        if (animating) {
            animationGeneration++
            animating = false
            velocityValue = 0f
        }
        val current = offset
        val base = if (current.isFinite()) current else anchors.positionOf(currentValue)
        val min = anchors.minPosition
        val max = anchors.maxPosition
        val next = (base + delta).coerceIn(min, max)
        offsetState.value = next
        anchors.closestAnchor(next)?.let { closest ->
            if (closest != currentValue && confirmValueChange(closest)) {
                currentValueState.value = closest
                targetValueState.value = closest
            }
        }
        return next - base
    }

    /** Moves directly to [offset] without animating. */
    fun dragTo(offset: Float) {
        if (!offset.isFinite()) return
        val anchors = anchorsValue
        if (anchors.size == 0) return
        if (animating) {
            animationGeneration++
            animating = false
            velocityValue = 0f
        }
        val clamped = offset.coerceIn(anchors.minPosition, anchors.maxPosition)
        offsetState.value = clamped
        anchors.closestAnchor(clamped)?.let { closest ->
            if (confirmValueChange(closest)) {
                currentValueState.value = closest
                targetValueState.value = closest
            }
        }
    }

    /** Snaps immediately to [targetValue] when it is an available anchor. */
    fun snapTo(targetValue: T) {
        if (!anchorsValue.hasAnchorFor(targetValue) || !confirmValueChange(targetValue)) return
        animationGeneration++
        animating = false
        velocityValue = 0f
        currentValueState.value = targetValue
        targetValueState.value = targetValue
        settledValueState.value = targetValue
        offsetState.value = anchorsValue.positionOf(targetValue)
    }

    /** Animates to [targetValue] using [animationSpec] or [snapAnimationSpec]. */
    suspend fun animateTo(
        targetValue: T,
        velocity: Float = velocityValue,
        animationSpec: AnimationSpec? = null,
    ) {
        if (!anchorsValue.hasAnchorFor(targetValue) || !confirmValueChange(targetValue)) return
        val spec = animationSpec ?: snapAnimationSpec
        val end = anchorsValue.positionOf(targetValue)
        val start = offset.takeIf { it.isFinite() } ?: anchorsValue.positionOf(currentValue)
        targetValueState.value = targetValue
        velocityValue = velocity
        val generation = ++animationGeneration
        if (start == end || spec.durationMillis <= 0) {
            offsetState.value = end
            currentValueState.value = targetValue
            settledValueState.value = targetValue
            animating = false
            velocityValue = 0f
            return
        }
        animating = true
        try {
            val durationNanos = spec.durationMillis.toLong() * 1_000_000L
            val startTime = withFrameNanos { it }
            while (animationGeneration == generation) {
                val now = withFrameNanos { it }
                if (animationGeneration != generation) break
                val fraction = ((now - startTime).toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
                offsetState.value = start + (end - start) * spec.ease(fraction)
                if (fraction >= 1f) break
            }
            if (animationGeneration == generation) {
                offsetState.value = end
                currentValueState.value = targetValue
                settledValueState.value = targetValue
            }
        } finally {
            if (animationGeneration == generation) {
                animating = false
                velocityValue = 0f
            }
        }
    }

    /** Animates to [targetValue] with decay [velocity]. */
    suspend fun animateToWithDecay(targetValue: T, velocity: Float): Float {
        if (!anchorsValue.hasAnchorFor(targetValue) || !confirmValueChange(targetValue)) return 0f
        val end = anchorsValue.positionOf(targetValue)
        val start = offset.takeIf { it.isFinite() } ?: anchorsValue.positionOf(currentValue)
        if (start == end || !velocity.isFinite() || velocity == 0f) {
            animationGeneration++
            offsetState.value = end
            currentValueState.value = targetValue
            targetValueState.value = targetValue
            settledValueState.value = targetValue
            animating = false
            velocityValue = 0f
            return 0f
        }
        val generation = ++animationGeneration
        val friction = decayAnimationSpec.frictionMultiplier.coerceAtLeast(0.01f)
        val threshold = decayAnimationSpec.absVelocityThreshold
        targetValueState.value = targetValue
        velocityValue = velocity
        animating = true
        var position = start
        var speed = velocity
        var reached = false
        try {
            var last = withFrameNanos { it }
            while (animationGeneration == generation && abs(speed) > threshold) {
                val now = withFrameNanos { it }
                if (animationGeneration != generation) break
                val seconds = (now - last) / 1_000_000_000.0
                last = now
                if (seconds <= 0.0) continue
                val decay = exp(-5.0 * friction * seconds).toFloat()
                val delta = speed * (1f - decay) / (5f * friction)
                val next = position + delta
                val clamped = if (end >= start) {
                    next.coerceIn(position, end)
                } else {
                    next.coerceIn(end, position)
                }
                position = clamped
                offsetState.value = position
                speed *= decay
                if (position == end) {
                    reached = true
                    break
                }
            }
            if (animationGeneration == generation && reached) {
                currentValueState.value = targetValue
                settledValueState.value = targetValue
            }
        } finally {
            if (animationGeneration == generation) {
                animating = false
                velocityValue = 0f
            }
        }
        return if (reached) 0f else speed
    }

    /** Chooses the nearest anchor and settles there using [velocity]. */
    suspend fun settle(velocity: Float = velocityValue) {
        val target = anchorsValue.closestAnchor(
            position = offset.takeIf { it.isFinite() } ?: anchorsValue.positionOf(currentValue),
            velocity = velocity,
            positionalThreshold = positionalThreshold,
            minFlingVelocity = velocityThreshold(),
        ) ?: return
        animateTo(target, velocity)
    }

    companion object {
        /** Saves the current value and restores a state with default anchors. */
        fun <T : Any> Saver(): Saver<AnchoredDraggableState<T>, T> = Saver(
            save = { it.currentValue },
            restore = { AnchoredDraggableState(it) },
        )

        /** Saves the current value and restores it using the supplied configuration. */
        fun <T : Any> Saver(
            snapAnimationSpec: AnimationSpec,
            decayAnimationSpec: DecayAnimationSpec,
            positionalThreshold: (Float) -> Float,
            velocityThreshold: () -> Float,
            confirmValueChange: (T) -> Boolean = { true },
        ): Saver<AnchoredDraggableState<T>, T> = Saver(
            save = { it.currentValue },
            restore = {
                AnchoredDraggableState(
                    initialValue = it,
                    positionalThreshold = positionalThreshold,
                    velocityThreshold = velocityThreshold,
                    snapAnimationSpec = snapAnimationSpec,
                    decayAnimationSpec = decayAnimationSpec,
                    confirmValueChange = confirmValueChange,
                )
            },
        )
    }
}

/** Defaults used by anchored draggable state and fling settlement. */
object AnchoredDraggableDefaults {
    val SnapAnimationSpec: AnimationSpec = spring()
    val DecayAnimationSpec: DecayAnimationSpec = exponentialDecay()
    val PositionalThreshold: (Float) -> Float = { it * 0.5f }
    val VelocityThreshold: () -> Float = { 125f }
}

/**
 * Makes this element draggable between the anchors held by [state].
 *
 * Dragging updates [AnchoredDraggableState.offset] and releases settle toward
 * the nearest anchor using the state's threshold and animation spec.
 */
fun <T> Modifier.anchoredDraggable(
    state: AnchoredDraggableState<T>,
    orientation: Orientation,
    enabled: Boolean = true,
    reverseDirection: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    startDragImmediately: () -> Boolean = { false },
): Modifier {
    if (!enabled) return this
    return pointerInput(state, orientation, enabled, reverseDirection) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            var dragging = startDragImmediately()
            var lastTime = down.uptimeMillis
            var velocity = 0f
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.localPosition - change.previousPosition
                val axisDelta = if (orientation == Orientation.Horizontal) delta.x else delta.y
                if (!dragging) {
                    val travel = if (orientation == Orientation.Horizontal) {
                        abs(change.localPosition.x - down.localPosition.x)
                    } else {
                        abs(change.localPosition.y - down.localPosition.y)
                    }
                    if (travel >= slop) dragging = true
                }
                if (dragging) {
                    val signed = if (reverseDirection) -axisDelta else axisDelta
                    state.dispatchRawDelta(signed)
                    val elapsed = change.uptimeMillis - lastTime
                    if (elapsed > 0L) {
                        velocity = 0.7f * velocity + 0.3f * (signed * 1000f / elapsed)
                    }
                    lastTime = change.uptimeMillis
                    change.consume()
                }
                if (!change.pressed || change.type == PointerEventType.Release) break
            }
            if (dragging) {
                state.settle(if (reverseDirection) -velocity else velocity)
            }
        }
    }
}
