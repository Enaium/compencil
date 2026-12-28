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
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A procedural color source evaluated in device-space coordinates.
 *
 * The interface is functional, so callers can build custom shaders with a
 * lambda (`Shader { x, y -> ... }`). The built-in implementations mirror the
 * gradient and image capabilities used by Compose; ThorVG gradients map to
 * the same linear/radial/sweep parameterization.
 */
fun interface Shader {

    fun colorAt(x: Float, y: Float): Color

    val isOpaque: Boolean get() = false

    /**
     * Whether this shader is immutable and safe to cache by its value for a
     * fixed shape geometry. Arbitrary lambdas and stateful custom shaders must
     * keep the default `false`.
     */
    val isCacheable: Boolean get() = false
}

/** A uniform-color shader. */
data class SolidShader(val color: Color) : Shader {
    override fun colorAt(x: Float, y: Float): Color = color
    override val isOpaque: Boolean get() = color.isOpaque
    override val isCacheable: Boolean get() = true
}

/** A linear gradient evaluated between [from] and [to]. */
data class LinearGradientShader(
    val from: Offset,
    val to: Offset,
    val colors: List<Color>,
    val colorStops: List<Float>? = null,
    val tileMode: TileMode = TileMode.Clamp,
) : Shader {

    override fun colorAt(x: Float, y: Float): Color {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared == 0f) 0f else ((x - from.x) * dx + (y - from.y) * dy) / lengthSquared
        return sampleGradient(colors, colorStops.orEmpty(), t, tileMode)
    }

    override val isOpaque: Boolean get() = colors.isNotEmpty() && colors.all { it.isOpaque }
    override val isCacheable: Boolean get() = true
}

/** A radial gradient evaluated around [center]. */
data class RadialGradientShader(
    val center: Offset,
    val radius: Float,
    val colors: List<Color>,
    val colorStops: List<Float>? = null,
    val tileMode: TileMode = TileMode.Clamp,
) : Shader {

    override fun colorAt(x: Float, y: Float): Color {
        val dx = x - center.x
        val dy = y - center.y
        val t = if (radius <= 0f) 0f else sqrt(dx * dx + dy * dy) / radius
        return sampleGradient(colors, colorStops.orEmpty(), t, tileMode)
    }

    override val isOpaque: Boolean get() = colors.isNotEmpty() && colors.all { it.isOpaque }
    override val isCacheable: Boolean get() = true
}

/** A sweep gradient rotating clockwise around [center]. */
data class SweepGradientShader(
    val center: Offset,
    val colors: List<Color>,
    val colorStops: List<Float>? = null,
    val tileMode: TileMode = TileMode.Clamp,
    val startAngleDegrees: Float = 0f,
) : Shader {

    override fun colorAt(x: Float, y: Float): Color {
        val angle = atan2(y - center.y, x - center.x)
        var t = (angle / (2f * PI.toFloat()) + 0.5f - startAngleDegrees / 360f) % 1f
        if (t < 0f) t += 1f
        return sampleGradient(colors, colorStops.orEmpty(), t, tileMode)
    }

    override val isOpaque: Boolean get() = colors.isNotEmpty() && colors.all { it.isOpaque }
    override val isCacheable: Boolean get() = true
}

/**
 * Samples an [image] in image pixel coordinates. The image occupies
 * `[offset, offset + size * scale]`; outside coordinates follow [tileModeX]
 * and [tileModeY] ([TileMode.Decal] returns transparent).
 */
