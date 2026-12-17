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
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.rememberPopupPositionProvider
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.widthIn
import kotlinx.coroutines.delay

/** How long the pointer or focus must rest on a trigger before its tooltip opens. */
private val TooltipDelayMillis = 500L

private val TooltipGap = 4.dp

/**
 * Shows [text] in a tooltip above or below [content].
 *
 * Hovering or focusing the wrapped content starts a 500ms timer; moving the
 * pointer or focus away removes the tooltip immediately. The tooltip is a
 * window-level non-modal [Popup], so it is not clipped by the trigger's parent
 * layout and does not intercept page input.
 *
 * The trigger owns the interaction source, so the wrapper itself becomes a
 * focus stop. Applications that need a single focus stop should compose the
 * interactive control inside [content] and rely on hover for the tooltip.
 */
@Composable
fun TooltipBox(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val visible = remember { mutableStateOf(false) }
    val hovered = source.isHovered.value
    val focused = source.isFocused.value

    LaunchedEffect(hovered, focused) {
        if (hovered || focused) {
            delay(TooltipDelayMillis)
            visible.value = true
        } else {
            visible.value = false
        }
    }

    val trigger = modifier
        .onPlaced { anchor.value = it }
        .hoverable(interactionSource = source)
        .focusable(interactionSource = source)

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
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier
            .widthIn(max = 200.dp)
            .background(scheme.inverseSurface, shape)
            .clip(shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = scheme.inverseOnSurface,
            style = MaterialTheme.typography.bodySmall,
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
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .widthIn(max = 320.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(scheme.surfaceContainer)
            .padding(24.dp),
    ) {
        Text(title, color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(text, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (action != null) {
            Spacer(Modifier.height(8.dp))
            CompositionLocalProvider(LocalContentColor provides scheme.primary, content = action)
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


