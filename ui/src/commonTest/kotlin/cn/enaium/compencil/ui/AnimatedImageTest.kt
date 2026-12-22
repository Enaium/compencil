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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageAnimationInfo
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageDecoder
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class AnimatedImageTest {

    private class FrameDecoder : ImageDecoder {
        override val name: String = "Test frames"
        override fun supports(source: ImageSource): Boolean = source.format == "testframes"
        override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap = frame(0, width, height)
        override fun animationInfo(source: ImageSource): ImageAnimationInfo = ImageAnimationInfo(3, 300)
        override fun decodeFrame(
            source: ImageSource,
            frame: Int,
            width: Int?,
            height: Int?,
        ): ImageBitmap = frame(frame, width, height)

        private fun frame(frame: Int, width: Int?, height: Int?): ImageBitmap {
            val color = when (frame.coerceIn(0, 2)) {
                0 -> Color.Red.toArgb()
                1 -> Color.Green.toArgb()
                else -> Color.Blue.toArgb()
            }
            val w = width ?: 4
            val h = height ?: 4
            return ImageBitmap(w, h, IntArray(w * h) { color })
        }
    }

    @Test
    fun explicitFrameDrawsTheRequestedAnimationFrame() {
        val decoder = FrameDecoder()
        ImageDecoders.register(decoder)
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            UiComposition().use { ui ->
                val source = ImageSource(byteArrayOf(1), format = "testframes", width = 4, height = 4)
                ui.setContent {
                    AnimatedImage(source, null, Modifier.size(4.dp, 4.dp), frame = 2)
                }
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[0]))
            }
        } finally {
            renderer.close()
            ImageDecoders.unregister(decoder)
        }
    }

    @Test
    fun animatedImageAdvancesFramesOnTheFrameClock() {
        val decoder = FrameDecoder()
        ImageDecoders.register(decoder)
        val renderer = SoftwareRenderer(4, 4, Color.Transparent)
        try {
            UiComposition().use { ui ->
                val source = ImageSource(byteArrayOf(1), format = "testframes", width = 4, height = 4)
                ui.setContent {
                    AnimatedImage(source, null, Modifier.size(4.dp, 4.dp), iterations = 1)
                }
                renderer.render(ui.render(4, 4))
                ui.sendFrame(0L)
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Red, Color.fromArgb(renderer.pixels[0]))
                ui.sendFrame(150_000_000L)
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Green, Color.fromArgb(renderer.pixels[0]))
                ui.sendFrame(200_000_000L)
                renderer.render(ui.render(4, 4))
                assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[0]))
            }
        } finally {
            renderer.close()
            ImageDecoders.unregister(decoder)
        }
    }
}
