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
import kotlin.jvm.JvmInline

/**
 * Describes how a blur samples the area outside its layer bounds, mirroring
 * Compose's edge treatment. [Rectangle] clamps to the layer rectangle;
 * [Unbounded] lets pixels outside fade to transparent.
 */
@JvmInline
value class BlurredEdgeTreatment(val shape: Shape?) {
    companion object {
        val Rectangle: BlurredEdgeTreatment get() = BlurredEdgeTreatment(RectangleShape)
        val Unbounded: BlurredEdgeTreatment get() = BlurredEdgeTreatment(null)
    }
}

/**
 * Compose-compatible blur filter. Radii are expressed in [Dp] and converted
 * with the target density when the filter is rasterized; [ImageFilter.Blur]
 * remains the raw pixel-sigma variant.
 */
data class BlurEffect(
    val radiusX: Dp,
    val radiusY: Dp = radiusX,
    val edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
) : ImageFilter {

    init {
        require(radiusX.value >= 0f && radiusX.isSpecified) { "Blur radiusX must be non-negative" }
        require(radiusY.value >= 0f && radiusY.isSpecified) { "Blur radiusY must be non-negative" }
    }

    val isClipped: Boolean get() = edgeTreatment.shape != null

    /** Converts this effect into the raw pixel-sigma [ImageFilter.Blur] variant. */
    fun toBlur(density: Float = 1f): ImageFilter.Blur {
        val safeDensity = if (density.isFinite() && density > 0f) density else 1f
        val tileMode = if (edgeTreatment.shape == null) TileMode.Decal else TileMode.Clamp
        return ImageFilter.Blur(radiusX.value * safeDensity, radiusY.value * safeDensity, tileMode)
    }
}

private val Dp.isSpecified: Boolean get() = !value.isNaN()
