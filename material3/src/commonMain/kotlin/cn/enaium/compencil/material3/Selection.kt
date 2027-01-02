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

package cn.enaium.compencil.material3

import cn.enaium.compencil.runtime.Stable

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.rememberAnimatedFloat
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.semanticsDynamic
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
import kotlin.math.roundToInt

data class CheckboxColors(
    val checkedColor: Color,
    val uncheckedColor: Color,
    val checkmarkColor: Color,
    val disabledCheckedColor: Color,
    val disabledUncheckedColor: Color,
    val disabledCheckmarkColor: Color,
)

object CheckboxDefaults {

    @Composable
    fun colors(
        checkedColor: Color = MaterialTheme.colorScheme.primary,
        uncheckedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        checkmarkColor: Color = MaterialTheme.colorScheme.onPrimary,
        disabledCheckedColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        disabledUncheckedColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        disabledCheckmarkColor: Color = MaterialTheme.colorScheme.surface,
    ): CheckboxColors = CheckboxColors(
        checkedColor,
        uncheckedColor,
        checkmarkColor,
        disabledCheckedColor,
        disabledUncheckedColor,
        disabledCheckmarkColor,
    )
}

private class BooleanRef(var value: Boolean = false)

private class SelectionControl {
    val source = MutableInteractionSource()
    val holder = SelectionSemanticsHolder()
    val checkedRef = BooleanRef()
}

@Stable
private class SelectionSemanticsHolder {
    var checked: Boolean = false
    var selected: Boolean = false
    var enabled: Boolean = true
    var toggle: ((Boolean) -> Unit)? = null
    var action: (() -> Unit)? = null
    var checkedRef: BooleanRef? = null
}

private val FillMaxSizeModifier = Modifier.fillMaxSize()

@Stable
private class SelectionMetrics(density: Density) {
    val checkboxRadius = with(density) { 2.dp.toPx() }
    val checkboxBorder = with(density) { 2.dp.toPx() }
    val checkmarkSize = with(density) { 14.dp.toPx() }
    val radioDot = with(density) { 5.dp.toPx() }
    val switchBorder = with(density) { 1.dp.toPx() }
    val switchInset = with(density) { 4.dp.toPx() }
    val switchThumb = with(density) { 24.dp.toPx() }
    val switchPressedThumb = with(density) { 4.dp.toPx() }
}

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = LocalColorScheme.current.resolvedCheckboxColors,
    interactionSource: MutableInteractionSource? = null,
) {
    val control = remember { SelectionControl() }
    val source = interactionSource ?: control.source
    val animation = rememberAnimatedFloat(if (checked) 1f else 0f, ControlMotion)
    val fill = if (enabled) colors.checkedColor else colors.disabledCheckedColor
    val mark = if (enabled) colors.checkmarkColor else colors.disabledCheckmarkColor
    val checkedRef = control.checkedRef
    checkedRef.value = checked
    val holder = control.holder
    holder.checked = checked
    holder.enabled = enabled
    holder.toggle = onCheckedChange
    holder.checkedRef = checkedRef
    CheckboxVisual(animation.value, source, holder, colors, enabled, fill, mark, modifier)
}

@Composable
private fun CheckboxVisual(
    positionState: State<Float>,
    source: MutableInteractionSource,
    holder: SelectionSemanticsHolder,
    colors: CheckboxColors,
    enabled: Boolean,
    fill: Color,
    mark: Color,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val semantics = remember {
        Modifier.semanticsDynamic {
            val toggleRef = holder.toggle
            val ref = holder.checkedRef
            val action = if (toggleRef != null && ref != null) {
                { toggleRef(!ref.value) }
            } else null
            SemanticsProperties(
                role = SemanticsRole.Checkbox,
                checked = holder.checked,
                disabled = !holder.enabled,
                onClick = action,
            )
        }
    }
    val interaction = remember(enabled, source) {
        Modifier.clickable(enabled, source) {
            val toggle = holder.toggle
            if (toggle != null) toggle(!(holder.checkedRef?.value ?: false))
        }.hoverable(enabled, source).focusable(enabled, source)
    }
    val baseModifier = remember(modifier, interaction, semantics) {
        modifier.size(20.dp).then(interaction).then(semantics)
    }
    val metrics = remember { SelectionMetrics(LocalDensity.current) }
    Box(
        baseModifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(FillMaxSizeModifier) {
            val position = positionState.value.coerceIn(0f, 1f)
            val focused = source.focused
            val layer = directStateLayerAlpha(source, enabled)
            val unchecked = when {
                !enabled -> colors.disabledUncheckedColor
                focused -> scheme.primary
                else -> colors.uncheckedColor
            }
            val rect = Rect(0f, 0f, size.width, size.height)
            val radius = metrics.checkboxRadius
            val base = fill.withAlpha(fill.alphaFloat * position)
            val container = lerp(unchecked, mark, position).withAlpha(layer).compositeOver(base)
            drawRoundRect(rect, radius, container)
            val borderWidth = metrics.checkboxBorder * (1f - position)
            if (borderWidth > 0f) {
                drawBorder(rect, CornerRadius(radius), lerp(unchecked, fill, position), borderWidth)
            }
            if (position > 0f) {
                val markSize = metrics.checkmarkSize * position
                val scale = markSize / 24f
                val left = (size.width - markSize) * 0.5f
                val top = (size.height - markSize) * 0.5f
                withTransform(Matrix.translation(left, top) * Matrix.scale(scale, scale)) {
                    drawPath(CheckMarkPath, mark, stroke = CheckMarkStroke)
                }
            }
        }
    }
}

