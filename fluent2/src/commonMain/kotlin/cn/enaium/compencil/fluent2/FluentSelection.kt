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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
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
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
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
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value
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
    val fill = animateColorAsState(background, ControlMotion).value
    val stroke = animateColorAsState(borderColor, ControlMotion).value
    val labelColor = animateColorAsState(
        colors.selectionLabelColor(enabled, checked, source),
        ControlMotion,
    ).value
    val markTint = animateColorAsState(
        if (enabled) colors.neutralForegroundInverted else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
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
        Box(Modifier.size(16.dp).clip(shape).background(fill, shape).border(1.dp, stroke, shape), Alignment.Center) {
            if (position > 0f) Icon(Icons.Check, null, Modifier.size(12.dp * position), tint = markTint)
        }
    }
}

@Composable
private fun SelectionLayout(
    modifier: Modifier,
    label: String?,
    labelColor: Color,
    indicatorHeight: Dp,
    indicator: @Composable () -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.TopStart) {
        Box(Modifier.padding(8.dp), Alignment.Center) { indicator() }
        if (label != null) {
            val vertical = (indicatorHeight - 4.dp) / 2f
            Text(label, Modifier.padding(start = 4.dp, end = 8.dp, top = vertical, bottom = vertical),
                style = FluentTheme.typography.body1, color = labelColor)
        }
    }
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
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val borderColor = when {
        !enabled -> colors.neutralStrokeDisabled
        selected && source.isPressed.value -> colors.compoundBrandPressed
        selected && source.isHovered.value -> colors.compoundBrandHover
        selected -> colors.brandForeground
        source.isPressed.value -> colors.neutralForeground1
        source.isHovered.value -> colors.neutralForeground2
        else -> colors.neutralStrokeAccessible
    }
    val stroke = animateColorAsState(borderColor, ControlMotion).value
    val labelColor = animateColorAsState(
        colors.selectionLabelColor(enabled, selected, source),
        ControlMotion,
    ).value
    val dotColor = if (enabled) stroke else colors.neutralForegroundDisabled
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
        Box(Modifier.size(16.dp).border(1.dp, stroke, CircleShape), Alignment.Center) {
            if (position > 0f) Box(Modifier.size(10.dp * position).clip(CircleShape).background(dotColor)) {}
        }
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
    val trackShape = RoundedCornerShape(50)
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value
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
    val fill = animateColorAsState(track, ControlMotion).value
    val stroke = animateColorAsState(outline, ControlMotion).value
    val labelColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val thumb = if (enabled) lerp(colors.neutralStrokeAccessible, colors.neutralForegroundInverted, position)
    else colors.neutralForegroundDisabled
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
        Box(Modifier.size(40.dp, 20.dp).clip(trackShape).background(fill, trackShape).border(1.dp, stroke, trackShape)
            .padding(horizontal = 3.dp), contentAlignment = Alignment.horizontal(2f * position - 1f)) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(thumb)) {}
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
    ).value.coerceIn(0f, 1f)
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
        ).value
        val activeColor = animateColorAsState(
            when {
                !enabled -> colors.neutralForegroundDisabled
                source.isPressed.value -> colors.compoundBrandPressed
                source.isHovered.value || source.isFocused.value -> colors.compoundBrandHover
                else -> colors.brandBackground
            },
            ControlMotion,
        ).value
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val thumbX = inset + (size.width - inset * 2) * displayFraction
            drawRoundRect(Rect(0f, centerY - railHeight / 2f, size.width, centerY + railHeight / 2f),
                CornerRadius.all(railHeight / 2f), cn.enaium.compencil.graphics.Brush.Solid(trackColor))
            drawRoundRect(
                Rect(0f, centerY - railHeight / 2f, thumbX, centerY + railHeight / 2f),
                CornerRadius.all(railHeight / 2f),
                cn.enaium.compencil.graphics.Brush.Solid(activeColor),
            )
        }
        // A separate overlay node keeps the thumb above the rail. Fluent's thumb has
        // a 4px inset neutral ring and a brand-colored center.
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val thumbX = inset + (size.width - inset * 2) * displayFraction
            val thumbScale = 1f + 0.1f * active
            if (focus > 0f) {
                drawCircle(
                    cn.enaium.compencil.geometry.Offset(thumbX, centerY),
                    thumbRadius * thumbScale + 2f,
                    colors.strokeFocus.withAlpha(focus),
                )
            }
            drawCircle(cn.enaium.compencil.geometry.Offset(thumbX, centerY), thumbRadius * thumbScale, colors.neutralBackground1)
            drawCircle(cn.enaium.compencil.geometry.Offset(thumbX, centerY), innerRadius * thumbScale, activeColor)
        }
    }
}
