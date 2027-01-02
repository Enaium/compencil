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

import cn.enaium.sdl.SDLGPUBuffer
import cn.enaium.sdl.SDLGPUCommandBuffer
import cn.enaium.sdl.SDLGPUDevice
import cn.enaium.sdl.SDLGPUTexture

internal actual fun fastUploadFrameBegin(device: SDLGPUDevice, slot: Int) {
    SdlJni.gpuUploadFrameBegin(device.ptr, slot)
}

internal actual fun fastUploadToBuffer(
    device: SDLGPUDevice,
    commandBuffer: SDLGPUCommandBuffer,
    buffer: SDLGPUBuffer,
    data: ByteArray,
    offset: Int,
    slot: Int,
): Boolean = SdlJni.gpuUploadBufferInCmd(
    device.ptr, commandBuffer.ptr, buffer.ptr, data, offset, slot,
) || commandBuffer.uploadToBuffer(buffer, data, offset)

internal actual fun fastUploadToTexture(
    device: SDLGPUDevice,
    commandBuffer: SDLGPUCommandBuffer,
    texture: SDLGPUTexture,
    data: ByteArray,
    bytesPerRow: Int,
    pixelsPerRow: Int,
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    slot: Int,
): Boolean = SdlJni.gpuUploadTextureInCmd(
    device.ptr, commandBuffer.ptr, texture.ptr, data, bytesPerRow, pixelsPerRow,
    x, y, width, height, slot,
) || texture.upload(data, bytesPerRow, x, y, width, height)

internal actual fun fastUploadRelease(device: SDLGPUDevice) {
    SdlJni.gpuUploadReleaseDevice(device.ptr)
}
