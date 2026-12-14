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

package cn.enaium.compencil.foundation.shape

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.Shape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Radius and smoothing configuration for a [PolygonShape] corner. */
class CornerRounding internal constructor(
    internal val radius: Float,
    internal val fraction: Boolean,
    internal val smoothing: Float,
) {
    companion object {
        val Unrounded: CornerRounding = CornerRounding(0f, false, 0f)

        fun dp(radius: Dp, smoothing: Float = 0f): CornerRounding {
            require(radius.value >= 0f) { "radius must be non-negative" }
            require(smoothing in 0f..1f) { "smoothing must be in 0f..1f" }
            return CornerRounding(radius.value, false, smoothing)
        }

        fun fraction(fraction: Float, smoothing: Float = 0f): CornerRounding {
            require(fraction in 0f..1f) { "fraction must be in 0f..1f" }
            require(smoothing in 0f..1f) { "smoothing must be in 0f..1f" }
            return CornerRounding(fraction, true, smoothing)
        }
    }
}

/** A shape built from a regular polygon, star, circle, or rectangle. */
sealed class PolygonShape : Shape {

    internal var transformation: (PolygonShapeTransformScope.() -> Unit)? = null

    /** Applies a draw-time transformation to this shape. */
    fun transform(block: PolygonShapeTransformScope.() -> Unit) {
        transformation = block
    }

    /** Returns an independent copy; subclasses override to copy their parameters. */
    open fun copy(): PolygonShape = this

    internal fun copied(shape: PolygonShape): PolygonShape {
        shape.transformation = transformation
        return shape
    }

    /** The polygon vertices for [size], in clockwise order. */
    internal abstract fun vertices(size: Size): List<Offset>

    internal fun cornerRadius(size: Size, rounding: CornerRounding, density: Density): Float =
        if (rounding.fraction) minOf(size.width, size.height) * 0.5f * rounding.radius
        else with(density) { rounding.radius.dp.toPx() }