private val CheckMarkPath = Path().moveTo(5f, 13f).lineTo(10f, 18f).lineTo(19f, 6f).freeze()
private val CheckMarkStroke = cn.enaium.compencil.graphics.Stroke(width = 2f)
private val SliderDefaultValueRange = 0f..1f

internal val ColorScheme.resolvedCheckboxColors: CheckboxColors
    get() = cachedCheckboxColors ?: CheckboxColors(
        checkedColor = primary,
        uncheckedColor = onSurfaceVariant,
        checkmarkColor = onPrimary,
        disabledCheckedColor = onSurface.withAlpha(0.38f),
        disabledUncheckedColor = onSurface.withAlpha(0.38f),
        disabledCheckmarkColor = surface,
    ).also { cachedCheckboxColors = it }

internal val ColorScheme.resolvedRadioButtonColors: RadioButtonColors
    get() = cachedRadioButtonColors ?: RadioButtonColors(
        selectedColor = primary,
        unselectedColor = onSurfaceVariant,
        disabledSelectedColor = onSurface.withAlpha(0.38f),
        disabledUnselectedColor = onSurface.withAlpha(0.38f),
    ).also { cachedRadioButtonColors = it }

internal val ColorScheme.resolvedSwitchColors: SwitchColors
    get() = cachedSwitchColors ?: SwitchColors(
        checkedThumbColor = onPrimary,
        checkedTrackColor = primary,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = outline,
        uncheckedTrackColor = surfaceVariant,
        uncheckedBorderColor = Color.Transparent,
        disabledCheckedThumbColor = surface,
        disabledCheckedTrackColor = onSurface.withAlpha(0.12f),
        disabledCheckedBorderColor = Color.Transparent,
        disabledUncheckedThumbColor = surface,
        disabledUncheckedTrackColor = onSurface.withAlpha(0.12f),
        disabledUncheckedBorderColor = Color.Transparent,
    ).also { cachedSwitchColors = it }

internal val ColorScheme.resolvedSliderColors: SliderColors
    get() = cachedSliderColors ?: SliderColors(
        thumbColor = primary,
        activeTrackColor = primary,
        inactiveTrackColor = secondaryContainer,
        activeTickColor = secondaryContainer,
        inactiveTickColor = primary,
    ).also { cachedSliderColors = it }

data class RadioButtonColors(
    val selectedColor: Color,
    val unselectedColor: Color,
    val disabledSelectedColor: Color,
    val disabledUnselectedColor: Color,
)

object RadioButtonDefaults {

    @Composable
    fun colors(
        selectedColor: Color = MaterialTheme.colorScheme.primary,
        unselectedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledSelectedColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        disabledUnselectedColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
    ): RadioButtonColors = RadioButtonColors(
        selectedColor,
        unselectedColor,
        disabledSelectedColor,
        disabledUnselectedColor,
    )
}

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: RadioButtonColors = LocalColorScheme.current.resolvedRadioButtonColors,
    interactionSource: MutableInteractionSource? = null,
) {
    val control = remember { SelectionControl() }
    val source = interactionSource ?: control.source
    val animation = rememberAnimatedFloat(if (selected) 1f else 0f, ControlMotion)
    val dot = if (enabled) colors.selectedColor else colors.disabledSelectedColor
    val holder = control.holder
    holder.selected = selected
    holder.enabled = enabled
    holder.action = onClick
    RadioVisual(animation.value, source, holder, colors, enabled, dot, modifier)
}

