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

package cn.enaium.compencil.renderer

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.math.ceil
import kotlin.math.floor

/** A rasterized shader shape covering [destination] in the caller's local coordinates. */
class RasterizedShaderShape(val image: ImageBitmap, val destination: Rect)

/**
 * Rasterizes one shape that uses a procedural [cn.enaium.compencil.graphics.Shader]
 * into a tightly bounded RGBA image. GPU backends can composite that image with
 * the shape transform instead of falling back to a full-frame CPU render.
 */
fun rasterizeShaderShape(
    drawBounds: Rect,
    draw: DisplayListBuilder.() -> Unit,
): RasterizedShaderShape {
    val left = floor(drawBounds.left).toInt() - 1
    val top = floor(drawBounds.top).toInt() - 1
    val right = ceil(drawBounds.right).toInt() + 1
    val bottom = ceil(drawBounds.bottom).toInt() + 1
    val width = (right - left).coerceAtLeast(1)
    val height = (bottom - top).coerceAtLeast(1)
    val builder = DisplayListBuilder()
    builder.pushTransform(Matrix.translation(-left.toFloat(), -top.toFloat()))
    builder.draw()
    builder.popTransform()
    val raster = SoftwareRenderer(width, height, Color.Transparent)
    try {
        raster.render(builder.build())
        return RasterizedShaderShape(
            ImageBitmap(width, height, raster.pixels.copyOf()),
            Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat()),
        )
    } finally {
        raster.close()
    }
}
