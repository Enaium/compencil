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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ThorVgImageDecoderTest {

    private val svg = """
        <svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32">
          <rect width="32" height="32" fill="#00FF00"/>
        </svg>
    """.trimIndent()

    @Test
    fun decodesSvgThroughRegistry() {
        val source = ImageSource.svg(svg, width = 32, height = 32)
        assertTrue(ThorVgImageDecoder.supports(source))
        installThorVgImageDecoder()
        try {
            assertNotNull(ImageDecoders.lookup(source))
            val image = ImageDecoders.decode(source)
            assertEquals(32, image.width)
            assertEquals(32, image.height)
            assertTrue(image.pixels.any { pixel -> (pixel and 0x00FFFFFF) == 0x0000FF00 })
        } finally {
            ImageDecoders.unregister(ThorVgImageDecoder)
        }
    }

    @Test
    fun decodesSvgUsingIntrinsicDimensions() {
        val source = ImageSource(svg.encodeToByteArray(), mimeType = "image/svg+xml")
        val image = decodeWithThorVg(source)
        assertEquals(32, image.width)
        assertEquals(32, image.height)
        assertTrue(image.pixels.any { pixel -> (pixel and 0x00FFFFFF) == 0x0000FF00 })
    }

    @Test
    fun decodesWithOneExplicitDimensionPreservingAspectRatio() {
        val source = ImageSource.svg(
            """
            <svg xmlns="http://www.w3.org/2000/svg" width="10" height="20" viewBox="0 0 10 20">
              <rect width="10" height="20" fill="#FF0000"/>
            </svg>
            """.trimIndent(),
        )
        val wide = decodeWithThorVg(source, width = 20)
        assertEquals(20, wide.width)
        assertEquals(40, wide.height)

        val tall = decodeWithThorVg(source, height = 40)
        assertEquals(20, tall.width)
        assertEquals(40, tall.height)

        val fromSourceWidth = decodeWithThorVg(ImageSource.svg(source.bytes, width = 20))
        assertEquals(20, fromSourceWidth.width)
        assertEquals(40, fromSourceWidth.height)
    }

    @Test
    fun unknownMimeHintsFallThroughToMagicBytes() {
        val source = ImageSource(svg.encodeToByteArray(), mimeType = "application/octet-stream")
        assertTrue(ThorVgImageDecoder.supports(source))
        val image = decodeWithThorVg(source)
        assertEquals(32, image.width)
        assertEquals(32, image.height)

        val unsupportedHint = ImageSource(svg.encodeToByteArray(), format = "bmp")
        assertTrue(ThorVgImageDecoder.supports(unsupportedHint))
        assertEquals(32, decodeWithThorVg(unsupportedHint).width)
    }

    @Test
    fun helperDecodesSvgString() {
        val image = decodeSvgWithThorVg(svg, 16, 16)
        assertEquals(16, image.width)
        assertEquals(16, image.height)
    }
}
