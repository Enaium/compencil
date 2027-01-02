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

import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PathFillType {
    NonZero,
    EvenOdd,
}

/** An immutable SVG-compatible path command. */
sealed interface PathNode {

    data class MoveTo(val x: Float, val y: Float) : PathNode

    data class RelativeMoveTo(val dx: Float, val dy: Float) : PathNode

    data class LineTo(val x: Float, val y: Float) : PathNode

    data class RelativeLineTo(val dx: Float, val dy: Float) : PathNode

    data class HorizontalTo(val x: Float) : PathNode

    data class RelativeHorizontalTo(val dx: Float) : PathNode

    data class VerticalTo(val y: Float) : PathNode

    data class RelativeVerticalTo(val dy: Float) : PathNode

    data class QuadTo(
        val controlX: Float,
        val controlY: Float,
        val x: Float,
        val y: Float,
    ) : PathNode

    data class RelativeQuadTo(
        val controlDx: Float,
        val controlDy: Float,
        val dx: Float,
        val dy: Float,
    ) : PathNode

    data class ReflectiveQuadTo(val x: Float, val y: Float) : PathNode

    data class RelativeReflectiveQuadTo(val dx: Float, val dy: Float) : PathNode

    data class CubicTo(
        val control1X: Float,
        val control1Y: Float,
        val control2X: Float,
        val control2Y: Float,
        val x: Float,
        val y: Float,
    ) : PathNode

    data class RelativeCubicTo(
        val control1Dx: Float,
        val control1Dy: Float,
        val control2Dx: Float,
        val control2Dy: Float,
        val dx: Float,
        val dy: Float,
    ) : PathNode

    data class ReflectiveCurveTo(
        val control2X: Float,
        val control2Y: Float,
        val x: Float,
        val y: Float,
    ) : PathNode

    data class RelativeReflectiveCurveTo(
        val control2Dx: Float,
        val control2Dy: Float,
        val dx: Float,
        val dy: Float,
    ) : PathNode

    data class ArcTo(
        val horizontalEllipseRadius: Float,
        val verticalEllipseRadius: Float,
        val rotationDegrees: Float,
        val isMoreThanHalf: Boolean,
        val isPositiveArc: Boolean,
        val x: Float,
        val y: Float,
    ) : PathNode

    data class RelativeArcTo(
        val horizontalEllipseRadius: Float,
        val verticalEllipseRadius: Float,
        val rotationDegrees: Float,
        val isMoreThanHalf: Boolean,
        val isPositiveArc: Boolean,
        val dx: Float,
        val dy: Float,
    ) : PathNode

    data object Close : PathNode
}

/**
 * A mutable path builder. Paths referenced by a display list must not be
 * modified after they are recorded; use [copy] to derive a new path.
 */
class Path {

    private val nodes = ArrayList<PathNode>()
    private var cachedAbsoluteNodes: List<PathNode>? = null
    private var cachedFlattenTolerance: Float = Float.NaN
    private var cachedFlattenContours: List<FloatArray>? = null
    private var cachedBounds: Rect? = null

    var fillType: PathFillType = PathFillType.NonZero

    val isEmpty: Boolean get() = nodes.isEmpty()

    /** Increments whenever path geometry is mutated. */
    var geometryVersion: Int = 0
        private set

    private var immutable = false

    /** Marks this path as never mutated again so mask caches can rasterize it immediately. */
    fun freeze(): Path = apply { immutable = true }

    val isImmutable: Boolean get() = immutable

    private fun invalidateGeometry() {
        geometryVersion++
        cachedAbsoluteNodes = null
        cachedFlattenTolerance = Float.NaN
        cachedFlattenContours = null
        cachedBounds = null
    }

    private fun add(node: PathNode): Path = apply {
        nodes.add(node)
        invalidateGeometry()
    }

    fun moveTo(x: Float, y: Float): Path = add(PathNode.MoveTo(x, y))

    fun moveToRelative(dx: Float, dy: Float): Path = add(PathNode.RelativeMoveTo(dx, dy))

    fun lineTo(x: Float, y: Float): Path = add(PathNode.LineTo(x, y))

    fun lineToRelative(dx: Float, dy: Float): Path = add(PathNode.RelativeLineTo(dx, dy))

    fun horizontalLineTo(x: Float): Path = add(PathNode.HorizontalTo(x))

