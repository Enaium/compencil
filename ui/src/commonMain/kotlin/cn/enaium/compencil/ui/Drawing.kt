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
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.DpSize
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.geometry.CornerRadius as GfxCornerRadius
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.DrawStyle
import cn.enaium.compencil.graphics.Fill
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.Paint
import cn.enaium.compencil.graphics.PaintingStyle
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathNode
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.PointMode
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.Shadow
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.StrokeCap
import cn.enaium.compencil.graphics.StrokeJoin
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.Vertices
import cn.enaium.compencil.graphics.colorFiltered
import cn.enaium.compencil.graphics.strokeOutline
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.transformed
import kotlin.math.PI
import kotlin.math.cos

/** Reuses expensive stroke outlines for repeated or structurally identical paths. */
private object StrokeOutlineCache {
    private const val MAX_ENTRIES = 128
    private data class Key(
        val fillType: PathFillType,
        val nodes: List<PathNode>,
        val stroke: Stroke,
    )

    private val entries = LinkedHashMap<Key, Path>()
    private var lastNodes: List<PathNode>? = null
    private var lastFillType: PathFillType? = null
    private var lastStroke: Stroke? = null
    private var lastOutline: Path? = null

    fun outline(path: Path, stroke: Stroke): Path {
        val nodes = path.toAbsoluteNodes()
        val last = lastOutline
        if (last != null && lastNodes === nodes && lastFillType == path.fillType && lastStroke === stroke) {
            return last
        }
        val key = Key(path.fillType, nodes, stroke)
        val cached = entries.remove(key)
        if (cached != null) {
            entries[key] = cached
            lastNodes = nodes
            lastFillType = path.fillType
            lastStroke = stroke
            lastOutline = cached
            return cached
        }
        val outline = path.strokeOutline(stroke).freeze()
        entries[key] = outline
        trim()
        lastNodes = nodes
        lastFillType = path.fillType
        lastStroke = stroke
        lastOutline = outline
        return outline
    }

    private fun trim() {
        while (entries.size > MAX_ENTRIES) {
            val iterator = entries.keys.iterator()
            iterator.next()
            iterator.remove()
        }
    }
}

/**
 * A drawing surface scoped to a node. Coordinates passed to drawing functions
 * are local to the node; the scope translates them to device pixels.
 */