@Composable
private fun RadioVisual(
    positionState: State<Float>,
    source: MutableInteractionSource,
    holder: SelectionSemanticsHolder,
    colors: RadioButtonColors,
    enabled: Boolean,
    dot: Color,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val semantics = remember {
        Modifier.semanticsDynamic {
            SemanticsProperties(
                role = SemanticsRole.RadioButton,
                selected = holder.selected,
                disabled = !holder.enabled,
                onClick = holder.action,
            )
        }
    }
    val interaction = remember(enabled, source) {
        Modifier.clickable(enabled, source) { holder.action?.invoke() }
            .hoverable(enabled, source)
            .focusable(enabled, source)
    }
    val baseModifier = remember(modifier, interaction, semantics) {
        modifier.size(20.dp).then(interaction).then(semantics)
    }
    val metrics = remember { SelectionMetrics(LocalDensity.current) }
    Box(
        baseModifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(FillMaxSizeModifier) {
            val position = positionState.value.coerceIn(0f, 1f)
            val focused = source.focused
            val layer = directStateLayerAlpha(source, enabled)
            val unselected = when {
                !enabled -> colors.disabledUnselectedColor
                focused -> scheme.primary
                else -> colors.unselectedColor
            }
            val rect = Rect(0f, 0f, size.width, size.height)
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val radius = minOf(size.width, size.height) * 0.5f
            if (layer > 0f) drawCircle(center, radius, dot.withAlpha(layer))
            drawBorder(rect, CornerRadius(radius), lerp(unselected, dot, position),
                metrics.checkboxBorder)
            if (position > 0f) {
                drawCircle(center, metrics.radioDot * position, dot)
            }
        }
    }
}

data class SwitchColors(
    val checkedThumbColor: Color,
    val checkedTrackColor: Color,
    val checkedBorderColor: Color,
    val uncheckedThumbColor: Color,
    val uncheckedTrackColor: Color,
    val uncheckedBorderColor: Color,
    val disabledCheckedThumbColor: Color,
    val disabledCheckedTrackColor: Color,
    val disabledCheckedBorderColor: Color,
    val disabledUncheckedThumbColor: Color,
    val disabledUncheckedTrackColor: Color,
    val disabledUncheckedBorderColor: Color,
)

object SwitchDefaults {

    @Composable
    fun colors(
        checkedThumbColor: Color = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
        checkedBorderColor: Color = Color.Transparent,
        uncheckedThumbColor: Color = MaterialTheme.colorScheme.outline,
        uncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
        uncheckedBorderColor: Color = Color.Transparent,
        disabledCheckedThumbColor: Color = MaterialTheme.colorScheme.surface,
        disabledCheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
        disabledCheckedBorderColor: Color = Color.Transparent,
        disabledUncheckedThumbColor: Color = MaterialTheme.colorScheme.surface,
        disabledUncheckedTrackColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
        disabledUncheckedBorderColor: Color = Color.Transparent,
    ): SwitchColors = SwitchColors(
        checkedThumbColor = checkedThumbColor,
        checkedTrackColor = checkedTrackColor,
        checkedBorderColor = checkedBorderColor,
        uncheckedThumbColor = uncheckedThumbColor,
        uncheckedTrackColor = uncheckedTrackColor,
        uncheckedBorderColor = uncheckedBorderColor,
        disabledCheckedThumbColor = disabledCheckedThumbColor,
        disabledCheckedTrackColor = disabledCheckedTrackColor,
        disabledCheckedBorderColor = disabledCheckedBorderColor,
        disabledUncheckedThumbColor = disabledUncheckedThumbColor,
        disabledUncheckedTrackColor = disabledUncheckedTrackColor,
        disabledUncheckedBorderColor = disabledUncheckedBorderColor,
    )
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = LocalColorScheme.current.resolvedSwitchColors,
    interactionSource: MutableInteractionSource? = null,
) {
    val control = remember { SelectionControl() }
    val source = interactionSource ?: control.source
    val animation = rememberAnimatedFloat(if (checked) 1f else 0f, ControlMotion)
    val checkedRef = control.checkedRef
    checkedRef.value = checked
    val holder = control.holder
    holder.checked = checked
    holder.enabled = enabled
    holder.toggle = onCheckedChange
    holder.checkedRef = checkedRef
    SwitchVisual(animation.value, source, holder, colors, enabled, modifier)
}

