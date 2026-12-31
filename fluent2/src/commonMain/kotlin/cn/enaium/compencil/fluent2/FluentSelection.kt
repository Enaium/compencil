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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(2.dp)
    val source = remember { MutableInteractionSource() }
    val hovered = source.isHovered.value
    val focus = animatedFocus(source, enabled)
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion)
    val background = when {
        !enabled -> Color.Transparent
        checked && source.isPressed.value -> colors.compoundBrandPressed
        checked && hovered -> colors.compoundBrandHover
        checked -> colors.brandForeground
        else -> Color.Transparent
    }
    val borderColor = when {
        !enabled -> colors.neutralStrokeDisabled
        checked -> background
        source.isPressed.value -> colors.neutralForeground1
        hovered -> colors.neutralForeground2
        else -> colors.neutralStrokeAccessible
    }
    val fill = animateColorAsState(background, ControlMotion)
    val stroke = animateColorAsState(borderColor, ControlMotion)
    val labelColor = animateColorAsState(
        colors.selectionLabelColor(enabled, checked, source),
        ControlMotion,
    )
    val markTint = animateColorAsState(
        if (enabled) colors.neutralForegroundInverted else colors.neutralForegroundDisabled,
        ControlMotion,
    )
    val toggle = onCheckedChange
    SelectionLayout(
        modifier
            .let { base ->
                if (enabled && focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .let { base ->
                if (toggle != null) {
                    base.clickable(enabled, source) { toggle(!checked) }
                        .hoverable(enabled, source)
                        .focusable(enabled, source)
                } else {
                    base
                }
            }
            .semantics {
                role = SemanticsRole.Checkbox
                this.checked = checked
                if (label != null) this.label = label
                disabled = !enabled
            },
        label, labelColor, 16.dp,
    ) {
        Box(
            Modifier.size(16.dp).clip(shape).drawWithContent {
                drawShapeFill(shape, fill.value)
                drawContent()
                drawShapeBorder(shape, stroke.value, with(density) { 1.dp.toPx() })
            },
            Alignment.Center,
        ) {
            CheckboxMark(position, markTint)
        }
    }
}

@Composable
private fun CheckboxMark(position: State<Float>, tint: State<Color>) {
    val fraction = position.value.coerceIn(0f, 1f)
    if (fraction > 0f) {
        Icon(Icons.Check, null, Modifier.size((12f * fraction).dp), tint = tint.value)
    }
}

private fun DrawScope.drawShapeFill(shape: Shape, color: Color) {
    when (val outline = shape.createOutline(size, layoutDirection, density)) {
        is Outline.RoundedRectangle -> drawRoundRect(outline.rect, outline.cornerRadius, color)
        is Outline.Rectangle -> drawRect(outline.rect, color)
        is Outline.Arbitrary -> drawPath(outline.path, color)
    }
}

private fun DrawScope.drawShapeBorder(shape: Shape, color: Color, width: Float) {
    when (val outline = shape.createOutline(size, layoutDirection, density)) {
        is Outline.RoundedRectangle -> drawBorder(outline.rect, outline.cornerRadius, color, width)
        is Outline.Rectangle -> drawBorder(outline.rect, CornerRadius.Zero, color, width)
        is Outline.Arbitrary -> drawPath(outline.path, color, stroke = cn.enaium.compencil.graphics.Stroke(width = width))
    }
}

@Composable
private fun SelectionLayout(
    modifier: Modifier,
    label: String?,
    labelColor: State<Color>,
    indicatorHeight: Dp,
    indicator: @Composable () -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.TopStart) {
        Box(Modifier.padding(8.dp), Alignment.Center) { indicator() }
        if (label != null) {
            val vertical = (indicatorHeight - 4.dp) / 2f
            SelectionLabel(
                label,
                labelColor,
                Modifier.padding(start = 4.dp, end = 8.dp, top = vertical, bottom = vertical),
            )
        }
    }
}

@Composable
private fun SelectionLabel(label: String, color: State<Color>, modifier: Modifier) {
    Text(label, modifier, style = FluentTheme.typography.body1, color = color.value)
}

