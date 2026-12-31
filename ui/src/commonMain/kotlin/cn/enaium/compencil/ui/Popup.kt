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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.Stable
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.currentCompositionLocalContext
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember

/** Configuration for a popup overlay. */
data class PopupProperties(
    val focusable: Boolean = false,
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
    val clippingEnabled: Boolean = true,
    val scrimAlpha: Float = 0f,
    val blurBehindRadius: Dp = 0.dp,
    val scrimColor: Color = Color.Black,
    /**
     * Optional draw-phase alpha progress in `0..1`, multiplied by [scrimAlpha].
     *
     * Reading the progress in the draw pass lets animated scrims update without
     * recomposing the popup entry or its content on every animation frame.
     */
    val scrimAlphaState: State<Float>? = null,
)

/**
 * Computes the window-relative position of a popup's content.
 *
 * [anchorBounds] is expressed in window pixels and is empty when the popup has
 * no anchor. The returned offset is applied by [Popup] to the measured content
 * inside a window-sized layer.
 */
fun interface PopupPositionProvider {
    fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset
}

/**
 * Creates a position provider that places popup content below [anchor],
 * flipping above it when needed and clamping it to the window with [margin].
 *
 * [anchor] is usually captured with [Modifier.onPlaced]. An empty anchor places
 * the content at the top-leading window inset.
 */
@Composable
fun rememberPopupPositionProvider(
    anchor: Rect,
    gap: Dp = 0.dp,
    margin: Dp = 8.dp,
): PopupPositionProvider {
    val density = LocalDensity.current
    val gapPx = with(density) { gap.roundToPx() }
    val marginPx = with(density) { margin.roundToPx() }
    return remember(anchor, gapPx, marginPx) {
        PopupPositionProvider { _, window, _, popup ->
            anchoredPopupPosition(anchor, window.width, window.height, popup.width, popup.height, gapPx, marginPx)
        }
    }
}

/**
 * State-backed variant of [rememberPopupPositionProvider].
 *
 * The returned provider reads [anchor] during popup measurement instead of
 * composition, so a scrolling anchor can reposition an open popup without
 * recomposing the popup content.
 */
@Composable
fun rememberPopupPositionProvider(
    anchor: State<Rect>,
    gap: Dp = 0.dp,
    margin: Dp = 8.dp,
): PopupPositionProvider {
    val density = LocalDensity.current
    val gapPx = with(density) { gap.roundToPx() }
    val marginPx = with(density) { margin.roundToPx() }
    return remember(gapPx, marginPx) {
        PopupPositionProvider { _, window, _, popup ->
            anchoredPopupPosition(
                anchor.value,
                window.width,
                window.height,
                popup.width,
                popup.height,
                gapPx,
                marginPx,
            )
        }
    }
}

internal fun anchoredPopupPosition(
    anchor: Rect,
    windowWidth: Int,
    windowHeight: Int,
    popupWidth: Int,
    popupHeight: Int,
    gapPx: Int,
    marginPx: Int,
): IntOffset {
    val empty = anchor.isEmpty
    var x = if (empty) marginPx else anchor.left.roundToIntCompat()
    var y = if (empty) marginPx else anchor.bottom.roundToIntCompat() + gapPx
    x = x.coerceIn(marginPx, (windowWidth - marginPx - popupWidth).coerceAtLeast(marginPx))
    val below = y
    val above = anchor.top.roundToIntCompat() - gapPx - popupHeight
    y = if (!empty && below + popupHeight > windowHeight - marginPx && above >= marginPx) {
        above
    } else {
        below.coerceIn(marginPx, (windowHeight - marginPx - popupHeight).coerceAtLeast(marginPx))
    }
    return IntOffset(x, y)
}

