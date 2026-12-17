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
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.geometry.CornerRadius as GfxCornerRadius
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.strokeOutline
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.transformed

/**
 * A drawing surface scoped to a node. Coordinates passed to drawing functions
 * are local to the node; the scope translates them to device pixels.
 */
class DrawScope internal constructor(
    val size: Size,
    val density: Density,
    val layoutDirection: LayoutDirection,
    private val builder: DisplayListBuilder,
    private val origin: Offset,
) {

    fun drawRect(rect: Rect, brush: Brush, alpha: Float = 1f) {
        builder.drawRect(if (origin.x == 0f && origin.y == 0f) rect else translate(rect), translate(brush), alpha)
    }

    fun drawRect(rect: Rect, color: Color, alpha: Float = 1f) {
        builder.drawRect(if (origin.x == 0f && origin.y == 0f) rect else translate(rect), color, alpha)
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: Float,
        color: Color,
        alpha: Float = 1f,
    ) {
        builder.drawRoundRect(
            translate(rect),
            GfxCornerRadius.all(cornerRadius),
            Brush.Solid(color),
            alpha,
        )
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: GfxCornerRadius,
        brush: Brush,
        alpha: Float = 1f,
    ) {
        builder.drawRoundRect(translate(rect), cornerRadius, translate(brush), alpha)
    }

    fun drawCircle(center: Offset, radius: Float, color: Color, alpha: Float = 1f) {
        builder.drawCircle(Offset(origin.x + center.x, origin.y + center.y), radius, Brush.Solid(color), alpha)
    }

    fun drawPath(path: Path, color: Color, alpha: Float = 1f, fillType: PathFillType = path.fillType) {
        builder.drawPath(
            path.transformed(Matrix.translation(origin.x, origin.y)),
            Brush.Solid(color),
            alpha,
            fillType,
        )
    }

    fun drawPath(
        path: Path,
        brush: Brush,
        alpha: Float = 1f,
        fillType: PathFillType = path.fillType,
    ) {
        builder.drawPath(path.transformed(Matrix.translation(origin.x, origin.y)), translate(brush), alpha, fillType)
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

    fun drawLine(from: Offset, to: Offset, color: Color, width: Float = 1f, alpha: Float = 1f) {
        builder.drawLine(
            Offset(origin.x + from.x, origin.y + from.y),
            Offset(origin.x + to.x, origin.y + to.y),
            color,
            width,
            alpha,
        )
    }

    fun drawText(layout: TextLayout, color: Color, alpha: Float = 1f) {
        layout.colorMask?.let { colorLayer ->
            drawImage(
                colorLayer,
                destination = Rect(0f, 0f, colorLayer.width.toFloat(), colorLayer.height.toFloat()),
                alpha = alpha,
            )
        }
        builder.drawText(origin, layout, color, alpha)
    }

    fun drawImage(
        image: ImageBitmap,
        destination: Rect = Rect(0f, 0f, size.width, size.height),
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
    ) {
        builder.drawImage(image, translate(destination), source, alpha, filterQuality)
    }

    private fun translate(rect: Rect): Rect = rect.translate(origin.x, origin.y)

    private fun translate(brush: Brush): Brush =
        if (brush is Brush.Solid) brush else brush.transformed(Matrix.translation(origin.x, origin.y))
}

internal fun drawNode(node: UiNode, builder: DisplayListBuilder, clip: Rect) {
    if (node.placedFrame == node.composition.layoutFrame) drawModifiers(node, builder, 0, node.bounds, clip)
}

private fun drawModifiers(node: UiNode, builder: DisplayListBuilder, start: Int, outer: Rect, clip: Rect) {
    var bounds = outer
    val elements = node.modifierElements
    for (index in start until elements.size) {
        when (val element = elements[index]) {
            is LayoutModifier -> bounds = node.innerBounds(index) ?: return
            is BackgroundElement -> if (!bounds.isEmpty) drawBackground(node, builder, element, bounds)
            is ShadowElement -> if (!bounds.isEmpty) drawShadow(node, builder, element, bounds)
            is ClipToBoundsElement, is ClipElement -> {
                val outline = (element as? ClipElement)?.let { outlineOf(node, it.shape, bounds) }
                val area = outline?.bounds?.translate(bounds.left, bounds.top) ?: bounds
                val intersection = area.intersect(clip)
                if (intersection.isEmpty) return
                builder.pushClip(area, outline.cornerRadius())
                drawModifiers(node, builder, index + 1, bounds, intersection)
                builder.popClip()
                return
            }
            is AlphaElement -> {
                if (element.alpha <= 0f) return
                if (element.alpha < 1f) {
                    builder.pushAlpha(element.alpha)
                    drawModifiers(node, builder, index + 1, bounds, clip)
                    builder.popAlpha()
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
                val layerBounds = bounds.intersect(clip)
                if (layerBounds.isEmpty) return
                val inner = DisplayListBuilder()
                drawModifiers(node, inner, index + 1, bounds, layerBounds)
                builder.drawLayer(layerBounds, inner.build(), element.filter, element.alpha)
                return
            }
            is BorderElement -> {
                drawModifiers(node, builder, index + 1, bounds, clip)
                if (!bounds.isEmpty) {
                    val outline = outlineOf(node, element.shape, bounds)
                    val width = with(node.density) { element.width.toPx() }
                    val brush = element.brush
                    if (brush != null) {
                        val path = outlinePath(outline)
                        val stroke = path.strokeOutline(Stroke(width = width))
                        builder.drawPath(
                            stroke.transformed(Matrix.translation(bounds.left, bounds.top)),
                            brush,
                            1f,
                        )
                    } else {
                        builder.drawBorder(outline.bounds.translate(bounds.left, bounds.top), outline.cornerRadius(),
                            element.color, width)
                    }
                }
                return
            }
        }
    }
    if (node !is LayoutNode && !bounds.isEmpty) {
        node.drawContent(DrawScope(bounds.size, node.density, node.layoutDirection, builder, bounds.topLeft))
    }
    for (child in node.children) drawNode(child, builder, clip)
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
    val outline = edge.shape?.let { outlineOf(node, it, bounds) }
    val area = outline?.bounds?.translate(bounds.left, bounds.top) ?: bounds
    val layerBounds = area.intersect(clip)
    if (layerBounds.isEmpty) return
    val inner = DisplayListBuilder()
    if (outline != null) {
        builder.pushClip(area, outline.cornerRadius())
        drawModifiers(node, inner, index + 1, bounds, layerBounds)
        builder.drawLayer(layerBounds, inner.build(), filter, alpha)
        builder.popClip()
    } else {
        drawModifiers(node, inner, index + 1, bounds, layerBounds)
        builder.drawLayer(layerBounds, inner.build(), filter, alpha)
    }
}

private fun capturedTransform(bounds: Rect, offsetY: Float, scale: Float): Matrix {
    if (offsetY == 0f && scale == 1f) return Matrix()
    val center = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
    return Matrix.translation(0f, offsetY) * Matrix.scaleAroundPivot(scale, scale, center)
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

private fun outlineOf(node: UiNode, shape: Shape, bounds: Rect): Outline =
    shape.createOutline(bounds.size, node.layoutDirection, node.density)

private fun Outline?.cornerRadius(): GfxCornerRadius = (this as? Outline.RoundedRectangle)?.cornerRadius ?: GfxCornerRadius.Zero

private fun drawBackground(node: UiNode, builder: DisplayListBuilder, element: BackgroundElement, bounds: Rect) {
    val brush = element.brush.transformed(Matrix.translation(bounds.left, bounds.top))
    when (val outline = outlineOf(node, element.shape, bounds)) {
        is Outline.Rectangle -> builder.drawRect(outline.rect.translate(bounds.left, bounds.top), brush)
        is Outline.RoundedRectangle -> builder.drawRoundRect(outline.rect.translate(bounds.left, bounds.top), outline.cornerRadius, brush)
        is Outline.Arbitrary -> builder.drawPath(outline.path.transformed(Matrix.translation(bounds.left, bounds.top)), brush)
    }
}

private fun drawShadow(node: UiNode, builder: DisplayListBuilder, element: ShadowElement, bounds: Rect) {
    val blur = with(node.density) { element.elevation.toPx() }
    if (blur <= 0f) return
    val outline = outlineOf(node, element.shape, bounds)
    builder.drawShadow(outline.bounds.translate(bounds.left, bounds.top), outline.cornerRadius(), element.color, blur)
}

internal fun UiNode.semanticsTree(clip: Rect): SemanticsNode? {
    if (placedFrame != composition.layoutFrame) return null
    if (clip.isEmpty) return null
    val visible = componentBounds(clip)
    val elements = modifierElements
    val field = this as? BasicTextFieldNode
    val explicit = explicitSemantics()
    val clickable = clickableElement()
    val modal = elements.any { it is ModalElement }
    val properties = explicit ?: field?.semanticsProperties ?: when {
        this is TextNode -> SemanticsProperties(label = text)
        modal -> SemanticsProperties(role = SemanticsRole.Dialog)
        clickable != null -> SemanticsProperties(role = SemanticsRole.Button, disabled = !clickable.enabled)
        else -> null
    }
    val childClip = contentClip(clip)
    val descendants = if (childClip.isEmpty) {
        emptyList()
    } else {
        val result = ArrayList<SemanticsNode>(children.size + 1)
        if (this === composition.root && composition.overlayRoot.children.isNotEmpty()) {
            composition.overlayRoot.semanticsTree(childClip)?.let(result::add)
        }
        for (child in children) child.semanticsTree(childClip)?.let(result::add)
        result
    }
    if (visible.isEmpty) {
        if (descendants.isEmpty()) return null
        val union = Rect(descendants.minOf { it.bounds.left }, descendants.minOf { it.bounds.top },
            descendants.maxOf { it.bounds.right }, descendants.maxOf { it.bounds.bottom })
        return SemanticsNode(tag, union, SemanticsProperties(), descendants, id = semanticsId)
    }
    if (properties == null && descendants.isEmpty() && focusableElement() == null) return null
    val own = properties ?: SemanticsProperties()
    val disabled = own.disabled == true || clickable?.enabled == false || field?.enabled == false
    val action = own.onClick ?: clickable?.onClick
    val focusable = isFocusTarget() || modal
    val label = own.label ?: field?.placeholder ?: if (action != null) descendants.mapNotNull { it.accessibleLabel() }.joinToString(" ").ifEmpty { null } else null
    return SemanticsNode(
        tag = tag,
        bounds = visible,
        properties = own.copy(
            role = own.role ?: field?.semanticsProperties?.role ?: if (modal) SemanticsRole.Dialog else if (action != null) SemanticsRole.Button else null,
            label = label,
            disabled = if (disabled) true else own.disabled,
            onClick = if (action == null || disabled) null else ({ activate() }),
        ),
        children = descendants,
        id = semanticsId,
        focused = composition.focusedNode === this,
        requestFocus = if (focusable && !disabled) ({ composition.requestFocus(this) }) else null,
        editor = field?.inputState,
    )
}

private fun SemanticsNode.accessibleLabel(): String? = properties.label ?: properties.contentDescription
    ?: children.mapNotNull { it.accessibleLabel() }.joinToString(" ").ifEmpty { null }


internal fun DrawScope.roundToInt(value: Float): Int = value.roundToIntCompat()
