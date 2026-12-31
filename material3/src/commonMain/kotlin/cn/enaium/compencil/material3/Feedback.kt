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

import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.animation.rememberRepeatingPhase
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawArc
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import kotlin.math.PI
import kotlin.math.cos

private val ChipMinHeight = MaterialSizeLimits(minHeight = 32.dp)
private val BadgeMinSize = MaterialSizeLimits(minHeight = 16.dp, minWidth = 16.dp)

@Composable
fun Badge(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onError,
    content: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(8.dp)
    if (content == null) {
        Box(modifier.size(6.dp).clip(shape).background(containerColor)) {}
    } else {
        Box(
            modifier
                .then(BadgeMinSize)
                .clip(shape)
                .background(containerColor)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor, LocalTextStyle provides MaterialTheme.typography.labelSmall) {
                content()
            }
        }
    }
}

@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val labelColor = if (enabled) scheme.onSurface else scheme.onSurface.withAlpha(0.38f)
    val outline = if (enabled) scheme.outline else scheme.onSurface.withAlpha(0.12f)
    Row(
        modifier
            .then(ChipMinHeight)
            .clip(shape)
            .background(labelColor.withAlpha(stateLayerAlpha(source, enabled)))
            .border(1.dp, outline, shape)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) scheme.primary else labelColor) {
                leadingIcon()
            }
        }
        Text(label, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge, color = labelColor)
        if (trailingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides labelColor) {
                trailingIcon()
            }
        }
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val positionState = animateFloatAsState(if (selected) 1f else 0f, ControlMotion)
    if (leadingIcon == null && trailingIcon == null && shape is RoundedCornerShape) {
        FastFilterChip(
            label = label,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            scheme = scheme,
            source = source,
            positionState = positionState,
        )
        return
    }
    val position = positionState.value
    val layer = stateLayerAlpha(source, enabled)
    val contentColor = if (enabled) lerp(scheme.onSurfaceVariant, scheme.onSecondaryContainer, position)
        else scheme.onSurface.withAlpha(0.38f)
    val selectedFill = if (enabled) scheme.secondaryContainer else scheme.onSurface.withAlpha(0.12f)
    val outline = if (enabled) scheme.outline else scheme.onSurface.withAlpha(0.12f)
    val fill = selectedFill.withAlpha(selectedFill.alphaFloat * position)
    val container = contentColor.withAlpha(layer).compositeOver(fill)
    val spacing = if (leadingIcon != null) 8.dp else 8.dp * position
    Row(
        modifier
            .then(ChipMinHeight)
            .clip(shape)
            .background(container, shape)
            .border(1.dp, outline.withAlpha(outline.alphaFloat * (1f - position)), shape)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(spacing),
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                leadingIcon()
            }
        } else if (selected || position > 0f) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                Icon(
                    Icons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp * position).alpha(position),
                )
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
        if (trailingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                trailingIcon()
            }
        }
    }
}

private class ChipLabelLayout {
    var layout: TextLayoutResult? = null
}

