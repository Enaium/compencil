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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.DpSize
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.Shape
import kotlin.jvm.JvmInline

/**
 * An ordered, immutable description of layout, drawing, input, and semantics
 * behavior applied to a node.
 */
interface Modifier {

    fun then(other: Modifier): Modifier

    companion object : Modifier {
        override fun then(other: Modifier): Modifier = other
    }
}

/** Base type for concrete modifiers. */
interface ModifierElement : Modifier {

    override fun then(other: Modifier): Modifier = when (other) {
        Modifier -> this
        is ChainModifier -> ChainModifier(listOf(this) + other.elements)
        is ModifierElement -> ChainModifier(listOf(this, other))
        else -> ChainModifier(listOf(this) + other.elements())
    }
}

class ChainModifier internal constructor(
    val elements: List<ModifierElement>,
) : Modifier {

    override fun then(other: Modifier): Modifier = when (other) {
        Modifier -> this
        is ChainModifier -> ChainModifier(elements + other.elements)
        is ModifierElement -> ChainModifier(elements + other)
        else -> ChainModifier(elements + other.elements())
    }
}

fun Modifier.then(element: ModifierElement): Modifier = then(ChainModifier(listOf(element)))

fun Modifier.elements(): List<ModifierElement> = when (this) {
    Modifier -> emptyList()
    is ChainModifier -> elements
    is ModifierElement -> listOf(this)
    else -> emptyList()
}

fun Modifier.layoutModifiers(): List<LayoutModifier> = elements().filterIsInstance<LayoutModifier>()

/** A modifier that wraps the measurement of a node's content. */
interface LayoutModifier : ModifierElement {

    fun measure(
        scope: MeasureScope,
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult
}

private fun Dp.toPxInt(scope: MeasureScope): Int = with(scope.density) { toPx().roundToIntCompat() }

class PaddingElement(
    val insets: Insets,
    val startEndAware: Boolean = false,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val rtl = startEndAware && scope.layoutDirection.isRtl
        val left = (if (rtl) insets.right else insets.left).toPxInt(scope)
        val top = insets.top.toPxInt(scope)
        val right = (if (rtl) insets.left else insets.right).toPxInt(scope)
        val bottom = insets.bottom.toPxInt(scope)
        val innerConstraints = constraints.shrink(left + right, top + bottom)
        val placeable = measurable.measure(innerConstraints)
        val width = (placeable.width + left + right).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (placeable.height + top + bottom).coerceIn(constraints.minHeight, constraints.maxHeight)
        return scope.layout(width, height) { originX, originY ->
            placeable.place(originX + left, originY + top)
        }
    }
}

class SizeElement(val width: Dp?, val height: Dp?) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val targetWidth = width?.toPxInt(scope)?.coerceIn(constraints.minWidth, constraints.maxWidth)
        val targetHeight = height?.toPxInt(scope)?.coerceIn(constraints.minHeight, constraints.maxHeight)
        val innerConstraints = Constraints(
            minWidth = targetWidth ?: constraints.minWidth,
            maxWidth = targetWidth ?: constraints.maxWidth,
            minHeight = targetHeight ?: constraints.minHeight,
            maxHeight = targetHeight ?: constraints.maxHeight,
        )
        val placeable = measurable.measure(innerConstraints)
        val resultWidth = (targetWidth ?: placeable.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        val resultHeight = (targetHeight ?: placeable.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        return scope.layout(resultWidth, resultHeight) { originX, originY ->
            placeable.place(originX, originY)
        }
    }
}

class FillElement(
    val fraction: Float,
    val horizontal: Boolean,
    val vertical: Boolean,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val minWidth = if (horizontal && constraints.hasBoundedWidth) {
            (constraints.maxWidth * fraction).roundToIntCompat().coerceIn(constraints.minWidth, constraints.maxWidth)
        } else {
            constraints.minWidth
        }
        val minHeight = if (vertical && constraints.hasBoundedHeight) {
            (constraints.maxHeight * fraction).roundToIntCompat().coerceIn(constraints.minHeight, constraints.maxHeight)
        } else {
            constraints.minHeight
        }
        val innerConstraints = constraints.copy(minWidth = minWidth, minHeight = minHeight)
        val placeable = measurable.measure(innerConstraints)
        return scope.layout(placeable.width, placeable.height) { originX, originY ->
            placeable.place(originX, originY)
        }
    }
}

