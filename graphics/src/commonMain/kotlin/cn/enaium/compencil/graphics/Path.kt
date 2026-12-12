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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class PathFillType {
    NonZero,
    EvenOdd,
}

sealed interface PathNode {

    data class MoveTo(val x: Float, val y: Float) : PathNode

    data class LineTo(val x: Float, val y: Float) : PathNode

    data class QuadTo(
        val controlX: Float,
        val controlY: Float,
        val x: Float,
        val y: Float,
    ) : PathNode

    data class CubicTo(
        val control1X: Float,
        val control1Y: Float,
        val control2X: Float,
        val control2Y: Float,
        val x: Float,
        val y: Float,
    ) : PathNode

    data object Close : PathNode
}

/**
 * A mutable path builder. Paths referenced by a display list must not be
 * modified after they are recorded; use [copy] to derive a new path.
 */
class Path {

    private val nodes = ArrayList<PathNode>()

    var fillType: PathFillType = PathFillType.NonZero

    val isEmpty: Boolean get() = nodes.isEmpty()

    fun moveTo(x: Float, y: Float): Path = apply { nodes.add(PathNode.MoveTo(x, y)) }

    fun lineTo(x: Float, y: Float): Path = apply { nodes.add(PathNode.LineTo(x, y)) }

    fun quadTo(controlX: Float, controlY: Float, x: Float, y: Float): Path = apply {
        nodes.add(PathNode.QuadTo(controlX, controlY, x, y))
    }

    fun cubicTo(
        control1X: Float,
        control1Y: Float,
        control2X: Float,
        control2Y: Float,
        x: Float,
        y: Float,
    ): Path = apply {
        nodes.add(PathNode.CubicTo(control1X, control1Y, control2X, control2Y, x, y))
    }

    fun close(): Path = apply { nodes.add(PathNode.Close) }

    fun reset(): Path = apply { nodes.clear() }

    fun copy(): Path = Path().also {
        it.nodes.addAll(nodes)
        it.fillType = fillType
    }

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

    fun bounds(): Rect {
        if (nodes.isEmpty()) return Rect.Zero
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        fun include(x: Float, y: Float) {
            minX = min(minX, x)
            minY = min(minY, y)
            maxX = max(maxX, x)
            maxY = max(maxY, y)
        }
        nodes.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> include(node.x, node.y)
                is PathNode.LineTo -> include(node.x, node.y)
                is PathNode.QuadTo -> {
                    include(node.controlX, node.controlY)
                    include(node.x, node.y)
                }
                is PathNode.CubicTo -> {
                    include(node.control1X, node.control1Y)
                    include(node.control2X, node.control2Y)
                    include(node.x, node.y)
                }
                PathNode.Close -> Unit
            }
        }
        return Rect(minX, minY, maxX, maxY)
    }

    fun transformed(matrix: Matrix): Path {
        val result = Path()
        result.fillType = fillType
        nodes.forEach { node ->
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
                    PathNode.Close -> PathNode.Close
                },
            )
        }
        return result
    }

    /**
     * Flattens the path into polylines. Each array contains `x, y` pairs and is
     * closed by repeating the first point when the source subpath was closed.
     */
    fun flatten(tolerance: Float = 0.25f): List<FloatArray> {
        val result = ArrayList<FloatArray>()
        val current = FloatArrayBuilder()
        var startX = 0f
        var startY = 0f
        var lastX = 0f
        var lastY = 0f
        var hasStart = false
        var closed = false

        fun flush() {
            if (current.size >= 4) result.add(current.toArray())
            current.clear()
        }

        fun ensureStart() {
            if (!hasStart) {
                hasStart = true
                startX = lastX
                startY = lastY
                current.add(startX)
                current.add(startY)
            }
        }

        nodes.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> {
                    flush()
                    hasStart = true
                    closed = false
                    startX = node.x
                    startY = node.y
                    lastX = node.x
                    lastY = node.y
                    current.add(node.x)
                    current.add(node.y)
                }
                is PathNode.LineTo -> {
                    ensureStart()
                    current.add(node.x)
                    current.add(node.y)
                    lastX = node.x
                    lastY = node.y
                }
                is PathNode.QuadTo -> {
                    ensureStart()
                    flattenQuad(
                        lastX, lastY,
                        node.controlX, node.controlY,
                        node.x, node.y,
                        tolerance, 0, current,
                    )
                    lastX = node.x
                    lastY = node.y
                }
                is PathNode.CubicTo -> {
                    ensureStart()
                    flattenCubic(
                        lastX, lastY,
                        node.control1X, node.control1Y,
                        node.control2X, node.control2Y,
                        node.x, node.y,
                        tolerance, 0, current,
                    )
                    lastX = node.x
                    lastY = node.y
                }
                PathNode.Close -> {
                    if (hasStart && current.size >= 4) {
                        if (lastX != startX || lastY != startY) {
                            current.add(startX)
                            current.add(startY)
                        }
                        closed = true
                        flush()
                        lastX = startX
                        lastY = startY
                        hasStart = true
                        current.add(startX)
                        current.add(startY)
                    }
                }
            }
        }
        flush()
        return result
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
        out: FloatArrayBuilder,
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
        out: FloatArrayBuilder,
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
        val length = kotlin.math.sqrt(dx * dx + dy * dy)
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

    private class FloatArrayBuilder {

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
