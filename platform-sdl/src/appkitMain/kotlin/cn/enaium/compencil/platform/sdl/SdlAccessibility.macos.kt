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

import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.CValue
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import kotlinx.cinterop.useContents
import platform.AppKit.*
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSMakeRange
import platform.darwin.sel_registerName
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_COCOA_WINDOW_POINTER

internal actual fun createSdlAccessibilityBridge(window: SDLWindow): SdlAccessibilityBridge? {
    val properties = SDL_GetWindowProperties(window.nativePtr)
    val pointer = SDL_GetPointerProperty(properties, SDL_PROP_WINDOW_COCOA_WINDOW_POINTER, null) ?: return null
    val view = interpretObjCPointer<NSWindow>(pointer.rawValue).contentView ?: return null
    return CocoaAccessibilityBridge(view)
}

internal actual fun createSdlPlatformViewHost(window: SDLWindow): SdlPlatformViewHost? = null

// A separate transparent subview lets AppKit keep discovering unrelated views automatically.
private class AccessibilityView(frame: CValue<CGRect>) : NSView(frame) {
    override fun hitTest(point: CValue<CGPoint>): NSView? = null
}

private class CocoaAccessibilityBridge(private val content: NSView) : SdlAccessibilityBridge {
    private val view = AccessibilityView(content.bounds)
    private val elements = mutableMapOf<Long, CocoaElement>()
    private var rootElement: CocoaElement? = null
    private var focused: CocoaElement? = null
    private val explicitChild: Boolean
    private var pixelWidth = 1
    private var pixelHeight = 1

    init {
        view.setAutoresizingMask(NSViewWidthSizable or NSViewHeightSizable)
        view.setAccessibilityElement(true)
        view.setAccessibilityRole(NSAccessibilityGroupRole)
        content.addSubview(view)
        val children = content.accessibilityChildren().orEmpty()
        explicitChild = view !in children
        if (explicitChild) content.setAccessibilityChildren(children + view)
    }

    fun screenFrame(node: SemanticsNode): CValue<CGRect> = view.bounds.useContents {
        val b = node.bounds
        val sx = size.width / pixelWidth
        val sy = size.height / pixelHeight
        val y = if (view.isFlipped()) b.top * sy else size.height - b.bottom * sy
        NSAccessibilityFrameInView(view, CGRectMake(origin.x + b.left * sx, origin.y + y, b.width * sx, b.height * sy))
    }

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        this.pixelWidth = pixelWidth
        this.pixelHeight = pixelHeight
        var nextFocus: CocoaElement? = null
        var layoutChanged = false
        fun visit(node: SemanticsNode, parent: Any): CocoaElement {
            val element = elements.getOrPut(node.id) { CocoaElement(this) }
            val previous = element.node
            element.node = node
            element.visited = true
            if (element.accessibilityParent() != parent) {
                element.setAccessibilityParent(parent)
                element.setAccessibilityWindow(content.window)
                element.setAccessibilityTopLevelUIElement(content.window)
                layoutChanged = true
            }
            if (node.focused) nextFocus = element
            val children = element.children
            var sameChildren = children.size == node.children.size
            node.children.forEachIndexed { index, child ->
                val visited = visit(child, element)
                if (sameChildren && children[index] !== visited) sameChildren = false
            }
            if (!sameChildren) {
                element.children = node.children.map { elements.getValue(it.id) }
                element.setAccessibilityChildren(element.children)
                layoutChanged = true
            }
            if (previous != null) {
                val old = previous.properties
                val p = node.properties
                if (old.role != p.role || old.disabled != p.disabled || previous.bounds != node.bounds) layoutChanged = true
                if (old.label != p.label || old.contentDescription != p.contentDescription) {
                    NSAccessibilityPostNotification(element, NSAccessibilityTitleChangedNotification)
                }
                if (old.checked != p.checked || old.toggleableState != p.toggleableState || old.selected != p.selected ||
                    old.stateDescription != p.stateDescription || previous.editor?.text != node.editor?.text) {
                    NSAccessibilityPostNotification(element, NSAccessibilityValueChangedNotification)
                }
                if (previous.editor?.selection != node.editor?.selection) {
                    NSAccessibilityPostNotification(element, NSAccessibilitySelectedTextChangedNotification)
                }
            }
            return element
        }
        val nextRoot = root?.let { visit(it, view) }
        if (rootElement !== nextRoot) {
            view.setAccessibilityChildren(listOfNotNull(nextRoot))
            rootElement = nextRoot
            layoutChanged = true
        }
        val iterator = elements.values.iterator()
        while (iterator.hasNext()) {
            val element = iterator.next()
            if (element.visited) element.visited = false else {
                element.detach()
                iterator.remove()
            }
        }
        if (layoutChanged) NSAccessibilityPostNotification(view, NSAccessibilityLayoutChangedNotification)
        if (focused !== nextFocus) {
            focused = nextFocus
            NSAccessibilityPostNotification(nextFocus ?: view, NSAccessibilityFocusedUIElementChangedNotification)
        }
    }

    override fun close() {
        if (explicitChild) {
            val children = content.accessibilityChildren().orEmpty()
            if (view in children) content.setAccessibilityChildren(children.filterNot { it == view })
        }
        view.removeFromSuperview()
        view.setAccessibilityChildren(null)
        elements.values.forEach { it.detach() }
        elements.clear()
        rootElement = null
        focused = null
        NSAccessibilityPostNotification(content, NSAccessibilityLayoutChangedNotification)
    }
}

