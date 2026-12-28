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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLRect
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowFlags
import kotlin.test.Test
import kotlin.test.assertTrue

class SdlDisplayListRendererTest {

    @Test
    fun rendersSolidGeometry() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        SDL.init(SDLInitFlags.VIDEO)
        try {
            val window = SDL.createWindow("renderer-test", 32, 32, SDLWindowFlags.HIDDEN)
            window.use {
                val sdlRenderer = SDL.createRenderer(window, "software", 0)
                sdlRenderer.use {
                    val renderer = SdlDisplayListRenderer(sdlRenderer, Color(0xFF000000UL))
                    renderer.use {
                        val list = DisplayListBuilder().apply {
                            drawRect(Rect(8f, 8f, 24f, 24f), Brush.Solid(Color(0xFFFF0000UL)))
                            drawRoundRect(
                                Rect(2f, 2f, 6f, 6f),
                                cn.enaium.compencil.geometry.CornerRadius(2f),
                                Brush.Solid(Color(0xFF00FF00UL)),
                            )
                            drawCircle(
                                Offset(28f, 4f),
                                3f,
                                Brush.Solid(Color(0xFF0000FFUL)),
                            )
                            val text = TextMeasurer(BitmapTextEngine, Density.Default, LayoutDirection.Ltr)
                                .measure("A", TextStyle(fontSize = 24.sp))
                            drawText(Offset(2f, 2f), text, Color(0xFF0000FFUL))
                            drawImage(
                                ImageBitmap.filled(4, 4, 0xFF00FF00.toInt()),
                                Rect(26f, 26f, 30f, 30f),
                            )
                        }
                        renderer.render(list.build())
                        val surface = requireNotNull(sdlRenderer.renderReadPixels(SDLRect(0, 0, 32, 32)))
                        surface.use {
                            assertTrue(surface.lock(), "SDL readback surface did not lock")
                            try {
                                val pixels = surface.pixels
                                var red = 0
                                var green = 0
                                var blue = 0
                                var offset = 0
                                while (offset < pixels.size) {
                                    val b = pixels[offset].toInt() and 0xFF
                                    val g = pixels[offset + 1].toInt() and 0xFF
                                    val r = pixels[offset + 2].toInt() and 0xFF
                                    if (r > 180 && g < 80 && b < 80) red++
                                    if (g > 180 && r < 80 && b < 80) green++
                                    if (b > 180 && r < 80 && g < 80) blue++
                                    offset += 4
                                }
                                assertTrue(red > 100, "Expected the red rectangle in the rendered frame")
                                assertTrue(green > 4, "Expected the green image in the rendered frame")
                                assertTrue(blue > 4, "Expected the blue text or circle in the rendered frame")
                            } finally {
                                surface.unlock()
                            }
                        }
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun cpuExternalFrameRefreshesWhenBackingBitmapChanges() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        SDL.init(SDLInitFlags.VIDEO)
        try {
            val window = SDL.createWindow("renderer-external-cpu", 4, 4, SDLWindowFlags.HIDDEN)
            window.use {
                val sdlRenderer = SDL.createRenderer(window, "software", 0)
                sdlRenderer.use {
                    SdlDisplayListRenderer(sdlRenderer, Color(0xFF000000UL)).use { renderer ->
                        val bitmap = ImageBitmap(4, 4)
                        val frame = ExternalFrame(
                            OffscreenFrameInfo(OffscreenFrameSize(4, 4)),
                            ExternalImageHandle.Cpu(bitmap),
                            sequence = 1,
                        )
                        fun draw() = renderer.render(
                            DisplayListBuilder().apply {
                                drawExternalFrame(frame, Rect(0f, 0f, 4f, 4f))
                            }.build(),
                        )
                        fun firstPixel(): Int {
                            var result = 0
                            val surface = requireNotNull(sdlRenderer.renderReadPixels(SDLRect(0, 0, 1, 1)))
                            surface.use {
                                assertTrue(surface.lock(), "SDL readback surface did not lock")
                                try {
                                    val pixels = surface.pixels
                                    result = (pixels[0].toInt() and 0xFF) or
                                        ((pixels[1].toInt() and 0xFF) shl 8) or
                                        ((pixels[2].toInt() and 0xFF) shl 16)
                                } finally {
                                    surface.unlock()
                                }
                            }
                            return result
                        }
                        bitmap.pixels.fill(0xFFFF0000.toInt())
                        draw()
                        assertTrue(((firstPixel() ushr 16) and 0xFF) > 200, "expected red external frame")
                        bitmap.pixels.fill(0xFF00FF00.toInt())
                        draw()
                        assertTrue(((firstPixel() ushr 8) and 0xFF) > 200, "expected refreshed green external frame")
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun premultipliedBitmapIsNormalizedBeforeSdlTextureUpload() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        SDL.init(SDLInitFlags.VIDEO)
        try {
            val window = SDL.createWindow("renderer-premultiplied", 4, 4, SDLWindowFlags.HIDDEN)
            window.use {
                val sdlRenderer = SDL.createRenderer(window, "software", 0)
                sdlRenderer.use {
                    SdlDisplayListRenderer(sdlRenderer, Color(0xFFFFFFFFUL)).use { renderer ->
                        val image = ImageBitmap.filled(1, 1, 0x80FF0000.toInt()).toPremultiplied()
                        renderer.render(
                            DisplayListBuilder().apply {
                                drawImage(image, Rect(0f, 0f, 4f, 4f))
                            }.build(),
                        )
                        val surface = requireNotNull(sdlRenderer.renderReadPixels(SDLRect(0, 0, 1, 1)))
                        surface.use {
                            assertTrue(surface.lock(), "SDL readback surface did not lock")
                            try {
                                val pixels = surface.pixels
                                val red = pixels[2].toInt() and 0xFF
                                assertTrue(red > 240, "expected straight-alpha compositing, red=$red")
                            } finally {
                                surface.unlock()
                            }
                        }
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun defaultsToAWhiteClearColor() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        SDL.init(SDLInitFlags.VIDEO)
        try {
            val window = SDL.createWindow("renderer-default-clear", 8, 8, SDLWindowFlags.HIDDEN)
            window.use {
                val sdlRenderer = SDL.createRenderer(window, "software", 0)
                sdlRenderer.use {
                    SdlDisplayListRenderer(sdlRenderer).use { renderer ->
                        renderer.render(DisplayListBuilder().build())
                        val surface = requireNotNull(sdlRenderer.renderReadPixels(SDLRect(0, 0, 8, 8)))
                        surface.use {
                            assertTrue(surface.lock(), "SDL readback surface did not lock")
                            try {
                                val pixels = surface.pixels
                                assertTrue((pixels[0].toInt() and 0xFF) == 255, "default clear did not render white")
                                assertTrue((pixels[1].toInt() and 0xFF) == 255, "default clear did not render white")
                                assertTrue((pixels[2].toInt() and 0xFF) == 255, "default clear did not render white")
                            } finally {
                                surface.unlock()
                            }
                        }
                    }
                }
            }
        } finally {
            SDL.quit()
        }
    }

    private inline fun <T : AutoCloseable> T.use(block: (T) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }
}