    fun horizontalLineToRelative(dx: Float): Path = add(PathNode.RelativeHorizontalTo(dx))

    fun verticalLineTo(y: Float): Path = add(PathNode.VerticalTo(y))

    fun verticalLineToRelative(dy: Float): Path = add(PathNode.RelativeVerticalTo(dy))

    fun quadTo(controlX: Float, controlY: Float, x: Float, y: Float): Path =
        add(PathNode.QuadTo(controlX, controlY, x, y))

    fun quadToRelative(controlDx: Float, controlDy: Float, dx: Float, dy: Float): Path =
        add(PathNode.RelativeQuadTo(controlDx, controlDy, dx, dy))

    fun reflectiveQuadTo(x: Float, y: Float): Path = add(PathNode.ReflectiveQuadTo(x, y))

    fun reflectiveQuadToRelative(dx: Float, dy: Float): Path =
        add(PathNode.RelativeReflectiveQuadTo(dx, dy))

    fun cubicTo(
        control1X: Float,
        control1Y: Float,
        control2X: Float,
        control2Y: Float,
        x: Float,
        y: Float,
    ): Path = add(PathNode.CubicTo(control1X, control1Y, control2X, control2Y, x, y))

    fun cubicToRelative(
        control1Dx: Float,
        control1Dy: Float,
        control2Dx: Float,
        control2Dy: Float,
        dx: Float,
        dy: Float,
    ): Path = add(PathNode.RelativeCubicTo(control1Dx, control1Dy, control2Dx, control2Dy, dx, dy))

    fun reflectiveCurveTo(control2X: Float, control2Y: Float, x: Float, y: Float): Path =
        add(PathNode.ReflectiveCurveTo(control2X, control2Y, x, y))

    fun reflectiveCurveToRelative(control2Dx: Float, control2Dy: Float, dx: Float, dy: Float): Path =
        add(PathNode.RelativeReflectiveCurveTo(control2Dx, control2Dy, dx, dy))

    /** Adds an SVG-style elliptical arc. */
    fun arcTo(
        horizontalEllipseRadius: Float,
        verticalEllipseRadius: Float,
        rotationDegrees: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        x: Float,
        y: Float,
    ): Path = add(
        PathNode.ArcTo(
            horizontalEllipseRadius,
            verticalEllipseRadius,
            rotationDegrees,
            isMoreThanHalf,
            isPositiveArc,
            x,
            y,
        ),
    )

    fun arcToRelative(
        horizontalEllipseRadius: Float,
        verticalEllipseRadius: Float,
        rotationDegrees: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        dx: Float,
        dy: Float,
    ): Path = add(
        PathNode.RelativeArcTo(
            horizontalEllipseRadius,
            verticalEllipseRadius,
            rotationDegrees,
            isMoreThanHalf,
            isPositiveArc,
            dx,
            dy,
        ),
    )

    fun close(): Path = add(PathNode.Close)

    fun reset(): Path = apply {
        nodes.clear()
        invalidateGeometry()
    }

    /** Returns a copy of the recorded commands. */
    fun pathNodes(): List<PathNode> = nodes.toList()

    /** Appends commands from another immutable node list. */
    fun addPathNodes(pathNodes: List<PathNode>): Path = apply {
        nodes.addAll(pathNodes)
        invalidateGeometry()
    }

    fun addPath(path: Path): Path = apply {
        nodes.addAll(path.nodes)
        invalidateGeometry()
    }

    fun copy(): Path = Path().also {
        it.nodes.addAll(nodes)
        it.fillType = fillType
    }

    /**
     * Replaces this path with the fill boolean of [first] and [second].
     *
     * Curves are flattened before the operation; the result is a NonZero path.
     * Returns true when the result contains at least one contour.
     */
    fun op(first: Path, second: Path, operation: PathOperation): Boolean {
        val result = PathBoolean.combine(first, second, operation)
        nodes.clear()
        fillType = PathFillType.NonZero
        invalidateGeometry()
        if (result.isEmpty) return false
        nodes.addAll(result.nodes)
        return true
    }

    /** Replaces this path with a boolean of this path and [other]. */
    fun op(other: Path, operation: PathOperation): Boolean = op(copy(), other, operation)

    fun addRect(rect: Rect): Path = apply {
        moveTo(rect.left, rect.top)
        lineTo(rect.right, rect.top)
        lineTo(rect.right, rect.bottom)
        lineTo(rect.left, rect.bottom)
        close()
    }

