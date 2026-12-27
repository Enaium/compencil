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

import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.Text
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEventRaw
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLKeycode
import cn.enaium.sdl.SDLWindowFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SdlHostRecoveryTest {
    @Test
    fun savedStateStoreRestoresAndPersistsCompositionState() {
        var saved: cn.enaium.compencil.lifecycle.viewmodel.SavedState? = null
        val firstApp = SdlApplication(
            SdlRendererPreference.Software,
            savedStateStore = object : SdlSavedStateStore {
                override fun load(): cn.enaium.compencil.lifecycle.viewmodel.SavedState? = null
                override fun save(state: cn.enaium.compencil.lifecycle.viewmodel.SavedState) {
                    saved = state
                }
            },
        )
        firstApp.run(WindowConfig("state-save", 80, 60)) {
            val count = rememberSaveable { mutableIntStateOf(0) }
            Text(count.intValue.toString())
            LaunchedEffect(Unit) {
                count.intValue = 5
                withFrameNanos { }
                firstApp.requestExit()
            }
        }
        val stored = saved
        assertTrue(stored != null, "The store must receive saved composition state")

        var restored = -1
        val secondApp = SdlApplication(
            SdlRendererPreference.Software,
            savedStateStore = object : SdlSavedStateStore {
                override fun load() = stored
                override fun save(state: cn.enaium.compencil.lifecycle.viewmodel.SavedState) {}
            },
        )
        secondApp.run(WindowConfig("state-restore", 80, 60)) {
            val count = rememberSaveable { mutableIntStateOf(0) }
            restored = count.intValue
            LaunchedEffect(Unit) { withFrameNanos { secondApp.requestExit() } }
        }
        assertEquals(5, restored)
    }

    @Test
    fun changingFramesReuseTheUnchangedLabelMask() {
        var labelLayouts = 0
        val drawnValues = mutableListOf<String>()
        val text = object : TextEngine {
            override fun layout(request: TextMeasureRequest): TextLayout {
                if (request.text == "Label") labelLayouts++ else drawnValues.add(request.text)
                return BitmapTextEngine.layout(request)
            }
        }
        val host = SdlApplication(SdlRendererPreference.Software)
        host.run(WindowConfig("Animated labels", 100, 80)) {
            val frame = remember { mutableStateOf(0) }
            CompositionLocalProvider(LocalTextEngine provides text) {
                Column {
                    Text("Label")
                    Text(frame.value.toString())
                }
            }
            LaunchedEffect(Unit) {
                for (step in 1..5) withFrameNanos { frame.value = step }
                withFrameNanos { host.requestExit() }
            }
        }
        assertEquals(1, labelLayouts)
        assertTrue(drawnValues.containsAll(listOf("1", "2", "3", "4", "5")))
    }

    @Test
    fun discardedWindowDoesNotEndTheActiveWindowLoop() {
        val app = SdlApplication()
        var presented = false
        app.run(WindowConfig("Active window", 40, 30)) {
            BasicTextField("Gallery", {})
            LaunchedEffect(Unit) {
                try {
                    SDL.createWindow("Discarded candidate", 8, 8, SDLWindowFlags.HIDDEN).close()
                    withFrameNanos { }
                    withFrameNanos { presented = app.readPixels() != null }
                } finally {
                    app.requestExit()
                }
            }
        }
        assertTrue(presented, "The host must keep presenting after SDL destroys another window")
    }

    @Test fun queuedRendererResetKeepsFocusedFieldAndItsRunningEffect() {
        val app = SdlApplication(SdlRendererPreference.Software)
        val interaction = MutableInteractionSource()
        var starts = 0
        var ownedEvent: SDLEventRaw? = null
        var focusedBefore = false
        var focusedAfter = false
        var invalidated = false
        var redraw = false
        var eventError: Throwable? = null
        try {
            app.run(WindowConfig("reset-queue", 40, 30)) {
                // SDL returns an owned SDL_Event. Reuse the queued window event's storage for two synthetic inputs.
                val event = remember { checkNotNull(SDL.pollEventRaw()).also { ownedEvent = it } }
                BasicTextField("focused", {}, interactionSource = interaction)
                LaunchedEffect(Unit) {
                    try {
                        if (++starts != 1) return@LaunchedEffect
                        withFrameNanos { }
                        SdlJni.eventClear(event.ptr, 128) // sizeof(SDL_Event) in SDL3.
                        SdlJni.eventSetInt(event.ptr, 0, SDLEventType.KEY_DOWN)
                        SdlJni.eventSetInt(event.ptr, 28, SDLKeycode.TAB) // SDL_KeyboardEvent.key
                        SdlJni.eventSetByte(event.ptr, 36, 1) // SDL_KeyboardEvent.down
                        check(SDL.pushEvent(event))
                        withFrameNanos { }
                        focusedBefore = interaction.focused && app.readPixels() != null
                        SdlJni.eventSetInt(event.ptr, 0, 0x2001) // SDL_EVENT_RENDER_DEVICE_RESET
                        check(SDL.pushEvent(event))
                        withFrameNanos { }
                        invalidated = app.readPixels() == null
                        focusedAfter = interaction.focused
                        withFrameNanos { }
                        redraw = app.readPixels()?.rgba?.isNotEmpty() == true
                    } catch (failure: Throwable) {
                        eventError = failure
                    } finally {
                        app.requestExit()
                    }
                }
            }
        } finally { ownedEvent?.close() }
        eventError?.let { throw it }
        assertEquals(1, starts)
        assertTrue(focusedBefore, "Tab should focus the text field before reset")
        assertTrue(invalidated, "The reset event should invalidate the previous framebuffer")
        assertTrue(focusedAfter, "The same field should retain focus on the recovered device")
        assertTrue(redraw, "The recovered surface should present a readable frame")
    }
}
