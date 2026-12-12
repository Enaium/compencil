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

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextInputState
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.CompositionEvent
import org.w3c.dom.events.Event

/** The textarea holds the full surrounding text so mobile IMEs, clipboard and selection use native editing. */
internal class DomTextEditor(
    private val input: HTMLTextAreaElement,
    private val ui: UiComposition,
    private val focused: () -> Boolean,
) {
    private var compositionStart: TextInputState? = null
    private var syncing = false
    private var lastAnchor: Rect? = null
    private var lastBounds: Rect? = null
    private var lastState: TextInputState? = null
    private var lastScaleX = 0.0
    private var lastScaleY = 0.0

    private val onStart: (Event) -> Unit = {
        if (focused()) {
            readSelection()
            compositionStart = ui.textInputState
            ui.editText(TextEditEvent.Compose(""))
        }
    }
    private val onUpdate: (Event) -> Unit = { event ->
        if (focused() && compositionStart != null) ui.editText(TextEditEvent.Compose((event as CompositionEvent).data))
    }
    private val onEnd: (Event) -> Unit = { event ->
        if (compositionStart != null && focused()) {
            val text = (event as CompositionEvent).data
            ui.editText(if (text.isEmpty()) TextEditEvent.Cancel else TextEditEvent.Commit(text))
        }
        compositionStart = null
    }
    private val onSelection: (Event) -> Unit = { readSelection() }

    init {
        input.addEventListener("compositionstart", onStart)
        input.addEventListener("compositionupdate", onUpdate)
        input.addEventListener("compositionend", onEnd)
        input.oninput = {
            if (focused() && !syncing) readInput()
        }
        input.onselect = { readSelection() }
        input.addEventListener("selectionchange", onSelection)
    }

    fun close() {
        input.removeEventListener("compositionstart", onStart)
        input.removeEventListener("compositionupdate", onUpdate)
        input.removeEventListener("compositionend", onEnd)
        input.removeEventListener("selectionchange", onSelection)
        input.oninput = null
        input.onselect = null
        compositionStart = null
    }

    private fun selection(): TextRange {
        val start = input.selectionStart ?: 0
        val end = input.selectionEnd ?: start
        return if (input.selectionDirection == "backward") TextRange(end, start) else TextRange(start, end)
    }

    private fun readSelection() {
        if (syncing || !focused() || compositionStart != null || input.value != ui.textInputState?.text) return
        ui.editText(TextEditEvent.Select(selection()))
    }

    private fun readInput() {
        val state = ui.textInputState ?: return
        val text = input.value
        val selected = selection()
        val base = compositionStart
        if (base != null) {
            val start = base.selection.min
            val end = text.length - (base.text.length - base.selection.max)
            if (end in start..text.length) {
                ui.editText(TextEditEvent.Compose(text.substring(start, end), TextRange(selected.start - start, selected.end - start)))
            }
        } else {
            if (text != state.text) {
                // Native autocorrection and undo may replace text outside the previous selection.
                ui.editText(TextEditEvent.Select(TextRange(0, state.text.length)))
                ui.editText(TextEditEvent.Commit(text))
            }
            ui.editText(TextEditEvent.Select(selected))
        }
    }

    fun blur() {
        compositionStart = null
        lastState = null
    }

    fun anchor(state: TextInputState, bounds: Rect, caret: Rect, sx: Double, sy: Double) {
        if (state === lastState && bounds == lastBounds && caret == lastAnchor && sx == lastScaleX && sy == lastScaleY) return
        lastState = state
        lastBounds = bounds
        lastAnchor = caret
        lastScaleX = sx
        lastScaleY = sy
        // Keep the native textbox and its accessibility bounds. Its invisible glyphs have zero
        // advance, so the native insertion line can be positioned at the painted canvas caret.
        val height = (bounds.height * sy).coerceAtLeast(1.0)
        val line = (caret.height * sy).coerceIn(1.0, height)
        val top = ((caret.top - bounds.top) * sy).coerceIn(0.0, height - line)
        val left = ((caret.left - bounds.left) * sx).coerceIn(0.0, bounds.width * sx)
        input.wrap = "off"
        input.style.border = "0"
        input.style.fontSize = "0px"
        input.style.setProperty("overflow", "hidden")
        input.style.lineHeight = line.toString() + "px"
        input.style.paddingLeft = left.toString() + "px"
        input.style.paddingTop = top.toString() + "px"
        input.style.paddingBottom = (height - top - line).toString() + "px"
        var hardBreaks = 0
        for (index in 0 until state.selection.end) if (state.text[index] == '\n') hardBreaks++
        input.scrollTop = hardBreaks * line
    }

    fun sync(state: TextInputState) {
        if (compositionStart != null && state.composing != null) return
        compositionStart = null
        syncing = true
        try {
            if (input.value != state.text) input.value = state.text
            val selected = state.selection
            if (selection() != selected) input.setSelectionRange(selected.min, selected.max, if (selected.start > selected.end) "backward" else "forward")
        } finally {
            syncing = false
        }
    }
}
