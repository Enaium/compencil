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
import cn.enaium.compencil.animation.AnimatedVisibility
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.slideInVertically
import cn.enaium.compencil.animation.slideOutVertically
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.CompositingStrategy
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Placeable
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Fades and scales popup content in while it is first composed. */
@Composable
internal fun PopupAppear(content: @Composable () -> Unit) {
    val progress = remember { AnimatableFloat(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(160, FastOutSlowInEasing))
    }
    val progressState = progress.value
    Box(
        Modifier.graphicsLayer {
            val value = progressState.value.coerceIn(0f, 1f)
            alpha = value
            val appearScale = 0.94f + 0.06f * value
            scaleX = appearScale
            scaleY = appearScale
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    ) {
        content()
    }
}

/**
 * Maps a container color to its matching content color in the current scheme.
 * Unknown colors fall back to [ColorScheme.onSurface].
 */
@Composable
fun contentColorFor(backgroundColor: Color): Color {
    val scheme = MaterialTheme.colorScheme
    return when (backgroundColor) {
        scheme.primary -> scheme.onPrimary
        scheme.primaryContainer -> scheme.onPrimaryContainer
        scheme.secondary -> scheme.onSecondary
        scheme.secondaryContainer -> scheme.onSecondaryContainer
        scheme.tertiary -> scheme.onTertiary
        scheme.tertiaryContainer -> scheme.onTertiaryContainer
        scheme.error -> scheme.onError
        scheme.errorContainer -> scheme.onErrorContainer
        scheme.background -> scheme.onBackground
        scheme.surface -> scheme.onSurface
        scheme.surfaceVariant -> scheme.onSurfaceVariant
        scheme.surfaceContainer -> scheme.onSurface
        scheme.surfaceContainerHigh -> scheme.onSurface
        scheme.inverseSurface -> scheme.inverseOnSurface
        else -> scheme.onSurface
    }
}

/** A themed Material surface with shape, color, elevation, and border support. */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val resolvedColor = if (tonalElevation > Dp.Zero) {
        lerp(color, MaterialTheme.colorScheme.surfaceTint, (tonalElevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        color
    }
    var resolved = modifier
    if (shadowElevation > Dp.Zero) {
        resolved = resolved.shadow(shadowElevation, shape)
    }
    resolved = resolved.clip(shape).background(resolvedColor)
    if (border != null) {
        resolved = resolved.border(border.width, border.color, shape)
    }
    Box(resolved) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * A page skeleton with top/bottom bars, a floating action button, a snackbar
 * slot, and a content area.
 *
 * The content lambda receives zero insets because bars are laid out outside the
 * content area rather than overlaid; this is documented in the API.
 */
@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    content: @Composable (Insets) -> Unit,
) {
    Box(modifier.fillMaxSize().background(containerColor)) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(Modifier.fillMaxSize()) {
                topBar()
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    content(Insets.Zero)
                    Box(Modifier.align(Alignment.BottomCenter)) {
                        snackbarHost()
                    }
                    Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                        floatingActionButton()
                    }
                }
                bottomBar()
            }
        }
    }
}

/**
 * A Material list row with optional overline, supporting text, and leading and
 * trailing slots.
 */
