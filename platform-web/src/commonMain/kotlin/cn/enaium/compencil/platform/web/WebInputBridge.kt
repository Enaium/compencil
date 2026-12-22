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

private val webLetterKeys = arrayOf(
    Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
    Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
)
private val webDigitKeys = arrayOf(
    Key.Digit0, Key.Digit1, Key.Digit2, Key.Digit3, Key.Digit4,
    Key.Digit5, Key.Digit6, Key.Digit7, Key.Digit8, Key.Digit9,
)
private val webFunctionKeys = arrayOf(
    Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6, Key.F7, Key.F8,
    Key.F9, Key.F10, Key.F11, Key.F12, Key.F13, Key.F14, Key.F15, Key.F16,
    Key.F17, Key.F18, Key.F19, Key.F20, Key.F21, Key.F22, Key.F23, Key.F24,
)

private fun webFunctionKey(name: String): Key? {
    if (name.length < 2 || name[0] != 'F') return null
    val number = name.substring(1).toIntOrNull() ?: return null
    return webFunctionKeys.getOrNull(number - 1)
}

private fun webSpecialCode(code: String): Key? = when (code) {
    "ShiftLeft" -> Key.LeftShift
    "ShiftRight" -> Key.RightShift
    "ControlLeft" -> Key.LeftCtrl
    "ControlRight" -> Key.RightCtrl
    "AltLeft" -> Key.LeftAlt
    "AltRight" -> Key.RightAlt
    "MetaLeft", "OSLeft" -> Key.LeftMeta
    "MetaRight", "OSRight" -> Key.RightMeta
    "NumpadDivide" -> Key.KeypadDivide
    "NumpadMultiply" -> Key.KeypadMultiply
    "NumpadSubtract" -> Key.KeypadMinus
    "NumpadAdd" -> Key.KeypadPlus
    "NumpadEnter" -> Key.KeypadEnter
    "Numpad0" -> Key.Keypad0
    "Numpad1" -> Key.Keypad1
    "Numpad2" -> Key.Keypad2
    "Numpad3" -> Key.Keypad3
    "Numpad4" -> Key.Keypad4
    "Numpad5" -> Key.Keypad5
    "Numpad6" -> Key.Keypad6
    "Numpad7" -> Key.Keypad7
    "Numpad8" -> Key.Keypad8
    "Numpad9" -> Key.Keypad9
    "NumpadDecimal" -> Key.KeypadPeriod
    "NumpadEqual" -> Key.KeypadEquals
    else -> null
}

