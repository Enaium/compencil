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
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.WindowInsets
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.widthIn
import cn.enaium.compencil.ui.windowInsetsPadding
import kotlin.math.roundToInt

/** Whether a sheet is collapsed out of the tree or resting at its expanded height. */
enum class SheetValue {
    Hidden,
    Expanded,
}

/**
 * The retained visibility and motion state of a [ModalBottomSheet].
 *
 * [show] and [hide] animate the sheet between hidden and expanded over the
 * frame clock; [snapTo] moves immediately without animation.
 */
class SheetState(initialValue: SheetValue = SheetValue.Expanded) {

    private val animation = AnimatableFloat(if (initialValue == SheetValue.Expanded) 1f else 0f)

    var currentValue: SheetValue by mutableStateOf(initialValue)
        private set

    internal val progress: Float get() = animation.value.value
    internal val isMounted: Boolean
        get() = currentValue == SheetValue.Expanded || progress > 0f

    val isVisible: Boolean get() = currentValue == SheetValue.Expanded

    fun snapTo(value: SheetValue) {
        currentValue = value
        animation.snapTo(if (value == SheetValue.Expanded) 1f else 0f)
    }

    suspend fun show() {
        if (currentValue == SheetValue.Expanded && progress >= 1f) return
        currentValue = SheetValue.Expanded
        animation.animateTo(1f, tween(220, FastOutSlowInEasing))
    }

    suspend fun hide() {
        if (currentValue == SheetValue.Hidden && progress <= 0f) return
        currentValue = SheetValue.Hidden
        animation.animateTo(0f, tween(180, FastOutSlowInEasing))
    }
}

/** Remembers a [SheetState] that starts expanded. */
@Composable
fun rememberModalBottomSheetState(): SheetState = remember { SheetState() }

/**
 * A Material 3 modal bottom sheet.
 *
 * The sheet rests on the bottom edge, is centered horizontally, uses the
 * `surfaceContainer` role (the closest role to `surfaceContainerLow` exposed by
 * [ColorScheme]), and is at most 640dp wide and 90% of the viewport tall. Its
 * top corners are rounded by 28dp. Tapping the 32% scrim or pressing Escape
 * invokes [onDismissRequest]. The sheet is a window-level modal [Popup], so it
 * is not constrained by or clipped to the caller's layout.
 *
 * The sheet slides and fades into place while [SheetState.show] expands it and
 * slides out while [SheetState.hide] collapses it.
 */
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = BottomSheetDefaults.shape,
    containerColor: Color = BottomSheetDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = MaterialTheme.colorScheme.scrim,
    dragHandle: (@Composable () -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: WindowInsets = WindowInsets(),
    content: @Composable () -> Unit,
) {
    if (!sheetState.isMounted) return
    val scheme = MaterialTheme.colorScheme
    val appear = remember { AnimatableFloat(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(220, FastOutSlowInEasing))
    }
    val progress = minOf(sheetState.progress, appear.value.value).coerceIn(0f, 1f)
    val sheetHeight = remember { mutableStateOf(0f) }
    val offsetPx = sheetHeight.value * (1f - progress)
    val resolvedContainer = if (tonalElevation > Dp.Zero) {
        lerp(containerColor, scheme.surfaceTint, (tonalElevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        containerColor
    }
    val positionProvider = PopupPositionProvider { _, window, _, popup ->
        IntOffset(
            x = (window.width - popup.width) / 2,
            y = window.height - popup.height + offsetPx.roundToInt(),
        )
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            scrimAlpha = 0.32f * progress,
            scrimColor = scrimColor,
        ),
    ) {
        Layout(
            modifier
                .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                .fillMaxWidth()
                .onPlaced { sheetHeight.value = it.size.height.toFloat() }
                .alpha(progress)
                .shadow(1.dp, shape)
                .clip(shape)
                .background(resolvedContainer),
            BottomSheetHeightPolicy,
        ) {
            Column {
                dragHandle?.invoke()
                Box(Modifier.windowInsetsPadding(contentWindowInsets)) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
                }
            }
        }
    }
}

/** Default metrics, shape and colors for [ModalBottomSheet]. */
object BottomSheetDefaults {

    val SheetMaxWidth = 640.dp

    val DragHandleWidth = 32.dp

    val DragHandleHeight = 4.dp

    val DragHandleTopPadding = 22.dp

    val MaximumHeightFraction = 0.9f

    val shape: Shape
        @Composable get() = RoundedCornerShape(
            topStart = CornerSize.Absolute(28.dp),
            topEnd = CornerSize.Absolute(28.dp),
            bottomEnd = CornerSize.Absolute(0.dp),
            bottomStart = CornerSize.Absolute(0.dp),
        )

    val containerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow

    val dragHandleColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /**
     * The centered 32x4 drag handle with 22dp of space above it.
     *
     * The sheet's content is placed directly below the handle, matching a host
     * that supplies its own content padding.
     */
    @Composable
    fun DragHandle(modifier: Modifier = Modifier) {
        Box(
            modifier.fillMaxWidth().padding(top = DragHandleTopPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier
                    .size(DragHandleWidth, DragHandleHeight)
                    .background(dragHandleColor, RoundedCornerShape(2.dp)),
            ) {}
        }
    }
}

/**
 * Reserves at most 90% of the incoming height for the sheet while leaving the
 * width fixed by the caller's constraints.
 */
private val BottomSheetHeightPolicy = MeasurePolicy { scope, children, constraints ->
    val maximumHeight = if (constraints.hasBoundedHeight) {
        (constraints.maxHeight * BottomSheetDefaults.MaximumHeightFraction).roundToInt()
    } else {
        constraints.maxHeight
    }.coerceIn(constraints.minHeight, constraints.maxHeight)
    val child = children.single().measure(
        Constraints(
            minWidth = constraints.minWidth,
            maxWidth = constraints.maxWidth,
            minHeight = 0,
            maxHeight = maximumHeight,
        ),
    )
    scope.layout(child.width, child.height, child::place)
}

/** State for a [BottomSheetScaffold]. */
class BottomSheetScaffoldState(
    val sheetState: SheetState = SheetState(SheetValue.Hidden),
)

@Composable
fun rememberBottomSheetScaffoldState(): BottomSheetScaffoldState =
    remember { BottomSheetScaffoldState() }

/**
 * A non-modal scaffold with a persistent bottom sheet. The sheet occupies the
 * bottom of the layout while [BottomSheetScaffoldState.sheetState] is visible.
 */
@Composable
fun BottomSheetScaffold(
    sheetContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scaffoldState: BottomSheetScaffoldState = rememberBottomSheetScaffoldState(),
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.fillMaxSize()) { content() }
        if (scaffoldState.sheetState.isMounted) {
            val shape = BottomSheetDefaults.shape
            val progress = scaffoldState.sheetState.progress.coerceIn(0f, 1f)
            val density = LocalDensity.current
            val sheetHeight = remember { mutableStateOf(0f) }
            val offsetY = with(density) { (sheetHeight.value * (1f - progress)).toDp() }
            Column(
                Modifier.offset(y = offsetY)
                    .alpha(progress)
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .fillMaxWidth()
                    .onPlaced { sheetHeight.value = it.size.height.toFloat() }
                    .shadow(1.dp, shape)
                    .clip(shape)
                    .background(BottomSheetDefaults.containerColor),
            ) {
                BottomSheetDefaults.DragHandle()
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { sheetContent() }
            }
        }
    }
}