@Composable
fun ListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    overlineContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val policy = MeasurePolicy { scope, slots, constraints ->
        with(scope.density) {
            val gap = 16.dp.roundToPx()
            val inner = constraints.loosen().shrink(gap * 2, 0)
            var index = 0
            val leading = if (leadingContent != null) slots[index++].measure(inner) else null
            val leadingSpace = leading?.let { it.width + gap } ?: 0
            val trailing = if (trailingContent != null) slots.last().measure(inner.shrink(leadingSpace, 0)) else null
            val trailingSpace = trailing?.let { it.width + gap } ?: 0
            val textLimits = inner.shrink(leadingSpace + trailingSpace, 0)
            val overline = if (overlineContent != null) slots[index++].measure(textLimits) else null
            val headline = slots[index++].measure(textLimits)
            val supporting = if (supportingContent != null) slots[index].measure(textLimits) else null
            val threeLine = (overline != null && supporting != null) || (supporting?.height ?: 0) > 30.sp.toPx()
            val minHeight = when {
                threeLine -> 88.dp
                overline != null || supporting != null -> 72.dp
                else -> 56.dp
            }.roundToPx()
            val padding = (if (threeLine) 12.dp else 8.dp).roundToPx()
            val textHeight = (overline?.height ?: 0) + headline.height + (supporting?.height ?: 0)
            val height = constraints.constrainHeight(maxOf(minHeight,
                2 * padding + maxOf(textHeight, leading?.height ?: 0, trailing?.height ?: 0)))
            val textWidth = maxOf(headline.width, overline?.width ?: 0, supporting?.width ?: 0)
            val width = constraints.constrainWidth(2 * gap + leadingSpace + textWidth + trailingSpace)
            scope.layout(width, height) { x, y ->
                fun Placeable.placeFromStart(start: Int, top: Int) =
                    place(x + if (scope.layoutDirection.isRtl) width - start - this.width else start, y + top)
                fun top(slotHeight: Int) = if (threeLine) padding else (height - slotHeight) / 2
                leading?.placeFromStart(gap, top(leading.height))
                val start = gap + leadingSpace
                val textTop = top(textHeight)
                overline?.placeFromStart(start, textTop)
                val headlineTop = textTop + (overline?.height ?: 0)
                headline.placeFromStart(start, headlineTop)
                supporting?.placeFromStart(start, headlineTop + headline.height)
                trailing?.placeFromStart(width - gap - trailing.width, top(trailing.height))
            }
        }
    }
    Layout(modifier.fillMaxWidth().background(scheme.surface), policy) {
        leadingContent?.let { ListSlot(scheme.onSurfaceVariant, LocalTextStyle.current, it) }
        overlineContent?.let { ListSlot(scheme.onSurfaceVariant, typography.labelSmall, it) }
        ListSlot(scheme.onSurface, typography.bodyLarge, headlineContent)
        supportingContent?.let { ListSlot(scheme.onSurfaceVariant, typography.bodyMedium, it) }
        trailingContent?.let { ListSlot(scheme.onSurfaceVariant, typography.labelSmall, it) }
    }
}

@Composable
private fun ListSlot(color: Color, style: TextStyle, content: @Composable () -> Unit) {
    Box {
        CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides style, content = content)
    }
}

/** How long a snackbar remains visible. */
enum class SnackbarDuration(val millis: Long) {
    Short(4_000),
    Long(10_000),
    Indefinite(-1),
}

/** A snackbar currently displayed by a [SnackbarHostState]. */
data class SnackbarData(
    val message: String,
    val actionLabel: String? = null,
    val withDismissAction: Boolean = false,
    val duration: SnackbarDuration = SnackbarDuration.Short,
    val action: (() -> Unit)? = null,
)

/** How a snackbar shown through [SnackbarHostState.showSnackbar] finished. */
enum class SnackbarResult {
    Dismissed,
    ActionPerformed,
}

/**
 * Snackbar state with a FIFO queue and automatic dismissal.
 *
 * [showSnackbar] suspends until its snackbar finishes by timeout, [dismiss],
 * or an action invocation and resumes with the matching [SnackbarResult].
 * Concurrent calls wait their turn and are shown in call order.
 */
class SnackbarHostState {

    private class PendingSnackbar(val data: SnackbarData) {
        val started = CompletableDeferred<Unit>()
        val outcome = CompletableDeferred<SnackbarResult>()
        var settled = false
        var settledResult: SnackbarResult? = null
    }

    private val lock = SynchronizedObject()
    private val queue = ArrayDeque<PendingSnackbar>()
    private var current: PendingSnackbar? = null

    var currentSnackbarData: SnackbarData? by mutableStateOf(null)
        private set

    val isVisible: Boolean get() = currentSnackbarData != null

    private fun promoteLocked(): PendingSnackbar? {
        if (current != null) return null
        val next = queue.removeFirstOrNull() ?: return null
        current = next
        currentSnackbarData = next.data
        return next
    }

