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

/** Compose-style path DSL used by [ImageVector.Builder]. */
class PathBuilder {

    private val nodes = ArrayList<PathNode>()

    fun moveTo(x: Float, y: Float) {
        nodes.add(PathNode.MoveTo(x, y))
    }

    fun moveToRelative(dx: Float, dy: Float) {
        nodes.add(PathNode.RelativeMoveTo(dx, dy))
    }

    fun lineTo(x: Float, y: Float) {
        nodes.add(PathNode.LineTo(x, y))
    }

    fun lineToRelative(dx: Float, dy: Float) {
        nodes.add(PathNode.RelativeLineTo(dx, dy))
    }

    fun horizontalLineTo(x: Float) {
        nodes.add(PathNode.HorizontalTo(x))
    }

    fun horizontalLineToRelative(dx: Float) {
        nodes.add(PathNode.RelativeHorizontalTo(dx))
    }

    fun verticalLineTo(y: Float) {
        nodes.add(PathNode.VerticalTo(y))
    }

    fun verticalLineToRelative(dy: Float) {
        nodes.add(PathNode.RelativeVerticalTo(dy))
    }

    fun quadTo(controlX: Float, controlY: Float, x: Float, y: Float) {
        nodes.add(PathNode.QuadTo(controlX, controlY, x, y))
    }

    fun quadToRelative(controlDx: Float, controlDy: Float, dx: Float, dy: Float) {
        nodes.add(PathNode.RelativeQuadTo(controlDx, controlDy, dx, dy))
    }

    fun reflectiveQuadTo(x: Float, y: Float) {
        nodes.add(PathNode.ReflectiveQuadTo(x, y))
    }

    fun reflectiveQuadToRelative(dx: Float, dy: Float) {
        nodes.add(PathNode.RelativeReflectiveQuadTo(dx, dy))
    }

    fun curveTo(
        control1X: Float,
        control1Y: Float,
        control2X: Float,
        control2Y: Float,
        x: Float,
        y: Float,
    ) {
        nodes.add(PathNode.CubicTo(control1X, control1Y, control2X, control2Y, x, y))
    }

    fun curveToRelative(
        control1Dx: Float,
        control1Dy: Float,
        control2Dx: Float,
        control2Dy: Float,
        dx: Float,
        dy: Float,
    ) {
        nodes.add(PathNode.RelativeCubicTo(control1Dx, control1Dy, control2Dx, control2Dy, dx, dy))
    }

    fun reflectiveCurveTo(control2X: Float, control2Y: Float, x: Float, y: Float) {
        nodes.add(PathNode.ReflectiveCurveTo(control2X, control2Y, x, y))
    }

    fun reflectiveCurveToRelative(
        control2Dx: Float,
        control2Dy: Float,
        dx: Float,
        dy: Float,
    ) {
        nodes.add(PathNode.RelativeReflectiveCurveTo(control2Dx, control2Dy, dx, dy))
    }

    fun arcTo(
        horizontalEllipseRadius: Float,
        verticalEllipseRadius: Float,
        rotationDegrees: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        x: Float,
        y: Float,
    ) {
        nodes.add(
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
    }

    fun arcToRelative(
        horizontalEllipseRadius: Float,
        verticalEllipseRadius: Float,
        rotationDegrees: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        dx: Float,
        dy: Float,
    ) {
        nodes.add(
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
    }

    fun close() {
        nodes.add(PathNode.Close)
    }

    fun addPath(path: Path) {
        nodes.addAll(path.pathNodes())
    }

    fun addPathNodes(pathNodes: List<PathNode>) {
        nodes.addAll(pathNodes)
    }

    fun build(): List<PathNode> = nodes.toList()
}
