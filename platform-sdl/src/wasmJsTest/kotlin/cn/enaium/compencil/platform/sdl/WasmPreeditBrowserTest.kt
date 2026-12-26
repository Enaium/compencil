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
import kotlinx.browser.document
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.CompositionEvent
import org.w3c.dom.events.CompositionEventInit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WasmPreeditBrowserTest {

    private var textarea: HTMLTextAreaElement? = null

    @AfterTest
    fun cleanup() {
        WasmDomTextInput.unbind(7)
        WasmDomTextInput.unbind(8)
        WasmDomTextInput.finishPoll()
        textarea?.parentNode?.removeChild(textarea!!)
    }

    @Test
    fun compositionEventsAreForwardedAndMatchingSdlCommitIsSuppressed() {
        val textarea = (document.createElement("textarea") as HTMLTextAreaElement).apply {
            value = "候"
            setSelectionRange(1, 1)
            document.body!!.appendChild(this)
            focus()
        }
        this.textarea = textarea
        WasmDomTextInput.bind(7)
        val events = ArrayList<TextEditEvent>()
        val collect: (Int, TextEditEvent) -> Unit = { id, event ->
            assertEquals(7, id)
            events.add(event)
        }

        textarea.dispatchEvent(CompositionEvent("compositionstart", CompositionEventInit(data = "")))
        textarea.dispatchEvent(CompositionEvent("compositionupdate", CompositionEventInit(data = "候")))
        WasmDomTextInput.drain(collect)
        assertEquals(TextEditEvent.Compose(""), events[0])
        assertEquals(TextEditEvent.Compose("候", cn.enaium.compencil.ui.TextRange(1, 1)), events[1])
        assertTrue(WasmDomTextInput.consumeSdlText(7, "候"), "transient SDL text must not commit during composition")

        textarea.dispatchEvent(CompositionEvent("compositionend", CompositionEventInit(data = "候補")))
        WasmDomTextInput.drain(collect)
        assertEquals(TextEditEvent.Commit("候補"), events.last())
        assertTrue(WasmDomTextInput.consumeSdlText(7, "候補"), "SDL mirror commit should be consumed")
        assertFalse(WasmDomTextInput.consumeSdlText(7, "候補"), "commit suppression must only apply once")
        assertFalse(WasmDomTextInput.consumeSdlText(8, "other"), "other windows must not be suppressed")
    }

    @Test
    fun queuedTransientAndCancelledCompositionTextIsSuppressed() {
        val textarea = (document.createElement("textarea") as HTMLTextAreaElement).apply {
            value = "候補"
            setSelectionRange(1, 1)
            document.body!!.appendChild(this)
            focus()
        }
        this.textarea = textarea
        WasmDomTextInput.bind(7)
        val events = ArrayList<TextEditEvent>()
        val collect: (Int, TextEditEvent) -> Unit = { _, event -> events.add(event) }

        textarea.dispatchEvent(CompositionEvent("compositionstart", CompositionEventInit(data = "")))
        textarea.dispatchEvent(CompositionEvent("compositionupdate", CompositionEventInit(data = "候")))
        textarea.dispatchEvent(CompositionEvent("compositionend", CompositionEventInit(data = "候補")))
        WasmDomTextInput.drain(collect)
        assertEquals(TextEditEvent.Commit("候補"), events.last())
        assertTrue(WasmDomTextInput.consumeSdlText(7, "候"), "queued transient SDL text must be suppressed")
        assertTrue(WasmDomTextInput.consumeSdlText(7, "候補"), "final SDL mirror must be suppressed")
        assertFalse(WasmDomTextInput.consumeSdlText(7, "候"))
        WasmDomTextInput.finishPoll()

        events.clear()
        WasmDomTextInput.bind(7)
        textarea.dispatchEvent(CompositionEvent("compositionstart", CompositionEventInit(data = "")))
        textarea.dispatchEvent(CompositionEvent("compositionupdate", CompositionEventInit(data = "字")))
        textarea.dispatchEvent(CompositionEvent("compositionend", CompositionEventInit(data = "")))
        WasmDomTextInput.drain(collect)
        assertEquals(TextEditEvent.Cancel, events.last())
        assertTrue(WasmDomTextInput.consumeSdlText(7, "字"), "cancelled transient SDL text must be suppressed")
        assertFalse(WasmDomTextInput.consumeSdlText(7, "字"))
    }

    @Test
    fun unboundOrForeignTextareaCompositionIsIgnored() {
        val textarea = (document.createElement("textarea") as HTMLTextAreaElement).apply {
            value = "x"
            document.body!!.appendChild(this)
            focus()
        }
        this.textarea = textarea
        val events = ArrayList<TextEditEvent>()
        val collect: (Int, TextEditEvent) -> Unit = { _, event -> events.add(event) }
        WasmDomTextInput.unbind(7)
        textarea.dispatchEvent(CompositionEvent("compositionstart", CompositionEventInit(data = "")))
        WasmDomTextInput.drain(collect)
        assertTrue(events.isEmpty(), "composition events must be ignored without an active SDL text input")

        WasmDomTextInput.bind(8)
        val foreign = (document.createElement("input") as org.w3c.dom.HTMLInputElement).apply {
            document.body!!.appendChild(this)
        }
        foreign.dispatchEvent(CompositionEvent("compositionstart", CompositionEventInit(data = "")))
        WasmDomTextInput.drain(collect)
        assertTrue(events.isEmpty(), "composition events from a different target must be ignored")
        foreign.parentNode?.removeChild(foreign)
    }
}