    private fun complete(result: SnackbarResult, data: SnackbarData?) {
        var promoted: PendingSnackbar? = null
        var settled: PendingSnackbar? = null
        synchronized(lock) {
            val active = current ?: return@synchronized
            if (data != null && active.data !== data) return@synchronized
            if (!active.settled) {
                active.settled = true
                active.settledResult = result
                settled = active
            }
            current = null
            currentSnackbarData = null
            promoted = promoteLocked()
        }
        promoted?.started?.complete(Unit)
        settled?.let { it.outcome.complete(result) }
    }

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = SnackbarDuration.Short,
        action: (() -> Unit)? = null,
    ): SnackbarResult {
        val entry = PendingSnackbar(SnackbarData(message, actionLabel, withDismissAction, duration, action))
        var promoted: PendingSnackbar? = null
        synchronized(lock) {
            queue.addLast(entry)
            promoted = promoteLocked()
        }
        promoted?.started?.complete(Unit)
        var result: SnackbarResult? = null
        try {
            entry.started.await()
            val outcome = if (duration == SnackbarDuration.Indefinite) {
                entry.outcome.await()
            } else {
                withTimeoutOrNull(duration.millis) { entry.outcome.await() } ?: SnackbarResult.Dismissed
            }
            result = outcome
            return outcome
        } finally {
            var promotedNext: PendingSnackbar? = null
            var settled: PendingSnackbar? = null
            synchronized(lock) {
                if (!entry.settled) {
                    entry.settled = true
                    entry.settledResult = result ?: SnackbarResult.Dismissed
                    settled = entry
                }
                if (current === entry) {
                    current = null
                    currentSnackbarData = null
                    promotedNext = promoteLocked()
                } else {
                    queue.remove(entry)
                }
            }
            promotedNext?.started?.complete(Unit)
            settled?.let { it.outcome.complete(it.settledResult ?: SnackbarResult.Dismissed) }
        }
    }

    fun dismiss() {
        complete(SnackbarResult.Dismissed, null)
    }

    internal fun actionPerformed(data: SnackbarData) {
        complete(SnackbarResult.ActionPerformed, data)
    }

    internal fun dismiss(data: SnackbarData) {
        complete(SnackbarResult.Dismissed, data)
    }
}

@Composable
fun rememberSnackbarHostState(): SnackbarHostState = remember { SnackbarHostState() }

/** Hosts and animates the current snackbar from [hostState]. */
@Composable
fun SnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val holder = remember { SnackbarContentHolder() }
    val current = hostState.currentSnackbarData
    SideEffect {
        if (current != null) holder.data = current
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = current != null,
            enter = slideInVertically(initialOffsetY = 24.dp, animationSpec = tween(200)),
            exit = slideOutVertically(targetOffsetY = 24.dp, animationSpec = tween(150)),
        ) {
            holder.data?.let { data ->
                Snackbar(
                    data = data,
                    onAction = {
                        data.action?.invoke()
                        hostState.actionPerformed(data)
                    },
                    onDismiss = { hostState.dismiss(data) },
                )
            }
        }
    }
}

private class SnackbarContentHolder {

    var data by mutableStateOf<SnackbarData?>(null)
}

/** The snackbar visual itself. */
@Composable
fun Snackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shape = MaterialTheme.shapes.small
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(scheme.inverseSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterStart,
    ) {
        Text(
            data.message,
            modifier = Modifier.weight(1f),
            color = scheme.inverseOnSurface,
            style = typography.bodyMedium,
        )
        if (data.actionLabel != null) {
            Spacer(Modifier.width(12.dp))
            SnackbarAction(data.actionLabel) { onAction?.invoke() }
        } else if (data.withDismissAction && onDismiss != null) {
            Spacer(Modifier.width(12.dp))
            SnackbarAction("Dismiss") { onDismiss() }
        }
    }
}


@Composable
private fun SnackbarAction(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraSmall
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, true)
    Box(
        Modifier
            .clip(shape)
            .background(scheme.inversePrimary.withAlpha(layer), shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source)
            .semantics { role = SemanticsRole.Button }
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            color = scheme.inversePrimary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

private val CenteredPopupPositionProvider = PopupPositionProvider { _, window, _, popup ->
    IntOffset(
        (window.width - popup.width) / 2,
        (window.height - popup.height) / 2,
    )
}

/**
 * Dialog enter animation layer. Modulating per-draw alpha keeps the animated
 * dialog from requiring a full-window offscreen layer while it fades in.
 */
private fun Modifier.dialogEnter(progress: State<Float>): Modifier = graphicsLayer {
    alpha = progress.value.coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/**
 * A modal Material 3 dialog.
 *
 * The dialog is a window-level modal [Popup] with a scrim, centered content and
 * a fade enter transition. Presses outside the content invoke
 * [onDismissRequest].
 */
@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val appear = remember { AnimatableFloat(0f) }
    val settled = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(160, FastOutSlowInEasing))
        settled.value = true
    }
    val progress = appear.value
    val boxModifier = if (settled.value) modifier else modifier.dialogEnter(progress)
    Popup(
        popupPositionProvider = CenteredPopupPositionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            scrimAlpha = 0.32f,
            scrimAlphaState = progress,
            scrimColor = scheme.scrim,
        ),
    ) {
        Box(boxModifier) {
            content()
        }
    }
}

