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
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.CompositingStrategy
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.runtime.mutableStateOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.rememberPopupPositionProvider
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size

/**
 * A Material 3 dropdown menu.
 *
 * The menu is a window-level popup placed below [anchor] (captured in root
 * pixels with [Modifier.onPlaced]). It flips above or shifts inside the window
 * near edges and is removed after its exit fade completes.
 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: Rect = Rect.Empty,
    modifier: Modifier = Modifier,
    offset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        positionProvider = rememberPopupPositionProvider(anchor, gap = offset),
        modifier = modifier,
        content = content,
    )
}

/**
 * State-backed variant of [DropdownMenu] for menus anchored to moving content.
 *
 * The anchor is read during popup measurement instead of composition, so
 * scrolling the trigger does not recompose the menu's items.
 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: State<Rect>,
    modifier: Modifier = Modifier,
    offset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        positionProvider = rememberPopupPositionProvider(anchor, gap = offset),
        modifier = modifier,
        content = content,
    )
}

@Composable
private fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    positionProvider: PopupPositionProvider,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val alphaAnimation = remember { AnimatableFloat(if (expanded) 1f else 0f) }
    val scaleAnimation = remember { AnimatableFloat(0.86f) }
    val present = remember { mutableStateOf(expanded) }
    val animating = remember { mutableStateOf(true) }
    LaunchedEffect(expanded) {
        animating.value = true
        if (expanded) {
            present.value = true
            coroutineScope {
                launch { alphaAnimation.animateTo(1f, tween(120)) }
                launch { scaleAnimation.animateTo(1f, tween(140)) }
            }
        } else if (present.value) {
            coroutineScope {
                launch { alphaAnimation.animateTo(0f, tween(90)) }
                launch { scaleAnimation.animateTo(0.86f, tween(90)) }
            }
            present.value = false
        }
        animating.value = false
    }
    if (present.value) {
        val alphaState = alphaAnimation.value
        val scaleState = scaleAnimation.value
        val boxModifier = if (animating.value) {
            Modifier.graphicsLayer {
                alpha = alphaState.value.coerceIn(0f, 1f)
                val currentScale = scaleState.value.coerceIn(0f, 1f)
                scaleX = currentScale
                scaleY = currentScale
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
        } else {
            Modifier
        }
        Popup(
            popupPositionProvider = positionProvider,
            onDismissRequest = onDismissRequest,
        ) {
            Box(boxModifier) {
                Surface(
                    modifier = modifier.semantics { role = SemanticsRole.Menu },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = scheme.surfaceContainer,
                    contentColor = scheme.onSurface,
                    shadowElevation = 3.dp,
                ) {
                    Layout(Modifier.padding(vertical = 8.dp).verticalScroll(rememberScrollState()), MenuColumnPolicy) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * A single Material 3 dropdown menu row.
 *
 * The menu stretches consecutive rows to the widest item, so the item itself
 * does not request a width. Icon slots are 24dp and the label starts at the
 * menu's 12dp horizontal inset.
 */
@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val layer = animatedStateLayerAlpha(source, enabled)
    val focusLayer = animateFloatAsState(if (enabled && source.isFocused.value) 0.08f else 0f, ControlMotion)
    val contentColor = if (enabled) scheme.onSurface else scheme.onSurface.withAlpha(0.38f)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .drawBehind {
                val stateAlpha = maxOf(layer.value, focusLayer.value).coerceIn(0f, 1f)
                if (stateAlpha > 0f) drawRect(scheme.onSurface.withAlpha(stateAlpha))
            }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 12.dp)
            .semantics {
                role = SemanticsRole.MenuItem
                disabled = !enabled
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.padding(end = if (trailingIcon == null) 0.dp else 36.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Center,
        ) {
            leadingIcon?.let {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) { it() }
                }
            }
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides MaterialTheme.typography.labelLarge,
                content = text,
            )
        }
        trailingIcon?.let {
            Box(Modifier.align(Alignment.CenterEnd).size(24.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalContentColor provides contentColor) { it() }
            }
        }
    }
}

@Composable
fun DropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    DropdownMenuItem({ Text(text) }, onClick, modifier, leadingIcon, trailingIcon, enabled)
}

/** A full-bleed divider for dropdown menu groups. */
@Composable
fun DropdownMenuDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outlineVariant
    Box(modifier.padding(vertical = 8.dp).height(1.dp).background(color)) {}
}

private val MenuColumnPolicy = MeasurePolicy { scope, children, constraints ->
    val minWidth = with(scope.density) { 112.dp.roundToPx() }.coerceAtMost(constraints.maxWidth)
    val maxWidth = with(scope.density) { 280.dp.roundToPx() }.coerceAtMost(constraints.maxWidth)
    val first = children.map { child ->
        child.measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
    }
    val width = first.maxOfOrNull { it.width }?.coerceAtLeast(minWidth)?.coerceAtMost(maxWidth) ?: minWidth
    val measured = children.map { child ->
        child.measure(Constraints(width, width, 0, constraints.maxHeight))
    }
    val measuredHeight = measured.sumOf { it.height }
    scope.layout(width, measuredHeight.coerceAtMost(constraints.maxHeight)) { originX, originY ->
        var y = originY
        for (child in measured) {
            child.place(originX, y)
            y += child.height
        }
    }
}
