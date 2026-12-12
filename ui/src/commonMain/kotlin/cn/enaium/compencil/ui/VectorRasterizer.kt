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
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.VectorGroup
import cn.enaium.compencil.graphics.VectorPath
import cn.enaium.compencil.graphics.colorFiltered
import cn.enaium.compencil.graphics.sampleBrush
import cn.enaium.compencil.graphics.strokeOutline
import cn.enaium.compencil.graphics.transformed
import cn.enaium.compencil.graphics.trimPath
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Software fallback used only when a vector contains a group clip path.
 *
 * GPU display lists currently expose rectangular clips. Rendering clipped
 * vectors into a transparent bitmap keeps arbitrary clip paths semantically
 * correct on every backend while retaining the native path fast path for the
 * common case.
 */
internal object VectorRasterizer {

    private data class ClipRegion(val polygons: List<FloatArray>)

    private data class Operation(
        val polygons: List<FloatArray>,
        val brush: Brush,
        val alpha: Float,
        val fillType: PathFillType,
        val clips: List<ClipRegion>,
    )

    fun rasterize(
        image: ImageVector,
        width: Int,
        height: Int,
        colorFilter: ColorFilter?,
    ): ImageBitmap {
        val operations = ArrayList<Operation>()
        val base = Matrix.scale(
            width / image.viewportWidth,
            height / image.viewportHeight,
        )
        collect(image.root, base, 1f, emptyList(), colorFilter, operations)
        val pixels = IntArray(width * height)
        for (operation in operations) {
            render(operation, pixels, width, height)
        }
        return ImageBitmap(width, height, pixels)
    }

    private fun collect(
        group: VectorGroup,
        parentMatrix: Matrix,
        parentAlpha: Float,
        clips: List<ClipRegion>,
        colorFilter: ColorFilter?,
        output: MutableList<Operation>,
    ) {
        if (parentAlpha <= 0f) return
        val groupMatrix = Matrix.translation(group.translationX, group.translationY) *
            Matrix.translation(group.pivotX, group.pivotY) *
            Matrix.rotation(group.rotation) *
            Matrix.scale(group.scaleX, group.scaleY) *
            Matrix.translation(-group.pivotX, -group.pivotY)
        val matrix = parentMatrix * groupMatrix
        val alpha = parentAlpha * group.alpha
        val activeClips = if (group.clipPathData.isEmpty()) {
            clips
        } else {
            val clipPath = Path().apply { addPathNodes(group.clipPathData) }.transformed(matrix)
            val polygons = clipPath.flatten(0.25f)
            if (polygons.isEmpty()) return
            clips + ClipRegion(polygons)
        }
        for (child in group.children) {
            when (child) {
                is VectorGroup -> collect(child, matrix, alpha, activeClips, colorFilter, output)
                is VectorPath -> collectPath(child, matrix, alpha, activeClips, colorFilter, output)
            }
        }
    }

    private fun collectPath(
        vectorPath: VectorPath,
        matrix: Matrix,
        alpha: Float,
        clips: List<ClipRegion>,
        colorFilter: ColorFilter?,
        output: MutableList<Operation>,
    ) {
        var path = Path().apply {
            fillType = vectorPath.pathFillType
            addPathNodes(vectorPath.pathData)
        }
        if (vectorPath.trimPathStart != 0f || vectorPath.trimPathEnd != 1f || vectorPath.trimPathOffset != 0f) {
            path = path.trimPath(vectorPath.trimPathStart, vectorPath.trimPathEnd, vectorPath.trimPathOffset)
        }
        val transformed = path.transformed(matrix)
        vectorPath.fill?.let { brush ->
            val polygons = transformed.flatten(0.25f)
            if (polygons.isNotEmpty() && alpha * vectorPath.fillAlpha > 0f) {
                output.add(
                    Operation(
                        polygons = polygons,
                        brush = brush.colorFiltered(colorFilter).transformed(matrix),
                        alpha = alpha * vectorPath.fillAlpha,
                        fillType = vectorPath.pathFillType,
                        clips = clips,
                    ),
                )
            }
        }
        val strokeBrush = vectorPath.stroke
        if (strokeBrush != null && vectorPath.strokeLineWidth > 0f) {
            val stroke = Stroke(
                width = vectorPath.strokeLineWidth,
                miter = vectorPath.strokeLineMiter,
                cap = vectorPath.strokeLineCap,
                join = vectorPath.strokeLineJoin,
            )
            val outline = path.strokeOutline(stroke).transformed(matrix)
            val polygons = outline.flatten(0.25f)
            if (polygons.isNotEmpty() && alpha * vectorPath.strokeAlpha > 0f) {
                output.add(
                    Operation(
                        polygons = polygons,
                        brush = strokeBrush.colorFiltered(colorFilter).transformed(matrix),
                        alpha = alpha * vectorPath.strokeAlpha,
                        fillType = PathFillType.NonZero,
                        clips = clips,
                    ),
                )
            }
        }
    }

