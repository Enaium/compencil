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
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.*
import cn.enaium.sdl.*
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SdlInputBridgeTest {
    @Test
    fun sdlHostDeliversBothWheelAxesToTheHoveredContent() {
        val app = SdlApplication(SdlRendererPreference.Software)
        var distanceX = 0f
        var distanceY = 0f
        val horizontal = object : ScrollElement {
            override val isHorizontal = true
            override fun scrollBy(delta: Float) { distanceX += delta }
        }
        val vertical = object : ScrollElement {
            override fun scrollBy(delta: Float) { distanceY += delta }
        }
        var ownedEvent: SDLEventRaw? = null
        var pushed = false
        var preciseScale = 48f
        try {
            app.run(WindowConfig("Wheel", 64, 40)) {
                val raw = remember { requireNotNull(SDL.pollEventRaw()).also { ownedEvent = it } }
                Box(Modifier.fillMaxSize().then(vertical).then(horizontal)) {}
                LaunchedEffect(Unit) {
                    try {
                        withFrameNanos { }
                        if (SDL.getCurrentVideoDriver() == "cocoa") preciseScale = 10f
                        SdlJni.eventClear(raw.ptr, 128)
                        SdlJni.eventSetInt(raw.ptr, 0, SDLEventType.MOUSE_MOTION)
                        SdlJni.eventSetFloat(raw.ptr, 28, 8f)
                        SdlJni.eventSetFloat(raw.ptr, 32, 8f)
                        if (!SDL.pushEvent(raw)) return@LaunchedEffect
                        SdlJni.eventClear(raw.ptr, 128)
                        SdlJni.eventSetInt(raw.ptr, 0, SDLEventType.MOUSE_WHEEL)
                        SdlJni.eventSetFloat(raw.ptr, 24, 1f)
                        SdlJni.eventSetFloat(raw.ptr, 28, -1f)
                        pushed = SDL.pushEvent(raw)
                        withFrameNanos { }
                        SdlJni.eventSetFloat(raw.ptr, 24, 0.5f)
                        SdlJni.eventSetFloat(raw.ptr, 28, -0.25f)
                        pushed = pushed && SDL.pushEvent(raw)
                        if (preciseScale == 10f) {
                            // Cocoa precise deltas are smoothed and glide; wait for settle.
                            repeat(30) { withFrameNanos { } }
                        } else {
                            withFrameNanos { }
                        }
                    } finally { app.requestExit() }
                }
            }
        } finally { ownedEvent?.close() }
        assertTrue(pushed)
        // Cocoa precise trackpad deltas are tenths of a point; other SDL
        // backends report scroll steps directly. Smoothing settles at the
        // same total, within subpixel rounding.
        assertTrue(
            abs(distanceX - (48f + 0.5f * preciseScale)) <= 0.1f,
            "horizontal wheel total was $distanceX",
        )
        assertTrue(
            abs(distanceY - (48f + 0.25f * preciseScale)) <= 0.1f,
            "vertical wheel total was $distanceY",
        )
    }

    @Test
    fun sdlHostDeliversTouchFingersAsPointerInput() {
        val app = SdlApplication(SdlRendererPreference.Software)
        var clicks = 0
        var ownedEvent: SDLEventRaw? = null
        var pushed = true
        try {
            app.run(WindowConfig("Touch", 64, 40)) {
                val raw = remember { requireNotNull(SDL.pollEventRaw()).also { ownedEvent = it } }
                Box(Modifier.fillMaxSize().clickable { clicks++ }) {}
                LaunchedEffect(Unit) {
                    try {
                        withFrameNanos { }
                        fun pushTouch(type: Int) {
                            SdlJni.eventClear(raw.ptr, 128)
                            SdlJni.eventSetInt(raw.ptr, 0, type)
                            SdlJni.eventSetLong(raw.ptr, 16, 1L)
                            SdlJni.eventSetLong(raw.ptr, 24, 2L)
                            SdlJni.eventSetFloat(raw.ptr, 32, 0.5f)
                            SdlJni.eventSetFloat(raw.ptr, 36, 0.5f)
                            SdlJni.eventSetFloat(raw.ptr, 48, 1f)
                            pushed = pushed && SDL.pushEvent(raw)
                        }
                        pushTouch(SDLEventType.FINGER_DOWN)
                        withFrameNanos { }
                        pushTouch(SDLEventType.FINGER_UP)
                        withFrameNanos { }
                    } finally {
                        app.requestExit()
                    }
                }
            }
        } finally {
            ownedEvent?.close()
        }
        assertTrue(pushed, SDL.error())
        assertEquals(1, clicks)
    }

    @Test
    fun rawPollingPreservesPinnedNonTextEvents() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Queue", 96, 32, SDLWindowFlags.HIDDEN).use { window ->
                window.show()
                assertNotNull(SDL.pollEventRaw()).use { raw ->
                    while (SDL.pollEvent() != null) { /* Finish the window creation poll cycle. */ }
                    val p = raw.ptr
                    fun compare(type: Int, fill: () -> Unit = {}) {
                        SdlJni.eventClear(p, 128)
                        SdlJni.eventSetInt(p, 0, type)
                        SdlJni.eventSetInt(p, 16, window.id)
                        fill()
                        fun readWith(poll: () -> SDLEvent?): SDLEvent {
                            assertTrue(SDL.pushEvent(raw), SDL.error())
                            val result = assertNotNull(poll())
                            while (poll() != null) { /* Drain the SDL poll sentinel. */ }
                            return result
                        }
                        val reference = readWith(SDL::pollEvent)
                        val decoded = readWith { pollSdlInput { _, _ -> error("Unexpected editing event") } }
                        // SDL timestamps the two independent pushes on arrival.
                        val t = decoded.timestamp
                        val expected = when (reference) {
                            is SDLEvent.Quit -> reference.copy(timestamp = t)
                            is SDLEvent.Key -> reference.copy(timestamp = t)
                            is SDLEvent.Window -> reference.copy(timestamp = t)
                            is SDLEvent.MouseMotion -> reference.copy(timestamp = t)
                            is SDLEvent.MouseButton -> reference.copy(timestamp = t)
                            is SDLEvent.MouseWheel -> reference.copy(timestamp = t)
                            is SDLEvent.TouchFinger -> reference.copy(timestamp = t)
                            else -> reference
                        }
                        assertEquals(expected, decoded)
                    }
                    compare(SDLWindowEventType.CLOSE_REQUESTED) { SdlJni.eventSetInt(p, 20, 14); SdlJni.eventSetInt(p, 24, -9) }
                    for (type in listOf(SDLEventType.KEY_DOWN, SDLEventType.KEY_UP)) compare(type) {
                        SdlJni.eventSetInt(p, 24, 17)
                        SdlJni.eventSetInt(p, 28, SDLKeycode.A)
                        SdlJni.eventSetInt(p, 32, 0x1003)
                        SdlJni.eventSetByte(p, 36, if (type == SDLEventType.KEY_DOWN) 1 else 0)
                        SdlJni.eventSetByte(p, 37, 1)
                    }
                    compare(SDLEventType.MOUSE_MOTION) {
                        SdlJni.eventSetFloat(p, 28, 3.5f); SdlJni.eventSetFloat(p, 32, 8f)
                        SdlJni.eventSetFloat(p, 36, -1.5f); SdlJni.eventSetFloat(p, 40, 7f)
                    }
                    for (type in listOf(SDLEventType.MOUSE_BUTTON_DOWN, SDLEventType.MOUSE_BUTTON_UP)) compare(type) {
                        SdlJni.eventSetByte(p, 24, 3); SdlJni.eventSetByte(p, 25, if (type == SDLEventType.MOUSE_BUTTON_DOWN) 1 else 0)
                        SdlJni.eventSetByte(p, 26, 2); SdlJni.eventSetFloat(p, 28, 4f); SdlJni.eventSetFloat(p, 32, 11f)
                    }
                    compare(SDLEventType.MOUSE_WHEEL) { SdlJni.eventSetFloat(p, 24, -5f); SdlJni.eventSetFloat(p, 28, 2f); SdlJni.eventSetInt(p, 32, 1) }
                    for (type in listOf(SDLEventType.FINGER_DOWN, SDLEventType.FINGER_UP, SDLEventType.FINGER_MOTION)) compare(type) {
                        SdlJni.eventSetLong(p, 16, 0x1122_3344_5566_7788L)
                        SdlJni.eventSetLong(p, 24, 42L)
                        SdlJni.eventSetFloat(p, 32, 0.25f)
                        SdlJni.eventSetFloat(p, 36, 0.75f)
                        SdlJni.eventSetFloat(p, 40, 0.01f)
                        SdlJni.eventSetFloat(p, 44, -0.02f)
                        SdlJni.eventSetFloat(p, 48, 0.6f)
                        SdlJni.eventSetInt(p, 52, window.id)
                    }
                    SdlJni.eventClear(p, 128)
                    SdlJni.eventSetInt(p, 0, SDL_EVENT_FINGER_CANCELED)
                    SdlJni.eventSetLong(p, 16, 7L)
                    SdlJni.eventSetLong(p, 24, 8L)
                    SdlJni.eventSetFloat(p, 32, 0.5f)
                    SdlJni.eventSetFloat(p, 36, 0.5f)
                    assertTrue(SDL.pushEvent(raw), SDL.error())
                    val canceled = assertNotNull(pollSdlInput { _, _ -> error("Unexpected editing event") })
                    assertTrue(canceled is SDLEvent.TouchFinger)
                    assertEquals(SDL_EVENT_FINGER_CANCELED, canceled.type)
                    assertEquals(7UL, canceled.touchId)
                    assertEquals(8UL, canceled.fingerId)
                    while (pollSdlInput { _, _ -> error("Unexpected editing event") } != null) { /* Drain. */ }
                    compare(SDLEventType.RENDER_DEVICE_RESET)
                    compare(SDLEventType.QUIT)
                }
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun sdlEditingPayloadSurvivesPollingAndUsesScalarOffsets() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("ime", 96, 32, SDLWindowFlags.HIDDEN).use { window ->
                UiComposition().use { ui ->
                    val commits = mutableListOf<String>()
                    ui.setContent { BasicTextField("ab", { commits.add(it) }) }
                    ui.render(96, 32)
                    ui.keyEvent(KeyEvent(Key.Tab, true))
                    ui.editText(TextEditEvent.Select(TextRange(1)))
                    SdlInputBridge(window, ui).use { bridge ->
                        ui.render(192, 64)
                        bridge.sync()
                        val rect = IntArray(4)
                        val cursor = IntArray(1)
                        val hasArea = SdlJni.getTextInputArea(window.ptr, rect, cursor)
                        if (System.getProperty("os.name").startsWith("Mac")) {
                            assertTrue(hasArea, "The host JNI image exposes the SDL IME functions")
                        }
                        if (hasArea) {
                            val caret = assertNotNull(ui.textInputCaretBounds)
                            assertEquals(kotlin.math.round(caret.left * 0.5).toInt(), cursor[0])
                            assertEquals(kotlin.math.ceil(caret.bottom * 0.5).toInt(), rect[3])
                        }
                        val bytes = "😀字".encodeToByteArray()
                        window.show()
                        requireNotNull(SDL.pollEventRaw()).use { event ->
                            // Finish the current poll cycle before pushing into the next one.
                            while (SDL.pollEvent() != null) { /* Drain window creation events. */ }
                            val p = event.ptr
                            var textPointer = SdlJni.eventSetTextUtf8(p, bytes)
                            SdlJni.eventSetInt(p, 0, SDLEventType.TEXT_EDITING)
                            SdlJni.eventSetInt(p, 16, window.id)
                            SdlJni.eventSetTextStart(p, 1)
                            SdlJni.eventSetTextLength(p, 1)
                            fun pushAndDispatch() {
                                assertTrue(SDL.pushEvent(event), SDL.error())
                                while (bridge.pollEvent() != null) { /* Drain the current poll cycle. */ }
                            }
                            fun setText(value: String) {
                                SdlJni.freeNative(textPointer)
                                textPointer = SdlJni.eventSetTextUtf8(p, value.encodeToByteArray())
                            }
                            // Flush a different window's watched sample before our real preedit.
                            SdlJni.eventSetInt(p, 16, window.id + 1)
                            assertTrue(SDL.pushEvent(event), SDL.error())
                            SDL.flushEvents(SDLEventType.TEXT_EDITING, SDLEventType.TEXT_EDITING)
                            SdlJni.eventSetInt(p, 16, window.id)
                            pushAndDispatch()
                            assertEquals(TextInputState("a😀字b", TextRange(3, 4), TextRange(1, 4)), ui.textInputState)
                            assertTrue(commits.isEmpty())
                            // SDL_TextInputEvent shares the editing event's header and text pointer.
                            SdlJni.eventSetInt(p, 0, SDLEventType.TEXT_INPUT)
                            SdlJni.eventSetInt(p, 16, window.id + 1)
                            setText("stale")
                            assertTrue(SDL.pushEvent(event), SDL.error())
                            SDL.flushEvents(SDLEventType.TEXT_INPUT, SDLEventType.TEXT_INPUT)
                            pushAndDispatch()
                            assertTrue(commits.isEmpty())
                            SdlJni.eventSetInt(p, 16, window.id)
                            setText("𠮷")
                            pushAndDispatch()
                            SdlJni.freeNative(textPointer)
                            SdlJni.eventSetInt(p, 0, SDLWindowEventType.FOCUS_LOST)
                            pushAndDispatch()
                        }
                        assertEquals(listOf("a𠮷b"), commits)
                        bridge.sync()
                        assertFalse(SDL.textInputActive(window.id))
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }
}
