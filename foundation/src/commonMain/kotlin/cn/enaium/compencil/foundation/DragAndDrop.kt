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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.LayoutCoordinates
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.ModifierElement
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.detectDragGestures
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.then

/** The lifecycle action carried by a [DragAndDropEvent]. */
enum class DragAndDropAction {
    Started,
    Entered,
    Moved,
    Exited,
    Dropped,
    Ended,
}

/** A drag-and-drop event in root coordinates. */
data class DragAndDropEvent(
    val action: DragAndDropAction,
    val position: Offset,
    val delta: Offset = Offset.Zero,
    val payload: Any? = null,
)

/** Receives drag-and-drop lifecycle callbacks for the attached node. */
interface DragAndDropTarget {

    /** Called when a drag starts, enters, or moves over this target. */
    fun onStarted(event: DragAndDropEvent) = Unit

    /** Called when an ongoing drag enters this target. */
    fun onEntered(event: DragAndDropEvent) = Unit

    /** Called when a drag moves over this target. */
    fun onMove(event: DragAndDropEvent) = Unit

    /** Called when a drag leaves this target. */
    fun onExited(event: DragAndDropEvent) = Unit

    /** Called for every state change while this target is active. */
    fun onChanged(event: DragAndDropEvent) = Unit

    /** Called when the pointer is released over this target. Return true to accept the drop. */
    fun onDrop(event: DragAndDropEvent): Boolean = false

    /** Called when the drag session ends for this target. */
    fun onEnded(event: DragAndDropEvent) = Unit
}

internal class DragAndDropTargetElement(
    var shouldStartDragAndDrop: (DragAndDropEvent) -> Boolean,
    var target: DragAndDropTarget,
) : ModifierElement {

    var coordinates: LayoutCoordinates? = null
}

/**
 * In-composition drag session shared by [dragAndDropSource] and
 * [dragAndDropTarget]. Targets are looked up by their root-space bounds, so
 * the contract works without platform drag sessions.
 */
internal object DragAndDropSession {

    private val targets = ArrayList<DragAndDropTargetElement>()
    private var active = false
    private var activeTarget: DragAndDropTargetElement? = null
    private var payload: Any? = null
    private var lastPosition = Offset.Zero
    private var lastDelta = Offset.Zero

    fun register(element: DragAndDropTargetElement) {
        targets.removeAll { it.target === element.target }
        targets.add(element)
        if (targets.size > 64) targets.removeAt(0)
    }

    private fun attachedTargets(): List<DragAndDropTargetElement> {
        val iterator = targets.iterator()
        while (iterator.hasNext()) {
            val element = iterator.next()
            val coordinates = element.coordinates
            if (coordinates == null || !coordinates.isAttached) iterator.remove()
        }
        return targets
    }

    private fun find(position: Offset): DragAndDropTargetElement? =
        attachedTargets().lastOrNull { element ->
            element.coordinates?.boundsInRoot()?.contains(position) == true
        }

    private fun event(
        action: DragAndDropAction,
        position: Offset,
        delta: Offset = Offset.Zero,
    ): DragAndDropEvent = DragAndDropEvent(action, position, delta, payload)

    fun start(position: Offset, payload: Any?) {
        active = true
        this.payload = payload
        lastPosition = position
        lastDelta = Offset.Zero
        activeTarget = null
        val hit = find(position) ?: return
        val started = event(DragAndDropAction.Started, position)
        if (hit.shouldStartDragAndDrop(started)) {
            activeTarget = hit
            hit.target.onStarted(started)
            hit.target.onChanged(started)
        }
    }

    fun move(position: Offset, delta: Offset) {
        if (!active) return
        lastPosition = position
        lastDelta = delta
        val hit = find(position)
        if (hit !== activeTarget) {
            activeTarget?.let { previous ->
                previous.target.onExited(event(DragAndDropAction.Exited, position, delta))
            }
            activeTarget = if (hit != null) {
                val entered = event(DragAndDropAction.Entered, position, delta)
                if (hit.shouldStartDragAndDrop(entered)) {
                    hit.target.onEntered(entered)
                    hit.target.onChanged(entered)
                    hit
                } else {
                    null
                }
            } else {
                null
            }
        }
        activeTarget?.let { target ->
            val moved = event(DragAndDropAction.Moved, position, delta)
            target.target.onMove(moved)
            target.target.onChanged(moved)
        }
    }

    fun end(position: Offset) {
        if (!active) return
        val target = activeTarget ?: find(position)
        if (target != null) {
            val dropped = event(DragAndDropAction.Dropped, position, lastDelta)
            target.target.onDrop(dropped)
            target.target.onEnded(dropped)
        }
        activeTarget = null
        active = false
        payload = null
    }

    fun cancel() {
        if (!active) return
        val target = activeTarget
        if (target != null) {
            target.target.onExited(event(DragAndDropAction.Exited, lastPosition, lastDelta))
            target.target.onEnded(event(DragAndDropAction.Ended, lastPosition, lastDelta))
        }
        activeTarget = null
        active = false
        payload = null
    }
}

/**
 * Registers this node as a drop target. The predicate is evaluated before
 * [target] starts receiving events for a drag session.
 */
fun Modifier.dragAndDropTarget(
    shouldStartDragAndDrop: (DragAndDropEvent) -> Boolean = { true },
    target: DragAndDropTarget,
): Modifier {
    val element = DragAndDropTargetElement(shouldStartDragAndDrop, target)
    return then(element).onPlaced { coordinates ->
        element.coordinates = coordinates
        DragAndDropSession.register(element)
    }
}

/** Compose-style alias for [dragAndDropTarget]. */
fun Modifier.dragAndDrop(
    target: DragAndDropTarget,
    shouldStartDragAndDrop: (DragAndDropEvent) -> Boolean = { true },
): Modifier = dragAndDropTarget(shouldStartDragAndDrop, target)

/**
 * Makes this node a drag source. A drag session begins after the pointer
 * passes the touch slop and reports events to any registered targets under
 * the pointer.
 */
fun Modifier.dragAndDropSource(
    enabled: Boolean = true,
    payload: () -> Any? = { null },
    onDragStarted: (Offset) -> Unit = {},
    onDragEnded: () -> Unit = {},
): Modifier {
    if (!enabled) return this
    return pointerInput(enabled, payload) {
        var dragging = false
        var lastPosition = Offset.Zero
        detectDragGestures(
            onDragEnd = {
                if (dragging) {
                    DragAndDropSession.end(lastPosition)
                    dragging = false
                    onDragEnded()
                }
            },
            onDragCancel = {
                if (dragging) {
                    DragAndDropSession.cancel()
                    dragging = false
                    onDragEnded()
                }
            },
        ) { change, dragAmount ->
            if (!dragging) {
                dragging = true
                lastPosition = Offset(change.position.x - dragAmount.x, change.position.y - dragAmount.y)
                DragAndDropSession.start(lastPosition, payload())
                onDragStarted(lastPosition)
            }
            lastPosition = change.position
            DragAndDropSession.move(change.position, dragAmount)
            change.consume()
        }
    }
}

/** Compose-style alias that turns this node into a drag source. */
fun Modifier.dragAndDrop(
    enabled: Boolean = true,
    payload: () -> Any? = { null },
): Modifier = dragAndDropSource(enabled = enabled, payload = payload)
