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

import cn.enaium.compencil.geometry.Rect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Fill boolean operation used by [Path.op]. */
enum class PathOperation {
    Difference,
    Intersect,
    Union,
    Xor,
    ReverseDifference,
}

/**
 * Computes a fill boolean by splitting the flattened geometry into horizontal
 * slabs. Intersections between edges are slab boundaries, so each slab has a
 * constant set of crossing edges and is emitted as one or more trapezoids.
 * The result is a NonZero path in the original coordinate space.
 */
internal object PathBoolean {

    private const val EPSILON = 1e-4f

    fun combine(first: Path, second: Path, operation: PathOperation): Path {
        val edges = ArrayList<Edge>()
        addEdges(first, 0, edges)
        addEdges(second, 1, edges)
        if (edges.isEmpty()) return Path()
        val bounds = edgeBounds(edges)
        val epsilon = max(EPSILON, max(bounds.width, bounds.height) * 1e-5f)
        val events = yEvents(edges, epsilon)
        if (events.size < 2) return Path()
        val result = Path()
        result.fillType = PathFillType.NonZero

        for (index in 0 until events.size - 1) {
            val y0 = events[index]
            val y1 = events[index + 1]
            if (y1 - y0 <= epsilon) continue
            val mid = (y0 + y1) * 0.5f
            val crossings = crossingsAt(edges, mid)
            if (crossings.isEmpty()) continue
            val groups = groupCrossings(crossings, epsilon)
            var winding0 = 0
            var winding1 = 0
            var parity0 = false
            var parity1 = false
            var open = false
            var left: Edge? = null
            var previousX = groups.first().x
            for (group in groups) {
                val before0 = first.fillType == PathFillType.EvenOdd && parity0 ||
                    first.fillType == PathFillType.NonZero && winding0 != 0
                val before1 = second.fillType == PathFillType.EvenOdd && parity1 ||
                    second.fillType == PathFillType.NonZero && winding1 != 0
                var delta0 = 0
                var delta1 = 0
                var count0 = 0
                var count1 = 0
                for (crossing in group.entries) {
                    if (crossing.path == 0) {
                        delta0 += crossing.delta
                        count0++
                    } else {
                        delta1 += crossing.delta
                        count1++
                    }
                }
                winding0 += delta0
                winding1 += delta1
                parity0 = parity0 xor (count0 % 2 != 0)
                parity1 = parity1 xor (count1 % 2 != 0)
                val after0 = first.fillType == PathFillType.EvenOdd && parity0 ||
                    first.fillType == PathFillType.NonZero && winding0 != 0
                val after1 = second.fillType == PathFillType.EvenOdd && parity1 ||
                    second.fillType == PathFillType.NonZero && winding1 != 0
                val before = evaluate(before0, before1, operation)
                val after = evaluate(after0, after1, operation)
                if (!before && after) {
                    left = entryEdge(group, before0, before1)
                    open = left != null
                    previousX = group.x
                } else if (before && !after) {
                    val right = exitEdge(group, after0, after1)
                    if (open && left != null && right != null && group.x > previousX) {
                        addTrapezoid(result, left, right, y0, y1, bounds, epsilon)
                    }
                    open = false
                    left = null
                }
                if (after && left == null) {
                    // A numerically ambiguous transition: keep the region
                    // filled from the nearest edge rather than dropping a slab.
                    left = group.entries.firstOrNull()?.edge
                    open = left != null
                    previousX = group.x
                }
            }
        }
        return result
    }

    private fun addTrapezoid(
        result: Path,
        left: Edge,
        right: Edge,
        y0: Float,
        y1: Float,
        bounds: Rect,
        epsilon: Float,
    ) {
        val left0 = left.xAt(y0)
        val right0 = right.xAt(y0)
        val left1 = left.xAt(y1)
        val right1 = right.xAt(y1)
        val minX = bounds.left - epsilon
        val maxX = bounds.right + epsilon
        if (right0 - left0 <= epsilon || right1 - left1 <= epsilon) return
        result.moveTo(left0.coerceIn(minX, maxX), y0)
        result.lineTo(right0.coerceIn(minX, maxX), y0)
        result.lineTo(right1.coerceIn(minX, maxX), y1)
        result.lineTo(left1.coerceIn(minX, maxX), y1)
        result.close()
    }

    private fun evaluate(first: Boolean, second: Boolean, operation: PathOperation): Boolean = when (operation) {
        PathOperation.Difference -> first && !second
        PathOperation.Intersect -> first && second
        PathOperation.Union -> first || second
        PathOperation.Xor -> first != second
        PathOperation.ReverseDifference -> second && !first
    }

    private fun entryEdge(group: CrossingGroup, before0: Boolean, before1: Boolean): Edge? {
        for (crossing in group.entries) {
            val path = crossing.path
            if (path == 0 && !before0) return crossing.edge
            if (path == 1 && !before1) return crossing.edge
        }
        return group.entries.firstOrNull()?.edge
    }