open class DrawScope internal constructor(
    val size: Size,
    val density: Density,
    val layoutDirection: LayoutDirection,
    internal val builder: DisplayListBuilder,
    internal val origin: Offset,
) {

    /** Font scale of this drawing surface, matching the host density. */
    val fontScale: Float get() = density.fontScale

    fun drawRect(
        rect: Rect,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRect(
            if (origin.x == 0f && origin.y == 0f) rect else translate(rect),
            translate(brush),
            alpha,
            blendMode,
        )
    }

    fun drawRect(
        rect: Rect,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRect(
            if (origin.x == 0f && origin.y == 0f) rect else translate(rect),
            color,
            alpha,
            blendMode,
        )
    }

    fun drawRect(
        color: Color,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRect(Rect.fromOffsetSize(topLeft, size), color, alpha, blendMode)
    }

    fun drawRect(
        brush: Brush,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRect(Rect.fromOffsetSize(topLeft, size), brush, alpha, blendMode)
    }

    fun drawRect(
        topLeft: Offset,
        size: Size,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRect(Rect.fromOffsetSize(topLeft, size), color, alpha, blendMode)
    }

    fun drawRect(
        topLeft: Offset,
        size: Size,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRect(Rect.fromOffsetSize(topLeft, size), brush, alpha, blendMode)
    }

    fun drawRect(
        rect: Rect,
        color: Color,
        cornerRadius: GfxCornerRadius,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(translate(rect), cornerRadius, Brush.Solid(color), alpha, blendMode)
    }

    /** Draws a rounded rectangular ring inside [rect] without flattening it into a path. */
    fun drawBorder(
        rect: Rect,
        cornerRadius: GfxCornerRadius,
        color: Color,
        width: Float,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (width <= 0f || rect.width <= 0f || rect.height <= 0f) return
        builder.drawBorder(
            if (origin.x == 0f && origin.y == 0f) rect else translate(rect),
            cornerRadius,
            color,
            width,
            alpha,
            blendMode,
        )
    }

    fun drawRect(
        rect: Rect,
        brush: Brush,
        cornerRadius: GfxCornerRadius,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(translate(rect), cornerRadius, translate(brush), alpha, blendMode)
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: Float,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(
            translate(rect),
            GfxCornerRadius.all(cornerRadius),
            Brush.Solid(color),
            alpha,
            blendMode,
        )
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: Float,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(
            translate(rect),
            GfxCornerRadius.all(cornerRadius),
            translate(brush),
            alpha,
            blendMode,
        )
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: GfxCornerRadius,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(translate(rect), cornerRadius, Brush.Solid(color), alpha, blendMode)
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: GfxCornerRadius,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawRoundRect(translate(rect), cornerRadius, translate(brush), alpha, blendMode)
    }

    fun drawRoundRect(
        topLeft: Offset,
        size: Size,
        cornerRadius: GfxCornerRadius,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRoundRect(Rect.fromOffsetSize(topLeft, size), cornerRadius, color, alpha, blendMode)
    }

    fun drawRoundRect(
        topLeft: Offset,
        size: Size,
        cornerRadius: GfxCornerRadius,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawRoundRect(Rect.fromOffsetSize(topLeft, size), cornerRadius, brush, alpha, blendMode)
    }

    fun drawCircle(
        center: Offset,
        radius: Float,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawCircle(translate(center), radius, Brush.Solid(color), alpha, blendMode)
    }

    fun drawCircle(
        center: Offset,
        radius: Float,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawCircle(translate(center), radius, translate(brush), alpha, blendMode)
    }

    fun drawOval(
        rect: Rect,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawPath(Path().addOval(rect), color, alpha, PathFillType.NonZero, blendMode)
    }

    fun drawOval(
        rect: Rect,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawPath(Path().addOval(rect), brush, alpha, PathFillType.NonZero, blendMode)
    }

    fun drawOval(
        color: Color,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawOval(Rect.fromOffsetSize(topLeft, size), color, alpha, blendMode)
    }

    fun drawOval(
        brush: Brush,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawOval(Rect.fromOffsetSize(topLeft, size), brush, alpha, blendMode)
    }

    fun drawArc(
        startAngle: Float,
        sweepAngle: Float,
        useCenter: Boolean,
        color: Color,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawPath(
            Path().addArc(Rect.fromOffsetSize(topLeft, size), startAngle, sweepAngle, useCenter),
            color,
            alpha,
            PathFillType.NonZero,
            blendMode,
        )
    }

    fun drawArc(
        startAngle: Float,
        sweepAngle: Float,
        useCenter: Boolean,
        brush: Brush,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawPath(
            Path().addArc(Rect.fromOffsetSize(topLeft, size), startAngle, sweepAngle, useCenter),
            brush,
            alpha,
            PathFillType.NonZero,
            blendMode,
        )
    }

    fun drawPath(
        path: Path,
        color: Color,
        alpha: Float = 1f,
        fillType: PathFillType = path.fillType,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawTranslatedPath(path, Brush.Solid(color), alpha, fillType, blendMode)
    }

    fun drawPath(
        path: Path,
        brush: Brush,
        alpha: Float = 1f,
        fillType: PathFillType = path.fillType,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        drawTranslatedPath(path, brush, alpha, fillType, blendMode)
    }

    /**
     * Keeps the path in node-local coordinates and carries the node origin on
     * the transform stack. This preserves path identity across frames, which
     * lets renderers reuse rasterized vector masks while the node moves.
     */
    private fun drawTranslatedPath(
        path: Path,
        brush: Brush,
        alpha: Float,
        fillType: PathFillType,
        blendMode: BlendMode,
    ) {
        if (origin.x != 0f || origin.y != 0f) {
            builder.pushTransform(Matrix.translation(origin.x, origin.y))
            try {
                builder.drawPath(path, brush, alpha, fillType, blendMode)
            } finally {
                builder.popTransform()
            }
        } else {
            builder.drawPath(path, brush, alpha, fillType, blendMode)
        }
    }

    /** Draws the stroked outline of [path] filled with [color]. */
    fun drawPath(
        path: Path,
        color: Color,
        stroke: Stroke,
        alpha: Float = 1f,
        fillType: PathFillType = PathFillType.NonZero,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (stroke.width <= 0f || path.isEmpty) return
        drawPath(StrokeOutlineCache.outline(path, stroke), color, alpha, fillType, blendMode)
    }

    /** Draws the stroked outline of [path] filled with [brush]. */
    fun drawPath(
        path: Path,
        brush: Brush,
        stroke: Stroke,
        alpha: Float = 1f,
        fillType: PathFillType = PathFillType.NonZero,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (stroke.width <= 0f || path.isEmpty) return
        drawPath(StrokeOutlineCache.outline(path, stroke), brush, alpha, fillType, blendMode)
    }

    /** Runs [block] clipped to [rect] in this scope's local coordinates. */
    fun clipRect(rect: Rect, block: DrawScope.() -> Unit) {
        val device = translate(rect)
        if (device.width <= 0f || device.height <= 0f) return
        builder.pushClip(device)
        try {
            block()
        } finally {
            builder.popClip()
        }
    }

    /** Runs [block] clipped to a rounded rectangle in this scope's local coordinates. */
    fun clipRect(rect: Rect, cornerRadius: GfxCornerRadius, block: DrawScope.() -> Unit) {
        val device = translate(rect)
        if (device.width <= 0f || device.height <= 0f) return
        builder.pushClip(device, cornerRadius)
        try {
            block()
        } finally {
            builder.popClip()
        }
    }

    /** Runs [block] clipped to an arbitrary path in this scope's local coordinates. */
    fun clipPath(
        path: Path,
        fillType: PathFillType = path.fillType,
        block: DrawScope.() -> Unit,
    ) {
        if (path.isEmpty) return
        builder.pushClipPath(path.transformed(Matrix.translation(origin.x, origin.y)), fillType)
        try {
            block()
        } finally {
            builder.popClip()
        }
    }

    fun drawLine(
        from: Offset,
        to: Offset,
        color: Color,
        width: Float = 1f,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawLine(
            Offset(origin.x + from.x, origin.y + from.y),
            Offset(origin.x + to.x, origin.y + to.y),
            color,
            width,
            alpha,
            blendMode,
        )
    }

    fun drawLine(
        from: Offset,
        to: Offset,
        color: Color,
        width: Float,
        cap: StrokeCap,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (width <= 0f) return
        if (cap == StrokeCap.Butt) {
            drawLine(from, to, color, width, alpha, blendMode)
            return
        }
        val path = Path().moveTo(from.x, from.y).lineTo(to.x, to.y)
        drawPath(path, color, Stroke(width = width, cap = cap, join = StrokeJoin.Round), alpha, blendMode = blendMode)
    }

    fun drawLine(
        from: Offset,
        to: Offset,
        brush: Brush,
        width: Float = 1f,
        cap: StrokeCap = StrokeCap.Butt,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (width <= 0f) return
        val path = Path().moveTo(from.x, from.y).lineTo(to.x, to.y)
        drawPath(path, brush, Stroke(width = width, cap = cap, join = StrokeJoin.Round), alpha, blendMode = blendMode)
    }

    fun drawPoints(
        points: List<Offset>,
        pointMode: PointMode,
        color: Color,
        strokeWidth: Float = 1f,
        cap: StrokeCap = StrokeCap.Butt,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (points.isEmpty() || strokeWidth <= 0f) return
        when (pointMode) {
            PointMode.Points -> points.forEach { drawPoint(it, color, strokeWidth, cap, alpha, blendMode) }
            PointMode.Lines -> {
                var index = 0
                while (index + 1 < points.size) {
                    drawPointSegment(points[index], points[index + 1], color, strokeWidth, cap, alpha, blendMode)
                    index += 2
                }
            }
            PointMode.Polygon -> {
                for (index in 0 until points.size - 1) {
                    drawPointSegment(points[index], points[index + 1], color, strokeWidth, cap, alpha, blendMode)
                }
            }
        }
    }

    fun drawPoints(
        points: List<Offset>,
        pointMode: PointMode,
        brush: Brush,
        strokeWidth: Float = 1f,
        cap: StrokeCap = StrokeCap.Butt,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (points.isEmpty() || strokeWidth <= 0f) return
        when (pointMode) {
            PointMode.Points -> points.forEach { drawPoint(it, brush, strokeWidth, cap, alpha, blendMode) }
            PointMode.Lines -> {
                var index = 0
                while (index + 1 < points.size) {
                    drawPointSegment(points[index], points[index + 1], brush, strokeWidth, cap, alpha, blendMode)
                    index += 2
                }
            }
            PointMode.Polygon -> {
                for (index in 0 until points.size - 1) {
                    drawPointSegment(points[index], points[index + 1], brush, strokeWidth, cap, alpha, blendMode)
                }
            }
        }
    }

    private fun drawPoint(
        point: Offset,
        color: Color,
        strokeWidth: Float,
        cap: StrokeCap,
        alpha: Float,
        blendMode: BlendMode,
    ) {
        if (cap == StrokeCap.Round) {
            drawCircle(point, strokeWidth * 0.5f, color, alpha, blendMode)
        } else {
            val half = strokeWidth * 0.5f
            drawRect(Rect(point.x - half, point.y - half, point.x + half, point.y + half), color, alpha, blendMode)
        }
    }

    private fun drawPoint(
        point: Offset,
        brush: Brush,
        strokeWidth: Float,
        cap: StrokeCap,
        alpha: Float,
        blendMode: BlendMode,
    ) {
        if (cap == StrokeCap.Round) {
            drawCircle(point, strokeWidth * 0.5f, brush, alpha, blendMode)
        } else {
            val half = strokeWidth * 0.5f
            drawRect(Rect(point.x - half, point.y - half, point.x + half, point.y + half), brush, alpha, blendMode)
        }
    }

    private fun drawPointSegment(
        from: Offset,
        to: Offset,
        color: Color,
        strokeWidth: Float,
        cap: StrokeCap,
        alpha: Float,
        blendMode: BlendMode,
    ) {
        if (cap == StrokeCap.Butt) {
            drawLine(from, to, color, strokeWidth, alpha, blendMode)
        } else {
            val path = Path().moveTo(from.x, from.y).lineTo(to.x, to.y)
            drawPath(
                path,
                color,
                Stroke(width = strokeWidth, cap = cap, join = StrokeJoin.Round),
                alpha,
                blendMode = blendMode,
            )
        }
    }

    private fun drawPointSegment(
        from: Offset,
        to: Offset,
        brush: Brush,
        strokeWidth: Float,
        cap: StrokeCap,
        alpha: Float,
        blendMode: BlendMode,
    ) {
        val path = Path().moveTo(from.x, from.y).lineTo(to.x, to.y)
        drawPath(
            path,
            brush,
            Stroke(width = strokeWidth, cap = cap, join = StrokeJoin.Round),
            alpha,
            blendMode = blendMode,
        )
    }

    fun drawText(
        layout: TextLayout,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        layout.colorMask?.let { colorLayer ->
            drawImage(
                colorLayer,
                destination = Rect(0f, 0f, colorLayer.width.toFloat(), colorLayer.height.toFloat()),
                alpha = alpha,
                blendMode = blendMode,
            )
        }
        builder.drawText(origin, layout, color, alpha, blendMode)
    }

    /** Measures and draws [text] with [textMeasurer] at [topLeft]. */
    fun drawText(
        textMeasurer: TextMeasurer,
        text: String,
        topLeft: Offset = Offset.Zero,
        style: TextStyle = TextStyle.Default,
        overflow: TextOverflow = TextOverflow.Clip,
        softWrap: Boolean = true,
        maxLines: Int = Int.MAX_VALUE,
        size: Size = Size.Unspecified,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val maxWidth = if (!softWrap) Int.MAX_VALUE else {
            if (size.isSpecified) size.width.toInt().coerceAtLeast(0) else Int.MAX_VALUE
        }
        val maxHeight = if (size.isSpecified) size.height.toInt().coerceAtLeast(0) else Int.MAX_VALUE
        val resolvedStyle = style.copy(maxLines = maxLines, overflow = overflow)
        val measured = textMeasurer.measure(text, resolvedStyle, maxWidth, maxHeight)
        drawText(measured, topLeft, style.color ?: Color.Black, blendMode = blendMode)
    }

    /** Draws a measured text result, optionally applying a decoration or shadow. */
    fun drawText(
        textLayoutResult: TextLayoutResult,
        color: Color = Color.Black,
        topLeft: Offset = Offset.Zero,
        alpha: Float = 1f,
        shadow: Shadow? = null,
        textDecoration: cn.enaium.compencil.graphics.text.TextDecoration? = null,
        drawStyle: DrawStyle? = null,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val layout = textLayoutResult.layout
        if (shadow != null) {
            drawText(layout, Offset(topLeft.x + shadow.offset.x, topLeft.y + shadow.offset.y), shadow.color, alpha * 0.4f, blendMode)
        }
        drawText(layout, topLeft, color, alpha, blendMode)
    }

    /** Draws [vertices] as filled triangles using their per-vertex colors. */
    fun drawVertices(
        vertices: Vertices,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val triangles = vertices.triangles()
        if (triangles.isEmpty()) return
        val vertexColors = vertices.colors
        for (triangle in triangles) {
            val a = vertices.positions[triangle[0]]
            val b = vertices.positions[triangle[1]]
            val c = vertices.positions[triangle[2]]
            val color = if (vertexColors == null) {
                Color.Black
            } else {
                val ca = vertexColors[triangle[0]]
                val cb = vertexColors[triangle[1]]
                val cc = vertexColors[triangle[2]]
                Color(
                    red = (ca.red + cb.red + cc.red) / 3,
                    green = (ca.green + cb.green + cc.green) / 3,
                    blue = (ca.blue + cb.blue + cc.blue) / 3,
                    alpha = (ca.alpha + cb.alpha + cc.alpha) / 3,
                )
            }
            val path = Path().moveTo(a.x, a.y).lineTo(b.x, b.y).lineTo(c.x, c.y).close()
            drawPath(path, color, blendMode = blendMode)
        }
    }

    /** Draws a shadow for [elevation] using [shape]. */
    fun drawShadow(
        elevation: Dp,
        shape: Shape = RectangleShape,
        clip: Boolean = elevation.value > 0f,
        color: Color = Color.Black.withAlpha(0.12f),
        ambientColor: Color = color,
        spotColor: Color = color,
    ) {
        // The outline is always used as the shadow silhouette; [clip] is kept
        // for source compatibility with Compose's drawShadow contract.
        if (elevation.value <= 0f) return
        val outline = shape.createOutline(size, layoutDirection, density)
        val rect = outline.bounds
        val corner = when (outline) {
            is Outline.RoundedRectangle -> outline.cornerRadius
            is Outline.Arbitrary -> GfxCornerRadius.Zero
            is Outline.Rectangle -> GfxCornerRadius.Zero
        }
        val blur = with(density) { elevation.toPx() } * 0.5f
        builder.drawShadow(translate(rect), corner, ambientColor, blur * 1.25f)
        builder.drawShadow(translate(rect), corner, spotColor, blur * 0.85f)
    }

    /** Draws [path] with the color, alpha, style, and blend mode in [paint]. */
    fun drawPath(path: Path, paint: Paint) {
        val color = paint.color
        val alpha = paint.alpha.coerceIn(0f, 1f) * color.alphaFloat
        when (paint.style) {
            PaintingStyle.Stroke -> drawPath(
                path,
                color,
                paint.asStroke(),
                alpha,
                path.fillType,
                paint.blendMode,
            )
            PaintingStyle.Fill -> drawPath(path, color, alpha, path.fillType, paint.blendMode)
        }
    }

    /** Draws a rectangular [paint] fill or stroke. */
    fun drawRect(rect: Rect, paint: Paint) {
        val color = paint.color
        val alpha = paint.alpha.coerceIn(0f, 1f) * color.alphaFloat
        when (paint.style) {
            PaintingStyle.Stroke -> {
                val stroke = paint.asStroke()
                if (stroke.width <= 0f) return
                val path = Path().addRect(rect)
                drawPath(path, color, stroke, alpha, PathFillType.NonZero, paint.blendMode)
            }
            PaintingStyle.Fill -> drawRect(rect, color, alpha, paint.blendMode)
        }
    }

    /** Draws a text layout tinted by [color] at a local offset without rasterizing a tint bitmap. */
    fun drawText(
        layout: TextLayout,
        topLeft: Offset,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || layout.isEmpty) return
        layout.colorMask?.let { colorLayer ->
            drawImage(
                colorLayer,
                destination = Rect(
                    topLeft.x,
                    topLeft.y,
                    topLeft.x + colorLayer.width,
                    topLeft.y + colorLayer.height,
                ),
                alpha = alpha,
                blendMode = blendMode,
            )
        }
        builder.drawText(translate(topLeft), layout, color, alpha, blendMode)
    }

    fun drawImage(
        image: ImageBitmap,
        destination: Rect = Rect(0f, 0f, size.width, size.height),
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawImage(image, translate(destination), source, alpha, filterQuality, blendMode)
    }

    /**
     * Draws an externally rendered frame without converting it to a bitmap.
     * GPU renderers should bind the frame's native texture directly.
     */
    fun drawExternalFrame(
        frame: cn.enaium.compencil.graphics.ExternalFrame,
        destination: Rect = Rect(0f, 0f, size.width, size.height),
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        builder.drawExternalFrame(frame, translate(destination), source, alpha, filterQuality, blendMode)
    }

    fun drawImage(
        image: ImageBitmap,
        destination: Rect,
        colorFilter: ColorFilter?,
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        val drawable = if (colorFilter == null) image else image.colorFiltered(colorFilter)
        builder.drawImage(drawable, translate(destination), source, alpha, filterQuality, blendMode)
    }

    fun drawImage(
        image: ImageBitmap,
        srcOffset: IntOffset,
        srcSize: IntSize = IntSize(image.width, image.height),
        dstOffset: IntOffset = IntOffset.Zero,
        dstSize: IntSize = IntSize(size.width.roundToIntCompat(), size.height.roundToIntCompat()),
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        colorFilter: ColorFilter? = null,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (srcSize.width <= 0 || srcSize.height <= 0 || dstSize.width <= 0 || dstSize.height <= 0) return
        val source = Rect(
            srcOffset.x.toFloat(),
            srcOffset.y.toFloat(),
            (srcOffset.x + srcSize.width).toFloat(),
            (srcOffset.y + srcSize.height).toFloat(),
        )
        val destination = Rect(
            dstOffset.x.toFloat(),
            dstOffset.y.toFloat(),
            (dstOffset.x + dstSize.width).toFloat(),
            (dstOffset.y + dstSize.height).toFloat(),
        )
        drawImage(image, destination, colorFilter, source, alpha, filterQuality, blendMode)
    }

    fun drawImage(
        image: ImageBitmap,
        srcOffset: Offset,
        srcSize: Size = Size(image.width.toFloat(), image.height.toFloat()),
        dstOffset: Offset = Offset.Zero,
        dstSize: Size = this.size,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        colorFilter: ColorFilter? = null,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (srcSize.width <= 0f || srcSize.height <= 0f || dstSize.width <= 0f || dstSize.height <= 0f) return
        val source = Rect(srcOffset.x, srcOffset.y, srcOffset.x + srcSize.width, srcOffset.y + srcSize.height)
        val destination = Rect(dstOffset.x, dstOffset.y, dstOffset.x + dstSize.width, dstOffset.y + dstSize.height)
        drawImage(image, destination, colorFilter, source, alpha, filterQuality, blendMode)
    }

    /**
     * Runs [block] with [transform] applied to its local coordinates. The
     * transform is composed with the scope's origin and any enclosing
     * transform, so rotation and scale pivot around this scope's local axes.
     */
    fun withTransform(transform: Matrix, block: DrawScope.() -> Unit) {
        if (transform.isIdentity) {
            block()
            return
        }
        val composed = Matrix.translation(origin.x, origin.y) * transform * Matrix.translation(-origin.x, -origin.y)
        builder.pushTransform(composed)
        try {
            DrawScope(size, density, layoutDirection, builder, origin).block()
        } finally {
            builder.popTransform()
        }
    }

    /** Alias for [withTransform] matching the drawing API name. */
    fun transform(transform: Matrix, block: DrawScope.() -> Unit) = withTransform(transform, block)

    fun translate(left: Float, top: Float, block: DrawScope.() -> Unit) =
        withTransform(Matrix.translation(left, top), block)

    fun rotate(
        degrees: Float,
        pivot: Offset = Offset(size.width * 0.5f, size.height * 0.5f),
        block: DrawScope.() -> Unit,
    ) = withTransform(Matrix.rotationAroundPivot(degrees, pivot), block)

    fun scale(
        scaleX: Float,
        scaleY: Float = scaleX,
        pivot: Offset = Offset(size.width * 0.5f, size.height * 0.5f),
        block: DrawScope.() -> Unit,
    ) = withTransform(Matrix.scaleAroundPivot(scaleX, scaleY, pivot), block)

    private fun translate(rect: Rect): Rect = rect.translate(origin.x, origin.y)

    private fun translate(point: Offset): Offset = Offset(origin.x + point.x, origin.y + point.y)

    private fun translate(brush: Brush): Brush {
        if (brush is Brush.Solid) return brush
        return brush.transformed(Matrix.translation(origin.x, origin.y))
    }
}