private val pressSelector = sel_registerName("accessibilityPerformPress")
private val focusSelector = sel_registerName("setAccessibilityFocused:")

private class CocoaElement(private var bridge: CocoaAccessibilityBridge?) : NSAccessibilityElement() {
    var node: SemanticsNode? = null
    var children: List<CocoaElement> = emptyList()
    var visited = false

    override fun isAccessibilityElement() = node != null
    override fun accessibilityIdentifier() = node?.id?.toString()
    override fun accessibilityRole() = when (node?.properties?.role) {
        SemanticsRole.Button -> NSAccessibilityButtonRole
        SemanticsRole.Checkbox, SemanticsRole.Switch -> NSAccessibilityCheckBoxRole
        SemanticsRole.RadioButton, SemanticsRole.Tab -> NSAccessibilityRadioButtonRole
        SemanticsRole.Slider -> NSAccessibilitySliderRole
        SemanticsRole.TextField -> NSAccessibilityTextFieldRole
        SemanticsRole.Image -> NSAccessibilityImageRole
        SemanticsRole.Link -> NSAccessibilityLinkRole
        SemanticsRole.Dialog -> NSAccessibilityGroupRole
        SemanticsRole.Menu -> NSAccessibilityMenuRole
        SemanticsRole.MenuItem -> NSAccessibilityMenuItemRole
        SemanticsRole.Table, SemanticsRole.Row, SemanticsRole.Cell -> NSAccessibilityGroupRole
        SemanticsRole.ColumnHeader -> NSAccessibilityButtonRole
        SemanticsRole.Heading -> NSAccessibilityStaticTextRole
        SemanticsRole.Text, SemanticsRole.EditableText -> NSAccessibilityStaticTextRole
        SemanticsRole.ProgressBar, SemanticsRole.NavigationBar, SemanticsRole.TabRow,
        SemanticsRole.DropdownList, SemanticsRole.List, SemanticsRole.ListItem,
        SemanticsRole.Toolbar, SemanticsRole.Card, SemanticsRole.Chip -> NSAccessibilityGroupRole
        null -> if (children.isEmpty() && accessibilityLabel() != null) NSAccessibilityStaticTextRole else NSAccessibilityGroupRole
        else -> NSAccessibilityGroupRole
    }
    override fun accessibilitySubrole() = when (node?.properties?.role) {
        SemanticsRole.Switch -> NSAccessibilitySwitchSubrole
        SemanticsRole.Tab -> NSAccessibilityTabButtonSubrole
        SemanticsRole.Dialog -> NSAccessibilityDialogSubrole
        else -> null
    }
    override fun accessibilityLabel(): String? = node?.properties?.let { it.label ?: it.contentDescription }
    override fun accessibilityValueDescription() = node?.properties?.stateDescription
    override fun accessibilityValue(): Any? {
        val current = node ?: return null
        val p = current.properties
        return current.editor?.text ?: p.checked ?: p.toggleableState ?: p.selected ?: p.label?.takeIf { p.role == null && children.isEmpty() }
    }
    override fun accessibilityNumberOfCharacters() = node?.editor?.text?.length?.toLong() ?: 0L
    override fun accessibilitySelectedText() = node?.editor?.let { it.text.substring(it.selection.min, it.selection.max) }
    override fun accessibilitySelectedTextRange() = node?.editor?.selection?.let {
        NSMakeRange(it.min.toULong(), (it.max - it.min).toULong())
    } ?: NSMakeRange(0u, 0u)
    override fun isAccessibilityEnabled() = node != null && node?.properties?.disabled != true
    override fun isAccessibilitySelected() = node?.properties?.selected == true
    override fun isAccessibilityFocused() = node?.focused == true
    override fun accessibilityFrame(): CValue<CGRect> = node?.let { bridge?.screenFrame(it) } ?: CGRectMake(0.0, 0.0, 0.0, 0.0)

    override fun isAccessibilitySelectorAllowed(selector: kotlinx.cinterop.COpaquePointer?): Boolean = when (selector) {
        pressSelector -> isAccessibilityEnabled() && node?.properties?.onClick != null
        focusSelector -> isAccessibilityEnabled() && node?.requestFocus != null
        else -> super.isAccessibilitySelectorAllowed(selector)
    }

    override fun setAccessibilityFocused(accessibilityFocused: Boolean) {
        if (accessibilityFocused && isAccessibilityEnabled()) node?.requestFocus?.invoke()
    }

    override fun accessibilityPerformPress(): Boolean {
        val current = node ?: return false
        val click = current.properties.onClick ?: return false
        if (current.properties.disabled == true) return false
        current.requestFocus?.invoke()
        click()
        return true
    }

    fun detach() {
        node = null
        bridge = null
        children = emptyList()
        setAccessibilityChildren(null)
        setAccessibilityParent(null)
        setAccessibilityWindow(null)
        setAccessibilityTopLevelUIElement(null)
        NSAccessibilityPostNotification(this, NSAccessibilityUIElementDestroyedNotification)
    }
}
