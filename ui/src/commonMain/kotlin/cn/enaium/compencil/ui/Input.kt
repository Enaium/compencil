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
import kotlinx.coroutines.CoroutineScope
import kotlin.time.TimeSource

private val pointerTimeOrigin = TimeSource.Monotonic.markNow()
private fun pointerTimeMillis() = pointerTimeOrigin.elapsedNow().inWholeMilliseconds

enum class PointerEventType {
    Press,
    Move,
    Release,
    Enter,
    Exit,
    Scroll,
}

enum class PointerButton {
    Primary,
    Secondary,
    Middle,
}

/**
 * A platform-independent pointer event. Coordinates are relative to the
 * composition root in device pixels. The wheel deltas are also in device pixels,
 * with positive [scrollDelta] toward the bottom and [scrollDeltaX] toward the right.
 */
data class PointerEvent(
    val type: PointerEventType,
    val position: Offset,
    val button: PointerButton = PointerButton.Primary,
    val scrollDelta: Float = 0f,
    val isPrimary: Boolean = true,
    val uptimeMillis: Long = pointerTimeMillis(),
    val scrollDeltaX: Float = 0f,
    val pointerId: Int = 0,
    val pressure: Float = 1f,
    val pointerType: PointerType = PointerType.Mouse,
)

/** The kind of device that produced a pointer event. */
enum class PointerType {
    Mouse,
    Touch,
    Stylus,
    Unknown,
}

/** A single pointer sample passed to [Modifier.pointerInput] handlers. */
class PointerInputChange(
    val position: Offset,
    val previousPosition: Offset,
    val pressed: Boolean,
    val type: PointerEventType,
    val size: cn.enaium.compencil.geometry.IntSize = cn.enaium.compencil.geometry.IntSize.Zero,
    val localPosition: Offset = position,
    val uptimeMillis: Long = pointerTimeMillis(),
    val coroutineScope: CoroutineScope? = null,
    val id: Int = 0,
    val previousPressed: Boolean = pressed,
    val pointerType: PointerType = PointerType.Mouse,
    val localPreviousPosition: Offset = localPosition,
    val button: PointerButton = PointerButton.Primary,
) {

    var consumed: Boolean = false
        private set

    val isConsumed: Boolean get() = consumed

    /** True when this pointer went from released to pressed in this event. */
    val changedToDown: Boolean get() = pressed && !previousPressed

    /** True when this pointer went from pressed to released in this event. */
    val changedToUp: Boolean get() = !pressed && previousPressed

    fun consume() {
        consumed = true
    }
}

/** Programmatic focus handle bound to the node carrying [Modifier.focusRequester]. */
class FocusRequester {
    internal var node: UiNode? = null

    fun requestFocus() {
        val target = node ?: return
        target.composition.requestFocus(target)
    }

    /** Captures focus for this node without changing which node is focused. */
    fun captureFocus(): Boolean {
        val target = node ?: return false
        return target.composition.inputDispatcher.captureFocus(target)
    }

    /** Releases captured focus from this node. */
    fun freeFocus(): Boolean {
        val target = node ?: return false
        return target.composition.inputDispatcher.freeFocus(target)
    }

    /** Moves focus to this node if it can currently take focus. */
    fun saveFocus(): Boolean {
        val target = node ?: return false
        if (!target.composition.inputDispatcher.canFocus(target)) return false
        target.composition.requestFocus(target)
        return target.composition.focusedNode === target
    }
}

enum class Key {
    Tab,
    Enter,
    Space,
    Escape,
    Backspace,
    Delete,
    ArrowLeft,
    ArrowRight,
    ArrowUp,
    ArrowDown,
    Home,
    End,
    A,
    C,
    V,
    X,
    Y,
    Z,
    Unknown,
}

data class KeyEvent(
    val key: Key,
    val isPressed: Boolean,
    val isShiftPressed: Boolean = false,
    val isCtrlPressed: Boolean = false,
    val isAltPressed: Boolean = false,
    val isMetaPressed: Boolean = false,
)

/** A directed range of UTF-16 offsets, with an exclusive upper bound. */
data class TextRange(val start: Int, val end: Int = start) {
    val min: Int get() = minOf(start, end)
    val max: Int get() = maxOf(start, end)
    val collapsed: Boolean get() = start == end
    internal fun inText(text: String) = TextRange(text.boundary(start), text.boundary(end))
}

/** The text displayed by a focused editor, including provisional IME text. */
data class TextInputState(val text: String, val selection: TextRange, val composing: TextRange? = null)

sealed interface TextEditEvent {
    data class Commit(val text: String) : TextEditEvent
    /** Selection is relative to the replacement in UTF-16 units. */
    data class Compose(val text: String, val selection: TextRange = TextRange(text.length)) : TextEditEvent
    data object Cancel : TextEditEvent
    data class Select(val range: TextRange) : TextEditEvent
}

internal fun String.boundary(offset: Int): Int {
    val i = offset.coerceIn(0, length)
    return if (i in 1 until length && this[i].isLowSurrogate() && this[i - 1].isHighSurrogate()) i - 1 else i
}

internal fun String.nextBoundary(i: Int): Int = when {
    i >= length -> length
    this[i].isHighSurrogate() && i + 1 < length && this[i + 1].isLowSurrogate() -> i + 2
    else -> i + 1
}
