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
 * [isPreciseWheel] marks high-resolution trackpad/precise wheel deltas, which
 * are smoothed and glide instead of jumping per event.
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
    val isPreciseWheel: Boolean = false,
)

/** The kind of device that produced a pointer event. */
enum class PointerType {
    Mouse,
    Touch,
    Stylus,
    Unknown,
}

/** One historical pointer position recorded between two delivered samples. */
data class HistoricalChange(
    val uptimeMillis: Long,
    val position: Offset,
)

/** Shared consumption flag visible to every node in one pointer dispatch. */
internal class PointerConsumption {
    var consumed: Boolean = false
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
    val pressure: Float = 1f,
    val isPrimary: Boolean = true,
    val historical: List<HistoricalChange> = emptyList(),
) {

    private var consumedLocally: Boolean = false
    internal var consumption: PointerConsumption? = null

    var consumed: Boolean
        get() = consumption?.consumed ?: consumedLocally
        private set(value) {
            consumedLocally = value
            if (value) consumption?.consumed = true
        }

    val isConsumed: Boolean get() = consumed

    /** True when this pointer went from released to pressed in this event. */
    val changedToDown: Boolean get() = pressed && !previousPressed

    /** True when this pointer went from pressed to released in this event. */
    val changedToUp: Boolean get() = !pressed && previousPressed

    /** The difference between this sample and the previous sample. */
    fun positionChange(): Offset = position - previousPosition

    /** The difference in node-local coordinates. */
    fun localPositionChange(): Offset = localPosition - localPreviousPosition

    /** The position delta unless another handler already consumed this change. */
    fun positionChangeIgnoreConsumed(): Offset = if (isConsumed) Offset.Zero else positionChange()

    /** The local position delta unless another handler already consumed this change. */
    fun localPositionChangeIgnoreConsumed(): Offset = if (isConsumed) Offset.Zero else localPositionChange()

    /** Marks this change consumed when the pointer actually moved. */
    fun consumePositionChange(): Boolean {
        if (position == previousPosition) return false
        consume()
        return true
    }

    /** Marks this change consumed when the local pointer actually moved. */
    fun consumeLocalPositionChange(): Boolean {
        if (localPosition == localPreviousPosition) return false
        consume()
        return true
    }

    /**
     * True when the local pointer position is outside this node's bounds plus
     * the optional touch padding.
     */
    fun isOutOfBounds(extendedTouchPadding: Float = 0f): Boolean {
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        return localPosition.x < -extendedTouchPadding ||
            localPosition.y < -extendedTouchPadding ||
            localPosition.x > width + extendedTouchPadding ||
            localPosition.y > height + extendedTouchPadding
    }

    fun consume() {
        consumedLocally = true
        consumption?.consumed = true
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
    // Letters (layout-independent logical keys).
    A, B, C, D, E, F, G, H, I, J, K, L, M, N, O, P, Q, R, S, T, U, V, W, X, Y, Z,

    // Digits.
    Digit0, Digit1, Digit2, Digit3, Digit4, Digit5, Digit6, Digit7, Digit8, Digit9,

    // Printable punctuation.
    Exclaim, DoubleQuote, Hash, Dollar, Percent, Ampersand, Apostrophe,
    LeftParen, RightParen, Asterisk, Plus, Comma, Minus, Period, Slash,
    Colon, Semicolon, Less, Equals, Greater, Question, At,
    LeftBracket, Backslash, RightBracket, Caret, Underscore, Grave,
    LeftBrace, Pipe, RightBrace, Tilde,

    // Editing and navigation.
    Escape, Tab, Enter, Space, Backspace, Delete, Insert,
    ArrowLeft, ArrowRight, ArrowUp, ArrowDown, Home, End, PageUp, PageDown,

    // Function, lock, and system keys.
    CapsLock, NumLock, ScrollLock, PrintScreen, Pause, Application,
    F1, F2, F3, F4, F5, F6, F7, F8, F9, F10, F11, F12,
    F13, F14, F15, F16, F17, F18, F19, F20, F21, F22, F23, F24,

    // Modifier keys.
    LeftShift, RightShift, LeftCtrl, RightCtrl, LeftAlt, RightAlt, LeftMeta, RightMeta,

    // Keypad keys.
    KeypadDivide, KeypadMultiply, KeypadMinus, KeypadPlus, KeypadEnter,
    Keypad0, Keypad1, Keypad2, Keypad3, Keypad4, Keypad5, Keypad6, Keypad7, Keypad8, Keypad9,
    KeypadPeriod, KeypadEquals,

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