data class ImageShader(
    val image: ImageBitmap,
    val tileModeX: TileMode = TileMode.Clamp,
    val tileModeY: TileMode = TileMode.Clamp,
    val filterQuality: FilterQuality = FilterQuality.Bilinear,
    val offset: Offset = Offset.Zero,
    val scale: Float = 1f,
) : Shader {

    override val isOpaque: Boolean =
        tileModeX != TileMode.Decal && tileModeY != TileMode.Decal && image.pixels.all { (it ushr 24) == 0xFF }

    override val isCacheable: Boolean get() = image.isSealed

    override fun colorAt(x: Float, y: Float): Color {
        if (scale <= 0f) return Color.Transparent
        val px = (x - offset.x) / scale
        val py = (y - offset.y) / scale
        val width = image.width
        val height = image.height
        if (filterQuality == FilterQuality.Nearest || filterQuality == FilterQuality.None) {
            val ix = tileIndex(floor(px).toInt(), tileModeX, width)
            val iy = tileIndex(floor(py).toInt(), tileModeY, height)
            if (ix < 0 || iy < 0) return Color.Transparent
            return Color.fromArgb(image.pixels[iy * width + ix])
        }
        val sampleX = px - 0.5f
        val sampleY = py - 0.5f
        val x0 = floor(sampleX).toInt()
        val y0 = floor(sampleY).toInt()
        val fx = sampleX - x0
        val fy = sampleY - y0
        val p00 = tiledPixel(x0, y0, tileModeX, tileModeY)
        val p10 = tiledPixel(x0 + 1, y0, tileModeX, tileModeY)
        val p01 = tiledPixel(x0, y0 + 1, tileModeX, tileModeY)
        val p11 = tiledPixel(x0 + 1, y0 + 1, tileModeX, tileModeY)
        val a00 = channel(p00, 24) / 255f
        val a10 = channel(p10, 24) / 255f
        val a01 = channel(p01, 24) / 255f
        val a11 = channel(p11, 24) / 255f
        val alpha = bilinearFloat(a00, a10, a01, a11, fx, fy)
        if (alpha <= 0f) return Color.Transparent
        val red = bilinearFloat(
            channel(p00, 16) * a00, channel(p10, 16) * a10,
            channel(p01, 16) * a01, channel(p11, 16) * a11, fx, fy,
        ) / alpha
        val green = bilinearFloat(
            channel(p00, 8) * a00, channel(p10, 8) * a10,
            channel(p01, 8) * a01, channel(p11, 8) * a11, fx, fy,
        ) / alpha
        val blue = bilinearFloat(
            channel(p00, 0) * a00, channel(p10, 0) * a10,
            channel(p01, 0) * a01, channel(p11, 0) * a11, fx, fy,
        ) / alpha
        return Color.fromArgb(
            (alpha * 255f).roundToInt().coerceIn(0, 255),
            red.roundToInt().coerceIn(0, 255),
            green.roundToInt().coerceIn(0, 255),
            blue.roundToInt().coerceIn(0, 255),
        )
    }

    private fun tiledPixel(x: Int, y: Int, tileModeX: TileMode, tileModeY: TileMode): Int {
        val ix = tileIndex(x, tileModeX, image.width)
        val iy = tileIndex(y, tileModeY, image.height)
        if (ix < 0 || iy < 0) return 0
        return image.pixels[iy * image.width + ix]
    }

    private fun channel(argb: Int, shift: Int): Int = (argb ushr shift) and 0xFF

    private fun bilinearFloat(c00: Float, c10: Float, c01: Float, c11: Float, fx: Float, fy: Float): Float {
        val top = c00 * (1f - fx) + c10 * fx
        val bottom = c01 * (1f - fx) + c11 * fx
        return top * (1f - fy) + bottom * fy
    }
}

/** A shader backed by an arbitrary sampling function. */
class CustomShader(
    override val isOpaque: Boolean = false,
    private val sampler: (Float, Float) -> Color,
) : Shader {
    override fun colorAt(x: Float, y: Float): Color = sampler(x, y)

    override fun equals(other: Any?): Boolean = other is CustomShader && isOpaque == other.isOpaque && sampler === other.sampler

    override fun hashCode(): Int = 31 * isOpaque.hashCode() + sampler.hashCode()

    override fun toString(): String = "CustomShader(isOpaque=$isOpaque)"
}

private fun tileIndex(index: Int, mode: TileMode, size: Int): Int {
    if (size <= 0) return -1
    return when (mode) {
        TileMode.Clamp -> index.coerceIn(0, size - 1)
        TileMode.Repeat -> ((index % size) + size) % size
        TileMode.Mirror -> {
            val period = size * 2
            val wrapped = ((index % period) + period) % period
            if (wrapped < size) wrapped else period - wrapped - 1
        }
        TileMode.Decal -> if (index in 0 until size) index else -1
    }
}

/** Wraps a shader with an inverse transform so it samples in local space. */
internal class TransformedShader(
    val shader: Shader,
    val inverse: Matrix,
) : Shader {

    override fun colorAt(x: Float, y: Float): Color {
        val mapped = inverse.map(Offset(x, y))
        return shader.colorAt(mapped.x, mapped.y)
    }

    override val isOpaque: Boolean get() = shader.isOpaque

    override fun equals(other: Any?): Boolean = other is TransformedShader && shader == other.shader && inverse == other.inverse

    override fun hashCode(): Int = 31 * shader.hashCode() + inverse.hashCode()
}

/** Applies a [ColorFilter] to every color produced by [shader]. */
internal class ColorFilteredShader(
    val shader: Shader,
    val filter: ColorFilter,
) : Shader {

    override fun colorAt(x: Float, y: Float): Color = filter.apply(shader.colorAt(x, y))

    override fun equals(other: Any?): Boolean =
        other is ColorFilteredShader && shader == other.shader && filter == other.filter

    override fun hashCode(): Int = 31 * shader.hashCode() + filter.hashCode()
}

/** Alias matching Compose's brush wrapper around a [Shader]. */
typealias ShaderBrush = Brush.Shader

/** Creates a shader brush backed by a [Shader]. */
fun Shader.toBrush(alpha: Float = 1f): Brush = Brush.Shader(this, alpha)
