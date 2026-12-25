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

import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowEventType
import cn.enaium.sdl.SDLWindowFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SdlLiveResizeWatcherTest {
    @Test
    fun watcherRendersInlineForLiveResizeEventsOfItsWindow() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Resize", 96, 64, SDLWindowFlags.HIDDEN).use { window ->
                window.show()
                assertNotNull(SDL.pollEventRaw()).use { raw ->
                    while (SDL.pollEvent() != null) { /* Drain window creation events. */ }
                    val ptr = raw.ptr
                    var renders = 0
                    var failure: Throwable? = null
                    SdlLiveResizeWatcher(
                        windowId = window.id,
                        render = { renders++ },
                        onError = { failure = it },
                    ).also { watcher ->
                        watcher.start()
                        try {
                            fun push(type: Int, windowId: Int, data1: Int = 0) {
                                SdlJni.eventClear(ptr, 128)
                                SdlJni.eventSetInt(ptr, 0, type)
                                SdlJni.eventSetInt(ptr, 16, windowId)
                                SdlJni.eventSetInt(ptr, 20, data1)
                                assertTrue(SDL.pushEvent(raw), SDL.error())
                            }

                            push(SDLWindowEventType.EXPOSED, window.id, data1 = 1)
                            assertEquals(1, renders, "Cocoa live-resize timer frame")

                            push(SDLWindowEventType.PIXEL_SIZE_CHANGED, window.id + 1)
                            assertEquals(1, renders, "Other windows must not trigger this watcher")

                            push(SDLWindowEventType.PIXEL_SIZE_CHANGED, window.id)
                            assertEquals(2, renders, "Drawable resize must render immediately")

                            push(SDLWindowEventType.EXPOSED, window.id, data1 = 0)
                            assertEquals(2, renders, "A plain expose event is left to the main loop")
                        } finally {
                            watcher.close()
                        }
                    }
                    assertEquals(null, failure)
                }
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun watcherCanPresentAFrameFromInsideTheEventDispatch() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SdlDeviceWindow.openExact(
                WindowConfig("Resize render", 64, 48),
                SdlRendererPreference.Software,
                hidden = true,
            ).use { surface ->
                UiComposition().use { ui ->
                    ui.setContent { Box(Modifier.fillMaxSize()) {} }
                    surface.window.show()
                    assertNotNull(SDL.pollEventRaw()).use { raw ->
                        while (SDL.pollEvent() != null) { /* Drain window creation events. */ }
                        var renders = 0
                        var failure: Throwable? = null
                        SdlLiveResizeWatcher(
                            windowId = surface.window.id,
                            render = {
                                val output = surface.window.sizeInPixels
                                val list = ui.render(output.x, output.y)
                                assertTrue(surface.drawFrame(list, output.x, output.y, direct = true))
                                renders++
                            },
                            onError = { failure = it },
                        ).also { watcher ->
                            watcher.start()
                            try {
                                SdlJni.eventClear(raw.ptr, 128)
                                SdlJni.eventSetInt(raw.ptr, 0, SDLWindowEventType.PIXEL_SIZE_CHANGED)
                                SdlJni.eventSetInt(raw.ptr, 16, surface.window.id)
                                assertTrue(SDL.pushEvent(raw), SDL.error())
                                assertEquals(1, renders)
                            } finally {
                                watcher.close()
                            }
                        }
                        assertEquals(null, failure)
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }
}
