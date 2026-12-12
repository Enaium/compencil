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
import cn.enaium.compencil.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Draws a circular stroke inside the bounds. Angles are in degrees, clockwise from the right. */
fun DrawScope.drawArc(startAngle: Float, sweepAngle: Float, color: Color, strokeWidth: Float) {
    val outer = minOf(size.width, size.height) / 2f
    if (outer <= 0f || strokeWidth <= 0f || sweepAngle == 0f || color.isTransparent) return
    val inner = (outer - strokeWidth).coerceAtLeast(0f)
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val start = startAngle * PI / 180.0
    val sweep = sweepAngle.coerceIn(-360f, 360f) * PI / 180.0
    // A chord deviates from the circle by at most radius * angle² / 8.
    // Keep the error below a quarter pixel, even on high-density surfaces.
    val segments = ceil(abs(sweep) * sqrt(outer / 2.0)).toInt().coerceAtLeast(1)
    val path = Path()
    var previousX = cos(start).toFloat()
    var previousY = sin(start).toFloat()
    for (i in 1..segments) {
        val angle = start + sweep * i / segments
        val x = cos(angle).toFloat()
        val y = sin(angle).toFloat()
        // Convex contours also work with renderer backends that use triangle fans.
        path.moveTo(centerX + outer * previousX, centerY + outer * previousY)
        path.lineTo(centerX + outer * x, centerY + outer * y)
        path.lineTo(centerX + inner * x, centerY + inner * y)
        path.lineTo(centerX + inner * previousX, centerY + inner * previousY)
        path.close()
        previousX = x
        previousY = y
    }
    drawPath(path, color)
}