/**
 * A window-level overlay placed above all page content.
 *
 * The popup content is composed in a retained layer owned by the window, not
 * inside the caller's layout. It is positioned by [popupPositionProvider],
 * measured against the window bounds, and draws above the entire composition.
 * Locals visible at the call site, including theme, density and text style,
 * are captured and restored for the popup content.
 *
 * When [onDismissRequest] is non-null and [PopupProperties.focusable],
 * [PopupProperties.dismissOnBackPress] or
 * [PopupProperties.dismissOnClickOutside] is enabled, the layer is modal:
 * pointer and keyboard focus stay inside it, presses on the scrim invoke
 * [onDismissRequest], and back dismisses it. A popup with `onDismissRequest =
 * null` is non-modal and pointer events pass through to the page.
 *
 * @param popupPositionProvider computes the popup content origin in the window.
 * @param onDismissRequest called for back presses or outside clicks when modal.
 * @param properties modality, dismissal, clipping, scrim and blur options.
 * @param content the popup content, measured within the window bounds.
 */
@Composable
fun Popup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) {
    val composition = currentUiScope.composition
    val anchorNode = currentUiScope.node
    val locals = currentCompositionLocalContext
    val entry = remember {
        PopupEntry(
            composition = composition,
            saveableKey = composition.popupPortal.allocateEntryKey(),
            anchorNode = anchorNode,
            initialPositionProvider = popupPositionProvider,
            initialOnDismissRequest = onDismissRequest,
            initialProperties = properties,
            initialContent = content,
            initialLocals = locals,
        )
    }
    entry.update(
        anchorNode = anchorNode,
        positionProvider = popupPositionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties,
        content = content,
        locals = locals,
    )
    DisposableEffect(entry) {
        composition.popupPortal.add(entry)
        onDispose { composition.popupPortal.remove(entry) }
    }
}

@Stable
internal class PopupEntry(
    val composition: UiComposition,
    val saveableKey: Int,
    var anchorNode: UiNode,
    initialPositionProvider: PopupPositionProvider,
    initialOnDismissRequest: (() -> Unit)?,
    initialProperties: PopupProperties,
    initialContent: @Composable () -> Unit,
    initialLocals: CompositionLocalContext,
) {
    private var lastPositionProvider = initialPositionProvider
    private var lastProperties = initialProperties
    private var lastContent = initialContent
    private var lastLocals = initialLocals
    private var lastModalEnabled = initialModalEnabled(initialOnDismissRequest, initialProperties)
    private var onDismissRequest: (() -> Unit)? = initialOnDismissRequest

    var positionProvider by mutableStateOf(initialPositionProvider)
        private set
    var properties by mutableStateOf(initialProperties)
        private set
    var modalEnabled by mutableStateOf(lastModalEnabled)
        private set
    var content by mutableStateOf(initialContent)
        private set
    var locals by mutableStateOf(initialLocals)
        private set

    val dismiss: () -> Unit = { onDismissRequest?.invoke() }
    val containerPolicy: MeasurePolicy = PopupContainerPolicy(this)

    fun update(
        anchorNode: UiNode,
        positionProvider: PopupPositionProvider,
        onDismissRequest: (() -> Unit)?,
        properties: PopupProperties,
        content: @Composable () -> Unit,
        locals: CompositionLocalContext,
    ) {
        this.anchorNode = anchorNode
        this.onDismissRequest = onDismissRequest
        if (lastPositionProvider != positionProvider) {
            lastPositionProvider = positionProvider
            this.positionProvider = positionProvider
        }
        if (lastProperties != properties) {
            lastProperties = properties
            this.properties = properties
        }
        if (lastContent !== content) {
            lastContent = content
            this.content = content
        }
        if (lastLocals !== locals) {
            lastLocals = locals
            this.locals = locals
        }
        val modalEnabled = initialModalEnabled(onDismissRequest, properties)
        if (lastModalEnabled != modalEnabled) {
            lastModalEnabled = modalEnabled
            this.modalEnabled = modalEnabled
        }
    }

    private fun initialModalEnabled(
        onDismissRequest: (() -> Unit)?,
        properties: PopupProperties,
    ): Boolean = onDismissRequest != null &&
        (properties.focusable || properties.dismissOnBackPress || properties.dismissOnClickOutside)
}

