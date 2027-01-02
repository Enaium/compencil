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

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp

internal class PressedState(
    val node: UiNode,
    val source: MutableInteractionSource,
)

/** A unified description of click-like behavior attached to a node. */
internal class ClickTarget(
    val node: UiNode,
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
    val indication: Indication?,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val onDoubleClick: (() -> Unit)? = null,
    val role: SemanticsRole? = null,
    val selected: Boolean? = null,
    val toggleableState: Boolean? = null,
    val onClickLabel: String? = null,
)

private const val WHEEL_SPEED_SMOOTH_TIME = 0.020
private const val WHEEL_CORRECTION_TIME = 0.035
private const val WHEEL_ACTIVE_GRACE_SECONDS = 0.040
private const val WHEEL_COAST_TIME = 0.14
private const val WHEEL_COAST_STOP_SPEED = 15.0
private const val WHEEL_CLEAR_DISTANCE = 0.05f
private const val WHEEL_INPUT_IDLE_MILLIS = 200L
private const val WHEEL_INPUT_MIN_SAMPLE_MILLIS = 4L
private const val WHEEL_INPUT_VELOCITY_BLEND = 0.65f

/** Continuous scroll velocity state for one precise-wheel axis. */
private class WheelAxisState {
    var error = 0f
    var speed = 0f
    var idleSeconds = 0.0
    var inputPending = false
    var released = false
    var coasting = false
    var hadVelocity = false
    var lastInputMillis = 0L
    var pendingInput = 0f
    var inputVelocity = 0f

    fun resetInput() {
        lastInputMillis = 0L
        pendingInput = 0f
        inputVelocity = 0f
    }

    fun clear() {
        error = 0f
        speed = 0f
        idleSeconds = 0.0
        inputPending = false
        released = false
        coasting = false
        hadVelocity = false
        resetInput()
    }

    fun hasWork(): Boolean =
        error != 0f || speed != 0f || inputVelocity != 0f ||
            inputPending || coasting || released

    /** True when this axis has meaningful movement that a scroll-target switch should stop. */
    fun hasMotion(): Boolean =
        abs(error) > 0.5f || abs(speed) >= WHEEL_COAST_STOP_SPEED.toFloat() || coasting
}

