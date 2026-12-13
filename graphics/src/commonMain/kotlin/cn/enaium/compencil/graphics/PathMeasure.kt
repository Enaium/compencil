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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Measures one flattened contour of a [Path] and extracts polyline segments.
 *
 * The implementation follows the Compose/Skia contract: [length] and
 * [getSegment] describe the current contour, and [nextContour] advances to the
 * next subpath. Curves are flattened before measurement.
 */
class PathMeasure {

    private var contours: List<FloatArray> = emptyList()

    private var contourLengths: FloatArray = FloatArray(0)

    private var contourIndex = 0

    val length: Float
        get() = contourLengths.getOrElse(contourIndex) { 0f }

    /** Sets the path to measure. Returns false when it has no measurable contour. */
    fun setPath(path: Path?, forceClosed: Boolean): Boolean {
        if (path == null) {
            reset()
            return false
        }
        val flattened = ArrayList<FloatArray>()
        for (contour in path.flatten(0.1f)) {
            if (contour.size < 4) continue
            val closed = contour[0] == contour[contour.size - 2] && contour[1] == contour[contour.size - 1]
            flattened.add(if (forceClosed && !closed) close(contour) else contour)
        }
        contours = flattened
        contourLengths = FloatArray(contours.size) { index -> measureLength(contours[index]) }
        contourIndex = 0
        return contours.isNotEmpty()
    }

    fun nextContour(): Boolean {
        if (contourIndex + 1 >= contours.size) return false
        contourIndex++
        return true
    }

    fun getPosition(distance: Float): Offset {
        val contour = current() ?: return Offset.Zero
        return pointAt(contour, distance.coerceIn(0f, length))
    }

    fun getTangent(distance: Float): Offset {
        val contour = current() ?: return Offset(1f, 0f)
        return tangentAt(contour, distance.coerceIn(0f, length))
    }

    /**
     * Appends the current contour between [startDistance] and [stopDistance]
     * to [destination].
     */
    fun getSegment(
        startDistance: Float,
        stopDistance: Float,
        destination: Path,
        startWithMoveTo: Boolean = true,
    ): Boolean {
        val contour = current() ?: return false
        val start = startDistance.coerceIn(0f, length)
        val stop = stopDistance.coerceIn(0f, length)
        if (stop <= start) return false

        var distance = 0f
        var added = false
        var index = 0
        while (index < contour.size - 2) {
            val ax = contour[index]
            val ay = contour[index + 1]
            val bx = contour[index + 2]
            val by = contour[index + 3]
            val segmentLength = hypot(bx - ax, by - ay)
            if (segmentLength > 0f) {
                val segmentStart = distance
                val segmentEnd = distance + segmentLength
                val from = max(start, segmentStart)
                val to = min(stop, segmentEnd)
                if (to > from) {
                    val u0 = (from - segmentStart) / segmentLength
                    val u1 = (to - segmentStart) / segmentLength
                    val x0 = ax + (bx - ax) * u0
                    val y0 = ay + (by - ay) * u0
                    val x1 = ax + (bx - ax) * u1
                    val y1 = ay + (by - ay) * u1
                    if (!added) {
                        if (startWithMoveTo || destination.isEmpty) destination.moveTo(x0, y0)
                        else destination.lineTo(x0, y0)
                        added = true
                    } else {
                        destination.lineTo(x0, y0)
                    }
                    destination.lineTo(x1, y1)
                }
                distance = segmentEnd
            }
            index += 2
        }
        return added
    }

    private fun reset() {
        contours = emptyList()
        contourLengths = FloatArray(0)
        contourIndex = 0
    }

    private fun current(): FloatArray? = contours.getOrNull(contourIndex)

    private fun measureLength(contour: FloatArray): Float {
        var total = 0f
        var index = 0
        while (index < contour.size - 2) {
            total += hypot(contour[index + 2] - contour[index], contour[index + 3] - contour[index + 1])
            index += 2
        }
        return total
    }

    private fun pointAt(contour: FloatArray, distance: Float): Offset {
        var remaining = distance
        var index = 0
        while (index < contour.size - 2) {
            val ax = contour[index]
            val ay = contour[index + 1]
            val bx = contour[index + 2]
            val by = contour[index + 3]
            val segmentLength = hypot(bx - ax, by - ay)
            if (remaining <= segmentLength || index + 2 >= contour.size - 2) {
                val t = if (segmentLength <= 0f) 0f else (remaining / segmentLength).coerceIn(0f, 1f)
                return Offset(ax + (bx - ax) * t, ay + (by - ay) * t)
            }
            remaining -= segmentLength
            index += 2
        }
        return Offset(contour[contour.size - 2], contour[contour.size - 1])
    }

    private fun tangentAt(contour: FloatArray, distance: Float): Offset {
        var remaining = distance
        var last = Offset(1f, 0f)
        var index = 0
        while (index < contour.size - 2) {
            val ax = contour[index]
            val ay = contour[index + 1]
            val bx = contour[index + 2]
            val by = contour[index + 3]
            val dx = bx - ax
            val dy = by - ay
            val segmentLength = hypot(dx, dy)
            if (segmentLength > 0f) {
                last = Offset(dx / segmentLength, dy / segmentLength)
                if (remaining <= segmentLength) return last
                remaining -= segmentLength
            }
            index += 2
        }
        return last
    }

    private fun close(contour: FloatArray): FloatArray {
        val result = FloatArray(contour.size + 2)
        contour.copyInto(result)
        result[result.size - 2] = contour[0]
        result[result.size - 1] = contour[1]
        return result
    }
}
