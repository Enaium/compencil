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

/**
 * A hidden SDL device surface for render-and-readback benchmarks and headless
 * capture. It does not participate in display pacing or presentation.
 */
class SdlOffscreenWindow(
    logicalWidth: Int,
    logicalHeight: Int,
    private val preference: SdlRendererPreference = SdlRendererPreference.Metal,
) : AutoCloseable {
    private val surface: SdlDeviceWindow
    private var closed = false

    init {
        SDL.setMainReady()
        check(SDL.init(SDLInitFlags.VIDEO)) { "SDL_Init failed: ${SDL.error()}" }
        try {
            surface = SdlDeviceWindow.openExact(
                WindowConfig("Compencil offscreen", logicalWidth, logicalHeight, resizable = false),
                preference,
                hidden = true,
            )
        } catch (error: Throwable) {
            SDL.quit()
            throw error
        }
    }

    val rendererName: String get() = surface.renderer.name
    val width: Int get() = surface.renderer.width
    val height: Int get() = surface.renderer.height

    /** Draws [displayList] without presentation. */
    fun draw(displayList: DisplayList) {
        val size = surface.window.sizeInPixels
        surface.drawOffscreen(displayList, size.x, size.y)
    }

    /** Downloads the completed RGBA target. */
    fun readPixels(): SdlFramePixels = surface.renderer.readPixels()

    /** Draws [displayList] and downloads the completed RGBA target. */
    fun render(displayList: DisplayList): SdlFramePixels {
        draw(displayList)
        return readPixels()
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            surface.close()
        } finally {
            SDL.quit()
        }
    }
}