/** A draw scope that exposes [drawContent] to wrap the node's inner modifier chain and children. */
class ContentDrawScope internal constructor(
    size: Size,
    density: Density,
    layoutDirection: LayoutDirection,
    builder: DisplayListBuilder,
    origin: Offset,
    private val content: () -> Unit,
) : DrawScope(size, density, layoutDirection, builder, origin) {

    /** Whether the inner content has already been drawn by this scope. */
    internal var contentDrawn: Boolean = false
        private set

    /** Invokes the node's inner modifier chain, leaf content, and children once. */
    fun drawContent() {
        contentDrawn = true
        content()
    }
}

/** The result of a [Modifier.drawWithCache] build block. */
interface DrawResult

private class DrawResultImpl(val draw: (ContentDrawScope) -> Unit) : DrawResult

/**
 * Build scope for [Modifier.drawWithCache]. The block runs when the node's
 * size, density, or layout direction changes, not on every draw pass.
 */
class CacheDrawScope internal constructor(
    val size: Size,
    private val sourceDensity: Density,
    val layoutDirection: LayoutDirection,
    internal val snapshotGeneration: Long = 0L,
) : Density {

    override val density: Float get() = sourceDensity.density
    override val fontScale: Float get() = sourceDensity.fontScale

    /** Draws [onDraw] behind the node's inner content. */
    fun onDrawBehind(onDraw: DrawScope.() -> Unit): DrawResult = DrawResultImpl { scope ->
        onDraw.invoke(scope)
        if (!scope.contentDrawn) scope.drawContent()
    }

    /** Draws [onDraw] around the node's inner content; call [ContentDrawScope.drawContent]. */
    fun onDrawWithContent(onDraw: ContentDrawScope.() -> Unit): DrawResult = DrawResultImpl { scope ->
        onDraw.invoke(scope)
    }
}

