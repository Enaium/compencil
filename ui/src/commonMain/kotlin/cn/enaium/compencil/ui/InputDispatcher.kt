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
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Rect

internal class PressedState(
    val node: UiNode,
    val source: MutableInteractionSource,
)

internal class InputDispatcher(
    private val composition: UiComposition,
) {

    var focusedNode: UiNode? = null
        private set

    private var focusSource: MutableInteractionSource? = null

    private var pressed: PressedState? = null

    private var capturedPath: List<UiNode> = emptyList()
    private var scrimPress: UiNode? = null
    private val placedModals = ArrayList<UiNode>()
    private data class ModalFocus(val node: UiNode, val previous: UiNode?)
    private val modals = ArrayList<ModalFocus>()
    val inputRoot: UiNode get() = modals.lastOrNull()?.node ?: composition.root

    private var restoreModalFocus = false

    fun invalidateFocus(node: UiNode) {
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
        if (changed || capturedPath.any { !inScope(it) }) clearPress()
        hoveredNodes.removeAll { node ->
            if (inScope(node)) false else {
                node.modifier.elements().filterIsInstance<HoverableElement>().forEach { it.interactionSource.setHovered(false) }
                true
            }
        }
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

    private fun canFocus(node: UiNode): Boolean = inScope(node) && !node.visibleBounds().isEmpty &&
        (node.isFocusTarget() || node === inputRoot && modals.isNotEmpty())

    private fun clearPress() {
        pressed?.source?.setPressed(false)
        pressed = null
        scrimPress = null
        capturedPath = emptyList()
    }

    private var lastPointerPosition: Offset = Offset.Zero

    private val hoveredNodes = LinkedHashSet<UiNode>()

    fun pointerEvent(event: PointerEvent) {
        when (event.type) {
            PointerEventType.Press -> handlePress(event)
            PointerEventType.Move -> handleMove(event)
            PointerEventType.Release -> handleRelease(event)
            PointerEventType.Scroll -> handleScroll(event)
            PointerEventType.Enter, PointerEventType.Exit -> Unit
        }
        lastPointerPosition = event.position
    }

    fun keyEvent(event: KeyEvent): Boolean {
        if (event.key == Key.Tab && event.isPressed) {
            moveFocus(forward = !event.isShiftPressed)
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
        if (focused != null && event.isPressed && (event.key == Key.Enter || event.key == Key.Space)) {
            return focused.activate()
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
        if (node != null && !canFocus(node)) return
        val previous = focusedNode
        if (previous === node) return
        (previous as? BasicTextFieldNode)?.applyFocus(false)
        focusedNode = node
        (node as? BasicTextFieldNode)?.applyFocus(true)
        updateFocusSource(node)
    }

    private fun updateFocusSource(node: UiNode?) {
        val next = node?.focusableElement()?.interactionSource ?: node?.clickableElement()?.interactionSource
        if (next === focusSource) return
        focusSource?.setFocused(false)
        focusSource = next
        next?.setFocused(true)
    }

    fun moveFocus(forward: Boolean) {
        val order = focusOrder()
        if (order.isEmpty()) return
        val current = focusedNode
        val index = order.indexOf(current)
        val next = when {
            index < 0 -> if (forward) 0 else order.lastIndex
            forward -> (index + 1) % order.size
            else -> (index - 1 + order.size) % order.size
        }
        focus(order[next])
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

    private fun handlePress(event: PointerEvent) {
        clearPress()
        val path = hitPath(event.position)
        lastPointerPosition = event.position
        val target = path.firstOrNull { it.isFocusTarget() }
        if (target != null || modals.isEmpty()) focus(target)
        if (event.button == PointerButton.Primary && target is BasicTextFieldNode) target.selectAt(event.position, extend = false)
        capturedPath = path
        val consumer = dispatchPointerInput(path, event, pressed = true)
        if (event.button != PointerButton.Primary) return
        val clickableNode = path.firstOrNull { it.clickableElement() != null }
        val clickable = clickableNode?.clickableElement()
        if (clickableNode != null && clickable != null && clickable.enabled &&
            (consumer == null || path.indexOf(clickableNode) <= path.indexOf(consumer))) {
            clickable.interactionSource.setPressed(true)
            pressed = PressedState(clickableNode, clickable.interactionSource)
        }
        if (modals.isNotEmpty() && path.firstOrNull() === inputRoot &&
            !insidePopupContent(inputRoot, event.position)
        ) {
            scrimPress = inputRoot
        }
    }

    private fun handleMove(event: PointerEvent) {
        if (capturedPath.isNotEmpty()) {
            val consumer = dispatchPointerInput(capturedPath, event, pressed = true)
            if (consumer != null) {
                val index = capturedPath.indexOf(consumer)
                if (index > 0) capturedPath = capturedPath.drop(index)
                pressed?.source?.setPressed(false)
                pressed = null
                scrimPress = null
            } else if (pressed == null) {
                val editor = capturedPath.firstOrNull { it.isFocusTarget() } as? BasicTextFieldNode
                if (editor === focusedNode) editor?.selectAt(event.position, extend = true)
            }
        } else {
            updateHover(event.position)
            dispatchPointerInput(hitPath(event.position), event, pressed = false)
        }
    }

    private fun handleRelease(event: PointerEvent) {
        val path = hitPath(event.position)
        val current = pressed
        val scrim = scrimPress
        val delivery = capturedPath
        clearPress()
        dispatchPointerInput(delivery, event, pressed = false)
        if (current != null && current.node in path && inScope(current.node)) {
            current.node.clickableElement()?.takeIf { it.enabled }?.onClick?.invoke()
        } else if (scrim != null && path.firstOrNull() === scrim &&
            !insidePopupContent(scrim, event.position)
        ) {
            scrim.modifier.elements().filterIsInstance<ModalElement>().firstOrNull()
                ?.takeIf { it.dismissOnClickOutside }
                ?.onDismissRequest?.invoke()
        }
    }

    private fun handleScroll(event: PointerEvent) {
        val path = hitPath(event.position)
        var dx = event.scrollDeltaX
        val dy = event.scrollDelta
        if (dy != 0f && !scrollPath(path, dy, horizontal = false) && dx == 0f) {
            // A one-axis wheel can still move a standalone horizontal container.
            dx = dy
        }
        if (dx != 0f) scrollPath(path, dx, horizontal = true)
        dispatchPointerInput(path, event, pressed = false)
    }

    private fun scrollPath(path: List<UiNode>, delta: Float, horizontal: Boolean): Boolean {
        var remaining = delta
        var matched = false
        for (node in path) {
            val elements = node.modifier.elements()
            for (i in elements.indices.reversed()) {
                val element = elements[i]
                if (element !is ScrollElement || element.isHorizontal != horizontal) continue
                matched = true
                val reverse = horizontal && element.horizontalReverse
                val amount = if (reverse) -remaining else remaining
                val consumed = element.scrollByConsuming(amount)
                remaining -= if (reverse) -consumed else consumed
                if (remaining == 0f) return true
            }
        }
        return matched
    }

    private fun dispatchPointerInput(path: List<UiNode>, event: PointerEvent, pressed: Boolean): UiNode? {
        val previous = lastPointerPosition
        for (node in path) {
            for (handler in node.modifierElements) {
                if (handler !is PointerInputElement) continue
                val bounds = node.boundsAt(handler)
                val change = PointerInputChange(
                    position = event.position,
                    previousPosition = previous,
                    pressed = pressed,
                    type = event.type,
                    size = IntSize(bounds.width.toInt(), bounds.height.toInt()),
                    localPosition = event.position - bounds.topLeft,
                    uptimeMillis = event.uptimeMillis,
                    coroutineScope = composition.pointerScope,
                )
                handler.handler(change)
                if (change.consumed) return node
            }
        }
        return null
    }

    private fun updateHover(position: Offset) {
        val path = hitPath(position)
        val nowHovered = LinkedHashSet<UiNode>()
        for (node in path) {
            val hoverable = node.modifier.elements().filterIsInstance<HoverableElement>()
                .firstOrNull { it.enabled }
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
        fun visit(node: UiNode, clip: Rect): Boolean {
            if (node.placedFrame != composition.layoutFrame) return false
            val childClip = node.contentClip(clip)
            if (childClip.contains(position)) {
                if (node === composition.root && composition.overlayRoot.children.isNotEmpty()) {
                    if (visit(composition.overlayRoot, childClip)) {
                        if (node.isInteractive() && node.componentBounds(clip).contains(position)) path.add(node)
                        return true
                    }
                }
                for (index in node.children.indices.reversed()) {
                    if (visit(node.children[index], childClip)) {
                        if (node.isInteractive() && node.componentBounds(clip).contains(position)) path.add(node)
                        return true
                    }
                }
            }
            if (node.isInteractive() && node.componentBounds(clip).contains(position)) {
                path.add(node)
                return true
            }
            return false
        }
        visit(inputRoot, viewport)
        return path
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

private fun UiNode.boundsAt(target: ModifierElement): Rect {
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
            it is HoverableElement || it is SemanticsElement || (this is BasicTextFieldNode && it is PaddingElement)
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
        val inner = (element as? SemanticsElement)?.properties ?: continue
        val outer = result
        result = if (outer == null) inner else SemanticsProperties(
            role = outer.role ?: inner.role,
            label = outer.label ?: inner.label,
            contentDescription = outer.contentDescription ?: inner.contentDescription,
            stateDescription = outer.stateDescription ?: inner.stateDescription,
            selected = outer.selected ?: inner.selected,
            disabled = if (outer.disabled == true || inner.disabled == true) true else outer.disabled ?: inner.disabled,
            checked = outer.checked ?: inner.checked,
            toggleableState = outer.toggleableState ?: inner.toggleableState,
            onClick = outer.onClick ?: inner.onClick,
        )
    }
    return result
}

internal fun UiNode.isFocusTarget(): Boolean {
    val props = explicitSemantics()
    if (props?.disabled == true || clickableElement()?.enabled == false || this is BasicTextFieldNode && !enabled) return false
    val focusable = modifier.elements().filterIsInstance<FocusableElement>().firstOrNull()
    return focusable?.enabled ?: (clickableElement() != null || props?.onClick != null)
}

internal fun UiNode.activate(): Boolean {
    if (!composition.inputDispatcher.inScope(this) || visibleBounds().isEmpty) return false
    val props = explicitSemantics()
    val clickable = clickableElement()
    if (props?.disabled == true || clickable?.enabled == false) return false
    val action = props?.onClick ?: clickable?.onClick ?: return false
    action()
    return true
}
