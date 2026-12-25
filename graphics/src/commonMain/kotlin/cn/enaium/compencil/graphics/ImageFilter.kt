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
import kotlin.math.floor

/** A raster image operation applied to an [ImageBitmap]. */
sealed interface ImageFilter {

    data class Blur(
        val sigmaX: Float,
        val sigmaY: Float,
        val tileMode: TileMode = TileMode.Clamp,
    ) : ImageFilter

    data class Color(val colorFilter: cn.enaium.compencil.graphics.ColorFilter) : ImageFilter

    /** Translates the filtered result by [offsetX] and [offsetY] pixels. */
    data class Offset(val offsetX: Float, val offsetY: Float) : ImageFilter

    /** Applies [inner] first, then feeds the result into [outer]. */
    data class Chain(val outer: ImageFilter, val inner: ImageFilter) : ImageFilter

    /** A draw-phase blur whose radius varies according to [radiusSpec]. */
    data class ProgressiveBlur(
        val radiusSpec: BlurRadiusSpec,
        val density: Float = 1f,
        val tileMode: TileMode = TileMode.Clamp,
        val grainIntensity: Float = 0f,
    ) : ImageFilter

    companion object {

        fun blur(
            sigmaX: Float,
            sigmaY: Float = sigmaX,
            tileMode: TileMode = TileMode.Clamp,
        ): ImageFilter = Blur(sigmaX.coerceAtLeast(0f), sigmaY.coerceAtLeast(0f), tileMode)

        fun color(colorFilter: cn.enaium.compencil.graphics.ColorFilter): ImageFilter = Color(colorFilter)

        fun offset(offsetX: Float, offsetY: Float): ImageFilter = Offset(offsetX, offsetY)

        fun chain(outer: ImageFilter, inner: ImageFilter): ImageFilter = Chain(outer, inner)

        /** Creates a density-aware [BlurEffect]. */
        fun blurEffect(
            radiusX: cn.enaium.compencil.geometry.Dp,
            radiusY: cn.enaium.compencil.geometry.Dp = radiusX,
            edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
        ): BlurEffect = BlurEffect(radiusX, radiusY, edgeTreatment)
    }
}

fun ImageBitmap.filtered(filter: ImageFilter?, density: Float = 1f): ImageBitmap = when (filter) {
    null -> this
    is ImageFilter.Color -> colorFiltered(filter.colorFilter)
    is ImageFilter.Blur -> {
        if (filter.sigmaX <= 0f && filter.sigmaY <= 0f) {
            copy()
        } else {
            blurBitmap(filter.sigmaX, filter.sigmaY, filter.tileMode)
        }
    }
    is ImageFilter.Offset -> offsetBitmap(filter.offsetX, filter.offsetY)
    is ImageFilter.Chain -> filtered(filter.inner, density).filtered(filter.outer, density)
    is BlurEffect -> filtered(filter.toBlur(density))
    is ImageFilter.ProgressiveBlur -> progressiveBlurBitmap(filter)
}

private fun ImageBitmap.copy(): ImageBitmap =
    ImageBitmap(width, height, pixels.copyOf(), config, colorSpace, premultiplied)