private fun FluentColorScheme.selectionLabelColor(enabled: Boolean, selected: Boolean, source: MutableInteractionSource): Color = when {
    !enabled -> neutralForegroundDisabled
    selected || source.isPressed.value -> neutralForeground1
    source.isHovered.value -> neutralForeground2
    else -> neutralForeground3
}

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val focus = animatedFocus(source, enabled)
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion)
    val borderColor = when {
        !enabled -> colors.neutralStrokeDisabled
        selected && source.isPressed.value -> colors.compoundBrandPressed
        selected && source.isHovered.value -> colors.compoundBrandHover
        selected -> colors.brandForeground
        source.isPressed.value -> colors.neutralForeground1
        source.isHovered.value -> colors.neutralForeground2
        else -> colors.neutralStrokeAccessible
    }
    val stroke = animateColorAsState(borderColor, ControlMotion)
    val labelColor = animateColorAsState(
        colors.selectionLabelColor(enabled, selected, source),
        ControlMotion,
    )
    val action = onClick
    SelectionLayout(
        modifier
            .let { base ->
                if (enabled && focus > 0f) {
                    base.border(2.dp, colors.strokeFocus.withAlpha(focus), RoundedCornerShape(2.dp))
                } else base
            }
            .let { base ->
                if (action != null) {
                    base.clickable(enabled, source) { action() }
                        .hoverable(enabled, source)
                        .focusable(enabled, source)
                } else {
                    base
                }
            }
            .semantics {
                role = SemanticsRole.RadioButton
                if (label != null) this.label = label
                this.selected = selected
                disabled = !enabled
            },
        label, labelColor, 16.dp,
    ) {
        Box(
            Modifier.size(16.dp).drawWithContent {
                drawContent()
                drawShapeBorder(CircleShape, stroke.value, with(density) { 1.dp.toPx() })
            },
            Alignment.Center,
        ) {
            RadioDot(position, stroke, enabled)
        }
    }
}

