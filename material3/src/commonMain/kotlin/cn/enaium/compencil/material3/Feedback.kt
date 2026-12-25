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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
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
import cn.enaium.compencil.ui.fillMaxHeight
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
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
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

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val animated = animateFloatAsState(progress?.coerceIn(0f, 1f) ?: 0f, tween(350)).value
    val current = progress?.let { animated }
    val phase = if (current == null) rememberRepeatingPhase(1600).value else 0f
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val radius = size.height * 0.5f
        drawRoundRect(Rect(0f, 0f, size.width, size.height), radius, trackColor)
        val start: Float
        val end: Float
        if (current == null) {
            val t = (phase + 0.25f) % 1f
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
    val animated = animateFloatAsState(progress?.coerceIn(0f, 1f) ?: 0f, tween(350)).value
    val current = progress?.let { animated }
    val phase = if (current == null) rememberRepeatingPhase(1400).value else 0f
    Canvas(modifier) {
        val width = with(density) { 3.dp.toPx() }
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
