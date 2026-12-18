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

import cn.enaium.compencil.graphics.ImageBitmap

/** Retains source textures while their bitmap appears in successive frames. */
internal class SourceTextureCache<T : Any>(
    private val onRelease: ((DeviceResources) -> Unit)? = null,
) : AutoCloseable {
    private class Entry<T>(val texture: T, val pixels: IntArray, val resources: DeviceResources, var frame: Long)

    private val entries = HashMap<ImageBitmap, Entry<T>>()
    private var frame = 0L
    private fun release(resources: DeviceResources) {
        val callback = onRelease
        if (callback != null) callback(resources) else resources.close()
    }
    fun beginFrame() { frame++ }

    fun get(image: ImageBitmap, upload: (ImageBitmap, DeviceResources) -> T): T {
        val old = entries[image]
        // ImageBitmap exposes its mutable IntArray. An identity key or a hash alone cannot prove it is unchanged.
        if (old != null && (old.frame == frame || old.pixels.contentEquals(image.pixels))) {
            old.frame = frame
            return old.texture
        }
        val resources = DeviceResources()
        try {
            val texture = upload(image, resources)
            val snapshot = old?.pixels?.also { image.pixels.copyInto(it) } ?: image.pixels.copyOf()
            entries[image] = Entry(texture, snapshot, resources, frame)
            old?.let { release(it.resources) }
            return texture
        } catch (failure: Throwable) {
            resources.close()
            throw failure
        }
    }

    fun endFrame() {
        val iterator = entries.values.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.frame != frame) {
                iterator.remove()
                release(entry.resources)
            }
        }
    }

    override fun close() {
        entries.values.forEach { it.resources.close() }
        entries.clear()
    }
}
