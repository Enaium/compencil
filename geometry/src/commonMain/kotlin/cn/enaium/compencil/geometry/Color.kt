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

import kotlin.jvm.JvmInline

import kotlin.math.roundToInt

/**
 * An sRGB color with 8 bits per channel and non-premultiplied alpha.
 *
 * The value is packed as `0xAARRGGBB`. A wider color model (Display P3,
 * linear spaces) can be added later without changing this representation's
 * consumers, but the framework currently works in sRGB.
 */
@JvmInline
value class Color(val value: ULong) {

    val alpha: Int get() = ((value shr 24) and 0xFFu).toInt()

    val red: Int get() = ((value shr 16) and 0xFFu).toInt()

    val green: Int get() = ((value shr 8) and 0xFFu).toInt()

    val blue: Int get() = (value and 0xFFu).toInt()

    val alphaFloat: Float get() = alpha / 255f

    val redFloat: Float get() = red / 255f

    val greenFloat: Float get() = green / 255f

    val blueFloat: Float get() = blue / 255f

    val isOpaque: Boolean get() = alpha == 255

    val isTransparent: Boolean get() = alpha == 0

    /** Returns a copy with the given channels; omitted channels keep their current value. */
    fun copy(
        alpha: Int = this.alpha,
        red: Int = this.red,
        green: Int = this.green,
        blue: Int = this.blue,
    ): Color = Color(packArgb(alpha, red, green, blue))

    fun withAlpha(alpha: Float): Color = copy(alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt())

    fun withAlpha(alpha: Int): Color = copy(alpha = alpha)

    fun toArgb(): Int = (value and 0xFFFFFFFFuL).toInt()

    fun toArgbLong(): Long = (value and 0xFFFFFFFFuL).toLong()

    /**
     * Composites this color over [background] using source-over with
     * non-premultiplied sRGB channels.
     */
    fun compositeOver(background: Color): Color {
        if (alpha == 0) return background
        if (alpha == 255) return this
        if (background.alpha == 0) return this
        val sa = alpha / 255f
        val ba = background.alpha / 255f
        val outA = sa + ba * (1f - sa)
        if (outA <= 0f) return Color.Transparent
        val r = (red * sa + background.red * ba * (1f - sa)) / outA
        val g = (green * sa + background.green * ba * (1f - sa)) / outA
        val b = (blue * sa + background.blue * ba * (1f - sa)) / outA
        return Color(
            packArgb((outA * 255f).roundToInt(), r.roundToInt(), g.roundToInt(), b.roundToInt()),
        )
    }

    override fun toString(): String =
        "Color(#${value.toString(16).padStart(8, '0')})"

    companion object {
        val Black = Color(0xFF000000u)
        val White = Color(0xFFFFFFFFu)
        val Transparent = Color(0x00000000u)
        val Red = Color(0xFFFF0000u)
        val Green = Color(0xFF00FF00u)
        val Blue = Color(0xFF0000FFu)
        val Yellow = Color(0xFFFFFF00u)
        val Cyan = Color(0xFF00FFFFu)
        val Magenta = Color(0xFFFF00FFu)
        val Gray = Color(0xFF808080u)
        val LightGray = Color(0xFFD3D3D3u)
        val DarkGray = Color(0xFFA9A9A9u)

        fun fromArgb(argb: Int): Color = Color((argb.toLong() and 0xFFFFFFFFL).toULong())

        fun fromArgb(alpha: Int, red: Int, green: Int, blue: Int): Color =
            Color(packArgb(alpha, red, green, blue))

        fun parse(hex: String): Color {
            val sanitized = hex.removePrefix("#")
            require(sanitized.length == 6 || sanitized.length == 8) {
                "Expected #RRGGBB or #AARRGGBB, got '$hex'"
            }
            val argb = if (sanitized.length == 6) "FF$sanitized" else sanitized
            return Color(argb.toULong(16))
        }
    }
}

/** Linear interpolation in sRGB space; alpha is interpolated linearly. */
fun lerp(start: Color, stop: Color, fraction: Float): Color {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop
    return Color(
        packArgb(
            (start.alpha + (stop.alpha - start.alpha) * fraction).roundToInt(),
            (start.red + (stop.red - start.red) * fraction).roundToInt(),
            (start.green + (stop.green - start.green) * fraction).roundToInt(),
            (start.blue + (stop.blue - start.blue) * fraction).roundToInt(),
        ),
    )
}

private fun packArgb(alpha: Int, red: Int, green: Int, blue: Int): ULong =
    ((alpha and 0xFF).toULong() shl 24) or
        ((red and 0xFF).toULong() shl 16) or
        ((green and 0xFF).toULong() shl 8) or
        (blue and 0xFF).toULong()