/** Retained list of popup layers owned by a [UiComposition]. */
internal class PopupPortal {
    private val state = mutableStateOf<List<PopupEntry>>(emptyList())
    private var nextEntryKey = 1

    val entries: List<PopupEntry> get() = state.value

    internal fun allocateEntryKey(): Int = nextEntryKey++

    fun add(entry: PopupEntry) {
        val current = state.value
        if (current.any { it === entry }) return
        state.value = current + entry
    }

    fun remove(entry: PopupEntry) {
        val current = state.value
        if (current.none { it === entry }) return
        state.value = current.filter { it !== entry }
    }

    fun clear() {
        if (state.value.isNotEmpty()) state.value = emptyList()
    }
}

/** Marker on the content wrapper of a popup, used to distinguish inside clicks from scrim presses. */
internal object PopupContentElement : ModifierElement

internal fun Modifier.popupContentMarker(): Modifier = then(PopupContentElement)

@Composable
internal fun PopupOverlayHost(portal: PopupPortal) {
    for (entry in portal.entries) {
        key(entry.saveableKey) {
            Layout(Modifier, PopupLayerPolicy) {
                PopupEntryContent(entry)
            }
        }
    }
}

private val PopupLayerPolicy = MeasurePolicy { scope, children, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val child = children.single().measure(Constraints(0, width, 0, height))
    scope.layout(width, height) { originX, originY ->
        child.place(originX, originY)
    }
}

@Composable
private fun PopupEntryContent(entry: PopupEntry) {
    CompositionLocalProvider(entry.locals) {
        val properties = entry.properties
        var modifier: Modifier = Modifier
        val scrimAlpha = properties.scrimAlpha.coerceIn(0f, 1f)
        if (scrimAlpha > 0f) {
            val scrimState = properties.scrimAlphaState
            if (scrimState != null) {
                val scrimColor = properties.scrimColor
                val colorAlpha = scrimColor.alphaFloat
                modifier = modifier.drawBehind {
                    val progress = scrimState.value.coerceIn(0f, 1f)
                    val alpha = scrimAlpha * progress
                    if (alpha > 0f) {
                        drawRect(scrimColor.withAlpha(colorAlpha * alpha))
                    }
                }
            } else {
                val scrim = properties.scrimColor.withAlpha(properties.scrimColor.alphaFloat * scrimAlpha)
                modifier = modifier.background(scrim)
            }
        }
        if (properties.blurBehindRadius.value > 0f) {
            modifier = modifier.backdropBlur(properties.blurBehindRadius)
        }
        if (entry.modalEnabled) {
            modifier = modifier.modal(
                onDismissRequest = entry.dismiss,
                dismissOnBackPress = properties.dismissOnBackPress,
                dismissOnClickOutside = properties.dismissOnClickOutside,
            )
        }
        Layout(modifier, entry.containerPolicy) {
            Box(Modifier.popupContentMarker()) {
                PopupContent(entry)
            }
        }
    }
}

@Composable
private fun PopupContent(entry: PopupEntry) {
    entry.content()
}

private class PopupContainerPolicy(
    private val entry: PopupEntry,
) : MeasurePolicy {

    override fun measure(
        scope: MeasureScope,
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val child = measurables.single().measure(Constraints(0, width, 0, height))
        val anchor = entry.anchorNode
        val anchorBounds = if (anchor.placedFrame == entry.composition.layoutFrame) {
            val bounds = anchor.bounds
            IntRect(
                left = bounds.left.roundToIntCompat(),
                top = bounds.top.roundToIntCompat(),
                right = bounds.right.roundToIntCompat(),
                bottom = bounds.bottom.roundToIntCompat(),
            )
        } else {
            IntRect.Zero
        }
        val position = entry.positionProvider.calculatePosition(
            anchorBounds = anchorBounds,
            windowSize = IntSize(width, height),
            layoutDirection = scope.layoutDirection,
            popupContentSize = IntSize(child.width, child.height),
        )
        return scope.layout(width, height) { originX, originY ->
            child.place(originX + position.x, originY + position.y)
        }
    }
}
