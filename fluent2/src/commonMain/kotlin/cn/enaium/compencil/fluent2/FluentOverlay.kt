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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.AnimatedVisibility
import cn.enaium.compencil.animation.EnterTransition
import cn.enaium.compencil.animation.ExitTransition
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PopupHostState
import cn.enaium.compencil.ui.PopupLayout
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.widthIn
import kotlinx.coroutines.delay

/**
 * A scrim-free Fluent 2 popover.
 *
 * The popover is published through [cn.enaium.compencil.ui.LocalPopupHost] so
 * it is placed against the viewport rather than the trigger's parent layout.
 * Without a host it renders the same modal overlay inline, which requires the
 * usual full-size root placement documented for [Menu].
 *
 * The anchor is captured with [Modifier.onPlaced] on the trigger and is
 * expressed in root pixels. Clicking outside the surface or pressing Escape
 * dismisses the popover.
 */
@Composable
fun Popover(
    onDismissRequest: () -> Unit,
    anchor: Rect = Rect.Empty,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val host = cn.enaium.compencil.ui.LocalPopupHost.current
    if (host == null) {
        PopoverOverlay(onDismissRequest, anchor, modifier, content)
    } else {
        val overlay: @Composable () -> Unit = remember(anchor, onDismissRequest, modifier, content) {
            { PopoverOverlay(onDismissRequest, anchor, modifier, content) }
        }
        HostedOverlay(host, overlay)
    }
}

@Composable
private fun PopoverOverlay(
    onDismissRequest: () -> Unit,
    anchor: Rect,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().modal(onDismissRequest)) {
        PopupLayout(anchor = anchor, gap = 4.dp) {
            FluentAppear(offsetFromY = 4.dp) {
                PopoverSurface(modifier) { content() }
            }
        }
    }
}

/**
 * The elevated Fluent 2 popover surface: 8dp corners, a 16dp shadow, a 1dp
 * neutral stroke and 12dp padding on the neutral background.
 */
@Composable
fun PopoverSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.medium)
    Box(
        modifier
            .shadow(16.dp, shape, colors.shadow)
            .background(colors.neutralBackground1, shape)
            .border(1.dp, colors.neutralStroke1, shape)
            .clip(shape)
            .padding(12.dp),
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides FluentTheme.typography.body1,
            LocalContentColor provides colors.neutralForeground1,
            content = content,
        )
    }
}

/**
 * Wraps [children] with a Fluent 2 tooltip that appears after a 250ms hover or
 * focus delay.
 *
 * The tooltip is published through [cn.enaium.compencil.ui.LocalPopupHost] as a
 * non-modal overlay and starts dismissing as soon as the pointer or focus
 * leaves the trigger. Without a host the tooltip is drawn below the trigger
 * inline; that fallback keeps the trigger's measured size but can be overlapped
 * by later siblings, so wrapping the application root in
 * [cn.enaium.compencil.ui.PopupHost] is recommended.
 */
@Composable
fun Tooltip(
    text: String,
    modifier: Modifier = Modifier,
    children: @Composable () -> Unit,
) {
    val host = cn.enaium.compencil.ui.LocalPopupHost.current
    val source = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val visible = remember { mutableStateOf(false) }
    val hovered = source.isHovered.value
    val focused = source.isFocused.value

    LaunchedEffect(hovered, focused) {
        if (hovered || focused) {
            delay(250)
            visible.value = true
        } else {
            visible.value = false
        }
    }

    val trigger = modifier
        .onPlaced { anchor.value = it }
        .hoverable(interactionSource = source)
        .focusable(interactionSource = source)

    if (host == null) {
        InlineTooltip(trigger, visible.value, text, children)
    } else {
        Box(trigger) { children() }
        if (visible.value) {
            val overlay: @Composable () -> Unit = remember(anchor.value, text) {
                {
                    Box(Modifier.fillMaxSize()) {
                        PopupLayout(anchor = anchor.value, gap = 4.dp) {
                            FluentAppear(scaleFrom = 0.94f) { TooltipSurface(text) }
                        }
                    }
                }
            }
            HostedOverlay(host, overlay)
        }
    }
}

/**
 * The Fluent 2 tooltip bubble: 4dp corners, an 8dp shadow and a 20dp minimum
 * height with 12/16 caption text.
 *
 * Fluent v9 inverts the bubble in dark themes, so the dark scheme paints the
 * neutral foreground as the background and the neutral background as the text.
 */
