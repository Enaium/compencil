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
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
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

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = CheckboxDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, enabled)
    val focused = source.isFocused.value
    val shape = RoundedCornerShape(2.dp)
    val fill = if (enabled) colors.checkedColor else colors.disabledCheckedColor
    val mark = if (enabled) colors.checkmarkColor else colors.disabledCheckmarkColor
    val unchecked = animateColorAsState(
        when {
            !enabled -> colors.disabledUncheckedColor
            focused -> MaterialTheme.colorScheme.primary
            else -> colors.uncheckedColor
        },
        ControlMotion,
    ).value
    val borderColor = lerp(unchecked, fill, position)
    val base = fill.withAlpha(fill.alphaFloat * position)
    val container = lerp(unchecked, mark, position).withAlpha(layer).compositeOver(base)
    val toggle = onCheckedChange
    Box(
        modifier
            .size(20.dp)
            .clip(shape)
            .background(container, shape)
            .border(2.dp * (1f - position), borderColor, shape)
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
                disabled = !enabled
                if (toggle != null) this.onClick = { toggle(!checked) }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (position > 0f) {
            Icon(
                Icons.Check,
                contentDescription = null,
                modifier = Modifier.size(14.dp * position),
                tint = mark,
            )
        }
    }
}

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
    colors: RadioButtonColors = RadioButtonDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, enabled)
    val focused = source.isFocused.value
    val dot = if (enabled) colors.selectedColor else colors.disabledSelectedColor
    val unselected = animateColorAsState(
        when {
            !enabled -> colors.disabledUnselectedColor
            focused -> MaterialTheme.colorScheme.primary
            else -> colors.unselectedColor
        },
        ControlMotion,
    ).value
    val borderColor = lerp(unselected, dot, position)
    val action = onClick
    Box(
        modifier
            .size(20.dp)
            .clip(CircleShape)
            .let { if (layer > 0f) it.background(dot.withAlpha(layer), CircleShape) else it }
            .border(2.dp, borderColor, CircleShape)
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
                this.selected = selected
                disabled = !enabled
                this.onClick = action
            },
        contentAlignment = Alignment.Center,
    ) {
        if (position > 0f) {
            Box(
                Modifier
                    .size(10.dp * position)
                    .clip(CircleShape)
                    .background(dot),
            ) {}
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
    colors: SwitchColors = SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    val trackShape = RoundedCornerShape(50)
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value
    val pressed = animateFloatAsState(if (source.isPressed.value) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, enabled)
    val baseTrack = if (enabled) {
        lerp(colors.uncheckedTrackColor, colors.checkedTrackColor, position)
    } else {
        lerp(colors.disabledUncheckedTrackColor, colors.disabledCheckedTrackColor, position)
    }
    val track = if (enabled) lerp(baseTrack, scheme.onSurface, layer) else baseTrack
    val thumb = if (enabled) {
        lerp(colors.uncheckedThumbColor, colors.checkedThumbColor, position)
    } else {
        lerp(colors.disabledUncheckedThumbColor, colors.disabledCheckedThumbColor, position)
    }
    val borderColor = if (enabled) {
        lerp(colors.uncheckedBorderColor, colors.checkedBorderColor, position)
    } else {
        lerp(colors.disabledUncheckedBorderColor, colors.disabledCheckedBorderColor, position)
    }
    val toggle = onCheckedChange
    Box(
        modifier
            .size(52.dp, 32.dp)
            .clip(trackShape)
            .background(track, trackShape)
            .let { base -> if (borderColor.isTransparent) base else base.border(1.dp, borderColor, trackShape) }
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
                toggleableState = checked
                disabled = !enabled
                if (toggle != null) this.onClick = { toggle(!checked) }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.horizontal(2f * position - 1f),
        ) {
            Box(
                Modifier
                    .size(24.dp + 4.dp * pressed)
                    .clip(CircleShape)
                    .background(thumb),
            ) {}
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
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    require(steps >= 0) { "steps must be non-negative" }
    val scheme = MaterialTheme.colorScheme
    val density = cn.enaium.compencil.ui.LocalDensity.current
    val range = valueRange.endInclusive - valueRange.start
    val fraction = if (range == 0f) 0f else ((value - valueRange.start) / range).coerceIn(0f, 1f)
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val dragging = remember { mutableStateOf(false) }
    val displayFraction = animatedSliderFraction(fraction, dragging.value)
    val handleWidth = with(density) { 4.dp.toPx() }
    val gap = with(density) { 6.dp.toPx() }
    val sideInset = handleWidth / 2f
    val trackHeight = with(density) { 16.dp.toPx() }
    val handleHalfHeight = with(density) { 22.dp.toPx() }
    val handleCorner = with(density) { 2.dp.toPx() }
    val active = animateFloatAsState(
        if (dragging.value || source.isHovered.value) 1f else 0f,
        ControlMotion,
    ).value
    val layer = maxOf(stateLayerAlpha(source, enabled), 0.12f * active)
    val interaction = if (enabled) {
        Modifier.pointerInput { change ->
            if (change.type == PointerEventType.Press || (change.type == PointerEventType.Move && change.pressed)) {
                val width = change.size.width.toFloat()
                if (width > sideInset * 2) {
                    dragging.value = true
                    var updated = ((change.localPosition.x - sideInset) / (width - sideInset * 2)).coerceIn(0f, 1f)
                    if (steps > 0) {
                        val intervals = steps + 1
                        updated = (updated * intervals).roundToInt() / intervals.toFloat()
                    }
                    onValueChange(valueRange.start + updated * range)
                    change.consume()
                }
            }
            if (change.type == PointerEventType.Release) {
                dragging.value = false
                onValueChangeFinished?.invoke()
            }
        }.hoverable(enabled, source).focusable(enabled, source)
    } else Modifier
    Box(
        modifier.fillMaxWidth().height(44.dp).then(interaction).semantics {
            role = SemanticsRole.Slider
            stateDescription = "${(fraction * 100).toInt()}%"
            disabled = !enabled
        },
    ) {
        val activeColor = animateColorAsState(
            if (enabled) colors.activeTrackColor else scheme.onSurface.withAlpha(0.38f),
            ControlMotion,
        ).value
        val thumbColor = animateColorAsState(
            if (enabled) colors.thumbColor else scheme.onSurface.withAlpha(0.38f),
            ControlMotion,
        ).value
        val inactiveColor = animateColorAsState(
            if (enabled) colors.inactiveTrackColor else scheme.onSurface.withAlpha(0.12f),
            ControlMotion,
        ).value
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val thumbX = sideInset + (size.width - sideInset * 2) * displayFraction
            val activeEnd = (thumbX - gap - handleWidth / 2f).coerceAtLeast(0f)
            val inactiveStart = (thumbX + gap + handleWidth / 2f).coerceAtMost(size.width)
            if (activeEnd > 0f) {
                drawRoundRect(Rect(0f, centerY - trackHeight / 2f, activeEnd, centerY + trackHeight / 2f),
                    trackHeight / 2f, activeColor)
            }
            if (inactiveStart < size.width) {
                drawRoundRect(Rect(inactiveStart, centerY - trackHeight / 2f, size.width, centerY + trackHeight / 2f),
                    trackHeight / 2f, inactiveColor)
            }
        }
        // Material 3 Expressive uses a 4x44dp vertical bar handle, not a circular thumb.
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val thumbX = sideInset + (size.width - sideInset * 2) * displayFraction
            if (layer > 0f) {
                val haloWidth = with(density) { 20.dp.toPx() }
                drawRoundRect(
                    Rect(thumbX - haloWidth / 2f, centerY - handleHalfHeight, thumbX + haloWidth / 2f, centerY + handleHalfHeight),
                    haloWidth / 2f,
                    thumbColor.withAlpha(layer),
                )
            }
            val expanded = with(density) { 2.dp.toPx() } * active
            drawRoundRect(
                Rect(
                    thumbX - handleWidth / 2f - expanded,
                    centerY - handleHalfHeight,
                    thumbX + handleWidth / 2f + expanded,
                    centerY + handleHalfHeight,
                ),
                handleCorner,
                thumbColor,
            )
        }
    }
}
