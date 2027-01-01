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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.platform.AccessibilityAction
import cn.enaium.compencil.platform.SemanticsAccessibilityTree
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDLWindow
import kotlinx.browser.document
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.KeyboardEvent

private var nextWasmDomAccessibilityId = 0

/**
 * Publishes the retained semantics tree to the browser DOM for SDL Wasm.
 *
 * Emscripten's SDL canvas is a bitmap with no accessibility children. This
 * bridge mirrors the semantics tree as an absolutely positioned, transparent
 * DOM layer so browser screen readers and automation can discover roles,
 * labels, states and actions. Bounds follow the SDL canvas because SDL owns
 * the visual surface while the DOM layer owns accessibility semantics.
 */
internal class WasmDomAccessibilityBridge : SdlAccessibilityBridge {
    private val tree = SemanticsAccessibilityTree()
    private val overlayId = nextWasmDomAccessibilityId++
    private var layer: HTMLElement? = null
    private var installed = false
    private val entries = LinkedHashMap<Long, Entry>()
    private var lastLeft = 0.0
    private var lastTop = 0.0
    private var lastScaleX = 1.0
    private var lastScaleY = 1.0
    private var syncing = false
    private var focusedEntry: Entry? = null

    override val requiresSync: Boolean get() = true

    override val inProcessTree: SemanticsAccessibilityTree get() = tree

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        tree.setActionDispatcher(dispatcher)
    }

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        tree.update(root, pixelWidth, pixelHeight)
        if (!installed) installed = install()
        val container = layer ?: return
        val canvas = findCanvas()
        val visited = HashSet<Long>()
        focusedEntry = null
        syncing = true
        try {
            if (canvas != null) {
                val rect = canvas.getBoundingClientRect()
                val sx = if (pixelWidth > 0) rect.width / pixelWidth else 1.0
                val sy = if (pixelHeight > 0) rect.height / pixelHeight else 1.0
                val moved = rect.left != lastLeft || rect.top != lastTop || sx != lastScaleX || sy != lastScaleY
                lastLeft = rect.left
                lastTop = rect.top
                lastScaleX = sx
                lastScaleY = sy
                try {
                    putNode(container, root, 0, rect.left, rect.top, sx, sy, moved, visited)
                } catch (_: Throwable) {
                    // DOM accessibility is an enhancement; rendering must still continue
                    // in browsers that restrict DOM access or during teardown.
                }
            }
            val iterator = entries.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.key !in visited) {
                    if (focusedEntry === entry.value) focusedEntry = null
                    entry.value.element.parentNode?.removeChild(entry.value.element)
                    iterator.remove()
                }
            }
            syncFocus(container)
        } finally {
            syncing = false
        }
    }

    private fun putNode(
        parent: HTMLElement,
        node: SemanticsNode?,
        index: Int,
        left: Double,
        top: Double,
        sx: Double,
        sy: Double,
        moved: Boolean,
        visited: MutableSet<Long>,
    ) {
        if (node == null || !visited.add(node.id)) return
        val entry = entries.getOrPut(node.id) { Entry(node.id) }
        entry.node = node
        val element = entry.element
        val sibling = parent.children.item(index)
        if (sibling !== element) parent.insertBefore(element, sibling)
        if (node.focused || node.properties.focused) focusedEntry = entry
        updateElement(entry, left, top, sx, sy, moved)
        node.children.forEachIndexed { childIndex, child ->
            putNode(element, child, childIndex, left, top, sx, sy, moved, visited)
        }
    }

    private fun syncFocus(container: HTMLElement) {
        val active = document.activeElement as? HTMLElement
        val focused = focusedEntry
        if (focused != null) {
            val node = focused.node
            val properties = node?.properties
            val editable = node?.editor != null || properties?.editable == true ||
                properties?.role == SemanticsRole.TextField || properties?.role == SemanticsRole.EditableText
            val activeInLayer = active != null && container.contains(active)
            val activeIsBody = active == null || active === document.body
            if (!editable && active !== focused.element && (activeIsBody || activeInLayer)) {
                focused.element.focus()
            } else if (editable && activeInLayer) {
                active.blur()
            }
        } else if (active != null && container.contains(active)) {
            active.blur()
        }
    }

    private fun updateElement(
        entry: Entry,
        left: Double,
        top: Double,
        sx: Double,
        sy: Double,
        moved: Boolean,
    ) {
        val node = entry.node ?: return
        val element = entry.element
        val properties = node.properties
        setAttribute(element, "role", domRole(properties.role))
        setAttribute(element, "aria-label", properties.label ?: properties.contentDescription)
        setAttribute(element, "aria-description", properties.stateDescription ?: properties.error)
        setAttribute(element, "aria-disabled", properties.disabled?.toString())
        setAttribute(element, "aria-invalid", properties.error?.let { "true" })
        val checked = properties.checked ?: properties.toggleableState ?: properties.selected
            .takeIf { properties.role == SemanticsRole.RadioButton }
        setAttribute(element, "aria-checked", checked?.toString())
        setAttribute(
            element,
            "aria-selected",
            properties.selected?.toString().takeIf { properties.role != SemanticsRole.RadioButton },
        )
        setAttribute(
            element,
            "aria-pressed",
            properties.toggleableState?.toString().takeIf { properties.role == SemanticsRole.ToggleButton },
        )
        setAttribute(element, "aria-level", if (properties.heading) "1" else null)
        setAttribute(element, "aria-rowcount", properties.collectionInfo?.rowCount?.takeIf { it >= 0 }?.toString())
        setAttribute(element, "aria-colcount", properties.collectionInfo?.columnCount?.takeIf { it >= 0 }?.toString())
        setAttribute(element, "aria-rowindex", properties.collectionItemInfo?.rowIndex?.takeIf { it >= 0 }?.toString())
        setAttribute(element, "aria-rowspan", properties.collectionItemInfo?.rowSpan?.takeIf { it > 0 }?.toString())
        setAttribute(element, "aria-colindex", properties.collectionItemInfo?.columnIndex?.takeIf { it >= 0 }?.toString())
        setAttribute(element, "aria-colspan", properties.collectionItemInfo?.columnSpan?.takeIf { it > 0 }?.toString())
        setAttribute(
            element,
            "aria-modal",
            if (properties.role == SemanticsRole.Dialog || properties.role == SemanticsRole.ModalDialog) "true" else null,
        )
        setAttribute(element, "aria-live", when (properties.liveRegion) {
            cn.enaium.compencil.ui.LiveRegionMode.Polite -> "polite"
            cn.enaium.compencil.ui.LiveRegionMode.Assertive -> "assertive"
            null -> null
        })
        val value = node.editor?.text ?: properties.inputText ?: properties.editableText ?: properties.text
        setAttribute(element, "aria-valuetext", value)
        if (properties.role == null && node.children.isEmpty()) {
            val text = properties.label.orEmpty()
            if (element.textContent != text) element.textContent = text
        }
        val progress = properties.progressBarRangeInfo
        if (progress != null && progress.mode == cn.enaium.compencil.ui.ProgressBarMode.Determinate) {
            setAttribute(element, "aria-valuenow", progress.current.toString())
            setAttribute(element, "aria-valuemin", progress.range.start.toString())
            setAttribute(element, "aria-valuemax", progress.range.endInclusive.toString())
        } else {
            setAttribute(element, "aria-valuenow", null)
            setAttribute(element, "aria-valuemin", null)
            setAttribute(element, "aria-valuemax", null)
        }
        setAttribute(element, "tabindex", "-1")
        if (moved || entry.lastBounds != node.bounds) {
            entry.lastBounds = node.bounds
            val bounds = node.bounds
            element.style.position = "fixed"
            element.style.left = (left + bounds.left * sx).toString() + "px"
            element.style.top = (top + bounds.top * sy).toString() + "px"
            element.style.width = (bounds.width * sx).coerceAtLeast(1.0).toString() + "px"
            element.style.height = (bounds.height * sy).coerceAtLeast(1.0).toString() + "px"
            element.style.opacity = "0.01"
            element.style.color = "transparent"
            element.style.background = "transparent"
            element.style.border = "0"
            element.style.padding = "0"
            element.style.margin = "0"
            element.style.setProperty("overflow", "hidden")
            element.style.setProperty("pointer-events", "none")
        }
    }

    private fun install(): Boolean = try {
        val container = document.createElement("div") as HTMLElement
        container.id = "compencil-a11y-$overlayId"
        container.setAttribute("data-compencil-accessibility", "true")
        container.style.position = "fixed"
        container.style.left = "0"
        container.style.top = "0"
        container.style.width = "0"
        container.style.height = "0"
        container.style.setProperty("pointer-events", "none")
        document.body?.appendChild(container)
        layer = container
        true
    } catch (_: Throwable) {
        false
    }

    private fun findCanvas(): HTMLCanvasElement? = try {
        document.getElementById("canvas") as? HTMLCanvasElement
            ?: document.querySelector("canvas") as? HTMLCanvasElement
    } catch (_: Throwable) {
        null
    }

    override fun close() {
        tree.clear()
        val container = layer
        container?.parentNode?.removeChild(container)
        layer = null
        entries.clear()
        installed = false
    }

    private inner class Entry(val id: Long) {
        var node: SemanticsNode? = null
        var lastBounds: Rect? = null
        val element: HTMLElement = (document.createElement("div") as HTMLElement).apply {
            id = "compencil-a11y-$overlayId-$id"
            setAttribute(this, "aria-atomic", "true")
            addEventListener("click", { _ ->
                tree.performAction(this@Entry.id, AccessibilityAction.Click)
            })
            addEventListener("focus", { _ ->
                if (!syncing) tree.performAction(this@Entry.id, AccessibilityAction.Focus)
            })
            addEventListener("keydown", { event ->
                val keyboard = event as? KeyboardEvent
                val key = keyboard?.key
                if (key == "Enter" || key == " ") {
                    event.preventDefault()
                    event.stopPropagation()
                    if (keyboard != null && !keyboard.repeat) {
                        tree.performAction(this@Entry.id, AccessibilityAction.Click)
                    }
                }
            })
        }
    }
}

