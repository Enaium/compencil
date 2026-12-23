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
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType

internal actual fun pollSdlInput(onPreedit: (Int, TextEditEvent) -> Unit): SDLEvent? = SDL.pollEventRaw()?.use { raw ->
    val event = raw.ptr
    val type = SdlJni.eventInt(event, 0)
    val timestamp = SdlJni.eventLong(event, 8).toULong()
    // In SDL 3 these event structures share type, reserved, timestamp and windowID.
    // All scalar mouse/window/key fields below have fixed-width layouts on 32- and 64-bit ABIs.
    // The JNI binding has no public raw-to-typed converter. Mirror its complete JVM/Android switch.
    when (type) {
        SDLEventType.QUIT -> SDLEvent.Quit(timestamp)
        in SDLEventType.WINDOW_FIRST until SDLEventType.KEY_FIRST ->
            SDLEvent.Window(timestamp, SdlJni.eventInt(event, 16), type,
                SdlJni.eventInt(event, 20), SdlJni.eventInt(event, 24))
        SDLEventType.KEY_DOWN, SDLEventType.KEY_UP -> SDLEvent.Key(
            timestamp, SdlJni.eventInt(event, 16), down = SdlJni.eventByte(event, 36) != 0.toByte(),
            repeat = SdlJni.eventByte(event, 37) != 0.toByte(),
            keycode = SdlJni.eventInt(event, 28), scancode = SdlJni.eventInt(event, 24),
            modifiers = SdlJni.eventInt(event, 32) and 0xffff,
        )
        SDLEventType.MOUSE_MOTION -> SDLEvent.MouseMotion(
            timestamp, SdlJni.eventInt(event, 16), SdlJni.eventFloat(event, 28),
            SdlJni.eventFloat(event, 32), SdlJni.eventFloat(event, 36), SdlJni.eventFloat(event, 40),
        )
        SDLEventType.MOUSE_BUTTON_DOWN, SDLEventType.MOUSE_BUTTON_UP -> SDLEvent.MouseButton(
            timestamp, SdlJni.eventInt(event, 16), down = SdlJni.eventByte(event, 25) != 0.toByte(),
            button = SdlJni.eventByte(event, 24).toInt() and 0xff,
            clicks = SdlJni.eventByte(event, 26).toInt() and 0xff,
            x = SdlJni.eventFloat(event, 28), y = SdlJni.eventFloat(event, 32),
        )
        SDLEventType.MOUSE_WHEEL -> SDLEvent.MouseWheel(
            timestamp, SdlJni.eventInt(event, 16), SdlJni.eventFloat(event, 24),
            SdlJni.eventFloat(event, 28), SdlJni.eventInt(event, 32),
        )
        SDLEventType.FINGER_DOWN, SDLEventType.FINGER_UP, SDLEventType.FINGER_MOTION,
        SDL_EVENT_FINGER_CANCELED -> SDLEvent.TouchFinger(
            timestamp = timestamp,
            touchId = SdlJni.eventLong(event, 16).toULong(),
            fingerId = SdlJni.eventLong(event, 24).toULong(),
            type = type,
            x = SdlJni.eventFloat(event, 32),
            y = SdlJni.eventFloat(event, 36),
            dx = SdlJni.eventFloat(event, 40),
            dy = SdlJni.eventFloat(event, 44),
            pressure = SdlJni.eventFloat(event, 48),
        )
        SDLEventType.TEXT_INPUT, SDLEventType.TEXT_EDITING -> {
            val text = SdlJni.eventTextUtf8(event)?.decodeToString().orEmpty()
            val windowId = SdlJni.eventInt(event, 16)
            if (type == SDLEventType.TEXT_INPUT) SDLEvent.TextInput(timestamp, windowId, text) else {
                onPreedit(windowId, preeditEvent(text, SdlJni.eventTextStart(event), SdlJni.eventTextLength(event)))
                SDLEvent.Unknown(timestamp, type)
            }
        }
        else -> SDLEvent.Unknown(timestamp, type)
    }
}
