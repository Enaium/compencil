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

import cn.enaium.compencil.geometry.Color
import kotlin.math.roundToInt

enum class BlendMode {
    Clear,
    Src,
    Dst,
    SrcOver,
    DstOver,
    SrcIn,
    DstIn,
    SrcOut,
    DstOut,
    SrcAtop,
    DstAtop,
    Xor,
    Plus,
    Modulate,
    Screen,
    Overlay,
    Darken,
    Lighten,
    ColorDodge,
    ColorBurn,
    HardLight,
    SoftLight,
    Difference,
    Exclusion,
    Multiply,
    Hue,
    Saturation,
    Color,
    Luminosity,
}

/** A 4x5 row-major color matrix using normalized channels. */
class ColorMatrix(val values: FloatArray) {

    init {
        require(values.size == 20) { "ColorMatrix needs exactly 20 values" }
    }

    fun transform(argb: Int): Int {
        val a = ((argb ushr 24) and 0xFF) / 255f
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        fun channel(row: Int): Int {
            val offset = row * 5
            return (
                values[offset] * r +
                    values[offset + 1] * g +
                    values[offset + 2] * b +
                    values[offset + 3] * a +
                    values[offset + 4]
                ).coerceIn(0f, 1f).times(255f).roundToInt()
        }
        return (channel(3) shl 24) or (channel(0) shl 16) or (channel(1) shl 8) or channel(2)
    }

    companion object {
        fun identity(): ColorMatrix = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )

        fun saturation(saturation: Float): ColorMatrix {
            val inv = 1f - saturation
            val r = 0.213f * inv
            val g = 0.715f * inv
            val b = 0.072f * inv
            return ColorMatrix(
                floatArrayOf(
                    r + saturation, g, b, 0f, 0f,
                    r, g + saturation, b, 0f, 0f,
                    r, g, b + saturation, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }
    }
}

/** A per-pixel filter applied by painters before compositing. */
sealed interface ColorFilter {

    data class Tint(val color: Color, val blendMode: BlendMode = BlendMode.SrcIn) : ColorFilter

    data class Matrix(val colorMatrix: ColorMatrix) : ColorFilter

    fun apply(argb: Int): Int = when (this) {
        is Tint -> applyTint(argb, color, blendMode)
        is Matrix -> colorMatrix.transform(argb)
    }

    fun apply(color: Color): Color = Color.fromArgb(apply(color.toArgb()))

