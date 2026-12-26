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

import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLProperties
import cn.enaium.sdl.SDLWindow

internal expect fun startSdlTextInput(window: SDLWindow, singleLine: Boolean): Boolean

internal expect fun stopSdlTextInput(window: SDLWindow)

internal inline fun withTextInputProperties(singleLine: Boolean, start: (UInt) -> Boolean): Boolean {
    val properties = SDLProperties.create()
    if (properties == 0uL) return false
    try {
        // SDL's Android input connection consults this hint separately when the IME sends Return.
        if (SDL.getCurrentVideoDriver() == "android") {
            SDL.setHint("SDL_RETURN_KEY_HIDES_IME", if (singleLine) "1" else "0")
        }
        // SDL converts string properties when its typed number and boolean getters read them.
        // The KMP binding's general setProperty stores a pointer, which those getters cannot read.
        return SDLProperties.setStringProperty(properties, "SDL.textinput.capitalization", "0") &&
            SDLProperties.setStringProperty(properties, "SDL.textinput.multiline", if (singleLine) "false" else "true") &&
            start(properties.toUInt())
    } finally {
        SDLProperties.destroy(properties)
    }
}
