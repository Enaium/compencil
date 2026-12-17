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
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size

@Composable
fun ElevatedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.primary,
    ),
    elevation: Dp = 1.dp,
    contentPadding: Dp = 24.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        contentPadding = contentPadding,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun SmallFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val source = remember { MutableInteractionSource() }
    val elevation = animateDpAsState(if (source.isPressed.value) 3.dp else 6.dp, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val fill = contentColor.withAlpha(layer).compositeOver(containerColor)
    Box(
        modifier.size(40.dp).shadow(elevation, shape).clip(shape).background(fill, shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source),
        contentAlignment = Alignment.Center,
    ) { CompositionLocalProvider(LocalContentColor provides contentColor) { content() } }
}

@Composable
fun LargeFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val source = remember { MutableInteractionSource() }
    val elevation = animateDpAsState(if (source.isPressed.value) 3.dp else 6.dp, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val fill = contentColor.withAlpha(layer).compositeOver(containerColor)
    Box(
        modifier.size(96.dp).shadow(elevation, shape).clip(shape).background(fill, shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source),
        contentAlignment = Alignment.Center,
    ) { CompositionLocalProvider(LocalContentColor provides contentColor) { content() } }
}

@Composable
fun FilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    borderColor = null,
    content = content,
)

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    borderColor = null,
    content = content,
)

@Composable
fun OutlinedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    container = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor = MaterialTheme.colorScheme.outline,
    content = content,
)

@Composable
fun IconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = { onCheckedChange(!checked) },
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    borderColor = null,
    checked = checked,
    uncheckedContainer = Color.Transparent,
    uncheckedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    content = content,
)

@Composable
private fun IconButtonVariant(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    container: Color,
    contentColor: Color,
    borderColor: Color?,
    checked: Boolean? = null,
    uncheckedContainer: Color = container,
    uncheckedContentColor: Color = contentColor,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(
        when (checked) {
            true -> 1f
            false -> 0f
            null -> 1f
        },
        ControlMotion,
    ).value
    val layer = stateLayerAlpha(source, enabled)
    val resolvedContainer = if (checked != null) lerp(uncheckedContainer, container, position) else container
    val resolvedContent = if (checked != null) lerp(uncheckedContentColor, contentColor, position) else contentColor
    val disabledContainer = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f)
    val disabledContent = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f)
    val fill = animateColorAsState(if (enabled) resolvedContainer else disabledContainer, ControlMotion).value
    val contentTint = animateColorAsState(if (enabled) resolvedContent else disabledContent, ControlMotion).value
    val overlay = contentTint.withAlpha(layer)
    val focused = source.isFocused.value
    val focusWidth = animateDpAsState(if (focused && enabled) 2.dp else 0.dp, ControlMotion).value
    Box(
        modifier.size(40.dp).clip(CircleShape)
            .background(if (overlay.isTransparent) fill else overlay.compositeOver(fill), CircleShape)
            .let { if (borderColor != null) it.border(1.dp, borderColor, CircleShape) else it }
            .let { if (focusWidth > 0.dp) it.border(focusWidth, MaterialTheme.colorScheme.primary, CircleShape) else it }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source).focusable(enabled, source),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentTint) { content() }
    }
}

@Composable
fun FilledIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = { onCheckedChange(!checked) },
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    borderColor = null,
    checked = checked,
    uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
    uncheckedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    content = content,
)

@Composable
fun FilledTonalIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = { onCheckedChange(!checked) },
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    borderColor = null,
    checked = checked,
    uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
    uncheckedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    content = content,
)

@Composable
fun OutlinedIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = IconButtonVariant(
    onClick = { onCheckedChange(!checked) },
    modifier = modifier,
    enabled = enabled,
    container = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    borderColor = MaterialTheme.colorScheme.outline,
    checked = checked,
    uncheckedContainer = Color.Transparent,
    uncheckedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    content = content,
)
