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

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.DpOffset
import cn.enaium.compencil.geometry.dp
import kotlin.math.sqrt

/** A single stop in a progressive blur radius gradient. */
data class BlurStop(val fraction: Float, val radius: Dp)

/** Configures a blur radius that varies across a layer. */
sealed interface BlurRadiusSpec {

    data class Uniform(val radius: Dp) : BlurRadiusSpec {
        init { require(radius.value >= 0f && radius.isSpecified) { "Blur radius must be non-negative" } }
    }

    data class LinearGradient(
        val start: DpOffset,
        val end: DpOffset,
        val stops: List<BlurStop>,
    ) : BlurRadiusSpec {
        init { requireStops(stops) }
    }

    data class VerticalGradient(val stops: List<BlurStop>) : BlurRadiusSpec {
        init { requireStops(stops) }
    }

    data class HorizontalGradient(val stops: List<BlurStop>) : BlurRadiusSpec {
        init { requireStops(stops) }
    }

    data class RadialGradient(
        val center: DpOffset = DpOffset.Unspecified,
        val fallOffRadius: Dp = Dp.Unspecified,
        val stops: List<BlurStop>,
    ) : BlurRadiusSpec {
        init {
            requireStops(stops)
            require(fallOffRadius == Dp.Unspecified || (fallOffRadius.value > 0f && fallOffRadius.isSpecified)) {
                "fallOffRadius must be positive"
            }
        }
    }

    companion object {
        fun uniform(radius: Dp): BlurRadiusSpec = Uniform(radius)

        fun linearGradient(start: DpOffset, end: DpOffset, stops: List<BlurStop>): BlurRadiusSpec =
            LinearGradient(start, end, stops)

        fun linearGradient(start: DpOffset, end: DpOffset, startRadius: Dp, endRadius: Dp): BlurRadiusSpec =
            LinearGradient(start, end, listOf(BlurStop(0f, startRadius), BlurStop(1f, endRadius)))

        fun verticalGradient(stops: List<BlurStop>): BlurRadiusSpec = VerticalGradient(stops)

        fun verticalGradient(startRadius: Dp, endRadius: Dp): BlurRadiusSpec =
            VerticalGradient(listOf(BlurStop(0f, startRadius), BlurStop(1f, endRadius)))

        fun horizontalGradient(stops: List<BlurStop>): BlurRadiusSpec = HorizontalGradient(stops)

        fun horizontalGradient(startRadius: Dp, endRadius: Dp): BlurRadiusSpec =
            HorizontalGradient(listOf(BlurStop(0f, startRadius), BlurStop(1f, endRadius)))

        fun radialGradient(
            stops: List<BlurStop>,
            center: DpOffset = DpOffset.Unspecified,
            fallOffRadius: Dp = Dp.Unspecified,
        ): BlurRadiusSpec = RadialGradient(center, fallOffRadius, stops)

        fun radialGradient(
            startRadius: Dp,
            endRadius: Dp,
            center: DpOffset = DpOffset.Unspecified,
            fallOffRadius: Dp = Dp.Unspecified,
        ): BlurRadiusSpec = RadialGradient(center, fallOffRadius, listOf(BlurStop(0f, startRadius), BlurStop(1f, endRadius)))
    }
}

private fun requireStops(stops: List<BlurStop>) {
    require(stops.size in 2..16) { "A progressive blur requires between 2 and 16 stops" }
    require(stops.all { it.fraction in 0f..1f }) { "Blur stop fractions must be in 0..1" }
    require(stops.all { it.radius.value >= 0f && it.radius.isSpecified }) { "Blur stop radii must be non-negative" }
}

private val Dp.isSpecified: Boolean get() = !value.isNaN()

internal fun BlurRadiusSpec.maxRadius(): Dp = when (this) {
    is BlurRadiusSpec.Uniform -> radius
    is BlurRadiusSpec.LinearGradient -> stops.maxOfOrNull { it.radius } ?: Dp.Zero
    is BlurRadiusSpec.VerticalGradient -> stops.maxOfOrNull { it.radius } ?: Dp.Zero
    is BlurRadiusSpec.HorizontalGradient -> stops.maxOfOrNull { it.radius } ?: Dp.Zero
    is BlurRadiusSpec.RadialGradient -> stops.maxOfOrNull { it.radius } ?: Dp.Zero
}

internal fun BlurRadiusSpec.radiusAt(x: Float, y: Float, width: Int, height: Int, density: Float): Float {
    val normalized = when (this) {
        is BlurRadiusSpec.Uniform -> 0f
        is BlurRadiusSpec.LinearGradient -> {
            val dx = end.x.value - start.x.value
            val dy = end.y.value - start.y.value
            val lengthSquared = dx * dx + dy * dy
            if (lengthSquared <= 0.0001f) 0f
            else (((x / density) - start.x.value) * dx + ((y / density) - start.y.value) * dy) / lengthSquared
        }
        is BlurRadiusSpec.VerticalGradient -> (y / density) / (height / density)
        is BlurRadiusSpec.HorizontalGradient -> (x / density) / (width / density)
        is BlurRadiusSpec.RadialGradient -> {
            val centerX = if (center.x.value.isNaN()) width / 2f / density else center.x.value
            val centerY = if (center.y.value.isNaN()) height / 2f / density else center.y.value
            val falloff = if (fallOffRadius.value.isNaN()) minOf(width, height) / 2f / density else fallOffRadius.value
            if (falloff <= 0f) 0f else sqrt(((x / density) - centerX).let { it * it } + ((y / density) - centerY).let { it * it }) / falloff
        }
    }.coerceIn(0f, 1f)
    val radius = when (this) {
        is BlurRadiusSpec.Uniform -> radius
        is BlurRadiusSpec.LinearGradient -> interpolateStops(stops, normalized)
        is BlurRadiusSpec.VerticalGradient -> interpolateStops(stops, normalized)
        is BlurRadiusSpec.HorizontalGradient -> interpolateStops(stops, normalized)
        is BlurRadiusSpec.RadialGradient -> interpolateStops(stops, normalized)
    }
    return radius.value * density
}

private fun interpolateStops(stops: List<BlurStop>, fraction: Float): Dp {
    if (stops.isEmpty()) return Dp.Zero
    val sorted = stops.sortedBy { it.fraction }
    if (fraction <= sorted.first().fraction) return sorted.first().radius
    if (fraction >= sorted.last().fraction) return sorted.last().radius
    for (index in 1 until sorted.size) {
        val right = sorted[index]
        if (fraction <= right.fraction) {
            val left = sorted[index - 1]
            val span = (right.fraction - left.fraction).coerceAtLeast(0.0001f)
            val t = (fraction - left.fraction) / span
            return (left.radius.value + (right.radius.value - left.radius.value) * t).dp
        }
    }
    return sorted.last().radius
}
