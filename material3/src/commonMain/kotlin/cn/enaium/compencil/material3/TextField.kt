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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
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
    val labelColor = when {
        !enabled -> disabledColor
        isError -> scheme.error
        focused -> scheme.primary
        else -> scheme.onSurfaceVariant
    }
    val strokeColor = when {
        outlined && !enabled -> scheme.onSurface.withAlpha(0.12f)
        outlined && !focused && !isError -> scheme.outline
        else -> labelColor
    }
    val stroke = if (focused) 2.dp else 1.dp
    val body: @Composable () -> Unit = {
        val row = Modifier.fillMaxWidth().then(FieldHeight)
        Row(if (outlined) row.textFieldContainer() else row, verticalAlignment = Alignment.Center) {
            val iconColor = if (enabled) scheme.onSurfaceVariant else disabledColor
            FieldIcon(leadingIcon, iconColor)
            Spacer(Modifier.width(if (leadingIcon == null) 16.dp else 4.dp))
            val filledLabel = !outlined && floating
            val verticalPadding = if (filledLabel) 8.dp else 16.dp
            Column(Modifier.weight(1f)) {
                Box {
                    if (filledLabel && label != null) {
                        Text(label, Modifier.padding(top = verticalPadding), color = labelColor, style = typography.bodySmall)
                    }
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    val hint = if (!floating && label != null) label else placeholder
                    Box {
                        if (value.isEmpty() && hint != null) {
                            Text(hint, Modifier.padding(top = if (filledLabel) 0.dp else verticalPadding,
                                bottom = verticalPadding), color = if (hint == label) labelColor else iconColor, style = typography.bodyLarge,
                                maxLines = if (singleLine) 1 else Int.MAX_VALUE)
                        }
                    }
                    val editor = Modifier.fillMaxWidth().semantics { this.label = label ?: placeholder }
                        .padding(top = if (filledLabel) 0.dp else verticalPadding, bottom = verticalPadding).clipToBounds()
                    BasicTextField(value, onValueChange, editor, enabled, typography.bodyLarge, singleLine, source,
                        cursorColor = if (isError) scheme.error else scheme.primary,
                        textColor = if (enabled) scheme.onSurface else disabledColor)
                }
            }
            Spacer(Modifier.width(if (trailingIcon == null) 16.dp else 4.dp))
            FieldIcon(trailingIcon, if (enabled && isError) scheme.error else iconColor)
        }
    }
    if (outlined) {
        OutlinedFieldFrame(modifier, label, floating, labelColor, stroke, strokeColor, body)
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
private fun FieldIcon(icon: (@Composable () -> Unit)?, color: Color) {
    if (icon != null) {
        Box(Modifier.then(FieldIconSize), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides color, content = icon)
        }
    }
}

private class OutlineSlice(var x: Int = 0, var y: Int = 0, var frame: IntSize = IntSize.Zero)

@Composable
private fun OutlinedFieldFrame(
    modifier: Modifier, label: String?, floating: Boolean, labelColor: Color, stroke: Dp,
    strokeColor: Color, body: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.extraSmall
    val slices = remember { Array(3) { OutlineSlice() } }
    Layout(modifier, MeasurePolicy { scope, slots, constraints ->
        val limits = constraints.loosen()
        val inset = with(scope.density) { 12.dp.roundToPx() }
        val caption = if (label == null) null else slots[1].measure(limits.shrink(inset * 2, 0))
        val headroom = (caption?.height ?: 0) / 2
        val field = slots[0].measure(constraints.shrink(0, headroom))
        val width = field.width
        val height = field.height
        val gapWidth = if (floating) (caption?.width ?: 0).coerceAtMost((width - inset * 2).coerceAtLeast(0)) else 0
        val gapX = (if (scope.layoutDirection.isRtl) width - inset - gapWidth else inset).coerceIn(0, width - gapWidth)
        val gapEnd = gapX + gapWidth
        val startIndex = if (label == null) 1 else 2
        // Clip only the border behind the floating caption so the container stays transparent.
        val pieces = List(if (floating) 3 else 1) { i ->
            val slice = slices[i]
            slice.x = when (i) { 1 -> gapX; 2 -> gapEnd; else -> 0 }
            slice.y = if (i == 1) headroom.coerceAtMost(height / 2) else 0
            slice.frame = IntSize(width, height)
            val end = if (floating && i == 0) gapX else if (i == 1) gapEnd else width
            slots[startIndex + i].measure(Constraints.fixed(end - slice.x, height - slice.y))
        }
        scope.layout(width, constraints.constrainHeight(headroom + height)) { x, y ->
            field.place(x, y + headroom)
            if (floating) caption?.place(x + gapX, y)
            pieces.forEachIndexed { i, piece -> piece.place(x + slices[i].x, y + headroom + slices[i].y) }
        }
    }) {
        body()
        if (label != null) {
            Text(label, Modifier.padding(horizontal = 4.dp), color = labelColor, style = MaterialTheme.typography.bodySmall)
        }
        repeat(if (floating) 3 else 1) { i ->
            val slice = slices[i]
            Layout(Modifier.clipToBounds(), MeasurePolicy { scope, slots, limits ->
                val border = slots.single().measure(Constraints.fixed(slice.frame))
                scope.layout(limits.maxWidth, limits.maxHeight) { x, y -> border.place(x - slice.x, y - slice.y) }
            }) { Box(Modifier.border(stroke, strokeColor, shape)) {} }
        }
    }
}