private fun ImageBitmap.offsetBitmap(offsetX: Float, offsetY: Float): ImageBitmap {
    if (!offsetX.isFinite() || !offsetY.isFinite()) return copy()
    val roundedX = kotlin.math.round(offsetX).toInt()
    val roundedY = kotlin.math.round(offsetY).toInt()
    if (offsetX == roundedX.toFloat() && offsetY == roundedY.toFloat()) {
        val output = IntArray(pixels.size)
        for (y in 0 until height) {
            val sourceY = y - roundedY
            if (sourceY !in 0 until height) continue
            for (x in 0 until width) {
                val sourceX = x - roundedX
                if (sourceX !in 0 until width) continue
                output[y * width + x] = pixels[sourceY * width + sourceX]
            }
        }
        return ImageBitmap(width, height, output, config, colorSpace, premultiplied = premultiplied)
    }
    if (premultiplied) return toStraight().offsetBitmap(offsetX, offsetY)
    val output = IntArray(pixels.size)
    val left = floor(offsetX).toInt()
    val top = floor(offsetY).toInt()
    val fractionX = offsetX - left
    val fractionY = offsetY - top
    fun sample(x: Int, y: Int, shift: Int): Float {
        if (x !in 0 until width || y !in 0 until height) return 0f
        val argb = pixels[y * width + x]
        val alpha = (argb ushr 24) and 0xFF
        if (shift == 24) return alpha.toFloat()
        return ((argb ushr shift) and 0xFF) * (alpha / 255f)
    }
    fun interpolate(x: Int, y: Int, shift: Int): Float {
        fun row(sourceY: Int): Float {
            val leftSample = sample(x - left - 1, sourceY, shift)
            val rightSample = sample(x - left, sourceY, shift)
            return leftSample * fractionX + rightSample * (1f - fractionX)
        }
        val topValue = row(y - top - 1)
        val bottomValue = row(y - top)
        return topValue * fractionY + bottomValue * (1f - fractionY)
    }
    for (y in 0 until height) {
        for (x in 0 until width) {
            val alpha = interpolate(x, y, 24).toInt().coerceIn(0, 255)
            if (alpha == 0) continue
            val red = (interpolate(x, y, 16) * 255f / alpha).toInt().coerceIn(0, 255)
            val green = (interpolate(x, y, 8) * 255f / alpha).toInt().coerceIn(0, 255)
            val blue = (interpolate(x, y, 0) * 255f / alpha).toInt().coerceIn(0, 255)
            output[y * width + x] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }
    return ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
}

private fun ImageBitmap.blurBitmap(sigmaX: Float, sigmaY: Float, tileMode: TileMode): ImageBitmap {
    if (width <= 0 || height <= 0) return this
    if (premultiplied) return toStraight().blurBitmap(sigmaX, sigmaY, tileMode)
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
    return ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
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

private fun ImageBitmap.progressiveBlurBitmap(filter: ImageFilter.ProgressiveBlur): ImageBitmap {
    if (width <= 0 || height <= 0) return this
    if (premultiplied) return toStraight().progressiveBlurBitmap(filter)
    val maxSigma = filter.radiusSpec.maxRadius().value * filter.density
    if (maxSigma <= 0f) return this
    // Sampling several uniform blur levels keeps the variable-radius pass
    // allocation-bounded while still producing smooth gradients.
    val levels = 4
    val blurred = Array(levels + 1) { index ->
        blurBitmap(maxSigma * index / levels, maxSigma * index / levels, filter.tileMode)
    }
    val output = IntArray(pixels.size)
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) {
            val sigma = filter.radiusSpec.radiusAt(x + 0.5f, y + 0.5f, width, height, filter.density)
            val position = (sigma / maxSigma * levels).coerceIn(0f, levels.toFloat())
            val lower = position.toInt().coerceIn(0, levels)
            val upper = (lower + 1).coerceAtMost(levels)
            var pixel = blendPixels(
                blurred[lower].pixels[row + x],
                blurred[upper].pixels[row + x],
                position - lower,
            )
            if (filter.grainIntensity > 0f && sigma > 0f) {
                val grain = filter.grainIntensity * (sigma / maxSigma)
                pixel = addGrain(pixel, x, y, grain)
            }
            output[row + x] = pixel
        }
    }
    return ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
}

private fun blendPixels(first: Int, second: Int, fraction: Float): Int {
    if (fraction <= 0f) return first
    if (fraction >= 1f) return second
    val a1 = (first ushr 24) and 0xFF
    val a2 = (second ushr 24) and 0xFF
    val alpha = (a1 + (a2 - a1) * fraction).toInt().coerceIn(0, 255)
    if (alpha == 0) return 0
    fun channel(shift: Int): Int {
        val c1 = (first ushr shift) and 0xFF
        val c2 = (second ushr shift) and 0xFF
        val premultiplied = (c1 * a1) * (1f - fraction) + (c2 * a2) * fraction
        return (premultiplied / alpha).toInt().coerceIn(0, 255)
    }
    return (alpha shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

private fun addGrain(pixel: Int, x: Int, y: Int, intensity: Float): Int {
    val alpha = (pixel ushr 24) and 0xFF
    if (alpha == 0) return pixel
    var hash = x * 374761393 + y * 668265263
    hash = (hash xor (hash ushr 13)) * 1274126177
    hash = hash xor (hash ushr 16)
    val noise = ((hash and 0xFF) / 255f - 0.5f) * intensity * 64f
    fun adjust(shift: Int): Int = (((pixel ushr shift) and 0xFF) + noise).toInt().coerceIn(0, 255)
    return (alpha shl 24) or (adjust(16) shl 16) or (adjust(8) shl 8) or adjust(0)
}
