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

/**
 * Runs [block] once for every pointer gesture, including gestures rejected by
 * a detector before a drag or tap was recognized.
 */
suspend fun PointerInputScope.awaitEachGesture(block: suspend AwaitPointerEventScope.() -> Unit) {
    awaitPointerEventScope {
        while (true) {
            block()
        }
    }
}

/** Compatibility alias for [awaitEachGesture]. */
suspend fun PointerInputScope.forEachGesture(block: suspend AwaitPointerEventScope.() -> Unit) =
    awaitEachGesture(block)

/**
 * Waits until any pointer goes down, optionally ignoring presses already
 * consumed by a descendant handler.
 */
suspend fun AwaitPointerEventScope.awaitFirstDown(
    requireUnconsumed: Boolean = true,
    pass: PointerEventPass = PointerEventPass.Main,
): PointerInputChange {
    while (true) {
        val event = awaitPointerEvent(pass)
        if (event.isCancelled) continue
        for (change in event.changes) {
            if (!change.isDownEvent()) continue
            if (requireUnconsumed && change.isConsumed) continue
            return change
        }
    }
}

/**
 * Waits for the active pointer gesture to be released. Returns null when the
 * pointer is cancelled or another handler consumes the drag first.
 */
suspend fun AwaitPointerEventScope.waitForUpOrCancellation(
    pass: PointerEventPass = PointerEventPass.Main,
): PointerInputChange? {
    val pointerId = currentEvent?.changes?.firstOrNull { it.isDownEvent() }?.id
        ?: currentEvent?.changes?.firstOrNull { it.pressed }?.id
    while (true) {
        val event = awaitPointerEvent(pass)
        val change = if (pointerId != null) {
            if (event.isCancelled && event.cancels(pointerId)) return null
            event.changes.firstOrNull { it.id == pointerId } ?: continue
        } else {
            if (event.isCancelled) return null
            event.changes.firstOrNull() ?: continue
        }
        if (change.isConsumed && change.pressed) return null
        if (change.isUpEvent()) return change
    }
}

/**
 * Waits until [pointerId] moves, returning the first pointer change that has
 * not been consumed. Returns null when the gesture is cancelled or consumed.
 */
suspend fun AwaitPointerEventScope.awaitDragOrCancellation(
    pointerId: Int,
    pass: PointerEventPass = PointerEventPass.Main,
): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent(pass)
        if (event.isCancelled) return null
        val change = event.changes.firstOrNull { it.id == pointerId } ?: continue
        if (change.isConsumed && change.pressed) return null
        if (change.isUpEvent()) return null
        if (change.pressed && change.type == PointerEventType.Move &&
            (change.position.x != change.previousPosition.x || change.position.y != change.previousPosition.y)
        ) {
            return change
        }
    }
}

/**
 * Follows [pointerId] until release or cancellation. Returns true when the
 * pointer was released normally and false when the gesture was cancelled.
 */
suspend fun AwaitPointerEventScope.drag(
    pointerId: Int,
    onDrag: (PointerInputChange) -> Unit,
): Boolean = dragAlong(pointerId, null, onDrag)

/** Follows [pointerId] and reports only horizontal movement. */
suspend fun AwaitPointerEventScope.horizontalDrag(
    pointerId: Int,
    onDrag: (PointerInputChange) -> Unit,
): Boolean = dragAlong(pointerId, Orientation.Horizontal, onDrag)

/** Follows [pointerId] and reports only vertical movement. */
suspend fun AwaitPointerEventScope.verticalDrag(
    pointerId: Int,
    onDrag: (PointerInputChange) -> Unit,
): Boolean = dragAlong(pointerId, Orientation.Vertical, onDrag)

private suspend fun AwaitPointerEventScope.dragAlong(
    pointerId: Int,
    orientation: Orientation?,
    onDrag: (PointerInputChange) -> Unit,
): Boolean {
    while (true) {
        val event = awaitPointerEvent()
        if (event.isCancelled) return false
        val change = event.changes.firstOrNull { it.id == pointerId } ?: continue
        if (change.isConsumed && change.pressed) return false
        if (change.isUpEvent()) return true
        if (!change.pressed || change.type != PointerEventType.Move) continue
        val delta = change.position - change.previousPosition
        val relevant = when (orientation) {
            Orientation.Horizontal -> delta.x != 0f
            Orientation.Vertical -> delta.y != 0f
            null -> delta != Offset.Zero
        }
        if (!relevant) continue
        onDrag(change)
        change.consume()
    }
}
