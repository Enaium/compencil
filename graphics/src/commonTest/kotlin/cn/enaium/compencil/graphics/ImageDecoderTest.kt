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

package cn.enaium.compencil.graphics

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageDecoderTest {

    @Test
    fun detectsFormatsAndIntrinsicSizes() {
        val png = pngHeader(10, 20)
        assertEquals("png", detectImageFormat(png))
        val pngSource = ImageSource(png)
        assertEquals("png", pngSource.formatName)
        assertEquals(IntSize(10, 20), pngSource.intrinsicSize())

        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"32\" height=\"48\" viewBox=\"0 0 32 48\"><rect width=\"32\" height=\"48\"/></svg>"
        val svgSource = ImageSource.svg(svg)
        assertEquals("svg", svgSource.formatName)
        assertEquals("svg", detectImageFormat(svg.encodeToByteArray()))
        assertEquals(IntSize(32, 48), svgSource.intrinsicSize())

        assertEquals("jpg", normalizeImageFormat("image/jpeg"))
        assertEquals("image/svg+xml", mimeTypeForFormat("svg"))
        assertEquals("jpg", ImageSource(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())).formatName)
    }

    @Test
    fun shortMalformedPayloadDoesNotReadPastBounds() {
        assertNull(detectImageFormat(byteArrayOf(0, 0, 0, '<'.code.toByte())))
        assertNull(detectImageFormat("<sv".encodeToByteArray()))
        assertEquals("svg", detectImageFormat("<svg width=\"1\" height=\"2\"/>".encodeToByteArray()))
    }

    @Test
    fun unknownMimeHintsFallThroughToMagicBytesAndAspectRatioIsDerived() {
        val png = pngHeader(10, 20)
        val withUnknownMime = ImageSource(png, mimeType = "application/octet-stream")
        assertEquals("png", withUnknownMime.formatName)
        assertEquals("png", ImageSource(png, mimeType = "image/png; charset=utf-8").formatName)
        assertEquals(IntSize(20, 40), ImageSource(png, width = 20).intrinsicSize())
        assertEquals(IntSize(20, 40), ImageSource(png, height = 40).intrinsicSize())
    }

    @Test
    fun registryLooksUpAndDecodesRegisteredBackend() {
        val decoder = object : ImageDecoder {
            override val name: String = "TestDecoder"
            override fun supports(source: ImageSource): Boolean = source.formatName == "fake"
            override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap =
                ImageBitmap.filled(width ?: 2, height ?: 2, Color.Green.toArgb())
        }
        ImageDecoders.register(decoder)
        try {
            val source = ImageSource(byteArrayOf(1, 2, 3), format = "fake")
            assertEquals("TestDecoder", ImageDecoders.lookup(source)?.name)
            val decoded = ImageDecoders.decode(source, width = 3, height = 4)
            assertEquals(3, decoded.width)
            assertEquals(4, decoded.height)
            assertEquals(Color.Green.toArgb(), decoded.pixel(1, 1))
            assertEquals(4, ImageDecoders.decodeOrNull(source, height = 4)?.height)
        } finally {
            ImageDecoders.unregister(decoder)
        }
        val unsupported = ImageSource(byteArrayOf(1, 2, 3), format = "fake")
        assertNull(ImageDecoders.lookup(unsupported))
        assertFailsWith<IllegalArgumentException> { ImageDecoders.decode(unsupported) }
    }

    @Test
    fun blurEffectConvertsDpRadiiAndEdgeTreatment() {
        val clamped = BlurEffect(Dp(2f), Dp(3f))
        val blur = clamped.toBlur(2f)
        assertEquals(4f, blur.sigmaX)
        assertEquals(6f, blur.sigmaY)
        assertEquals(TileMode.Clamp, blur.tileMode)
        assertEquals(TileMode.Decal, BlurEffect(Dp(2f), Dp(2f), BlurredEdgeTreatment.Unbounded).toBlur(1f).tileMode)

        val image = ImageBitmap.filled(8, 8, Color.Red.toArgb())
        val filtered = image.filtered(ImageFilter.blurEffect(Dp(1f), Dp(1f)), density = 1f)
        assertEquals(8, filtered.width)
        assertEquals(8, filtered.height)
    }

    @Test
    fun asyncDecodeDelegatesToSynchronousDecoderByDefault() {
        val decoder = object : ImageDecoder {
            override val name: String = "AsyncFallbackDecoder"
            override fun supports(source: ImageSource): Boolean = source.formatName == "fake-async"
            override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap =
                ImageBitmap.filled(width ?: 1, height ?: 1, Color.Yellow.toArgb())
        }
        ImageDecoders.register(decoder)
        try {
            val source = ImageSource(byteArrayOf(7, 8, 9), format = "fake-async")
            val decoded = runSuspending { source.loadImageBitmap(width = 3, height = 2) }
            assertEquals(3, decoded.width)
            assertEquals(2, decoded.height)
            assertEquals(Color.Yellow.toArgb(), decoded.pixel(1, 1))
            assertEquals(2, runSuspending { source.decodeAsync(height = 2) }.height)
        } finally {
            ImageDecoders.unregister(decoder)
        }
    }

    private fun <T> runSuspending(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(object : kotlin.coroutines.Continuation<T> {
            override val context: kotlin.coroutines.CoroutineContext = kotlin.coroutines.EmptyCoroutineContext
            override fun resumeWith(result: Result<T>) {
                outcome = result
            }
        })
        return outcome!!.getOrThrow()
    }

    private fun pngHeader(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(24)
        bytes[0] = 0x89.toByte()
        bytes[1] = 'P'.code.toByte()
        bytes[2] = 'N'.code.toByte()
        bytes[3] = 'G'.code.toByte()
        bytes[4] = 0x0D
        bytes[5] = 0x0A
        bytes[6] = 0x1A
        bytes[7] = 0x0A
        writeInt(bytes, 16, width)
        writeInt(bytes, 20, height)
        return bytes
    }

    private fun writeInt(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 24).toByte()
        bytes[offset + 1] = (value ushr 16).toByte()
        bytes[offset + 2] = (value ushr 8).toByte()
        bytes[offset + 3] = value.toByte()
    }
}
