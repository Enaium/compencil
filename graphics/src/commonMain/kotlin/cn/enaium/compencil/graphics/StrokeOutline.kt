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

import cn.enaium.compencil.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Converts a stroked path into a fillable outline.
 *
 * The outline is expressed as positive-winding subpaths and is filled with
 * [PathFillType.NonZero], so overlapping segments do not cancel. It is shared by
 * the native vector painter and the clipped-vector fallback.
 */
fun Path.strokeOutline(stroke: Stroke): Path {
    if (stroke.width <= 0f || isEmpty) return Path()
    val result = Path()
    result.fillType = PathFillType.NonZero
    val contours = flatten()
    val dash = resolveDash(stroke.pathEffect)
    val effective = resolveStroke(stroke)
    if (dash != null) {
        for (contour in contours) {
            val closed = contour.size >= 6 && contour[0] == contour[contour.size - 2] &&
                contour[1] == contour[contour.size - 1]
            for (dashed in dashContour(contour, closed, dash)) {
                addOpenStroke(dashed, effective, result)
            }
        }
        return result
    }
    for (contour in contours) addContourStroke(contour, effective, result)
    return result
}

private fun resolveDash(effect: PathEffect?): PathEffect.Dash? = when (effect) {
    is PathEffect.Dash -> effect
    is PathEffect.Chain -> resolveDash(effect.outer) ?: resolveDash(effect.inner)
    else -> null
}

private fun resolveStroke(stroke: Stroke): Stroke = when (val effect = stroke.pathEffect) {
    is PathEffect.Corner -> stroke.copy(join = StrokeJoin.Round)
    is PathEffect.Chain -> resolveStroke(stroke.copy(pathEffect = effect.inner))
        .copy(pathEffect = resolveDash(effect.outer) ?: resolveDash(effect.inner))
    else -> stroke
}

/** Returns a path whose contours are limited to the requested normalized trim range. */
fun Path.trimPath(start: Float, end: Float, offset: Float = 0f): Path {
    val from = start.coerceIn(0f, 1f)
    val to = end.coerceIn(0f, 1f)
    if (from == 0f && to == 1f && offset == 0f) return this
    val result = Path()
    result.fillType = fillType
    for (contour in flatten()) {
        val closed = contour.size >= 6 && contour[0] == contour[contour.size - 2] &&
            contour[1] == contour[contour.size - 1]
        for (trimmed in trimContour(contour, closed, from, to, offset)) {
            if (trimmed.size < 4) continue
            result.moveTo(trimmed[0], trimmed[1])
            var index = 2
            while (index < trimmed.size) {
                result.lineTo(trimmed[index], trimmed[index + 1])
                index += 2
            }
            if (closed && from == 0f && to == 1f) result.close()
        }
    }
    return result
}

private fun addContourStroke(contour: FloatArray, stroke: Stroke, out: Path) {
    if (contour.size < 4) return
    val closed = contour[0] == contour[contour.size - 2] && contour[1] == contour[contour.size - 1]
    val count = if (closed) contour.size / 2 - 1 else contour.size / 2
    if (count < 2) return
    val points = ArrayList<Offset>(count)
    for (index in 0 until count) points.add(Offset(contour[index * 2], contour[index * 2 + 1]))
    val half = stroke.width / 2f
    val segmentCount = if (closed) count else count - 1
    val directions = ArrayList<Offset>(segmentCount)
    for (index in 0 until segmentCount) {
        val a = points[index]
        val b = points[(index + 1) % count]
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = hypot(dx, dy)
        if (length <= 0.0001f) {
            directions.add(Offset(0f, 0f))
            continue
        }
        val nx = -dy / length * half
        val ny = dx / length * half
        val ux = dx / length
        val uy = dy / length
        directions.add(Offset(ux, uy))
        addPolygon(
            floatArrayOf(
                a.x + nx, a.y + ny,
                b.x + nx, b.y + ny,
                b.x - nx, b.y - ny,
                a.x - nx, a.y - ny,
            ),
            out,
        )
    }
    val jointCount = if (closed) count else count - 2
    for (joint in 0 until jointCount) {
        val vertex = if (closed) joint else joint + 1
        val d1 = directions[if (joint == 0) segmentCount - 1 else joint - 1]
        val d2 = directions[joint % segmentCount]
        addJoin(points[vertex], d1, d2, half, stroke, out)
    }
    if (!closed) {
        addCap(points.first(), directions.first(), -1f, half, stroke.cap, out)
        addCap(points.last(), directions.last(), 1f, half, stroke.cap, out)
    }
}

