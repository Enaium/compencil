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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** A stage at which pointer input handlers receive an event. */
enum class PointerEventPass {
    Initial,
    Main,
    Final,
}

/** Platform-independent timing and touch configuration used by gesture detectors. */
interface ViewConfiguration {

    /** Distance in pixels a pointer may travel before a press becomes a drag. */
    val touchSlop: Float get() = 8f

    /** Time in milliseconds a pointer must stay down before a long press is recognized. */
    val longPressTimeoutMillis: Long get() = 500L

    /** Maximum interval in milliseconds between two taps that form a double tap. */
    val doubleTapTimeoutMillis: Long get() = 300L

    companion object {
        val Default: ViewConfiguration = object : ViewConfiguration {}
    }
}

private class DensityViewConfiguration(
    private val base: ViewConfiguration,
    private val densityScale: Float,
) : ViewConfiguration {
    override val touchSlop: Float get() = base.touchSlop * densityScale
    override val longPressTimeoutMillis: Long get() = base.longPressTimeoutMillis
    override val doubleTapTimeoutMillis: Long get() = base.doubleTapTimeoutMillis
}

internal fun ViewConfiguration.forDensity(density: Float): ViewConfiguration =
    if (this === ViewConfiguration.Default && density != 1f) DensityViewConfiguration(this, density) else this

/** A multi-pointer event delivered to coroutine-based pointer input handlers. */
data class PointerInputEvent(
    val changes: List<PointerInputChange>,
    val type: PointerEventType,
    val button: PointerButton = PointerButton.Primary,
    val uptimeMillis: Long = 0L,
    val pass: PointerEventPass = PointerEventPass.Main,
) {

    /**
     * Marks a synthetic event that terminates an active gesture for a pointer
     * whose events are no longer routed to this node.
     */
    internal var isCancelled: Boolean = false
}

/** The receiver of a coroutine-based [Modifier.pointerInput] block. */
interface PointerInputScope : Density {

    /** The current size of the node receiving pointer input, in pixels. */
    val size: IntSize

    val viewConfiguration: ViewConfiguration

    /** Additional touch padding outside this node used by gesture detectors. */
    val extendedTouchPadding: Float get() = viewConfiguration.touchSlop

    /** Runs [block] with access to pointer events for this node. */
    suspend fun <R> awaitPointerEventScope(block: suspend AwaitPointerEventScope.() -> R): R
}

/** The receiver of [PointerInputScope.awaitPointerEventScope]. */
interface AwaitPointerEventScope : Density {

    val size: IntSize

    val viewConfiguration: ViewConfiguration

    /** Additional touch padding outside this node used by gesture detectors. */
    val extendedTouchPadding: Float get() = viewConfiguration.touchSlop

    /** The most recently received event, if any. */
    val currentEvent: PointerInputEvent?

    /** Suspends until the next pointer event reaches this node. */
    suspend fun awaitPointerEvent(pass: PointerEventPass = PointerEventPass.Main): PointerInputEvent
}

/**
 * A coroutine-based pointer input modifier element.
 *
 * The coroutine is started when the node is placed and restarted whenever
 * [keys] change or the node leaves the tree.
 */
open class SuspendPointerInputElement(
    val keys: Array<out Any?>,
    val block: suspend PointerInputScope.() -> Unit,
    val viewConfiguration: ViewConfiguration = ViewConfiguration.Default,
) : ModifierElement {

    override val isInteractive: Boolean get() = true

    internal fun sameKeys(other: SuspendPointerInputElement): Boolean = keys.contentEquals(other.keys)

    /** Transfers externally observable callback state when an element with equal keys replaces this one. */
    internal open fun transferStateTo(next: SuspendPointerInputElement) = Unit
}

internal class DraggableCallbacks(
    var onDragStarted: (Offset) -> Unit,
    var onDragStopped: (Float) -> Unit,
    var onDragCancel: () -> Unit,
)

internal class DraggablePointerInputElement(
    keys: Array<out Any?>,
    val callbacks: DraggableCallbacks,
    block: suspend PointerInputScope.() -> Unit,
    viewConfiguration: ViewConfiguration,
) : SuspendPointerInputElement(keys, block, viewConfiguration) {

    override fun transferStateTo(next: SuspendPointerInputElement) {
        if (next !is DraggablePointerInputElement) return
        callbacks.onDragStarted = next.callbacks.onDragStarted
        callbacks.onDragStopped = next.callbacks.onDragStopped
        callbacks.onDragCancel = next.callbacks.onDragCancel
    }
}