internal fun drawNode(node: UiNode, builder: DisplayListBuilder, clip: Rect) {
    if (node.placedFrame != node.composition.layoutFrame) return
    if (node is LayoutNode && !node.hasDrawModifiers) {
        drawChildren(node, builder, clip)
        return
    }
    drawModifiers(node, builder, 0, node.bounds, clip)
}

private fun intersectsClip(bounds: Rect, clip: Rect): Boolean =
    bounds.right > clip.left && bounds.bottom > clip.top &&
        bounds.left < clip.right && bounds.top < clip.bottom

private fun intersectsClipInflated(bounds: Rect, clip: Rect, margin: Float): Boolean =
    bounds.right + margin > clip.left && bounds.bottom + margin > clip.top &&
        bounds.left - margin < clip.right && bounds.top - margin < clip.bottom

private fun intersectsClip(node: UiNode, clip: Rect): Boolean {
    val left = node.absoluteX.toFloat()
    val top = node.absoluteY.toFloat()
    return left < clip.right && top < clip.bottom &&
        left + node.width > clip.left && top + node.height > clip.top
}

private fun intersectsClipInflated(node: UiNode, clip: Rect, margin: Float): Boolean {
    val left = node.absoluteX.toFloat()
    val top = node.absoluteY.toFloat()
    return left - margin < clip.right && top - margin < clip.bottom &&
        left + node.width + margin > clip.left && top + node.height + margin > clip.top
}

