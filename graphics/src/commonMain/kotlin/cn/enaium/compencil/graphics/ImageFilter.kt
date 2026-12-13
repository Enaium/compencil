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

import kotlin.math.ceil

/** A raster image operation applied to an [ImageBitmap]. */
sealed interface ImageFilter {

    data class Blur(
        val sigmaX: Float,
        val sigmaY: Float,
        val tileMode: TileMode = TileMode.Clamp,
    ) : ImageFilter

    data class Color(val colorFilter: cn.enaium.compencil.graphics.ColorFilter) : ImageFilter

    companion object {

        fun blur(
            sigmaX: Float,
            sigmaY: Float = sigmaX,
            tileMode: TileMode = TileMode.Clamp,
        ): ImageFilter = Blur(sigmaX.coerceAtLeast(0f), sigmaY.coerceAtLeast(0f), tileMode)

        fun color(colorFilter: cn.enaium.compencil.graphics.ColorFilter): ImageFilter = Color(colorFilter)
    }
}

fun ImageBitmap.filtered(filter: ImageFilter?): ImageBitmap = when (filter) {
    null -> this
    is ImageFilter.Color -> colorFiltered(filter.colorFilter)
    is ImageFilter.Blur -> {
        if (filter.sigmaX <= 0f && filter.sigmaY <= 0f) {
            copy()
        } else {
            blurBitmap(filter.sigmaX, filter.sigmaY, filter.tileMode)
        }
    }
}

private fun ImageBitmap.copy(): ImageBitmap = ImageBitmap(width, height, pixels.copyOf())

private fun ImageBitmap.blurBitmap(sigmaX: Float, sigmaY: Float, tileMode: TileMode): ImageBitmap {
    if (width <= 0 || height <= 0) return this
    val source = IntArray(pixels.size)
    // Premultiply so transparent pixels do not pull colored edges toward black.
    for (index in pixels.indices) {
        val argb = pixels[index]
        val alpha = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) * alpha + 127) / 255
        val g = (((argb ushr 8) and 0xFF) * alpha + 127) / 255
        val b = ((argb and 0xFF) * alpha + 127) / 255
        source[index] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
    }
    val horizontalRadius = radiusFor(sigmaX)
    val verticalRadius = radiusFor(sigmaY)
    var current = source
    var next = IntArray(source.size)
    if (horizontalRadius > 0) {
        current = boxBlur(current, width, height, horizontalRadius, true, tileMode)
        current = boxBlur(current, width, height, horizontalRadius, true, tileMode)
    }
    if (verticalRadius > 0) {
        next = boxBlur(current, width, height, verticalRadius, false, tileMode)
        next = boxBlur(next, width, height, verticalRadius, false, tileMode)
        current = next
    }
    val output = IntArray(current.size)
    for (index in current.indices) {
        val argb = current[index]
        val alpha = (argb ushr 24) and 0xFF
        if (alpha == 0) continue
        val r = ((((argb ushr 16) and 0xFF) * 255 + alpha / 2) / alpha).coerceIn(0, 255)
        val g = ((((argb ushr 8) and 0xFF) * 255 + alpha / 2) / alpha).coerceIn(0, 255)
        val b = (((argb and 0xFF) * 255 + alpha / 2) / alpha).coerceIn(0, 255)
        output[index] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
    }
    return ImageBitmap(width, height, output)
}

private fun radiusFor(sigma: Float): Int =
    if (sigma <= 0f) 0 else ceil(sigma * 1.5).toInt().coerceAtLeast(1)

private fun boxBlur(
    source: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
    tileMode: TileMode,
): IntArray {
    val output = IntArray(source.size)
    val lineLength = if (horizontal) width else height
    val lines = if (horizontal) height else width
    val diameter = radius * 2 + 1

    fun read(line: Int, index: Int): Int {
        val bounded = when (tileMode) {
            TileMode.Clamp -> index.coerceIn(0, lineLength - 1)
            TileMode.Repeat -> ((index % lineLength) + lineLength) % lineLength
            TileMode.Mirror -> {
                val period = (lineLength - 1).coerceAtLeast(1)
                val wrapped = ((index % (period * 2)) + period * 2) % (period * 2)
                if (wrapped < lineLength) wrapped else period * 2 - wrapped
            }
            TileMode.Decal -> index
        }
        if (bounded !in 0 until lineLength) return 0
        return source[if (horizontal) line * width + bounded else bounded * width + line]
    }

    fun channel(pixel: Int, shift: Int): Int = (pixel ushr shift) and 0xFF

    for (line in 0 until lines) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (offset in -radius..radius) {
            val pixel = read(line, offset)
            a += channel(pixel, 24)
            r += channel(pixel, 16)
            g += channel(pixel, 8)
            b += channel(pixel, 0)
        }
        for (position in 0 until lineLength) {
            val index = if (horizontal) line * width + position else position * width + line
            output[index] = ((a / diameter) shl 24) or
                ((r / diameter) shl 16) or
                ((g / diameter) shl 8) or
                (b / diameter)
            val outgoing = read(line, position - radius)
            val incoming = read(line, position + radius + 1)
            a += channel(incoming, 24) - channel(outgoing, 24)
            r += channel(incoming, 16) - channel(outgoing, 16)
            g += channel(incoming, 8) - channel(outgoing, 8)
            b += channel(incoming, 0) - channel(outgoing, 0)
        }
    }
    return output
}