internal class PointerInputRuntime(
    val node: UiNode,
    var element: SuspendPointerInputElement,
) {

    private val channels: Map<PointerEventPass, Channel<PointerInputEvent>> =
        PointerEventPass.values().associateWith { Channel<PointerInputEvent>(Channel.UNLIMITED) }

    /** The pass currently awaited by the handler coroutine, or null while it is processing. */
    internal var awaitingPass: PointerEventPass? = null

    var job: Job? = null

    var size: IntSize = IntSize.Zero

    var viewConfiguration: ViewConfiguration = element.viewConfiguration

    fun start(scope: CoroutineScope) {
        val initial = element
        job = scope.launch {
            try {
                initial.block(PointerInputScopeImpl(this@PointerInputRuntime))
            } finally {
                channels.values.forEach { it.close() }
            }
        }
    }

    /**
     * Delivers [event] only to the pass the handler is currently waiting for.
     * Handlers that only consume Main events never accumulate Initial/Final
     * backlog entries.
     */
    fun sendPass(event: PointerInputEvent, pass: PointerEventPass) {
        if (awaitingPass == pass) channels.getValue(pass).trySend(event)
    }

    fun send(event: PointerInputEvent) {
        sendPass(event, event.pass)
    }

    internal suspend fun receive(pass: PointerEventPass): PointerInputEvent {
        awaitingPass = pass
        return try {
            channels.getValue(pass).receive()
        } finally {
            if (awaitingPass == pass) awaitingPass = null
        }
    }

    fun sendCancel(pointerId: Int) {
        val change = PointerInputChange(
            position = Offset.Zero,
            previousPosition = Offset.Zero,
            pressed = false,
            type = PointerEventType.Release,
            previousPressed = true,
            id = pointerId,
            uptimeMillis = 0L,
            pressure = 0f,
        )
        val pass = awaitingPass ?: PointerEventPass.Main
        val event = PointerInputEvent(
            changes = listOf(change),
            type = PointerEventType.Release,
            pass = pass,
        )
        event.isCancelled = true
        channels.getValue(pass).trySend(event)
    }

    fun updateSize(next: IntSize) {
        if (next != IntSize.Zero) size = next
    }

    fun cancel() {
        job?.cancel()
        job = null
        channels.values.forEach { it.close() }
    }
}

private class PointerInputScopeImpl(
    private val runtime: PointerInputRuntime,
) : PointerInputScope {

    override val density: Float get() = runtime.node.density.density

    override val fontScale: Float get() = runtime.node.density.fontScale

    override val size: IntSize get() = runtime.size.takeIf { it != IntSize.Zero } ?: runtime.node.size

    override val viewConfiguration: ViewConfiguration
        get() = runtime.viewConfiguration.forDensity(density)

    override suspend fun <R> awaitPointerEventScope(block: suspend AwaitPointerEventScope.() -> R): R =
        AwaitPointerEventScopeImpl(runtime, size).block()
}

private class AwaitPointerEventScopeImpl(
    private val runtime: PointerInputRuntime,
    private val initialSize: IntSize,
) : AwaitPointerEventScope {

    override val density: Float get() = runtime.node.density.density

    override val fontScale: Float get() = runtime.node.density.fontScale

    override val size: IntSize get() = runtime.size.takeIf { it != IntSize.Zero } ?: initialSize

    override val viewConfiguration: ViewConfiguration
        get() = runtime.viewConfiguration.forDensity(density)

    override var currentEvent: PointerInputEvent? = null
        private set

    override suspend fun awaitPointerEvent(pass: PointerEventPass): PointerInputEvent {
        val event = runtime.receive(pass)
        currentEvent = event
        return event
    }
}

/**
 * Installs a coroutine-based pointer input handler.
 *
 * The block restarts when any key changes. The handler receives pointer events
 * through [PointerInputScope.awaitPointerEventScope].
 */
fun Modifier.pointerInput(
    key1: Any?,
    vararg keys: Any?,
    block: suspend PointerInputScope.() -> Unit,
): Modifier {
    val allKeys = arrayOfNulls<Any?>(keys.size + 1)
    allKeys[0] = key1
    for (index in keys.indices) allKeys[index + 1] = keys[index]
    return then(SuspendPointerInputElement(allKeys, block, LocalViewConfiguration.current))
}

/** A clickable element that also recognizes long and double clicks. */
class CombinedClickableElement(
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)?,
    val onDoubleClick: (() -> Unit)?,
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
    val indication: Indication?,
    val onClickLabel: String?,
    val role: SemanticsRole?,
    val onLongClickLabel: String?,
) : ModifierElement {

    override val isInteractive: Boolean get() = true
}

/** A selectable element exposing its selection state and click action. */
class SelectableElement(
    val selected: Boolean,
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
    val indication: Indication?,
    val role: SemanticsRole?,
    val onClick: () -> Unit,
) : ModifierElement {

    override val isInteractive: Boolean get() = true
}

/** A toggleable element exposing its toggle state and value-change action. */
class ToggleableElement(
    val value: Boolean,
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
    val indication: Indication?,
    val role: SemanticsRole?,
    val onValueChange: (Boolean) -> Unit,
) : ModifierElement {

    override val isInteractive: Boolean get() = true
}

/** Queues changes from a drag gesture. */
fun interface DraggableState {
    fun dragBy(pixelDelta: Float)
}

/** Creates a draggable state backed by [onDelta]. */
@Composable
fun rememberDraggableState(onDelta: (Float) -> Unit): DraggableState {
    val current = rememberUpdatedState(onDelta)
    return remember { DraggableState { delta -> current.value(delta) } }
}

