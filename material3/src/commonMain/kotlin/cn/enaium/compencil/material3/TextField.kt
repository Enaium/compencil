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
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.TextFieldState
import cn.enaium.compencil.ui.textFieldContainer
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    MaterialField(value, onValueChange, modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = false)
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    MaterialField(value, onValueChange, modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = true)
}

private val FieldHeight = MaterialSizeLimits(minHeight = 56.dp)
private val FieldIconSize = MaterialSizeLimits(minHeight = 48.dp, minWidth = 48.dp)

/** State-based Material 3 filled text field. */
@Composable
fun TextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    MaterialField(
        state.text,
        { state.setTextAndPlaceCursorAtEnd(it) },
        modifier, enabled, label, placeholder, singleLine, isError, leadingIcon, trailingIcon, outlined = false,
    )
}

/** State-based Material 3 outlined text field. */
@Composable
fun OutlinedTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    MaterialField(
        state.text,
        { state.setTextAndPlaceCursorAtEnd(it) },
        modifier, enabled, label, placeholder, singleLine, isError, leadingIcon, trailingIcon, outlined = true,
    )
}

@Composable
private fun MaterialField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier, enabled: Boolean,
    label: String?, placeholder: String?, singleLine: Boolean, isError: Boolean,
    leadingIcon: (@Composable () -> Unit)?, trailingIcon: (@Composable () -> Unit)?, outlined: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val source = remember { MutableInteractionSource() }
    val focused = enabled && source.isFocused.value
    val floating = label != null && (focused || value.isNotEmpty())
    val disabledColor = scheme.onSurface.withAlpha(0.38f)
    val labelColor = animateColorAsState(
        when {
            !enabled -> disabledColor
            isError -> scheme.error
            focused -> scheme.primary
            else -> scheme.onSurfaceVariant
        },
        ControlMotion,
    ).value
    val strokeColor = animateColorAsState(
        when {
            outlined && !enabled -> scheme.onSurface.withAlpha(0.12f)
            outlined && !focused && !isError -> scheme.outline
            else -> labelColor
        },
        ControlMotion,
    ).value
    val stroke = animateDpAsState(if (focused) 2.dp else 1.dp, ControlMotion).value
    val body: @Composable () -> Unit = {
        val row = Modifier.fillMaxWidth().then(FieldHeight)
        Row(if (outlined) row.textFieldContainer() else row, verticalAlignment = Alignment.Center) {
            val iconColor = if (enabled) scheme.onSurfaceVariant else disabledColor
            FieldIcon(leadingIcon, iconColor)
            Spacer(Modifier.width(if (leadingIcon == null) 16.dp else 4.dp))
            Column(Modifier.weight(1f)) {
                if (outlined) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        val hint = if (label != null) (if (floating) placeholder else null) else placeholder
                        Box {
                            if (value.isEmpty() && hint != null) {
                                Text(
                                    hint,
                                    Modifier.padding(top = 16.dp, bottom = 16.dp),
                                    color = iconColor,
                                    style = typography.bodyLarge,
                                    maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                )
                            }
                        }
                        val editor = Modifier.fillMaxWidth().semantics { this.label = label ?: placeholder }
                            .padding(top = 16.dp, bottom = 16.dp).clipToBounds()
                        BasicTextField(value, onValueChange, editor, enabled, typography.bodyLarge, singleLine, source,
                            cursorColor = if (isError) scheme.error else scheme.primary,
                            textColor = if (enabled) scheme.onSurface else disabledColor)
                    }
                } else {
                    FilledFieldContent(
                        value, onValueChange, enabled, label, placeholder, singleLine, isError,
                        labelColor, iconColor, floating, typography, scheme, source,
                    )
                }
            }
            Spacer(Modifier.width(if (trailingIcon == null) 16.dp else 4.dp))
            FieldIcon(trailingIcon, if (enabled && isError) scheme.error else iconColor)
        }
    }
    if (outlined) {
        OutlinedFieldFrame(
            modifier,
            label,
            floating,
            labelColor,
            stroke,
            strokeColor,
            labelRestInset = if (leadingIcon == null) OutlinedFieldLabelRestInset else OutlinedFieldLabelLeadingInset,
            body = body,
        )
    } else {
        val shape = MaterialTheme.shapes.extraSmall
        val topShape = remember(shape) {
            if (shape is RoundedCornerShape) RoundedCornerShape(shape.topStart, shape.topEnd,
                CornerSize.Absolute(0.dp), CornerSize.Absolute(0.dp)) else shape
        }
        val fill = if (enabled) scheme.surfaceContainerHighest else scheme.onSurface.withAlpha(0.04f)
        Box(modifier.textFieldContainer().clip(topShape).background(fill)) {
            body()
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stroke).background(strokeColor)) {}
        }
    }
}

