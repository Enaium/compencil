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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OffscreenFrameConversionTest {

    @Test
    fun nv12LimitedRangeConvertsLumaAndChroma() {
        val width = 2
        val height = 2
        val y = byteArrayOf(16, 235.toByte(), 16, 235.toByte())
        // Neutral chroma for full grayscale.
        val uv = byteArrayOf(128.toByte(), 128.toByte(), 128.toByte(), 128.toByte())
        val frame = ExternalFrame(
            OffscreenFrameInfo(
                OffscreenFrameSize(width, height),
                format = OffscreenPixelFormat.NV12,
                colorInfo = OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT709,
                    transfer = OffscreenTransferFunction.SRGB,
                    range = OffscreenColorRange.LIMITED,
                ),
            ),
            ExternalImageHandle.Yuv(width, height, OffscreenPixelFormat.NV12, listOf(y, uv)),
        )
        val bitmap = assertNotNull(frame.toImageBitmap())
        assertEquals(width, bitmap.width)
        assertEquals(height, bitmap.height)
        val black = bitmap.pixels[0]
        val white = bitmap.pixels[1]
        assertTrue(((black ushr 16) and 0xFF) <= 2, "limited black should map near zero")
        assertTrue(((white ushr 16) and 0xFF) >= 250, "limited white should map near saturation")
    }

    @Test
    fun p010AndHdrTransfersAreSupportedAndRotationApplies() {
        val width = 2
        val height = 1
        val y = ByteArray(width * height * 2)
        fun setTenBit(buffer: ByteArray, index: Int, value: Int) {
            buffer[index * 2] = (value and 0xFF).toByte()
            buffer[index * 2 + 1] = ((value ushr 8) and 0x03).toByte()
        }
        setTenBit(y, 0, 256)
        setTenBit(y, 1, 768)
        val uv = ByteArray(2 * 4) { (512 and 0xFF).toByte() }
        uv[1] = (512 ushr 8).toByte()
        uv[3] = (512 ushr 8).toByte()
        val pq = ExternalFrame(
            OffscreenFrameInfo(
                OffscreenFrameSize(width, height),
                format = OffscreenPixelFormat.P010,
                colorInfo = OffscreenColorInfo(
                    primaries = OffscreenColorPrimaries.BT2020,
                    transfer = OffscreenTransferFunction.PQ,
                    range = OffscreenColorRange.FULL,
                ),
                rotationDegrees = 90,
            ),
            ExternalImageHandle.Yuv(width, height, OffscreenPixelFormat.P010, listOf(y, uv)),
        )
        val bitmap = assertNotNull(pq.toImageBitmap())
        assertEquals(1, bitmap.width)
        assertEquals(2, bitmap.height)
        val first = (bitmap.pixels[0] ushr 16) and 0xFF
        val second = (bitmap.pixels[1] ushr 16) and 0xFF
        assertTrue(second > first, "PQ transfer should preserve brightness ordering")
        val unreadable = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(1, 1)),
            ExternalImageHandle.Metal(7L),
        )
        assertNull(unreadable.toImageBitmap())
    }

    @Test
    fun customCpuPayloadAndInvalidYuvAreHandled() {
        val pixels = intArrayOf(0xFFFF0000.toInt())
        val custom = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(1, 1)),
            ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, 1L, ExternalFrameCpuPixels(1, 1, pixels)),
        )
        assertEquals(0xFFFF0000.toInt(), assertNotNull(custom.toImageBitmap()).pixels[0])
        val image = ImageBitmap(1, 1, pixels)
        val imageFrame = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(1, 1)),
            ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, 2L, image),
        )
        assertEquals(image, imageFrame.toImageBitmap())
        val provided = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(1, 1), rotationDegrees = 90),
            ExternalImageHandle.Custom(
                OffscreenGraphicsApi.METAL,
                3L,
                ExternalImageProvider { ExternalFrameCpuPixels(1, 1, pixels) },
            ),
        )
        val rotated = assertNotNull(provided.toImageBitmap())
        assertEquals(1, rotated.width)
        assertEquals(1, rotated.height)
        assertEquals(0xFFFF0000.toInt(), rotated.pixels[0])
        assertFailsWith<IllegalArgumentException> {
            ExternalImageHandle.Yuv(1, 1, OffscreenPixelFormat.RGBA8, emptyList())
        }
    }
}
