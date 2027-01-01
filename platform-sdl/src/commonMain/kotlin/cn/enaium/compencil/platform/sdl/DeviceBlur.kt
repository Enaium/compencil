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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.TileMode
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal const val MAX_GPU_BLUR_SIGMA = 8f
internal const val BLUR_AXIS_VERTICAL = 64f

private const val KIND_UNIFORM = 0
private const val KIND_LINEAR = 1
private const val KIND_VERTICAL = 2
private const val KIND_HORIZONTAL = 3
private const val KIND_RADIAL = 4
private const val TILE_STRIDE = 16

private fun tileWrapCode(tileMode: TileMode): Int = when (tileMode) {
    TileMode.Repeat -> 1
    TileMode.Mirror -> 2
    TileMode.Clamp, TileMode.Decal -> 0
}

private fun code(kind: Int, tileMode: TileMode): Float =
    (kind + tileWrapCode(tileMode) * TILE_STRIDE).toFloat()

private fun radiusValue(spec: BlurRadiusSpec): Float = when (spec) {
    is BlurRadiusSpec.Uniform -> spec.radius.value
    is BlurRadiusSpec.LinearGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
    is BlurRadiusSpec.VerticalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
    is BlurRadiusSpec.HorizontalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
    is BlurRadiusSpec.RadialGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
}

internal fun progressiveMaxSigma(filter: ImageFilter.ProgressiveBlur): Float =
    radiusValue(filter.radiusSpec) * filter.density

internal fun gpuProgressiveBlurSupported(filter: ImageFilter.ProgressiveBlur): Boolean {
    if (!filter.density.isFinite() || filter.density <= 0f) return false
    if (filter.grainIntensity > 0f) return false
    val maxSigma = progressiveMaxSigma(filter)
    if (!maxSigma.isFinite() || maxSigma < 0f || maxSigma > MAX_GPU_BLUR_SIGMA) return false
    if (maxSigma == 0f) return true
    val spec = filter.radiusSpec
    if (spec is BlurRadiusSpec.Uniform) return true
    val stops = when (spec) {
        is BlurRadiusSpec.LinearGradient -> spec.stops
        is BlurRadiusSpec.VerticalGradient -> spec.stops
        is BlurRadiusSpec.HorizontalGradient -> spec.stops
        is BlurRadiusSpec.RadialGradient -> spec.stops
        is BlurRadiusSpec.Uniform -> emptyList()
    }
    if (stops.size != 2) return false
    val sorted = stops.sortedBy { it.fraction }
    if (sorted[1].fraction - sorted[0].fraction <= 0.0001f) return false
    if (spec is BlurRadiusSpec.RadialGradient) {
        val centerX = spec.center.x.value
        val centerY = spec.center.y.value
        if (!centerX.isFinite() && !centerX.isNaN()) return false
        if (!centerY.isFinite() && !centerY.isNaN()) return false
        val falloff = spec.fallOffRadius.value
        if (!falloff.isNaN() && (!falloff.isFinite() || falloff <= 0f)) return false
    }
    return true
}

internal fun blurPassesFor(filter: ImageFilter.Blur): Int {
    val sigma = max(filter.sigmaX, filter.sigmaY)
    return ceil(2f * sigma * sigma).toInt().coerceIn(1, 32)
}

internal fun progressiveBlurPassesFor(filter: ImageFilter.ProgressiveBlur): Int {
    if (filter.radiusSpec !is BlurRadiusSpec.Uniform) return 2
    val sigma = progressiveMaxSigma(filter)
    return ceil(2f * sigma * sigma).toInt().coerceIn(1, 32)
}

internal fun progressiveBlurIsSeparable(filter: ImageFilter.ProgressiveBlur): Boolean =
    filter.radiusSpec !is BlurRadiusSpec.Uniform && progressiveMaxSigma(filter) > 0f

private fun encodeBlurParams(
    kindCode: Float,
    values: FloatArray,
): FloatArray {
    require(values.size == 7) { "Blur encoding requires seven scalar parameters" }
    return floatArrayOf(
        kindCode, values[0], values[1], values[2],
        values[3], values[4], values[5], values[6],
    )
}

