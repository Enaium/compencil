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

import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLWindowEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SdlFrameScheduleTest {
    @Test
    fun refreshPeriodAbsorbsLateWakeupsAndResumesAfterSuspension() {
        val schedule = SdlFrameSchedule(120f, 0L)
        assertEquals(7_333_333L, schedule.delayAfterFrame(1_000_000L))
        assertEquals(7_166_666L, schedule.delayAfterFrame(9_500_000L))
        assertEquals(0L, schedule.delayAfterFrame(1_000_000_000L))
        assertEquals(7_333_333L, schedule.delayAfterFrame(1_001_000_000L))
        assertEquals(16_666_667L, SdlFrameSchedule(0f, 40L).delayAfterFrame(40L))
    }

    @Test
    fun automaticRendererOrderPrefersMetalOnApplePlatforms() {
        assertEquals(
            listOf(
                SdlRendererPreference.Metal,
                SdlRendererPreference.Vulkan,
                SdlRendererPreference.OpenGl,
                SdlRendererPreference.OpenGlEs,
                SdlRendererPreference.Software,
            ),
            autoRendererOrder(preferMetal = true),
        )
        assertEquals(
            listOf(
                SdlRendererPreference.Vulkan,
                SdlRendererPreference.Metal,
                SdlRendererPreference.OpenGl,
                SdlRendererPreference.OpenGlEs,
                SdlRendererPreference.Software,
            ),
            autoRendererOrder(preferMetal = false),
        )
        assertEquals(
            listOf(
                SdlRendererPreference.Vulkan,
                SdlRendererPreference.OpenGlEs,
                SdlRendererPreference.Software,
            ),
            autoRendererOrder(preferMetal = false, android = true),
        )
    }

    @Test
    fun unfocusedRateIsCappedByTheDisplayRefresh() {
        assertEquals(60f, frameRateFor(true, 60f, 30f))
        assertEquals(30f, frameRateFor(false, 60f, 30f))
        assertEquals(24f, frameRateFor(false, 24f, 30f))
        assertEquals(30f, frameRateFor(false, 0f, 30f))
    }

    @Test
    fun windowMovesAndModeChangesRefreshTheClock() {
        val moved = SDLEvent.Window(0u, 4, SDLWindowEventType.DISPLAY_CHANGED, 0, 0)
        assertTrue(moved.changesFrameRate(4))
        assertFalse(moved.changesFrameRate(5))
        assertTrue(SDLEvent.Display(0u, 1, SDLEventType.DISPLAY_CURRENT_MODE_CHANGED, 0, 0).changesFrameRate(4))
        assertTrue(SDLEvent.Unknown(0u, SDLEventType.DISPLAY_CURRENT_MODE_CHANGED).changesFrameRate(4))
        assertFalse(SDLEvent.Unknown(0u, SDLEventType.RENDER_DEVICE_RESET).changesFrameRate(4))
    }
}