@Composable
private fun FilledFieldContent(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    label: String?,
    placeholder: String?,
    singleLine: Boolean,
    isError: Boolean,
    labelColor: Color,
    iconColor: Color,
    floating: Boolean,
    typography: Typography,
    scheme: ColorScheme,
    source: MutableInteractionSource,
) {
    val progress = animateFloatAsState(if (floating) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    val labelStyle = lerpTextStyle(typography.bodyLarge, typography.bodySmall, progress)
    val contentTop = 16.dp + 8.dp * progress
    val contentBottom = 16.dp - 8.dp * progress
    val labelTop = 16.dp - 8.dp * progress
    val labelY = with(LocalDensity.current) { labelTop.roundToPx() }
    val hint = if (label != null) (if (floating) placeholder else null) else placeholder
    val disabledColor = scheme.onSurface.withAlpha(0.38f)
    Layout(
        Modifier.fillMaxWidth(),
        MeasurePolicy { scope, slots, constraints ->
            val body = slots[0].measure(constraints)
            val caption = if (label == null) null else slots[1].measure(constraints.loosen())
            val width = body.width
            val height = body.height
            val captionX = if (caption == null) 0 else if (scope.layoutDirection.isRtl) width - caption.width else 0
            scope.layout(width, height) { x, y ->
                body.place(x, y)
                if (caption != null) caption.place(x + captionX, y + labelY)
            }
        },
    ) {
        Box(
            Modifier.fillMaxWidth().padding(top = contentTop, bottom = contentBottom),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box {
                if (value.isEmpty() && hint != null) {
                    Text(
                        hint,
                        color = iconColor,
                        style = typography.bodyLarge,
                        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                    )
                }
            }
            val editor = Modifier.fillMaxWidth().semantics { this.label = label ?: placeholder }.clipToBounds()
            BasicTextField(
                value,
                onValueChange,
                editor,
                enabled,
                typography.bodyLarge,
                singleLine,
                source,
                cursorColor = if (isError) scheme.error else scheme.primary,
                textColor = if (enabled) scheme.onSurface else disabledColor,
            )
        }
        if (label != null) {
            Text(label, color = labelColor, style = labelStyle)
        }
    }
}

@Composable
private fun FieldIcon(icon: (@Composable () -> Unit)?, color: Color) {
    if (icon != null) {
        Box(Modifier.then(FieldIconSize), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides color, content = icon)
        }
    }
}

private class OutlineSlice(var x: Int = 0, var y: Int = 0, var frame: IntSize = IntSize.Zero)

private val FieldLabelHorizontalPadding = 4.dp
private val OutlinedFieldLabelRestTop = 16.dp
private val OutlinedFieldLabelRestInset = 16.dp
private val OutlinedFieldLabelLeadingInset = 52.dp

