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

import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFrameSize
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.objcPtr
import kotlinx.cinterop.usePinned
import platform.Metal.MTLCreateSystemDefaultDevice
import platform.Metal.MTLPixelFormatBGRA8Unorm
import platform.Metal.MTLRegionMake2D
import platform.Metal.MTLStorageModeShared
import platform.Metal.MTLTextureDescriptor
import platform.Metal.MTLTextureType2D
import platform.Metal.MTLTextureUsageShaderRead
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class)
class MetalExternalFrameTest {

    @Test
    fun metalTextureHandleReadsIntoPortableBitmap() {
        val device = MTLCreateSystemDefaultDevice() ?: return
        val descriptor = MTLTextureDescriptor().apply {
            textureType = MTLTextureType2D
            pixelFormat = MTLPixelFormatBGRA8Unorm
            width = 2u
            height = 2u
            usage = MTLTextureUsageShaderRead
            storageMode = MTLStorageModeShared
        }
        val texture = assertNotNull(device.newTextureWithDescriptor(descriptor))
        // BGRA8: red, green, blue, white in the top-left, bottom-right order.
        val bytes = byteArrayOf(
            0, 0, 255.toByte(), 255.toByte(), 0, 255.toByte(), 0, 255.toByte(),
            255.toByte(), 0, 0, 255.toByte(), 255.toByte(), 255.toByte(), 255.toByte(), 255.toByte(),
        )
        bytes.usePinned { pinned ->
            texture.replaceRegion(
                region = MTLRegionMake2D(0u, 0u, 2u, 2u),
                mipmapLevel = 0u,
                withBytes = pinned.addressOf(0),
                bytesPerRow = 8u,
            )
        }
        val frame = ExternalFrame(
            OffscreenFrameInfo(OffscreenFrameSize(2, 2)),
            ExternalImageHandle.Metal(texture.objcPtr().toLong()),
        )
        val bitmap = assertNotNull(decodePlatformExternalFrame(frame))
        assertEquals(2, bitmap.width)
        assertEquals(2, bitmap.height)
        assertEquals(0xFFFF0000.toInt(), bitmap.pixels[0])
        assertEquals(0xFF00FF00.toInt(), bitmap.pixels[1])
        assertEquals(0xFF0000FF.toInt(), bitmap.pixels[2])
        assertEquals(0xFFFFFFFF.toInt(), bitmap.pixels[3])
    }
}
