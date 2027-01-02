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
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.ReadOnlyComposable
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size

internal val ControlMotion = tween(150)

internal fun directStateLayerAlpha(source: MutableInteractionSource, enabled: Boolean): Float = when {
    !enabled -> 0f
    source.pressed -> 0.12f
    source.hovered -> 0.08f
    else -> 0f
}

@Composable
internal fun animatedStateLayerAlpha(source: MutableInteractionSource, enabled: Boolean): State<Float> {
    val target = when {
        !enabled -> 0f
        source.isPressed.value -> 0.12f
        source.isHovered.value -> 0.08f
        else -> 0f
    }
    return animateFloatAsState(target, ControlMotion)
}

@Composable
internal fun stateLayerAlpha(source: MutableInteractionSource, enabled: Boolean): Float =
    animatedStateLayerAlpha(source, enabled).value

data class ButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

internal val ColorScheme.resolvedButtonColors: ButtonColors
    get() = cachedButtonColors ?: ButtonColors(
        primary, onPrimary, onSurface.withAlpha(0.12f), onSurface.withAlpha(0.38f),
    ).also { cachedButtonColors = it }

internal val ColorScheme.resolvedFilledTonalButtonColors: ButtonColors
    get() = cachedFilledTonalButtonColors ?: ButtonColors(
        secondaryContainer, onSecondaryContainer, onSurface.withAlpha(0.12f), onSurface.withAlpha(0.38f),
    ).also { cachedFilledTonalButtonColors = it }

internal val ColorScheme.resolvedOutlinedButtonColors: ButtonColors
    get() = cachedOutlinedButtonColors ?: ButtonColors(
        Color.Transparent, primary, Color.Transparent, onSurface.withAlpha(0.38f),
    ).also { cachedOutlinedButtonColors = it }

internal val ColorScheme.resolvedTextButtonColors: ButtonColors
    get() = cachedTextButtonColors ?: ButtonColors(
        Color.Transparent, primary, Color.Transparent, onSurface.withAlpha(0.38f),
    ).also { cachedTextButtonColors = it }

internal val defaultButtonColors: ButtonColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedButtonColors

internal val defaultFilledTonalButtonColors: ButtonColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedFilledTonalButtonColors

internal val defaultOutlinedButtonColors: ButtonColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedOutlinedButtonColors

internal val defaultTextButtonColors: ButtonColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedTextButtonColors

object ButtonDefaults {

