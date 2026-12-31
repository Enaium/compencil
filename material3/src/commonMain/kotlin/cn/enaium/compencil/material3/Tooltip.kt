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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.LayoutCoordinates
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.detectTapGestures
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.rememberPopupPositionProvider
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.widthIn
import kotlinx.coroutines.delay

/** How long the pointer or focus must rest on a trigger before its tooltip opens. */
private val TooltipDelayMillis = 500L

private val TooltipTouchDurationMillis = 1500L

private val TooltipGap = 4.dp

private class TooltipAnchor {
    var coordinates: LayoutCoordinates? = null
    var bounds: Rect = Rect.Empty
    var visible: Boolean = false
}

/**
 * Shows [text] in a tooltip above or below [content].
 *
 * Hovering starts a 500ms timer, while long-pressing the content shows the
 * tooltip on touch devices for 1.5 seconds. Moving the pointer away removes a
 * hovered tooltip immediately. The tooltip is a window-level non-modal
 * [Popup], so it is not clipped by the trigger's parent layout and does not
 * intercept page input.
 *
 * The trigger only tracks hover; it is not a focus stop, so touch taps do not
 * open the tooltip through focus. Interactive controls inside [content] keep
 * their own focus behavior.
 */
@Composable
fun TooltipBox(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val latestAnchor = remember { TooltipAnchor() }
    val visible = remember { mutableStateOf(false) }
    val touchVisible = remember { mutableStateOf(false) }
    val hovered = source.isHovered.value

    LaunchedEffect(hovered) {
        if (hovered) {
            delay(TooltipDelayMillis)
            if (source.isHovered.value) {
                val bounds = latestAnchor.coordinates?.boundsInRoot() ?: latestAnchor.bounds
                latestAnchor.bounds = bounds
                anchor.value = bounds
                latestAnchor.visible = true
                visible.value = true
            }
        } else if (!touchVisible.value) {
            latestAnchor.visible = false
            visible.value = false
        }
    }
    LaunchedEffect(touchVisible.value) {
        if (touchVisible.value) {
            val bounds = latestAnchor.coordinates?.boundsInRoot() ?: latestAnchor.bounds
            latestAnchor.bounds = bounds
            anchor.value = bounds
            latestAnchor.visible = true
            visible.value = true
            delay(TooltipTouchDurationMillis)
            touchVisible.value = false
            if (!source.isHovered.value) {
                latestAnchor.visible = false
                visible.value = false
            }
        }
    }

    val trigger = modifier
        .onPlaced { coordinates ->
            latestAnchor.coordinates = coordinates
            if (latestAnchor.visible) {
                val bounds = coordinates.boundsInRoot()
                if (bounds != latestAnchor.bounds) {
                    latestAnchor.bounds = bounds
                    anchor.value = bounds
                }
            }
        }
        .hoverable(interactionSource = source)
        .pointerInput(Unit) {
            detectTapGestures(
                onLongPress = {
                    touchVisible.value = true
                },
            )
        }
        .semantics {
            onLongClick {
                touchVisible.value = true
            }
        }

    Box(trigger) { content() }
    if (visible.value) {
        Popup(
            popupPositionProvider = rememberPopupPositionProvider(anchor.value, gap = TooltipGap),
            properties = PopupProperties(
                focusable = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
        ) {
            TooltipAppear {
                PlainTooltip(text)
            }
        }
    }
}

/** Colors used by [PlainTooltip] and [RichTooltip]. */
data class TooltipColors(
    val containerColor: Color,
    val contentColor: Color,
    val titleContentColor: Color,
    val actionContentColor: Color,
)

/** Default colors for Material tooltips. */
object TooltipDefaults {

    @Composable
    fun plainTooltipColors(
        containerColor: Color = MaterialTheme.colorScheme.inverseSurface,
        contentColor: Color = MaterialTheme.colorScheme.inverseOnSurface,
        titleContentColor: Color = MaterialTheme.colorScheme.inverseOnSurface,
        actionContentColor: Color = MaterialTheme.colorScheme.inversePrimary,
    ): TooltipColors = TooltipColors(containerColor, contentColor, titleContentColor, actionContentColor)

    @Composable
    fun richTooltipColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
        actionContentColor: Color = MaterialTheme.colorScheme.primary,
    ): TooltipColors = TooltipColors(containerColor, contentColor, titleContentColor, actionContentColor)
}

/**
 * The Material 3 plain tooltip bubble.
 *
 * It inverts the surface colors, uses a 4dp corner radius and `bodySmall`, and
 * insets the label by 8dp horizontally and 4dp vertically.
 */
@Composable
fun PlainTooltip(
    text: String,
    modifier: Modifier = Modifier,
    colors: TooltipColors = TooltipDefaults.plainTooltipColors(),
) {
    PlainTooltip(modifier = modifier, colors = colors) {
        Text(
            text = text,
            color = colors.contentColor,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** A plain tooltip bubble with custom content. */
@Composable
fun PlainTooltip(
    modifier: Modifier = Modifier,
    colors: TooltipColors = TooltipDefaults.plainTooltipColors(),
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier
            .widthIn(max = 200.dp)
            .background(colors.containerColor, shape)
            .clip(shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colors.contentColor,
            LocalTextStyle provides MaterialTheme.typography.bodySmall,
            content = content,
        )
    }
}

/**
 * A Material 3 rich tooltip with a title, supporting text and an optional
 * action.
 *
 * The bubble is at most 320dp wide, uses a 12dp corner radius and 24dp content
 * padding. The title uses `titleMedium` and the body uses `bodyMedium`.
 */
@Composable
fun RichTooltip(
    title: String,
    text: String,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    colors: TooltipColors = TooltipDefaults.richTooltipColors(),
) {
    RichTooltip(
        modifier = modifier,
        title = {
            Text(
                title,
                color = colors.titleContentColor,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        action = action,
        colors = colors,
    ) {
        Text(
            text,
            color = colors.contentColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** A rich tooltip bubble with custom title, action and body content. */
@Composable
fun RichTooltip(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    colors: TooltipColors = TooltipDefaults.richTooltipColors(),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .widthIn(max = 320.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(colors.containerColor)
            .padding(24.dp),
    ) {
        if (title != null) {
            CompositionLocalProvider(
                LocalContentColor provides colors.titleContentColor,
                LocalTextStyle provides MaterialTheme.typography.titleMedium,
                content = title,
            )
            Spacer(Modifier.height(8.dp))
        }
        CompositionLocalProvider(
            LocalContentColor provides colors.contentColor,
            LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            content = content,
        )
        if (action != null) {
            Spacer(Modifier.height(8.dp))
            CompositionLocalProvider(LocalContentColor provides colors.actionContentColor, content = action)
        }
    }
}

@Composable
private fun TooltipAppear(content: @Composable () -> Unit) {
    val progress = remember { AnimatableFloat(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(120))
    }
    val value = progress.value.value
    Box(Modifier.alpha(value).scale(0.94f + 0.06f * value)) {
        content()
    }
}


