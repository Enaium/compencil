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
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Draws a circular stroke inside the bounds. Angles are in degrees, clockwise from the right. */
fun DrawScope.drawArc(startAngle: Float, sweepAngle: Float, color: Color, strokeWidth: Float) {
    drawArc(startAngle, sweepAngle, color, strokeWidth, Path())
}

/** Draws an arc reusing [path] as scratch geometry to avoid per-frame path allocation. */
fun DrawScope.drawArc(startAngle: Float, sweepAngle: Float, color: Color, strokeWidth: Float, path: Path) {
    val outer = minOf(size.width, size.height) / 2f
    if (outer <= 0f || strokeWidth <= 0f || sweepAngle == 0f || color.isTransparent) return
    val inner = (outer - strokeWidth).coerceAtLeast(0f)
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val sweep = sweepAngle.coerceIn(-360f, 360f)
    if (abs(sweep) >= 359.999f) {
        drawBorder(
            Rect(centerX - outer, centerY - outer, centerX + outer, centerY + outer),
            CornerRadius(outer),
            color,
            minOf(strokeWidth, outer),
        )
        return
    }
    path.reset()
    appendArc(path, centerX, centerY, outer, startAngle, sweep, move = true)
    val endAngle = startAngle + sweep
    if (inner > 0f) {
        val endRadians = endAngle * PI.toFloat() / 180f
        path.lineTo(centerX + inner * cos(endRadians), centerY + inner * sin(endRadians))
        appendArc(path, centerX, centerY, inner, endAngle, -sweep, move = false)
    } else {
        path.lineTo(centerX, centerY)
    }
    path.close()
    drawPath(path, color)
}

/** Builds an immutable ring segment path for the full arc; useful for cached quantization buckets. */
fun ringArcPath(
    width: Float,
    height: Float,
    startAngle: Float,
    sweepAngle: Float,
    strokeWidth: Float,
): Path {
    val outer = minOf(width, height) / 2f
    val inner = (outer - strokeWidth).coerceAtLeast(0f)
    val centerX = width / 2f
    val centerY = height / 2f
    val path = Path()
    appendArc(path, centerX, centerY, outer, startAngle, sweepAngle, move = true)
    val endAngle = startAngle + sweepAngle
    if (inner > 0f) {
        val endRadians = endAngle * PI.toFloat() / 180f
        path.lineTo(centerX + inner * cos(endRadians), centerY + inner * sin(endRadians))
        appendArc(path, centerX, centerY, inner, endAngle, -sweepAngle, move = false)
    } else {
        path.lineTo(centerX, centerY)
    }
    return path.close().freeze()
}

private fun appendArc(
    path: Path,
    centerX: Float,
    centerY: Float,
    radius: Float,
    startAngle: Float,
    sweepAngle: Float,
    move: Boolean,
) {
    val startRadians = startAngle * PI.toFloat() / 180f
    val sweepRadians = sweepAngle * PI.toFloat() / 180f
    val segments = ceil(abs(sweepAngle) / 90f).toInt().coerceAtLeast(1)
    val step = sweepRadians / segments
    val k = 4f / 3f * tan(step / 4f)
    val startX = centerX + radius * cos(startRadians)
    val startY = centerY + radius * sin(startRadians)
    if (move) path.moveTo(startX, startY) else path.lineTo(startX, startY)
    var angle = startRadians
    repeat(segments) {
        val next = angle + step
        val sin0 = sin(angle)
        val cos0 = cos(angle)
        val sin1 = sin(next)
        val cos1 = cos(next)
        val fromX = centerX + radius * cos0
        val fromY = centerY + radius * sin0
        val toX = centerX + radius * cos1
        val toY = centerY + radius * sin1
        path.cubicTo(
            fromX - k * radius * sin0,
            fromY + k * radius * cos0,
            toX + k * radius * sin1,
            toY - k * radius * cos1,
            toX,
            toY,
        )
        angle = next
    }
}