@Composable
private fun SwitchVisual(
    positionState: State<Float>,
    source: MutableInteractionSource,
    holder: SelectionSemanticsHolder,
    colors: SwitchColors,
    enabled: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val semantics = remember {
        Modifier.semanticsDynamic {
            val toggleRef = holder.toggle
            val ref = holder.checkedRef
            val action = if (toggleRef != null && ref != null) {
                { toggleRef(!ref.value) }
            } else null
            SemanticsProperties(
                role = SemanticsRole.Switch,
                toggleableState = holder.checked,
                disabled = !holder.enabled,
                onClick = action,
            )
        }
    }
    val interaction = remember(enabled, source) {
        Modifier.clickable(enabled, source) {
            val toggle = holder.toggle
            if (toggle != null) toggle(!(holder.checkedRef?.value ?: false))
        }.hoverable(enabled, source).focusable(enabled, source)
    }
    val baseModifier = remember(modifier, interaction, semantics) {
        modifier.size(52.dp, 32.dp).then(interaction).then(semantics)
    }
    val metrics = remember { SelectionMetrics(LocalDensity.current) }
    Box(baseModifier) {
        Canvas(FillMaxSizeModifier) {
            val position = positionState.value.coerceIn(0f, 1f)
            val pressed = if (source.pressed) 1f else 0f
            val layer = directStateLayerAlpha(source, enabled)
            val rect = Rect(0f, 0f, size.width, size.height)
            val radius = minOf(size.width, size.height) * 0.5f
            val baseTrack = if (enabled) {
                lerp(colors.uncheckedTrackColor, colors.checkedTrackColor, position)
            } else {
                lerp(colors.disabledUncheckedTrackColor, colors.disabledCheckedTrackColor, position)
            }
            val track = if (enabled) lerp(baseTrack, scheme.onSurface, layer) else baseTrack
            drawRoundRect(rect, radius, track)
            val borderColor = if (enabled) {
                lerp(colors.uncheckedBorderColor, colors.checkedBorderColor, position)
            } else {
                lerp(colors.disabledUncheckedBorderColor, colors.disabledCheckedBorderColor, position)
            }
            if (!borderColor.isTransparent) {
                drawBorder(rect, CornerRadius(radius), borderColor, metrics.switchBorder)
            }
            val thumb = if (enabled) {
                lerp(colors.uncheckedThumbColor, colors.checkedThumbColor, position)
            } else {
                lerp(colors.disabledUncheckedThumbColor, colors.disabledCheckedThumbColor, position)
            }
            val inset = metrics.switchInset
            val thumbSize = metrics.switchThumb + metrics.switchPressedThumb * pressed
            val travel = if (layoutDirection.isRtl) 1f - position else position
            val left = inset + (size.width - inset * 2f - thumbSize) * travel
            drawCircle(Offset(left + thumbSize * 0.5f, size.height * 0.5f), thumbSize * 0.5f, thumb)
        }
    }
}

private class SliderMetrics(density: Density) {
    val handleWidth = with(density) { 4.dp.toPx() }
    val pressedHandleWidth = with(density) { 2.dp.toPx() }
    val gap = with(density) { 6.dp.toPx() }
    val sideInset = handleWidth / 2f
    val trackHeight = with(density) { 16.dp.toPx() }
    val handleHalfHeight = with(density) { 22.dp.toPx() }
}

@Stable
private class SliderInteractionHolder {
    var valueRange: ClosedFloatingPointRange<Float> = 0f..1f
    var steps: Int = 0
    var onValueChange: (Float) -> Unit = {}
    var onValueChangeFinished: (() -> Unit)? = null
    private val draggingState = mutableStateOf(false)
    var draggingValue: Boolean = false

