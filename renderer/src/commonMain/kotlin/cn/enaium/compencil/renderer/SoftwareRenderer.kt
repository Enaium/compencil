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
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.BlurEffect
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.compositeBlend
import cn.enaium.compencil.graphics.filtered
import cn.enaium.compencil.graphics.sampleBrush
import cn.enaium.compencil.graphics.toImageBitmap
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextLayout
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A deterministic CPU rasterizer used as the reference renderer, the fallback
 * when no GPU is available, and the backend for screenshot tests.
 *
 * The renderer works on a single ARGB pixel buffer. It supports solid and
 * gradient brushes, rounded rectangles, circles, filled paths, text masks,
 * images, rectangular and rounded clipping, alpha layers, shadows, and simple
 * transforms.
 */
class SoftwareRenderer(
    initialWidth: Int,
    initialHeight: Int,
    var clearColor: Color = Color.Transparent,
) : Renderer {

    override var width: Int = initialWidth
        private set

    override var height: Int = initialHeight
        private set

    var pixels: IntArray = IntArray(width * height)
        private set

    override val name: String = "Software (CPU)"

    val size: IntSize get() = IntSize(width, height)

    override fun resize(width: Int, height: Int) {
        if (width == this.width && height == this.height) return
        this.width = width
        this.height = height
        pixels = IntArray(width * height)
    }

    override fun render(displayList: DisplayList) {
        val clear = clearColor.toArgb()
        pixels.fill(clear)
        if (!displayList.isEmpty) {
            Rasterizer(width, height, pixels).draw(displayList)
        }
    }

    override fun present() = Unit

    /** Returns a copy of the current ARGB framebuffer. */
    fun copyPixels(): IntArray = pixels.copyOf()

    /** Captures the current framebuffer as an image. */
    fun screenshot(): ImageBitmap = ImageBitmap(width, height, pixels.copyOf())
}

private fun Rect.transformedBounds(matrix: Matrix): Rect {
    if (matrix.isIdentity) return this
    val points = listOf(
        matrix.map(Offset(left, top)),
        matrix.map(Offset(right, top)),
        matrix.map(Offset(right, bottom)),
        matrix.map(Offset(left, bottom)),
    )
    return Rect(
        points.minOf { it.x },
        points.minOf { it.y },
        points.maxOf { it.x },
        points.maxOf { it.y },
    )
}

private class Clip(
    val rect: Rect,
    val cornerRadius: CornerRadius,
    val polygons: List<FloatArray>? = null,
    val fillType: PathFillType = PathFillType.NonZero,
)

/** Directed edge crossing used by the scanline path filler. */
private class PathCrossing(val x: Float, val direction: Int)

/** Vertical sub-scanlines per pixel row; horizontal coverage is analytic. */
private const val PATH_SUBSAMPLES = 16

