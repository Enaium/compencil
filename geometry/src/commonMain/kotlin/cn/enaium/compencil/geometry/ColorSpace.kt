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

package cn.enaium.compencil.geometry

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The color space in which a [Color]'s 8-bit channels are encoded.
 *
 * The space is stored in the upper bits of [Color.value]; the low 32 bits
 * remain the familiar `0xAARRGGBB` sRGB layout. [Srgb] has ordinal zero so
 * every existing color value keeps exactly the same bit representation.
 */
enum class ColorSpace {
    /** Standard sRGB with the sRGB transfer function. */
    Srgb,

    /** Linear-light sRGB with the same primaries as [Srgb]. */
    LinearSrgb,

    /** Display P3 with the sRGB transfer function. */
    DisplayP3,

    /** Linear-light Display P3. */
    DisplayP3Linear,

    /** Adobe RGB (1998) with its gamma 563/256 transfer function. */
    AdobeRgb,
    ;

    val isLinear: Boolean get() = this == LinearSrgb || this == DisplayP3Linear

    companion object {
        val Default: ColorSpace get() = Srgb

        /** All standard spaces in declaration order. */
        val standard: List<ColorSpace> get() = entries

        internal fun fromBits(bits: Int): ColorSpace = entries.getOrElse(bits) { Srgb }
    }
}

/** Standard [ColorSpace] instances for callers that prefer a value namespace. */
object ColorSpaces {
    val Srgb: ColorSpace get() = ColorSpace.Srgb
    val LinearSrgb: ColorSpace get() = ColorSpace.LinearSrgb
    val DisplayP3: ColorSpace get() = ColorSpace.DisplayP3
    val DisplayP3Linear: ColorSpace get() = ColorSpace.DisplayP3Linear
    val AdobeRgb: ColorSpace get() = ColorSpace.AdobeRgb
}

private const val ADOBE_GAMMA = 563f / 256f

internal fun srgbToLinear(value: Float): Float =
    if (value <= 0.04045f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)

internal fun linearToSrgb(value: Float): Float =
    if (value <= 0.0031308f) value * 12.92f else 1.055f * value.pow(1f / 2.4f) - 0.055f

private fun encodeTransfer(value: Float, space: ColorSpace): Float = when (space) {
    ColorSpace.Srgb, ColorSpace.DisplayP3 -> srgbToLinear(value)
    ColorSpace.LinearSrgb, ColorSpace.DisplayP3Linear -> value
    ColorSpace.AdobeRgb -> value.coerceAtLeast(0f).pow(ADOBE_GAMMA)
}

private fun decodeTransfer(value: Float, space: ColorSpace): Float = when (space) {
    ColorSpace.Srgb, ColorSpace.DisplayP3 -> linearToSrgb(value)
    ColorSpace.LinearSrgb, ColorSpace.DisplayP3Linear -> value
    ColorSpace.AdobeRgb -> value.coerceAtLeast(0f).pow(1f / ADOBE_GAMMA)
}

/** Converts linear-light channels from the source primaries into linear sRGB. */
private fun linearToLinearSrgb(r: Float, g: Float, b: Float, space: ColorSpace): FloatArray = when (space) {
    ColorSpace.Srgb, ColorSpace.LinearSrgb -> floatArrayOf(r, g, b)
    ColorSpace.DisplayP3Linear -> floatArrayOf(
        1.2249401f * r - 0.2249404f * g,
        -0.0420569f * r + 1.0420571f * g,
        -0.0196376f * r - 0.0786361f * g + 1.0982735f * b,
    )
    ColorSpace.DisplayP3 -> floatArrayOf(
        1.2249401f * r - 0.2249404f * g,
        -0.0420569f * r + 1.0420571f * g,
        -0.0196376f * r - 0.0786361f * g + 1.0982735f * b,
    )
    ColorSpace.AdobeRgb -> floatArrayOf(
        1.3982831f * r - 0.3982831f * g,
        g,
        -0.0429383f * g + 1.0429383f * b,
    )
}

/** Converts linear sRGB channels into linear-light channels in the target primaries. */
private fun linearSrgbToLinear(r: Float, g: Float, b: Float, space: ColorSpace): FloatArray = when (space) {
    ColorSpace.Srgb, ColorSpace.LinearSrgb -> floatArrayOf(r, g, b)
    ColorSpace.DisplayP3Linear, ColorSpace.DisplayP3 -> floatArrayOf(
        0.8224621f * r + 0.1775380f * g,
        0.0331941f * r + 0.9668058f * g,
        0.0170827f * r + 0.0723974f * g + 0.9105499f * b,
    )
    ColorSpace.AdobeRgb -> floatArrayOf(
        0.7151627f * r + 0.2848373f * g,
        g,
        0.0411705f * g + 0.9588295f * b,
    )
}

/** Converts 8-bit non-premultiplied channels from one color space to another. */
internal fun convertColor(value: ULong, from: ColorSpace, to: ColorSpace): ULong {
    if (from == to) return value
    val alpha = ((value shr 24) and 0xFFu).toInt()
    val red = ((value shr 16) and 0xFFu).toInt() / 255f
    val green = ((value shr 8) and 0xFFu).toInt() / 255f
    val blue = (value and 0xFFu).toInt() / 255f
    // Decode the source transfer function, move to linear sRGB, then encode the
    // target transfer function. Intermediate values are kept unclamped so
    // out-of-gamut primaries survive when converting back to a wider space.
    val linearSource = floatArrayOf(
        encodeTransfer(red, from),
        encodeTransfer(green, from),
        encodeTransfer(blue, from),
    )
    val linearSrgb = linearToLinearSrgb(linearSource[0], linearSource[1], linearSource[2], from)
    val linearTarget = linearSrgbToLinear(linearSrgb[0], linearSrgb[1], linearSrgb[2], to)
    fun encode(channel: Float): Int =
        (decodeTransfer(channel, to) * 255f).roundToInt().coerceIn(0, 255)
    return packColor(
        alpha = alpha,
        red = encode(linearTarget[0]),
        green = encode(linearTarget[1]),
        blue = encode(linearTarget[2]),
        colorSpace = to,
    )
}