private fun drawModifiers(node: UiNode, builder: DisplayListBuilder, start: Int, outer: Rect, clip: Rect) {
    var bounds = outer
    val elements = node.modifierElements
    for (index in start until elements.size) {
        when (val element = elements[index]) {
            is LayoutModifier -> bounds = node.innerBounds(index) ?: return
            is BackgroundElement -> if (!bounds.isEmpty && intersectsClip(bounds, clip)) {
                drawBackground(node, builder, element, bounds, index)
            }
            is ShadowElement -> if (!bounds.isEmpty) {
                val reach = with(node.density) { element.elevation.toPx() }
                if (reach <= 0f || intersectsClip(bounds.inflate(reach, reach), clip)) {
                    drawShadow(node, builder, element, bounds, index)
                }
            }
            is DrawBehindElement -> if (!bounds.isEmpty && intersectsClip(bounds, clip)) {
                val scope = DrawScope(bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft)
                element.onDraw.invoke(scope)
            }
            is DrawWithContentElement -> {
                val scope = ContentDrawScope(
                    bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft,
                ) { drawModifiers(node, builder, index + 1, bounds, clip) }
                element.onDraw.invoke(scope)
                return
            }
            is DrawWithCacheElement -> {
                val scope = CacheDrawScope(
                    bounds.size, node.density, node.layoutDirection, node.composition.snapshotGeneration,
                )
                val result = element.result(scope)
                val content = ContentDrawScope(
                    bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft,
                ) { drawModifiers(node, builder, index + 1, bounds, clip) }
                if (result is DrawResultImpl) result.draw(content)
                return
            }
            is ClickableElement -> if (element.indication != null) {
                drawIndication(
                    node, builder, bounds, clip, index + 1,
                    element.indication, element.interactionSource,
                )
                return
            }
            is CombinedClickableElement -> if (element.indication != null) {
                drawIndication(
                    node, builder, bounds, clip, index + 1,
                    element.indication, element.interactionSource,
                )
                return
            }
            is SelectableElement -> if (element.indication != null) {
                drawIndication(
                    node, builder, bounds, clip, index + 1,
                    element.indication, element.interactionSource,
                )
                return
            }
            is ToggleableElement -> if (element.indication != null) {
                drawIndication(
                    node, builder, bounds, clip, index + 1,
                    element.indication, element.interactionSource,
                )
                return
            }
            is ClipToBoundsElement, is ClipElement -> {
                if (element is ClipToBoundsElement &&
                    clip.left >= bounds.left && clip.top >= bounds.top &&
                    clip.right <= bounds.right && clip.bottom <= bounds.bottom
                ) {
                    drawModifiers(node, builder, index + 1, bounds, clip)
                    return
                }
                val outline = (element as? ClipElement)?.let { outlineOf(node, index, it.shape, bounds) }
                val area = outline?.bounds?.translate(bounds.left, bounds.top) ?: bounds
                if (area.right <= clip.left || area.bottom <= clip.top ||
                    area.left >= clip.right || area.top >= clip.bottom
                ) return
                val intersection = when {
                    clip.left >= area.left && clip.top >= area.top &&
                        clip.right <= area.right && clip.bottom <= area.bottom -> clip
                    area.left >= clip.left && area.top >= clip.top &&
                        area.right <= clip.right && area.bottom <= clip.bottom -> area
                    else -> area.intersect(clip)
                }
                if (intersection.isEmpty) return
                if (outline == null) builder.pushClip(bounds) else pushOutlineClip(builder, outline, bounds)
                drawModifiers(node, builder, index + 1, bounds, intersection)
                builder.popClip()
                return
            }
            is AlphaElement -> {
                if (element.alpha <= 0f) return
                if (element.alpha < 1f) {
                    // Compose's Modifier.alpha renders into a bounds-sized layer and clips
                    // implicitly; content outside the composable bounds is omitted.
                    val layerBounds = bounds.intersect(clip)
                    if (layerBounds.isEmpty) return
                    val inner = DisplayListBuilder()
                    drawModifiers(node, inner, index + 1, bounds, layerBounds)
                    val innerList = inner.build()
                    if (innerList.commands.size == 1) {
                        // A single draw needs no offscreen group-alpha texture.
                        builder.append(innerList, element.alpha)
                    } else {
                        builder.drawLayer(layerBounds, innerList, null, element.alpha)
                    }
                    return
                }
            }
            is BackdropBlurElement -> {
                if (element.radius.value > 0f) {
                    val radius = with(node.density) { element.radius.toPx() }
                    builder.drawBackdropBlur(bounds.intersect(clip), radius, radius)
                }
            }
            is ScaleElement -> {
                if (element.scaleX != 1f || element.scaleY != 1f) {
                    val center = cn.enaium.compencil.geometry.Offset(
                        bounds.left + bounds.width / 2f,
                        bounds.top + bounds.height / 2f,
                    )
                    builder.pushTransform(
                        cn.enaium.compencil.geometry.Matrix.scaleAroundPivot(
                            element.scaleX, element.scaleY, center,
                        ),
                    )
                    drawModifiers(node, builder, index + 1, bounds, clip)
                    builder.popTransform()
                } else {
                    drawModifiers(node, builder, index + 1, bounds, clip)
                }
                return
            }
            is RotateElement -> {
                if (element.degrees != 0f) {
                    val center = cn.enaium.compencil.geometry.Offset(
                        bounds.left + bounds.width / 2f,
                        bounds.top + bounds.height / 2f,
                    )
                    builder.pushTransform(
                        cn.enaium.compencil.geometry.Matrix.rotationAroundPivot(
                            element.degrees, center,
                        ),
                    )
                    drawModifiers(node, builder, index + 1, bounds, clip)
                    builder.popTransform()
                } else {
                    drawModifiers(node, builder, index + 1, bounds, clip)
                }
                return
            }
            is CapturedLayerElement -> {
                val layerBounds = bounds.intersect(clip)
                if (layerBounds.isEmpty) return
                if (element.visible) {
                    val inner = DisplayListBuilder()
                    drawModifiers(node, inner, index + 1, bounds, layerBounds)
                    val commands = inner.build()
                    element.holder.commands = commands
                    element.holder.bounds = layerBounds
                    val transform = capturedTransform(layerBounds, element.offsetY, element.scale)
                    builder.drawLayer(capturedBounds(layerBounds, transform), commands.transformed(transform), null, element.alpha)
                } else {
                    val commands = element.holder.commands
                    if (commands != null && !commands.isEmpty) {
                        val transform = capturedTransform(layerBounds, element.offsetY, element.scale)
                        builder.drawLayer(capturedBounds(layerBounds, transform), commands.transformed(transform), null, element.alpha)
                    }
                }
                return
            }
            is BlurElement -> {
                val clipped = element.edgeTreatment.shape != null
                val tileMode = if (clipped) TileMode.Clamp else TileMode.Decal
                val sigmaX = with(node.density) { element.radiusX.toPx() }
                val sigmaY = with(node.density) { element.radiusY.toPx() }
                drawBlurLayer(node, builder, index, bounds, clip, element.edgeTreatment,
                    ImageFilter.Blur(sigmaX, sigmaY, tileMode), 1f)
                return
            }
            is SpecBlurElement -> {
                val clipped = element.edgeTreatment.shape != null
                val tileMode = if (clipped) TileMode.Clamp else TileMode.Decal
                drawBlurLayer(node, builder, index, bounds, clip, element.edgeTreatment,
                    ImageFilter.ProgressiveBlur(element.blurRadiusSpec, node.density.density, tileMode, element.grainIntensity),
                    element.alpha)
                return
            }
            is ProgressiveBlurElement -> {
                val scope = BlurScopeImpl(
                    node.density,
                    DpSize(Dp(bounds.width / node.density.density), Dp(bounds.height / node.density.density)),
                )
                scope.reset()
                element.block(scope)
                val clipped = scope.edgeTreatment.shape != null
                val tileMode = if (clipped) TileMode.Clamp else TileMode.Decal
                drawBlurLayer(node, builder, index, bounds, clip, scope.edgeTreatment,
                    ImageFilter.ProgressiveBlur(scope.blurRadiusSpec, node.density.density, tileMode, scope.grainIntensity),
                    scope.alpha)
                return
            }
            is GraphicsLayerElement -> {
                val scope = element.resolveScope(node.density)
                val layerAlpha = scope.alpha.coerceIn(0f, 1f)
                if (layerAlpha <= 0f) return
                val baseBounds = bounds.intersect(clip)
                if (baseBounds.isEmpty) return
                val hasTransform = scope.scaleX != 1f || scope.scaleY != 1f ||
                    scope.rotationX != 0f || scope.rotationY != 0f ||
                    scope.rotationZ != 0f || scope.translationX != 0f || scope.translationY != 0f
                val pivot = Offset(
                    bounds.left + bounds.width * scope.transformOrigin.pivotFractionX,
                    bounds.top + bounds.height * scope.transformOrigin.pivotFractionY,
                )
                val transform = if (hasTransform) {
                    // Axis rotations are projected to the affine 2D plane; cos(angle) preserves
                    // edge-on flips while the display-list renderer stays a 2D pipeline.
                    val rotationX = cos(scope.rotationX * PI.toFloat() / 180f)
                    val rotationY = cos(scope.rotationY * PI.toFloat() / 180f)
                    Matrix.translation(scope.translationX, scope.translationY) *
                        Matrix.scaleAroundPivot(rotationY, rotationX, pivot) *
                        Matrix.rotationAroundPivot(scope.rotationZ, pivot) *
                        Matrix.scaleAroundPivot(scope.scaleX, scope.scaleY, pivot)
                } else {
                    Matrix.Identity
                }
                val renderFilter = when (val current = scope.filter) {
                    is cn.enaium.compencil.graphics.BlurEffect -> current.toBlur(node.density.density)
                    else -> current
                }
                val layerColorFilter = scope.colorFilter
                val filter = when {
                    layerColorFilter == null -> renderFilter
                    renderFilter == null -> ImageFilter.Color(layerColorFilter)
                    else -> ImageFilter.Chain(outer = renderFilter, inner = ImageFilter.Color(layerColorFilter))
                }
                val layerBlendMode = scope.blendMode
                val shadowPx = with(node.density) { scope.shadowElevation.toPx() }
                val needsGroupAlphaLayer = layerAlpha < 1f &&
                    scope.compositingStrategy != CompositingStrategy.ModulateAlpha
                val canFlatten = filter == null && layerBlendMode == BlendMode.SrcOver &&
                    shadowPx <= 0f && !needsGroupAlphaLayer &&
                    scope.compositingStrategy != CompositingStrategy.Offscreen
                if (canFlatten) {
                    if (layerAlpha < 1f) builder.pushAlpha(layerAlpha)
                    if (!transform.isIdentity) builder.pushTransform(transform)
                    if (scope.clip) {
                        val outline = outlineOf(node, index, scope.shape, bounds)
                        pushOutlineClip(builder, outline, bounds)
                    }
                    try {
                        drawModifiers(node, builder, index + 1, bounds, baseBounds)
                    } finally {
                        if (scope.clip) builder.popClip()
                        if (!transform.isIdentity) builder.popTransform()
                        if (layerAlpha < 1f) builder.popAlpha()
                    }
                    return
                }
                if (shadowPx > 0f) {
                    val outline = outlineOf(node, index, scope.shape, bounds)
                    val ambient = scope.ambientShadowColor
                    val spot = scope.spotShadowColor
                    if (ambient == spot) {
                        drawShadowOutline(node, builder, outline, bounds, spot, shadowPx, transform = transform)
                    } else {
                        drawShadowOutline(node, builder, outline, bounds, ambient, shadowPx * 1.25f, transform = transform)
                        drawShadowOutline(node, builder, outline, bounds, spot, shadowPx * 0.85f, transform = transform)
                    }
                }
                val inner = DisplayListBuilder()
                val outline = if (scope.clip) outlineOf(node, index, scope.shape, bounds) else null
                if (outline != null) pushOutlineClip(inner, outline, bounds)
                drawModifiers(node, inner, index + 1, bounds, if (scope.clip) baseBounds else clip)
                if (outline != null) inner.popClip()
                val innerList = inner.build()
                val nodeBounds = capturedBounds(bounds, transform)
                val contentBounds = if (scope.clip) {
                    nodeBounds
                } else {
                    capturedBounds(innerContentBounds(innerList, bounds), transform)
                }
                val layerBounds = contentBounds.intersect(clip)
                if (layerBounds.isEmpty) return
                if (filter == null && layerBlendMode == BlendMode.SrcOver && innerList.commands.size == 1) {
                    // A single draw is mathematically identical with direct alpha and
                    // avoids allocating and compositing an offscreen GPU layer.
                    if (!transform.isIdentity) builder.pushTransform(transform)
                    builder.append(innerList, layerAlpha)
                    if (!transform.isIdentity) builder.popTransform()
                    return
                }
                val content = if (transform.isIdentity) innerList else innerList.transformed(transform)
                builder.drawLayer(layerBounds, content, filter, layerAlpha, layerBlendMode)
                return
            }
            is BorderElement -> {
                drawModifiers(node, builder, index + 1, bounds, clip)
                val borderWidth = with(node.density) { element.width.toPx() }
                if (!bounds.isEmpty && borderWidth > 0f &&
                    intersectsClipInflated(bounds, clip, borderWidth * 0.5f)
                ) {
                    val outline = outlineOf(node, index, element.shape, bounds)
                    val width = borderWidth
                    val brush = element.brush
                    if (brush != null) {
                        val path = outlinePath(outline)
                        val stroke = path.strokeOutline(Stroke(width = width))
                        builder.drawPath(
                            stroke.transformed(Matrix.translation(bounds.left, bounds.top)),
                            brush,
                            1f,
                        )
                    } else if (outline is Outline.Rectangle || outline is Outline.RoundedRectangle) {
                        builder.drawBorder(outline.bounds.translate(bounds.left, bounds.top), outline.cornerRadius(),
                            element.color, width)
                    } else {
                        val stroke = outlinePath(outline).strokeOutline(Stroke(width = width))
                        builder.drawPath(
                            stroke.transformed(Matrix.translation(bounds.left, bounds.top)),
                            Brush.Solid(element.color),
                            1f,
                        )
                    }
                }
                return
            }
        }
    }
    if (node !is LayoutNode && !bounds.isEmpty) {
        if ((node is TextNode || node is CanvasNode || (node is ImageNode && node.clipToBounds)) &&
            !intersectsClip(bounds, clip)
        ) {
            drawChildren(node, builder, clip)
            return
        }
        if (node is TextNode && node.drawContentFast(builder, bounds)) {
            drawChildren(node, builder, clip)
            return
        }
        node.drawContent(DrawScope(bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft))
    }
    drawChildren(node, builder, clip)
}

