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

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.*
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowFlags
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import sdl3.SDL_Event
import sdl3.SDL_PushEvent
import sdl3.SDL_GetTextInputArea
import sdl3.SDL_Rect
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.test.*

class SdlCandidateAreaTest {
    private fun readArea(window: SDLWindow): SdlInputArea = memScoped {
        val rect = alloc<SDL_Rect>()
        val cursor = alloc<IntVar>()
        assertTrue(SDL_GetTextInputArea(window.nativePtr, rect.ptr, cursor.ptr), SDL.error())
        SdlInputArea(rect.x, rect.y, rect.w, rect.h, cursor.value)
    }

    @Test
    fun nativeCandidateAreaFollowsCaretLayoutAndWindowScale() {
        SDL.setMainReady()
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Input area", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                UiComposition().use { ui ->
                    val gap = mutableStateOf(8)
                    ui.setContent {
                        Column(Modifier.padding(start = 16.dp)) {
                            Spacer(Modifier.height(gap.value.dp))
                            BasicTextField("one\ntwo", {}, Modifier.size(180.dp, 80.dp).padding(start = 6.dp, top = 3.dp))
                        }
                    }
                    val width = 320
                    val height = 300
                    ui.render(width, height)
                    ui.keyEvent(KeyEvent(Key.Tab, true))
                    SdlInputBridge(window, ui).use { bridge ->
                        fun renderArea(): SdlInputArea {
                            ui.render(width, height)
                            bridge.sync()
                            val field = assertNotNull(ui.focusedNode).bounds
                            val caret = assertNotNull(ui.textInputCaretBounds)
                            val logical = window.size
                            val sx = logical.x.toDouble() / width
                            val sy = logical.y.toDouble() / height
                            val actual = readArea(window)
                            assertEquals(floor(field.left * sx).toInt(), actual.x)
                            assertEquals(ceil(field.right * sx).toInt(), actual.x + actual.width)
                            assertEquals(floor(caret.top * sy).toInt(), actual.y)
                            assertEquals(ceil(caret.bottom * sy).toInt(), actual.y + actual.height)
                            assertEquals((caret.left * sx).roundToInt(), actual.x + actual.cursor)
                            return actual
                        }
                        val first = renderArea()
                        ui.keyEvent(KeyEvent(Key.End, true))
                        val end = renderArea()
                        assertTrue(end.cursor > first.cursor)
                        assertTrue(end.y > first.y)
                        gap.value = 38
                        val moved = renderArea()
                        assertEquals(end.y + 10, moved.y)
                        assertEquals(end.cursor, moved.cursor)
                        while (bridge.pollEvent() != null) { /* Drain window creation events. */ }
                        memScoped {
                            val event = alloc<SDL_Event>()
                            fun pushEdit(text: String) {
                                event.edit.type = SDLEventType.TEXT_EDITING.toUInt()
                                event.edit.reserved = 0u
                                event.edit.timestamp = 0uL
                                event.edit.windowID = window.id.toUInt()
                                event.edit.text = text.cstr.ptr
                                event.edit.start = 1
                                event.edit.length = 1
                                assertTrue(SDL_PushEvent(event.ptr), SDL.error())
                            }
                            pushEdit("old")
                            SDL.flushEvents(SDLEventType.TEXT_EDITING, SDLEventType.TEXT_EDITING)
                            val marker = 0x8017
                            event.type = marker.toUInt()
                            assertTrue(SDL_PushEvent(event.ptr), SDL.error())
                            pushEdit("😀字")
                            var sawMarker = false
                            while (true) {
                                val polled = bridge.pollEvent() ?: break
                                if (polled is SDLEvent.Unknown && polled.type == marker) {
                                    sawMarker = true
                                    assertNull(ui.textInputState?.composing)
                                }
                            }
                            assertTrue(sawMarker)
                            val state = assertNotNull(ui.textInputState)
                            assertEquals("one\ntwo😀字", state.text)
                            assertEquals(TextRange(7, 10), state.composing)
                            assertEquals(TextRange(9, 10), state.selection)
                        }
                        ui.clearFocus()
                        bridge.sync()
                        assertEquals(SdlInputArea(0, 0, 0, 0, 0), readArea(window))
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }
}
