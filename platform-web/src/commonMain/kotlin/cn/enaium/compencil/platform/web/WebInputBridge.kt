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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.ui.BasicTextFieldNode
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.UiComposition
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

internal class WebInputBridge(private val canvas: HTMLCanvasElement, private val ui: UiComposition) : AutoCloseable {
    private val layer = document.createElement("div") as HTMLElement
    private val entries = mutableMapOf<Long, Entry>()
    private var syncing = false
    private val originalTabIndex = canvas.getAttribute("tabindex")
    private var lastLeft = Double.NaN
    private var lastTop = Double.NaN
    private var lastScaleX = Double.NaN
    private var lastScaleY = Double.NaN
    private val keyDown: (Event) -> Unit = { handleKey(it as KeyboardEvent, true) }
    private val keyUp: (Event) -> Unit = { handleKey(it as KeyboardEvent, false) }
    private val windowBlur: (Event) -> Unit = { ui.clearFocus() }

    init {
        canvas.tabIndex = 0
        layer.style.opacity = "0"
        layer.style.setProperty("pointer-events", "none")
        canvas.parentNode?.insertBefore(layer, canvas.nextSibling)
        for (target in listOf<HTMLElement>(canvas, layer)) {
            target.addEventListener("keydown", keyDown)
            target.addEventListener("keyup", keyUp)
        }
        window.addEventListener("blur", windowBlur)
    }

    private inner class Entry(var node: SemanticsNode) {
        val element = document.createElement(if (node.editor != null) "textarea" else "div") as HTMLElement
        var visited = false
        var positioned = false
        val editor = (element as? HTMLTextAreaElement)?.let { input ->
            DomTextEditor(input, ui) { document.activeElement === input && ui.focusedSemanticsId == node.id }
        }

        init {
            element.style.position = "fixed"
            element.style.setProperty("box-sizing", "border-box")
            element.style.padding = "0"
            element.tabIndex = -1
            element.style.margin = "0"
            element.onfocus = { if (!syncing) node.requestFocus?.invoke() }
            element.onblur = {
                editor?.blur()
                if (!syncing && ui.focusedSemanticsId == node.id) ui.clearFocus()
            }
            element.onclick = { event ->
                val action = node.properties.onClick
                if (action != null && node.properties.disabled != true) {
                    node.requestFocus?.invoke()
                    action()
                    event.stopPropagation()
                }
            }
        }

        fun close() {
            element.onfocus = null
            element.onblur = null
            element.onclick = null
            editor?.close()
        }

        fun update() {
            val p = node.properties
            val role = when (p.role) {
                SemanticsRole.TextField, SemanticsRole.EditableText -> "textbox"
                SemanticsRole.RadioButton -> "radio"
                SemanticsRole.Image -> "img"
                SemanticsRole.Button -> "button"
                SemanticsRole.Checkbox -> "checkbox"
                SemanticsRole.Switch -> "switch"
                SemanticsRole.Slider -> "slider"
                SemanticsRole.Tab -> "tab"
                SemanticsRole.TabRow -> "tablist"
                SemanticsRole.Link -> "link"
                SemanticsRole.Dialog -> "dialog"
                SemanticsRole.Menu -> "menu"
                SemanticsRole.MenuItem -> "menuitem"
                SemanticsRole.Heading -> "heading"
                SemanticsRole.DropdownList -> "combobox"
                SemanticsRole.ProgressBar -> "progressbar"
                SemanticsRole.NavigationBar -> "navigation"
                SemanticsRole.List -> "list"
                SemanticsRole.ListItem -> "listitem"
                SemanticsRole.Toolbar -> "toolbar"
                SemanticsRole.Text -> "paragraph"
                else -> p.role?.name?.lowercase()
            }
            element.attribute("role", role)
            element.attribute("aria-label", p.label ?: p.contentDescription)
            element.attribute("aria-description", p.stateDescription)
            element.attribute("aria-disabled", p.disabled?.toString())
            val checked = p.checked ?: p.toggleableState ?: p.selected.takeIf { p.role == SemanticsRole.RadioButton }
            element.attribute("aria-selected", p.selected?.toString().takeIf { p.role != SemanticsRole.RadioButton })
            element.attribute("aria-checked", checked?.toString())
            element.attribute("aria-modal", if (p.role == SemanticsRole.Dialog) "true" else null)
            if (element is HTMLTextAreaElement) element.disabled = p.disabled == true
            // Plain text has no ARIA naming role. Expose a text node for browse mode.
            if (p.role == null && node.children.isEmpty() && element.textContent != p.label.orEmpty()) element.textContent = p.label.orEmpty()
            node.editor?.let { editor?.sync(it) }
        }
    }