    fun addRoundRect(rect: Rect, radius: CornerRadius): Path = apply {
        if (radius.isZero) return addRect(rect)
        val corners = radius.clampedTo(rect)
        val k = 0.5522848f
        moveTo(rect.left + corners.topLeft, rect.top)
        lineTo(rect.right - corners.topRight, rect.top)
        if (corners.topRight > 0f) {
            cubicTo(
                rect.right - corners.topRight * (1f - k), rect.top,
                rect.right, rect.top + corners.topRight * (1f - k),
                rect.right, rect.top + corners.topRight,
            )
        }
        lineTo(rect.right, rect.bottom - corners.bottomRight)
        if (corners.bottomRight > 0f) {
            cubicTo(
                rect.right, rect.bottom - corners.bottomRight * (1f - k),
                rect.right - corners.bottomRight * (1f - k), rect.bottom,
                rect.right - corners.bottomRight, rect.bottom,
            )
        }
        lineTo(rect.left + corners.bottomLeft, rect.bottom)
        if (corners.bottomLeft > 0f) {
            cubicTo(
                rect.left + corners.bottomLeft * (1f - k), rect.bottom,
                rect.left, rect.bottom - corners.bottomLeft * (1f - k),
                rect.left, rect.bottom - corners.bottomLeft,
            )
        }
        lineTo(rect.left, rect.top + corners.topLeft)
        if (corners.topLeft > 0f) {
            cubicTo(
                rect.left, rect.top + corners.topLeft * (1f - k),
                rect.left + corners.topLeft * (1f - k), rect.top,
                rect.left + corners.topLeft, rect.top,
            )
        }
        close()
    }

    fun addCircle(center: Offset, radius: Float): Path = apply {
        val k = 0.5522848f * radius
        moveTo(center.x + radius, center.y)
        cubicTo(center.x + radius, center.y + k, center.x + k, center.y + radius, center.x, center.y + radius)
        cubicTo(center.x - k, center.y + radius, center.x - radius, center.y + k, center.x - radius, center.y)
        cubicTo(center.x - radius, center.y - k, center.x - k, center.y - radius, center.x, center.y - radius)
        cubicTo(center.x + k, center.y - radius, center.x + radius, center.y - k, center.x + radius, center.y)
        close()
    }

    /**
     * Adds an ellipse inscribed in [rect]. Angles are in degrees, clockwise
     * from the positive x axis.
     */
    fun addOval(rect: Rect): Path = apply {
        if (rect.width <= 0f || rect.height <= 0f) return this
        addArc(rect, 0f, 360f, useCenter = false)
    }

    /**
     * Adds an elliptical arc inscribed in [rect]. Angles are in degrees,
     * clockwise from the positive x axis, matching the UI drawing API.
     * [useCenter] closes the arc through the ellipse center; otherwise the
     * arc is an open contour (filled as a chord unless closed by the caller).
     */
    fun addArc(
        rect: Rect,
        startAngle: Float,
        sweepAngle: Float,
        useCenter: Boolean = false,
    ): Path = apply {
        if (rect.width <= 0f || rect.height <= 0f || sweepAngle == 0f) return this
        val centerX = rect.center.x
        val centerY = rect.center.y
        val radiusX = rect.width * 0.5f
        val radiusY = rect.height * 0.5f
        val sweep = sweepAngle.coerceIn(-360f, 360f)
        val startRadians = startAngle * PI.toFloat() / 180f
        val sweepRadians = sweep * PI.toFloat() / 180f
        val segments = ceil(abs(sweep) / 90f).toInt().coerceAtLeast(1)
        val step = sweepRadians / segments
        fun point(angle: Float): Offset = Offset(
            centerX + radiusX * cos(angle),
            centerY + radiusY * sin(angle),
        )
        val startPoint = point(startRadians)
        if (useCenter) {
            moveTo(centerX, centerY)
            lineTo(startPoint.x, startPoint.y)
        } else {
            moveTo(startPoint.x, startPoint.y)
        }
        var angle = startRadians
        for (index in 0 until segments) {
            val next = angle + step
            val k = 4f / 3f * tan(step / 4f)
            val from = point(angle)
            val to = point(next)
            val c1x = from.x - k * radiusX * sin(angle)
            val c1y = from.y + k * radiusY * cos(angle)
            val c2x = to.x + k * radiusX * sin(next)
            val c2y = to.y - k * radiusY * cos(next)
            cubicTo(c1x, c1y, c2x, c2y, to.x, to.y)
            angle = next
        }
        if (useCenter) {
            lineTo(centerX, centerY)
            close()
        } else if (abs(sweep) >= 359.999f) {
            close()
        }
    }