    private fun exitEdge(group: CrossingGroup, after0: Boolean, after1: Boolean): Edge? {
        for (crossing in group.entries) {
            val path = crossing.path
            if (path == 0 && !after0) return crossing.edge
            if (path == 1 && !after1) return crossing.edge
        }
        return group.entries.firstOrNull()?.edge
    }

    private fun crossingsAt(edges: List<Edge>, y: Float): List<Crossing> = buildList {
        for (edge in edges) {
            if (y <= edge.yMin || y >= edge.yMax) continue
            add(Crossing(edge.xAt(y), edge, edge.delta, edge.path))
        }
    }

    private fun groupCrossings(crossings: List<Crossing>, epsilon: Float): List<CrossingGroup> {
        val sorted = crossings.sortedBy { it.x }
        val groups = ArrayList<CrossingGroup>()
        var index = 0
        while (index < sorted.size) {
            val start = sorted[index].x
            val entries = ArrayList<Crossing>()
            while (index < sorted.size && abs(sorted[index].x - start) <= epsilon) {
                entries.add(sorted[index++])
            }
            groups.add(CrossingGroup(start, entries))
        }
        return groups
    }

    private fun yEvents(edges: List<Edge>, epsilon: Float): List<Float> {
        val values = ArrayList<Float>(edges.size * 2)
        for (edge in edges) {
            values.add(edge.y0)
            values.add(edge.y1)
        }
        for (i in edges.indices) {
            val a = edges[i]
            for (j in i + 1 until edges.size) {
                val b = edges[j]
                if (max(a.x0, a.x1) < min(b.x0, b.x1) || max(b.x0, b.x1) < min(a.x0, a.x1) ||
                    max(a.y0, a.y1) < min(b.y0, b.y1) || max(b.y0, b.y1) < min(a.y0, a.y1)
                ) continue
                val intersection = intersectionY(a, b) ?: continue
                if (intersection > min(a.y0, a.y1) - epsilon && intersection < max(a.y0, a.y1) + epsilon &&
                    intersection > min(b.y0, b.y1) - epsilon && intersection < max(b.y0, b.y1) + epsilon
                ) values.add(intersection)
            }
        }
        values.sort()
        val result = ArrayList<Float>(values.size)
        for (value in values) {
            if (result.isEmpty() || value - result.last() > epsilon) result.add(value)
        }
        return result
    }

    private fun intersectionY(first: Edge, second: Edge): Float? {
        val dx1 = first.x1 - first.x0
        val dy1 = first.y1 - first.y0
        val dx2 = second.x1 - second.x0
        val dy2 = second.y1 - second.y0
        val denominator = dx1 * dy2 - dy1 * dx2
        if (abs(denominator) < 1e-8f) return null
        val t = ((second.x0 - first.x0) * dy2 - (second.y0 - first.y0) * dx2) / denominator
        val u = ((second.x0 - first.x0) * dy1 - (second.y0 - first.y0) * dx1) / denominator
        if (t < 0f || t > 1f || u < 0f || u > 1f) return null
        return first.y0 + dy1 * t
    }

    private fun addEdges(path: Path, pathIndex: Int, out: ArrayList<Edge>) {
        for (contour in path.flatten(0.25f)) {
            if (contour.size < 4) continue
            val closed = contour[0] == contour[contour.size - 2] &&
                contour[1] == contour[contour.size - 1]
            val points = if (closed) contour.size / 2 - 1 else contour.size / 2
            if (points < 2) continue
            for (index in 0 until points) {
                val next = (index + 1) % points
                val x0 = contour[index * 2]
                val y0 = contour[index * 2 + 1]
                val x1 = contour[next * 2]
                val y1 = contour[next * 2 + 1]
                if (abs(y1 - y0) < EPSILON) continue
                out.add(Edge(x0, y0, x1, y1, pathIndex))
            }
        }
    }

    private fun edgeBounds(edges: List<Edge>): Rect {
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        for (edge in edges) {
            left = min(left, min(edge.x0, edge.x1))
            right = max(right, max(edge.x0, edge.x1))
            top = min(top, min(edge.y0, edge.y1))
            bottom = max(bottom, max(edge.y0, edge.y1))
        }
        return Rect(left, top, right, bottom)
    }

    private data class Edge(
        val x0: Float,
        val y0: Float,
        val x1: Float,
        val y1: Float,
        val path: Int,
    ) {
        val yMin = min(y0, y1)
        val yMax = max(y0, y1)
        val delta = if (y1 > y0) 1 else -1

        fun xAt(y: Float): Float {
            if (abs(y1 - y0) < EPSILON) return x0
            return x0 + (x1 - x0) * (y - y0) / (y1 - y0)
        }
    }

    private data class Crossing(val x: Float, val edge: Edge, val delta: Int, val path: Int)

    private data class CrossingGroup(val x: Float, val entries: List<Crossing>)
}
