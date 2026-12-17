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

import cn.enaium.compencil.geometry.Offset
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.sqrt

/** The primary axis a drag detector follows. */
enum class Orientation {
    Horizontal,
    Vertical,
}

/** State shared with the `onPress` callback of [detectTapGestures]. */
interface PressGestureScope {

    /** Suspends until the pointer is pressed. */
    suspend fun press()

    /** Suspends until the pointer is released. */
    suspend fun release()

    /** Suspends until the press is canceled. */
    suspend fun cancel()
}

private class PressGestureScopeImpl : PressGestureScope {

    private val signals = Channel<Int>(Channel.UNLIMITED)

    fun signalPress() {
        signals.trySend(PRESS)
    }

    fun signalRelease() {
        signals.trySend(RELEASE)
    }

    fun signalCancel() {
        signals.trySend(CANCEL)
    }

    override suspend fun press() = awaitSignal(PRESS)

    override suspend fun release() = awaitSignal(RELEASE)

    override suspend fun cancel() = awaitSignal(CANCEL)

    private suspend fun awaitSignal(expected: Int) {
        while (true) {
            if (signals.receive() == expected) return
        }
    }

    private companion object {
        const val PRESS = 0
        const val RELEASE = 1
        const val CANCEL = 2
    }
}

private val NoPressGesture: suspend PressGestureScope.(Offset) -> Unit = {}

private fun Offset.distanceTo(other: Offset): Float {
    val dx = x - other.x
    val dy = y - other.y
    return sqrt(dx * dx + dy * dy)
}

private fun PointerInputChange.isDownEvent(): Boolean =
    type == PointerEventType.Press || changedToDown

private fun PointerInputChange.isUpEvent(): Boolean =
    type == PointerEventType.Release || (!pressed && (changedToUp || type == PointerEventType.Move))

private fun PointerInputEvent.cancels(pointerId: Int): Boolean =
    isCancelled && (changes.isEmpty() || changes.any { it.id == pointerId })

/**
 * Recognizes tap, double-tap, and long-press gestures.
 *
 * Only the first pointer that goes down is tracked; additional simultaneous
 * pointers are ignored by this single-pointer detector.
 */
suspend fun PointerInputScope.detectTapGestures(
    onDoubleTap: ((Offset) -> Unit)? = null,
    onLongPress: ((Offset) -> Unit)? = null,
    onPress: suspend PressGestureScope.(Offset) -> Unit = NoPressGesture,
    onTap: ((Offset) -> Unit)? = null,
) {
    coroutineScope {
        awaitPointerEventScope {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
            val doubleTapSlop = touchSlop * 2f
            var pendingTapTime: Long? = null
            var pendingTapPosition = Offset.Zero

            fun flushPendingTap() {
                if (pendingTapTime == null) return
                pendingTapTime = null
                onTap?.invoke(pendingTapPosition)
            }

            while (true) {
                val next = if (pendingTapTime != null && onDoubleTap != null) {
                    withTimeoutOrNull(doubleTapTimeout) { awaitPointerEvent() }
                } else {
                    awaitPointerEvent()
                }
                if (next == null) {
                    flushPendingTap()
                    continue
                }
                val pendingTime = pendingTapTime
                if (pendingTime != null && next.uptimeMillis - pendingTime > doubleTapTimeout) {
                    flushPendingTap()
                }
                val down = next.changes.firstOrNull { it.isDownEvent() } ?: continue
                val pointerId = down.id
                val downPosition = down.localPosition
                val downTime = down.uptimeMillis
                val previousPendingTime = pendingTapTime
                val previousPendingPosition = pendingTapPosition
                val isSecondTapCandidate = previousPendingTime != null && onDoubleTap != null &&
                    downTime - previousPendingTime <= doubleTapTimeout &&
                    downPosition.distanceTo(previousPendingPosition) <= doubleTapSlop
                val pressScope = PressGestureScopeImpl()
                val pressJob = if (onPress !== NoPressGesture) {
                    pressScope.signalPress()
                    launch { pressScope.onPress(downPosition) }
                } else {
                    null
                }
                var moved = false
                var longFired = false
                var cancelled = false
                var upPosition: Offset? = null
                var upTime = downTime
                while (true) {
                    val event = if (onLongPress != null && !longFired) {
                        withTimeoutOrNull(longPressTimeout) { awaitPointerEvent() }
                    } else {
                        awaitPointerEvent()
                    }
                    if (event == null) {
                        longFired = true
                        onLongPress?.invoke(downPosition)
                        continue
                    }
                    if (event.cancels(pointerId)) {
                        cancelled = true
                        break
                    }
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: continue
                    if (onLongPress != null && !longFired && !moved &&
                        change.uptimeMillis - downTime >= longPressTimeout
                    ) {
                        longFired = true
                        onLongPress(downPosition)
                    }
                    when {
                        change.isUpEvent() -> {
                            upPosition = change.localPosition
                            upTime = change.uptimeMillis
                            break
                        }
                        change.type == PointerEventType.Move && change.pressed -> {
                            if (change.localPosition.distanceTo(downPosition) > touchSlop) moved = true
                        }
                    }
                }
                if (pressJob != null) {
                    if (cancelled) pressScope.signalCancel() else pressScope.signalRelease()
                }
                pressJob?.cancel()
                if (cancelled) {
                    if (isSecondTapCandidate) {
                        // The second tap was cancelled, so the first tap is a normal tap.
                        pendingTapTime = previousPendingTime
                        pendingTapPosition = previousPendingPosition
                        flushPendingTap()
                    }
                    continue
                }
                val up = upPosition ?: downPosition
                if (!longFired && !moved && onLongPress != null && upTime - downTime >= longPressTimeout) {
                    longFired = true
                    onLongPress(up)
                }
                if (longFired || moved) {
                    if (isSecondTapCandidate) {
                        // The first tap remains a normal tap when the second tap turns into a drag/long press.
                        pendingTapTime = previousPendingTime
                        pendingTapPosition = previousPendingPosition
                        flushPendingTap()
                    }
                    continue
                }
                if (isSecondTapCandidate) {
                    pendingTapTime = null
                    onDoubleTap?.invoke(downPosition)
                } else if (onDoubleTap != null) {
                    if (previousPendingTime != null) flushPendingTap()
                    pendingTapTime = upTime
                    pendingTapPosition = up
                } else {
                    onTap?.invoke(up)
                }
            }
        }
    }
}

