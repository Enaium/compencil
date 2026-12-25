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
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerInputChange
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.sdl.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SdlScrollFlingTest {
    @Test
    fun batchedTouchSamplesKeepSdlTimestampsForVelocityTracking() {
        val app = SdlApplication(SdlRendererPreference.Software)
        val events = ArrayList<PointerInputChange>()
        var ownedEvent: SDLEventRaw? = null
        try {
            app.run(WindowConfig("Fling", 200, 400)) {
                val raw = remember { assertNotNull(SDL.pollEventRaw()).also { ownedEvent = it } }
                Box(
                    Modifier.fillMaxSize().pointerInput { change ->
                        if (change.type != cn.enaium.compencil.ui.PointerEventType.Enter &&
                            change.type != cn.enaium.compencil.ui.PointerEventType.Exit
                        ) {
                            events.add(change)
                        }
                    },
                ) {}
                LaunchedEffect(Unit) {
                    try {
                        withFrameNanos { }
                        val baseNanos = 1_000_000_000UL
                        fun push(type: Int, y: Float, nanos: ULong) {
                            SdlJni.eventClear(raw.ptr, 128)
                            SdlJni.eventSetInt(raw.ptr, 0, type)
                            SdlJni.eventSetLong(raw.ptr, 8, nanos.toLong())
                            SdlJni.eventSetLong(raw.ptr, 16, 1L)
                            SdlJni.eventSetLong(raw.ptr, 24, 2L)
                            SdlJni.eventSetFloat(raw.ptr, 32, 0.5f)
                            SdlJni.eventSetFloat(raw.ptr, 36, y)
                            SdlJni.eventSetFloat(raw.ptr, 48, 1f)
                            assertTrue(SDL.pushEvent(raw), SDL.error())
                        }
                        // All samples are queued before one poll cycle, matching
                        // a high-rate touch batch on Android.
                        push(SDLEventType.FINGER_DOWN, 0.8f, baseNanos)
                        push(SDLEventType.FINGER_MOTION, 0.7f, baseNanos + 16_000_000UL)
                        push(SDLEventType.FINGER_MOTION, 0.6f, baseNanos + 32_000_000UL)
                        push(SDLEventType.FINGER_MOTION, 0.5f, baseNanos + 48_000_000UL)
                        push(SDLEventType.FINGER_UP, 0.5f, baseNanos + 64_000_000UL)
                        repeat(3) { withFrameNanos { } }
                    } finally {
                        app.requestExit()
                    }
                }
            }
        } finally {
            ownedEvent?.close()
        }
        assertEquals(
            listOf(1_000L, 1_016L, 1_032L, 1_048L, 1_064L),
            events.map { it.uptimeMillis },
        )
    }
}
