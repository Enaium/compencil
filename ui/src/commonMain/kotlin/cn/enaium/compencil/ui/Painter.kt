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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.colorFiltered
import cn.enaium.compencil.graphics.filtered

/**
 * A drawable produced by a bitmap, vector, color or brush.
 *
 * Painters receive the final destination rectangle from [Image], so intrinsic
 * sizing, [ContentScale] and [Alignment] stay in the shared image layer.
 */
abstract class Painter {

    /** Natural size in device pixels for the current density. */
    open fun intrinsicSize(density: Density): Size = Size.Zero

    abstract fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    )

    /** True when this painter can apply [alpha] without re-rasterizing. */
    open fun applyAlpha(alpha: Float): Boolean = false

    /** True when this painter can apply a color filter in its own draw path. */
    open fun applyColorFilter(colorFilter: ColorFilter?): Boolean = false
}

/**
 * A bitmap painter with an optional [ImageFilter].
 *
 * The filtered bitmap is cached until either the source, the filter, or the
 * caller's color filter changes. A bitmap painter never mutates its source.
 */
class BitmapPainter(
    val image: ImageBitmap,
    val filter: ImageFilter? = null,
) : Painter() {

    constructor(image: ImageBitmap) : this(image, null)

    private var cachedFilter: ImageFilter? = null
    private var cachedColorFilter: ColorFilter? = null
    private var cachedDensity: Float = 0f
    private var cachedImage: ImageBitmap? = null
    private var cachedSourcePixels: IntArray? = null
    private var hasCache = false

    override fun intrinsicSize(density: Density): Size =
        Size(image.width.toFloat(), image.height.toFloat())

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        val drawable = if (filter == null && colorFilter == null) {
            image
        } else {
            val density = scope.density.density
            val sourceMatches = cachedSourcePixels?.let { it.contentEquals(image.pixels) } ?: image.isSealed
            if (!hasCache || !sourceMatches || cachedFilter != filter ||
                cachedColorFilter != colorFilter || cachedDensity != density
            ) {
                cachedImage = image.filtered(filter, density).colorFiltered(colorFilter)
                cachedFilter = filter
                cachedColorFilter = colorFilter
                cachedDensity = density
                cachedSourcePixels = if (image.isSealed) null else image.pixels.copyOf()
                hasCache = true
            }
            cachedImage ?: image
        }
        scope.drawImage(drawable, bounds, alpha = alpha, filterQuality = filterQuality)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true
}

class ColorPainter(val color: Color) : Painter() {

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        val filtered = colorFilter?.apply(color) ?: color
        scope.drawRect(bounds, Brush.Solid(filtered), alpha)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true
}

class BrushPainter(val brush: Brush) : Painter() {

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        scope.drawRect(bounds, brush.colorFiltered(colorFilter), alpha)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true
}