internal fun encodeBlurParams(
    filter: ImageFilter.Blur,
    passes: Int,
): FloatArray {
    val scale = sqrt(2f / passes.coerceAtLeast(1))
    return encodeBlurParams(
        code(KIND_UNIFORM, filter.tileMode),
        floatArrayOf(filter.sigmaX * scale, filter.sigmaY * scale, 0f, 0f, 0f, 0f, 0f),
    )
}

internal fun encodeBlurParams(
    filter: ImageFilter.ProgressiveBlur,
    passes: Int,
    width: Int,
    height: Int,
): FloatArray? {
    val density = filter.density
    val maxSigma = progressiveMaxSigma(filter)
    if (maxSigma == 0f) return null
    val scale = sqrt(2f / passes.coerceAtLeast(1))
    val spec = filter.radiusSpec
    if (spec is BlurRadiusSpec.Uniform) {
        val step = spec.radius.value * density * scale
        return encodeBlurParams(
            code(KIND_UNIFORM, filter.tileMode),
            floatArrayOf(step, step, 0f, 0f, 0f, 0f, 0f),
        )
    }
    val stops = when (spec) {
        is BlurRadiusSpec.LinearGradient -> spec.stops
        is BlurRadiusSpec.VerticalGradient -> spec.stops
        is BlurRadiusSpec.HorizontalGradient -> spec.stops
        is BlurRadiusSpec.RadialGradient -> spec.stops
        is BlurRadiusSpec.Uniform -> emptyList()
    }.sortedBy { it.fraction }
    if (stops.size != 2) return null
    val first = stops[0]
    val second = stops[1]
    val fraction0 = first.fraction
    val fraction1 = second.fraction
    if (fraction1 - fraction0 <= 0.0001f) return null
    val step0 = first.radius.value * scale
    val step1 = second.radius.value * scale
    return when (spec) {
        is BlurRadiusSpec.LinearGradient -> {
            val dx = spec.end.x.value - spec.start.x.value
            val dy = spec.end.y.value - spec.start.y.value
            val startX = spec.start.x.value + dx * fraction0
            val startY = spec.start.y.value + dy * fraction0
            val endX = spec.start.x.value + dx * fraction1
            val endY = spec.start.y.value + dy * fraction1
            encodeBlurParams(
                code(KIND_LINEAR, filter.tileMode),
                floatArrayOf(startX, startY, endX, endY, step0, step1, density),
            )
        }
        is BlurRadiusSpec.VerticalGradient -> encodeBlurParams(
            code(KIND_VERTICAL, filter.tileMode),
            floatArrayOf(step0, step1, density, fraction0, fraction1, 0f, 0f),
        )
        is BlurRadiusSpec.HorizontalGradient -> encodeBlurParams(
            code(KIND_HORIZONTAL, filter.tileMode),
            floatArrayOf(step0, step1, density, fraction0, fraction1, 0f, 0f),
        )
        is BlurRadiusSpec.RadialGradient -> {
            val centerXdp = if (spec.center.x.value.isNaN()) width / 2f / density else spec.center.x.value
            val centerYdp = if (spec.center.y.value.isNaN()) height / 2f / density else spec.center.y.value
            val falloffDp = if (spec.fallOffRadius.value.isNaN()) {
                min(width, height) / 2f / density
            } else {
                spec.fallOffRadius.value
            }
            if (falloffDp <= 0f) return null
            encodeBlurParams(
                code(KIND_RADIAL, filter.tileMode),
                floatArrayOf(
                    centerXdp * density,
                    centerYdp * density,
                    falloffDp * density,
                    step0 * density,
                    step1 * density,
                    fraction0,
                    fraction1,
                ),
            )
        }
        is BlurRadiusSpec.Uniform -> null
    }
}

internal fun encodeBackdropBlurParams(
    sigmaX: Float,
    sigmaY: Float,
    passes: Int,
    tileMode: TileMode,
): FloatArray {
    val scale = sqrt(2f / passes.coerceAtLeast(1))
    return encodeBlurParams(
        code(KIND_UNIFORM, tileMode),
        floatArrayOf(sigmaX * scale, sigmaY * scale, 0f, 0f, 0f, 0f, 0f),
    )
}