private class Rasterizer(
    private val width: Int,
    private val height: Int,
    private val pixels: IntArray,
) {

    private val clips = ArrayList<Clip>(8)

    private val alphaStack = ArrayList<Float>(4)

    private var alpha = 1f

    private var matrix = Matrix.Identity

    private var inverseMatrix: Matrix? = Matrix.Identity

    private val matrixStack = ArrayList<Matrix>(4)

    private val surface = Rect(0f, 0f, width.toFloat(), height.toFloat())

    fun draw(displayList: DisplayList) {
        for (command in displayList.commands) {
            when (command) {
                is DrawCommand.DrawRect -> drawRect(
                    command.rect, command.brush, command.alpha, command.blendMode,
                )
                is DrawCommand.DrawRoundRect -> drawRoundRect(
                    command.rect, command.cornerRadius, command.brush, command.alpha, command.blendMode,
                )
                is DrawCommand.DrawCircle -> drawCircle(
                    command.center, command.radius, command.brush, command.alpha, command.blendMode,
                )
                is DrawCommand.DrawPath -> drawPath(
                    command.path, command.brush, command.alpha, command.fillType, command.blendMode,
                )
                is DrawCommand.DrawLine -> drawLine(
                    command.from, command.to, command.color, command.width, command.alpha, command.blendMode,
                )
                is DrawCommand.DrawBorder -> drawBorder(
                    command.rect, command.cornerRadius, command.color, command.width, command.alpha,
                    command.blendMode,
                )
                is DrawCommand.DrawText -> drawText(
                    command.origin, command.layout, command.color, command.alpha, command.blendMode,
                )
                is DrawCommand.DrawImage -> drawImage(
                    command.image, command.source, command.destination, command.alpha, command.filterQuality,
                    command.blendMode,
                )
                is DrawCommand.DrawExternalFrame -> {
                    val bitmap = command.frame.toImageBitmap()
                    if (bitmap != null) {
                        drawImage(
                            bitmap, command.source, command.destination, command.alpha,
                            command.filterQuality, command.blendMode,
                        )
                    }
                }
                is DrawCommand.DrawShadow -> drawShadow(
                    command.rect,
                    command.cornerRadius,
                    command.color,
                    command.blurRadius,
                    command.spread,
                    command.offsetX,
                    command.offsetY,
                    command.alpha,
                    command.blendMode,
                )
                is DrawCommand.DrawLayer -> drawLayer(command)
                is DrawCommand.DrawBackdropBlur -> drawBackdropBlur(command)
                is DrawCommand.PushClip -> {
                    val rect = command.rect.transformedBounds(matrix)
                    val scale = hypot(matrix.a, matrix.b)
                    clips.add(Clip(rect, command.cornerRadius.scaled(scale).clampedTo(rect)))
                }
                is DrawCommand.PushClipPath -> {
                    val clipped = command.path.transformed(matrix)
                    val polygons = clipped.flatten(0.3f)
                    if (polygons.isNotEmpty()) {
                        clips.add(Clip(clipped.bounds(), CornerRadius.Zero, polygons, command.fillType))
                    }
                }
                DrawCommand.PopClip -> if (clips.isNotEmpty()) clips.removeAt(clips.size - 1)
                is DrawCommand.PushTransform -> {
                    matrixStack.add(matrix)
                    matrix *= command.matrix
                    inverseMatrix = matrix.inverted()
                }
                DrawCommand.PopTransform -> if (matrixStack.isNotEmpty()) {
                    matrix = matrixStack.removeAt(matrixStack.size - 1)
                    inverseMatrix = matrix.inverted()
                }
                is DrawCommand.PushAlpha -> {
                    alphaStack.add(alpha)
                    alpha *= command.alpha
                }
                DrawCommand.PopAlpha -> if (alphaStack.isNotEmpty()) {
                    alpha = alphaStack.removeAt(alphaStack.size - 1)
                }
            }
        }
    }

    private fun drawRect(
        rect: Rect,
        brush: Brush,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (!matrix.isIdentity) {
            drawPath(Path().addRect(rect), brush, commandAlpha, PathFillType.NonZero, blendMode)
            return
        }
        val bounds = rect.intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val multiplier = commandAlpha * alpha
        for (y in floor(bounds.top).toInt() until ceil(bounds.bottom).toInt()) {
            if (y < 0 || y >= height) continue
            val row = y * width
            for (x in floor(bounds.left).toInt() until ceil(bounds.right).toInt()) {
                if (x < 0 || x >= width) continue
                val coverage = rectCoverage(rect, x, y) * clipCoverage(x, y) * multiplier
                if (coverage <= 0f) continue
                val color = sampleColor(brush, x + 0.5f, y + 0.5f)
                blend(row + x, color, coverage, blendMode)
            }
        }
    }

    private fun drawRoundRect(
        rect: Rect,
        corners: CornerRadius,
        brush: Brush,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (!matrix.isIdentity) {
            drawPath(Path().addRoundRect(rect, corners), brush, commandAlpha, PathFillType.NonZero, blendMode)
            return
        }
        if (corners.isZero) {
            drawRect(rect, brush, commandAlpha, blendMode)
            return
        }
        val radius = corners.clampedTo(rect)
        val bounds = rect.intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val multiplier = commandAlpha * alpha
        for (y in floor(bounds.top).toInt() until ceil(bounds.bottom).toInt()) {
            if (y < 0 || y >= height) continue
            val row = y * width
            for (x in floor(bounds.left).toInt() until ceil(bounds.right).toInt()) {
                if (x < 0 || x >= width) continue
                val coverage = roundRectCoverage(rect, radius, x, y) * clipCoverage(x, y) * multiplier
                if (coverage <= 0f) continue
                val color = sampleColor(brush, x + 0.5f, y + 0.5f)
                blend(row + x, color, coverage, blendMode)
            }
        }
    }

    private fun drawCircle(
        center: Offset,
        radius: Float,
        brush: Brush,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (radius <= 0f) return
        if (!matrix.isIdentity) {
            drawPath(Path().addCircle(center, radius), brush, commandAlpha, PathFillType.NonZero, blendMode)
            return
        }
        val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
        val bounds = rect.intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val multiplier = commandAlpha * alpha
        val radiusSquared = radius * radius
        for (y in floor(bounds.top).toInt() until ceil(bounds.bottom).toInt()) {
            if (y < 0 || y >= height) continue
            val row = y * width
            for (x in floor(bounds.left).toInt() until ceil(bounds.right).toInt()) {
                if (x < 0 || x >= width) continue
                val dx = x + 0.5f - center.x
                val dy = y + 0.5f - center.y
                if (dx * dx + dy * dy > radiusSquared) continue
                val coverage = clipCoverage(x, y) * multiplier
                if (coverage <= 0f) continue
                val color = sampleColor(brush, x + 0.5f, y + 0.5f)
                blend(row + x, color, coverage, blendMode)
            }
        }
    }

    private fun drawPath(
        path: Path,
        brush: Brush,
        commandAlpha: Float,
        fillType: PathFillType,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val flattened = path.flatten(0.3f)
        if (flattened.isEmpty()) return
        val polygons = if (matrix.isIdentity) {
            flattened
        } else {
            flattened.map { points ->
                val transformed = FloatArray(points.size)
                var index = 0
                while (index < points.size) {
                    val mapped = matrix.map(Offset(points[index], points[index + 1]))
                    transformed[index] = mapped.x
                    transformed[index + 1] = mapped.y
                    index += 2
                }
                transformed
            }
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        polygons.forEach { polygon ->
            var index = 0
            while (index < polygon.size) {
                minX = min(minX, polygon[index])
                maxX = max(maxX, polygon[index])
                minY = min(minY, polygon[index + 1])
                maxY = max(maxY, polygon[index + 1])
                index += 2
            }
        }
        val bounds = Rect(minX, minY, maxX, maxY).intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val multiplier = commandAlpha * alpha
        val x0 = max(0, floor(bounds.left).toInt())
        val x1 = min(width, ceil(bounds.right).toInt())
        val y0 = max(0, floor(bounds.top).toInt())
        val y1 = min(height, ceil(bounds.bottom).toInt())
        val rowWidth = x1 - x0
        if (rowWidth <= 0) return
        val rowCoverage = FloatArray(rowWidth)
        var edgeCount = 0
        for (polygon in polygons) {
            val count = polygon.size / 2
            if (count >= 3) edgeCount += count
        }
        if (edgeCount == 0) return
        val edges = FloatArray(edgeCount * 4)
        val edgeDirection = IntArray(edgeCount)
        var edgeIndex = 0
        for (polygon in polygons) {
            val count = polygon.size / 2
            if (count < 3) continue
            var previous = count - 1
            for (index in 0 until count) {
                val ax = polygon[previous * 2]
                val ay = polygon[previous * 2 + 1]
                val bx = polygon[index * 2]
                val by = polygon[index * 2 + 1]
                if (ay != by) {
                    val base = edgeIndex * 4
                    edges[base] = ax
                    edges[base + 1] = ay
                    edges[base + 2] = bx
                    edges[base + 3] = by
                    edgeDirection[edgeIndex] = if (by > ay) 1 else -1
                    edgeIndex++
                }
                previous = index
            }
        }
        val actualEdges = edgeIndex
        val activeEdges = IntArray(actualEdges)
        val crossingX = FloatArray(actualEdges)
        val crossingDirection = IntArray(actualEdges)
        val rowWeight = 1f / PATH_SUBSAMPLES
        val clipLeft = x0.toFloat()
        val clipRight = x1.toFloat()
        for (y in y0 until y1) {
            rowCoverage.fill(0f)
            val rowTop = y.toFloat()
            val rowBottom = rowTop + 1f
            var activeCount = 0
            for (edge in 0 until actualEdges) {
                val base = edge * 4
                val ay = edges[base + 1]
                val by = edges[base + 3]
                val minY = if (ay < by) ay else by
                val maxY = if (ay < by) by else ay
                if (maxY <= rowTop || minY >= rowBottom) continue
                activeEdges[activeCount++] = edge
            }
            if (activeCount == 0) continue
            for (subscanline in 0 until PATH_SUBSAMPLES) {
                val sy = y + (subscanline + 0.5f) / PATH_SUBSAMPLES
                var crossingCount = 0
                for (active in 0 until activeCount) {
                    val edge = activeEdges[active]
                    val base = edge * 4
                    val ay = edges[base + 1]
                    val by = edges[base + 3]
                    if ((ay <= sy) != (by <= sy)) {
                        val ax = edges[base]
                        val bx = edges[base + 2]
                        crossingX[crossingCount] = ax + (sy - ay) * (bx - ax) / (by - ay)
                        crossingDirection[crossingCount] = edgeDirection[edge]
                        crossingCount++
                    }
                }
                if (crossingCount == 0) continue
                var sortIndex = 1
                while (sortIndex < crossingCount) {
                    val keyX = crossingX[sortIndex]
                    val keyDirection = crossingDirection[sortIndex]
                    var insert = sortIndex - 1
                    while (insert >= 0 && crossingX[insert] > keyX) {
                        crossingX[insert + 1] = crossingX[insert]
                        crossingDirection[insert + 1] = crossingDirection[insert]
                        insert--
                    }
                    crossingX[insert + 1] = keyX
                    crossingDirection[insert + 1] = keyDirection
                    sortIndex++
                }
                var winding = 0
                var inside = false
                var spanStart = 0f
                for (crossing in 0 until crossingCount) {
                    val wasInside = inside
                    winding += crossingDirection[crossing]
                    inside = if (fillType == PathFillType.NonZero) winding != 0 else (winding and 1) != 0
                    if (!wasInside && inside) {
                        spanStart = crossingX[crossing]
                    } else if (wasInside && !inside) {
                        val left = max(spanStart, clipLeft)
                        val right = min(crossingX[crossing], clipRight)
                        if (right > left) {
                            val first = floor(left).toInt().coerceIn(x0, x1 - 1)
                            val last = ceil(right).toInt().coerceIn(x0, x1)
                            for (pixelX in first until last) {
                                val overlap = min(right, (pixelX + 1).toFloat()) - max(left, pixelX.toFloat())
                                if (overlap > 0f) rowCoverage[pixelX - x0] += overlap * rowWeight
                            }
                        }
                    }
                }
            }
            val row = y * width
            for (offset in 0 until rowWidth) {
                val coverage = rowCoverage[offset].coerceAtMost(1f)
                if (coverage <= 0f) continue
                val x = x0 + offset
                val total = coverage * multiplier * clipCoverage(x, y)
                if (total <= 0f) continue
                val color = sampleColor(brush, x + 0.5f, y + 0.5f)
                blend(row + x, color, total, blendMode)
            }
        }
    }

    private fun drawLine(
        from: Offset,
        to: Offset,
        color: Color,
        lineWidth: Float,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (lineWidth <= 0f) return
        val dx = to.x - from.x
        val dy = to.y - from.y
        val length = sqrt(dx * dx + dy * dy)
        if (length <= 0.0001f) {
            drawCircle(from, lineWidth * 0.5f, Brush.Solid(color), commandAlpha, blendMode)
            return
        }
        val nx = -dy / length * lineWidth * 0.5f
        val ny = dx / length * lineWidth * 0.5f
        val path = Path().apply {
            moveTo(from.x + nx, from.y + ny)
            lineTo(to.x + nx, to.y + ny)
            lineTo(to.x - nx, to.y - ny)
            lineTo(from.x - nx, from.y - ny)
            close()
        }
        drawPath(path, Brush.Solid(color), commandAlpha, PathFillType.NonZero, blendMode)
    }

    private fun drawBorder(
        rect: Rect,
        corners: CornerRadius,
        color: Color,
        borderWidth: Float,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val radius = corners.clampedTo(rect)
        val innerRect = Rect(
            rect.left + borderWidth,
            rect.top + borderWidth,
            rect.right - borderWidth,
            rect.bottom - borderWidth,
        )
        if (innerRect.isEmpty) {
            drawRoundRect(rect, radius, Brush.Solid(color), commandAlpha, blendMode)
            return
        }
        val innerRadius = CornerRadius(
            (radius.topLeft - borderWidth).coerceAtLeast(0f),
            (radius.topRight - borderWidth).coerceAtLeast(0f),
            (radius.bottomRight - borderWidth).coerceAtLeast(0f),
            (radius.bottomLeft - borderWidth).coerceAtLeast(0f),
        )
        if (!matrix.isIdentity) {
            val path = Path().addRoundRect(rect, radius)
            if (innerRect.isEmpty) {
                drawPath(path, Brush.Solid(color), commandAlpha, PathFillType.NonZero, blendMode)
            } else {
                path.addRoundRect(innerRect, innerRadius)
                drawPath(path, Brush.Solid(color), commandAlpha, PathFillType.EvenOdd, blendMode)
            }
            return
        }
        val bounds = rect.intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val multiplier = commandAlpha * alpha
        val x0 = max(0, floor(bounds.left).toInt())
        val x1 = min(width, ceil(bounds.right).toInt())
        val y0 = max(0, floor(bounds.top).toInt())
        val y1 = min(height, ceil(bounds.bottom).toInt())
        for (y in y0 until y1) {
            val row = y * width
            for (x in x0 until x1) {
                val outer = roundRectCoverage(rect, radius, x, y)
                if (outer <= 0f) continue
                val inner = roundRectCoverage(innerRect, innerRadius, x, y)
                val coverage = (outer - inner).coerceAtLeast(0f) * multiplier * clipCoverage(x, y)
                if (coverage <= 0f) continue
                blend(row + x, color, coverage, blendMode)
            }
        }
    }

    private fun drawText(
        origin: Offset,
        layout: TextLayout,
        color: Color,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val mask = layout.mask
        val translationOnly = matrix.isIdentity || isTranslation(matrix)
        val localOrigin = if (translationOnly) {
            val mapped = matrix.map(origin)
            Offset(mapped.x.roundToInt() - matrix.tx, mapped.y.roundToInt() - matrix.ty)
        } else {
            origin
        }
        if (mask.width > 0 && mask.height > 0) {
            val multiplier = commandAlpha * alpha
            if (translationOnly) {
                val left = (localOrigin.x + matrix.tx).roundToInt()
                val top = (localOrigin.y + matrix.ty).roundToInt()
                val bounds = Rect(
                    left.toFloat(),
                    top.toFloat(),
                    left + mask.width.toFloat(),
                    top + mask.height.toFloat(),
                ).intersect(clipBounds()).intersect(surface)
                if (!bounds.isEmpty) {
                    val x0 = max(0, left)
                    val x1 = min(width, left + mask.width)
                    val y0 = max(0, top)
                    val y1 = min(height, top + mask.height)
                    for (y in y0 until y1) {
                        val row = y * width
                        val maskRow = (y - top) * mask.width
                        for (x in x0 until x1) {
                            val maskAlpha = (mask.pixels[maskRow + (x - left)] ushr 24) / 255f
                            if (maskAlpha <= 0f) continue
                            val coverage = maskAlpha * multiplier * clipCoverage(x, y)
                            if (coverage <= 0f) continue
                            blend(row + x, color, coverage, blendMode)
                        }
                    }
                }
            } else {
                val inverse = inverseMatrix
                if (inverse != null) {
                    val bounds = Rect(
                        localOrigin.x,
                        localOrigin.y,
                        localOrigin.x + mask.width,
                        localOrigin.y + mask.height,
                    ).transformedBounds(matrix).intersect(clipBounds()).intersect(surface)
                    if (!bounds.isEmpty) {
                        val x0 = max(0, floor(bounds.left).toInt())
                        val x1 = min(width, ceil(bounds.right).toInt())
                        val y0 = max(0, floor(bounds.top).toInt())
                        val y1 = min(height, ceil(bounds.bottom).toInt())
                        for (y in y0 until y1) {
                            val row = y * width
                            for (x in x0 until x1) {
                                val local = inverse.map(Offset(x + 0.5f, y + 0.5f))
                                val mx = local.x - localOrigin.x
                                val my = local.y - localOrigin.y
                                if (mx < 0f || my < 0f || mx >= mask.width || my >= mask.height) continue
                                val ix = mx.toInt()
                                val iy = my.toInt()
                                val maskAlpha = (mask.pixels[iy * mask.width + ix] ushr 24) / 255f
                                if (maskAlpha <= 0f) continue
                                val coverage = maskAlpha * multiplier * clipCoverage(x, y)
                                if (coverage <= 0f) continue
                                blend(row + x, color, coverage, blendMode)
                            }
                        }
                    }
                }
            }
        }
        if (layout.decoration != TextDecoration.None) {
            drawTextDecoration(localOrigin.x, localOrigin.y, layout, color, commandAlpha, blendMode)
        }
    }

    private fun drawTextDecoration(
        left: Float,
        top: Float,
        layout: TextLayout,
        color: Color,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val thickness = max(1f, layout.lineHeight / 14f)
        layout.lines.forEach { line ->
            val y = when (layout.decoration) {
                TextDecoration.Underline -> top + line.baseline + 2f
                TextDecoration.LineThrough -> top + line.baseline - layout.lineHeight / 3f
                TextDecoration.None -> return@forEach
            }
            drawPath(
                Path().addRect(
                    Rect(
                        left + line.left.toFloat(),
                        y,
                        left + line.left + line.width.toFloat(),
                        y + thickness,
                    ),
                ),
                Brush.Solid(color),
                commandAlpha,
                PathFillType.NonZero,
                blendMode,
            )
        }
    }

    private fun drawImage(
        image: ImageBitmap,
        source: Rect?,
        destination: Rect,
        commandAlpha: Float,
        filterQuality: FilterQuality,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val sourceImage = if (image.premultiplied) image.toStraight() else image
        val src = source?.intersect(
            Rect(0f, 0f, sourceImage.width.toFloat(), sourceImage.height.toFloat()),
        ) ?: Rect(0f, 0f, sourceImage.width.toFloat(), sourceImage.height.toFloat())
        if (src.isEmpty || destination.width <= 0f || destination.height <= 0f) return
        val inverse = if (matrix.isIdentity) Matrix.Identity else matrix.inverted() ?: return
        val bounds = destination.transformedBounds(matrix).intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        val x0 = max(0, floor(bounds.left).toInt())
        val x1 = min(width, ceil(bounds.right).toInt())
        val y0 = max(0, floor(bounds.top).toInt())
        val y1 = min(height, ceil(bounds.bottom).toInt())
        val multiplier = commandAlpha * alpha
        if (matrix.isIdentity && blendMode == BlendMode.SrcOver && multiplier == 1f &&
            destination.left.isWhole() && destination.top.isWhole() &&
            destination.right.isWhole() && destination.bottom.isWhole() &&
            src.left.isWhole() && src.top.isWhole() && src.right.isWhole() && src.bottom.isWhole() &&
            src.width == destination.width && src.height == destination.height &&
            clips.all { clip ->
                clip.polygons == null && clip.cornerRadius.isZero &&
                    clip.rect.left <= destination.left && clip.rect.top <= destination.top &&
                    clip.rect.right >= destination.right && clip.rect.bottom >= destination.bottom
            }
        ) {
            val destLeft = destination.left.toInt()
            val destTop = destination.top.toInt()
            val sourceLeft = src.left.toInt() - destLeft
            val sourceTop = src.top.toInt() - destTop
            val imageWidth = sourceImage.width
            for (y in y0 until y1) {
                val sourceRow = (sourceTop + y) * imageWidth + sourceLeft + x0
                val destinationRow = y * width + x0
                for (x in x0 until x1) {
                    val argb = sourceImage.pixels[sourceRow + (x - x0)]
                    val sourceAlpha = argb ushr 24
                    if (sourceAlpha == 0xFF) {
                        pixels[destinationRow + (x - x0)] = argb
                    } else if (sourceAlpha != 0) {
                        blend(destinationRow + (x - x0), Color.fromArgb(argb), 1f, BlendMode.SrcOver)
                    }
                }
            }
            return
        }
        for (y in y0 until y1) {
            val row = y * width
            for (x in x0 until x1) {
                val local = if (matrix.isIdentity) {
                    Offset(x + 0.5f, y + 0.5f)
                } else {
                    inverse.map(Offset(x + 0.5f, y + 0.5f))
                }
                val u = (local.x - destination.left) / destination.width
                val v = (local.y - destination.top) / destination.height
                if (u < 0f || u > 1f || v < 0f || v > 1f) continue
                val sourceX = src.left + u * src.width
                val sourceY = src.top + v * src.height
                val argb = if (filterQuality == FilterQuality.Nearest || filterQuality == FilterQuality.None) {
                    sourceImage.pixel(
                        sourceX.toInt().coerceIn(0, sourceImage.width - 1),
                        sourceY.toInt().coerceIn(0, sourceImage.height - 1),
                    )
                } else {
                    sampleBilinear(sourceImage, sourceX - 0.5f, sourceY - 0.5f)
                }
                val sourceAlpha = ((argb ushr 24) and 0xFF) / 255f
                if (sourceAlpha <= 0f) continue
                val coverage = multiplier * clipCoverage(x, y)
                if (coverage <= 0f) continue
                blend(row + x, Color.fromArgb(argb), coverage, blendMode)
            }
        }
    }

    private fun drawBackdropBlur(command: DrawCommand.DrawBackdropBlur) {
        val bounds = command.bounds.intersect(clipBounds()).intersect(surface)
        if (bounds.isEmpty) return
        if (command.sigmaX <= 0f && command.sigmaY <= 0f) return
        val x0 = max(0, floor(bounds.left).toInt())
        val y0 = max(0, floor(bounds.top).toInt())
        val x1 = min(width, ceil(bounds.right).toInt())
        val y1 = min(height, ceil(bounds.bottom).toInt())
        if (x0 >= x1 || y0 >= y1) return
        if (command.tileMode == TileMode.Repeat || command.tileMode == TileMode.Mirror) {
            // Wrapped tiling uses the destination surface extent as the tile
            // period, so it cannot be cropped without changing the result.
            val blurred = ImageBitmap(width, height, pixels.copyOf()).filtered(
                ImageFilter.Blur(command.sigmaX, command.sigmaY, command.tileMode),
            )
            for (y in y0 until y1) {
                val row = y * width
                for (x in x0 until x1) pixels[row + x] = blurred.pixels[row + x]
            }
            return
        }
        // Blur only the source region needed by the destination. Two box
        // passes per axis make the support radius twice radiusFor(sigma);
        // padding that far keeps every destination pixel identical while
        // avoiding a whole-surface copy/filter per backdrop command.
        fun radiusFor(sigma: Float): Int =
            if (sigma <= 0f) 0 else ceil(sigma * 1.5f).toInt().coerceAtLeast(1)
        val padX = 2 * radiusFor(command.sigmaX)
        val padY = 2 * radiusFor(command.sigmaY)
        val sourceLeft = max(0, x0 - padX)
        val sourceTop = max(0, y0 - padY)
        val sourceRight = min(width, x1 + padX)
        val sourceBottom = min(height, y1 + padY)
        val sourceWidth = sourceRight - sourceLeft
        val sourceHeight = sourceBottom - sourceTop
        if (sourceWidth <= 0 || sourceHeight <= 0) return
        val sourcePixels = IntArray(sourceWidth * sourceHeight)
        for (row in 0 until sourceHeight) {
            val sourceRow = (sourceTop + row) * width + sourceLeft
            pixels.copyInto(sourcePixels, row * sourceWidth, sourceRow, sourceRow + sourceWidth)
        }
        val blurred = ImageBitmap(sourceWidth, sourceHeight, sourcePixels).filtered(
            ImageFilter.Blur(command.sigmaX, command.sigmaY, command.tileMode),
        )
        val copyWidth = x1 - x0
        for (y in y0 until y1) {
            val destinationRow = y * width + x0
            val sourceRow = (y - sourceTop) * sourceWidth + (x0 - sourceLeft)
            blurred.pixels.copyInto(pixels, destinationRow, sourceRow, sourceRow + copyWidth)
        }
    }

    private fun drawLayer(layer: DrawCommand.DrawLayer) {
        if (layer.alpha <= 0f) return
        val base = layer.bounds
        if (base.isEmpty) return
        val padding = layerPadding(layer.filter)
        val renderLeft = floor(base.left).toInt() - padding.left
        val renderTop = floor(base.top).toInt() - padding.top
        val renderRight = ceil(base.right).toInt() + padding.right
        val renderBottom = ceil(base.bottom).toInt() + padding.bottom
        val layerWidth = renderRight - renderLeft
        val layerHeight = renderBottom - renderTop
        if (layerWidth <= 0 || layerHeight <= 0) return
        val innerPixels = IntArray(layerWidth * layerHeight)
        val shifted = layer.content.translated(-renderLeft.toFloat(), -renderTop.toFloat())
        Rasterizer(layerWidth, layerHeight, innerPixels).draw(shifted)
        val filtered = ImageBitmap(layerWidth, layerHeight, innerPixels).filtered(layer.filter)
        if (!matrix.isIdentity) {
            drawImage(
                filtered,
                null,
                Rect(renderLeft.toFloat(), renderTop.toFloat(), renderRight.toFloat(), renderBottom.toFloat()),
                layer.alpha,
                FilterQuality.Low,
                layer.blendMode,
            )
            return
        }
        val x0 = max(0, renderLeft)
        val x1 = min(width, renderRight)
        val y0 = max(0, renderTop)
        val y1 = min(height, renderBottom)
        val layerAlpha = layer.alpha * alpha
        if (layerAlpha <= 0f) return
        for (y in y0 until y1) {
            val row = y * width
            val layerRow = (y - renderTop) * layerWidth
            for (x in x0 until x1) {
                val pixel = filtered.pixels[layerRow + (x - renderLeft)]
                if ((pixel ushr 24) == 0) continue
                val coverage = clipCoverage(x, y)
                if (coverage <= 0f) continue
                blend(row + x, Color.fromArgb(pixel), layerAlpha * coverage, layer.blendMode)
            }
        }
    }

    private fun layerPadding(filter: ImageFilter?): LayerPadding {
        fun reaches(sigma: Float): Int =
            if (sigma <= 0f) 0 else 2 * ceil(sigma * 1.5f).toInt().coerceAtLeast(1) + 1

        fun forBlur(sigmaX: Float, sigmaY: Float, tileMode: TileMode): LayerPadding {
            if (tileMode != TileMode.Decal) return LayerPadding(0, 0, 0, 0)
            val x = reaches(sigmaX)
            val y = reaches(sigmaY)
            return LayerPadding(x, x, y, y)
        }

        return when (filter) {
            null, is ImageFilter.Color, is ImageFilter.Offset -> LayerPadding(0, 0, 0, 0)
            is ImageFilter.Chain -> {
                val inner = layerPadding(filter.inner)
                val outer = layerPadding(filter.outer)
                LayerPadding(
                    inner.left + outer.left,
                    inner.right + outer.right,
                    inner.top + outer.top,
                    inner.bottom + outer.bottom,
                )
            }
            is ImageFilter.Blur -> forBlur(filter.sigmaX, filter.sigmaY, filter.tileMode)
            is ImageFilter.ProgressiveBlur -> {
                val radius = when (val spec = filter.radiusSpec) {
                    is BlurRadiusSpec.Uniform -> spec.radius.value
                    is BlurRadiusSpec.LinearGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.VerticalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.HorizontalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.RadialGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    else -> 0f
                } * filter.density
                forBlur(radius, radius, filter.tileMode)
            }
            is BlurEffect -> {
                val blur = filter.toBlur(1f)
                forBlur(blur.sigmaX, blur.sigmaY, blur.tileMode)
            }
            else -> LayerPadding(0, 0, 0, 0)
        }
    }

    private data class LayerPadding(
        val left: Int,
        val right: Int,
        val top: Int,
        val bottom: Int,
    )

    private fun drawShadow(
        rect: Rect,
        corners: CornerRadius,
        color: Color,
        blurRadius: Float,
        spread: Float,
        offsetX: Float,
        offsetY: Float,
        commandAlpha: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val layers = 6
        if (commandAlpha <= 0f || color.alpha == 0) return
        for (layer in layers downTo 1) {
            val fraction = layer / layers.toFloat()
            val inflate = spread + blurRadius * fraction
            val layerRect = rect.inflate(inflate, inflate).translate(offsetX, offsetY)
            val layerRadius = CornerRadius(
                corners.topLeft + inflate,
                corners.topRight + inflate,
                corners.bottomRight + inflate,
                corners.bottomLeft + inflate,
            )
            val weight = commandAlpha * (1f - fraction) * 0.35f
            if (weight <= 0f) continue
            drawRoundRect(layerRect, layerRadius, Brush.Solid(color), weight.coerceIn(0f, 1f), blendMode)
        }
    }

    private fun clipBounds(): Rect {
        var bounds = surface
        clips.forEach { clip ->
            bounds = bounds.intersect(clip.rect)
        }
        return bounds
    }

    private fun clipCoverage(x: Int, y: Int): Float {
        if (clips.isEmpty()) return 1f
        var coverage = 1f
        for (clip in clips) {
            val polygons = clip.polygons
            if (polygons != null) {
                val px = x.toFloat()
                val py = y.toFloat()
                val samples = listOf(
                    px + 0.25f to py + 0.25f,
                    px + 0.75f to py + 0.25f,
                    px + 0.25f to py + 0.75f,
                    px + 0.75f to py + 0.75f,
                )
                val pathCoverage = samples.count { (sx, sy) -> insidePolygons(polygons, clip.fillType, sx, sy) } * 0.25f
                coverage *= pathCoverage
            } else {
                coverage *= roundRectCoverage(clip.rect, clip.cornerRadius, x, y)
            }
            if (coverage <= 0f) return 0f
        }
        return coverage
    }

    private fun roundRectCoverage(rect: Rect, corners: CornerRadius, x: Int, y: Int): Float {
        if (corners.isZero) return rectCoverage(rect, x, y)
        val radius = corners.clampedTo(rect)
        var coverage = 0f
        if (insideRoundRect(rect, radius, x + 0.25f, y + 0.25f)) coverage += 0.25f
        if (insideRoundRect(rect, radius, x + 0.75f, y + 0.25f)) coverage += 0.25f
        if (insideRoundRect(rect, radius, x + 0.25f, y + 0.75f)) coverage += 0.25f
        if (insideRoundRect(rect, radius, x + 0.75f, y + 0.75f)) coverage += 0.25f
        return coverage
    }

    private fun rectCoverage(rect: Rect, x: Int, y: Int): Float {
        val left = max(rect.left, x.toFloat())
        val right = min(rect.right, x + 1f)
        val top = max(rect.top, y.toFloat())
        val bottom = min(rect.bottom, y + 1f)
        if (right <= left || bottom <= top) return 0f
        return (right - left) * (bottom - top)
    }

    private fun insideRoundRect(rect: Rect, corners: CornerRadius, x: Float, y: Float): Boolean {
        if (x < rect.left || x >= rect.right || y < rect.top || y >= rect.bottom) return false
        if (corners.topLeft > 0f && x < rect.left + corners.topLeft && y < rect.top + corners.topLeft) {
            val dx = x - (rect.left + corners.topLeft)
            val dy = y - (rect.top + corners.topLeft)
            return dx * dx + dy * dy <= corners.topLeft * corners.topLeft
        }
        if (corners.topRight > 0f && x > rect.right - corners.topRight && y < rect.top + corners.topRight) {
            val dx = x - (rect.right - corners.topRight)
            val dy = y - (rect.top + corners.topRight)
            return dx * dx + dy * dy <= corners.topRight * corners.topRight
        }
        if (corners.bottomRight > 0f && x > rect.right - corners.bottomRight && y > rect.bottom - corners.bottomRight) {
            val dx = x - (rect.right - corners.bottomRight)
            val dy = y - (rect.bottom - corners.bottomRight)
            return dx * dx + dy * dy <= corners.bottomRight * corners.bottomRight
        }
        if (corners.bottomLeft > 0f && x < rect.left + corners.bottomLeft && y > rect.bottom - corners.bottomLeft) {
            val dx = x - (rect.left + corners.bottomLeft)
            val dy = y - (rect.bottom - corners.bottomLeft)
            return dx * dx + dy * dy <= corners.bottomLeft * corners.bottomLeft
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
                    if (intersection > x) {
                        winding += if (y2 > y1) 1 else -1
                    }
                }
            }
        }
        return if (fillType == PathFillType.NonZero) winding != 0 else (winding and 1) != 0
    }

    private fun sampleBilinear(image: ImageBitmap, x: Float, y: Float): Int {
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val fx = x - x0
        val fy = y - y0
        fun pixelAt(px: Int, py: Int): Int =
            image.pixels[py.coerceIn(0, image.height - 1) * image.width + px.coerceIn(0, image.width - 1)]
        val p00 = pixelAt(x0, y0)
        val p10 = pixelAt(x0 + 1, y0)
        val p01 = pixelAt(x0, y0 + 1)
        val p11 = pixelAt(x0 + 1, y0 + 1)
        val a = (channel(p00, 24) * (1 - fx) + channel(p10, 24) * fx)
        val b = (channel(p01, 24) * (1 - fx) + channel(p11, 24) * fx)
        val alpha = (a * (1 - fy) + b * fy).roundToInt().coerceIn(0, 255)
        if (alpha == 0) return 0
        val r = bilinearChannel(p00, p10, p01, p11, 16, fx, fy)
        val g = bilinearChannel(p00, p10, p01, p11, 8, fx, fy)
        val bl = bilinearChannel(p00, p10, p01, p11, 0, fx, fy)
        return (alpha shl 24) or (r shl 16) or (g shl 8) or bl
    }

    private fun bilinearChannel(
        p00: Int,
        p10: Int,
        p01: Int,
        p11: Int,
        shift: Int,
        fx: Float,
        fy: Float,
    ): Int {
        val top = channel(p00, shift) * (1 - fx) + channel(p10, shift) * fx
        val bottom = channel(p01, shift) * (1 - fx) + channel(p11, shift) * fx
        return (top * (1 - fy) + bottom * fy).roundToInt().coerceIn(0, 255)
    }

    private fun channel(argb: Int, shift: Int): Int = (argb ushr shift) and 0xFF

    private fun sampleColor(brush: Brush, x: Float, y: Float): Color {
        if (matrix.isIdentity) return sampleBrush(brush, x, y)
        val inverse = inverseMatrix ?: return sampleBrush(brush, x, y)
        val local = inverse.map(Offset(x, y))
        return sampleBrush(brush, local.x, local.y)
    }

    private fun blend(
        index: Int,
        color: Color,
        coverage: Float,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (coverage <= 0f) return
        if (blendMode != BlendMode.SrcOver) {
            val destination = Color.fromArgb(pixels[index])
            pixels[index] = compositeBlend(color, destination, blendMode, coverage).toArgb()
            return
        }
        val sourceAlpha = color.alpha / 255f * coverage.coerceIn(0f, 1f)
        if (sourceAlpha <= 0f) return
        val destination = pixels[index]
        val destinationAlpha = ((destination ushr 24) and 0xFF) / 255f
        val outputAlpha = sourceAlpha + destinationAlpha * (1f - sourceAlpha)
        if (outputAlpha <= 0f) {
            pixels[index] = 0
            return
        }
        val dr = (destination ushr 16) and 0xFF
        val dg = (destination ushr 8) and 0xFF
        val db = destination and 0xFF
        val inverse = destinationAlpha * (1f - sourceAlpha)
        val red = ((color.red * sourceAlpha + dr * inverse) / outputAlpha).roundToInt().coerceIn(0, 255)
        val green = ((color.green * sourceAlpha + dg * inverse) / outputAlpha).roundToInt().coerceIn(0, 255)
        val blue = ((color.blue * sourceAlpha + db * inverse) / outputAlpha).roundToInt().coerceIn(0, 255)
        val outAlpha = (outputAlpha * 255f).roundToInt().coerceIn(0, 255)
        pixels[index] = (outAlpha shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun isTranslation(matrix: Matrix): Boolean =
        matrix.a == 1f && matrix.b == 0f && matrix.c == 0f && matrix.d == 1f

    private fun Float.isWhole(): Boolean = this == floor(this)
}