/** State for [Modifier.transformable] that reports zoom, pan, and rotation changes. */
fun interface TransformableState {

    /** Applies a simultaneous zoom, pan, and rotation increment. */
    fun transformBy(zoomChange: Float, panChange: Offset, rotationChange: Float)
}

/**
 * Remembers a [TransformableState] whose callback always sees the latest
 * [onTransformation] function without restarting the gesture detector.
 */
@Composable
fun rememberTransformableState(
    onTransformation: (zoomChange: Float, panChange: Offset, rotationChange: Float) -> Unit,
): TransformableState {
    val current = rememberUpdatedState(onTransformation)
    return remember {
        TransformableState { zoomChange, panChange, rotationChange ->
            current.value(zoomChange, panChange, rotationChange)
        }
    }
}

/** Enables pan, zoom, and rotation gestures on this element. */
fun Modifier.transformable(
    state: TransformableState,
    lockRotationOnZoomPan: Boolean = false,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    return then(
        SuspendPointerInputElement(
            keys = arrayOf(state, lockRotationOnZoomPan, enabled),
            viewConfiguration = LocalViewConfiguration.current,
            block = {
                detectTransformGestures(panZoomLock = lockRotationOnZoomPan) { _, pan, zoom, rotation ->
                    state.transformBy(zoom, pan, rotation)
                }
            },
        ),
    )
}

/** A minimal pointer icon description used by [Modifier.pointerHoverIcon]. */
class PointerIcon private constructor(val name: String) {

    override fun toString(): String = "PointerIcon($name)"

    companion object {
        val Default: PointerIcon = PointerIcon("Default")
        val Hand: PointerIcon = PointerIcon("Hand")
        val Text: PointerIcon = PointerIcon("Text")
        val Crosshair: PointerIcon = PointerIcon("Crosshair")
    }
}

/** Requests a pointer icon while the mouse hovers this node. */
class PointerHoverIconElement(
    val icon: PointerIcon,
    val overrideDescendants: Boolean,
) : ModifierElement {

    override val isInteractive: Boolean get() = true
}

fun Modifier.combinedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: SemanticsRole? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
    indication: Indication? = null,
    onClick: () -> Unit,
): Modifier = then(
    CombinedClickableElement(
        onClick = onClick,
        onLongClick = onLongClick,
        onDoubleClick = onDoubleClick,
        enabled = enabled,
        interactionSource = interactionSource,
        indication = indication,
        onClickLabel = onClickLabel,
        role = role,
        onLongClickLabel = onLongClickLabel,
    ),
)

fun Modifier.selectable(
    selected: Boolean,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
    indication: Indication? = null,
    enabled: Boolean = true,
    role: SemanticsRole? = null,
    onClick: () -> Unit,
): Modifier = then(
    SelectableElement(
        selected = selected,
        enabled = enabled,
        interactionSource = interactionSource,
        indication = indication,
        role = role,
        onClick = onClick,
    ),
)

fun Modifier.toggleable(
    value: Boolean,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
    indication: Indication? = null,
    enabled: Boolean = true,
    role: SemanticsRole? = null,
    onValueChange: (Boolean) -> Unit,
): Modifier = then(
    ToggleableElement(
        value = value,
        enabled = enabled,
        interactionSource = interactionSource,
        indication = indication,
        role = role,
        onValueChange = onValueChange,
    ),
)

/**
 * Makes this element draggable in [orientation] (or both axes when null).
 * The gesture is recognized after the pointer moves past the touch slop.
 */
fun Modifier.draggable(
    state: DraggableState,
    orientation: Orientation? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onDragStarted: (Offset) -> Unit = {},
    onDragStopped: (velocity: Float) -> Unit = {},
    reverseDirection: Boolean = false,
    onDragCancel: () -> Unit = {},
): Modifier {
    if (!enabled) return this
    val callbacks = DraggableCallbacks(onDragStarted, onDragStopped, onDragCancel)
    return then(
        DraggablePointerInputElement(
            keys = arrayOf(state, orientation, enabled, reverseDirection),
            callbacks = callbacks,
            viewConfiguration = LocalViewConfiguration.current,
            block = {
                detectDragGestures(
                    orientationLock = orientation,
                    onDragStart = { callbacks.onDragStarted(it) },
                    onDragEnd = { callbacks.onDragStopped(0f) },
                    onDragCancel = { callbacks.onDragCancel() },
                ) { change, dragAmount ->
                    val delta = when (orientation) {
                        Orientation.Horizontal -> dragAmount.x
                        Orientation.Vertical -> dragAmount.y
                        null -> if (kotlin.math.abs(dragAmount.x) >= kotlin.math.abs(dragAmount.y)) dragAmount.x else dragAmount.y
                    }
                    val signed = if (reverseDirection) -delta else delta
                    state.dragBy(signed)
                    change.consume()
                }
            },
        ),
    )
}

fun Modifier.pointerHoverIcon(
    icon: PointerIcon = PointerIcon.Default,
    overrideDescendants: Boolean = false,
): Modifier = then(PointerHoverIconElement(icon, overrideDescendants))