private fun webKey(name: String, code: String): Key? {
    webSpecialCode(code)?.let { return it }
    when (name) {
        "Spacebar", " " -> return Key.Space
        "Tab" -> return Key.Tab
        "Enter" -> return Key.Enter
        "Escape", "Esc" -> return Key.Escape
        "Backspace" -> return Key.Backspace
        "Delete", "Del" -> return Key.Delete
        "Insert" -> return Key.Insert
        "ArrowLeft" -> return Key.ArrowLeft
        "ArrowRight" -> return Key.ArrowRight
        "ArrowUp" -> return Key.ArrowUp
        "ArrowDown" -> return Key.ArrowDown
        "Home" -> return Key.Home
        "End" -> return Key.End
        "PageUp" -> return Key.PageUp
        "PageDown" -> return Key.PageDown
        "CapsLock" -> return Key.CapsLock
        "NumLock" -> return Key.NumLock
        "ScrollLock" -> return Key.ScrollLock
        "PrintScreen" -> return Key.PrintScreen
        "Pause" -> return Key.Pause
        "ContextMenu" -> return Key.Application
        "Shift" -> return Key.LeftShift
        "Control" -> return Key.LeftCtrl
        "Alt" -> return Key.LeftAlt
        "Meta", "OS" -> return Key.LeftMeta
        else -> webFunctionKey(name)?.let { return it }
    }
    if (name.length == 1) {
        val char = name[0]
        when {
            char in 'a'..'z' -> return webLetterKeys[char - 'a']
            char in 'A'..'Z' -> return webLetterKeys[char - 'A']
            char in '0'..'9' -> return webDigitKeys[char - '0']
        }
        when (char) {
            '!' -> return Key.Exclaim
            '"' -> return Key.DoubleQuote
            '#' -> return Key.Hash
            '$' -> return Key.Dollar
            '%' -> return Key.Percent
            '&' -> return Key.Ampersand
            '\'' -> return Key.Apostrophe
            '(' -> return Key.LeftParen
            ')' -> return Key.RightParen
            '*' -> return Key.Asterisk
            '+' -> return Key.Plus
            ',' -> return Key.Comma
            '-' -> return Key.Minus
            '.' -> return Key.Period
            '/' -> return Key.Slash
            ':' -> return Key.Colon
            ';' -> return Key.Semicolon
            '<' -> return Key.Less
            '=' -> return Key.Equals
            '>' -> return Key.Greater
            '?' -> return Key.Question
            '@' -> return Key.At
            '[' -> return Key.LeftBracket
            '\\' -> return Key.Backslash
            ']' -> return Key.RightBracket
            '^' -> return Key.Caret
            '_' -> return Key.Underscore
            '`' -> return Key.Grave
            '{' -> return Key.LeftBrace
            '|' -> return Key.Pipe
            '}' -> return Key.RightBrace
            '~' -> return Key.Tilde
        }
    }
    return when {
        code.length == 4 && code.startsWith("Key") && code[3] in 'A'..'Z' ->
            webLetterKeys[code[3] - 'A']
        code.length == 6 && code.startsWith("Digit") && code[5] in '0'..'9' ->
            webDigitKeys[code[5] - '0']
        else -> webFunctionKey(code)
    }
}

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
    private val windowBlur: (Event) -> Unit = {
        ui.windowFocused = false
        ui.clearFocus()
    }
    private val windowFocus: (Event) -> Unit = { ui.windowFocused = true }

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
        window.addEventListener("focus", windowFocus)
        ui.windowFocused = document.hasFocus()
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
                SemanticsRole.Grid -> "grid"
                SemanticsRole.Table -> "table"
                SemanticsRole.Row -> "row"
                SemanticsRole.Cell -> "cell"
                SemanticsRole.ColumnHeader -> "columnheader"
                SemanticsRole.RadioGroup -> "radiogroup"
                SemanticsRole.ToggleButton -> "button"
                SemanticsRole.ImageButton -> "button"
                SemanticsRole.Icon -> "img"
                SemanticsRole.Drawer -> "complementary"
                SemanticsRole.ModalDialog -> "dialog"
                SemanticsRole.PopUp -> "menu"
                else -> p.role?.name?.lowercase()
            }
            element.attribute("role", role)
            element.attribute("aria-label", p.label ?: p.contentDescription)
            element.attribute("aria-description", p.stateDescription ?: p.error)
            element.attribute("aria-disabled", p.disabled?.toString())
            element.attribute("aria-invalid", p.error?.let { "true" })
            element.attribute("aria-rowcount", p.collectionInfo?.rowCount?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-colcount", p.collectionInfo?.columnCount?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-rowindex", p.collectionItemInfo?.rowIndex?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-rowspan", p.collectionItemInfo?.rowSpan?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-colindex", p.collectionItemInfo?.columnIndex?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-colspan", p.collectionItemInfo?.columnSpan?.takeIf { it >= 0 }?.toString())
            element.attribute("aria-pressed", p.toggleableState?.toString().takeIf { p.role == SemanticsRole.ToggleButton })
            val checked = p.checked ?: p.toggleableState ?: p.selected.takeIf { p.role == SemanticsRole.RadioButton }
            element.attribute("aria-selected", p.selected?.toString().takeIf { p.role != SemanticsRole.RadioButton })
            element.attribute("aria-checked", checked?.toString())
            element.attribute(
                "aria-modal",
                if (p.role == SemanticsRole.Dialog || p.role == SemanticsRole.ModalDialog) "true" else null,
            )
            if (element is HTMLTextAreaElement) {
                element.disabled = p.disabled == true
                p.maxTextLength?.let { element.maxLength = it }
            }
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
        val key = webKey(event.key, event.code) ?: return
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
        window.removeEventListener("focus", windowFocus)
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