private fun addOpenStroke(contour: FloatArray, stroke: Stroke, out: Path) {
    if (contour.size < 4) return
    val points = ArrayList<Offset>(contour.size / 2)
    var index = 0
    while (index < contour.size) {
        points.add(Offset(contour[index], contour[index + 1]))
        index += 2
    }
    if (points.size < 2) return
    val half = stroke.width / 2f
    val directions = ArrayList<Offset>(points.size - 1)
    for (index in 0 until points.size - 1) {
        val a = points[index]
        val b = points[index + 1]
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = hypot(dx, dy)
        if (length <= 0.0001f) {
            directions.add(Offset(0f, 0f))
            continue
        }
        val nx = -dy / length * half
        val ny = dx / length * half
        directions.add(Offset(dx / length, dy / length))
        addPolygon(
            floatArrayOf(
                a.x + nx, a.y + ny,
                b.x + nx, b.y + ny,
                b.x - nx, b.y - ny,
                a.x - nx, a.y - ny,
            ),
            out,
        )
    }
    for (joint in 1 until points.size - 1) {
        addJoin(points[joint], directions[joint - 1], directions[joint], half, stroke, out)
    }
    addCap(points.first(), directions.first(), -1f, half, stroke.cap, out)
    addCap(points.last(), directions.last(), 1f, half, stroke.cap, out)
}

private fun addJoin(
    point: Offset,
    d1: Offset,
    d2: Offset,
    half: Float,
    stroke: Stroke,
    out: Path,
) {
    if ((d1.x == 0f && d1.y == 0f) || (d2.x == 0f && d2.y == 0f)) return
    val cross = d1.x * d2.y - d1.y * d2.x
    if (abs(cross) <= 0.0001f) return
    val right = cross > 0f
    val n1 = if (right) Offset(d1.y, -d1.x) else Offset(-d1.y, d1.x)
    val n2 = if (right) Offset(d2.y, -d2.x) else Offset(-d2.y, d2.x)
    val p1 = Offset(point.x + n1.x * half, point.y + n1.y * half)
    val p2 = Offset(point.x + n2.x * half, point.y + n2.y * half)
    when (stroke.join) {
        StrokeJoin.Round -> addCircle(point, half, out)
        StrokeJoin.Bevel -> addPolygon(
            floatArrayOf(point.x, point.y, p1.x, p1.y, p2.x, p2.y),
            out,
        )
        StrokeJoin.Miter -> {
            val denominator = d1.x * d2.y - d1.y * d2.x
            if (abs(denominator) <= 0.0001f) {
                addPolygon(floatArrayOf(point.x, point.y, p1.x, p1.y, p2.x, p2.y), out)
                return
            }
            val diffX = p2.x - p1.x
            val diffY = p2.y - p1.y
            val t = (diffX * d2.y - diffY * d2.x) / denominator
            val miter = Offset(p1.x + d1.x * t, p1.y + d1.y * t)
            val distance = hypot(miter.x - point.x, miter.y - point.y)
            if (distance <= stroke.miter * half) {
                addPolygon(
                    floatArrayOf(point.x, point.y, p1.x, p1.y, miter.x, miter.y, p2.x, p2.y),
                    out,
                )
            } else {
                addPolygon(floatArrayOf(point.x, point.y, p1.x, p1.y, p2.x, p2.y), out)
            }
        }
    }
}

private fun addCap(
    point: Offset,
    direction: Offset,
    sign: Float,
    half: Float,
    cap: StrokeCap,
    out: Path,
) {
    val length = hypot(direction.x, direction.y)
    if (length == 0f) return
    val ux = direction.x / length * sign
    val uy = direction.y / length * sign
    val nx = -uy * half
    val ny = ux * half
    when (cap) {
        StrokeCap.Butt -> Unit
        StrokeCap.Round -> addCircle(point, half, out)
        StrokeCap.Square -> {
            val end = Offset(point.x + ux * half, point.y + uy * half)
            addPolygon(
                floatArrayOf(
                    point.x + nx, point.y + ny,
                    end.x + nx, end.y + ny,
                    end.x - nx, end.y - ny,
                    point.x - nx, point.y - ny,
                ),
                out,
            )
        }
    }
}

private fun addCircle(center: Offset, radius: Float, out: Path) {
    val steps = max(8, ceil(radius * 4f).toInt())
    val points = FloatArray(steps * 2)
    for (index in 0 until steps) {
        val angle = index * 2.0 * PI / steps
        points[index * 2] = center.x + (radius * cos(angle)).toFloat()
        points[index * 2 + 1] = center.y + (radius * sin(angle)).toFloat()
    }
    addPolygon(points, out)
}

private fun addPolygon(points: FloatArray, out: Path) {
    if (points.size < 6) return
    var area = 0f
    var index = 0
    val count = points.size / 2
    while (index < count) {
        val next = (index + 1) % count
        area += points[index * 2] * points[next * 2 + 1] - points[next * 2] * points[index * 2 + 1]
        index++
    }
    val ordered = if (area < 0f) {
        val reversed = FloatArray(points.size)
        for (i in 0 until count) {
            reversed[i * 2] = points[(count - 1 - i) * 2]
            reversed[i * 2 + 1] = points[(count - 1 - i) * 2 + 1]
        }
        reversed
    } else {
        points
    }
    out.moveTo(ordered[0], ordered[1])
    index = 1
    while (index < count) {
        out.lineTo(ordered[index * 2], ordered[index * 2 + 1])
        index++
    }
    out.close()
}