class OffsetElement(val x: Dp, val y: Dp) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val dx = x.toPxInt(scope)
        val dy = y.toPxInt(scope)
        return scope.layout(placeable.width, placeable.height) { originX, originY ->
            placeable.place(originX + dx, originY + dy)
        }
    }
}

class SizeConstraintElement(
    val minWidth: Dp,
    val maxWidth: Dp,
    val minHeight: Dp,
    val maxHeight: Dp,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val parentMinWidth = constraints.minWidth
        val parentMinHeight = constraints.minHeight
        val minimumWidth = if (minWidth.isSpecified) {
            minWidth.toPxInt(scope).coerceIn(parentMinWidth, constraints.maxWidth)
        } else {
            parentMinWidth
        }
        val minimumHeight = if (minHeight.isSpecified) {
            minHeight.toPxInt(scope).coerceIn(parentMinHeight, constraints.maxHeight)
        } else {
            parentMinHeight
        }
        val maximumWidth = if (maxWidth.isSpecified) {
            maxWidth.toPxInt(scope).coerceIn(minimumWidth, constraints.maxWidth)
        } else {
            constraints.maxWidth
        }
        val maximumHeight = if (maxHeight.isSpecified) {
            maxHeight.toPxInt(scope).coerceIn(minimumHeight, constraints.maxHeight)
        } else {
            constraints.maxHeight
        }
        val placeable = measurable.measure(
            Constraints(minimumWidth, maximumWidth, minimumHeight, maximumHeight),
        )
        return scope.layout(placeable.width, placeable.height, placeable::place)
    }
}

class OnPlacedElement(val callback: (Rect) -> Unit) : ModifierElement

class BackgroundElement(
    val brush: Brush,
    val shape: Shape,
) : ModifierElement

class BorderElement(
    val width: Dp,
    val color: Color,
    val shape: Shape,
    val brush: Brush? = null,
) : ModifierElement

class ClipElement(val shape: Shape) : ModifierElement

class AlphaElement(val alpha: Float) : ModifierElement

/** Applies an offscreen layer effect and opacity to a subtree. */
class GraphicsLayerElement(
    val alpha: Float,
    val filter: ImageFilter?,
) : ModifierElement

/** Scales drawing around a node's center without changing its layout bounds. */
class ScaleElement(val scaleX: Float, val scaleY: Float) : ModifierElement

/** Rotates drawing around a node's center without changing its layout bounds. */
class RotateElement(val degrees: Float) : ModifierElement

/** Blurs whatever has already been painted behind this node. */
class BackdropBlurElement(val radius: Dp) : ModifierElement

/** Controls how a blur samples pixels outside the layer bounds. */
@JvmInline
value class BlurredEdgeTreatment(val shape: Shape?) {
    companion object {
        val Rectangle: BlurredEdgeTreatment get() = BlurredEdgeTreatment(RectangleShape)
        val Unbounded: BlurredEdgeTreatment get() = BlurredEdgeTreatment(null)
    }
}

class BlurElement(
    val radiusX: Dp,
    val radiusY: Dp,
    val edgeTreatment: BlurredEdgeTreatment,
) : ModifierElement

/** Draw-phase scope used to resolve a size-dependent progressive blur. */
interface BlurScope : Density {
    val size: DpSize
    var blurRadiusSpec: BlurRadiusSpec
    var edgeTreatment: BlurredEdgeTreatment
    var alpha: Float
    var grainIntensity: Float
}

class ProgressiveBlurElement(val block: BlurScope.() -> Unit) : ModifierElement

/** A progressive blur with a spec created at composition time. */
class SpecBlurElement(
    val blurRadiusSpec: BlurRadiusSpec,
    val edgeTreatment: BlurredEdgeTreatment,
    val alpha: Float,
    val grainIntensity: Float,
) : ModifierElement

class ShadowElement(
    val elevation: Dp,
    val shape: Shape,
    val color: Color,
) : ModifierElement

class ClickableElement(
    val onClick: () -> Unit,
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
    val indication: Indication?,
) : ModifierElement

class HoverableElement(
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
) : ModifierElement

class FocusableElement(
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource,
) : ModifierElement

class PointerInputElement(
    val handler: (PointerInputChange) -> Unit,
) : ModifierElement

class KeyInputElement(
    val handler: (KeyEvent) -> Boolean,
) : ModifierElement