@Composable
private fun FastFilterChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: RoundedCornerShape,
    scheme: ColorScheme,
    source: MutableInteractionSource,
    positionState: cn.enaium.compencil.runtime.State<Float>,
) {
    val layer = stateLayerAlpha(source, enabled)
    val labelStyle = MaterialTheme.typography.labelLarge
    val labelHolder = remember { ChipLabelLayout() }
    val checkPath = remember {
        Path().moveTo(5f, 13f).lineTo(10f, 18f).lineTo(19f, 6f)
    }
    val selectedFill = if (enabled) scheme.secondaryContainer else scheme.onSurface.withAlpha(0.12f)
    val outlineBase = if (enabled) scheme.outline else scheme.onSurface.withAlpha(0.12f)
    val contentColorAt: (Float) -> Color = { position ->
        if (enabled) lerp(scheme.onSurfaceVariant, scheme.onSecondaryContainer, position)
        else scheme.onSurface.withAlpha(0.38f)
    }
    val chipModifier = modifier
        .then(ChipMinHeight)
        .clip(shape)
        .drawBehind {
            val position = positionState.value.coerceIn(0f, 1f)
            val contentColor = contentColorAt(position)
            val fill = selectedFill.withAlpha(selectedFill.alphaFloat * position)
            val container = contentColor.withAlpha(layer).compositeOver(fill)
            val borderColor = outlineBase.withAlpha(outlineBase.alphaFloat * (1f - position))
            val borderWidth = with(density) { 1.dp.toPx() }
            when (val outline = shape.createOutline(size, layoutDirection, density)) {
                is Outline.RoundedRectangle -> {
                    drawRoundRect(outline.rect, outline.cornerRadius, container)
                    drawBorder(outline.rect, outline.cornerRadius, borderColor, borderWidth)
                }
                is Outline.Rectangle -> {
                    drawRect(outline.rect, container)
                    drawBorder(outline.rect, CornerRadius.Zero, borderColor, borderWidth)
                }
                is Outline.Arbitrary -> {
                    drawPath(outline.path, container)
                    drawPath(outline.path, borderColor, Stroke(width = borderWidth))
                }
            }
        }
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .padding(horizontal = 16.dp)
    Layout(
        modifier = chipModifier,
        measurePolicy = MeasurePolicy { scope, measurables, constraints ->
            val position = positionState.value.coerceIn(0f, 1f)
            val arrangement = HorizontalArrangement.spacedBy(8.dp * position)
            val gap = with(scope.density) { arrangement.spacing.roundToPx() }
            val checkSize = with(scope.density) { (18.dp * position).roundToPx() }.coerceAtLeast(0)
            val boundedWidth = constraints.hasBoundedWidth
            var used = gap
            val check = measurables[0].measure(
                Constraints(
                    minWidth = checkSize,
                    maxWidth = checkSize,
                    minHeight = 0,
                    maxHeight = constraints.maxHeight,
                ),
            )
            used += check.width
            val labelMax = if (boundedWidth) (constraints.maxWidth - used).coerceAtLeast(0) else constraints.maxWidth
            val label = measurables[1].measure(
                Constraints(minWidth = 0, maxWidth = labelMax, minHeight = 0, maxHeight = constraints.maxHeight),
            )
            used += label.width
            val width = constraints.constrainWidth(used)
            var maxHeight = constraints.minHeight
            if (check.height > maxHeight) maxHeight = check.height
            if (label.height > maxHeight) maxHeight = label.height
            val height = constraints.constrainHeight(maxHeight)
            val positions = arrangement.arrange(
                width,
                intArrayOf(check.width, label.width),
                scope.layoutDirection,
                scope.density,
            )
            val contentSize = IntSize(width, height)
            val checkY = Alignment.Center.align(
                IntSize(check.width, check.height),
                contentSize,
                scope.layoutDirection,
            ).y
            val labelY = Alignment.Center.align(
                IntSize(label.width, label.height),
                contentSize,
                scope.layoutDirection,
            ).y
            scope.layout(width, height) { originX, originY ->
                check.place(originX + positions[0], originY + checkY)
                label.place(originX + positions[1], originY + labelY)
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val position = positionState.value.coerceIn(0f, 1f)
            if (position <= 0f || size.width <= 0f) return@Canvas
            val color = contentColorAt(position)
            val scale = size.width / 24f
            scale(scale, scale, Offset.Zero) {
                drawPath(
                    checkPath,
                    color,
                    stroke = Stroke(width = 2f),
                    alpha = position,
                )
            }
        }
        Text(
            text = label,
            modifier = Modifier.drawWithContent {
                labelHolder.layout?.let { layout -> drawText(layout, contentColorAt(positionState.value.coerceIn(0f, 1f))) }
            },
            color = Color.Transparent,
            style = labelStyle,
            onTextLayout = { labelHolder.layout = it },
        )
    }
}

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val animated = animateFloatAsState(progress?.coerceIn(0f, 1f) ?: 0f, tween(350))
    val repeating = if (progress == null) rememberRepeatingPhase(1600) else null
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val radius = size.height * 0.5f
        drawRoundRect(Rect(0f, 0f, size.width, size.height), radius, trackColor)
        val current = progress?.let { animated.value }
        val start: Float
        val end: Float
        if (current == null) {
            val t = ((repeating?.value ?: 0f) + 0.25f) % 1f
            start = FastOutSlowInEasing.transform((t - 0.3f) / 0.7f)
            end = FastOutSlowInEasing.transform(t / 0.7f)
        } else {
            start = 0f
            end = current
        }
        if (end > start) {
            val left = size.width * (if (layoutDirection.isRtl) 1f - end else start)
            val right = size.width * (if (layoutDirection.isRtl) 1f - start else end)
            drawRoundRect(Rect(left, 0f, right, size.height), minOf(radius, (right - left) / 2f), color)
        }
    }
}

@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier.size(40.dp),
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val animated = animateFloatAsState(progress?.coerceIn(0f, 1f) ?: 0f, tween(350))
    val repeating = if (progress == null) rememberRepeatingPhase(1400) else null
    Canvas(modifier) {
        val width = with(density) { 3.dp.toPx() }
        val current = progress?.let { animated.value }
        val phase = if (current == null) repeating?.value ?: 0f else 0f
        val start = phase * 360f - 90f
        val sweep = if (current == null) {
            145f - 100f * cos(phase * 2f * PI.toFloat())
        } else current * 360f
        drawArc(start + sweep, 360f - sweep, trackColor, width)
        drawArc(start, sweep, color, width)
    }
}

@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color)) {}
}

@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Box(modifier.fillMaxHeight().width(1.dp).background(color)) {}
}
