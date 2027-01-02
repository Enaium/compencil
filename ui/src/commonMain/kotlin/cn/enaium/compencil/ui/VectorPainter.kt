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
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathNode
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

/** Bounded shared cache for geometry that only depends on immutable vector data. */
private object VectorGeometryCache {
    private const val MAX_ENTRIES = 512
    private val paths = LinkedHashMap<VectorPath, Path>()
    private val clipPaths = LinkedHashMap<List<PathNode>, Path>()

    fun path(key: VectorPath, create: () -> Path): Path {
        if (!ComposeUiFlags.isVectorDrawCacheSharingEnabled) return create()
        paths.remove(key)?.let { cached ->
            paths[key] = cached
            return cached
        }
        val value = create()
        paths[key] = value
        if (paths.size > MAX_ENTRIES) paths.remove(paths.keys.first())
        return value
    }

    fun clip(key: List<PathNode>, create: () -> Path): Path {
        if (!ComposeUiFlags.isVectorDrawCacheSharingEnabled) return create()
        clipPaths.remove(key)?.let { cached ->
            clipPaths[key] = cached
            return cached
        }
        val value = create()
        clipPaths[key] = value
        if (clipPaths.size > 64) clipPaths.remove(clipPaths.keys.first())
        return value
    }
}

/** A painter that renders an [ImageVector] through the shared draw pipeline. */
class VectorPainter(val image: ImageVector) : Painter() {

    private var cachedBoundsWidth = -1f
    private var cachedBoundsHeight = -1f
    private var cachedBaseMatrix: Matrix? = null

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
        val base = if (bounds.width == cachedBoundsWidth && bounds.height == cachedBoundsHeight) {
            cachedBaseMatrix!!
        } else {
            Matrix.scale(
                bounds.width / image.viewportWidth,
                bounds.height / image.viewportHeight,
            ).also {
                cachedBoundsWidth = bounds.width
                cachedBoundsHeight = bounds.height
                cachedBaseMatrix = it
            }
        }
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
        val matrix = if (
            group.translationX == 0f && group.translationY == 0f &&
            group.rotation == 0f && group.scaleX == 1f && group.scaleY == 1f
        ) {
            parentMatrix
        } else {
            val groupMatrix = Matrix.translation(group.translationX, group.translationY) *
                Matrix.translation(group.pivotX, group.pivotY) *
                Matrix.rotation(group.rotation) *
                Matrix.scale(group.scaleX, group.scaleY) *
                Matrix.translation(-group.pivotX, -group.pivotY)
            parentMatrix * groupMatrix
        }
        val alpha = parentAlpha * group.alpha
        if (group.clipPathData.isNotEmpty()) {
            val clip = VectorGeometryCache.clip(group.clipPathData) {
                Path().apply { addPathNodes(group.clipPathData) }
            }.transformed(matrix)
            scope.clipPath(clip, PathFillType.NonZero) {
                drawChildren(group, matrix, alpha, colorFilter)
            }
        } else {
            scope.drawChildren(group, matrix, alpha, colorFilter)
        }
    }

    private fun DrawScope.drawChildren(
        group: VectorGroup,
        matrix: Matrix,
        alpha: Float,
        colorFilter: ColorFilter?,
    ) {
        for (child in group.children) {
            when (child) {
                is VectorGroup -> drawGroup(child, matrix, alpha, this, colorFilter)
                is VectorPath -> drawPath(child, matrix, alpha, this, colorFilter)
            }
        }
    }

    private class CachedTransformed(val source: VectorPath, val matrix: Matrix, val path: Path)
    private class CachedOutline(
        val source: VectorPath,
        val stroke: Stroke,
        val matrix: Matrix,
        val path: Path,
    )

    private class FilteredBrush(val source: Brush, val filter: ColorFilter, val result: Brush)

    private val transformedPaths = ArrayList<CachedTransformed>(4)
    private val strokeOutlines = ArrayList<CachedOutline>(4)
    private val filteredBrushes = ArrayList<FilteredBrush>(4)

    private fun filteredBrush(brush: Brush, filter: ColorFilter?): Brush {
        if (filter == null) return brush
        for (index in filteredBrushes.indices) {
            val cached = filteredBrushes[index]
            if (cached.source === brush && cached.filter === filter) return cached.result
        }
        val result = brush.colorFiltered(filter)
        if (filteredBrushes.size >= 8) filteredBrushes.removeAt(0)
        filteredBrushes.add(FilteredBrush(brush, filter, result))
        return result
    }

    private fun transformedPath(vectorPath: VectorPath, matrix: Matrix): Path {
        for (index in transformedPaths.indices) {
            val cached = transformedPaths[index]
            if (cached.source === vectorPath && (cached.matrix === matrix || cached.matrix == matrix)) return cached.path
        }
        val base = VectorGeometryCache.path(vectorPath) {
            val result = Path().apply {
                fillType = vectorPath.pathFillType
                addPathNodes(vectorPath.pathData)
            }
            if (vectorPath.trimPathStart != 0f || vectorPath.trimPathEnd != 1f || vectorPath.trimPathOffset != 0f) {
                result.trimPath(vectorPath.trimPathStart, vectorPath.trimPathEnd, vectorPath.trimPathOffset)
            } else {
                result
            }
        }
        val transformed = base.transformed(matrix).freeze()
        if (transformedPaths.size >= 16) transformedPaths.removeAt(0)
        transformedPaths.add(CachedTransformed(vectorPath, matrix, transformed))
        return transformed
    }

    private fun transformedOutline(vectorPath: VectorPath, stroke: Stroke, matrix: Matrix): Path {
        for (index in strokeOutlines.indices) {
            val cached = strokeOutlines[index]
            if (cached.source === vectorPath && cached.stroke == stroke &&
                (cached.matrix === matrix || cached.matrix == matrix)
            ) {
                return cached.path
            }
        }
        val base = VectorGeometryCache.path(vectorPath) {
            val result = Path().apply {
                fillType = vectorPath.pathFillType
                addPathNodes(vectorPath.pathData)
            }
            if (vectorPath.trimPathStart != 0f || vectorPath.trimPathEnd != 1f || vectorPath.trimPathOffset != 0f) {
                result.trimPath(vectorPath.trimPathStart, vectorPath.trimPathEnd, vectorPath.trimPathOffset)
            } else {
                result
            }
        }
        val outline = base.strokeOutline(stroke).transformed(matrix).freeze()
        if (strokeOutlines.size >= 16) strokeOutlines.removeAt(0)
        strokeOutlines.add(CachedOutline(vectorPath, stroke, matrix, outline))
        return outline
    }

    private fun drawPath(
        vectorPath: VectorPath,
        matrix: Matrix,
        alpha: Float,
        scope: DrawScope,
        colorFilter: ColorFilter?,
    ) {
        if (alpha <= 0f) return
        vectorPath.fill?.let { brush ->
            scope.drawPath(
                transformedPath(vectorPath, matrix),
                filteredBrush(brush, colorFilter).transformed(matrix),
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
            scope.drawPath(
                transformedOutline(vectorPath, stroke, matrix),
                filteredBrush(strokeBrush, colorFilter).transformed(matrix),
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
