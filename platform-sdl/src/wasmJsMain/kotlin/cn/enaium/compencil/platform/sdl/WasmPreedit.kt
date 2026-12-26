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

import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextRange
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import kotlinx.browser.document
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.CompositionEvent
import org.w3c.dom.events.Event
import org.w3c.dom.events.EventTarget

/**
 * Bridges browser IME composition events for the SDL Wasm host.
 *
 * SDL's Emscripten backend only forwards committed text through
 * `SDL_EVENT_TEXT_INPUT`; the `sdl-kmp` Wasm binding does not expose
 * `SDL_EVENT_TEXT_EDITING`. The DOM still emits `compositionstart`,
 * `compositionupdate`, and `compositionend` for the hidden textarea SDL uses,
 * so those phases are forwarded to [SdlInputBridge] and the matching SDL
 * commit event is suppressed to avoid inserting the committed text twice.
 */
internal object WasmDomTextInput {
    private val pending = ArrayDeque<TextEditEvent>()
    private val expectedSdlText = ArrayDeque<String>()
    private var installed = false
    private var activeWindowId = -1
    private var activeTarget: EventTarget? = null
    private var composing = false

    fun bind(windowId: Int) {
        pending.clear()
        expectedSdlText.clear()
        composing = false
        activeWindowId = windowId
        activeTarget = runCatching { document.activeElement as? HTMLTextAreaElement }.getOrNull()
        ensureInstalled()
    }

    fun unbind(windowId: Int) {
        if (activeWindowId != windowId) return
        activeWindowId = -1
        activeTarget = null
        composing = false
        pending.clear()
        expectedSdlText.clear()
    }

    private fun accepts(event: Event): Boolean {
        if (activeWindowId < 0) return false
        val expected = activeTarget
        if (expected != null) return event.target === expected
        val target = event.target as? HTMLTextAreaElement ?: return false
        activeTarget = target
        return true
    }

    fun ensureInstalled(): Boolean {
        if (installed) return true
        return try {
            val doc = document
            doc.addEventListener("compositionstart", compositionStart, true)
            doc.addEventListener("compositionupdate", compositionUpdate, true)
            doc.addEventListener("compositionend", compositionEnd, true)
            installed = true
            true
        } catch (_: Throwable) {
            // Node and non-DOM wasm tests have no document.
            false
        }
    }

    private val compositionStart: (Event) -> Unit = { event ->
        if (accepts(event)) {
            composing = true
            expectedSdlText.clear()
            pending.addLast(TextEditEvent.Compose(""))
        }
    }

    private val compositionUpdate: (Event) -> Unit = { event ->
        if (composing && accepts(event)) {
            val data = (event as? CompositionEvent)?.data.orEmpty()
            if (data.isNotEmpty()) expectedSdlText.addLast(data)
            val selection = compositionSelection(data.length)
            pending.addLast(TextEditEvent.Compose(data, selection))
        }
    }

    private val compositionEnd: (Event) -> Unit = { event ->
        if (accepts(event)) {
            val data = (event as? CompositionEvent)?.data.orEmpty()
            composing = false
            pending.addLast(if (data.isEmpty()) TextEditEvent.Cancel else TextEditEvent.Commit(data))
            if (data.isNotEmpty()) expectedSdlText.addLast(data)
        }
    }

    private fun compositionSelection(length: Int): TextRange {
        val textarea = document.activeElement as? HTMLTextAreaElement ?: return TextRange(length)
        val start = (textarea.selectionStart ?: length).toInt().coerceIn(0, length)
        val end = (textarea.selectionEnd ?: start).toInt().coerceIn(start, length)
        return if (textarea.selectionDirection == "backward") TextRange(end, start) else TextRange(start, end)
    }

    fun drain(onPreedit: (Int, TextEditEvent) -> Unit) {
        while (pending.isNotEmpty()) {
            val id = activeWindowId
            val event = pending.removeFirst()
            if (id >= 0) onPreedit(id, event)
        }
    }

    /**
     * Drops SDL text input events that mirror DOM composition updates or the
     * final commit. Expected values are consumed in order and stale entries are
     * discarded once the SDL event queue is drained.
     */
    fun consumeSdlText(windowId: Int, text: String): Boolean {
        if (windowId != activeWindowId) return false
        if (composing) return true
        if (expectedSdlText.isEmpty()) return false
        var match = -1
        for (index in expectedSdlText.indices) {
            if (expectedSdlText[index] == text) {
                match = index
                break
            }
        }
        if (match < 0) {
            expectedSdlText.clear()
            return false
        }
        repeat(match + 1) { expectedSdlText.removeFirst() }
        return true
    }

    /** Expires leftover suppression entries after the SDL event queue drains. */
    fun finishPoll() {
        if (!composing) expectedSdlText.clear()
    }
}

internal actual fun pollSdlInput(onPreedit: (Int, TextEditEvent) -> Unit): SDLEvent? {
    WasmDomTextInput.ensureInstalled()
    WasmDomTextInput.drain(onPreedit)
    while (true) {
        val event = SDL.pollEvent()
        if (event == null) {
            WasmDomTextInput.finishPoll()
            return null
        }
        if (event is SDLEvent.TextInput &&
            WasmDomTextInput.consumeSdlText(event.windowId, event.text)
        ) {
            continue
        }
        return event
    }
}

internal actual fun textInputAreaSetter(window: cn.enaium.sdl.SDLWindow): ((SdlInputArea?) -> Boolean)? = null
