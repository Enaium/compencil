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
import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.Platform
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
        try {
            app.run(WindowConfig("Wheel", 64, 40)) {
                val raw = remember { requireNotNull(SDL.pollEventRaw()).also { ownedEvent = it } }
                Box(Modifier.fillMaxSize().then(vertical).then(horizontal)) {}
                LaunchedEffect(Unit) {
                    try {
                        withFrameNanos { }
                        val event = Pointer(raw.ptr)
                        event.clear(128)
                        event.setInt(0, SDLEventType.MOUSE_MOTION)
                        event.setFloat(28, 8f)
                        event.setFloat(32, 8f)
                        if (!SDL.pushEvent(raw)) return@LaunchedEffect
                        event.clear(128)
                        event.setInt(0, SDLEventType.MOUSE_WHEEL)
                        event.setFloat(24, 0.5f)
                        event.setFloat(28, -1.25f)
                        pushed = SDL.pushEvent(raw)
                        withFrameNanos { }
                    } finally { app.requestExit() }
                }
            }
        } finally { ownedEvent?.close() }
        assertTrue(pushed)
        assertEquals(24f, distanceX)
        assertEquals(60f, distanceY)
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
                    val p = Pointer(raw.ptr)
                    fun compare(type: Int, fill: () -> Unit = {}) {
                        p.clear(128)
                        p.setInt(0, type)
                        p.setInt(16, window.id)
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
                            else -> reference
                        }
                        assertEquals(expected, decoded)
                    }
                    compare(SDLWindowEventType.CLOSE_REQUESTED) { p.setInt(20, 14); p.setInt(24, -9) }
                    for (type in listOf(SDLEventType.KEY_DOWN, SDLEventType.KEY_UP)) compare(type) {
                        p.setInt(24, 17)
                        p.setInt(28, SDLKeycode.A)
                        p.setShort(32, 0x1003)
                        p.setByte(36, if (type == SDLEventType.KEY_DOWN) 1 else 0)
                        p.setByte(37, 1)
                    }
                    compare(SDLEventType.MOUSE_MOTION) {
                        p.setFloat(28, 3.5f); p.setFloat(32, 8f); p.setFloat(36, -1.5f); p.setFloat(40, 7f)
                    }
                    for (type in listOf(SDLEventType.MOUSE_BUTTON_DOWN, SDLEventType.MOUSE_BUTTON_UP)) compare(type) {
                        p.setByte(24, 3); p.setByte(25, if (type == SDLEventType.MOUSE_BUTTON_DOWN) 1 else 0)
                        p.setByte(26, 2); p.setFloat(28, 4f); p.setFloat(32, 11f)
                    }
                    compare(SDLEventType.MOUSE_WHEEL) { p.setFloat(24, -5f); p.setFloat(28, 2f); p.setInt(32, 1) }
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
                        val getArea = liveSdlWindowFunction(window, "SDL_GetTextInputArea")
                        if (Platform.isMac()) assertNotNull(getArea, "Bundled macOS JNI image exports the SDL IME functions")
                        getArea?.let { get ->
                            Memory(16).use { rect -> Memory(4).use { cursor ->
                                val success = get.invoke(Byte::class.javaPrimitiveType, arrayOf(Pointer(window.ptr), rect, cursor))
                                assertEquals(1.toByte(), success)
                                val caret = assertNotNull(ui.textInputCaretBounds)
                                assertEquals(kotlin.math.round(caret.left * 0.5).toInt(), cursor.getInt(0))
                                assertEquals(kotlin.math.ceil(caret.bottom * 0.5).toInt(), rect.getInt(12))
                            } }
                        }
                        val bytes = "😀字".encodeToByteArray()
                        window.show()
                        requireNotNull(SDL.pollEventRaw()).use { event ->
                            // Finish the current poll cycle before pushing into the next one.
                            while (SDL.pollEvent() != null) { /* Drain window creation events. */ }
                            Memory(bytes.size + 1L).use { text ->
                                text.clear()
                                text.write(0, bytes, 0, bytes.size)
                                SdlEditingStruct(Pointer(event.ptr)).apply {
                                    type = SDLEventType.TEXT_EDITING
                                    windowId = window.id
                                    this.text = text
                                    start = 1
                                    length = 1
                                    write()
                                }
                                fun pushAndDispatch() {
                                    assertTrue(SDL.pushEvent(event), SDL.error())
                                    while (bridge.pollEvent() != null) { /* Drain the current poll cycle. */ }
                                }
                                val p = Pointer(event.ptr)
                                // Flush a different window's watched sample before our real preedit.
                                p.setInt(16, window.id + 1)
                                assertTrue(SDL.pushEvent(event), SDL.error())
                                SDL.flushEvents(SDLEventType.TEXT_EDITING, SDLEventType.TEXT_EDITING)
                                p.setInt(16, window.id)
                                pushAndDispatch()
                                assertEquals(TextInputState("a😀字b", TextRange(3, 4), TextRange(1, 4)), ui.textInputState)
                                assertTrue(commits.isEmpty())
                                // SDL_TextInputEvent shares the editing event's header and text pointer.
                                Pointer(event.ptr).setInt(0, SDLEventType.TEXT_INPUT)
                                p.setInt(16, window.id + 1)
                                text.setString(0, "stale", "UTF-8")
                                assertTrue(SDL.pushEvent(event), SDL.error())
                                SDL.flushEvents(SDLEventType.TEXT_INPUT, SDLEventType.TEXT_INPUT)
                                pushAndDispatch()
                                assertTrue(commits.isEmpty())
                                p.setInt(16, window.id)
                                text.setString(0, "𠮷", "UTF-8")
                                pushAndDispatch()
                                p.setInt(0, SDLWindowEventType.FOCUS_LOST)
                                pushAndDispatch()
                            }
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