internal class InputDispatcher(
    private val composition: UiComposition,
) {

    internal var focusedNode: UiNode? = null
        private set

    internal var hoveredPointerIcon: PointerIcon? = null
        private set

    private var focusSource: MutableInteractionSource? = null

    private var capturedNode: UiNode? = null

    private class PointerTrack(
        var lastPosition: Offset = Offset.Zero,
    ) {
        var lastPointerType: PointerType = PointerType.Mouse
        var lastButton: PointerButton = PointerButton.Primary
        var lastPressure: Float = 1f
        var lastIsPrimary: Boolean = true
        var capturedPath: List<UiNode> = emptyList()
        var capturedBounds: Map<UiNode, List<Rect>> = emptyMap()
        var pressed: PressedState? = null
        var scrimPress: UiNode? = null
        var downPosition: Offset = Offset.Zero
        var downTime: Long = 0L
        var pressBounds: Rect = Rect.Empty
        var moved: Boolean = false
        var longPressFired: Boolean = false
        var longPressJob: Job? = null

        fun resetPress() {
            pressed?.source?.setPressed(false)
            pressed = null
            scrimPress = null
            pressBounds = Rect.Empty
            capturedPath = emptyList()
            capturedBounds = emptyMap()
            moved = false
            longPressFired = false
            longPressJob?.cancel()
            longPressJob = null
        }
    }

    private val pointers = HashMap<Int, PointerTrack>()

    private val pointerRuntimes = LinkedHashMap<UiNode, MutableList<PointerInputRuntime>>()

    private val pointerInputNodes = LinkedHashSet<UiNode>()

    private val focusChangedNodes = LinkedHashSet<UiNode>()

    internal fun syncNodeFeatures(node: UiNode) {
        if (node.pointerInputElements != null) pointerInputNodes.add(node) else pointerInputNodes.remove(node)
        if (node.focusChangedElements != null) focusChangedNodes.add(node) else focusChangedNodes.remove(node)
    }

    internal fun forgetNode(node: UiNode) {
        pointerInputNodes.remove(node)
        focusChangedNodes.remove(node)
        pointerRuntimes.remove(node)?.forEach { it.cancel() }
        focusObservers.remove(node)
    }

    private fun cancelPointerInput(nodes: List<UiNode>, pointerId: Int) {
        if (nodes.isEmpty()) return
        for (node in nodes) {
            val runtimes = pointerRuntimes[node] ?: continue
            for (runtime in runtimes) runtime.sendCancel(pointerId)
        }
    }

    private fun resetPress(track: PointerTrack, pointerId: Int, cancelCurrentGesture: Boolean = true) {
        if (cancelCurrentGesture) cancelPointerInput(track.capturedPath, pointerId)
        track.resetPress()
    }

    private val focusObservers = HashMap<UiNode, FocusState>()

    private val restoredFocus = HashMap<UiNode, UiNode>()

    private var lastTapNode: UiNode? = null
    private var lastTapTime: Long? = null
    private var lastTapPosition: Offset = Offset.Zero
    private var lastTextTapNode: BasicTextFieldNode? = null
    private var lastTextTapTime: Long? = null
    private var lastTextTapPosition: Offset = Offset.Zero
    private var pendingClickNode: UiNode? = null
    private var pendingClickJob: Job? = null
    private var wheelJob: Job? = null
    private var wheelPath: List<UiNode> = emptyList()
    private val wheelAxisX = WheelAxisState()
    private val wheelAxisY = WheelAxisState()

    private val placedModals = ArrayList<UiNode>()
    private data class ModalFocus(val node: UiNode, val previous: UiNode?)
    private val modals = ArrayList<ModalFocus>()
    val inputRoot: UiNode get() = modals.lastOrNull()?.node ?: composition.root

    private var restoreModalFocus = false

    fun invalidateFocus(node: UiNode) {
        if (capturedNode?.let { it === node || node.isAncestorOf(it) } == true) {
            capturedNode = null
            notifyFocusObservers()
        }
        if (node !== focusedNode) return
        restoreModalFocus = modals.isNotEmpty()
        focus(null)
    }

    fun beginLayout() = placedModals.clear()
    fun placeModal(node: UiNode) { placedModals.add(node) }

    fun finishLayout() {
        placedModals.removeAll { it.visibleBounds().isEmpty }
        var common = 0
        while (common < modals.size && common < placedModals.size && modals[common].node === placedModals[common]) common++
        val changed = common != modals.size || common != placedModals.size
        while (modals.size > common) {
            val previous = modals.removeAt(modals.lastIndex).previous
            focus(previous?.takeIf(::canFocus))
        }
        for (i in common until placedModals.size) {
            modals.add(ModalFocus(placedModals[i], focusedNode))
            focus(focusOrder().firstOrNull() ?: inputRoot)
        }
        focusedNode?.takeUnless(::canFocus)?.let(::invalidateFocus)
        if ((restoreModalFocus || changed) && focusedNode == null && modals.isNotEmpty()) focus(focusOrder().firstOrNull() ?: inputRoot)
        updateFocusSource(focusedNode)
        restoreModalFocus = false
        if (changed) {
            clearAllPress()
        } else {
            for ((pointerId, track) in pointers) {
                if (track.capturedPath.isNotEmpty() && track.capturedPath.any { !inScope(it) }) {
                    resetPress(track, pointerId)
                }
            }
        }
        if (pendingClickNode?.let { !inScope(it) } == true) cancelPendingClick()
        if (lastTapNode?.let { !inScope(it) } == true) resetTapState()
        hoveredNodes.removeAll { node ->
            if (inScope(node)) {
                false
            } else {
                node.hoverableElements?.forEach { it.interactionSource.setHovered(false) }
                true
            }
        }
        reconcilePointerRuntimes()
        notifyFocusObservers()
    }

    internal fun inScope(node: UiNode): Boolean {
        if (node.placedFrame != composition.layoutFrame) return false
        var current: UiNode? = node
        var inside = false
        while (current != null) {
            if (current === inputRoot) inside = true
            if (current === composition.root) return inside
            current = current.parent
        }
        return false
    }

    /**
     * Reveal the retained editor after measuring, before clipped focus is cleared.
     * [visibleBottom] is a root-space occlusion boundary from the platform IME.
     * Only the nearest scroll ancestors are moved, and only by the minimum needed.
     */
    fun revealFocusedEditor(visibleBottom: Float = Float.POSITIVE_INFINITY): Boolean {
        val editor = focusedNode as? BasicTextFieldNode ?: return false
        if (!inScope(editor)) return false
        val field = editor.editorBounds(clipped = false)
        val caret = editor.caretBoundsInRoot ?: field
        var scrolledX = 0f
        var scrolledY = 0f
        var ancestor = editor.parent
        while (ancestor != null) {
            val elements = ancestor.modifierElements
            for (index in elements.indices.reversed()) {
                val scroll = elements[index] as? ScrollElement ?: continue
                val viewport = ancestor.boundsAt(scroll)
                if (viewport.isEmpty) continue
                if (scroll.isHorizontal) {
                    val target = if (field.width > viewport.width) caret else field
                    val delta = revealDelta(target.left - scrolledX, target.right - scrolledX, viewport.left, viewport.right)
                    if (delta != 0f) scrolledX += scroll.scrollByConsuming(delta)
                } else {
                    val visibleViewportBottom = minOf(viewport.bottom, visibleBottom)
                    if (visibleViewportBottom <= viewport.top) continue
                    val target = if (field.height > viewport.height) caret else field
                    val delta = revealDelta(
                        target.top - scrolledY,
                        target.bottom - scrolledY,
                        viewport.top,
                        visibleViewportBottom,
                    )
                    if (delta != 0f) scrolledY += scroll.scrollByConsuming(delta)
                }
            }
            if (ancestor === inputRoot) break
            ancestor = ancestor.parent
        }
        return scrolledX != 0f || scrolledY != 0f
    }

    private fun revealDelta(start: Float, end: Float, viewportStart: Float, viewportEnd: Float): Float = when {
        start < viewportStart && end > viewportEnd -> 0f
        start < viewportStart -> start - viewportStart
        end > viewportEnd -> end - viewportEnd
        else -> 0f
    }

    internal fun canFocus(node: UiNode): Boolean = inScope(node) && !node.visibleBounds().isEmpty &&
        node.canFocusByProperties() &&
        (node.isFocusTarget() || node === inputRoot && modals.isNotEmpty())

    internal fun isCaptured(node: UiNode): Boolean =
        capturedNode?.let { it === node || node.isAncestorOf(it) } == true

    internal fun hasFocus(node: UiNode): Boolean {
        val focused = composition.focusedNode
        if (focused != null && (focused === node || node.isAncestorOf(focused))) return true
        val captured = capturedNode
        return captured != null && (captured === node || node.isAncestorOf(captured))
    }

    private fun clearAllPress() {
        for ((pointerId, track) in pointers) resetPress(track, pointerId)
        cancelPendingClick()
        resetTapState()
    }

    private fun resetTapState() {
        lastTapNode = null
        lastTapTime = null
    }

    private fun cancelPendingClick() {
        pendingClickJob?.cancel()
        pendingClickJob = null
        pendingClickNode = null
    }

    private fun flushPendingClick() {
        val node = pendingClickNode
        cancelPendingClick()
        if (node != null && inScope(node)) {
            node.clickTarget()?.takeIf { it.enabled }?.onClick?.invoke()
        }
    }

    private val hoveredNodes = LinkedHashSet<UiNode>()
    private var hoveredPath: List<UiNode> = emptyList()

    fun pointerEvent(event: PointerEvent) {
        when (event.type) {
            PointerEventType.Press -> handlePress(event)
            PointerEventType.Move -> handleMove(event)
            PointerEventType.Release -> handleRelease(event)
            PointerEventType.Scroll -> handleScroll(event)
            PointerEventType.Enter -> handleEnter(event)
            PointerEventType.Exit -> handleExit(event)
        }
        pointers.getOrPut(event.pointerId) { PointerTrack() }.apply {
            lastPosition = event.position
            lastPointerType = event.pointerType
            lastButton = event.button
            lastPressure = event.pressure
            lastIsPrimary = event.isPrimary
        }
    }

    fun keyEvent(event: KeyEvent): Boolean {
        if (event.key == Key.Tab && event.isPressed) {
            moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
            return true
        }
        if (event.key == Key.Escape && event.isPressed) {
            if (dismissTopModal()) return true
            val focused = focusedNode
            if (focused != null && focused.onKeyEvent(event)) return true
            // Escape is the desktop back intent after local focus/IME handling.
            if (composition.dispatchBackHandlers(BackEvent())) return true
            focus(null)
            return true
        }
        val focused = focusedNode
        if (focused != null && focused.onKeyEvent(event)) return true
        if (focused != null && event.isPressed) {
            val direction = when (event.key) {
                Key.ArrowUp -> FocusDirection.Up
                Key.ArrowDown -> FocusDirection.Down
                Key.ArrowLeft -> FocusDirection.Left
                Key.ArrowRight -> FocusDirection.Right
                else -> null
            }
            if (direction != null && moveFocus(direction)) return true
            if (event.key == Key.Enter || event.key == Key.Space) return focused.activate()
        }
        return false
    }

    /** Dismisses the top modal, if one is active. */
    fun dismissTopModal(): Boolean {
        val modal = modals.lastOrNull()?.node ?: return false
        val element = modal.modifier.elements().filterIsInstance<ModalElement>().firstOrNull() ?: return false
        if (!element.dismissOnBackPress) return false
        element.onDismissRequest()
        return true
    }

    fun textInput(text: String): Boolean {
        val focused = focusedNode ?: return false
        return focused.onTextInput(text)
    }

    fun focus(node: UiNode?) {
        val captured = capturedNode
        if (captured != null) {
            if (node == null || (node !== captured && !captured.isAncestorOf(node))) return
        }
        if (node != null && !canFocus(node)) return
        val previous = focusedNode
        if (previous === node) return
        (previous as? BasicTextFieldNode)?.applyFocus(false)
        focusedNode = node
        (node as? BasicTextFieldNode)?.applyFocus(true)
        if (node != null) {
            var cursor: UiNode? = node
            while (cursor != null) {
                if (cursor.isFocusRestorer()) restoredFocus[cursor] = node
                cursor = cursor.parent
            }
        }
        updateFocusSource(node)
        notifyFocusObservers()
    }

    internal fun captureFocus(node: UiNode): Boolean {
        if (!canFocus(node)) return false
        if (capturedNode === node) return true
        capturedNode = node
        notifyFocusObservers()
        return true
    }

    internal fun freeFocus(node: UiNode?): Boolean {
        val current = capturedNode ?: return false
        if (node != null && current !== node) return false
        capturedNode = null
        notifyFocusObservers()
        return true
    }

    fun clearFocus(force: Boolean = false) {
        if (capturedNode != null) {
            if (!force) return
            capturedNode = null
            notifyFocusObservers()
        }
        focus(null)
    }

    private fun updateFocusSource(node: UiNode?) {
        val next = node?.focusableElement()?.interactionSource
            ?: node?.clickTarget()?.interactionSource
        if (next === focusSource) return
        focusSource?.setFocused(false)
        focusSource = next
        next?.setFocused(true)
    }

    fun moveFocus(forward: Boolean) {
        moveFocus(if (forward) FocusDirection.Next else FocusDirection.Previous)
    }

    fun moveFocus(direction: FocusDirection = FocusDirection.Next): Boolean {
        val order = focusOrder()
        if (order.isEmpty()) return false
        val current = focusedNode
        val restored = if (current == null) restoredFocusIn(order) else null
        val target: UiNode? = when (direction) {
            FocusDirection.Next -> restored ?: nextInOrder(order, current, forward = true)
            FocusDirection.Previous -> restored ?: nextInOrder(order, current, forward = false)
            FocusDirection.Up, FocusDirection.Down, FocusDirection.Left, FocusDirection.Right ->
                spatialFocus(order, current, direction)
            FocusDirection.Enter -> {
                if (current == null) {
                    restored ?: order.firstOrNull()
                } else {
                    order.firstOrNull { it !== current && current.isAncestorOf(it) } ?: nextInOrder(order, current, forward = true)
                }
            }
            FocusDirection.Exit -> exitFocusGroup(order, current)
                ?: nextInOrder(order, current, forward = false)
        } ?: return false
        focus(target)
        return true
    }

    private fun restoredFocusIn(order: List<UiNode>): UiNode? {
        val live = restoredFocus.entries.toList()
        for ((group, target) in live) {
            if (!inScope(group) || !target.isVisibleIn(order)) {
                restoredFocus.remove(group)
                continue
            }
            if (canFocus(target) && target in order) return target
        }
        return null
    }

    private fun UiNode.isVisibleIn(order: List<UiNode>): Boolean =
        placedFrame == composition.layoutFrame && (this === inputRoot || inputRoot.isAncestorOf(this)) && this in order

    private fun nextInOrder(order: List<UiNode>, current: UiNode?, forward: Boolean): UiNode? {
        if (order.isEmpty()) return null
        val index = order.indexOf(current)
        return when {
            index < 0 -> if (forward) order.first() else order.last()
            forward -> order[(index + 1) % order.size]
            else -> order[(index - 1 + order.size) % order.size]
        }
    }

    private fun spatialFocus(order: List<UiNode>, current: UiNode?, direction: FocusDirection): UiNode? {
        if (current == null) {
            return when (direction) {
                FocusDirection.Up, FocusDirection.Left -> order.lastOrNull()
                else -> order.firstOrNull()
            }
        }
        val currentBounds = current.visibleBounds()
        if (currentBounds.isEmpty) return null
        val cx = currentBounds.center.x
        val cy = currentBounds.center.y
        var best: UiNode? = null
        var bestScore = Float.MAX_VALUE
        for (candidate in order) {
            if (candidate === current) continue
            val bounds = candidate.visibleBounds()
            if (bounds.isEmpty) continue
            val dx = bounds.center.x - cx
            val dy = bounds.center.y - cy
            val primary: Float
            val secondary: Float
            when (direction) {
                FocusDirection.Left -> {
                    if (dx >= -0.5f) continue
                    primary = -dx
                    secondary = kotlin.math.abs(dy)
                }
                FocusDirection.Right -> {
                    if (dx <= 0.5f) continue
                    primary = dx
                    secondary = kotlin.math.abs(dy)
                }
                FocusDirection.Up -> {
                    if (dy >= -0.5f) continue
                    primary = -dy
                    secondary = kotlin.math.abs(dx)
                }
                FocusDirection.Down -> {
                    if (dy <= 0.5f) continue
                    primary = dy
                    secondary = kotlin.math.abs(dx)
                }
                else -> continue
            }
            val score = primary + secondary * 2.5f
            if (score < bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return best
    }

    private fun exitFocusGroup(order: List<UiNode>, current: UiNode?): UiNode? {
        if (current == null) return null
        var group: UiNode? = current
        while (group != null && !group.isFocusGroup()) group = group.parent
        if (group == null) return null
        var lastInside = -1
        for (index in order.indices) {
            val candidate = order[index]
            if (candidate === group || group.isAncestorOf(candidate)) lastInside = index
        }
        if (lastInside < 0) return null
        return order.getOrNull(lastInside + 1) ?: order.firstOrNull { candidate ->
            candidate !== group && !group.isAncestorOf(candidate)
        }
    }

    private fun focusOrder(): List<UiNode> {
        val result = ArrayList<UiNode>()
        fun visit(node: UiNode, clip: Rect) {
            if (node.placedFrame != composition.layoutFrame || clip.isEmpty) return
            if (node.isFocusTarget() && !node.componentBounds(clip).isEmpty) result.add(node)
            val childClip = node.contentClip(clip)
            if (node === composition.root && composition.overlayRoot.children.isNotEmpty()) {
                visit(composition.overlayRoot, childClip)
            }
            for (child in node.children) visit(child, childClip)
        }
        visit(inputRoot, inputRoot.visibleBounds())
        return result
    }

    private fun touchSlopFor(node: UiNode?): Float {
        val configuration = composition.viewConfiguration
        val density = node?.density?.density ?: 1f
        return if (configuration === ViewConfiguration.Default && density != 1f) {
            configuration.touchSlop * density
        } else {
            configuration.touchSlop
        }
    }

    private fun longPressThreshold(): Long = composition.viewConfiguration.longPressTimeoutMillis

    private fun cancelPress(track: PointerTrack) {
        track.pressed?.source?.setPressed(false)
        track.pressed = null
        track.scrimPress = null
        track.pressBounds = Rect.Empty
        track.longPressJob?.cancel()
        track.longPressJob = null
    }

    private fun UiNode.hasTransformedHitArea(): Boolean {
        var current: UiNode? = this
        while (current != null) {
            if (!current.hitLayerTransform().isIdentity) return true
            current = current.parent
        }
        return false
    }

    /**
     * A scroll gesture owns movement past touch slop even when its content is
     * already at an edge and cannot consume the delta. Clickable content must
     * not fire a click for that gesture.
     */
    private fun scrollDragClaimed(track: PointerTrack, position: Offset): Boolean {
        val dx = abs(position.x - track.downPosition.x)
        val dy = abs(position.y - track.downPosition.y)
        for (node in track.capturedPath) {
            for (element in node.modifierElements) {
                if (element !is ScrollElement) continue
                val distance = if (element.isHorizontal) dx else dy
                if (distance > 0f && distance >= touchSlopFor(node)) return true
            }
        }
        return false
    }

    private fun handlePress(event: PointerEvent) {
        stopWheelScroll()
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        resetPress(track, event.pointerId)
        val path = hitPath(event.position)
        val target = path.firstOrNull { it.isFocusTarget() }
        if (target != null || modals.isEmpty()) focus(target)
        if (event.button == PointerButton.Primary && target is BasicTextFieldNode) {
            val doubleTimeout = composition.viewConfiguration.doubleTapTimeoutMillis
            val slop = touchSlopFor(target) * 4f
            val dx = event.position.x - lastTextTapPosition.x
            val dy = event.position.y - lastTextTapPosition.y
            val doubleTap = lastTextTapNode === target && lastTextTapTime != null &&
                event.uptimeMillis - lastTextTapTime!! <= doubleTimeout &&
                dx * dx + dy * dy <= slop * slop
            if (doubleTap && target.selectWordAt(event.position)) {
                lastTextTapNode = null
                lastTextTapTime = null
            } else {
                lastTextTapNode = target
                lastTextTapTime = event.uptimeMillis
                lastTextTapPosition = event.position
                target.selectAt(event.position, extend = false)
            }
        }
        track.capturedPath = path
        track.capturedBounds = snapshotPointerBounds(path)
        track.downPosition = event.position
        track.downTime = event.uptimeMillis
        val consumer = dispatchPointerInput(path, event, pressed = true, track)
        if (event.button != PointerButton.Primary) return
        val clickableNode = path.firstOrNull { it.clickTarget() != null }
        val clickable = clickableNode?.clickTarget()
        if (clickableNode != null && clickable != null && clickable.enabled &&
            (consumer == null || path.indexOf(clickableNode) <= path.indexOf(consumer))
        ) {
            clickable.interactionSource.setPressed(true)
            track.pressed = PressedState(clickableNode, clickable.interactionSource)
            track.pressBounds = if (clickableNode.hasTransformedHitArea()) {
                Rect.Empty
            } else {
                clickableNode.visibleBounds()
            }
            val pendingNode = pendingClickNode
            val previousTapTime = lastTapTime
            if (pendingNode != null) {
                if (pendingNode !== clickableNode || previousTapTime == null ||
                    event.uptimeMillis - previousTapTime > composition.viewConfiguration.doubleTapTimeoutMillis
                ) {
                    flushPendingClick()
                }
            }
            if (lastTapNode != null && lastTapNode !== clickableNode) resetTapState()
            if (lastTapTime != null && event.uptimeMillis - lastTapTime!! > composition.viewConfiguration.doubleTapTimeoutMillis) {
                resetTapState()
            }
            if (clickable.onLongClick != null) {
                val pointerId = event.pointerId
                val pressNode = clickableNode
                track.longPressJob = composition.pointerScope.launch {
                    delay(longPressThreshold())
                    if (pointers[pointerId] === track && track.pressed?.node === pressNode &&
                        !track.moved && !track.longPressFired && inScope(pressNode)
                    ) {
                        fireLongPress(track, pressNode)
                    }
                }
            }
        }
        if (modals.isNotEmpty() && path.firstOrNull() === inputRoot &&
            !insidePopupContent(inputRoot, event.position)
        ) {
            track.scrimPress = inputRoot
        }
    }

    private fun fireLongPress(track: PointerTrack, node: UiNode) {
        if (track.longPressFired) return
        track.longPressFired = true
        track.longPressJob?.cancel()
        track.longPressJob = null
        val target = node.clickTarget() ?: return
        if (pendingClickNode === node) {
            flushPendingClick()
            resetTapState()
        }
        if (target.enabled && inScope(node)) target.onLongClick?.invoke()
    }

    private fun handleEnter(event: PointerEvent) {
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        updateHover(event.position)
        dispatchPointerInput(hitPath(event.position), event, pressed = false, track)
    }

    private fun handleExit(event: PointerEvent) {
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        val path = hoveredPath
        clearHover()
        if (path.isNotEmpty()) dispatchPointerInput(path, event, pressed = false, track)
    }

    private fun clearHover() {
        hoveredPointerIcon = null
        for (node in hoveredNodes) {
            node.modifier.elements().filterIsInstance<HoverableElement>()
                .firstOrNull()?.interactionSource?.setHovered(false)
        }
        hoveredNodes.clear()
        hoveredPath = emptyList()
    }

    private fun handleMove(event: PointerEvent) {
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        if (track.capturedPath.isNotEmpty()) {
            val pressedNode = track.pressed?.node
            if (pressedNode != null && !track.longPressFired) {
                val dx = event.position.x - track.downPosition.x
                val dy = event.position.y - track.downPosition.y
                val slop = touchSlopFor(pressedNode)
                if ((dx != 0f || dy != 0f) && dx * dx + dy * dy >= slop * slop) {
                    val wasMoved = track.moved
                    track.moved = true
                    track.longPressJob?.cancel()
                    track.longPressJob = null
                    if (!wasMoved && pendingClickNode === pressedNode) {
                        flushPendingClick()
                        resetTapState()
                    }
                } else if (!track.moved && pressedNode.clickTarget()?.onLongClick != null &&
                    event.uptimeMillis - track.downTime >= longPressThreshold()
                ) {
                    fireLongPress(track, pressedNode)
                }
            }
            val consumer = dispatchPointerInput(track.capturedPath, event, pressed = true, track)
            if (consumer != null) {
                val index = track.capturedPath.indexOf(consumer)
                if (index > 0) {
                    val dropped = track.capturedPath.subList(0, index).toList()
                    cancelPointerInput(dropped, event.pointerId)
                    track.capturedPath = track.capturedPath.drop(index)
                }
                cancelPress(track)
            } else {
                val pressed = track.pressed
                if (pressed != null) {
                    val bounds = track.pressBounds
                    if ((!bounds.isEmpty && !bounds.contains(event.position)) ||
                        scrollDragClaimed(track, event.position)
                    ) {
                        cancelPress(track)
                    }
                } else {
                    val editor = track.capturedPath.firstOrNull { it.isFocusTarget() } as? BasicTextFieldNode
                    if (editor === focusedNode) editor?.selectAt(event.position, extend = true)
                }
            }
        } else {
            updateHover(event.position)
            dispatchPointerInput(hitPath(event.position), event, pressed = false, track)
        }
    }

    private fun handleRelease(event: PointerEvent) {
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        val path = hitPath(event.position)
        val current = track.pressed
        val scrim = track.scrimPress
        val delivery = track.capturedPath
        val deliveryBounds = track.capturedBounds
        val downTime = track.downTime
        val downPosition = track.downPosition
        val moved = track.moved
        val longFired = track.longPressFired
        resetPress(track, event.pointerId, cancelCurrentGesture = false)
        dispatchPointerInput(delivery, event, pressed = false, track, deliveryBounds)
        val onNode = current != null && current.node in path && inScope(current.node)
        val target = if (onNode) current?.node?.clickTarget() else null
        val duration = event.uptimeMillis - downTime
        val shouldLong = target != null && target.enabled && target.onLongClick != null &&
            (longFired || (duration >= longPressThreshold() && !moved))
        val combinedDrag = moved && current != null &&
            current.node.modifierElements.any { it is CombinedClickableElement }
        if (current != null && pendingClickNode === current.node && (moved || longFired || shouldLong)) {
            flushPendingClick()
            resetTapState()
        }
        if (onNode && target != null && target.enabled) {
            when {
                combinedDrag -> Unit
                shouldLong -> if (!longFired) target.onLongClick?.invoke()
                target.onDoubleClick != null -> completeClickWithDouble(current.node, target, event.uptimeMillis, downPosition)
                else -> target.onClick()
            }
        } else if (scrim != null && path.firstOrNull() === scrim &&
            !insidePopupContent(scrim, event.position)
        ) {
            scrim.modifier.elements().filterIsInstance<ModalElement>().firstOrNull()
                ?.takeIf { it.dismissOnClickOutside }
                ?.onDismissRequest?.invoke()
        }
    }

    private fun completeClickWithDouble(
        node: UiNode,
        target: ClickTarget,
        upTime: Long,
        downPosition: Offset,
    ) {
        val doubleTimeout = composition.viewConfiguration.doubleTapTimeoutMillis
        val previousTime = lastTapTime
        val previousNode = lastTapNode
        val previousPosition = lastTapPosition
        val doubleSlop = touchSlopFor(node) * 4f
        val isDouble = previousNode === node && previousTime != null && upTime - previousTime <= doubleTimeout &&
            (downPosition.x - previousPosition.x) * (downPosition.x - previousPosition.x) +
                (downPosition.y - previousPosition.y) * (downPosition.y - previousPosition.y) <=
                doubleSlop * doubleSlop
        if (isDouble) {
            resetTapState()
            cancelPendingClick()
            target.onDoubleClick?.invoke()
            return
        }
        if (pendingClickNode != null) flushPendingClick()
        cancelPendingClick()
        lastTapNode = node
        lastTapTime = upTime
        lastTapPosition = downPosition
        pendingClickNode = node
        val job = composition.pointerScope.launch {
            delay(doubleTimeout)
            if (pendingClickNode === node) {
                pendingClickNode = null
                pendingClickJob = null
                resetTapState()
                if (inScope(node)) node.clickTarget()?.takeIf { it.enabled }?.onClick?.invoke()
            }
        }
        pendingClickJob = job
    }

    private fun handleScroll(event: PointerEvent) {
        val track = pointers.getOrPut(event.pointerId) { PointerTrack() }
        val path = hitPath(event.position)
        if (event.isPreciseWheel) {
            handlePreciseScroll(event, path)
        } else {
            stopWheelScroll()
            var dx = event.scrollDeltaX
            val dy = event.scrollDelta
            if (dy != 0f && !scrollPath(path, dy, horizontal = false).matched && dx == 0f) {
                // A one-axis wheel can still move a standalone horizontal container.
                dx = dy
            }
            if (dx != 0f) scrollPath(path, dx, horizontal = true)
        }
        dispatchPointerInput(path, event, pressed = false, track)
    }

    private fun handlePreciseScroll(event: PointerEvent, path: List<UiNode>) {
        if (path.isEmpty()) return
        if (wheelPath.isNotEmpty() && hasWheelWork()) {
            // Scrolling moves lazy/clickable children under a stationary pointer.
            // Only a different scroll target should interrupt the active motion;
            // otherwise changing hovered items would cancel every animation.
            val stopVertical = wheelAxisY.hasMotion() &&
                !sameWheelScrollTargets(wheelPath, path, horizontal = false)
            val stopHorizontal = wheelAxisX.hasMotion() &&
                !sameWheelScrollTargets(wheelPath, path, horizontal = true)
            if (stopVertical) wheelAxisY.clear()
            if (stopHorizontal) wheelAxisX.clear()
            if ((stopVertical || stopHorizontal) && !hasWheelWork()) stopWheelScroll()
        }
        wheelPath = path
        var dx = event.scrollDeltaX.takeIf { it.isFinite() } ?: 0f
        var dy = event.scrollDelta.takeIf { it.isFinite() } ?: 0f
        if (dy != 0f && dx == 0f && !hasScrollElement(path, horizontal = false) &&
            hasScrollElement(path, horizontal = true)
        ) {
            // A one-axis wheel can still move a standalone horizontal container.
            dx = dy
            dy = 0f
        }
        if (dx != 0f) applyWheelInput(dx, event.uptimeMillis, horizontal = true)
        if (dy != 0f) applyWheelInput(dy, event.uptimeMillis, horizontal = false)
        if (hasWheelWork()) ensureWheelAnimation()
    }

    private fun wheelAxis(horizontal: Boolean): WheelAxisState =
        if (horizontal) wheelAxisX else wheelAxisY

    private fun applyWheelInput(delta: Float, uptimeMillis: Long, horizontal: Boolean) {
        val axis = wheelAxis(horizontal)
        val inputVelocity = recordWheelInputVelocity(axis, delta, uptimeMillis)
        val reanchor = axis.coasting || axis.released ||
            axis.idleSeconds >= WHEEL_ACTIVE_GRACE_SECONDS
        val retainedMomentum = abs(axis.speed) >= WHEEL_COAST_STOP_SPEED.toFloat()
        axis.inputPending = true
        axis.idleSeconds = 0.0
        if (reanchor) {
            axis.error = delta
            axis.coasting = false
            axis.released = false
            axis.hadVelocity = inputVelocity != 0f || retainedMomentum
        } else {
            axis.error += delta
            if (inputVelocity != 0f) axis.hadVelocity = true
        }
    }

    /**
     * Estimates precise wheel input velocity in pixels per second from event
     * timestamps. The first sample establishes a baseline; later samples blend
     * direction changes immediately and smooth same-direction jitter.
     */
    private fun recordWheelInputVelocity(
        axis: WheelAxisState,
        delta: Float,
        uptimeMillis: Long,
    ): Float {
        if (!delta.isFinite() || uptimeMillis <= 0L) {
            axis.resetInput()
            return 0f
        }
        val lastTime = axis.lastInputMillis
        if (lastTime == 0L || uptimeMillis < lastTime ||
            uptimeMillis - lastTime > WHEEL_INPUT_IDLE_MILLIS
        ) {
            axis.lastInputMillis = uptimeMillis
            axis.pendingInput = 0f
            axis.inputVelocity = 0f
            return 0f
        }
        val pending = axis.pendingInput + delta
        val elapsed = uptimeMillis - lastTime
        if (elapsed < WHEEL_INPUT_MIN_SAMPLE_MILLIS) {
            axis.pendingInput = pending
            return axis.inputVelocity
        }
        val instant = pending * 1000f / elapsed
        if (!instant.isFinite()) {
            axis.pendingInput = 0f
            axis.inputVelocity = 0f
            return 0f
        }
        val velocity = axis.inputVelocity
        val next = if (velocity == 0f || velocity * instant < 0f) {
            instant
        } else {
            velocity * (1f - WHEEL_INPUT_VELOCITY_BLEND) + instant * WHEEL_INPUT_VELOCITY_BLEND
        }
        axis.lastInputMillis = uptimeMillis
        axis.pendingInput = 0f
        axis.inputVelocity = next
        return next
    }

    private data class WheelScrollTarget(val node: UiNode, val ordinal: Int)

    private fun sameWheelScrollTargets(
        first: List<UiNode>,
        second: List<UiNode>,
        horizontal: Boolean,
    ): Boolean {
        val left = wheelScrollTargets(first, horizontal)
        val right = wheelScrollTargets(second, horizontal)
        if (left.size != right.size) return false
        for (i in left.indices) {
            if (left[i].node !== right[i].node || left[i].ordinal != right[i].ordinal) return false
        }
        return true
    }

    private fun wheelScrollTargets(path: List<UiNode>, horizontal: Boolean): List<WheelScrollTarget> {
        var targets: ArrayList<WheelScrollTarget>? = null
        for (node in path) {
            var ordinal = 0
            val elements = node.modifierElements
            for (i in elements.indices.reversed()) {
                val element = elements[i]
                if (element is ScrollElement && element.isHorizontal == horizontal) {
                    if (targets == null) targets = ArrayList()
                    targets.add(WheelScrollTarget(node, ordinal++))
                }
            }
        }
        return targets ?: emptyList()
    }

    private fun hasScrollElement(path: List<UiNode>, horizontal: Boolean): Boolean {
        for (node in path) {
            for (element in node.modifierElements) {
                if (element is ScrollElement && element.isHorizontal == horizontal) return true
            }
        }
        return false
    }

    private fun hasWheelWork(): Boolean = wheelAxisX.hasWork() || wheelAxisY.hasWork()

    private fun stopWheelScroll() {
        val job = wheelJob
        wheelJob = null
        job?.cancel()
        wheelPath = emptyList()
        wheelAxisX.clear()
        wheelAxisY.clear()
    }

    private fun ensureWheelAnimation() {
        if (wheelJob?.isActive == true) return
        var started: Job? = null
        started = composition.pointerScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                var previousTime = 0L
                while (hasWheelWork()) {
                    val now = withFrameNanos { it }
                    if (previousTime != 0L && now <= previousTime) continue
                    val dt = if (previousTime == 0L) {
                        (composition.frameIntervalNanos.coerceIn(1_000_000L, 100_000_000L) / 1_000_000_000.0)
                    } else {
                        ((now - previousTime) / 1_000_000_000.0).coerceAtMost(0.1)
                    }
                    previousTime = now
                    if (dt > 0.0) {
                        stepWheelAxis(dt, wheelAxisX, horizontal = true)
                        stepWheelAxis(dt, wheelAxisY, horizontal = false)
                    }
                }
            } finally {
                if (wheelJob === started) wheelJob = null
            }
        }
        wheelJob = started
    }

    /**
     * Advances the continuous scroll controller for one axis.
     *
     * Input velocity is fed forward through a low-pass velocity stage so motion
     * stays continuous between irregular event samples. Pending distance is
     * corrected with the same stage instead of jumping per event. When input
     * stops, the velocity coasts under exponential friction rather than snapping
     * to a separately timed fling, so velocity never dips and jumps.
     */
    private fun stepWheelAxis(dt: Double, axis: WheelAxisState, horizontal: Boolean) {
        if (!axis.hasWork()) return
        if (axis.inputPending) {
            axis.inputPending = false
            axis.idleSeconds = 0.0
        } else {
            axis.idleSeconds += dt
        }
        if (!axis.released && !axis.coasting && axis.idleSeconds >= WHEEL_ACTIVE_GRACE_SECONDS) {
            axis.released = true
            val hadVelocity = axis.hadVelocity
            axis.resetInput()
            if (hadVelocity) axis.coasting = true
        }

        if (axis.coasting) {
            val stopSpeed = WHEEL_COAST_STOP_SPEED.toFloat()
            if (abs(axis.speed) < stopSpeed) {
                finishWheelCoast(axis)
                return
            }
            val decay = exp(-dt / WHEEL_COAST_TIME)
            val step = (axis.speed * WHEEL_COAST_TIME * (1.0 - decay)).toFloat()
            axis.speed = (axis.speed * decay).toFloat()
            if (step != 0f && !applyWheelStep(axis, step, horizontal)) return
            if (abs(axis.speed) < stopSpeed) finishWheelCoast(axis)
            return
        }

        val correction = if (axis.error != 0f &&
            (axis.inputVelocity == 0f || axis.error * axis.inputVelocity > 0f)
        ) {
            (axis.error / WHEEL_CORRECTION_TIME).toFloat()
        } else {
            0f
        }
        val desired = axis.inputVelocity + correction
        val alpha = (1.0 - exp(-dt / WHEEL_SPEED_SMOOTH_TIME)).toFloat()
        var speed = axis.speed + (desired - axis.speed) * alpha
        val step: Float
        if (axis.inputVelocity == 0f) {
            if (axis.error > 0f) {
                if (speed < 0f) speed = 0f
                step = minOf((speed * dt).toFloat(), axis.error)
            } else if (axis.error < 0f) {
                if (speed > 0f) speed = 0f
                step = maxOf((speed * dt).toFloat(), axis.error)
            } else {
                speed = 0f
                step = 0f
            }
        } else {
            step = (speed * dt).toFloat()
        }
        axis.speed = speed
        if (step != 0f && !applyWheelStep(axis, step, horizontal)) return
        if (axis.inputVelocity == 0f && !axis.hadVelocity &&
            abs(axis.error) <= WHEEL_CLEAR_DISTANCE
        ) {
            axis.clear()
        }
    }

    private fun applyWheelStep(axis: WheelAxisState, step: Float, horizontal: Boolean): Boolean {
        val result = scrollPath(wheelPath, step, horizontal)
        val tolerance = maxOf(0.05f, abs(step) * 0.01f)
        if (!result.matched || abs(result.consumed - step) > tolerance) {
            axis.clear()
            return false
        }
        axis.error -= step
        return true
    }

    private fun finishWheelCoast(axis: WheelAxisState) {
        val speed = axis.speed
        val remaining = axis.error
        val needsFinish = abs(remaining) > WHEEL_CLEAR_DISTANCE &&
            (speed == 0f || remaining * speed > 0f)
        axis.speed = 0f
        axis.coasting = false
        axis.hadVelocity = false
        axis.inputVelocity = 0f
        if (!needsFinish) {
            axis.clear()
        } else {
            axis.released = true
        }
    }

    private data class ScrollPathResult(val matched: Boolean, val consumed: Float)

    private fun scrollPath(path: List<UiNode>, delta: Float, horizontal: Boolean): ScrollPathResult {
        fun axis(value: Float): Offset = if (horizontal) Offset(value, 0f) else Offset(0f, value)
        fun Offset.axisValue(): Float = if (horizontal) x else y

        val connections = path.flatMap { node ->
            node.modifier.elements().filterIsInstance<NestedScrollElement>().map { it.connection }
        }
        var remaining = delta
        var preConsumed = 0f
        for (connection in connections) {
            val consumed = connection.onPreScroll(axis(remaining), NestedScrollSource.Wheel).axisValue()
            if (consumed != 0f) {
                remaining -= consumed
                preConsumed += consumed
            }
            if (remaining == 0f) break
        }
        if (remaining == 0f) return ScrollPathResult(matched = true, consumed = delta)

        var matched = false
        var scrollConsumed = 0f
        for (node in path) {
            val elements = node.modifier.elements()
            for (i in elements.indices.reversed()) {
                val element = elements[i]
                if (element !is ScrollElement || element.isHorizontal != horizontal) continue
                matched = true
                val reverse = horizontal && element.horizontalReverse
                val amount = if (reverse) -remaining else remaining
                val consumed = element.scrollByConsuming(amount)
                val logicalConsumed = if (reverse) -consumed else consumed
                remaining -= logicalConsumed
                scrollConsumed += logicalConsumed
                if (remaining == 0f) break
            }
            if (remaining == 0f) break
        }
        if (connections.isNotEmpty()) {
            val available = axis(remaining)
            val consumed = axis(scrollConsumed)
            for (connection in connections.asReversed()) {
                connection.onPostScroll(consumed, available, NestedScrollSource.Wheel)
            }
        }
        return ScrollPathResult(matched || preConsumed != 0f, delta - remaining)
    }

    private fun snapshotPointerBounds(path: List<UiNode>): Map<UiNode, List<Rect>> {
        var snapshot: HashMap<UiNode, List<Rect>>? = null
        for (node in path) {
            var bounds: MutableList<Rect>? = null
            for (handler in node.modifierElements) {
                if (handler is PointerInputElement || handler is SuspendPointerInputElement) {
                    if (bounds == null) bounds = ArrayList()
                    bounds.add(node.boundsAt(handler))
                }
            }
            if (bounds != null) {
                if (snapshot == null) snapshot = HashMap()
                snapshot[node] = bounds
            }
        }
        return snapshot ?: emptyMap()
    }

    private class PointerDispatchTarget(
        val node: UiNode,
        val runtime: PointerInputRuntime?,
        val syncHandler: ((PointerInputChange) -> Unit)?,
        val changes: List<PointerInputChange>,
    )

    private fun dispatchPointerInput(
        path: List<UiNode>,
        event: PointerEvent,
        pressed: Boolean,
        track: PointerTrack,
        boundsSnapshot: Map<UiNode, List<Rect>> = track.capturedBounds,
    ): UiNode? {
        if (path.isEmpty()) return null
        val previous = track.lastPosition
        val previousPressed = when (event.type) {
            PointerEventType.Press -> false
            PointerEventType.Release -> true
            else -> pressed
        }
        val consumption = HashMap<Int, PointerConsumption>()
        val includeOthers = event.type == PointerEventType.Press ||
            event.type == PointerEventType.Release ||
            event.type == PointerEventType.Scroll || pressed
        val otherEntries = if (includeOthers) {
            pointers.entries
                .filter { (id, other) -> id != event.pointerId && other.capturedPath.isNotEmpty() }
                .sortedBy { it.key }
        } else {
            emptyList()
        }
        val groups = ArrayList<Pair<UiNode, ArrayList<PointerDispatchTarget>>>(path.size)
        for (node in path) {
            val targets = ArrayList<PointerDispatchTarget>()
            var pointerOrdinal = 0
            for (handler in node.modifierElements) {
                when (handler) {
                    is PointerInputElement -> {
                        val bounds = boundsSnapshot[node]?.getOrNull(pointerOrdinal) ?: node.boundsAt(handler)
                        pointerOrdinal++
                        val changes = buildPointerChanges(
                            node, bounds, pointerOrdinal - 1, event, pressed, track,
                            previous, previousPressed, otherEntries, consumption, handler,
                        )
                        targets.add(PointerDispatchTarget(node, null, handler.handler, changes))
                    }
                    is SuspendPointerInputElement -> {
                        val runtime = ensureRuntime(node, handler)
                        val bounds = boundsSnapshot[node]?.getOrNull(pointerOrdinal) ?: node.boundsAt(handler)
                        pointerOrdinal++
                        runtime.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
                        val changes = buildPointerChanges(
                            node, bounds, pointerOrdinal - 1, event, pressed, track,
                            previous, previousPressed, otherEntries, consumption, handler,
                        )
                        targets.add(PointerDispatchTarget(node, runtime, null, changes))
                    }
                }
            }
            if (targets.isNotEmpty()) groups.add(node to targets)
        }
        if (groups.isEmpty()) return null

        var firstConsumer: UiNode? = null
        for (pass in PointerEventPass.values()) {
            val ordered = if (pass == PointerEventPass.Main) groups else groups.asReversed()
            var stopPass = false
            for ((_, targets) in ordered) {
                if (stopPass) break
                for (target in targets) {
                    if (pass != PointerEventPass.Main && target.runtime == null) continue
                    val consumedBefore = target.changes.any { it.isConsumed }
                    if (target.runtime == null) {
                        target.syncHandler?.invoke(target.changes.first())
                    } else {
                        target.runtime.sendPass(
                            PointerInputEvent(
                                changes = target.changes,
                                type = event.type,
                                button = event.button,
                                uptimeMillis = event.uptimeMillis,
                                pass = pass,
                            ),
                            pass,
                        )
                    }
                    val consumedNow = target.changes.any { it.isConsumed }
                    if (!consumedBefore && consumedNow) {
                        if (firstConsumer == null) firstConsumer = target.node
                        // Match PointerInputElement dispatch semantics: once a
                        // handler claims the event, later handlers in the same
                        // pass do not receive it. Later passes still deliver the
                        // consumed state so handlers can observe it.
                        stopPass = true
                        break
                    }
                }
            }
        }
        return firstConsumer
    }

    private fun buildPointerChanges(
        node: UiNode,
        bounds: Rect,
        ordinal: Int,
        event: PointerEvent,
        pressed: Boolean,
        track: PointerTrack,
        previous: Offset,
        previousPressed: Boolean,
        otherEntries: List<Map.Entry<Int, PointerTrack>>,
        consumption: MutableMap<Int, PointerConsumption>,
        handler: ModifierElement,
    ): List<PointerInputChange> {
        val size = IntSize(bounds.width.toInt(), bounds.height.toInt())
        val result = ArrayList<PointerInputChange>(1 + otherEntries.size)
        val currentConsumption = consumption.getOrPut(event.pointerId) { PointerConsumption() }
        result.add(
            PointerInputChange(
                position = event.position,
                previousPosition = previous,
                pressed = pressed,
                type = event.type,
                size = size,
                localPosition = event.position - bounds.topLeft,
                uptimeMillis = event.uptimeMillis,
                coroutineScope = composition.pointerScope,
                id = event.pointerId,
                previousPressed = previousPressed,
                pointerType = event.pointerType,
                localPreviousPosition = previous - bounds.topLeft,
                button = event.button,
                pressure = event.pressure,
                isPrimary = event.isPrimary,
            ).also { it.consumption = currentConsumption },
        )
        for ((id, other) in otherEntries) {
            if (!other.capturedPath.contains(node)) continue
            val otherBounds = other.capturedBounds[node]?.getOrNull(ordinal) ?: node.boundsAt(handler)
            val otherSize = IntSize(otherBounds.width.toInt(), otherBounds.height.toInt())
            val position = other.lastPosition
            val otherConsumption = consumption.getOrPut(id) { PointerConsumption() }
            result.add(
                PointerInputChange(
                    position = position,
                    previousPosition = position,
                    pressed = true,
                    type = PointerEventType.Move,
                    size = otherSize,
                    localPosition = position - otherBounds.topLeft,
                    uptimeMillis = event.uptimeMillis,
                    coroutineScope = composition.pointerScope,
                    id = id,
                    previousPressed = true,
                    pointerType = other.lastPointerType,
                    localPreviousPosition = position - otherBounds.topLeft,
                    button = other.lastButton,
                    pressure = other.lastPressure,
                    isPrimary = other.lastIsPrimary,
                ).also { it.consumption = otherConsumption },
            )
        }
        return result
    }

    private fun ensureRuntime(node: UiNode, element: SuspendPointerInputElement): PointerInputRuntime {
        val existing = pointerRuntimes[node]
        val exact = existing?.firstOrNull { it.element === element }
        if (exact != null) return exact
        node.pointerInputElements?.let { reconcileNodeRuntimes(node, it) }
        val reconciled = pointerRuntimes[node]?.firstOrNull { it.element === element }
            ?: pointerRuntimes[node]?.firstOrNull { it.element.sameKeys(element) }
        if (reconciled != null) {
            if (reconciled.element !== element) {
                reconciled.element.transferStateTo(element)
                reconciled.viewConfiguration = element.viewConfiguration
            }
            return reconciled
        }
        val runtime = PointerInputRuntime(node, element)
        val bounds = node.boundsAt(element)
        runtime.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
        runtime.start(composition.pointerScope)
        pointerRuntimes.getOrPut(node) { ArrayList() }.add(runtime)
        return runtime
    }

    private fun reconcilePointerRuntimes() {
        val stale = pointerRuntimes.entries.iterator()
        while (stale.hasNext()) {
            val entry = stale.next()
            val node = entry.key
            if (node.pointerInputElements == null || !inScope(node)) {
                val runtimes = entry.value
                stale.remove()
                runtimes.forEach { it.cancel() }
            }
        }
        for (node in pointerInputNodes) {
            val elements = node.pointerInputElements ?: continue
            if (!inScope(node)) {
                pointerRuntimes.remove(node)?.forEach { it.cancel() }
                continue
            }
            reconcileNodeRuntimes(node, elements)
        }
    }

    private fun reconcileNodeRuntimes(node: UiNode, elements: List<SuspendPointerInputElement>) {
        val existing = pointerRuntimes[node]
        if (elements.size == 1 && existing?.size == 1) {
            val element = elements[0]
            val runtime = existing[0]
            if (runtime.element.sameKeys(element)) {
                if (runtime.element !== element) {
                    runtime.element.transferStateTo(element)
                    runtime.viewConfiguration = element.viewConfiguration
                }
                val bounds = node.boundsAt(element)
                runtime.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
                return
            }
            runtime.cancel()
            val replacement = PointerInputRuntime(node, element)
            val bounds = node.boundsAt(element)
            replacement.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
            replacement.start(composition.pointerScope)
            existing[0] = replacement
            return
        }
        val available = existing ?: ArrayList()
        val next = ArrayList<PointerInputRuntime>(elements.size)
        for (element in elements) {
            var index = -1
            for (i in available.indices) {
                if (available[i].element.sameKeys(element)) {
                    index = i
                    break
                }
            }
            if (index >= 0) {
                val runtime = available.removeAt(index)
                if (runtime.element !== element) {
                    runtime.element.transferStateTo(element)
                    runtime.viewConfiguration = element.viewConfiguration
                }
                val bounds = node.boundsAt(element)
                runtime.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
                next.add(runtime)
            } else {
                val runtime = PointerInputRuntime(node, element)
                val bounds = node.boundsAt(element)
                runtime.updateSize(IntSize(bounds.width.toInt(), bounds.height.toInt()))
                runtime.start(composition.pointerScope)
                next.add(runtime)
            }
        }
        available.forEach { it.cancel() }
        pointerRuntimes[node] = next
    }

    private fun updateHover(position: Offset) {
        val path = hitPath(position)
        hoveredPath = path
        var icon: PointerIcon? = null
        for (node in path) {
            val element = node.modifierElements.lastOrNull { it is PointerHoverIconElement }
                as? PointerHoverIconElement
                ?: continue
            if (element.overrideDescendants || icon == null) icon = element.icon
        }
        hoveredPointerIcon = icon
        val nowHovered = LinkedHashSet<UiNode>()
        for (node in path) {
            val hoverable = node.hoverableElements?.firstOrNull { it.enabled }
            if (hoverable != null) nowHovered.add(node)
        }
        for (node in hoveredNodes) {
            if (node !in nowHovered) {
                node.modifier.elements().filterIsInstance<HoverableElement>()
                    .firstOrNull()?.interactionSource?.setHovered(false)
            }
        }
        for (node in nowHovered) {
            if (node !in hoveredNodes) {
                node.modifier.elements().filterIsInstance<HoverableElement>()
                    .firstOrNull()?.interactionSource?.setHovered(true)
            }
        }
        hoveredNodes.clear()
        hoveredNodes.addAll(nowHovered)
    }

    private fun hitPath(position: Offset): List<UiNode> {
        val viewport = inputRoot.visibleBounds()
        if (!viewport.contains(position)) return emptyList()
        val path = ArrayList<UiNode>(4)
        fun visit(node: UiNode, clip: Rect, toLocal: Matrix): Boolean {
            if (node.placedFrame != composition.layoutFrame) return false
            val local = toLocal.map(position)
            val childClip = node.contentClip(clip)
            val inverseLayer = node.hitLayerTransform().inverted()
            val contentPoint = if (inverseLayer == null) local else inverseLayer.map(local)
            val contentToLocal = if (inverseLayer == null) toLocal else inverseLayer * toLocal
            if (childClip.contains(local)) {
                if (node === composition.root && composition.overlayRoot.children.isNotEmpty()) {
                    if (visit(composition.overlayRoot, childClip, toLocal)) {
                        if (node.isInteractive() && node.componentBounds(clip).contains(contentPoint)) path.add(node)
                        return true
                    }
                }
                val children = node.children
                var hasZIndex = false
                for (child in children) {
                    if (child.zIndex != 0f) {
                        hasZIndex = true
                        break
                    }
                }
                val ordered = if (hasZIndex) {
                    children.withIndex()
                        .sortedWith(compareBy<IndexedValue<UiNode>> { it.value.zIndex }
                            .thenBy { it.index })
                        .map { it.value }
                } else {
                    children
                }
                for (index in ordered.indices.reversed()) {
                    if (visit(ordered[index], childClip, contentToLocal)) {
                        if (node.isInteractive() && node.componentBounds(clip).contains(contentPoint)) path.add(node)
                        return true
                    }
                }
            }
            if (node.isInteractive() && node.componentBounds(clip).contains(contentPoint)) {
                path.add(node)
                return true
            }
            return false
        }
        visit(inputRoot, viewport, Matrix.Identity)
        return path
    }

    /**
     * Layer transforms affect painting and pointer coordinates alike. Mirrors
     * the transform order used by [drawModifiers] without touching layout
     * bounds, so hit testing follows translated, scaled and rotated layers.
     */
    private fun UiNode.hitLayerTransform(): Matrix {
        var transform = Matrix.Identity
        for (element in modifierElements) {
            val layer = when (element) {
                is GraphicsLayerElement -> {
                    val scope = element.resolveScope(density)
                    val hasTransform = scope.scaleX != 1f || scope.scaleY != 1f ||
                        scope.rotationX != 0f || scope.rotationY != 0f ||
                        scope.rotationZ != 0f || scope.translationX != 0f || scope.translationY != 0f
                    if (!hasTransform) {
                        null
                    } else {
                        val pivot = Offset(
                            bounds.left + bounds.width * scope.transformOrigin.pivotFractionX,
                            bounds.top + bounds.height * scope.transformOrigin.pivotFractionY,
                        )
                        val rotationX = cos(scope.rotationX * PI.toFloat() / 180f)
                        val rotationY = cos(scope.rotationY * PI.toFloat() / 180f)
                        Matrix.translation(scope.translationX, scope.translationY) *
                            Matrix.scaleAroundPivot(rotationY, rotationX, pivot) *
                            Matrix.rotationAroundPivot(scope.rotationZ, pivot) *
                            Matrix.scaleAroundPivot(scope.scaleX, scope.scaleY, pivot)
                    }
                }
                is ScaleElement -> {
                    if (element.scaleX == 1f && element.scaleY == 1f) {
                        null
                    } else {
                        val center = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
                        Matrix.scaleAroundPivot(element.scaleX, element.scaleY, center)
                    }
                }
                is RotateElement -> {
                    if (element.degrees == 0f) {
                        null
                    } else {
                        val center = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
                        Matrix.rotationAroundPivot(element.degrees, center)
                    }
                }
                else -> null
            }
            if (layer != null && !layer.isIdentity) transform = transform * layer
        }
        return transform
    }

    private fun notifyFocusObservers() {
        val stale = focusObservers.entries.iterator()
        while (stale.hasNext()) {
            val node = stale.next().key
            if (node.focusChangedElements == null || !inScope(node)) stale.remove()
        }
        for (node in focusChangedNodes) {
            val elements = node.focusChangedElements ?: continue
            if (!inScope(node)) continue
            val state = FocusState(node)
            if (focusObservers[node] != state) {
                focusObservers[node] = state
                for (index in elements.indices) elements[index].onFocusChanged(state)
            }
        }
    }
}