private fun drawChildren(node: UiNode, builder: DisplayListBuilder, clip: Rect) {
    val children = node.children
    val margin = node.density.density * 32f
    if (children.size <= 1) {
        for (index in children.indices) {
            val child = children[index]
            val placed = child.placedFrame == child.composition.layoutFrame
            val visible = !placed || child.width <= 0 || child.height <= 0 || intersectsClip(child, clip)
            if (child.drawVisible != visible) child.drawVisible = visible
            if (!placed) continue
            if (!intersectsClipInflated(child, clip, margin)) continue
            drawNode(child, builder, clip)
        }
        return
    }
    var hasZIndex = false
    for (index in children.indices) {
        if (children[index].zIndex != 0f) {
            hasZIndex = true
            break
        }
    }
    if (!hasZIndex) {
        for (index in children.indices) {
            val child = children[index]
            val placed = child.placedFrame == child.composition.layoutFrame
            val visible = !placed || child.width <= 0 || child.height <= 0 || intersectsClip(child, clip)
            if (child.drawVisible != visible) child.drawVisible = visible
            if (!placed) continue
            if (!intersectsClipInflated(child, clip, margin)) continue
            drawNode(child, builder, clip)
        }
        return
    }
    val ordered = children.sortedBy { it.zIndex }
    for (index in ordered.indices) {
        val child = ordered[index]
        val placed = child.placedFrame == child.composition.layoutFrame
        val visible = !placed || child.width <= 0 || child.height <= 0 || intersectsClip(child, clip)
        if (child.drawVisible != visible) child.drawVisible = visible
        drawNode(child, builder, clip)
    }
}

private class BlurScopeImpl(
    private val currentDensity: Density,
    override val size: DpSize,
) : BlurScope {
    override val density: Float get() = currentDensity.density
    override val fontScale: Float get() = currentDensity.fontScale
    override var blurRadiusSpec: BlurRadiusSpec = BlurRadiusSpec.Uniform(Dp.Zero)
    override var edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle
    override var alpha: Float = 1f
    override var grainIntensity: Float = 0f

    fun reset() {
        blurRadiusSpec = BlurRadiusSpec.Uniform(Dp.Zero)
        edgeTreatment = BlurredEdgeTreatment.Rectangle
        alpha = 1f
        grainIntensity = 0f
    }
}

private fun drawBlurLayer(
    node: UiNode,
    builder: DisplayListBuilder,
    index: Int,
    bounds: Rect,
    clip: Rect,
    edge: BlurredEdgeTreatment,
    filter: ImageFilter,
    alpha: Float,
) {
    val outline = edge.shape?.let { outlineOf(node, index, it, bounds) }
    val area = outline?.bounds?.translate(bounds.left, bounds.top) ?: bounds
    val layerBounds = area.intersect(clip)
    if (layerBounds.isEmpty) return
    val inner = DisplayListBuilder()
    drawModifiers(node, inner, index + 1, bounds, layerBounds)
    if (outline != null) {
        pushOutlineClip(builder, outline, bounds)
        builder.drawLayer(layerBounds, inner.build(), filter, alpha)
        builder.popClip()
    } else {
        builder.drawLayer(layerBounds, inner.build(), filter, alpha)
    }
}

private fun capturedTransform(bounds: Rect, offsetY: Float, scale: Float): Matrix {
    if (offsetY == 0f && scale == 1f) return Matrix()
    val center = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
    return Matrix.translation(0f, offsetY) * Matrix.scaleAroundPivot(scale, scale, center)
}

/**
 * Conservative bounds of the actual geometry emitted by a captured layer.
 *
 * Using the parent clip as the layer bounds made every unclipped filtered or
 * shadowed node allocate a full-viewport texture. The emitted commands already
 * contain their absolute coordinates and nested transforms, so their union is
 * the tight texture region needed for filtering/compositing.
 */
private fun innerContentBounds(list: DisplayList, fallback: Rect): Rect {
    if (list.isEmpty) return fallback
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var matrix = Matrix.Identity
    val transforms = ArrayList<Matrix>()

    fun include(rect: Rect) {
        if (rect.isEmpty) return
        val mapped = if (matrix.isIdentity) rect else {
            val a = matrix.map(Offset(rect.left, rect.top))
            val b = matrix.map(Offset(rect.right, rect.top))
            val c = matrix.map(Offset(rect.right, rect.bottom))
            val d = matrix.map(Offset(rect.left, rect.bottom))
            Rect(
                minOf(a.x, b.x, c.x, d.x),
                minOf(a.y, b.y, c.y, d.y),
                maxOf(a.x, b.x, c.x, d.x),
                maxOf(a.y, b.y, c.y, d.y),
            )
        }
        minX = minOf(minX, mapped.left)
        minY = minOf(minY, mapped.top)
        maxX = maxOf(maxX, mapped.right)
        maxY = maxOf(maxY, mapped.bottom)
    }

    val commands = list.commands
    for (index in commands.indices) {
        val command = commands[index]
        when (command) {
            is DrawCommand.PushTransform -> {
                transforms.add(matrix)
                matrix *= command.matrix
            }
            DrawCommand.PopTransform -> if (transforms.isNotEmpty()) {
                matrix = transforms.removeAt(transforms.lastIndex)
            }
            is DrawCommand.DrawRect -> include(command.rect)
            is DrawCommand.DrawRoundRect -> include(command.rect)
            is DrawCommand.DrawCircle -> {
                val r = command.radius
                include(Rect(command.center.x - r, command.center.y - r, command.center.x + r, command.center.y + r))
            }
            is DrawCommand.DrawPath -> include(command.path.bounds())
            is DrawCommand.DrawLine -> {
                val half = command.width * 0.5f
                include(Rect(
                    minOf(command.from.x, command.to.x) - half,
                    minOf(command.from.y, command.to.y) - half,
                    maxOf(command.from.x, command.to.x) + half,
                    maxOf(command.from.y, command.to.y) + half,
                ))
            }
            is DrawCommand.DrawBorder -> include(command.rect.inflate(command.width * 0.5f))
            is DrawCommand.DrawText -> {
                val layout = command.layout
                include(Rect(
                    command.origin.x,
                    command.origin.y,
                    command.origin.x + layout.width,
                    command.origin.y + layout.height,
                ))
            }
            is DrawCommand.DrawImage -> include(command.destination)
            is DrawCommand.DrawExternalFrame -> include(command.destination)
            is DrawCommand.DrawShadow -> include(
                command.rect.inflate(command.blurRadius + command.spread)
                    .translate(command.offsetX, command.offsetY),
            )
            is DrawCommand.DrawBackdropBlur -> include(command.bounds)
            is DrawCommand.DrawLayer -> include(command.bounds)
            is DrawCommand.PushClip, DrawCommand.PopClip, is DrawCommand.PushClipPath,
            is DrawCommand.PushAlpha, DrawCommand.PopAlpha -> Unit
        }
    }
    if (minX > maxX || minY > maxY) return fallback
    val content = Rect(minX, minY, maxX, maxY)
    return Rect(
        minOf(fallback.left, content.left),
        minOf(fallback.top, content.top),
        maxOf(fallback.right, content.right),
        maxOf(fallback.bottom, content.bottom),
    )
}

