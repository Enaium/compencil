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
 * A color with 8 bits per channel and non-premultiplied alpha.
 *
 * The low 32 bits are packed as `0xAARRGGBB` and interpreted in [colorSpace].
 * The color space is stored in bits 32..39 of [value]; [ColorSpace.Srgb] has
 * ordinal zero, so every legacy value (and every [Color] created by the
 * existing constructors) has zero upper bits and behaves exactly as before.
 * Renderers continue to consume the low 32 bits as sRGB; wide-gamut colors
 * can be converted with [convert] before rendering.
 */
@JvmInline
value class Color(val value: ULong) {

    val colorSpace: ColorSpace
        get() = ColorSpace.fromBits(((value shr 32) and 0xFFu).toInt())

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
    ): Color = Color(packColor(alpha, red, green, blue, colorSpace))

    /** Reinterprets the current channel values in [colorSpace] without converting them. */
    fun withColorSpace(colorSpace: ColorSpace): Color =
        Color(packColor(alpha, red, green, blue, colorSpace))

    /** Returns this color converted into [colorSpace]. */
    fun convert(colorSpace: ColorSpace): Color =
        Color(convertColor(value, this.colorSpace, colorSpace))

    fun withAlpha(alpha: Float): Color = copy(alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt())

    fun withAlpha(alpha: Int): Color = copy(alpha = alpha)

    fun toArgb(): Int = (value and 0xFFFFFFFFuL).toInt()

    fun toArgbLong(): Long = (value and 0xFFFFFFFFuL).toLong()

    /**
     * Composites this color over [background] using source-over with
     * non-premultiplied channels in this color's space. A background in a
     * different space is converted into this color's space first.
     */
    fun compositeOver(background: Color): Color {
        if (alpha == 0) return background
        if (alpha == 255) return this
        if (background.alpha == 0) return this
        val target = if (background.colorSpace == colorSpace) background else background.convert(colorSpace)
        val sa = alpha / 255f
        val ba = target.alpha / 255f
        val outA = sa + ba * (1f - sa)
        if (outA <= 0f) return Color.Transparent
        val r = (red * sa + target.red * ba * (1f - sa)) / outA
        val g = (green * sa + target.green * ba * (1f - sa)) / outA
        val b = (blue * sa + target.blue * ba * (1f - sa)) / outA
        return Color(
            packColor(
                (outA * 255f).roundToInt(),
                r.roundToInt(),
                g.roundToInt(),
                b.roundToInt(),
                colorSpace,
            ),
        )
    }

    override fun toString(): String {
        val packed = (value and 0xFFFFFFFFuL).toString(16).padStart(8, '0')
        return if (colorSpace == ColorSpace.Srgb) "Color(#$packed)" else "Color(#$packed ${colorSpace.name})"
    }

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
        val Gray = Color(0xFF888888u)
        val LightGray = Color(0xFFCCCCCCu)
        val DarkGray = Color(0xFF444444u)

        fun fromArgb(argb: Int): Color = Color((argb.toLong() and 0xFFFFFFFFL).toULong())

        fun fromArgb(argb: Int, colorSpace: ColorSpace): Color = Color(
            packColor((argb ushr 24) and 0xFF, (argb ushr 16) and 0xFF, (argb ushr 8) and 0xFF, argb and 0xFF, colorSpace),
        )

        fun fromArgb(alpha: Int, red: Int, green: Int, blue: Int): Color =
            Color(packColor(alpha, red, green, blue, ColorSpace.Srgb))

        fun fromArgb(alpha: Int, red: Int, green: Int, blue: Int, colorSpace: ColorSpace): Color =
            Color(packColor(alpha, red, green, blue, colorSpace))

        fun fromFloats(
            red: Float,
            green: Float,
            blue: Float,
            alpha: Float = 1f,
            colorSpace: ColorSpace = ColorSpace.Srgb,
        ): Color = Color(
            packColor(
                (alpha.coerceIn(0f, 1f) * 255f).roundToInt(),
                (red.coerceIn(0f, 1f) * 255f).roundToInt(),
                (green.coerceIn(0f, 1f) * 255f).roundToInt(),
                (blue.coerceIn(0f, 1f) * 255f).roundToInt(),
                colorSpace,
            ),
        )

        fun parse(hex: String): Color = parse(hex, ColorSpace.Srgb)

        fun parse(hex: String, colorSpace: ColorSpace): Color {
            val sanitized = hex.removePrefix("#")
            require(sanitized.length == 6 || sanitized.length == 8) {
                "Expected #RRGGBB or #AARRGGBB, got '$hex'"
            }
            val argb = if (sanitized.length == 6) "FF$sanitized" else sanitized
            val packed = argb.toULong(16)
            return Color(
                packColor(
                    ((packed shr 24) and 0xFFu).toInt(),
                    ((packed shr 16) and 0xFFu).toInt(),
                    ((packed shr 8) and 0xFFu).toInt(),
                    (packed and 0xFFu).toInt(),
                    colorSpace,
                ),
            )
        }
    }
}

/** Creates an sRGB color from a 32-bit ARGB integer. */
fun Color(color: Int): Color = Color.fromArgb(color)

/** Creates an sRGB color from a 32-bit ARGB value, matching Compose's Long overload. */
fun Color(color: Long): Color = Color.fromArgb(color.toInt())

/** Creates an sRGB color from 8-bit red, green, blue and alpha channels. */
fun Color(red: Int, green: Int, blue: Int, alpha: Int = 0xFF): Color =
    Color.fromArgb(alpha, red, green, blue)

/** Creates a color from normalized float channels and an optional color space. */
fun Color(
    red: Float,
    green: Float,
    blue: Float,
    alpha: Float = 1f,
    colorSpace: ColorSpace = ColorSpace.Srgb,
): Color = Color.fromFloats(red, green, blue, alpha, colorSpace)

/**
 * Linear interpolation in the start color's space; alpha is interpolated
 * linearly. When the colors use different spaces the stop is converted into
 * the start's space first so the result stays consistent.
 */
fun lerp(start: Color, stop: Color, fraction: Float): Color {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop
    val space = start.colorSpace
    val target = if (stop.colorSpace == space) stop else stop.convert(space)
    return Color(
        packColor(
            (start.alpha + (target.alpha - start.alpha) * fraction).roundToInt(),
            (start.red + (target.red - start.red) * fraction).roundToInt(),
            (start.green + (target.green - start.green) * fraction).roundToInt(),
            (start.blue + (target.blue - start.blue) * fraction).roundToInt(),
            space,
        ),
    )
}

internal fun packColor(
    alpha: Int,
    red: Int,
    green: Int,
    blue: Int,
    colorSpace: ColorSpace = ColorSpace.Srgb,
): ULong =
    ((alpha and 0xFF).toULong() shl 24) or
        ((red and 0xFF).toULong() shl 16) or
        ((green and 0xFF).toULong() shl 8) or
        (blue and 0xFF).toULong() or
        ((colorSpace.ordinal and 0xFF).toULong() shl 32)