private fun domRole(role: SemanticsRole?): String? = when (role) {
    null -> null
    SemanticsRole.Button, SemanticsRole.ToggleButton, SemanticsRole.ImageButton, SemanticsRole.Chip -> "button"
    SemanticsRole.Checkbox -> "checkbox"
    SemanticsRole.RadioButton -> "radio"
    SemanticsRole.Switch -> "switch"
    SemanticsRole.Tab -> "tab"
    SemanticsRole.TabRow -> "tablist"
    SemanticsRole.Slider -> "slider"
    SemanticsRole.TextField, SemanticsRole.EditableText -> "textbox"
    SemanticsRole.Image, SemanticsRole.Icon -> "img"
    SemanticsRole.Link -> "link"
    SemanticsRole.Dialog, SemanticsRole.ModalDialog -> "dialog"
    SemanticsRole.Menu, SemanticsRole.PopUp -> "menu"
    SemanticsRole.MenuItem -> "menuitem"
    SemanticsRole.Heading -> "heading"
    SemanticsRole.DropdownList -> "combobox"
    SemanticsRole.ProgressBar -> "progressbar"
    SemanticsRole.NavigationBar -> "navigation"
    SemanticsRole.List -> "list"
    SemanticsRole.ListItem -> "listitem"
    SemanticsRole.Toolbar -> "toolbar"
    SemanticsRole.Text -> "paragraph"
    SemanticsRole.Grid -> "grid"
    SemanticsRole.Table -> "table"
    SemanticsRole.Row -> "row"
    SemanticsRole.Cell -> "cell"
    SemanticsRole.ColumnHeader -> "columnheader"
    SemanticsRole.RadioGroup -> "radiogroup"
    SemanticsRole.Drawer -> "complementary"
    SemanticsRole.Card -> "group"
}

private fun setAttribute(element: HTMLElement, name: String, value: String?) {
    if (value == null) {
        if (element.hasAttribute(name)) element.removeAttribute(name)
    } else if (element.getAttribute(name) != value) {
        element.setAttribute(name, value)
    }
}

internal actual fun createSdlAccessibilityBridge(window: SDLWindow): SdlAccessibilityBridge? =
    WasmDomAccessibilityBridge()

internal actual fun createSdlPlatformViewHost(window: SDLWindow): SdlPlatformViewHost? = null