/**
 * A Material alert dialog with title, text, and confirm/dismiss buttons.
 *
 * The dialog is a window-level modal [Popup] centered over the page.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(),
) {
    Dialog(onDismissRequest, properties) {
        Surface(
            modifier = modifier.padding(24.dp).then(DialogWidth),
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
        ) {
            Column(Modifier.padding(24.dp)) {
                icon?.let {
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.secondary,
                    ) {
                        it()
                    }
                    Spacer(Modifier.height(16.dp))
                }
                title?.let {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.headlineSmall,
                        LocalContentColor provides contentColor,
                    ) {
                        it()
                    }
                    Spacer(Modifier.height(16.dp))
                }
                text?.let {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        it()
                    }
                    Spacer(Modifier.height(24.dp))
                }
                Layout(Modifier.fillMaxWidth(), DialogActionsPolicy) {
                    dismissButton?.let { Box { it() } }
                    Box { confirmButton() }
                }
            }
        }
    }
}

private val DialogWidth = MaterialSizeLimits(minWidth = 280.dp, maxWidth = 560.dp)

private val DialogActionsPolicy = MeasurePolicy { scope, slots, constraints ->
    val gap = with(scope.density) { 8.dp.roundToPx() }
    val limits = constraints.loosen()
    val confirm = slots.last().measure(limits)
    val dismiss = if (slots.size == 2) slots.first().measure(limits) else null
    val dismissWidth = dismiss?.width ?: 0
    val dismissHeight = dismiss?.height ?: 0
    val rowWidth = confirm.width + dismissWidth + if (dismiss == null) 0 else gap
    val stacked = rowWidth > limits.maxWidth && dismiss != null
    val width = constraints.constrainWidth(if (stacked) maxOf(confirm.width, dismissWidth) else rowWidth)
    val height = constraints.constrainHeight(
        if (stacked) confirm.height + gap + dismissHeight else maxOf(confirm.height, dismissHeight),
    )
    scope.layout(width, height) { x, y ->
        fun Placeable.placeFromEnd(end: Int, top: Int) =
            place(x + if (scope.layoutDirection.isRtl) end else width - this.width - end, y + top)
        confirm.placeFromEnd(0, if (stacked) 0 else (height - confirm.height) / 2)
        if (dismiss != null) {
            if (stacked) dismiss.placeFromEnd(0, confirm.height + gap)
            else dismiss.placeFromEnd(confirm.width + gap, (height - dismiss.height) / 2)
        }
    }
}

/**
 * Platform-independent dialog configuration. The dialog consumes the scrim
 * alpha, dismiss flags, window shape, and background blur radius.
 */
data class DialogProperties(
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
    val usePlatformDefaultWidth: Boolean = true,
    val decorFitsSystemWindows: Boolean = true,
    val scrimAlpha: Float = 0.32f,
    val windowShape: Shape = RoundedCornerShape(28.dp),
    val blurBehindRadius: Dp = 0.dp,
    val backgroundBlurRadius: Dp = 0.dp,
)

@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val appear = remember { AnimatableFloat(0f) }
    val settled = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(160, FastOutSlowInEasing))
        settled.value = true
    }
    val progress = appear.value
    val boxModifier = (if (settled.value) modifier else modifier.dialogEnter(progress))
        .clip(properties.windowShape)
    Popup(
        popupPositionProvider = CenteredPopupPositionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            scrimAlpha = properties.scrimAlpha,
            scrimAlphaState = progress,
            blurBehindRadius = properties.backgroundBlurRadius,
            scrimColor = scheme.scrim,
        ),
    ) {
        Box(boxModifier) {
            content()
        }
    }
}