/**
 * Recognizes a drag after the pointer moves beyond the touch slop.
 */
suspend fun PointerInputScope.detectDragGestures(
    orientationLock: Orientation? = null,
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitPointerEventScope {
        val touchSlop = viewConfiguration.touchSlop
        while (true) {
            val down = awaitPointerEvent().changes.firstOrNull { it.isDownEvent() } ?: continue
            val pointerId = down.id
            val downPosition = down.localPosition
            val downRootPosition = down.position
            var lastPosition = downRootPosition
            var dragging = false
            var canceled = false
            while (true) {
                val event = awaitPointerEvent()
                if (event.cancels(pointerId)) {
                    if (dragging && !canceled) onDragCancel()
                    break
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: continue
                if (change.isUpEvent()) {
                    if (dragging && !canceled) onDragEnd()
                    break
                }
                if (change.isConsumed) {
                    if (dragging) onDragCancel()
                    canceled = true
                    break
                }
                if (!dragging) {
                    val dx = change.position.x - downRootPosition.x
                    val dy = change.position.y - downRootPosition.y
                    val axisDelta = when (orientationLock) {
                        Orientation.Horizontal -> abs(dx)
                        Orientation.Vertical -> abs(dy)
                        null -> maxOf(abs(dx), abs(dy))
                    }
                    if (axisDelta <= touchSlop) continue
                    dragging = true
                    lastPosition = downRootPosition
                    onDragStart(downPosition)
                }
                val raw = change.position - lastPosition
                lastPosition = change.position
                val dragAmount = when (orientationLock) {
                    Orientation.Horizontal -> Offset(raw.x, 0f)
                    Orientation.Vertical -> Offset(0f, raw.y)
                    null -> raw
                }
                if (dragAmount != Offset.Zero) {
                    onDrag(change, dragAmount)
                    change.consume()
                }
            }
        }
    }
}

/**
 * Recognizes a drag that begins only after the pointer has been held for the
 * long-press timeout.
 */
suspend fun PointerInputScope.detectDragGesturesAfterLongPress(
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitPointerEventScope {
        val touchSlop = viewConfiguration.touchSlop
        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
        while (true) {
            val down = awaitPointerEvent().changes.firstOrNull { it.isDownEvent() } ?: continue
            val pointerId = down.id
            val downPosition = down.localPosition
            val downRootPosition = down.position
            var lastPosition = downRootPosition
            var dragging = false
            while (true) {
                val event = if (!dragging) {
                    withTimeoutOrNull(longPressTimeout) { awaitPointerEvent() }
                } else {
                    awaitPointerEvent()
                }
                if (event == null) {
                    dragging = true
                    onDragStart(downPosition)
                    continue
                }
                if (event.cancels(pointerId)) {
                    if (dragging) onDragCancel()
                    break
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: continue
                if (change.isUpEvent()) {
                    if (dragging) onDragEnd()
                    break
                }
                if (change.isConsumed) {
                    if (dragging) onDragCancel()
                    break
                }
                if (!dragging) {
                    if (change.position.distanceTo(downRootPosition) > touchSlop) {
                        // The pointer moved before the long-press timeout; this
                        // gesture never became a drag, so no cancel callback.
                        break
                    }
                    if (change.uptimeMillis - down.uptimeMillis >= longPressTimeout) {
                        dragging = true
                        onDragStart(downPosition)
                    } else {
                        continue
                    }
                }
                val raw = change.position - lastPosition
                lastPosition = change.position
                if (raw != Offset.Zero) {
                    onDrag(change, raw)
                    change.consume()
                }
            }
        }
    }
}

/** Recognizes horizontal drags only. */
suspend fun PointerInputScope.detectHorizontalDragGestures(
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onHorizontalDrag: (change: PointerInputChange, dragAmount: Float) -> Unit,
) {
    detectDragGestures(
        orientationLock = Orientation.Horizontal,
        onDragStart = onDragStart,
        onDragEnd = onDragEnd,
        onDragCancel = onDragCancel,
    ) { change, dragAmount -> onHorizontalDrag(change, dragAmount.x) }
}

/** Recognizes vertical drags only. */
suspend fun PointerInputScope.detectVerticalDragGestures(
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onVerticalDrag: (change: PointerInputChange, dragAmount: Float) -> Unit,
) {
    detectDragGestures(
        orientationLock = Orientation.Vertical,
        onDragStart = onDragStart,
        onDragEnd = onDragEnd,
        onDragCancel = onDragCancel,
    ) { change, dragAmount -> onVerticalDrag(change, dragAmount.y) }
}