    fun sync() {
        val rect = canvas.getBoundingClientRect()
        val sx = rect.width / canvas.width.coerceAtLeast(1)
        val sy = rect.height / canvas.height.coerceAtLeast(1)
        val viewportChanged = rect.left != lastLeft || rect.top != lastTop || sx != lastScaleX || sy != lastScaleY
        lastLeft = rect.left
        lastTop = rect.top
        lastScaleX = sx
        lastScaleY = sy
        var focus: HTMLElement? = null
        syncing = true
        try {
            fun visit(node: SemanticsNode, parent: HTMLElement, index: Int) {
                val entry = entries.getOrPut(node.id) { Entry(node) }
                entry.visited = true
                val moved = viewportChanged || !entry.positioned || entry.node.bounds != node.bounds
                entry.node = node
                val element = entry.element
                val sibling = parent.children.item(index)
                if (sibling !== element) parent.insertBefore(element, sibling)
                if (moved) {
                    val b = node.bounds
                    val style = element.style
                    style.left = (rect.left + b.left * sx).toString() + "px"
                    style.top = (rect.top + b.top * sy).toString() + "px"
                    style.width = (b.width * sx).toString() + "px"
                    style.height = (b.height * sy).toString() + "px"
                    entry.positioned = true
                }
                entry.update()
                if (node.focused) {
                    focus = element
                    val state = node.editor
                    val caret = ui.textInputCaretBounds
                    if (state != null && caret != null) entry.editor?.anchor(state, node.bounds, caret, sx, sy)
                }
                node.children.forEachIndexed { i, child -> visit(child, element, i) }
            }
            ui.semanticsTree()?.let { visit(it, layer, 0) }
            val iterator = entries.values.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.visited) entry.visited = false else {
                    entry.close()
                    entry.element.parentNode?.removeChild(entry.element)
                    iterator.remove()
                }
            }
            val active = document.activeElement
            if (focus != null && active !== focus) focus.focus()
            if (focus == null && active != null && layer.contains(active)) canvas.focus()
        } finally {
            syncing = false
        }
    }

    private fun handleKey(event: KeyboardEvent, pressed: Boolean) {
        if (event.defaultPrevented || event.isComposing || event.keyCode == 229) return
        val key = when (event.key) {
            "Tab" -> Key.Tab
            "Enter" -> Key.Enter
            " " -> Key.Space
            "Escape" -> Key.Escape
            "Backspace" -> Key.Backspace
            "Delete" -> Key.Delete
            "ArrowLeft" -> Key.ArrowLeft
            "ArrowRight" -> Key.ArrowRight
            "ArrowUp" -> Key.ArrowUp
            "ArrowDown" -> Key.ArrowDown
            "Home" -> Key.Home
            "End" -> Key.End
            else -> return
        }
        val editor = ui.focusedNode as? BasicTextFieldNode
        if (event.target is HTMLTextAreaElement && editor != null && key != Key.Tab && key != Key.Escape && !(key == Key.Enter && editor.singleLine)) return
        if (ui.keyEvent(KeyEvent(key, pressed, event.shiftKey, event.ctrlKey, event.altKey, event.metaKey))) {
            event.preventDefault()
            sync()
        }
    }

    override fun close() {
        syncing = true
        for (target in listOf<HTMLElement>(canvas, layer)) {
            target.removeEventListener("keydown", keyDown)
            target.removeEventListener("keyup", keyUp)
        }
        window.removeEventListener("blur", windowBlur)
        entries.values.forEach { it.close() }
        canvas.attribute("tabindex", originalTabIndex)
        layer.parentNode?.removeChild(layer)
        entries.clear()
        ui.clearFocus()
    }
}

private fun HTMLElement.attribute(name: String, value: String?) {
    if (value == null) {
        if (hasAttribute(name)) removeAttribute(name)
    } else if (getAttribute(name) != value) setAttribute(name, value)
}