private fun capturedBounds(bounds: Rect, matrix: Matrix): Rect {
    if (matrix.isIdentity) return bounds
    val points = listOf(
        matrix.map(Offset(bounds.left, bounds.top)),
        matrix.map(Offset(bounds.right, bounds.top)),
        matrix.map(Offset(bounds.right, bounds.bottom)),
        matrix.map(Offset(bounds.left, bounds.bottom)),
    )
    return Rect(
        points.minOf { it.x }, points.minOf { it.y },
        points.maxOf { it.x }, points.maxOf { it.y },
    )
}

private fun outlinePath(outline: Outline): Path = when (outline) {
    is Outline.Rectangle -> Path().addRect(outline.rect)
    is Outline.RoundedRectangle -> Path().addRoundRect(outline.rect, outline.cornerRadius)
    is Outline.Arbitrary -> outline.path.copy()
}

private fun outlineOf(node: UiNode, index: Int, shape: Shape, bounds: Rect): Outline {
    val density = node.density
    val direction = node.layoutDirection
    var cache = node.outlineCache
    if (cache == null) {
        cache = arrayOfNulls(node.modifierElements.size.coerceAtLeast(index + 1))
        node.outlineCache = cache
    } else if (index >= cache.size) {
        cache = cache.copyOf(maxOf(index + 1, cache.size * 2))
        node.outlineCache = cache
    }
    val width = bounds.width
    val height = bounds.height
    val cached = cache[index]
    if (cached != null &&
        cached.width == width && cached.height == height &&
        cached.density == density && cached.direction == direction &&
        (cached.shape === shape || cached.shape == shape)
    ) {
        return cached.outline
    }
    val outline = shape.createOutline(Size(width, height), direction, density)
    cache[index] = CachedOutline(shape, width, height, density, direction, outline)
    return outline
}

private fun Outline?.cornerRadius(): GfxCornerRadius = (this as? Outline.RoundedRectangle)?.cornerRadius ?: GfxCornerRadius.Zero

private fun pushOutlineClip(builder: DisplayListBuilder, outline: Outline, bounds: Rect) {
    val origin = Matrix.translation(bounds.left, bounds.top)
    when (outline) {
        is Outline.Rectangle -> builder.pushClip(outline.rect.translate(bounds.left, bounds.top))
        is Outline.RoundedRectangle ->
            builder.pushClip(outline.rect.translate(bounds.left, bounds.top), outline.cornerRadius)
        is Outline.Arbitrary ->
            builder.pushClipPath(outline.path.transformed(origin), outline.path.fillType)
    }
}

private fun drawIndication(
    node: UiNode,
    builder: DisplayListBuilder,
    bounds: Rect,
    clip: Rect,
    nextIndex: Int,
    indication: Indication,
    interactionSource: MutableInteractionSource,
) {
    drawModifiers(node, builder, nextIndex, bounds, clip)
    val visible = bounds.intersect(clip)
    if (visible.isEmpty || bounds.isEmpty) return
    builder.pushClip(visible)
    try {
        val scope = DrawScope(bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft)
        with(indication) {
            scope.drawIndication(interactionSource, bounds.size, 1f)
        }
    } finally {
        builder.popClip()
    }
}

private fun drawShadowOutline(
    node: UiNode,
    builder: DisplayListBuilder,
    outline: Outline,
    bounds: Rect,
    color: Color,
    blur: Float,
    transform: Matrix = Matrix.Identity,
) {
    if (blur <= 0f || color.alpha == 0) return
    val area = outline.bounds.translate(bounds.left, bounds.top)
    if (outline is Outline.Arbitrary) {
        val localToDevice = Matrix.translation(bounds.left, bounds.top)
        val path = outline.path.transformed(transform * localToDevice)
        val content = DisplayListBuilder().apply {
            drawPath(path, Brush.Solid(color))
        }.build()
        val sigma = blur * 0.5f
        builder.drawLayer(path.bounds(), content, ImageFilter.Blur(sigma, sigma, TileMode.Decal), 1f)
        return
    }
    val shadowRect = capturedBounds(area, transform)
    builder.drawShadow(shadowRect, outline.cornerRadius(), color, blur)
}

private fun drawBackground(node: UiNode, builder: DisplayListBuilder, element: BackgroundElement, bounds: Rect, index: Int) {
    val brush = if (element.brush is Brush.Solid) element.brush
        else element.brush.transformed(Matrix.translation(bounds.left, bounds.top))
    when (val outline = outlineOf(node, index, element.shape, bounds)) {
        is Outline.Rectangle -> builder.drawRect(outline.rect.translate(bounds.left, bounds.top), brush)
        is Outline.RoundedRectangle -> builder.drawRoundRect(outline.rect.translate(bounds.left, bounds.top), outline.cornerRadius, brush)
        is Outline.Arbitrary -> builder.drawPath(outline.path.transformed(Matrix.translation(bounds.left, bounds.top)), brush)
    }
}

private fun drawShadow(node: UiNode, builder: DisplayListBuilder, element: ShadowElement, bounds: Rect, index: Int) {
    val blur = with(node.density) { element.elevation.toPx() }
    if (blur <= 0f) return
    val outline = outlineOf(node, index, element.shape, bounds)
    if (element.ambientColor == element.spotColor) {
        drawShadowOutline(node, builder, outline, bounds, element.spotColor, blur)
    } else {
        drawShadowOutline(node, builder, outline, bounds, element.ambientColor, blur * 1.25f)
        drawShadowOutline(node, builder, outline, bounds, element.spotColor, blur * 0.85f)
    }
}

internal fun UiNode.semanticsTree(clip: Rect): SemanticsNode? {
    if (placedFrame != composition.layoutFrame) return null
    if (clip.isEmpty) return null
    val visible = componentBounds(clip)
    val elements = modifierElements
    val field = this as? BasicTextFieldNode
    val clearAndSet = elements.filterIsInstance<ClearAndSetSemanticsElement>().firstOrNull()
    val explicit = explicitSemantics()
    val click = clickTarget()
    val elementSemantics = clickElementSemantics()
    val modal = elements.any { it is ModalElement }
    val properties = if (clearAndSet != null) {
        clearAndSet.properties
    } else {
        val declared = mergeSemanticsProperties(explicit, elementSemantics)
        when {
            declared == null -> field?.semanticsProperties ?: when {
                this is TextNode -> SemanticsProperties(label = text, text = text)
                modal -> SemanticsProperties(role = SemanticsRole.Dialog)
                else -> null
            }
            this is TextNode && declared.label == null && declared.text == null -> declared.copy(
                label = text,
                text = text,
            )
            modal && declared.role == null -> declared.copy(role = SemanticsRole.Dialog)
            else -> declared
        }
    }
    if (properties?.invisibleToUser == true || properties?.hideFromAccessibility == true) return null
    val mergeDescendants = clearAndSet != null || properties?.mergeDescendants == true
    val childClip = contentClip(clip)
    val descendants = if (childClip.isEmpty || clearAndSet != null) {
        emptyList()
    } else {
        val result = ArrayList<SemanticsNode>(children.size + 1)
        if (this === composition.root && composition.overlayRoot.children.isNotEmpty()) {
            composition.overlayRoot.semanticsTree(childClip)?.let(result::add)
        }
        for (index in children.indices) children[index].semanticsTree(childClip)?.let(result::add)
        result
    }
    if (visible.isEmpty) {
        if (descendants.isEmpty()) return null
        val union = Rect(descendants.minOf { it.bounds.left }, descendants.minOf { it.bounds.top },
            descendants.maxOf { it.bounds.right }, descendants.maxOf { it.bounds.bottom })
        return SemanticsNode(tag, union, SemanticsProperties(), descendants, id = semanticsId)
    }
    if (properties == null && descendants.isEmpty() && click == null && focusableElement() == null) return null
    val original = properties ?: SemanticsProperties()
    val own = if (mergeDescendants) mergeDescendantSemantics(original, descendants) else original
    val disabled = own.disabled == true || click?.enabled == false || field?.enabled == false
    val action = own.onClick ?: click?.onClick
    val descendantLabels = descendants.mapNotNull { it.accessibleLabel() }.joinToString(" ").ifEmpty { null }
    val focusable = isFocusTarget() || modal
    val label = own.label ?: field?.placeholder
        ?: if (mergeDescendants || action != null) descendantLabels else null
    val ownAction = original.onClick != null || click?.onClick != null
    val resolvedClick: (() -> Unit)? = when {
        disabled || action == null -> null
        ownAction -> ({ activate() })
        else -> action
    }
    val resolvedLongClick: (() -> Unit)? = if (disabled) null else own.onLongClick?.let { callback ->
        {
            if (composition.inputDispatcher.inScope(this) && !visibleBounds().isEmpty) callback()
        }
    }
    val focusRequest = if (focusable && !disabled) {
        ({ composition.requestFocus(this) })
    } else if (mergeDescendants) {
        descendants.firstNotNullOfOrNull { it.requestFocus }
    } else {
        null
    }
    val focused = composition.focusedNode === this || own.focused ||
        (mergeDescendants && descendants.any { it.focused })
    val editor = field?.inputState ?: if (mergeDescendants) descendants.firstNotNullOfOrNull { it.editor } else null
    val finalProperties = own.copy(
        role = own.role ?: field?.semanticsProperties?.role ?: when {
            modal -> SemanticsRole.Dialog
            own.selected == null && own.checked == null && own.toggleableState == null && action != null ->
                SemanticsRole.Button
            else -> null
        },
        label = label,
        disabled = if (disabled) true else own.disabled,
        onClick = resolvedClick,
        onLongClick = resolvedLongClick,
        text = own.text ?: field?.value,
        editableText = own.editableText ?: field?.value,
        inputText = own.inputText ?: field?.value,
        editable = own.editable || field != null,
        focused = focused,
        onDismiss = if (disabled) null else own.onDismiss,
        onSetText = if (disabled) null else own.onSetText,
        onInsertTextAtCursor = if (disabled) null else own.onInsertTextAtCursor,
        onCopy = if (disabled) null else own.onCopy,
        onPaste = if (disabled) null else own.onPaste,
        onCut = if (disabled) null else own.onCut,
        onSelectAll = if (disabled) null else own.onSelectAll,
        onImeAction = if (disabled) null else own.onImeAction,
        onScrollBy = if (disabled) null else own.onScrollBy,
    )
    return SemanticsNode(
        tag = tag,
        bounds = visible,
        properties = finalProperties,
        children = if (mergeDescendants) emptyList() else descendants,
        id = semanticsId,
        focused = focused,
        requestFocus = focusRequest,
        editor = editor,
    )
}