    /** Returns the geometric bounds of the flattened path. */
    fun bounds(): Rect {
        cachedBounds?.let { return it }
        val contours = flatten()
        if (contours.isEmpty()) return Rect.Zero.also { cachedBounds = it }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (points in contours) {
            var index = 0
            while (index < points.size) {
                val x = points[index]
                val y = points[index + 1]
                minX = min(minX, x)
                minY = min(minY, y)
                maxX = max(maxX, x)
                maxY = max(maxY, y)
                index += 2
            }
        }
        return Rect(minX, minY, maxX, maxY).also { cachedBounds = it }
    }

    /** Converts every command to absolute coordinates, resolving reflections. */
    fun toAbsoluteNodes(): List<PathNode> {
        cachedAbsoluteNodes?.let { return it }
        val result = ArrayList<PathNode>(nodes.size)
        var currentX = 0f
        var currentY = 0f
        var startX = 0f
        var startY = 0f
        var lastCubicControlX = 0f
        var lastCubicControlY = 0f
        var lastQuadControlX = 0f
        var lastQuadControlY = 0f
        var afterCubic = false
        var afterQuad = false

        nodes.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> {
                    currentX = node.x
                    currentY = node.y
                    startX = currentX
                    startY = currentY
                    result.add(node)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeMoveTo -> {
                    currentX += node.dx
                    currentY += node.dy
                    startX = currentX
                    startY = currentY
                    result.add(PathNode.MoveTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.LineTo -> {
                    currentX = node.x
                    currentY = node.y
                    result.add(node)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeLineTo -> {
                    currentX += node.dx
                    currentY += node.dy
                    result.add(PathNode.LineTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.HorizontalTo -> {
                    currentX = node.x
                    result.add(PathNode.LineTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeHorizontalTo -> {
                    currentX += node.dx
                    result.add(PathNode.LineTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.VerticalTo -> {
                    currentY = node.y
                    result.add(PathNode.LineTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeVerticalTo -> {
                    currentY += node.dy
                    result.add(PathNode.LineTo(currentX, currentY))
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.QuadTo -> {
                    currentX = node.x
                    currentY = node.y
                    lastQuadControlX = node.controlX
                    lastQuadControlY = node.controlY
                    result.add(node)
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.RelativeQuadTo -> {
                    val cx = currentX + node.controlDx
                    val cy = currentY + node.controlDy
                    currentX += node.dx
                    currentY += node.dy
                    lastQuadControlX = cx
                    lastQuadControlY = cy
                    result.add(PathNode.QuadTo(cx, cy, currentX, currentY))
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.ReflectiveQuadTo -> {
                    val cx = if (afterQuad) 2f * currentX - lastQuadControlX else currentX
                    val cy = if (afterQuad) 2f * currentY - lastQuadControlY else currentY
                    currentX = node.x
                    currentY = node.y
                    lastQuadControlX = cx
                    lastQuadControlY = cy
                    result.add(PathNode.QuadTo(cx, cy, currentX, currentY))
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.RelativeReflectiveQuadTo -> {
                    val cx = if (afterQuad) 2f * currentX - lastQuadControlX else currentX
                    val cy = if (afterQuad) 2f * currentY - lastQuadControlY else currentY
                    currentX += node.dx
                    currentY += node.dy
                    lastQuadControlX = cx
                    lastQuadControlY = cy
                    result.add(PathNode.QuadTo(cx, cy, currentX, currentY))
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.CubicTo -> {
                    currentX = node.x
                    currentY = node.y
                    lastCubicControlX = node.control2X
                    lastCubicControlY = node.control2Y
                    result.add(node)
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.RelativeCubicTo -> {
                    val c1x = currentX + node.control1Dx
                    val c1y = currentY + node.control1Dy
                    val c2x = currentX + node.control2Dx
                    val c2y = currentY + node.control2Dy
                    currentX += node.dx
                    currentY += node.dy
                    lastCubicControlX = c2x
                    lastCubicControlY = c2y
                    result.add(PathNode.CubicTo(c1x, c1y, c2x, c2y, currentX, currentY))
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.ReflectiveCurveTo -> {
                    val c1x = if (afterCubic) 2f * currentX - lastCubicControlX else currentX
                    val c1y = if (afterCubic) 2f * currentY - lastCubicControlY else currentY
                    currentX = node.x
                    currentY = node.y
                    lastCubicControlX = node.control2X
                    lastCubicControlY = node.control2Y
                    result.add(PathNode.CubicTo(c1x, c1y, node.control2X, node.control2Y, currentX, currentY))
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.RelativeReflectiveCurveTo -> {
                    val c1x = if (afterCubic) 2f * currentX - lastCubicControlX else currentX
                    val c1y = if (afterCubic) 2f * currentY - lastCubicControlY else currentY
                    val c2x = currentX + node.control2Dx
                    val c2y = currentY + node.control2Dy
                    currentX += node.dx
                    currentY += node.dy
                    lastCubicControlX = c2x
                    lastCubicControlY = c2y
                    result.add(PathNode.CubicTo(c1x, c1y, c2x, c2y, currentX, currentY))
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.ArcTo -> {
                    currentX = node.x
                    currentY = node.y
                    result.add(node)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeArcTo -> {
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    result.add(
                        PathNode.ArcTo(
                            node.horizontalEllipseRadius,
                            node.verticalEllipseRadius,
                            node.rotationDegrees,
                            node.isMoreThanHalf,
                            node.isPositiveArc,
                            x,
                            y,
                        ),
                    )
                    currentX = x
                    currentY = y
                    afterCubic = false
                    afterQuad = false
                }
                PathNode.Close -> {
                    result.add(PathNode.Close)
                    currentX = startX
                    currentY = startY
                    afterCubic = false
                    afterQuad = false
                }
            }
        }
        cachedAbsoluteNodes = result
        return result
    }

    fun transformed(matrix: Matrix): Path {
        if (matrix.isIdentity) return copy()
        val absolute = toAbsoluteNodes()
        val hasArc = absolute.any { it is PathNode.ArcTo }
        if (hasArc && !matrix.isTranslationOnly) return transformedByFlatten(matrix)
        val result = Path()
        result.fillType = fillType
        absolute.forEach { node ->
            result.nodes.add(
                when (node) {
                    is PathNode.MoveTo -> matrix.map(Offset(node.x, node.y)).let { PathNode.MoveTo(it.x, it.y) }
                    is PathNode.LineTo -> matrix.map(Offset(node.x, node.y)).let { PathNode.LineTo(it.x, it.y) }
                    is PathNode.QuadTo -> {
                        val control = matrix.map(Offset(node.controlX, node.controlY))
                        val end = matrix.map(Offset(node.x, node.y))
                        PathNode.QuadTo(control.x, control.y, end.x, end.y)
                    }
                    is PathNode.CubicTo -> {
                        val control1 = matrix.map(Offset(node.control1X, node.control1Y))
                        val control2 = matrix.map(Offset(node.control2X, node.control2Y))
                        val end = matrix.map(Offset(node.x, node.y))
                        PathNode.CubicTo(
                            control1.x, control1.y,
                            control2.x, control2.y,
                            end.x, end.y,
                        )
                    }
                    is PathNode.ArcTo -> {
                        val end = matrix.map(Offset(node.x, node.y))
                        PathNode.ArcTo(
                            node.horizontalEllipseRadius,
                            node.verticalEllipseRadius,
                            node.rotationDegrees,
                            node.isMoreThanHalf,
                            node.isPositiveArc,
                            end.x,
                            end.y,
                        )
                    }
                    PathNode.Close -> PathNode.Close
                    else -> error("Unexpected absolute path node ${node::class.simpleName}")
                },
            )
        }
        return result
    }

    private fun transformedByFlatten(matrix: Matrix): Path {
        val result = Path()
        result.fillType = fillType
        flatten().forEach { points ->
            if (points.size < 4) return@forEach
            val first = matrix.map(Offset(points[0], points[1]))
            result.moveTo(first.x, first.y)
            var index = 2
            while (index < points.size) {
                val point = matrix.map(Offset(points[index], points[index + 1]))
                result.lineTo(point.x, point.y)
                index += 2
            }
            val lastIndex = points.size - 2
            if (points[0] == points[lastIndex] && points[1] == points[lastIndex + 1]) {
                result.close()
            }
        }
        return result
    }

    /**
     * Flattens the path into polylines. Each array contains `x, y` pairs and is
     * closed by repeating the first point when the source subpath was closed.
     */
    fun flatten(tolerance: Float = 0.25f): List<FloatArray> {
        cachedFlattenContours?.let { if (tolerance == cachedFlattenTolerance) return it }
        val result = ArrayList<FloatArray>()
        var current = PolylineBuilder()
        var startX = 0f
        var startY = 0f
        var currentX = 0f
        var currentY = 0f
        var hasSubpath = false
        var lastCubicX = 0f
        var lastCubicY = 0f
        var lastQuadX = 0f
        var lastQuadY = 0f
        var afterCubic = false
        var afterQuad = false

        fun flush() {
            if (current.size >= 4) result.add(current.toArray())
            current = PolylineBuilder()
        }

        fun startSubpath() {
            if (current.size == 0) {
                current.add(currentX)
                current.add(currentY)
            }
        }

        nodes.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> {
                    currentX = node.x
                    currentY = node.y
                    startX = currentX
                    startY = currentY
                    hasSubpath = true
                    flush()
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeMoveTo -> {
                    currentX += node.dx
                    currentY += node.dy
                    startX = currentX
                    startY = currentY
                    hasSubpath = true
                    flush()
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.LineTo -> {
                    startSubpath()
                    currentX = node.x
                    currentY = node.y
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeLineTo -> {
                    startSubpath()
                    currentX += node.dx
                    currentY += node.dy
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.HorizontalTo -> {
                    startSubpath()
                    currentX = node.x
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeHorizontalTo -> {
                    startSubpath()
                    currentX += node.dx
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.VerticalTo -> {
                    startSubpath()
                    currentY = node.y
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeVerticalTo -> {
                    startSubpath()
                    currentY += node.dy
                    current.add(currentX)
                    current.add(currentY)
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.QuadTo -> {
                    startSubpath()
                    flattenQuad(
                        currentX, currentY,
                        node.controlX, node.controlY,
                        node.x, node.y,
                        tolerance, 0, current,
                    )
                    lastQuadX = node.controlX
                    lastQuadY = node.controlY
                    currentX = node.x
                    currentY = node.y
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.RelativeQuadTo -> {
                    startSubpath()
                    val cx = currentX + node.controlDx
                    val cy = currentY + node.controlDy
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    flattenQuad(currentX, currentY, cx, cy, x, y, tolerance, 0, current)
                    lastQuadX = cx
                    lastQuadY = cy
                    currentX = x
                    currentY = y
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.ReflectiveQuadTo -> {
                    startSubpath()
                    val cx = if (afterQuad) 2f * currentX - lastQuadX else currentX
                    val cy = if (afterQuad) 2f * currentY - lastQuadY else currentY
                    flattenQuad(currentX, currentY, cx, cy, node.x, node.y, tolerance, 0, current)
                    lastQuadX = cx
                    lastQuadY = cy
                    currentX = node.x
                    currentY = node.y
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.RelativeReflectiveQuadTo -> {
                    startSubpath()
                    val cx = if (afterQuad) 2f * currentX - lastQuadX else currentX
                    val cy = if (afterQuad) 2f * currentY - lastQuadY else currentY
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    flattenQuad(currentX, currentY, cx, cy, x, y, tolerance, 0, current)
                    lastQuadX = cx
                    lastQuadY = cy
                    currentX = x
                    currentY = y
                    afterQuad = true
                    afterCubic = false
                }
                is PathNode.CubicTo -> {
                    startSubpath()
                    flattenCubic(
                        currentX, currentY,
                        node.control1X, node.control1Y,
                        node.control2X, node.control2Y,
                        node.x, node.y,
                        tolerance, 0, current,
                    )
                    lastCubicX = node.control2X
                    lastCubicY = node.control2Y
                    currentX = node.x
                    currentY = node.y
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.RelativeCubicTo -> {
                    startSubpath()
                    val c1x = currentX + node.control1Dx
                    val c1y = currentY + node.control1Dy
                    val c2x = currentX + node.control2Dx
                    val c2y = currentY + node.control2Dy
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    flattenCubic(currentX, currentY, c1x, c1y, c2x, c2y, x, y, tolerance, 0, current)
                    lastCubicX = c2x
                    lastCubicY = c2y
                    currentX = x
                    currentY = y
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.ReflectiveCurveTo -> {
                    startSubpath()
                    val c1x = if (afterCubic) 2f * currentX - lastCubicX else currentX
                    val c1y = if (afterCubic) 2f * currentY - lastCubicY else currentY
                    flattenCubic(
                        currentX, currentY, c1x, c1y,
                        node.control2X, node.control2Y,
                        node.x, node.y, tolerance, 0, current,
                    )
                    lastCubicX = node.control2X
                    lastCubicY = node.control2Y
                    currentX = node.x
                    currentY = node.y
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.RelativeReflectiveCurveTo -> {
                    startSubpath()
                    val c1x = if (afterCubic) 2f * currentX - lastCubicX else currentX
                    val c1y = if (afterCubic) 2f * currentY - lastCubicY else currentY
                    val c2x = currentX + node.control2Dx
                    val c2y = currentY + node.control2Dy
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    flattenCubic(currentX, currentY, c1x, c1y, c2x, c2y, x, y, tolerance, 0, current)
                    lastCubicX = c2x
                    lastCubicY = c2y
                    currentX = x
                    currentY = y
                    afterCubic = true
                    afterQuad = false
                }
                is PathNode.ArcTo -> {
                    startSubpath()
                    appendArc(
                        currentX, currentY,
                        node.horizontalEllipseRadius,
                        node.verticalEllipseRadius,
                        node.rotationDegrees,
                        node.isMoreThanHalf,
                        node.isPositiveArc,
                        node.x,
                        node.y,
                        current,
                    )
                    currentX = node.x
                    currentY = node.y
                    afterCubic = false
                    afterQuad = false
                }
                is PathNode.RelativeArcTo -> {
                    startSubpath()
                    val x = currentX + node.dx
                    val y = currentY + node.dy
                    appendArc(
                        currentX, currentY,
                        node.horizontalEllipseRadius,
                        node.verticalEllipseRadius,
                        node.rotationDegrees,
                        node.isMoreThanHalf,
                        node.isPositiveArc,
                        x,
                        y,
                        current,
                    )
                    currentX = x
                    currentY = y
                    afterCubic = false
                    afterQuad = false
                }
                PathNode.Close -> {
                    if (hasSubpath) {
                        // Repeat the first point so closed and open contours are
                        // distinguishable after flattening.
                        current.add(startX)
                        current.add(startY)
                        currentX = startX
                        currentY = startY
                        afterCubic = false
                        afterQuad = false
                    }
                    flush()
                    current.add(currentX)
                    current.add(currentY)
                    hasSubpath = true
                }
            }
        }
        flush()
        cachedFlattenTolerance = tolerance
        cachedFlattenContours = result
        return result
    }

    private fun appendArc(
        fromX: Float,
        fromY: Float,
        rx: Float,
        ry: Float,
        rotationDegrees: Float,
        largeArc: Boolean,
        sweep: Boolean,
        toX: Float,
        toY: Float,
        out: PolylineBuilder,
    ) {
        if (rx == 0f || ry == 0f || (fromX == toX && fromY == toY)) {
            out.add(toX)
            out.add(toY)
            return
        }
        val phi = rotationDegrees * PI.toFloat() / 180f
        val cosPhi = cos(phi)
        val sinPhi = sin(phi)
        var radiusX = abs(rx)
        var radiusY = abs(ry)
        val dx = (fromX - toX) / 2f
        val dy = (fromY - toY) / 2f
        val x1 = cosPhi * dx + sinPhi * dy
        val y1 = -sinPhi * dx + cosPhi * dy
        val lambda = x1 * x1 / (radiusX * radiusX) + y1 * y1 / (radiusY * radiusY)
        if (lambda > 1f) {
            val scale = sqrt(lambda)
            radiusX *= scale
            radiusY *= scale
        }
        val numerator = max(
            0f,
            radiusX * radiusX * radiusY * radiusY -
                radiusX * radiusX * y1 * y1 -
                radiusY * radiusY * x1 * x1,
        )
        val denominator = radiusX * radiusX * y1 * y1 + radiusY * radiusY * x1 * x1
        val coefficient = if (denominator == 0f) 0f else
            (if (largeArc == sweep) -1f else 1f) * sqrt(numerator / denominator)
        val cx1 = coefficient * radiusX * y1 / radiusY
        val cy1 = coefficient * -radiusY * x1 / radiusX
        val centerX = cosPhi * cx1 - sinPhi * cy1 + (fromX + toX) / 2f
        val centerY = sinPhi * cx1 + cosPhi * cy1 + (fromY + toY) / 2f
        val ux = (x1 - cx1) / radiusX
        val uy = (y1 - cy1) / radiusY
        val vx = (-x1 - cx1) / radiusX
        val vy = (-y1 - cy1) / radiusY
        var startAngle = atan2(uy, ux)
        var delta = atan2(ux * vy - uy * vx, ux * vx + uy * vy)
        if (!sweep && delta > 0f) delta -= 2f * PI.toFloat()
        if (sweep && delta < 0f) delta += 2f * PI.toFloat()
        val steps = max(2, ceil(abs(delta) / (PI.toFloat() / 32f)).toInt())
        for (index in 1..steps) {
            val angle = startAngle + delta * index / steps
            val cosAngle = cos(angle)
            val sinAngle = sin(angle)
            out.add(centerX + cosPhi * radiusX * cosAngle - sinPhi * radiusY * sinAngle)
            out.add(centerY + sinPhi * radiusX * cosAngle + cosPhi * radiusY * sinAngle)
        }
    }

    private fun flattenQuad(
        x0: Float,
        y0: Float,
        cx: Float,
        cy: Float,
        x1: Float,
        y1: Float,
        tolerance: Float,
        depth: Int,
        out: PolylineBuilder,
    ) {
        if (depth >= 10 || quadFlatness(x0, y0, cx, cy, x1, y1) <= tolerance) {
            out.add(x1)
            out.add(y1)
            return
        }
        val x01 = (x0 + cx) * 0.5f
        val y01 = (y0 + cy) * 0.5f
        val x12 = (cx + x1) * 0.5f
        val y12 = (cy + y1) * 0.5f
        val cx2 = (x01 + x12) * 0.5f
        val cy2 = (y01 + y12) * 0.5f
        flattenQuad(x0, y0, x01, y01, cx2, cy2, tolerance, depth + 1, out)
        flattenQuad(cx2, cy2, x12, y12, x1, y1, tolerance, depth + 1, out)
    }

    private fun flattenCubic(
        x0: Float,
        y0: Float,
        c1x: Float,
        c1y: Float,
        c2x: Float,
        c2y: Float,
        x1: Float,
        y1: Float,
        tolerance: Float,
        depth: Int,
        out: PolylineBuilder,
    ) {
        if (depth >= 10 || cubicFlatness(x0, y0, c1x, c1y, c2x, c2y, x1, y1) <= tolerance) {
            out.add(x1)
            out.add(y1)
            return
        }
        val x01 = (x0 + c1x) * 0.5f
        val y01 = (y0 + c1y) * 0.5f
        val x12 = (c1x + c2x) * 0.5f
        val y12 = (c1y + c2y) * 0.5f
        val x23 = (c2x + x1) * 0.5f
        val y23 = (c2y + y1) * 0.5f
        val x012 = (x01 + x12) * 0.5f
        val y012 = (y01 + y12) * 0.5f
        val x123 = (x12 + x23) * 0.5f
        val y123 = (y12 + y23) * 0.5f
        val xm = (x012 + x123) * 0.5f
        val ym = (y012 + y123) * 0.5f
        flattenCubic(x0, y0, x01, y01, x012, y012, xm, ym, tolerance, depth + 1, out)
        flattenCubic(xm, ym, x123, y123, x23, y23, x1, y1, tolerance, depth + 1, out)
    }

    private fun quadFlatness(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float): Float {
        val dx = x1 - x0
        val dy = y1 - y0
        val length = sqrt(dx * dx + dy * dy)
        if (length == 0f) return abs(cy - y0)
        return abs((cx - x0) * dy - (cy - y0) * dx) / length
    }

    private fun cubicFlatness(
        x0: Float,
        y0: Float,
        c1x: Float,
        c1y: Float,
        c2x: Float,
        c2y: Float,
        x1: Float,
        y1: Float,
    ): Float = quadFlatness(x0, y0, c1x, c1y, x1, y1) + quadFlatness(x0, y0, c2x, c2y, x1, y1)

    private class PolylineBuilder {

        private var values = FloatArray(16)

        var size = 0
            private set

        fun add(value: Float) {
            if (size == values.size) values = values.copyOf(values.size * 2)
            values[size++] = value
        }

        fun clear() {
            size = 0
        }

        fun toArray(): FloatArray = values.copyOf(size)
    }
}
