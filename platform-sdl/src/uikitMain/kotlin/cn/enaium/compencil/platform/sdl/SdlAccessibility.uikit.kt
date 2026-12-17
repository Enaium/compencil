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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.platform.sdl.uikit.CompencilUIKitAccessibilityActionsProtocol
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.CValue
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSProcessInfo
import platform.UIKit.*
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER

internal actual fun createSdlAccessibilityBridge(window: SDLWindow): SdlAccessibilityBridge? {
    val properties = SDL_GetWindowProperties(window.nativePtr)
    val pointer = SDL_GetPointerProperty(properties, SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER, null) ?: return null
    val nativeWindow = interpretObjCPointer<UIWindow>(pointer.rawValue)
    val view = nativeWindow.rootViewController?.view ?: return null
    return UIKitAccessibilityBridge(view)
}

private class AccessibilityContainer(frame: CValue<CGRect>) : UIView(frame) {
    override fun hitTest(point: CValue<CGPoint>, withEvent: UIEvent?): UIView? = null
}

private class UIKitAccessibilityBridge(private val content: UIView) : SdlAccessibilityBridge {
    private val container = AccessibilityContainer(content.bounds)
    private val elements = mutableMapOf<Long, UIKitElement>()
    private val readingOrder = mutableListOf<UIKitElement>()
    private var publishedOrder: List<UIKitElement> = emptyList()
    private var focused: UIKitElement? = null
    private var pixelWidth = 1
    private var pixelHeight = 1

    init {
        container.isAccessibilityElement = false
        container.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        content.addSubview(container)
        // With nil, UIKit discovers subviews itself. Only extend an explicitly managed list.
        content.accessibilityElements?.let { if (container !in it) content.accessibilityElements = it + container }
    }

    fun screenFrame(node: SemanticsNode): CValue<CGRect> = container.bounds.useContents {
        val sx = size.width / pixelWidth
        val sy = size.height / pixelHeight
        val b = node.bounds
        UIAccessibilityConvertFrameToScreenCoordinates(
            CGRectMake(origin.x + b.left * sx, origin.y + b.top * sy, b.width * sx, b.height * sy), container,
        )
    }

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        var changed = this.pixelWidth != pixelWidth || this.pixelHeight != pixelHeight
        this.pixelWidth = pixelWidth
        this.pixelHeight = pixelHeight
        var nextFocus: UIKitElement? = null
        readingOrder.clear()
        fun visit(node: SemanticsNode) {
            val p = node.properties
            // A focusable UIKit element hides its accessibility children. Publish the
            // semantic controls and text in reading order on one non-focusable container.
            if (p.role != null || p.label != null || p.contentDescription != null || p.stateDescription != null ||
                p.onClick != null || node.requestFocus != null || node.editor != null) {
                val element = elements.getOrPut(node.id) { UIKitElement(container, this) }
                val previous = element.node
                element.node = node
                element.visited = true
                readingOrder.add(element)
                if (node.focused) nextFocus = element
                val old = previous?.properties
                if (old == null || old.role != p.role || old.label != p.label || old.contentDescription != p.contentDescription ||
                    old.disabled != p.disabled || old.selected != p.selected || old.checked != p.checked ||
                    old.toggleableState != p.toggleableState || old.stateDescription != p.stateDescription ||
                    previous.editor?.text != node.editor?.text || previous.bounds != node.bounds) changed = true
            }
            node.children.forEach(::visit)
        }
        root?.let(::visit)
        if (publishedOrder != readingOrder) {
            publishedOrder = readingOrder.toList()
            container.accessibilityElements = publishedOrder
            changed = true
        }
        val iterator = elements.values.iterator()
        while (iterator.hasNext()) {
            val element = iterator.next()
            if (element.visited) element.visited = false else {
                element.detach()
                iterator.remove()
            }
        }
        container.accessibilityViewIsModal = root?.properties?.role == SemanticsRole.Dialog
        if (focused !== nextFocus || changed) {
            val focusTarget = nextFocus.takeIf { it !== focused }
            focused = nextFocus
            UIAccessibilityPostNotification(UIAccessibilityLayoutChangedNotification, focusTarget)
        }
    }

    override fun close() {
        container.removeFromSuperview()
        content.accessibilityElements?.let { children ->
            if (container in children) content.accessibilityElements = children.filterNot { it == container }
        }
        container.accessibilityElements = null
        elements.values.forEach { it.detach() }
        elements.clear()
        readingOrder.clear()
        publishedOrder = emptyList()
        focused = null
        UIAccessibilityPostNotification(UIAccessibilityLayoutChangedNotification, null)
    }
}

