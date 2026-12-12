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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.VectorGroup
import cn.enaium.compencil.graphics.VectorNode
import cn.enaium.compencil.graphics.VectorPath
import cn.enaium.compencil.graphics.colorFiltered
import cn.enaium.compencil.graphics.strokeOutline
import cn.enaium.compencil.graphics.transformed
import cn.enaium.compencil.graphics.trimPath
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import kotlin.math.ceil

/** A painter that renders an [ImageVector] through the shared draw pipeline. */
class VectorPainter(val image: ImageVector) : Painter() {

    private var cachedWidth = -1
    private var cachedHeight = -1
    private var cachedFilter: ColorFilter? = null
    private var cachedRaster: ImageBitmap? = null

    override fun intrinsicSize(density: Density): Size = with(density) {
        Size(image.defaultWidth.toPx(), image.defaultHeight.toPx())
    }

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        if (image.root.hasClipPath()) {
            val width = ceil(bounds.width).toInt().coerceAtLeast(1)
            val height = ceil(bounds.height).toInt().coerceAtLeast(1)
            if (width != cachedWidth || height != cachedHeight || cachedFilter != colorFilter) {
                cachedRaster = VectorRasterizer.rasterize(image, width, height, colorFilter)
                cachedWidth = width
                cachedHeight = height
                cachedFilter = colorFilter
            }
            val raster = cachedRaster ?: return
            scope.drawImage(raster, bounds, alpha = alpha, filterQuality = FilterQuality.Low)
            return
        }
        val base = Matrix.translation(bounds.left, bounds.top) *
            Matrix.scale(
                bounds.width / image.viewportWidth,
                bounds.height / image.viewportHeight,
            )
        drawGroup(image.root, base, alpha, scope, colorFilter)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true

    private fun drawGroup(
        group: VectorGroup,
        parentMatrix: Matrix,
        parentAlpha: Float,
        scope: DrawScope,
        colorFilter: ColorFilter?,
    ) {
        if (parentAlpha <= 0f) return
        val groupMatrix = Matrix.translation(group.translationX, group.translationY) *
            Matrix.translation(group.pivotX, group.pivotY) *
            Matrix.rotation(group.rotation) *
            Matrix.scale(group.scaleX, group.scaleY) *
            Matrix.translation(-group.pivotX, -group.pivotY)
        val matrix = parentMatrix * groupMatrix
        val alpha = parentAlpha * group.alpha
        for (child in group.children) {
            when (child) {
                is VectorGroup -> drawGroup(child, matrix, alpha, scope, colorFilter)
                is VectorPath -> drawPath(child, matrix, alpha, scope, colorFilter)
            }
        }
    }

    private fun drawPath(
        vectorPath: VectorPath,
        matrix: Matrix,
        alpha: Float,
        scope: DrawScope,
        colorFilter: ColorFilter?,
    ) {
        if (alpha <= 0f) return
        var path = Path().apply {
            fillType = vectorPath.pathFillType
            addPathNodes(vectorPath.pathData)
        }
        if (vectorPath.trimPathStart != 0f || vectorPath.trimPathEnd != 1f || vectorPath.trimPathOffset != 0f) {
            path = path.trimPath(vectorPath.trimPathStart, vectorPath.trimPathEnd, vectorPath.trimPathOffset)
        }
        vectorPath.fill?.let { brush ->
            scope.drawPath(
                path.transformed(matrix),
                brush.colorFiltered(colorFilter).transformed(matrix),
                alpha * vectorPath.fillAlpha,
                vectorPath.pathFillType,
            )
        }
        val strokeBrush = vectorPath.stroke
        if (strokeBrush != null && vectorPath.strokeLineWidth > 0f) {
            val stroke = Stroke(
                width = vectorPath.strokeLineWidth,
                miter = vectorPath.strokeLineMiter,
                cap = vectorPath.strokeLineCap,
                join = vectorPath.strokeLineJoin,
            )
            val outline = path.strokeOutline(stroke)
            scope.drawPath(
                outline.transformed(matrix),
                strokeBrush.colorFiltered(colorFilter).transformed(matrix),
                alpha * vectorPath.strokeAlpha,
                PathFillType.NonZero,
            )
        }
    }
}

@Composable
fun rememberVectorPainter(image: ImageVector): VectorPainter = remember(image) {
    VectorPainter(image)
}

private fun VectorGroup.hasClipPath(): Boolean =
    clipPathData.isNotEmpty() || children.any { child ->
        child is VectorGroup && child.hasClipPath()
    }
