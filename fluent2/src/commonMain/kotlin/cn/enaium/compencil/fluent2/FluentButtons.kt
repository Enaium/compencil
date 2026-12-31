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

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.defaultMinSize
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size

enum class FluentButtonAppearance {
    Primary,
    Secondary,
    Subtle,
    Outline,
    Transparent,
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    appearance: FluentButtonAppearance = FluentButtonAppearance.Secondary,
    content: @Composable () -> Unit,
) {
    ActionButton(onClick, modifier, enabled, appearance, content = content)
}

@Composable
fun Button(
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    appearance: FluentButtonAppearance = FluentButtonAppearance.Secondary,
    content: @Composable () -> Unit,
) {
    ActionButton(onClick, modifier, enabled, appearance) {
        Icon(icon, null, Modifier.size(20.dp))
        content()
    }
}

@Composable
private fun ActionButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    appearance: FluentButtonAppearance,
    iconOnly: Boolean = false,
    compound: Boolean = false,
    segment: Boolean = false,
    checked: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val radii = FluentTheme.radii
    val typography = FluentTheme.typography
    val compact = FluentTheme.density == FluentDensity.Compact
    val source = remember { MutableInteractionSource() }
    val hovered = source.isHovered.value
    val pressed = source.isPressed.value
    val focus = animatedFocus(source, enabled)
    val shape = RoundedCornerShape(if (segment) 0.dp else radii.small)

    val background: Color
    val foreground: Color
    val borderColor: Color?
    when (appearance) {
        FluentButtonAppearance.Primary -> {
            foreground = if (enabled) colors.onBrand else colors.neutralForegroundDisabled
            background = when {
                !enabled -> colors.neutralBackgroundDisabled
                pressed -> colors.brandBackgroundPressed
                hovered -> colors.brandBackgroundHover
                else -> colors.brandBackground
            }
            borderColor = null
        }
        FluentButtonAppearance.Secondary -> {
            foreground = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled
            background = when {
                !enabled -> colors.neutralBackgroundDisabled
                pressed -> colors.neutralBackgroundPressed
                hovered -> colors.neutralBackgroundHover
                checked -> colors.neutralBackgroundSelected
                else -> colors.neutralBackground1
            }
            borderColor = if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled
        }
        FluentButtonAppearance.Subtle -> {
            foreground = when {
                !enabled -> colors.neutralForegroundDisabled
                hovered || pressed -> colors.neutralForeground1
                else -> colors.neutralForeground2
            }
            background = when {
                !enabled -> Color.Transparent
                pressed -> colors.subtleBackgroundPressed
                hovered -> colors.subtleBackgroundHover
                else -> Color.Transparent
            }
            borderColor = null
        }
        FluentButtonAppearance.Outline -> {
            foreground = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled
            background = Color.Transparent
            borderColor = if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled
        }
        FluentButtonAppearance.Transparent -> {
            foreground = when {
                !enabled -> colors.neutralForegroundDisabled
                hovered || pressed -> colors.brandForeground
                else -> colors.neutralForeground2
            }
            background = Color.Transparent
            borderColor = null
        }
    }
    val containerColor = animateColorAsState(background, ControlMotion)
    val contentColor = animateColorAsState(foreground, ControlMotion).value
    val stroke = animateColorAsState(borderColor ?: Color.Transparent, ControlMotion)
    val side = if (compact) 24.dp else 32.dp
    val minWidth = if (iconOnly) side else if (compact) 64.dp else 96.dp

    val interaction = modifier
        .clip(shape)
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, density)
            val container = containerColor.value
            when (outline) {
                is Outline.RoundedRectangle -> drawRoundRect(outline.rect, outline.cornerRadius, container)
                is Outline.Rectangle -> drawRect(outline.rect, container)
                is Outline.Arbitrary -> drawPath(outline.path, container)
            }
            drawContent()
            val strokeColor = stroke.value
            if (!segment && !strokeColor.isTransparent) {
                val borderWidth = with(density) { 1.dp.toPx() }
                when (outline) {
                    is Outline.RoundedRectangle -> drawBorder(outline.rect, outline.cornerRadius, strokeColor, borderWidth)
                    is Outline.Rectangle -> drawBorder(outline.rect, CornerRadius.Zero, strokeColor, borderWidth)
                    is Outline.Arbitrary -> drawPath(outline.path, strokeColor, Stroke(width = borderWidth))
                }
            }
        }
        .let { base ->
            if (enabled && focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
        }
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .defaultMinSize(minWidth = minWidth, minHeight = side)
    Box(interaction, contentAlignment = Alignment.Center) {
        val horizontal = if (compact) 9.dp else 13.dp
        val padding = when {
            iconOnly -> Modifier
            compound -> Modifier.padding(start = horizontal, end = horizontal,
                top = if (compact) 9.dp else 15.dp, bottom = if (compact) 11.dp else 17.dp)
            else -> Modifier.padding(horizontal = horizontal)
        }
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides if (compact && !compound) typography.caption1 else typography.body1Strong,
        ) {
            Row(
                modifier = padding,
                horizontalArrangement = HorizontalArrangement.spacedBy(if (compound) 12.dp else if (compact) 4.dp else 6.dp),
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
    ActionButton(onClick, modifier, enabled, FluentButtonAppearance.Subtle, iconOnly = true) {
        Box(Modifier.size(20.dp), Alignment.Center) { content() }
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick, modifier.semantics { label = contentDescription }, enabled) {
        Icon(icon, null, Modifier.size(20.dp))
    }
}

@Composable
fun CompoundButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    ActionButton(onClick, modifier, enabled, FluentButtonAppearance.Secondary, compound = true, content = content)
}

@Composable
fun CompoundButton(
    onClick: () -> Unit,
    label: String,
    secondaryText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    CompoundButton(onClick, modifier, enabled) {
        if (icon != null) Icon(icon, null, Modifier.size(40.dp))
        Column {
            Text(label)
            val caption = FluentTheme.typography.caption1
            val secondary = animateColorAsState(
                if (enabled) FluentTheme.colors.neutralForeground2 else FluentTheme.colors.neutralForegroundDisabled,
                ControlMotion,
            ).value
            Text(secondaryText, style = caption.copy(lineHeight = caption.fontSize), color = secondary)
        }
    }
}

@Composable
fun ToggleButton(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    ActionButton(onClick, modifier.semantics { this.checked = checked }, enabled, FluentButtonAppearance.Secondary,
        checked = checked, content = content)
}

@Composable
fun SplitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Button(onClick, modifier, enabled, FluentButtonAppearance.Secondary, content)
}

@Composable
fun SplitButton(
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    menuLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menuModifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val stroke = animateColorAsState(
        if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled,
        ControlMotion,
    ).value
    val height = if (FluentTheme.density == FluentDensity.Compact) 24.dp else 32.dp
    Row(modifier.clip(shape).border(1.dp, stroke, shape)) {
        ActionButton(onClick, Modifier, enabled, FluentButtonAppearance.Secondary, segment = true, content = content)
        Spacer(Modifier.size(1.dp, height).background(stroke))
        ActionButton(onMenuClick, menuModifier.semantics { label = menuLabel }, enabled, FluentButtonAppearance.Secondary,
            iconOnly = true, segment = true) {
            val ink = LocalContentColor.current
            Canvas(Modifier.size(12.dp)) {
                val unit = size.width / 12f
                drawLine(Offset(2 * unit, 4 * unit), Offset(6 * unit, 8 * unit), ink, unit)
                drawLine(Offset(6 * unit, 8 * unit), Offset(10 * unit, 4 * unit), ink, unit)
            }
        }
    }
}
