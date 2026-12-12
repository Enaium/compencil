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
import com.sun.jna.Pointer
import com.sun.jna.Structure

/** SDL's public SDL_TextEditingEvent ABI. JNA applies the target's pointer alignment. */
@Structure.FieldOrder("type", "reserved", "timestamp", "windowId", "text", "start", "length")
internal class SdlEditingStruct(pointer: Pointer) : Structure(pointer) {
    @JvmField var type = 0
    @JvmField var reserved = 0
    @JvmField var timestamp = 0L
    @JvmField var windowId = 0
    @JvmField var text: Pointer? = null
    @JvmField var start = 0
    @JvmField var length = 0
}

internal actual fun pollSdlInput(onPreedit: (Int, TextEditEvent) -> Unit): SDLEvent? = SDL.pollEventRaw()?.use { raw ->
    val p = Pointer(raw.ptr)
    val type = p.getInt(0)
    val timestamp = p.getLong(8).toULong()
    // In SDL 3 these event structures share type, reserved, timestamp and windowID.
    // All scalar mouse/window/key fields below have fixed-width layouts on 32- and 64-bit ABIs.
    // The JNI binding has no public raw-to-typed converter. Mirror its complete JVM/Android switch.
    when (type) {
        SDLEventType.QUIT -> SDLEvent.Quit(timestamp)
        in SDLEventType.WINDOW_FIRST until SDLEventType.KEY_FIRST ->
            SDLEvent.Window(timestamp, p.getInt(16), type, p.getInt(20), p.getInt(24))
        SDLEventType.KEY_DOWN, SDLEventType.KEY_UP -> SDLEvent.Key(
            timestamp, p.getInt(16), down = p.getByte(36) != 0.toByte(), repeat = p.getByte(37) != 0.toByte(),
            keycode = p.getInt(28), scancode = p.getInt(24), modifiers = p.getShort(32).toInt() and 0xffff,
        )
        SDLEventType.MOUSE_MOTION -> SDLEvent.MouseMotion(
            timestamp, p.getInt(16), p.getFloat(28), p.getFloat(32), p.getFloat(36), p.getFloat(40),
        )
        SDLEventType.MOUSE_BUTTON_DOWN, SDLEventType.MOUSE_BUTTON_UP -> SDLEvent.MouseButton(
            timestamp, p.getInt(16), down = p.getByte(25) != 0.toByte(), button = p.getByte(24).toInt() and 0xff,
            clicks = p.getByte(26).toInt() and 0xff, x = p.getFloat(28), y = p.getFloat(32),
        )
        SDLEventType.MOUSE_WHEEL -> SDLEvent.MouseWheel(timestamp, p.getInt(16), p.getFloat(24), p.getFloat(28), p.getInt(32))
        SDLEventType.TEXT_INPUT, SDLEventType.TEXT_EDITING -> {
            val sample = SdlEditingStruct(p)
            sample.read()
            // SDL supplies standard UTF-8 and the JNI string getter expects modified UTF-8.
            val text = sample.text?.getString(0, "UTF-8").orEmpty()
            if (type == SDLEventType.TEXT_INPUT) SDLEvent.TextInput(timestamp, sample.windowId, text) else {
                onPreedit(sample.windowId, preeditEvent(text, sample.start, sample.length))
                SDLEvent.Unknown(type.toULong(), type)
            }
        }
        else -> SDLEvent.Unknown(type.toULong(), type)
    }
}