// UITextField supplies the platform's native editing traits, including ones without public constants.
private val textFieldTraits by lazy { UITextField().accessibilityTraits }
private val toggleTraits by lazy {
    if (NSProcessInfo.processInfo.operatingSystemVersion.useContents { majorVersion >= 17 }) {
        UIAccessibilityTraitButton or UIAccessibilityTraitToggleButton
    } else UIAccessibilityTraitButton
}

private class UIKitElement(container: UIView, private var bridge: UIKitAccessibilityBridge?) :
    UIAccessibilityElement(accessibilityContainer = container), CompencilUIKitAccessibilityActionsProtocol {
    var node: SemanticsNode? = null
    var visited = false

    override fun isAccessibilityElement() = node != null
    override fun accessibilityIdentifier() = node?.id?.toString()
    override fun accessibilityLabel() = node?.properties?.let { it.label ?: it.contentDescription }
    override fun accessibilityHint() = node?.properties?.let { if (it.label != null) it.contentDescription else null }
    override fun accessibilityValue(): String? {
        val current = node ?: return null
        val p = current.properties
        return current.editor?.text ?: p.stateDescription ?: (p.checked ?: p.toggleableState)?.let { if (it) "1" else "0" }
    }
    override fun accessibilityTraits(): ULong {
        val p = node?.properties ?: return UIAccessibilityTraitNone
        var traits = when (p.role) {
            SemanticsRole.Button, SemanticsRole.RadioButton, SemanticsRole.Tab -> UIAccessibilityTraitButton
            SemanticsRole.Checkbox, SemanticsRole.Switch -> toggleTraits
            SemanticsRole.Link -> UIAccessibilityTraitLink
            SemanticsRole.Image -> UIAccessibilityTraitImage
            SemanticsRole.TextField -> textFieldTraits
            SemanticsRole.Slider -> UIAccessibilityTraitAdjustable
            SemanticsRole.Dialog -> UIAccessibilityTraitNone
            SemanticsRole.Menu, SemanticsRole.MenuItem -> UIAccessibilityTraitButton
            SemanticsRole.ColumnHeader -> UIAccessibilityTraitHeader
            SemanticsRole.Heading -> UIAccessibilityTraitHeader
            SemanticsRole.Table, SemanticsRole.Row, SemanticsRole.Cell,
            SemanticsRole.NavigationBar, SemanticsRole.TabRow, SemanticsRole.DropdownList,
            SemanticsRole.List, SemanticsRole.ListItem, SemanticsRole.Toolbar, SemanticsRole.Card,
            SemanticsRole.Chip, SemanticsRole.ProgressBar -> UIAccessibilityTraitNone
            SemanticsRole.Text, SemanticsRole.EditableText -> UIAccessibilityTraitStaticText
            null -> if (p.onClick != null) UIAccessibilityTraitButton else UIAccessibilityTraitStaticText
            else -> if (p.onClick != null) UIAccessibilityTraitButton else UIAccessibilityTraitNone
        }
        if (p.disabled == true) traits = traits or UIAccessibilityTraitNotEnabled
        if (p.selected == true || p.checked == true || p.toggleableState == true) traits = traits or UIAccessibilityTraitSelected
        return traits
    }
    override fun accessibilityFrame(): CValue<CGRect> = node?.let { bridge?.screenFrame(it) } ?: CGRectMake(0.0, 0.0, 0.0, 0.0)

    override fun accessibilityActivate(): Boolean {
        val current = node ?: return false
        if (current.properties.disabled == true) return false
        current.requestFocus?.invoke()
        val click = current.properties.onClick
        click?.invoke()
        return click != null || current.requestFocus != null
    }

    override fun accessibilityElementDidBecomeFocused() {
        val current = node ?: return
        if (!current.focused && current.properties.disabled != true) current.requestFocus?.invoke()
    }

    fun detach() {
        node = null
        bridge = null
        accessibilityContainer = null
    }
}