class FocusRequesterElement(
    val requester: FocusRequester,
) : ModifierElement

interface ScrollElement : ModifierElement {

    val isHorizontal: Boolean get() = false

    /** True when positive logical scrolling moves toward the physical left. */
    val horizontalReverse: Boolean get() = false

    /** Scrolls by [delta]; positive values move toward the end of the content. */
    fun scrollBy(delta: Float)

    /**
     * Scrolls and returns how much of [delta] was consumed. Nested scroll
     * containers use the remainder to continue propagating outward.
     */
    fun scrollByConsuming(delta: Float): Float {
        scrollBy(delta)
        return delta
    }
}

class ClipToBoundsElement : ModifierElement

class SemanticsElement(val properties: SemanticsProperties) : ModifierElement

/** Parent data consumed by Row/Column. */
class WeightElement(val weight: Float, val fill: Boolean) : ModifierElement

/** Parent data consumed by Box, Row, and Column. */
class AlignElement(val alignment: Alignment) : ModifierElement

val Modifier.background: BackgroundElement?
    get() = elements().filterIsInstance<BackgroundElement>().firstOrNull()

fun Modifier.padding(all: Dp): Modifier = then(PaddingElement(Insets(all, all, all, all)))

fun Modifier.padding(horizontal: Dp = Dp.Zero, vertical: Dp = Dp.Zero): Modifier =
    then(PaddingElement(Insets(horizontal, vertical, horizontal, vertical)))

fun Modifier.padding(start: Dp = Dp.Zero, top: Dp = Dp.Zero, end: Dp = Dp.Zero, bottom: Dp = Dp.Zero): Modifier =
    then(PaddingElement(Insets(start, top, end, bottom), startEndAware = true))

fun Modifier.size(size: Dp): Modifier = then(SizeElement(size, size))

fun Modifier.size(width: Dp, height: Dp): Modifier = then(SizeElement(width, height))

fun Modifier.width(width: Dp): Modifier = then(SizeElement(width, null))

fun Modifier.height(height: Dp): Modifier = then(SizeElement(null, height))

fun Modifier.fillMaxWidth(fraction: Float = 1f): Modifier = then(FillElement(fraction, horizontal = true, vertical = false))

fun Modifier.fillMaxHeight(fraction: Float = 1f): Modifier =
    then(FillElement(fraction, horizontal = false, vertical = true))

fun Modifier.fillMaxSize(fraction: Float = 1f): Modifier =
    then(FillElement(fraction, horizontal = true, vertical = true))

fun Modifier.offset(x: Dp = Dp.Zero, y: Dp = Dp.Zero): Modifier = then(OffsetElement(x, y))

fun Modifier.widthIn(min: Dp = Dp.Unspecified, max: Dp = Dp.Unspecified): Modifier =
    then(SizeConstraintElement(min, max, Dp.Unspecified, Dp.Unspecified))

fun Modifier.heightIn(min: Dp = Dp.Unspecified, max: Dp = Dp.Unspecified): Modifier =
    then(SizeConstraintElement(Dp.Unspecified, Dp.Unspecified, min, max))

/** Reports this node's placed root-relative bounds after layout. */
fun Modifier.onPlaced(callback: (Rect) -> Unit): Modifier = then(OnPlacedElement(callback))

internal object TextFieldContainerElement : ModifierElement

/** Marks the decorated input surface that should stay visible when its editor is focused. */
fun Modifier.textFieldContainer(): Modifier = then(TextFieldContainerElement)

fun Modifier.background(color: Color, shape: Shape = RectangleShape): Modifier =
    then(BackgroundElement(Brush.Solid(color), shape))

fun Modifier.background(brush: Brush, shape: Shape = RectangleShape): Modifier =
    then(BackgroundElement(brush, shape))

fun Modifier.border(width: Dp, color: Color, shape: Shape = RectangleShape): Modifier =
    then(BorderElement(width, color, shape))

/** Draws a border with a brush, including gradients and other shader-backed brushes. */
fun Modifier.border(width: Dp, brush: Brush, shape: Shape = RectangleShape): Modifier =
    then(BorderElement(width, Color.Transparent, shape, brush))

fun Modifier.clip(shape: Shape): Modifier = then(ClipElement(shape))

fun Modifier.alpha(alpha: Float): Modifier = then(AlphaElement(alpha.coerceIn(0f, 1f)))