    @Composable
    fun buttonColors(
        containerColor: Color = MaterialTheme.colorScheme.primary,
        contentColor: Color = MaterialTheme.colorScheme.onPrimary,
        disabledContainerColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalColors(
        containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledContainerColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun outlinedButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = MaterialTheme.colorScheme.primary,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun textButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = MaterialTheme.colorScheme.primary,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
    ): ButtonColors = ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = defaultButtonColors,
    elevation: Dp = 2.dp,
    contentPadding: Dp = 24.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed = source.isPressed.value
    val layer = stateLayerAlpha(source, enabled)
    val focused = source.isFocused.value
    val elevationValue = animateDpAsState(if (pressed) 0.dp else elevation, ControlMotion).value
    val focus = animateFloatAsState(if (focused && enabled) 1f else 0f, ControlMotion).value
    val containerBase = animateColorAsState(
        if (enabled) colors.containerColor else colors.disabledContainerColor,
        ControlMotion,
    ).value
    val container = if (enabled) lerp(containerBase, colors.contentColor, layer) else containerBase
    val contentColor = animateColorAsState(
        if (enabled) colors.contentColor else colors.disabledContentColor,
        ControlMotion,
    ).value
    val interaction = modifier
        .shadow(elevationValue, shape)
        .clip(shape)
        .background(container, shape)
        .let { base ->
            if (focus > 0f) base.border(2.dp * focus, scheme.primary, shape) else base
        }
        .let { base ->
            if (border != null) base.border(border.width, border.color, shape) else base
        }
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .height(40.dp)
        .padding(horizontal = contentPadding)
    Box(interaction, contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                horizontalArrangement = HorizontalArrangement.Center,
                verticalAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = defaultFilledTonalButtonColors,
    elevation: Dp = 0.dp,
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
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = defaultOutlinedButtonColors,
    elevation: Dp = 0.dp,
    contentPadding: Dp = 24.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused = source.isFocused.value
    val contentColor = animateColorAsState(
        if (enabled) colors.contentColor else colors.disabledContentColor,
        ControlMotion,
    ).value
    val defaultBorderColor = animateColorAsState(
        when {
            !enabled -> scheme.onSurface.withAlpha(0.12f)
            focused -> scheme.primary
            else -> scheme.outline
        },
        ControlMotion,
    ).value
    val defaultBorderWidth = animateDpAsState(if (focused && enabled) 2.dp else 1.dp, ControlMotion).value
    val borderColor = border?.color ?: defaultBorderColor
    val borderWidth = border?.width ?: defaultBorderWidth
    val overlay = scheme.primary.withAlpha(stateLayerAlpha(source, enabled))
    val interaction = modifier
        .let { base -> if (elevation > Dp.Zero) base.shadow(elevation, shape) else base }
        .clip(shape)
        .background(colors.containerColor, shape)
        .let { base -> if (!overlay.isTransparent) base.background(overlay, shape) else base }
        .border(borderWidth, borderColor, shape)
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .height(40.dp)
        .padding(horizontal = contentPadding)
    Box(interaction, contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                horizontalArrangement = HorizontalArrangement.Center,
                verticalAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = defaultTextButtonColors,
    elevation: Dp = 0.dp,
    contentPadding: Dp = 12.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused = source.isFocused.value
    val contentColor = animateColorAsState(
        if (enabled) colors.contentColor else colors.disabledContentColor,
        ControlMotion,
    ).value
    val focusWidth = animateDpAsState(if (focused && enabled) 2.dp else 0.dp, ControlMotion).value
    val overlay = scheme.primary.withAlpha(stateLayerAlpha(source, enabled))
    val interaction = modifier
        .let { base -> if (elevation > Dp.Zero) base.shadow(elevation, shape) else base }
        .clip(shape)
        .let { base -> if (!overlay.isTransparent) base.background(overlay, shape) else base }
        .let { base -> if (focusWidth > 0.dp) base.border(focusWidth, scheme.primary, shape) else base }
        .let { base -> if (border != null) base.border(border.width, border.color, shape) else base }
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .height(40.dp)
        .padding(horizontal = contentPadding)
    Box(interaction, contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                horizontalArrangement = HorizontalArrangement.Center,
                verticalAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val focused = source.isFocused.value
    val focusWidth = animateDpAsState(if (focused && enabled) 2.dp else 0.dp, ControlMotion)
    val layer = animatedStateLayerAlpha(source, enabled)
    val contentColor = animateColorAsState(
        if (enabled) scheme.onSurfaceVariant else scheme.onSurface.withAlpha(0.38f),
        ControlMotion,
    ).value
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .drawBehind {
                val radius = minOf(size.width, size.height) * 0.5f
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val layerValue = layer.value.coerceIn(0f, 1f)
                if (layerValue > 0f) {
                    drawCircle(center, radius, scheme.onSurface.withAlpha(layerValue))
                }
                val focusPx = with(density) { focusWidth.value.toPx() }
                if (focusPx > 0f) {
                    drawBorder(
                        Rect(0f, 0f, size.width, size.height),
                        CornerRadius.all(radius),
                        scheme.primary,
                        focusPx,
                    )
                }
            }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val elevation = animateDpAsState(if (source.isPressed.value) 3.dp else 6.dp, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val container = contentColor.withAlpha(layer).compositeOver(containerColor)
    Box(
        modifier
            .size(56.dp)
            .shadow(elevation, shape)
            .clip(shape)
            .background(container, shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun ExtendedFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val elevation = animateDpAsState(if (source.isPressed.value) 3.dp else 6.dp, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val container = contentColor.withAlpha(layer).compositeOver(containerColor)
    Box(
        modifier
            .height(56.dp)
            .shadow(elevation, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .background(container, MaterialTheme.shapes.large)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row {
                content()
            }
        }
    }
}