@Composable
internal fun OutlinedFieldFrame(
    modifier: Modifier, label: String?, floating: Boolean, labelColor: Color, stroke: Dp,
    strokeColor: Color, labelRestInset: Dp, body: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.extraSmall
    val typography = MaterialTheme.typography
    val labelProgress = animateFloatAsState(if (floating) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    val labelStyle = lerpTextStyle(typography.bodyLarge, typography.bodySmall, labelProgress)
    val sliceCount = if (label == null) 1 else 3
    val slices = remember { Array(3) { OutlineSlice() } }
    Layout(modifier, MeasurePolicy { scope, slots, constraints ->
        val limits = constraints.loosen()
        val inset = with(scope.density) { 12.dp.roundToPx() }
        val caption = if (label == null) null else slots[1 + sliceCount].measure(limits.shrink(inset * 2, 0))
        val targetLineHeight = with(scope.density) {
            val fontPx = max(1, typography.bodySmall.fontSize.toPx().roundToInt())
            if (typography.bodySmall.lineHeight.isSpecified) {
                max(fontPx, typography.bodySmall.lineHeight.toPx().roundToInt())
            } else {
                max(fontPx, (fontPx * 1.3f).roundToInt())
            }
        }
        // Keep the field geometry stable while the animated caption changes size.
        val headroom = if (caption == null) 0 else targetLineHeight / 2
        val field = slots[0].measure(constraints.shrink(0, headroom))
        val width = field.width
        val height = field.height
        val captionWidth = caption?.width ?: 0
        val gapProgress = (labelProgress * 2f).coerceAtMost(1f)
        val gapWidth = if (caption == null) {
            0
        } else {
            (captionWidth * gapProgress).roundToInt().coerceAtMost((width - inset * 2).coerceAtLeast(0))
        }
        val gapX = (if (scope.layoutDirection.isRtl) width - inset - gapWidth else inset)
            .coerceIn(0, width - gapWidth)
        val gapEnd = gapX + gapWidth
        // Clip only the border behind the floating caption so the container stays transparent.
        val pieces = List(sliceCount) { i ->
            val slice = slices[i]
            slice.x = when (i) { 1 -> gapX; 2 -> gapEnd; else -> 0 }
            slice.y = if (i == 1) headroom.coerceAtMost(height / 2) else 0
            slice.frame = IntSize(width, height)
            val end = when (i) {
                0 -> if (sliceCount > 1) gapX else width
                1 -> gapEnd
                else -> width
            }
            slots[1 + i].measure(
                Constraints.fixed((end - slice.x).coerceAtLeast(0), (height - slice.y).coerceAtLeast(0)),
            )
        }
        val labelPadding = with(scope.density) { FieldLabelHorizontalPadding.roundToPx() }
        val restInset = with(scope.density) { labelRestInset.roundToPx() }
        val restTop = headroom + with(scope.density) { OutlinedFieldLabelRestTop.roundToPx() }
        val labelX = if (scope.layoutDirection.isRtl) {
            val restRight = width - restInset + labelPadding
            val endRight = width - inset
            val boxRight = (restRight + (endRight - restRight) * labelProgress).roundToInt()
            boxRight - captionWidth
        } else {
            val restLeft = restInset - labelPadding
            val endLeft = inset
            (restLeft + (endLeft - restLeft) * labelProgress).roundToInt()
        }
        val labelY = (restTop * (1f - labelProgress)).roundToInt()
        scope.layout(width, constraints.constrainHeight(headroom + height)) { x, y ->
            field.place(x, y + headroom)
            if (caption != null) caption.place(x + labelX, y + labelY)
            pieces.forEachIndexed { i, piece -> piece.place(x + slices[i].x, y + headroom + slices[i].y) }
        }
    }) {
        body()
        repeat(sliceCount) { i ->
            val slice = slices[i]
            Layout(Modifier.clipToBounds(), MeasurePolicy { scope, slots, limits ->
                val border = slots.single().measure(Constraints.fixed(slice.frame))
                scope.layout(limits.maxWidth, limits.maxHeight) { x, y -> border.place(x - slice.x, y - slice.y) }
            }) { Box(Modifier.border(stroke, strokeColor, shape)) {} }
        }
        if (label != null) {
            Text(
                label,
                Modifier.padding(horizontal = FieldLabelHorizontalPadding),
                color = labelColor,
                style = labelStyle,
            )
        }
    }
}

private fun lerpSp(start: Sp, stop: Sp, fraction: Float): Sp =
    if (start.isSpecified && stop.isSpecified) {
        Sp(start.value + (stop.value - start.value) * fraction)
    } else if (fraction >= 1f) {
        stop
    } else {
        start
    }

private fun lerpTextStyle(start: TextStyle, stop: TextStyle, fraction: Float): TextStyle {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop
    return start.copy(
        fontSize = lerpSp(start.fontSize, stop.fontSize, fraction),
        letterSpacing = lerpSp(start.letterSpacing, stop.letterSpacing, fraction),
        lineHeight = lerpSp(start.lineHeight, stop.lineHeight, fraction),
    )
}