/** Composites this subtree through an optional [filter] and [alpha]. */
fun Modifier.graphicsLayer(alpha: Float = 1f, filter: ImageFilter? = null): Modifier =
    then(GraphicsLayerElement(alpha.coerceIn(0f, 1f), filter))

/** Blurs content already rendered behind this node; useful for dialog/popup scrims. */
fun Modifier.backdropBlur(radius: Dp): Modifier = then(BackdropBlurElement(radius))

/** Scales drawing around the node's center without affecting measurement. */
fun Modifier.scale(scale: Float): Modifier = scale(scale, scale)

/** Scales drawing around the node's center without affecting measurement. */
fun Modifier.scale(scaleX: Float, scaleY: Float): Modifier =
    then(ScaleElement(scaleX, scaleY))

/** Rotates drawing around the node's center without affecting measurement. */
fun Modifier.rotate(degrees: Float): Modifier = then(RotateElement(degrees))

/** Blurs this subtree with independent horizontal and vertical radii. */
fun Modifier.blur(
    radiusX: Dp,
    radiusY: Dp,
    edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
): Modifier {
    require(radiusX.value >= 0f && radiusX.value.isFinite()) { "Blur radius must be finite and non-negative" }
    require(radiusY.value >= 0f && radiusY.value.isFinite()) { "Blur radius must be finite and non-negative" }
    val clipped = edgeTreatment.shape != null
    if (radiusX.value == 0f && radiusY.value == 0f && !clipped) return this
    return then(BlurElement(radiusX, radiusY, edgeTreatment))
}

/** Blurs this subtree with the same radius on both axes. */
fun Modifier.blur(
    radius: Dp,
    edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
): Modifier = blur(radius, radius, edgeTreatment)

/** Blurs this subtree with a pre-built [blurRadiusSpec]. */
fun Modifier.blur(
    blurRadiusSpec: BlurRadiusSpec,
    edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
    alpha: Float = 1f,
    grainIntensity: Float = 0f,
): Modifier = then(
    SpecBlurElement(
        blurRadiusSpec,
        edgeTreatment,
        alpha.coerceIn(0f, 1f),
        if (grainIntensity > 0f) grainIntensity.coerceAtMost(1f) else 0f,
    ),
)

/**
 * Applies a progressive blur. The block runs in the draw phase and can use
 * [BlurScope.size], so the radius can be expressed relative to the layer.
 */
fun Modifier.blur(block: BlurScope.() -> Unit): Modifier = then(ProgressiveBlurElement(block))

fun Modifier.shadow(
    elevation: Dp,
    shape: Shape = RectangleShape,
    // Material and desktop elevation shadows are soft ambient layers, not
    // opaque silhouettes. Callers that need a stronger shadow pass an explicit
    // opaque color and control its alpha.
    color: Color = Color.Black.withAlpha(0.12f),
): Modifier = then(ShadowElement(elevation, shape, color))

fun Modifier.clickable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
    indication: Indication? = null,
    onClick: () -> Unit,
): Modifier = then(ClickableElement(onClick, enabled, interactionSource, indication))

fun Modifier.hoverable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
): Modifier = then(HoverableElement(enabled, interactionSource))

fun Modifier.focusable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
): Modifier = then(FocusableElement(enabled, interactionSource))

fun Modifier.pointerInput(handler: (PointerInputChange) -> Unit): Modifier =
    then(PointerInputElement(handler))

fun Modifier.onKeyEvent(handler: (KeyEvent) -> Boolean): Modifier =
    then(KeyInputElement(handler))

fun Modifier.focusRequester(requester: FocusRequester): Modifier =
    then(FocusRequesterElement(requester))

fun Modifier.semantics(properties: SemanticsProperties): Modifier = then(SemanticsElement(properties))

fun Modifier.semantics(builder: SemanticsConfiguration.() -> Unit): Modifier =
    then(SemanticsElement(SemanticsConfiguration().apply(builder).build()))

fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier =
    then(WeightElement(weight, fill))

fun Modifier.align(alignment: Alignment): Modifier = then(AlignElement(alignment))

val Modifier.weightValue: WeightElement?
    get() = elements().filterIsInstance<WeightElement>().firstOrNull()

val Modifier.alignmentValue: Alignment?
    get() = elements().filterIsInstance<AlignElement>().firstOrNull()?.alignment

fun Modifier.clipToBounds(): Modifier = then(ClipToBoundsElement())
