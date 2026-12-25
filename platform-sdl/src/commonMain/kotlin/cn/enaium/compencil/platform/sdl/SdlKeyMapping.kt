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

import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLKeycode
import cn.enaium.sdl.SDLKeymod

/** Whether this key event is the macOS Cmd+W window-hide shortcut. */
internal fun SDLEvent.Key.hidesWindowOnMacShortcut(): Boolean =
    down && !repeat && keycode == SDLKeycode.W && modifiers and SDLKeymod.GUI != 0

private val digitKeys = arrayOf(
    Key.Digit0, Key.Digit1, Key.Digit2, Key.Digit3, Key.Digit4,
    Key.Digit5, Key.Digit6, Key.Digit7, Key.Digit8, Key.Digit9,
)

internal fun SDLEvent.Key.toUiKey(): KeyEvent {
    val key = when (keycode) {
        SDLKeycode.A -> Key.A
        SDLKeycode.B -> Key.B
        SDLKeycode.C -> Key.C
        SDLKeycode.D -> Key.D
        SDLKeycode.E -> Key.E
        SDLKeycode.F -> Key.F
        SDLKeycode.G -> Key.G
        SDLKeycode.H -> Key.H
        SDLKeycode.I -> Key.I
        SDLKeycode.J -> Key.J
        SDLKeycode.K -> Key.K
        SDLKeycode.L -> Key.L
        SDLKeycode.M -> Key.M
        SDLKeycode.N -> Key.N
        SDLKeycode.O -> Key.O
        SDLKeycode.P -> Key.P
        SDLKeycode.Q -> Key.Q
        SDLKeycode.R -> Key.R
        SDLKeycode.S -> Key.S
        SDLKeycode.T -> Key.T
        SDLKeycode.U -> Key.U
        SDLKeycode.V -> Key.V
        SDLKeycode.W -> Key.W
        SDLKeycode.X -> Key.X
        SDLKeycode.Y -> Key.Y
        SDLKeycode.Z -> Key.Z
        in SDLKeycode.KEY_0_START..SDLKeycode.KEY_0_END -> digitKeys[keycode - SDLKeycode.KEY_0_START]

        SDLKeycode.RETURN -> Key.Enter
        SDLKeycode.ESCAPE -> Key.Escape
        SDLKeycode.BACKSPACE -> Key.Backspace
        SDLKeycode.TAB -> Key.Tab
        SDLKeycode.SPACE -> Key.Space
        SDLKeycode.DELETE -> Key.Delete
        SDLKeycode.EXCLAIM -> Key.Exclaim
        SDLKeycode.DBLAPOSTROPHE -> Key.DoubleQuote
        SDLKeycode.HASH -> Key.Hash
        SDLKeycode.DOLLAR -> Key.Dollar
        SDLKeycode.PERCENT -> Key.Percent
        SDLKeycode.AMPERSAND -> Key.Ampersand
        SDLKeycode.APOSTROPHE -> Key.Apostrophe
        SDLKeycode.LEFTPAREN -> Key.LeftParen
        SDLKeycode.RIGHTPAREN -> Key.RightParen
        SDLKeycode.ASTERISK -> Key.Asterisk
        SDLKeycode.PLUS -> Key.Plus
        SDLKeycode.COMMA -> Key.Comma
        SDLKeycode.MINUS -> Key.Minus
        SDLKeycode.PERIOD -> Key.Period
        SDLKeycode.SLASH -> Key.Slash
        SDLKeycode.COLON -> Key.Colon
        SDLKeycode.SEMICOLON -> Key.Semicolon
        SDLKeycode.LESS -> Key.Less
        SDLKeycode.EQUALS -> Key.Equals
        SDLKeycode.GREATER -> Key.Greater
        SDLKeycode.QUESTION -> Key.Question
        SDLKeycode.AT -> Key.At
        SDLKeycode.LEFTBRACKET -> Key.LeftBracket
        SDLKeycode.BACKSLASH -> Key.Backslash
        SDLKeycode.RIGHTBRACKET -> Key.RightBracket
        SDLKeycode.CARET -> Key.Caret
        SDLKeycode.UNDERSCORE -> Key.Underscore
        SDLKeycode.GRAVE -> Key.Grave
        SDLKeycode.LEFTBRACE -> Key.LeftBrace
        SDLKeycode.PIPE -> Key.Pipe
        SDLKeycode.RIGHTBRACE -> Key.RightBrace
        SDLKeycode.TILDE -> Key.Tilde

        SDLKeycode.CAPSLOCK -> Key.CapsLock
        SDLKeycode.F1 -> Key.F1
        SDLKeycode.F2 -> Key.F2
        SDLKeycode.F3 -> Key.F3
        SDLKeycode.F4 -> Key.F4
        SDLKeycode.F5 -> Key.F5
        SDLKeycode.F6 -> Key.F6
        SDLKeycode.F7 -> Key.F7
        SDLKeycode.F8 -> Key.F8
        SDLKeycode.F9 -> Key.F9
        SDLKeycode.F10 -> Key.F10
        SDLKeycode.F11 -> Key.F11
        SDLKeycode.F12 -> Key.F12
        SDLKeycode.F13 -> Key.F13
        SDLKeycode.F14 -> Key.F14
        SDLKeycode.F15 -> Key.F15
        SDLKeycode.F16 -> Key.F16
        SDLKeycode.F17 -> Key.F17
        SDLKeycode.F18 -> Key.F18
        SDLKeycode.F19 -> Key.F19
        SDLKeycode.F20 -> Key.F20
        SDLKeycode.F21 -> Key.F21
        SDLKeycode.F22 -> Key.F22
        SDLKeycode.F23 -> Key.F23
        SDLKeycode.F24 -> Key.F24
        SDLKeycode.PRINTSCREEN -> Key.PrintScreen
        SDLKeycode.SCROLLLOCK -> Key.ScrollLock
        SDLKeycode.PAUSE -> Key.Pause
        SDLKeycode.INSERT -> Key.Insert
        SDLKeycode.HOME -> Key.Home
        SDLKeycode.PAGEUP -> Key.PageUp
        SDLKeycode.END -> Key.End
        SDLKeycode.PAGEDOWN -> Key.PageDown
        SDLKeycode.RIGHT -> Key.ArrowRight
        SDLKeycode.LEFT -> Key.ArrowLeft
        SDLKeycode.DOWN -> Key.ArrowDown
        SDLKeycode.UP -> Key.ArrowUp
        SDLKeycode.NUMLOCKCLEAR -> Key.NumLock
        SDLKeycode.KP_DIVIDE -> Key.KeypadDivide
        SDLKeycode.KP_MULTIPLY -> Key.KeypadMultiply
        SDLKeycode.KP_MINUS -> Key.KeypadMinus
        SDLKeycode.KP_PLUS -> Key.KeypadPlus
        SDLKeycode.KP_ENTER -> Key.KeypadEnter
        SDLKeycode.KP_1 -> Key.Keypad1
        SDLKeycode.KP_2 -> Key.Keypad2
        SDLKeycode.KP_3 -> Key.Keypad3
        SDLKeycode.KP_4 -> Key.Keypad4
        SDLKeycode.KP_5 -> Key.Keypad5
        SDLKeycode.KP_6 -> Key.Keypad6
        SDLKeycode.KP_7 -> Key.Keypad7
        SDLKeycode.KP_8 -> Key.Keypad8
        SDLKeycode.KP_9 -> Key.Keypad9
        SDLKeycode.KP_0 -> Key.Keypad0
        SDLKeycode.KP_PERIOD -> Key.KeypadPeriod
        SDLKeycode.APPLICATION -> Key.Application
        SDLKeycode.KP_EQUALS -> Key.KeypadEquals
        SDLKeycode.LCTRL -> Key.LeftCtrl
        SDLKeycode.LSHIFT -> Key.LeftShift
        SDLKeycode.LALT -> Key.LeftAlt
        SDLKeycode.LGUI -> Key.LeftMeta
        SDLKeycode.RCTRL -> Key.RightCtrl
        SDLKeycode.RSHIFT -> Key.RightShift
        SDLKeycode.RALT -> Key.RightAlt
        SDLKeycode.RGUI -> Key.RightMeta
        else -> Key.Unknown
    }
    return KeyEvent(
        key = key,
        isPressed = down,
        isShiftPressed = modifiers and SDLKeymod.SHIFT != 0,
        isCtrlPressed = modifiers and SDLKeymod.CTRL != 0,
        isAltPressed = modifiers and SDLKeymod.ALT != 0,
        isMetaPressed = modifiers and SDLKeymod.GUI != 0,
    )
}