private fun insidePopupContent(root: UiNode, position: Offset): Boolean {
    fun visit(node: UiNode): Boolean {
        if (node.placedFrame != node.composition.layoutFrame) return false
        if (node.modifierElements.any { it is PopupContentElement } && node.visibleBounds().contains(position)) {
            return true
        }
        for (child in node.children) if (visit(child)) return true
        return false
    }
    return visit(root)
}

internal fun UiNode.clickableElement(): ClickableElement? =
    modifierElements.firstNotNullOfOrNull { it as? ClickableElement }

internal fun UiNode.clickTarget(): ClickTarget? {
    for (element in modifierElements) {
        when (element) {
            is ClickableElement -> return ClickTarget(
                node = this,
                enabled = element.enabled,
                interactionSource = element.interactionSource,
                indication = element.indication,
                onClick = element.onClick,
                role = element.role,
                onClickLabel = element.onClickLabel,
            )
            is CombinedClickableElement -> return ClickTarget(
                node = this,
                enabled = element.enabled,
                interactionSource = element.interactionSource,
                indication = element.indication,
                onClick = element.onClick,
                onLongClick = element.onLongClick,
                onDoubleClick = element.onDoubleClick,
                role = element.role,
                onClickLabel = element.onClickLabel,
            )
            is SelectableElement -> return ClickTarget(
                node = this,
                enabled = element.enabled,
                interactionSource = element.interactionSource,
                indication = element.indication,
                onClick = element.onClick,
                role = element.role,
                selected = element.selected,
            )
            is ToggleableElement -> return ClickTarget(
                node = this,
                enabled = element.enabled,
                interactionSource = element.interactionSource,
                indication = element.indication,
                onClick = { element.onValueChange(!element.value) },
                role = element.role,
                toggleableState = element.value,
            )
        }
    }
    return null
}

