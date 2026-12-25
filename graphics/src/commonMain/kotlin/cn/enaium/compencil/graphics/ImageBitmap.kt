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
import kotlin.math.roundToInt

/** Storage configuration metadata for an [ImageBitmap]. */
enum class BitmapConfig {
    /** Packed 8-bit non-premultiplied or [ImageBitmap.premultiplied] ARGB channels. */
    Argb8888,

    /** 5-6-5 RGB with a separate alpha source; pixels remain packed as ARGB for interop. */
    Rgb565,

    /** Alpha-only mask; color channels are zero. */
    Alpha8,

    /** High-precision linear configuration metadata; storage remains packed ARGB. */
    F16,
}

/** Color space metadata attached to an [ImageBitmap]. */
enum class ColorSpace {
    Srgb,
    LinearSrgb,
    DisplayP3,
}

/**
 * An RGBA image with 8-bit channels packed as `0xAARRGGBB`.
 *
 * By default pixels are straight alpha (the source color channels are not
 * premultiplied by alpha). [config], [colorSpace], and [premultiplied] describe
 * the pixel encoding so renderers and filters can convert without guessing.
 * The buffer is row-major and [pixels] is exposed for renderers that need to
 * upload or composite it without copying.
 */
class ImageBitmap(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
    val config: BitmapConfig = BitmapConfig.Argb8888,
    val colorSpace: ColorSpace = ColorSpace.Srgb,
    val premultiplied: Boolean = false,
) {

    /** Allocates a transparent bitmap with the requested storage metadata. */
    constructor(
        width: Int,
        height: Int,
        config: BitmapConfig = BitmapConfig.Argb8888,
        colorSpace: ColorSpace = ColorSpace.Srgb,
        premultiplied: Boolean = false,
    ) : this(width, height, IntArray(width * height), config, colorSpace, premultiplied)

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

    /**
     * Copies a rectangular region into [buffer] in row-major ARGB order.
     * Returns the number of pixels copied.
     */
    fun readPixels(
        buffer: IntArray,
        startX: Int = 0,
        startY: Int = 0,
        width: Int = this.width,
        height: Int = this.height,
        bufferOffset: Int = 0,
        stride: Int = width,
    ): Int {
        require(startX >= 0 && startY >= 0 && width >= 0 && height >= 0) { "Invalid pixel region" }
        require(startX + width <= this.width && startY + height <= this.height) {
            "Pixel region is outside the bitmap bounds"
        }
        require(stride >= width) { "Stride must be at least the region width" }
        require(bufferOffset >= 0 && bufferOffset + stride * height <= buffer.size) {
            "Destination buffer is too small"
        }
        var copied = 0
        for (row in 0 until height) {
            val sourceStart = (startY + row) * this.width + startX
            val destinationStart = bufferOffset + row * stride
            for (column in 0 until width) {
                buffer[destinationStart + column] = pixels[sourceStart + column]
            }
            copied += width
        }
        return copied
    }

    /** Returns this bitmap as an [ImageBitmap], mirroring Compose's brush/painter interop. */
    fun asImageBitmap(): ImageBitmap = this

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

    fun copy(): ImageBitmap = ImageBitmap(width, height, pixels.copyOf(), config, colorSpace, premultiplied)

    /** Returns a bitmap whose pixels use premultiplied alpha. */
    fun toPremultiplied(): ImageBitmap {
        if (premultiplied) return this
        val output = IntArray(pixels.size)
        for (index in pixels.indices) {
            val argb = pixels[index]
            val alpha = (argb ushr 24) and 0xFF
            if (alpha == 0) continue
            if (alpha == 255) {
                output[index] = argb
                continue
            }
            val red = (((argb ushr 16) and 0xFF) * alpha + 127) / 255
            val green = (((argb ushr 8) and 0xFF) * alpha + 127) / 255
            val blue = ((argb and 0xFF) * alpha + 127) / 255
            output[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
        }
        return ImageBitmap(width, height, output, config, colorSpace, premultiplied = true)
    }

    /** Returns a bitmap whose pixels use straight alpha. */
    fun toStraight(): ImageBitmap {
        if (!premultiplied) return this
        val output = IntArray(pixels.size)
        for (index in pixels.indices) {
            val argb = pixels[index]
            val alpha = (argb ushr 24) and 0xFF
            if (alpha == 0) continue
            if (alpha == 255) {
                output[index] = argb
                continue
            }
            val red = (((argb ushr 16) and 0xFF) * 255 + alpha / 2) / alpha
            val green = (((argb ushr 8) and 0xFF) * 255 + alpha / 2) / alpha
            val blue = ((argb and 0xFF) * 255 + alpha / 2) / alpha
            output[index] = (alpha shl 24) or
                (red.coerceIn(0, 255) shl 16) or
                (green.coerceIn(0, 255) shl 8) or
                blue.coerceIn(0, 255)
        }
        return ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
    }

    /**
     * Converts this bitmap to the requested storage [config], [colorSpace], and
     * alpha encoding. Conversions that only change metadata return a copy so
     * callers can cache the result independently.
     */
    fun convert(
        config: BitmapConfig = this.config,
        colorSpace: ColorSpace = this.colorSpace,
        premultiplied: Boolean = this.premultiplied,
    ): ImageBitmap {
        val straight = toStraight()
        val output = IntArray(pixels.size)
        for (index in straight.pixels.indices) {
            val argb = straight.pixels[index]
            val alpha = (argb ushr 24) and 0xFF
            val red = (argb ushr 16) and 0xFF
            val green = (argb ushr 8) and 0xFF
            val blue = argb and 0xFF
            output[index] = when (config) {
                BitmapConfig.Argb8888, BitmapConfig.F16 -> argb
                BitmapConfig.Alpha8 -> alpha shl 24
                BitmapConfig.Rgb565 -> {
                    val r5 = (red * 31 + 127) / 255
                    val g6 = (green * 63 + 127) / 255
                    val b5 = (blue * 31 + 127) / 255
                    (alpha shl 24) or
                        ((r5 * 255 + 15) / 31 shl 16) or
                        ((g6 * 255 + 31) / 63 shl 8) or
                        (b5 * 255 + 15) / 31
                }
            }
        }
        val converted = ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
        return if (premultiplied) converted.toPremultiplied() else converted
    }

    companion object {

        fun filled(width: Int, height: Int, argb: Int): ImageBitmap =
            ImageBitmap(width, height, IntArray(width * height).also { it.fill(argb) })

        fun transparent(width: Int, height: Int): ImageBitmap =
            ImageBitmap(width, height, IntArray(width * height))
    }
}

/** Returns this bitmap as an [ImageBitmap]. */
fun ImageBitmap.asImageBitmap(): ImageBitmap = this