private fun mergeDescendantSemantics(
    own: SemanticsProperties,
    descendants: List<SemanticsNode>,
): SemanticsProperties {
    if (descendants.isEmpty()) return own
    val actions = LinkedHashMap<String, () -> Boolean>()
    for (child in descendants) actions.putAll(child.properties.customActions)
    actions.putAll(own.customActions)
    return own.copy(
        role = own.role ?: descendants.firstNotNullOfOrNull { it.properties.role },
        label = own.label ?: descendants.mapNotNull { it.accessibleLabel() }.joinToString(" ").ifEmpty { null },
        contentDescription = own.contentDescription
            ?: descendants.mapNotNull { it.properties.contentDescription }.joinToString(" ").ifEmpty { null },
        stateDescription = own.stateDescription
            ?: descendants.firstNotNullOfOrNull { it.properties.stateDescription },
        selected = own.selected ?: descendants.firstNotNullOfOrNull { it.properties.selected },
        disabled = if (own.disabled == true || descendants.any { it.properties.disabled == true }) true else own.disabled,
        checked = own.checked ?: descendants.firstNotNullOfOrNull { it.properties.checked },
        toggleableState = own.toggleableState
            ?: descendants.firstNotNullOfOrNull { it.properties.toggleableState },
        onClick = own.onClick ?: descendants.firstNotNullOfOrNull { it.properties.onClick },
        text = own.text ?: descendants.firstNotNullOfOrNull { it.properties.text },
        editableText = own.editableText ?: descendants.firstNotNullOfOrNull { it.properties.editableText },
        testTag = own.testTag ?: descendants.firstNotNullOfOrNull { it.properties.testTag },
        heading = own.heading || descendants.any { it.properties.heading },
        progressBarRangeInfo = own.progressBarRangeInfo
            ?: descendants.firstNotNullOfOrNull { it.properties.progressBarRangeInfo },
        collectionInfo = own.collectionInfo ?: descendants.firstNotNullOfOrNull { it.properties.collectionInfo },
        collectionItemInfo = own.collectionItemInfo
            ?: descendants.firstNotNullOfOrNull { it.properties.collectionItemInfo },
        error = own.error ?: descendants.firstNotNullOfOrNull { it.properties.error },
        maxTextLength = own.maxTextLength ?: descendants.firstNotNullOfOrNull { it.properties.maxTextLength },
        horizontalScrollAxisRange = own.horizontalScrollAxisRange
            ?: descendants.firstNotNullOfOrNull { it.properties.horizontalScrollAxisRange },
        verticalScrollAxisRange = own.verticalScrollAxisRange
            ?: descendants.firstNotNullOfOrNull { it.properties.verticalScrollAxisRange },
        focused = own.focused || descendants.any { it.focused || it.properties.focused },
        editable = own.editable || descendants.any { it.properties.editable },
        password = own.password || descendants.any { it.properties.password },
        isTraversalGroup = own.isTraversalGroup || descendants.any { it.properties.isTraversalGroup },
        liveRegion = own.liveRegion ?: descendants.firstNotNullOfOrNull { it.properties.liveRegion },
        paneTitle = own.paneTitle ?: descendants.firstNotNullOfOrNull { it.properties.paneTitle },
        inputText = own.inputText ?: descendants.firstNotNullOfOrNull { it.properties.inputText },
        onLongClick = own.onLongClick ?: descendants.firstNotNullOfOrNull { it.properties.onLongClick },
        onDismiss = own.onDismiss ?: descendants.firstNotNullOfOrNull { it.properties.onDismiss },
        onSetText = own.onSetText ?: descendants.firstNotNullOfOrNull { it.properties.onSetText },
        onInsertTextAtCursor = own.onInsertTextAtCursor
            ?: descendants.firstNotNullOfOrNull { it.properties.onInsertTextAtCursor },
        onCopy = own.onCopy ?: descendants.firstNotNullOfOrNull { it.properties.onCopy },
        onPaste = own.onPaste ?: descendants.firstNotNullOfOrNull { it.properties.onPaste },
        onCut = own.onCut ?: descendants.firstNotNullOfOrNull { it.properties.onCut },
        onSelectAll = own.onSelectAll ?: descendants.firstNotNullOfOrNull { it.properties.onSelectAll },
        onImeAction = own.onImeAction ?: descendants.firstNotNullOfOrNull { it.properties.onImeAction },
        onScrollBy = own.onScrollBy ?: descendants.firstNotNullOfOrNull { it.properties.onScrollBy },
        customActions = actions,
    )
}

private fun SemanticsNode.accessibleLabel(): String? =
    properties.label ?: properties.contentDescription ?: properties.text
        ?: children.mapNotNull { it.accessibleLabel() }.joinToString(" ").ifEmpty { null }


/** Composites the layer using [blendMode], equivalent to `graphicsLayer { this.blendMode = blendMode }`. */
fun Modifier.graphicsLayer(
    alpha: Float,
    filter: ImageFilter?,
    blendMode: BlendMode,
): Modifier = then(
    GraphicsLayerElement(
        alpha = alpha.coerceIn(0f, 1f),
        filter = filter,
        block = { this.blendMode = blendMode },
    ),
)

/** Composites the layer using [blendMode]. */
fun Modifier.graphicsLayer(blendMode: BlendMode): Modifier = then(
    GraphicsLayerElement(block = { this.blendMode = blendMode }),
)

/** Composites the layer using [colorFilter], [filter], and [blendMode]. */
fun Modifier.graphicsLayer(
    alpha: Float = 1f,
    filter: ImageFilter? = null,
    colorFilter: ColorFilter?,
    blendMode: BlendMode = BlendMode.SrcOver,
): Modifier = then(
    GraphicsLayerElement(
        alpha = alpha.coerceIn(0f, 1f),
        filter = filter,
        block = {
            this.colorFilter = colorFilter
            this.blendMode = blendMode
        },
    ),
)

internal fun DrawScope.roundToInt(value: Float): Int = value.roundToIntCompat()