private fun dashContour(contour: FloatArray, closed: Boolean, effect: PathEffect.Dash): List<FloatArray> {
    val points = ArrayList<Offset>(contour.size / 2)
    var index = 0
    while (index < contour.size) {
        points.add(Offset(contour[index], contour[index + 1]))
        index += 2
    }
    if (closed && points.isNotEmpty()) points.add(points.first())
    if (points.size < 2) return emptyList()
    val intervals = effect.intervals
    val period = intervals.sum()
    if (period <= 0f) return listOf(contour)
    var pattern = 0
    var remaining = intervals[0]
    var phase = ((effect.phase % period) + period) % period
    while (phase > 0f) {
        val take = min(phase, remaining)
        remaining -= take
        phase -= take
        if (remaining <= 0.0001f) {
            pattern = (pattern + 1) % intervals.size
            remaining = intervals[pattern]
        }
    }
    var drawing = pattern % 2 == 0
    val result = ArrayList<FloatArray>()
    var current = ArrayList<Float>()
    if (drawing) {
        current.add(points.first().x)
        current.add(points.first().y)
    }
    for (segment in 0 until points.size - 1) {
        val a = points[segment]
        val b = points[segment + 1]
        var dx = b.x - a.x
        var dy = b.y - a.y
        var length = hypot(dx, dy)
        if (length <= 0.0001f) continue
        dx /= length
        dy /= length
        var travelled = 0f
        while (length > 0.0001f) {
            val piece = min(length, remaining)
            val start = Offset(a.x + dx * travelled, a.y + dy * travelled)
            val end = Offset(start.x + dx * piece, start.y + dy * piece)
            if (drawing) {
                if (current.isEmpty()) {
                    current.add(start.x)
                    current.add(start.y)
                }
                current.add(end.x)
                current.add(end.y)
            }
            travelled += piece
            length -= piece
            remaining -= piece
            if (remaining <= 0.0001f) {
                if (drawing && current.size >= 4) {
                    result.add(current.toFloatArray())
                    current = ArrayList()
                }
                pattern = (pattern + 1) % intervals.size
                remaining = intervals[pattern]
                drawing = pattern % 2 == 0
                if (drawing) {
                    current.add(end.x)
                    current.add(end.y)
                }
            }
        }
    }
    if (drawing && current.size >= 4) result.add(current.toFloatArray())
    return result
}

private fun trimContour(
    contour: FloatArray,
    closed: Boolean,
    start: Float,
    end: Float,
    offset: Float,
): List<FloatArray> {
    val points = ArrayList<Offset>(contour.size / 2)
    var index = 0
    while (index < contour.size) {
        points.add(Offset(contour[index], contour[index + 1]))
        index += 2
    }
    if (closed && points.isNotEmpty() && points.first() == points.last()) points.removeAt(points.lastIndex)
    if (points.size < 2) return emptyList()
    if (closed) points.add(points.first())
    val lengths = ArrayList<Float>(points.size - 1)
    var total = 0f
    for (i in 0 until points.size - 1) {
        val length = hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
        lengths.add(length)
        total += length
    }
    if (total <= 0f) return emptyList()
    val from = (start + offset).mod(1f)
    var to = (end + offset).mod(1f)
    if (end == 1f && offset == 0f) to = 1f
    val ranges = if (from <= to || (!closed && start <= end)) {
        listOf(from to to)
    } else {
        listOf(from to 1f, 0f to to)
    }
    val result = ArrayList<FloatArray>()
    for ((rangeStart, rangeEnd) in ranges) {
        if (rangeEnd <= rangeStart) continue
        val resultPoints = ArrayList<Float>()
        var distance = 0f
        for (i in 0 until points.size - 1) {
            val segmentStart = distance
            val segmentEnd = distance + lengths[i]
            val cutStart = max(rangeStart * total, segmentStart)
            val cutEnd = min(rangeEnd * total, segmentEnd)
            if (cutEnd > cutStart) {
                val a = points[i]
                val b = points[i + 1]
                val segmentLength = lengths[i]
                val u0 = if (segmentLength == 0f) 0f else (cutStart - segmentStart) / segmentLength
                val u1 = if (segmentLength == 0f) 0f else (cutEnd - segmentStart) / segmentLength
                val p0 = Offset(a.x + (b.x - a.x) * u0, a.y + (b.y - a.y) * u0)
                val p1 = Offset(a.x + (b.x - a.x) * u1, a.y + (b.y - a.y) * u1)
                if (resultPoints.isEmpty() || resultPoints[resultPoints.size - 2] != p0.x ||
                    resultPoints[resultPoints.size - 1] != p0.y
                ) {
                    resultPoints.add(p0.x)
                    resultPoints.add(p0.y)
                }
                resultPoints.add(p1.x)
                resultPoints.add(p1.y)
            }
            distance = segmentEnd
        }
        if (resultPoints.size >= 4) result.add(resultPoints.toFloatArray())
    }
    return result
}

private fun Float.mod(divisor: Float): Float {
    val result = this % divisor
    return if (result < 0f) result + divisor else result
}