internal fun UiNode.clickElementSemantics(): SemanticsProperties? {
    val element = modifierElements.firstOrNull {
        it is ClickableElement || it is CombinedClickableElement || it is SelectableElement || it is ToggleableElement
    } ?: return null
    return when (element) {
        is ClickableElement -> SemanticsProperties(
            role = element.role ?: SemanticsRole.Button,
            disabled = !element.enabled,
        )
        is CombinedClickableElement -> SemanticsProperties(
            role = element.role ?: SemanticsRole.Button,
            disabled = !element.enabled,
            onLongClick = element.onLongClick,
        )
        is SelectableElement -> SemanticsProperties(
            role = element.role,
            selected = element.selected,
            disabled = !element.enabled,
        )
        is ToggleableElement -> SemanticsProperties(
            role = element.role,
            toggleableState = element.value,
            disabled = !element.enabled,
        )
        else -> null
    }
}

internal fun UiNode.focusableElement(): FocusableElement? =
    modifierElements.firstNotNullOfOrNull { (it as? FocusableElement)?.takeIf { focus -> focus.enabled } }


internal fun UiNode.visibleBounds(): Rect = componentBounds(ancestorClip())

internal fun BasicTextFieldNode.editorBounds(clipped: Boolean): Rect {
    var surface: UiNode? = this
    while (surface != null) {
        if (TextFieldContainerElement in surface.modifierElements) {
            val area = surface.boundsAt(TextFieldContainerElement)
            return if (clipped) area.intersect(surface.ancestorClip()) else area
        }
        surface = surface.parent
    }
    return if (clipped) visibleBounds() else bounds
}