    companion object {
        fun tint(color: Color, blendMode: BlendMode = BlendMode.SrcIn): ColorFilter = Tint(color, blendMode)

        fun colorMatrix(colorMatrix: ColorMatrix): ColorFilter = Matrix(colorMatrix)
    }
}

private fun applyTint(argb: Int, tint: Color, blendMode: BlendMode): Int {
    val dstA = ((argb ushr 24) and 0xFF) / 255f
    if (dstA <= 0f) return 0
    // Preserve the established tint contract for the original modes.
    when (blendMode) {
        BlendMode.SrcIn -> {
            val alpha = (tint.alpha * dstA).roundToInt().coerceIn(0, 255)
            return (alpha shl 24) or (tint.red shl 16) or (tint.green shl 8) or tint.blue
        }
        BlendMode.SrcOver -> {
            val source = tint.withAlpha(tint.alphaFloat * dstA)
            return source.compositeOver(Color.fromArgb(argb)).toArgb()
        }
        BlendMode.Multiply -> {
            val r = tint.red * ((argb ushr 16) and 0xFF) / 255
            val g = tint.green * ((argb ushr 8) and 0xFF) / 255
            val b = tint.blue * (argb and 0xFF) / 255
            return (((tint.alphaFloat * dstA * 255f).roundToInt()) shl 24) or (r shl 16) or (g shl 8) or b
        }
        BlendMode.Screen -> {
            fun screen(source: Int, tintChannel: Int): Int =
                255 - (255 - source) * (255 - tintChannel) / 255
            val r = screen((argb ushr 16) and 0xFF, tint.red)
            val g = screen((argb ushr 8) and 0xFF, tint.green)
            val b = screen(argb and 0xFF, tint.blue)
            return (((tint.alphaFloat * dstA * 255f).roundToInt()) shl 24) or (r shl 16) or (g shl 8) or b
        }
        BlendMode.Plus -> {
            fun plus(source: Int, tintChannel: Int): Int = (source + tintChannel).coerceAtMost(255)
            val a = ((dstA + tint.alphaFloat) * 255f).roundToInt().coerceAtMost(255)
            return (a shl 24) or
                (plus((argb ushr 16) and 0xFF, tint.red) shl 16) or
                (plus((argb ushr 8) and 0xFF, tint.green) shl 8) or
                plus(argb and 0xFF, tint.blue)
        }
        else -> Unit
    }
    val srcA = tint.alphaFloat * dstA
    val sr = tint.red / 255f
    val sg = tint.green / 255f
    val sb = tint.blue / 255f
    val dr = ((argb ushr 16) and 0xFF) / 255f
    val dg = ((argb ushr 8) and 0xFF) / 255f
    val db = (argb and 0xFF) / 255f

    var outA: Float
    var premulR: Float
    var premulG: Float
    var premulB: Float
    when (blendMode) {
        BlendMode.Clear -> return 0
        BlendMode.Dst -> return argb
        BlendMode.Src -> {
            outA = srcA
            premulR = srcA * sr
            premulG = srcA * sg
            premulB = srcA * sb
        }
        BlendMode.SrcOver -> {
            outA = srcA + dstA - srcA * dstA
            premulR = srcA * sr + dstA * dr * (1f - srcA)
            premulG = srcA * sg + dstA * dg * (1f - srcA)
            premulB = srcA * sb + dstA * db * (1f - srcA)
        }
        BlendMode.DstOver -> {
            outA = srcA + dstA - srcA * dstA
            premulR = dstA * dr + srcA * sr * (1f - dstA)
            premulG = dstA * dg + srcA * sg * (1f - dstA)
            premulB = dstA * db + srcA * sb * (1f - dstA)
        }
        BlendMode.SrcIn -> {
            outA = srcA * dstA
            premulR = srcA * sr * dstA
            premulG = srcA * sg * dstA
            premulB = srcA * sb * dstA
        }
        BlendMode.DstIn -> {
            outA = dstA * srcA
            premulR = dstA * dr * srcA
            premulG = dstA * dg * srcA
            premulB = dstA * db * srcA
        }
        BlendMode.SrcOut -> {
            outA = srcA * (1f - dstA)
            premulR = srcA * sr * (1f - dstA)
            premulG = srcA * sg * (1f - dstA)
            premulB = srcA * sb * (1f - dstA)
        }
        BlendMode.DstOut -> {
            outA = dstA * (1f - srcA)
            premulR = dstA * dr * (1f - srcA)
            premulG = dstA * dg * (1f - srcA)
            premulB = dstA * db * (1f - srcA)
        }
        BlendMode.SrcAtop -> {
            outA = dstA
            premulR = srcA * sr * dstA + dstA * dr * (1f - srcA)
            premulG = srcA * sg * dstA + dstA * dg * (1f - srcA)
            premulB = srcA * sb * dstA + dstA * db * (1f - srcA)
        }
        BlendMode.DstAtop -> {
            outA = srcA
            premulR = dstA * dr * srcA + srcA * sr * (1f - dstA)
            premulG = dstA * dg * srcA + srcA * sg * (1f - dstA)
            premulB = dstA * db * srcA + srcA * sb * (1f - dstA)
        }
        BlendMode.Xor -> {
            outA = srcA * (1f - dstA) + dstA * (1f - srcA)
            premulR = srcA * sr * (1f - dstA) + dstA * dr * (1f - srcA)
            premulG = srcA * sg * (1f - dstA) + dstA * dg * (1f - srcA)
            premulB = srcA * sb * (1f - dstA) + dstA * db * (1f - srcA)
        }
        BlendMode.Plus -> {
            outA = (srcA + dstA).coerceAtMost(1f)
            premulR = (srcA * sr + dstA * dr).coerceAtMost(1f)
            premulG = (srcA * sg + dstA * dg).coerceAtMost(1f)
            premulB = (srcA * sb + dstA * db).coerceAtMost(1f)
        }
        BlendMode.Modulate -> {
            outA = srcA * dstA
            premulR = srcA * sr * dstA * dr
            premulG = srcA * sg * dstA * dg
            premulB = srcA * sb * dstA * db
        }
        BlendMode.Multiply,
        BlendMode.Screen,
        BlendMode.Overlay,
        BlendMode.Darken,
        BlendMode.Lighten,
        BlendMode.ColorDodge,
        BlendMode.ColorBurn,
        BlendMode.HardLight,
        BlendMode.SoftLight,
        BlendMode.Difference,
        BlendMode.Exclusion,
        -> {
            outA = srcA + dstA - srcA * dstA
            premulR = blendColor(blendMode, sr, dr, srcA, dstA)
            premulG = blendColor(blendMode, sg, dg, srcA, dstA)
            premulB = blendColor(blendMode, sb, db, srcA, dstA)
        }
        BlendMode.Hue,
        BlendMode.Saturation,
        BlendMode.Color,
        BlendMode.Luminosity,
        -> {
            val blended = blendNonSeparable(blendMode, sr, sg, sb, dr, dg, db)
            outA = srcA + dstA - srcA * dstA
            premulR = (1f - dstA) * srcA * sr + (1f - srcA) * dstA * dr + srcA * dstA * blended[0]
            premulG = (1f - dstA) * srcA * sg + (1f - srcA) * dstA * dg + srcA * dstA * blended[1]
            premulB = (1f - dstA) * srcA * sb + (1f - srcA) * dstA * db + srcA * dstA * blended[2]
        }
    }
    if (outA <= 0f) return 0
    val alpha = (outA * 255f).roundToInt().coerceIn(0, 255)
    val red = (premulR / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    val green = (premulG / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    val blue = (premulB / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
}


/**
 * Composites [source] over [backdrop] using [blendMode] with straight-alpha
 * channels. [coverage] interpolates the full blend against the backdrop in
 * premultiplied space, which models anti-aliased shape edges.
 */
fun compositeBlend(
    source: Color,
    backdrop: Color,
    blendMode: BlendMode = BlendMode.SrcOver,
    coverage: Float = 1f,
): Color {
    val alphaCoverage = if (coverage.isNaN()) 0f else coverage.coerceIn(0f, 1f)
    if (alphaCoverage <= 0f) return backdrop
    val srcA = source.alpha / 255f
    val dstA = backdrop.alpha / 255f
    val sr = source.red / 255f
    val sg = source.green / 255f
    val sb = source.blue / 255f
    val dr = backdrop.red / 255f
    val dg = backdrop.green / 255f
    val db = backdrop.blue / 255f
    var outA: Float
    var r: Float
    var g: Float
    var b: Float
    when (blendMode) {
        BlendMode.Clear -> {
            outA = 0f
            r = 0f
            g = 0f
            b = 0f
        }
        BlendMode.Dst -> {
            outA = dstA
            r = dstA * dr
            g = dstA * dg
            b = dstA * db
        }
        BlendMode.Src -> {
            outA = srcA
            r = srcA * sr
            g = srcA * sg
            b = srcA * sb
        }
        BlendMode.SrcOver -> {
            outA = srcA + dstA - srcA * dstA
            r = srcA * sr + dstA * dr * (1f - srcA)
            g = srcA * sg + dstA * dg * (1f - srcA)
            b = srcA * sb + dstA * db * (1f - srcA)
        }
        BlendMode.DstOver -> {
            outA = srcA + dstA - srcA * dstA
            r = dstA * dr + srcA * sr * (1f - dstA)
            g = dstA * dg + srcA * sg * (1f - dstA)
            b = dstA * db + srcA * sb * (1f - dstA)
        }
        BlendMode.SrcIn -> {
            outA = srcA * dstA
            r = srcA * sr * dstA
            g = srcA * sg * dstA
            b = srcA * sb * dstA
        }
        BlendMode.DstIn -> {
            outA = dstA * srcA
            r = dstA * dr * srcA
            g = dstA * dg * srcA
            b = dstA * db * srcA
        }
        BlendMode.SrcOut -> {
            outA = srcA * (1f - dstA)
            r = srcA * sr * (1f - dstA)
            g = srcA * sg * (1f - dstA)
            b = srcA * sb * (1f - dstA)
        }
        BlendMode.DstOut -> {
            outA = dstA * (1f - srcA)
            r = dstA * dr * (1f - srcA)
            g = dstA * dg * (1f - srcA)
            b = dstA * db * (1f - srcA)
        }
        BlendMode.SrcAtop -> {
            outA = dstA
            r = srcA * sr * dstA + dstA * dr * (1f - srcA)
            g = srcA * sg * dstA + dstA * dg * (1f - srcA)
            b = srcA * sb * dstA + dstA * db * (1f - srcA)
        }
        BlendMode.DstAtop -> {
            outA = srcA
            r = dstA * dr * srcA + srcA * sr * (1f - dstA)
            g = dstA * dg * srcA + srcA * sg * (1f - dstA)
            b = dstA * db * srcA + srcA * sb * (1f - dstA)
        }
        BlendMode.Xor -> {
            outA = srcA * (1f - dstA) + dstA * (1f - srcA)
            r = srcA * sr * (1f - dstA) + dstA * dr * (1f - srcA)
            g = srcA * sg * (1f - dstA) + dstA * dg * (1f - srcA)
            b = srcA * sb * (1f - dstA) + dstA * db * (1f - srcA)
        }
        BlendMode.Plus -> {
            outA = (srcA + dstA).coerceAtMost(1f)
            r = (srcA * sr + dstA * dr).coerceAtMost(1f)
            g = (srcA * sg + dstA * dg).coerceAtMost(1f)
            b = (srcA * sb + dstA * db).coerceAtMost(1f)
        }
        BlendMode.Modulate -> {
            outA = srcA * dstA
            r = srcA * sr * dstA * dr
            g = srcA * sg * dstA * dg
            b = srcA * sb * dstA * db
        }
        BlendMode.Multiply,
        BlendMode.Screen,
        BlendMode.Overlay,
        BlendMode.Darken,
        BlendMode.Lighten,
        BlendMode.ColorDodge,
        BlendMode.ColorBurn,
        BlendMode.HardLight,
        BlendMode.SoftLight,
        BlendMode.Difference,
        BlendMode.Exclusion,
        -> {
            outA = srcA + dstA - srcA * dstA
            r = blendColor(blendMode, sr, dr, srcA, dstA)
            g = blendColor(blendMode, sg, dg, srcA, dstA)
            b = blendColor(blendMode, sb, db, srcA, dstA)
        }
        BlendMode.Hue,
        BlendMode.Saturation,
        BlendMode.Color,
        BlendMode.Luminosity,
        -> {
            val blended = blendNonSeparable(blendMode, sr, sg, sb, dr, dg, db)
            outA = srcA + dstA - srcA * dstA
            r = (1f - dstA) * srcA * sr + (1f - srcA) * dstA * dr + srcA * dstA * blended[0]
            g = (1f - dstA) * srcA * sg + (1f - srcA) * dstA * dg + srcA * dstA * blended[1]
            b = (1f - dstA) * srcA * sb + (1f - srcA) * dstA * db + srcA * dstA * blended[2]
        }
    }
    if (alphaCoverage < 1f) {
        val dstPremulR = dstA * dr
        val dstPremulG = dstA * dg
        val dstPremulB = dstA * db
        outA = dstA + (outA - dstA) * alphaCoverage
        r = dstPremulR + (r - dstPremulR) * alphaCoverage
        g = dstPremulG + (g - dstPremulG) * alphaCoverage
        b = dstPremulB + (b - dstPremulB) * alphaCoverage
    }
    if (outA <= 0f) return Color.Transparent
    val alpha = (outA * 255f).roundToInt().coerceIn(0, 255)
    if (alpha == 0) return Color.Transparent
    val red = (r / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    val green = (g / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    val blue = (b / outA).coerceIn(0f, 1f).times(255f).roundToInt()
    return Color.fromArgb((alpha shl 24) or (red shl 16) or (green shl 8) or blue)
}

private fun blendColor(mode: BlendMode, source: Float, backdrop: Float, srcA: Float, dstA: Float): Float {
    val blend = when (mode) {
        BlendMode.Multiply -> source * backdrop
        BlendMode.Screen -> 1f - (1f - source) * (1f - backdrop)
        BlendMode.Overlay -> hardLight(backdrop, source)
        BlendMode.Darken -> minOf(source, backdrop)
        BlendMode.Lighten -> maxOf(source, backdrop)
        BlendMode.ColorDodge -> when {
            backdrop == 0f -> 0f
            source == 1f -> 1f
            else -> (backdrop / (1f - source)).coerceAtMost(1f)
        }
        BlendMode.ColorBurn -> when {
            backdrop == 1f -> 1f
            source == 0f -> 0f
            else -> 1f - ((1f - backdrop) / source).coerceAtMost(1f)
        }
        BlendMode.HardLight -> hardLight(source, backdrop)
        BlendMode.SoftLight -> softLight(source, backdrop)
        BlendMode.Difference -> kotlin.math.abs(source - backdrop)
        BlendMode.Exclusion -> source + backdrop - 2f * source * backdrop
        else -> source
    }
    return (1f - dstA) * srcA * source + (1f - srcA) * dstA * backdrop + srcA * dstA * blend
}

private fun hardLight(source: Float, backdrop: Float): Float =
    if (source <= 0.5f) 2f * source * backdrop
    else 1f - 2f * (1f - source) * (1f - backdrop)

private fun softLight(source: Float, backdrop: Float): Float =
    if (source <= 0.5f) {
        backdrop - (1f - 2f * source) * backdrop * (1f - backdrop)
    } else {
        val d = if (backdrop <= 0.25f) ((16f * backdrop - 12f) * backdrop + 4f) * backdrop
        else kotlin.math.sqrt(backdrop)
        backdrop + (2f * source - 1f) * (d - backdrop)
    }

private fun blendNonSeparable(
    mode: BlendMode,
    sr: Float,
    sg: Float,
    sb: Float,
    dr: Float,
    dg: Float,
    db: Float,
): FloatArray {
    val source = floatArrayOf(sr, sg, sb)
    val backdrop = floatArrayOf(dr, dg, db)
    return when (mode) {
        BlendMode.Hue -> setLum(setSat(source, saturation(backdrop)), luminance(backdrop))
        BlendMode.Saturation -> setLum(setSat(backdrop, saturation(source)), luminance(backdrop))
        BlendMode.Color -> setLum(source, luminance(backdrop))
        BlendMode.Luminosity -> setLum(backdrop, luminance(source))
        else -> source
    }
}

private fun luminance(color: FloatArray): Float = 0.3f * color[0] + 0.59f * color[1] + 0.11f * color[2]

private fun saturation(color: FloatArray): Float = color.max() - color.min()

private fun setSat(color: FloatArray, saturation: Float): FloatArray {
    val min = color.min()
    val max = color.max()
    if (max <= min) return floatArrayOf(0f, 0f, 0f)
    val scale = saturation / (max - min)
    return FloatArray(3) { index -> (color[index] - min) * scale }
}

private fun setLum(color: FloatArray, luminance: Float): FloatArray {
    val delta = luminance - luminance(color)
    val result = FloatArray(3) { index -> color[index] + delta }
    clipColor(result)
    return result
}

private fun clipColor(color: FloatArray) {
    val lum = luminance(color)
    val min = color.min()
    val max = color.max()
    if (min < 0f) {
        val denominator = lum - min
        for (index in color.indices) {
            color[index] = lum + (color[index] - lum) * lum / denominator
        }
    }
    if (max > 1f) {
        val denominator = max - lum
        for (index in color.indices) {
            color[index] = lum + (color[index] - lum) * (1f - lum) / denominator
        }
    }
}

/** Applies a filter to every pixel, preserving the source dimensions. */
fun ImageBitmap.colorFiltered(filter: ColorFilter?): ImageBitmap {
    if (filter == null) return this
    if (premultiplied) return toStraight().colorFiltered(filter)
    val output = IntArray(pixels.size)
    for (index in pixels.indices) output[index] = filter.apply(pixels[index])
    return ImageBitmap(width, height, output, config, colorSpace, premultiplied = false)
}

/** Applies a color filter to every solid or gradient stop. */
fun Brush.colorFiltered(filter: ColorFilter?): Brush {
    if (filter == null) return this
    return when (this) {
        is Brush.Solid -> Brush.Solid(filter.apply(color))
        is Brush.Linear -> copy(colors = colors.map(filter::apply))
        is Brush.Radial -> copy(colors = colors.map(filter::apply))
        is Brush.Sweep -> copy(colors = colors.map(filter::apply))
        is Brush.Shader -> copy(shader = ColorFilteredShader(shader, filter))
    }
}

/** Maps a brush into the same coordinate space as transformed geometry. */
fun Brush.transformed(matrix: cn.enaium.compencil.geometry.Matrix): Brush = when (this) {
    is Brush.Solid -> this
    is Brush.Linear -> copy(
        start = matrix.map(start),
        end = matrix.map(end),
    )
    is Brush.Radial -> {
        val scaleX = kotlin.math.hypot(matrix.a.toDouble(), matrix.b.toDouble()).toFloat()
        val scaleY = kotlin.math.hypot(matrix.c.toDouble(), matrix.d.toDouble()).toFloat()
        copy(center = matrix.map(center), radius = radius * (scaleX + scaleY) * 0.5f)
    }
    is Brush.Sweep -> copy(center = matrix.map(center))
    is Brush.Shader -> {
        val inverse = matrix.inverted()
        if (inverse == null || matrix.isIdentity) this else copy(shader = TransformedShader(shader, inverse))
    }
}