    private fun render(operation: Operation, pixels: IntArray, width: Int, height: Int) {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (polygon in operation.polygons) {
            var index = 0
            while (index < polygon.size) {
                val x = polygon[index]
                val y = polygon[index + 1]
                minX = min(minX, x)
                minY = min(minY, y)
                maxX = max(maxX, x)
                maxY = max(maxY, y)
                index += 2
            }
        }
        if (minX == Float.MAX_VALUE) return
        val x0 = max(0, floor(minX).toInt())
        val x1 = min(width, ceil(maxX).toInt())
        val y0 = max(0, floor(minY).toInt())
        val y1 = min(height, ceil(maxY).toInt())
        if (x0 >= x1 || y0 >= y1) return
        for (y in y0 until y1) {
            val row = y * width
            for (x in x0 until x1) {
                var covered = 0
                for (sampleY in 0..1) {
                    for (sampleX in 0..1) {
                        val px = x + if (sampleX == 0) 0.25f else 0.75f
                        val py = y + if (sampleY == 0) 0.25f else 0.75f
                        if (!insideAllClips(operation.clips, px, py)) continue
                        if (!insidePolygons(operation.polygons, operation.fillType, px, py)) continue
                        covered++
                    }
                }
                if (covered == 0) continue
                val color = sampleBrush(operation.brush, x + 0.5f, y + 0.5f)
                if (color.alpha == 0) continue
                blend(pixels, row + x, color, operation.alpha * covered / 4f)
            }
        }
    }

    private fun insideAllClips(clips: List<ClipRegion>, x: Float, y: Float): Boolean {
        for (clip in clips) {
            if (!insidePolygons(clip.polygons, PathFillType.NonZero, x, y)) return false
        }
        return true
    }

    private fun insidePolygons(
        polygons: List<FloatArray>,
        fillType: PathFillType,
        x: Float,
        y: Float,
    ): Boolean {
        var winding = 0
        for (polygon in polygons) {
            val count = polygon.size / 2
            if (count < 3) continue
            for (index in 0 until count) {
                val next = (index + 1) % count
                val x1 = polygon[index * 2]
                val y1 = polygon[index * 2 + 1]
                val x2 = polygon[next * 2]
                val y2 = polygon[next * 2 + 1]
                if ((y1 <= y) != (y2 <= y)) {
                    val intersection = x1 + (y - y1) * (x2 - x1) / (y2 - y1)
                    if (intersection > x) winding += if (y2 > y1) 1 else -1
                }
            }
        }
        return if (fillType == PathFillType.NonZero) winding != 0 else (winding and 1) != 0
    }

    private fun blend(pixels: IntArray, index: Int, color: Color, alpha: Float) {
        if (alpha <= 0f) return
        val source = color.withAlpha((color.alphaFloat * alpha).coerceIn(0f, 1f))
        val destination = Color.fromArgb(pixels[index])
        pixels[index] = source.compositeOver(destination).toArgb()
    }
}