@Composable
private fun RadioDot(position: State<Float>, stroke: State<Color>, enabled: Boolean) {
    val fraction = position.value.coerceIn(0f, 1f)
    if (fraction > 0f) {
        val color = if (enabled) stroke.value else FluentTheme.colors.neutralForegroundDisabled
        Box(Modifier.size((10f * fraction).dp).clip(CircleShape).background(color)) {}
    }
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val focus = animatedFocus(source, enabled)
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion)
    val track = when {
        !enabled && checked -> colors.neutralBackgroundDisabled
        checked && source.isPressed.value -> colors.compoundBrandPressed
        checked && source.isHovered.value -> colors.compoundBrandHover
        checked -> colors.brandForeground
        else -> Color.Transparent
    }
    val outline = when {
        !enabled -> if (checked) Color.Transparent else colors.neutralStrokeDisabled
        checked -> Color.Transparent
        source.isPressed.value -> colors.neutralForeground1
        source.isHovered.value -> colors.neutralForeground2
        else -> colors.neutralStrokeAccessible
    }
    val fill = animateColorAsState(track, ControlMotion)
    val stroke = animateColorAsState(outline, ControlMotion)
    val labelColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    )
    val toggle = onCheckedChange
    SelectionLayout(
        modifier
            .let { base ->
                if (enabled && focus > 0f) {
                    base.border(2.dp, colors.strokeFocus.withAlpha(focus), RoundedCornerShape(2.dp))
                } else base
            }
            .let { base ->
                if (toggle != null) {
                    base.clickable(enabled, source) { toggle(!checked) }
                        .hoverable(enabled, source)
                        .focusable(enabled, source)
                } else {
                    base
                }
            }
            .semantics {
                role = SemanticsRole.Switch
                if (label != null) this.label = label
                toggleableState = checked
                disabled = !enabled
            },
        label, labelColor, 20.dp,
    ) {
        Canvas(Modifier.size(40.dp, 20.dp)) {
            val fraction = position.value.coerceIn(0f, 1f)
            val trackColor = fill.value
            val borderColor = stroke.value
            val radius = minOf(size.width, size.height) * 0.5f
            drawRoundRect(Rect(0f, 0f, size.width, size.height), radius, trackColor)
            val thumbRadius = with(density) { 7.dp.toPx() }
            val inset = with(density) { 3.dp.toPx() }
            val directedFraction = if (layoutDirection.isRtl) 1f - fraction else fraction
            val thumbX = inset + thumbRadius + (size.width - inset * 2f - thumbRadius * 2f) * directedFraction
            val thumbColor = if (enabled) {
                lerp(colors.neutralStrokeAccessible, colors.neutralForegroundInverted, fraction)
            } else {
                colors.neutralForegroundDisabled
            }
            drawCircle(Offset(thumbX, size.height * 0.5f), thumbRadius, thumbColor)
            drawBorder(
                Rect(0f, 0f, size.width, size.height),
                CornerRadius.all(radius),
                borderColor,
                with(density) { 1.dp.toPx() },
            )
        }
    }
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val colors = FluentTheme.colors
    val compact = FluentTheme.density == FluentDensity.Compact
    val railHeight = if (compact) 2f else 4f
    val thumbRadius = if (compact) 8f else 10f
    val innerRadius = if (compact) 5f else 6f
    val density = cn.enaium.compencil.ui.LocalDensity.current
    val inset = with(density) { thumbRadius.dp.toPx() }
    val range = valueRange.endInclusive - valueRange.start
    val fraction = if (range == 0f) 0f else ((value - valueRange.start) / range).coerceIn(0f, 1f)
    val source = remember { MutableInteractionSource() }
    val dragging = remember { mutableStateOf(false) }
    val displayFraction = animatedSliderFraction(fraction, dragging.value)
    val focus = animatedFocus(source, enabled)
    val active = animateFloatAsState(
        if (enabled && (source.isPressed.value || source.isHovered.value || source.isFocused.value)) 1f else 0f,
        ControlMotion,
    )
    val interaction = if (enabled) {
        Modifier.pointerInput { change ->
            when (change.type) {
                PointerEventType.Press -> {
                    dragging.value = true
                    val width = change.size.width.toFloat()
                    if (width > inset * 2) {
                        val updated = ((change.localPosition.x - inset) / (width - inset * 2)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + updated * range)
                        change.consume()
                    }
                }
                PointerEventType.Move -> if (change.pressed) {
                    dragging.value = true
                    val width = change.size.width.toFloat()
                    if (width > inset * 2) {
                        val updated = ((change.localPosition.x - inset) / (width - inset * 2)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + updated * range)
                        change.consume()
                    }
                }
                PointerEventType.Release -> dragging.value = false
                else -> Unit
            }
        }.hoverable(enabled, source).focusable(enabled, source)
    } else Modifier
    Box(
        modifier.fillMaxWidth().height(32.dp).then(interaction).semantics {
            role = SemanticsRole.Slider
            stateDescription = "${(fraction * 100).toInt()}%"
            disabled = !enabled
        },
    ) {
        val trackColor = animateColorAsState(
            if (enabled) colors.neutralStroke1 else colors.neutralBackgroundDisabled,
            ControlMotion,
        )
        val activeColor = animateColorAsState(
            when {
                !enabled -> colors.neutralForegroundDisabled
                source.isPressed.value -> colors.compoundBrandPressed
                source.isHovered.value || source.isFocused.value -> colors.compoundBrandHover
                else -> colors.brandBackground
            },
            ControlMotion,
        )
        Canvas(Modifier.fillMaxSize()) {
            val fractionValue = displayFraction.value
            val activeValue = active.value.coerceIn(0f, 1f)
            val track = trackColor.value
            val activeColorValue = activeColor.value
            val centerY = size.height / 2f
            val thumbX = inset + (size.width - inset * 2) * fractionValue
            drawRoundRect(
                Rect(0f, centerY - railHeight / 2f, size.width, centerY + railHeight / 2f),
                CornerRadius.all(railHeight / 2f),
                Brush.Solid(track),
            )
            drawRoundRect(
                Rect(0f, centerY - railHeight / 2f, thumbX, centerY + railHeight / 2f),
                CornerRadius.all(railHeight / 2f),
                Brush.Solid(activeColorValue),
            )
            val thumbScale = 1f + 0.1f * activeValue
            if (focus > 0f) {
                drawCircle(
                    Offset(thumbX, centerY),
                    thumbRadius * thumbScale + 2f,
                    colors.strokeFocus.withAlpha(focus),
                )
            }
            drawCircle(Offset(thumbX, centerY), thumbRadius * thumbScale, colors.neutralBackground1)
            drawCircle(Offset(thumbX, centerY), innerRadius * thumbScale, activeColorValue)
        }
    }
}