    internal fun buildPath(size: Size, density: Density, outer: CornerRounding, inner: CornerRounding = outer): Path {
        val points = vertices(size)
        if (points.size < 3) return Path().addRect(cn.enaium.compencil.geometry.Rect(0f, 0f, size.width, size.height))
        val path = Path()
        val count = points.size
        for (index in points.indices) {
            val previous = points[(index - 1 + count) % count]
            val current = points[index]
            val next = points[(index + 1) % count]
            val rounding = if (index % 2 == 0) outer else inner
            val radius = cornerRadius(size, rounding, density)
            if (radius <= 0.01f) {
                if (index == 0) path.moveTo(current.x, current.y) else path.lineTo(current.x, current.y)
                continue
            }
            val toPrevious = Offset(previous.x - current.x, previous.y - current.y)
            val toNext = Offset(next.x - current.x, next.y - current.y)
            val previousLength = offsetLength(toPrevious)
            val nextLength = offsetLength(toNext)
            if (previousLength <= 0.0001f || nextLength <= 0.0001f) {
                if (index == 0) path.moveTo(current.x, current.y) else path.lineTo(current.x, current.y)
                continue
            }
            val entryFactor = minOf(radius, previousLength / 2f) / previousLength
            val exitFactor = minOf(radius, nextLength / 2f) / nextLength
            val entry = Offset(current.x + toPrevious.x * entryFactor, current.y + toPrevious.y * entryFactor)
            val exit = Offset(current.x + toNext.x * exitFactor, current.y + toNext.y * exitFactor)
            if (index == 0) path.moveTo(entry.x, entry.y) else path.lineTo(entry.x, entry.y)
            path.quadTo(current.x, current.y, exit.x, exit.y)
        }
        path.close()
        return path
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Arbitrary(applyTransform(buildPath(size, density, defaultOuterRounding, defaultInnerRounding), size, layoutDirection, density))

    internal fun applyTransform(path: Path, size: Size, layoutDirection: LayoutDirection, density: Density): Path {
        val block = transformation ?: return path
        val scope = PolygonShapeTransformScopeImpl(size, layoutDirection, density)
        scope.block()
        return path.transformed(scope.matrix)
    }

    internal open val defaultOuterRounding: CornerRounding = CornerRounding.Unrounded
    internal open val defaultInnerRounding: CornerRounding = CornerRounding.Unrounded

    companion object {
        fun regularPolygon(vertices: Int, rounding: CornerRounding = CornerRounding.Unrounded): PolygonShape {
            require(vertices >= 3) { "A polygon requires at least 3 vertices" }
            return RegularPolygonShape(vertices, rounding)
        }

        fun star(
            numPoints: Int,
            innerRadiusRatio: Float = 0.5f,
            outerRounding: CornerRounding = CornerRounding.Unrounded,
            innerRounding: CornerRounding = outerRounding,
        ): PolygonShape {
            require(numPoints >= 2) { "A star requires at least 2 points" }
            require(innerRadiusRatio > 0f && innerRadiusRatio < 1f) {
                "innerRadiusRatio must be in (0, 1)"
            }
            return StarPolygonShape(numPoints, innerRadiusRatio, outerRounding, innerRounding)
        }

        fun circle(numVertices: Int = 8): PolygonShape = regularPolygon(numVertices)

        fun rectangle(rounding: CornerRounding): PolygonShape = RectanglePolygonShape(
            topStart = rounding, topEnd = rounding, bottomEnd = rounding, bottomStart = rounding,
        )

        fun rectangle(
            topStartRounding: CornerRounding = CornerRounding.Unrounded,
            topEndRounding: CornerRounding = CornerRounding.Unrounded,
            bottomEndRounding: CornerRounding = CornerRounding.Unrounded,
            bottomStartRounding: CornerRounding = CornerRounding.Unrounded,
        ): PolygonShape = RectanglePolygonShape(topStartRounding, topEndRounding, bottomEndRounding, bottomStartRounding)

        fun pill(smoothing: Float = 0f): PolygonShape {
            require(smoothing in 0f..1f) { "smoothing must be in 0f..1f" }
            return PillPolygonShape(smoothing)
        }

        fun pillStar(
            numPoints: Int,
            innerRadiusRatio: Float = 0.5f,
            vertexSpacing: Float = 0.5f,
            startLocation: Float = 0f,
            outerRounding: CornerRounding = CornerRounding.Unrounded,
            innerRounding: CornerRounding = outerRounding,
        ): PolygonShape {
            require(numPoints >= 2) { "A star requires at least 2 points" }
            require(innerRadiusRatio > 0f && innerRadiusRatio < 1f) { "innerRadiusRatio must be in (0, 1)" }
            require(vertexSpacing in 0f..1f) { "vertexSpacing must be in 0f..1f" }
            require(startLocation in 0f..1f) { "startLocation must be in 0f..1f" }
            return PillStarPolygonShape(numPoints, innerRadiusRatio, startLocation, outerRounding, innerRounding)
        }
    }
}

private class RegularPolygonShape(
    private val count: Int,
    private val rounding: CornerRounding,
) : PolygonShape() {
    override val defaultOuterRounding: CornerRounding get() = rounding

    override fun copy(): PolygonShape = copied(PolygonShape.regularPolygon(count, rounding))

    override fun vertices(size: Size): List<Offset> {
        val radius = minOf(size.width, size.height) * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        return List(count) { index ->
            val angle = -PI / 2 + index * 2.0 * PI / count
            Offset(center.x + (cos(angle) * radius).toFloat(), center.y + (sin(angle) * radius).toFloat())
        }
    }
}

private class StarPolygonShape(
    private val points: Int,
    private val innerRadiusRatio: Float,
    private val outerRounding: CornerRounding,
    private val innerRounding: CornerRounding,
) : PolygonShape() {
    override val defaultOuterRounding: CornerRounding get() = outerRounding
    override val defaultInnerRounding: CornerRounding get() = innerRounding

    override fun copy(): PolygonShape = copied(PolygonShape.star(points, innerRadiusRatio, outerRounding, innerRounding))

    override fun vertices(size: Size): List<Offset> {
        val radius = minOf(size.width, size.height) * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        return List(points * 2) { index ->
            val angle = -PI / 2 + index * PI / points
            val r = if (index % 2 == 0) radius else radius * innerRadiusRatio
            Offset(center.x + (cos(angle) * r).toFloat(), center.y + (sin(angle) * r).toFloat())
        }
    }
}

private class RectanglePolygonShape(
    private val topStart: CornerRounding,
    private val topEnd: CornerRounding,
    private val bottomEnd: CornerRounding,
    private val bottomStart: CornerRounding,
) : PolygonShape() {
    override val defaultOuterRounding: CornerRounding get() = topStart

    override fun vertices(size: Size): List<Offset> = listOf(
        Offset(0f, 0f), Offset(size.width, 0f), Offset(size.width, size.height), Offset(0f, size.height),
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // Rectangle polygons use independent corners rather than alternating vertex rounding.
        fun radius(rounding: CornerRounding, cornerSize: Float) =
            if (rounding.fraction) cornerSize * rounding.radius
            else with(density) { rounding.radius.dp.toPx() }
        val maxRadius = minOf(size.width, size.height) / 2f
        fun r(rounding: CornerRounding) = radius(rounding, maxRadius).coerceIn(0f, maxRadius)
        val path = Path()
        val tl = r(if (layoutDirection == LayoutDirection.Rtl) topEnd else topStart)
        val tr = r(if (layoutDirection == LayoutDirection.Rtl) topStart else topEnd)
        val br = r(if (layoutDirection == LayoutDirection.Rtl) bottomStart else bottomEnd)
        val bl = r(if (layoutDirection == LayoutDirection.Rtl) bottomEnd else bottomStart)
        path.moveTo(tl, 0f); path.lineTo(size.width - tr, 0f)
        if (tr > 0f) path.quadTo(size.width, 0f, size.width, tr) else path.lineTo(size.width, 0f)
        path.lineTo(size.width, size.height - br)
        if (br > 0f) path.quadTo(size.width, size.height, size.width - br, size.height) else path.lineTo(size.width, size.height)
        path.lineTo(bl, size.height)
        if (bl > 0f) path.quadTo(0f, size.height, 0f, size.height - bl) else path.lineTo(0f, size.height)
        path.lineTo(0f, tl)
        if (tl > 0f) path.quadTo(0f, 0f, tl, 0f) else path.lineTo(0f, 0f)
        path.close()
        return Outline.Arbitrary(applyTransform(path, size, layoutDirection, density))
    }
}

private class PillPolygonShape(private val smoothing: Float) : PolygonShape() {
    override fun copy(): PolygonShape = copied(PolygonShape.pill(smoothing))
    override fun vertices(size: Size): List<Offset> = listOf(
        Offset(0f, 0f), Offset(size.width, 0f), Offset(size.width, size.height), Offset(0f, size.height),
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = minOf(size.width, size.height) / 2f
        val rect = cn.enaium.compencil.geometry.Rect(0f, 0f, size.width, size.height)
        if (transformation != null) {
            return Outline.Arbitrary(applyTransform(Path().addRoundRect(rect, cn.enaium.compencil.geometry.CornerRadius.all(radius)), size, layoutDirection, density))
        }
        return Outline.RoundedRectangle(rect, cn.enaium.compencil.geometry.CornerRadius.all(radius))
    }
}

private class PillStarPolygonShape(
    private val points: Int,
    private val innerRadiusRatio: Float,
    private val startLocation: Float,
    private val outerRounding: CornerRounding,
    private val innerRounding: CornerRounding,
) : PolygonShape() {
    override val defaultOuterRounding: CornerRounding get() = outerRounding
    override val defaultInnerRounding: CornerRounding get() = innerRounding

    override fun copy(): PolygonShape = copied(PolygonShape.pillStar(points, innerRadiusRatio, 0.5f, startLocation, outerRounding, innerRounding))

    override fun vertices(size: Size): List<Offset> {
        val radius = minOf(size.width, size.height) * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        return List(points * 2) { index ->
            val angle = -PI / 2 + (index + startLocation * 2 * points) * PI / points
            val r = if (index % 2 == 0) radius else radius * innerRadiusRatio
            Offset(center.x + (cos(angle) * r).toFloat(), center.y + (sin(angle) * r).toFloat())
        }
    }
}

sealed interface PolygonShapeTransformScope : Density {
    val size: Size
    val layoutDirection: LayoutDirection
    fun rotate(degrees: Float, pivot: Offset = Offset.Unspecified)
    fun translate(x: Float = 0f, y: Float = 0f)
    fun scale(scaleX: Float, scaleY: Float = scaleX, pivot: Offset = Offset.Unspecified)
    fun transform(matrix: cn.enaium.compencil.geometry.Matrix)
    fun scaleToFit()
}

private class PolygonShapeTransformScopeImpl(
    override val size: Size,
    override val layoutDirection: LayoutDirection,
    private val densityValue: Density,
) : PolygonShapeTransformScope {
    override val density: Float get() = densityValue.density
    override val fontScale: Float get() = densityValue.fontScale
    internal var matrix: cn.enaium.compencil.geometry.Matrix = cn.enaium.compencil.geometry.Matrix()

    override fun rotate(degrees: Float, pivot: Offset) {
        val center = if (pivot == Offset.Unspecified) Offset(size.width / 2f, size.height / 2f) else pivot
        matrix *= cn.enaium.compencil.geometry.Matrix.rotationAroundPivot(degrees, center)
    }

    override fun translate(x: Float, y: Float) {
        matrix *= cn.enaium.compencil.geometry.Matrix.translation(x, y)
    }

    override fun scale(scaleX: Float, scaleY: Float, pivot: Offset) {
        val center = if (pivot == Offset.Unspecified) Offset(size.width / 2f, size.height / 2f) else pivot
        matrix *= cn.enaium.compencil.geometry.Matrix.scaleAroundPivot(scaleX, scaleY, center)
    }

    override fun transform(matrix: cn.enaium.compencil.geometry.Matrix) {
        this.matrix *= matrix
    }

    override fun scaleToFit() {
        // Polygon geometry already resolves against the layout size; this is a
        // no-op for built-in shapes and an identity transform for custom paths.
    }
}

/** Creates a shape that interpolates between [start] and [end] at draw time. */
fun MorphPolygonShape(start: PolygonShape, end: PolygonShape, progress: () -> Float): Shape =
    MorphPolygonShapeImpl(start, end, progress)

private class MorphPolygonShapeImpl(
    private val start: PolygonShape,
    private val end: PolygonShape,
    private val progress: () -> Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p = progress().coerceIn(0f, 1f)
        if (p <= 0f) return start.createOutline(size, layoutDirection, density)
        if (p >= 1f) return end.createOutline(size, layoutDirection, density)
        val first = samplePolygon(start, size)
        val second = samplePolygon(end, size)
        val path = Path()
        for (index in first.indices) {
            val a = first[index]
            val b = second[index]
            val x = a.x + (b.x - a.x) * p
            val y = a.y + (b.y - a.y) * p
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Arbitrary(path)
    }
}

private fun samplePolygon(shape: PolygonShape, size: Size): List<Offset> {
    val points = shape.vertices(size)
    if (points.isEmpty()) return List(64) { Offset.Zero }
    val lengths = FloatArray(points.size) { index ->
        val from = points[index]
        val to = points[(index + 1) % points.size]
        offsetLength(Offset(to.x - from.x, to.y - from.y))
    }
    val perimeter = lengths.sum().coerceAtLeast(0.0001f)
    return List(64) { sample ->
        var distance = perimeter * sample / 64f
        var index = 0
        while (index < points.size && distance > lengths[index]) {
            distance -= lengths[index]
            index++
        }
        val from = points[index % points.size]
        val to = points[(index + 1) % points.size]
        val segment = lengths[index % points.size].coerceAtLeast(0.0001f)
        Offset(from.x + (to.x - from.x) * (distance / segment), from.y + (to.y - from.y) * (distance / segment))
    }
}

private fun offsetLength(offset: Offset): Float = sqrt(offset.x * offset.x + offset.y * offset.y)
