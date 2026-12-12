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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import sdl3.SDL_Event
import sdl3.SDL_EventAction
import sdl3.SDL_HasEvent
import sdl3.SDL_PeepEvents
import sdl3.SDL_PollEvent
import sdl3.SDL_Rect
import sdl3.SDL_SetTextInputArea

internal actual fun textInputAreaSetter(window: SDLWindow): ((SdlInputArea?) -> Boolean)? = { area ->
    if (area == null) SDL_SetTextInputArea(window.nativePtr, null, 0) else memScoped {
        val rect = alloc<SDL_Rect>()
        rect.x = area.x
        rect.y = area.y
        rect.w = area.width
        rect.h = area.height
        SDL_SetTextInputArea(window.nativePtr, rect.ptr, area.cursor)
    }
}

internal actual fun pollSdlInput(onPreedit: (Int, TextEditEvent) -> Unit): SDLEvent? {
    val editing = SDLEventType.TEXT_EDITING.toUInt()
    while (SDL_PollEvent(null)) {
        if (!SDL_HasEvent(editing)) return SDL.pollEvent()
        val preedit = memScoped {
            val event = alloc<SDL_Event>()
            val head = SDL_PeepEvents(event.ptr, 1, SDL_EventAction.SDL_PEEKEVENT, 0u, 0xffffu)
            if (head != 1 || event.type != editing) return SDL.pollEvent()
            // Read the removed event. A flush between the peek and the get cannot supply stale text.
            if (SDL_PeepEvents(event.ptr, 1, SDL_EventAction.SDL_GETEVENT, editing, editing) != 1) return@memScoped null
            val edit = event.edit
            onPreedit(edit.windowID.toInt(), preeditEvent(edit.text?.toKString().orEmpty(), edit.start, edit.length))
            SDLEvent.Unknown(edit.timestamp, SDLEventType.TEXT_EDITING)
        }
        if (preedit != null) return preedit
    }
    return null
}
