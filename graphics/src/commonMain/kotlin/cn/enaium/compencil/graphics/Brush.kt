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
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class TileMode {
    Clamp,
    Repeat,
    Mirror,
    Decal,
}

/** Describes how a shape is filled. */
sealed interface Brush {

    val isOpaque: Boolean

    data class Solid(val color: Color) : Brush {
        override val isOpaque: Boolean get() = color.alpha == 255
    }

    data class Linear(
        val start: Offset,
        val end: Offset,
        val colors: List<Color>,
        val stops: List<Float> = emptyList(),
        val tileMode: TileMode = TileMode.Clamp,
    ) : Brush {
        override val isOpaque: Boolean get() = colors.all { it.alpha == 255 }
    }

    data class Radial(
        val center: Offset,
        val radius: Float,
        val colors: List<Color>,
        val stops: List<Float> = emptyList(),
        val tileMode: TileMode = TileMode.Clamp,
    ) : Brush {
        override val isOpaque: Boolean get() = colors.all { it.alpha == 255 }
    }

    data class Sweep(
        val center: Offset,
        val colors: List<Color>,
        val stops: List<Float> = emptyList(),
        val startAngleDegrees: Float = 0f,
        val tileMode: TileMode = TileMode.Clamp,
    ) : Brush {
        override val isOpaque: Boolean get() = colors.all { it.alpha == 255 }
    }

    /** A brush backed by a procedural [cn.enaium.compencil.graphics.Shader]. */
    data class Shader(
        val shader: cn.enaium.compencil.graphics.Shader,
        val alpha: Float = 1f,
    ) : Brush {
        override val isOpaque: Boolean get() = shader.isOpaque && alpha >= 1f
    }

    companion object {

        fun solid(color: Color): Brush = Solid(color)

        fun horizontalGradient(colors: List<Color>, width: Float = 1f): Brush =
            Linear(Offset.Zero, Offset(width, 0f), colors)

        fun verticalGradient(colors: List<Color>, height: Float = 1f): Brush =
            Linear(Offset.Zero, Offset(0f, height), colors)

        fun shader(shader: cn.enaium.compencil.graphics.Shader, alpha: Float = 1f): Brush =
            Shader(shader, alpha)
    }
}

fun linearGradient(
    start: Offset,
    end: Offset,
    colors: List<Color>,
    stops: List<Float> = emptyList(),
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.Linear(start, end, colors, stops, tileMode)

fun radialGradient(
    center: Offset,
    radius: Float,
    colors: List<Color>,
    stops: List<Float> = emptyList(),
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.Radial(center, radius, colors, stops, tileMode)

/**
 * Resolves a built-in shader brush into an equivalent solid or gradient brush
 * so GPU renderers can shade it with their native brush pipelines instead of
 * rasterizing the shape on the CPU. Custom lambda shaders are returned
 * unchanged.
 */
fun Brush.Shader.toGradientBrush(): Brush {
    val effectiveAlpha = if (alpha.isNaN()) 0f else alpha.coerceIn(0f, 1f)
    fun colors(source: List<Color>): List<Color> {
        if (effectiveAlpha >= 1f) return source
        return source.map { color ->
            val channel = (color.alpha * effectiveAlpha + 0.5f).toInt().coerceIn(0, 255)
            color.withAlpha(channel)
        }
    }
    fun solid(color: Color): Brush.Solid {
        val channel = (color.alpha * effectiveAlpha + 0.5f).toInt().coerceIn(0, 255)
        return Brush.Solid(color.withAlpha(channel))
    }
    fun convert(shader: cn.enaium.compencil.graphics.Shader): Brush? = when (shader) {
        is SolidShader -> solid(shader.color)
        is LinearGradientShader -> Brush.Linear(
            shader.from, shader.to, colors(shader.colors), shader.colorStops.orEmpty(), shader.tileMode,
        )
        is RadialGradientShader -> Brush.Radial(
            shader.center, shader.radius, colors(shader.colors), shader.colorStops.orEmpty(), shader.tileMode,
        )
        is SweepGradientShader -> Brush.Sweep(
            shader.center, colors(shader.colors), shader.colorStops.orEmpty(), shader.startAngleDegrees, shader.tileMode,
        )
        is ColorFilteredShader -> convert(shader.shader)?.colorFiltered(shader.filter)
        else -> null
    }
    return convert(shader) ?: this
}

/** Evaluates [brush] at the given device-space point. */
fun sampleBrush(brush: Brush, x: Float, y: Float): Color = when (brush) {
    is Brush.Solid -> brush.color
    is Brush.Linear -> {
        val dx = brush.end.x - brush.start.x
        val dy = brush.end.y - brush.start.y
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared == 0f) 0f else ((x - brush.start.x) * dx + (y - brush.start.y) * dy) / lengthSquared
        sampleGradient(brush.colors, brush.stops, t, brush.tileMode)
    }
    is Brush.Radial -> {
        val dx = x - brush.center.x
        val dy = y - brush.center.y
        val t = if (brush.radius <= 0f) 0f else sqrt(dx * dx + dy * dy) / brush.radius
        sampleGradient(brush.colors, brush.stops, t, brush.tileMode)
    }
    is Brush.Sweep -> {
        val angle = atan2(y - brush.center.y, x - brush.center.x)
        var t = (angle / (2f * PI.toFloat()) + 0.5f - brush.startAngleDegrees / 360f) % 1f
        if (t < 0f) t += 1f
        sampleGradient(brush.colors, brush.stops, t, brush.tileMode)
    }
    is Brush.Shader -> {
        val effectiveAlpha = if (brush.alpha.isNaN()) 0f else brush.alpha.coerceIn(0f, 1f)
        val sampled = brush.shader.colorAt(x, y)
        if (effectiveAlpha >= 1f) {
            sampled
        } else if (effectiveAlpha <= 0f) {
            sampled.withAlpha(0)
        } else {
            sampled.withAlpha((sampled.alpha * effectiveAlpha).roundToInt().coerceIn(0, 255))
        }
    }
}

internal fun sampleGradient(colors: List<Color>, stops: List<Float>, t: Float, tileMode: TileMode): Color {
    if (tileMode == TileMode.Decal && t !in 0f..1f) return Color.Transparent
    return sampleStops(colors, stops, applyTile(t, tileMode))
}

internal fun applyTile(t: Float, tileMode: TileMode): Float = when (tileMode) {
    TileMode.Clamp -> t.coerceIn(0f, 1f)
    TileMode.Repeat -> t - floor(t)
    TileMode.Mirror -> {
        val wrapped = t - floor(t)
        if (floor(t).toInt() and 1 == 0) wrapped else 1f - wrapped
    }
    TileMode.Decal -> t
}

internal fun sampleStops(colors: List<Color>, stops: List<Float>, t: Float): Color {
    if (colors.isEmpty()) return Color.Transparent
    if (colors.size == 1) return colors[0]
    if (t <= 0f) return colors.first()
    if (t >= 1f) return colors.last()
    val normalized: List<Float> = if (stops.size == colors.size) stops else {
        List(colors.size) { index -> index.toFloat() / (colors.size - 1) }
    }
    var index = 0
    while (index < normalized.size - 2 && t > normalized[index + 1]) index++
    val start = normalized[index]
    val end = normalized[index + 1]
    val fraction = if (end <= start) 0f else (t - start) / (end - start)
    return lerp(colors[index], colors[index + 1], fraction)
}
