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
    SrcIn,
    SrcOver,
    Multiply,
    Screen,
    Plus,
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
    val srcAlpha = ((argb ushr 24) and 0xFF) / 255f
    if (srcAlpha <= 0f) return 0
    return when (blendMode) {
        BlendMode.SrcIn -> {
            val alpha = (tint.alpha * srcAlpha).roundToInt().coerceIn(0, 255)
            (alpha shl 24) or (tint.red shl 16) or (tint.green shl 8) or tint.blue
        }
        BlendMode.SrcOver -> {
            val source = tint.withAlpha(tint.alphaFloat * srcAlpha)
            source.compositeOver(Color.fromArgb(argb)).toArgb()
        }
        BlendMode.Multiply -> {
            val r = tint.red * ((argb ushr 16) and 0xFF) / 255
            val g = tint.green * ((argb ushr 8) and 0xFF) / 255
            val b = tint.blue * (argb and 0xFF) / 255
            ((tint.alpha * srcAlpha * 255f).roundToInt() shl 24) or (r shl 16) or (g shl 8) or b
        }
        BlendMode.Screen -> {
            fun screen(source: Int, tintChannel: Int): Int =
                255 - (255 - source) * (255 - tintChannel) / 255
            val r = screen((argb ushr 16) and 0xFF, tint.red)
            val g = screen((argb ushr 8) and 0xFF, tint.green)
            val b = screen(argb and 0xFF, tint.blue)
            ((tint.alpha * srcAlpha * 255f).roundToInt() shl 24) or (r shl 16) or (g shl 8) or b
        }
        BlendMode.Plus -> {
            fun plus(source: Int, tintChannel: Int): Int = (source + tintChannel).coerceAtMost(255)
            val a = ((srcAlpha + tint.alphaFloat) * 255f).roundToInt().coerceAtMost(255)
            (a shl 24) or
                (plus((argb ushr 16) and 0xFF, tint.red) shl 16) or
                (plus((argb ushr 8) and 0xFF, tint.green) shl 8) or
                plus(argb and 0xFF, tint.blue)
        }
    }
}

/** Applies a filter to every pixel, preserving the source dimensions. */
fun ImageBitmap.colorFiltered(filter: ColorFilter?): ImageBitmap {
    if (filter == null) return this
    val output = IntArray(pixels.size)
    for (index in pixels.indices) output[index] = filter.apply(pixels[index])
    return ImageBitmap(width, height, output)
}

/** Applies a color filter to every solid or gradient stop. */
fun Brush.colorFiltered(filter: ColorFilter?): Brush {
    if (filter == null) return this
    return when (this) {
        is Brush.Solid -> Brush.Solid(filter.apply(color))
        is Brush.Linear -> copy(colors = colors.map(filter::apply))
        is Brush.Radial -> copy(colors = colors.map(filter::apply))
        is Brush.Sweep -> copy(colors = colors.map(filter::apply))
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
}
