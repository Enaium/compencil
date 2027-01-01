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
import cn.enaium.compencil.graphics.ImageBitmap
import kotlinx.cinterop.COpaque
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.usePinned
import platform.Metal.MTLPixelFormatBGRA8Unorm
import platform.Metal.MTLPixelFormatBGRA8Unorm_sRGB
import platform.Metal.MTLPixelFormatRGBA8Unorm
import platform.Metal.MTLPixelFormatRGBA8Unorm_sRGB
import platform.Metal.MTLOriginMake
import platform.Metal.MTLResourceStorageModeShared
import platform.Metal.MTLSizeMake
import platform.Metal.MTLTextureProtocol
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal actual fun decodePlatformExternalFrame(frame: ExternalFrame): ImageBitmap? {
    val handle = frame.handle as? ExternalImageHandle.Metal ?: return null
    val raw = handle.texture.toCPointer<COpaque>()?.rawValue ?: return null
    val texture = runCatching { interpretObjCPointer<MTLTextureProtocol>(raw) }.getOrNull() ?: return null
    val width = texture.width.toInt()
    val height = texture.height.toInt()
    if (width <= 0 || height <= 0) return null
    val bgra = when (texture.pixelFormat) {
        MTLPixelFormatBGRA8Unorm, MTLPixelFormatBGRA8Unorm_sRGB -> true
        MTLPixelFormatRGBA8Unorm, MTLPixelFormatRGBA8Unorm_sRGB -> false
        else -> return null
    }
    val device = texture.device
    val rowBytes = width * 4
    val totalBytes = rowBytes * height
    val buffer = device.newBufferWithLength(totalBytes.toULong(), MTLResourceStorageModeShared) ?: return null
    val queue = device.newCommandQueue() ?: return null
    val command = queue.commandBuffer() ?: return null
    val blit = command.blitCommandEncoder() ?: return null
    blit.copyFromTexture(
        sourceTexture = texture,
        sourceSlice = 0u,
        sourceLevel = 0u,
        sourceOrigin = MTLOriginMake(0u, 0u, 0u),
        sourceSize = MTLSizeMake(width.toULong(), height.toULong(), 1u),
        toBuffer = buffer,
        destinationOffset = 0u,
        destinationBytesPerRow = rowBytes.toULong(),
        destinationBytesPerImage = totalBytes.toULong(),
    )
    blit.endEncoding()
    command.commit()
    command.waitUntilCompleted()
    if (command.error() != null) return null
    val bytes = ByteArray(totalBytes)
    buffer.contents()?.let { source ->
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), source, totalBytes.toULong())
        }
    } ?: return null
    val pixels = IntArray(width * height)
    for (index in pixels.indices) {
        val offset = index * 4
        val first = bytes[offset].toInt() and 0xFF
        val second = bytes[offset + 1].toInt() and 0xFF
        val third = bytes[offset + 2].toInt() and 0xFF
        val alpha = bytes[offset + 3].toInt() and 0xFF
        val red = if (bgra) third else first
        val green = second
        val blue = if (bgra) first else third
        pixels[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }
    return ImageBitmap(width, height, pixels)
}