private fun UiNode.ancestorClip(): Rect {
    var clip = composition.root.bounds
    var ancestor = parent
    while (ancestor != null && !clip.isEmpty) {
        if (ancestor.placedFrame != composition.layoutFrame) return Rect.Empty
        clip = ancestor.contentClip(clip)
        ancestor = ancestor.parent
    }
    return clip
}

internal fun UiNode.boundsAt(target: ModifierElement): Rect {
    var area = bounds
    for ((index, element) in modifierElements.withIndex()) {
        if (element === target) break
        if (element is LayoutModifier) area = innerBounds(index) ?: return Rect.Empty
    }
    return area
}

/** Descendants may extend outside a layout box until an explicit clip restricts them. */
internal fun UiNode.contentClip(incoming: Rect): Rect =
    if (clipsContent) clippedBounds(incoming, forChildren = true) else incoming

internal fun UiNode.componentBounds(incoming: Rect): Rect = clippedBounds(incoming, forChildren = false)

private fun UiNode.clippedBounds(incoming: Rect, forChildren: Boolean): Rect {
    var area = bounds
    var clip = incoming
    // A caller can name a control outside its offset; the clickable modifier defines its action area.
    val target = if (forChildren) null else clickableElement() ?: modifierElements.firstOrNull {
        it is FocusableElement || it is PointerInputElement || it is ScrollElement || it is ModalElement ||
            it is HoverableElement || it is SemanticsElement || it is DynamicSemanticsElement ||
            it is SuspendPointerInputElement ||
            it is CombinedClickableElement || it is SelectableElement || it is ToggleableElement ||
            it is FocusPropertiesElement || it is OnFocusChangedElement || it is FocusGroupElement ||
            it is FocusRestorerElement || it is ClearAndSetSemanticsElement ||
            (this is BasicTextFieldNode && it is PaddingElement)
    }
    for ((index, element) in modifierElements.withIndex()) {
        if (element === target) break
        when (element) {
            is LayoutModifier -> area = innerBounds(index) ?: return Rect.Empty
            is ClipToBoundsElement -> clip = clip.intersect(area)
            is ClipElement -> {
                val outline = element.shape.createOutline(area.size, layoutDirection, density)
                clip = clip.intersect(outline.bounds.translate(area.left, area.top))
            }
        }
    }
    return if (forChildren) clip else area.intersect(clip)
}

internal fun UiNode.explicitSemantics(): SemanticsProperties? {
    var result: SemanticsProperties? = null
    for (element in modifierElements) {
        when (element) {
            is ClearAndSetSemanticsElement -> return element.properties
            is SemanticsElement -> result = mergeSemanticsProperties(result, element.properties)
            is DynamicSemanticsElement -> result = mergeSemanticsProperties(result, element.provider())
        }
    }
    return result
}

internal fun UiNode.isFocusTarget(): Boolean {
    val props = explicitSemantics()
    val click = clickTarget()
    if (props?.disabled == true || click?.enabled == false || this is BasicTextFieldNode && !enabled) return false
    if (!canFocusByProperties()) return false
    val focusable = modifier.elements().filterIsInstance<FocusableElement>().firstOrNull()
    return focusable?.enabled ?: (click != null || props?.onClick != null)
}

internal fun UiNode.activate(): Boolean {
    if (!composition.inputDispatcher.inScope(this) || visibleBounds().isEmpty) return false
    val props = explicitSemantics()
    val click = clickTarget()
    if (props?.disabled == true || click?.enabled == false) return false
    val action = props?.onClick ?: click?.onClick ?: return false
    action()
    return true
}