@Composable
fun TooltipSurface(text: String, modifier: Modifier = Modifier) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val background = if (colors.isLight) colors.neutralBackground1 else colors.neutralForeground1
    val foreground = if (colors.isLight) colors.neutralForeground1 else colors.neutralBackground1
    Box(
        modifier
            .shadow(8.dp, shape, colors.shadow)
            .background(background, shape)
            .clip(shape)
            .widthIn(max = 240.dp)
            .heightIn(min = 20.dp)
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text,
            color = foreground,
            style = FluentTheme.typography.caption1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InlineTooltip(
    modifier: Modifier,
    visible: Boolean,
    text: String,
    children: @Composable () -> Unit,
) {
    Layout(modifier, InlineTooltipPolicy) {
        children()
        AnimatedVisibility(
            visible = visible,
            enter = EnterTransition(FluentEnterMotion, initialScale = 0.94f),
            exit = ExitTransition(FluentExitMotion, targetScale = 0.94f),
        ) {
            TooltipSurface(text)
        }
    }
}

private val InlineTooltipPolicy = MeasurePolicy { scope, measurables, constraints ->
    val content = measurables.first().measure(constraints.loosen())
    val tipWidth = with(scope.density) { 240.dp.roundToPx() }.coerceAtMost(constraints.maxWidth)
    val tip = measurables.getOrNull(1)?.measure(Constraints(0, tipWidth, 0, constraints.maxHeight))
    val gap = with(scope.density) { 4.dp.roundToPx() }
    scope.layout(content.width, content.height) { originX, originY ->
        content.place(originX, originY)
        if (tip != null) {
            val centered = (content.width - tip.width) / 2
            val clamped = centered.coerceAtMost(constraints.maxWidth - tip.width).coerceAtLeast(0)
            tip.place(originX + clamped, originY + content.height + gap)
        }
    }
}

/**
 * A Fluent 2 teaching popover with a title, body and optional action slots.
 *
 * The overlay is placed against [anchor] through
 * [cn.enaium.compencil.ui.LocalPopupHost] and dismisses on outside clicks and
 * Escape. Without a host it falls back to the inline modal overlay layout used
 * by [Popover].
 */
@Composable
fun TeachingPopover(
    title: String,
    body: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: Rect = Rect.Empty,
    primaryAction: (@Composable () -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val host = cn.enaium.compencil.ui.LocalPopupHost.current
    val slot: @Composable () -> Unit = {
        FluentAppear(offsetFromY = 4.dp) {
            TeachingPopoverSurface(modifier) {
                TeachingPopoverBody(title, body, primaryAction, secondaryAction) { content() }
            }
        }
    }
    if (host == null) {
        Box(Modifier.fillMaxSize().modal(onDismissRequest)) {
            PopupLayout(anchor = anchor, gap = 4.dp) { slot() }
        }
    } else {
        val overlay: @Composable () -> Unit = remember(anchor, onDismissRequest, slot) {
            {
                Box(Modifier.fillMaxSize().modal(onDismissRequest)) {
                    PopupLayout(anchor = anchor, gap = 4.dp) { slot() }
                }
            }
        }
        HostedOverlay(host, overlay)
    }
}

/** The 8dp-rounded, 24dp-padded surface of a [TeachingPopover]. */
@Composable
fun TeachingPopoverSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.medium)
    Box(
        modifier
            .widthIn(min = 320.dp)
            .shadow(16.dp, shape, colors.shadow)
            .background(colors.neutralBackground1, shape)
            .border(1.dp, colors.neutralStroke1, shape)
            .clip(shape)
            .padding(24.dp),
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides FluentTheme.typography.body1,
            LocalContentColor provides colors.neutralForeground1,
            content = content,
        )
    }
}

@Composable
private fun TeachingPopoverBody(
    title: String,
    body: String,
    primaryAction: (@Composable () -> Unit)?,
    secondaryAction: (@Composable () -> Unit)?,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    Column(verticalArrangement = VerticalArrangement.spacedBy(12.dp)) {
        Text(title, color = colors.neutralForeground1, style = FluentTheme.typography.subtitle2)
        Text(body, color = colors.neutralForeground2, style = FluentTheme.typography.body1)
        content()
        if (primaryAction != null || secondaryAction != null) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.End,
            ) {
                Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                    secondaryAction?.invoke()
                    primaryAction?.invoke()
                }
            }
        }
    }
}

private class PublishedOverlay {
    var published: (@Composable () -> Unit)? = null
}

@Composable
internal fun HostedOverlay(host: PopupHostState, overlay: @Composable () -> Unit) {
    val slot = remember { PublishedOverlay() }
    SideEffect {
        if (slot.published == null) {
            // Publish once. Re-publishing from every recomposition would invalidate
            // the host, recompose the page and allocate another overlay in a loop.
            slot.published = overlay
            host.show(overlay)
        }
    }
    DisposableEffect(host) {
        onDispose {
            val current = slot.published
            if (current != null && host.content === current) host.dismiss()
            slot.published = null
        }
    }
}

/** The semantic intent of a Fluent 2 toast. */
enum class FluentToastIntent {
    Info,
    Success,
    Warning,
    Error,
}

/** A toast queued in a [ToastHostState]. */
data class ToastData(
    val id: Long,
    val title: String,
    val intent: FluentToastIntent,
)

/**
 * Queue of toasts rendered by a [ToastHost].
 *
 * Toast ids are stable across recompositions and can be passed to
 * [dismissToast] to remove a single toast.
 */
class ToastHostState {

    private var nextId = 0L

    var toasts by mutableStateOf<List<ToastData>>(emptyList())
        private set