    var dragging: Boolean
        get() = draggingValue
        set(value) {
            if (draggingValue != value) {
                draggingValue = value
                draggingState.value = value
            }
        }
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = SliderDefaultValueRange,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = LocalColorScheme.current.resolvedSliderColors,
    interactionSource: MutableInteractionSource? = null,
) {
    require(steps >= 0) { "steps must be non-negative" }
    val range = valueRange.endInclusive - valueRange.start
    val fraction = if (range == 0f) 0f else ((value - valueRange.start) / range).coerceIn(0f, 1f)
    val fractionState = remember { mutableStateOf(fraction) }
    fractionState.value = fraction
    val holder = remember { SliderInteractionHolder() }
    holder.valueRange = valueRange
    holder.steps = steps
    holder.onValueChange = onValueChange
    holder.onValueChangeFinished = onValueChangeFinished
    SliderContent(fractionState, holder, modifier, enabled, colors, interactionSource)
}

@Composable
private fun SliderContent(
    fractionState: MutableState<Float>,
    holder: SliderInteractionHolder,
    modifier: Modifier,
    enabled: Boolean,
    colors: SliderColors,
    interactionSource: MutableInteractionSource?,
) {
    val scheme = MaterialTheme.colorScheme
    val density = cn.enaium.compencil.ui.LocalDensity.current
    val metrics = remember(density) { SliderMetrics(density) }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val semantics = remember(enabled) {
        Modifier.semanticsDynamic {
            SemanticsProperties(
                role = SemanticsRole.Slider,
                stateDescription = "${(fractionState.value * 100).toInt()}%",
                disabled = !enabled,
            )
        }
    }
    val interaction = remember(enabled, source, metrics) {
        if (enabled) {
            Modifier.pointerInput { change ->
                if (change.type == PointerEventType.Press || (change.type == PointerEventType.Move && change.pressed)) {
                    val width = change.size.width.toFloat()
                    if (width > metrics.sideInset * 2) {
                        holder.dragging = true
                        val range = holder.valueRange.endInclusive - holder.valueRange.start
                        var updated = ((change.localPosition.x - metrics.sideInset) / (width - metrics.sideInset * 2)).coerceIn(0f, 1f)
                        if (holder.steps > 0) {
                            val intervals = holder.steps + 1
                            updated = (updated * intervals).roundToInt() / intervals.toFloat()
                        }
                        holder.onValueChange(holder.valueRange.start + updated * range)
                        change.consume()
                    }
                }
                if (change.type == PointerEventType.Release) {
                    holder.dragging = false
                    holder.onValueChangeFinished?.invoke()
                }
            }.hoverable(enabled, source).focusable(enabled, source)
        } else Modifier
    }
    val baseModifier = remember(modifier, interaction, semantics) {
        modifier.fillMaxWidth().height(44.dp).then(interaction).then(semantics)
    }
    Canvas(baseModifier) {
        val activeColor = if (enabled) colors.activeTrackColor else scheme.onSurface.withAlpha(0.38f)
        val thumbColor = if (enabled) colors.thumbColor else scheme.onSurface.withAlpha(0.38f)
        val inactiveColor = if (enabled) colors.inactiveTrackColor else scheme.onSurface.withAlpha(0.12f)
        val pressed = holder.draggingValue || source.pressed
        val displayHandleWidth = metrics.handleWidth
        val displayedHandleHalfWidth = (if (pressed) metrics.pressedHandleWidth else displayHandleWidth) / 2f
        val centerY = size.height / 2f
        val fraction = fractionState.value
        val thumbX = metrics.sideInset + (size.width - metrics.sideInset * 2) * fraction
        val activeEnd = (thumbX - metrics.gap - displayedHandleHalfWidth).coerceAtLeast(0f)
        val inactiveStart = (thumbX + metrics.gap + displayedHandleHalfWidth).coerceAtMost(size.width)
        if (activeEnd > 0f) {
            drawRoundRect(
                Rect(0f, centerY - metrics.trackHeight / 2f, activeEnd, centerY + metrics.trackHeight / 2f),
                metrics.trackHeight / 2f,
                activeColor,
            )
        }
        if (inactiveStart < size.width) {
            drawRoundRect(
                Rect(inactiveStart, centerY - metrics.trackHeight / 2f, size.width, centerY + metrics.trackHeight / 2f),
                metrics.trackHeight / 2f,
                inactiveColor,
            )
        }
        // Material 3 Expressive uses a 4x44dp vertical bar handle, not a circular thumb.
        drawRoundRect(
            Rect(
                thumbX - displayedHandleHalfWidth,
                centerY - metrics.handleHalfHeight,
                thumbX + displayedHandleHalfWidth,
                centerY + metrics.handleHalfHeight,
            ),
            displayedHandleHalfWidth,
            thumbColor,
        )
    }
}
