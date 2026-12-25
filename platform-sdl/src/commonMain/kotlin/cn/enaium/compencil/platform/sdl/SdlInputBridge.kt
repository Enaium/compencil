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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.BasicTextFieldNode
import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowEventType
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal data class SdlInputArea(val x: Int, val y: Int, val width: Int, val height: Int, val cursor: Int)

internal expect fun textInputAreaSetter(window: SDLWindow): ((SdlInputArea?) -> Boolean)?

internal interface SdlSystemEditor : AutoCloseable {
    /** Height above the docked keyboard, in SDL window coordinates. */
    val availableHeight: Double
}

internal expect fun observeSystemEditor(window: SDLWindow, onPreedit: (TextEditEvent) -> Unit): SdlSystemEditor?

/** Returns the binding's host event and delivers preedit while its dequeued UTF-8 storage is valid. */
internal expect fun pollSdlInput(onPreedit: (Int, TextEditEvent) -> Unit): SDLEvent?

/** SDL3 `SDL_EVENT_FINGER_CANCELED`; the sdl-kmp common enum omits it. */
internal const val SDL_EVENT_FINGER_CANCELED = 0x703

internal fun inputArea(editor: Rect, caret: Rect, sx: Double, sy: Double, availableHeight: Double? = null): SdlInputArea {
    val x = floor(editor.left * sx).toInt()
    val right = ceil(editor.right * sx).toInt().coerceAtLeast(x + 1)
    val visibleTop = floor(editor.top * sy).toInt()
    val visibleBottom = ceil(editor.bottom * sy).toInt().coerceAtLeast(visibleTop + 1)
    val wholeEditorFits = availableHeight != null && visibleTop >= 0 && visibleBottom <= availableHeight
    val y = if (wholeEditorFits) visibleTop else floor(caret.top * sy).toInt().coerceIn(visibleTop, visibleBottom - 1)
    val bottom = if (wholeEditorFits) visibleBottom else ceil(caret.bottom * sy).toInt().coerceIn(y + 1, visibleBottom)
    val cursor = (caret.left * sx).roundToInt().coerceIn(x, right) - x
    return SdlInputArea(x, y, right - x, bottom - y, cursor)
}

internal fun preeditEvent(text: String, start: Int, length: Int): TextEditEvent {
    if (text.isEmpty()) return TextEditEvent.Cancel
    var offset = 0
    fun advance(count: Int) {
        var remaining = count
        while (offset < text.length && remaining-- > 0) {
            val first = text[offset++]
            if (first.isHighSurrogate() && text.getOrNull(offset)?.isLowSurrogate() == true) offset++
        }
    }
    // SDL_TextEditingEvent counts UTF-8 characters (Unicode scalar values).
    advance(if (start < 0) Int.MAX_VALUE else start)
    val anchor = offset
    advance(length)
    return TextEditEvent.Compose(text, TextRange(anchor, offset))
}

internal class SdlInputBridge(private val window: SDLWindow, private val ui: UiComposition) : AutoCloseable {
    private val windowId = window.id
    private val videoDriver = SDL.getCurrentVideoDriver()
    private val setArea by lazy(LazyThreadSafetyMode.NONE) { textInputAreaSetter(window) }
    private var activeField: BasicTextFieldNode? = null
    private var lastArea: SdlInputArea? = null
    private val onPreedit: (Int, TextEditEvent) -> Unit = { id, event ->
        if (id == windowId) ui.editText(event)
    }
    private val systemEditor = observeSystemEditor(window) { event ->
        if (activeField != null && activeField === ui.focusedNode) ui.editText(event)
    }

    fun pollEvent(): SDLEvent? {
        val event = pollSdlInput(onPreedit) ?: return null
        handleEvent(event)
        return event
    }

    /** Applies the window-scoped text and focus portion of a polled SDL event. */
    fun handleEvent(event: SDLEvent) {
        when {
            event is SDLEvent.TextInput && event.windowId == windowId -> ui.textInput(event.text)
            event is SDLEvent.Window && event.windowId == windowId && event.type == SDLWindowEventType.FOCUS_LOST -> ui.clearFocus()
        }
    }

    fun sync(primaryPress: Offset? = null) {
        val field = ui.focusedNode as? BasicTextFieldNode
        if (activeField != null && activeField !== field) stop()
        if (field == null) return
        val setter = setArea
        val caret = field.caretBoundsInRoot
        if (setter != null && caret != null && ui.root.width > 0 && ui.root.height > 0) {
            val editor = ui.textInputBounds
            val size = window.size
            if (editor != null && !editor.isEmpty && size.x > 0 && size.y > 0) {
                val area = inputArea(editor, caret, size.x.toDouble() / ui.root.width,
                    size.y.toDouble() / ui.root.height, systemEditor?.availableHeight)
                if (area != lastArea && setter(area)) lastArea = area
            }
        }
        val tappedEditor = primaryPress != null && ui.textInputBounds?.contains(primaryPress) == true
        // Android can hide its IME with Back while SDL keeps the editing session active.
        if (activeField == null || tappedEditor && (videoDriver == "android" || !SDL.textInputActive(windowId))) {
            if (startSdlTextInput(window, field.singleLine)) activeField = field
        }
    }

    private fun stop() {
        if (activeField != null) SDL.stopTextInput(windowId)
        if (lastArea != null) setArea?.invoke(null)
        activeField = null
        lastArea = null
    }

    override fun close() {
        systemEditor?.close()
        stop()
    }
}
