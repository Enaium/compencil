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

import cn.enaium.sdl.SDLWindow
import com.sun.jna.Function
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.WString

/** Resolve only symbols in a live module whose SDL_GetWindowFromID returns the binding's exact window. */
internal fun liveSdlWindowFunction(window: SDLWindow, symbol: String): Function? {
    fun verified(lookup: (String) -> Function?): Function? {
        val getWindow = lookup("SDL_GetWindowFromID") ?: return null
        if (Pointer.nativeValue(getWindow.invokePointer(arrayOf(window.id))) != window.ptr) return null
        return lookup(symbol)
    }
    try {
        if (Platform.isWindows()) {
            val kernel = NativeLibrary.getInstance("kernel32")
            val handle = kernel.getFunction("GetModuleHandleW", Function.ALT_CONVENTION)
            val address = kernel.getFunction("GetProcAddress", Function.ALT_CONVENTION)
            for (name in listOf("sdl_jni.dll", "SDL3.dll")) {
                val module = handle.invokePointer(arrayOf(WString(name))) ?: continue
                val result = verified { key -> address.invokePointer(arrayOf(module, key))?.let { Function.getFunction(it) } }
                if (result != null) return result
            }
            return null
        }
        val file = System.mapLibraryName("sdl_jni")
        val candidates = if (Platform.isMac()) {
            // The desktop binding extracts its bundled, statically linked JNI image to a hashed path.
            val process = NativeLibrary.getProcess()
            val count = process.getFunction("_dyld_image_count").invokeInt(emptyArray())
            val name = process.getFunction("_dyld_get_image_name")
            (0 until count).mapNotNull { name.invokePointer(arrayOf(it))?.getString(0) }.filter { it.substringAfterLast('/') == file }
        } else if (Platform.isAndroid()) {
            // Android's class loader maps this logical name to the library inside the installed APK.
            listOf("sdl_jni")
        } else listOf(file, "libSDL3.so")
        // RTLD_LAZY | RTLD_NOLOAD restricts lookup to existing SDL images.
        val flags = 1 or if (Platform.isMac()) 0x10 else 0x4
        for (name in candidates) {
            try {
                val library = NativeLibrary.getInstance(name, mapOf(Library.OPTION_OPEN_FLAGS to flags))
                verified { key -> library.getFunction(key) }?.let { return it }
            } catch (_: UnsatisfiedLinkError) {
                // The loaded image can hide its SDL symbols or use a different name.
            }
        }
    } catch (_: UnsatisfiedLinkError) {
        // This process has no accessible live-module lookup API.
    }
    return null
}

internal actual fun textInputAreaSetter(window: SDLWindow): ((SdlInputArea?) -> Boolean)? {
    val set = liveSdlWindowFunction(window, "SDL_SetTextInputArea") ?: return null
    val handle = Pointer(window.ptr)
    fun apply(rect: Pointer?, cursor: Int): Boolean = set.invoke(Byte::class.javaPrimitiveType, arrayOf(handle, rect, cursor)) != 0.toByte()
    return { area ->
        if (area == null) apply(null, 0) else Memory(16).use { rect ->
            rect.setInt(0, area.x)
            rect.setInt(4, area.y)
            rect.setInt(8, area.width)
            rect.setInt(12, area.height)
            apply(rect, area.cursor)
        }
    }
}
