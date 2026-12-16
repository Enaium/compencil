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

import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeviceCapabilityTest {
    @Test fun dummyDriverDeclinesOpenGlAndAutoPresentsWithCpu() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        gpuCheck(SDL.init(SDLInitFlags.VIDEO), "SDL video initialization")
        try {
            val config = WindowConfig("headless",32,24)
            for (driver in listOf(SdlRendererPreference.OpenGl,SdlRendererPreference.OpenGlEs)) {
                assertFailsWith<Exception> { SdlDeviceWindow.openExact(config,driver,true).close() }
            }
            SdlDeviceWindow.open(config,SdlRendererPreference.Auto).use { surface ->
                assertEquals("Software (CPU)",surface.renderer.name)
                surface.recover(SdlDeviceLost("Injected reset on the fallback device"))
                surface.drawFrame(DisplayList.Empty, 32, 24)
                val pixel = surface.renderer.readPixels().rgba
                assertEquals(255, pixel[0].toInt() and 255)
                assertEquals(255, pixel[3].toInt() and 255)
                assertFailsWith<SdlDeviceLost> { surface.recover(SdlDeviceLost("Repeated reset")) }
            }
        } finally { SDL.quit() }
    }
}