    fun showToast(title: String, intent: FluentToastIntent = FluentToastIntent.Info): Long {
        val id = ++nextId
        toasts = toasts + ToastData(id, title, intent)
        return id
    }

    fun dismissToast(id: Long) {
        if (toasts.any { it.id == id }) toasts = toasts.filterNot { it.id == id }
    }

    fun dismissAll() {
        if (toasts.isNotEmpty()) toasts = emptyList()
    }
}

val LocalToastHost = staticCompositionLocalOf<ToastHostState?> { null }

/**
 * Renders [content] with a bottom-end stack of toasts from [state].
 *
 * The host owns its own overlay slot, so toasts can be shown from any composable
 * below it through [LocalToastHost] without competing with
 * [cn.enaium.compencil.ui.LocalPopupHost]. Clicking a toast dismisses it, and
 * [ToastHostState.dismissToast] and [ToastHostState.dismissAll] are available
 * for programmatic dismissal.
 */
@Composable
fun ToastHost(state: ToastHostState, content: @Composable () -> Unit) {
    val displayed = remember { mutableStateOf<List<ToastData>>(emptyList()) }
    val live = state.toasts
    SideEffect {
        val current = displayed.value
        val merged = ArrayList<ToastData>(maxOf(current.size, live.size))
        for (entry in current) {
            merged += live.firstOrNull { it.id == entry.id } ?: entry
        }
        for (toast in live) {
            if (merged.none { it.id == toast.id }) merged += toast
        }
        if (merged != current) displayed.value = merged
    }
    CompositionLocalProvider(LocalToastHost provides state) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (displayed.value.isNotEmpty()) {
                Box(
                    Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterEnd,
                        verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                    ) {
                        for (toast in displayed.value) {
                            val visible = live.any { it.id == toast.id }
                            key(toast.id) {
                                AnimatedToast(
                                    toast = toast,
                                    visible = visible,
                                    onHidden = {
                                        displayed.value = displayed.value.filterNot { it.id == toast.id }
                                    },
                                    onDismiss = { state.dismissToast(toast.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedToast(
    toast: ToastData,
    visible: Boolean,
    onHidden: () -> Unit,
    onDismiss: () -> Unit,
) {
    val progress = remember { AnimatableFloat(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.animateTo(1f, FluentEnterMotion)
        } else {
            progress.animateTo(0f, FluentExitMotion)
            onHidden()
        }
    }
    val value = progress.value.value.coerceIn(0f, 1f)
    Box(
        Modifier
            .alpha(value)
            .offset(y = 8.dp * (1f - value))
            .scale(0.96f + 0.04f * value),
    ) {
        Toast(
            title = toast.title,
            intent = toast.intent,
            onDismiss = onDismiss,
        )
    }
}

/** A [ToastHost] that owns its state. */
@Composable
fun ToastHost(content: @Composable () -> Unit) {
    val state = remember { ToastHostState() }
    ToastHost(state, content)
}

/**
 * A Fluent 2 toast surface: 292dp wide, at least 44dp high, with 4dp corners,
 * an 8dp shadow, a neutral stroke and a status-colored intent icon.
 */
@Composable
fun Toast(
    title: String,
    intent: FluentToastIntent = FluentToastIntent.Info,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val source = remember { MutableInteractionSource() }
    val background = animateColorAsState(
        when {
            onDismiss == null -> colors.neutralBackground1
            source.isPressed.value -> colors.neutralBackgroundPressed
            source.isHovered.value -> colors.neutralBackgroundHover
            else -> colors.neutralBackground1
        },
        ControlMotion,
    ).value
    val iconColor = animateColorAsState(
        when (intent) {
            FluentToastIntent.Info -> colors.neutralForeground3
            FluentToastIntent.Success -> colors.statusSuccessForeground
            FluentToastIntent.Warning -> colors.statusWarningForeground
            FluentToastIntent.Error -> colors.statusDangerForeground
        },
        ControlMotion,
    ).value
    val interaction = modifier
        .width(292.dp)
        .heightIn(min = 44.dp)
        .shadow(8.dp, shape, colors.shadow)
        .background(background, shape)
        .border(1.dp, colors.neutralStroke1, shape)
        .clip(shape)
        .let { base ->
            onDismiss?.let { dismiss ->
                base.clickable(interactionSource = source, onClick = dismiss).hoverable(interactionSource = source)
            } ?: base
        }
        .padding(12.dp)
    Row(
        interaction,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        StatusIcon(intent.toMessageBarIntent(), iconColor, colors.neutralBackground1)
        CompositionLocalProvider(
            LocalTextStyle provides FluentTheme.typography.body1Strong,
            LocalContentColor provides colors.neutralForeground1,
        ) {
            Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun FluentToastIntent.toMessageBarIntent(): FluentMessageBarIntent = when (this) {
    FluentToastIntent.Info -> FluentMessageBarIntent.Info
    FluentToastIntent.Success -> FluentMessageBarIntent.Success
    FluentToastIntent.Warning -> FluentMessageBarIntent.Warning
    FluentToastIntent.Error -> FluentMessageBarIntent.Error
}
