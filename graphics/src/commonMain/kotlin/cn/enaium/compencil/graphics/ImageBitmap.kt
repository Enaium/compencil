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

import cn.enaium.compencil.geometry.IntSize
import kotlin.concurrent.Volatile

/**
 * An RGBA image with non-premultiplied 8-bit channels packed as `0xAARRGGBB`.
 *
 * The buffer is row-major and [pixels] is exposed for renderers that need to
 * upload or composite it without copying.
 */
class ImageBitmap(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
) {

    init {
        require(width > 0 && height > 0) { "ImageBitmap dimensions must be positive" }
        require(pixels.size == width * height) {
            "Expected ${width * height} pixels, got ${pixels.size}"
        }
    }

    val size: IntSize get() = IntSize(width, height)

    fun pixel(x: Int, y: Int): Int = pixels[y * width + x]

    fun setPixel(x: Int, y: Int, argb: Int) {
        pixels[y * width + x] = argb
    }

    @Volatile
    private var sealed = false

    /**
     * Marks this bitmap as immutable after its pixels have been written.
     * Renderers may then reuse uploaded snapshots without comparing pixels on
     * every frame. Mutating a sealed bitmap's [pixels] array is unsupported.
     */
    fun seal(): ImageBitmap {
        sealed = true
        return this
    }

    /** Whether the pixel contents are declared immutable by [seal]. */
    val isSealed: Boolean get() = sealed

    fun copy(): ImageBitmap = ImageBitmap(width, height, pixels.copyOf())

    companion object {

        fun filled(width: Int, height: Int, argb: Int): ImageBitmap =
            ImageBitmap(width, height, IntArray(width * height).also { it.fill(argb) })

        fun transparent(width: Int, height: Int): ImageBitmap =
            ImageBitmap(width, height, IntArray(width * height))
    }
}
