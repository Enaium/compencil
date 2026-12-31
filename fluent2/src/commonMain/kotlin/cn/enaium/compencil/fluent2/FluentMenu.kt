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

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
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
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.rememberPopupPositionProvider
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size

/**
 * A Fluent 2 menu overlay.
 *
 * The menu is a window-level modal [Popup] placed against [anchor], captured
 * in root pixels with [Modifier.onPlaced]. Clicking outside the menu or pressing
 * Escape invokes [onDismissRequest].
 */
@Composable
fun Menu(
    onDismissRequest: () -> Unit,
    anchor: Rect = Rect.Empty,
    modifier: Modifier = Modifier,
    offset: Dp = 4.dp,
    content: @Composable () -> Unit,
) {
    Menu(
        onDismissRequest = onDismissRequest,
        positionProvider = rememberPopupPositionProvider(anchor, gap = offset),
        modifier = modifier,
        content = content,
    )
}

@Composable
internal fun Menu(
    onDismissRequest: () -> Unit,
    anchor: State<Rect>,
    modifier: Modifier = Modifier,
    offset: Dp = 4.dp,
    content: @Composable () -> Unit,
) {
    Menu(
        onDismissRequest = onDismissRequest,
        positionProvider = rememberPopupPositionProvider(anchor, gap = offset),
        modifier = modifier,
        content = content,
    )
}

@Composable
private fun Menu(
    onDismissRequest: () -> Unit,
    positionProvider: PopupPositionProvider,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
    ) {
        FluentAppear(offsetFromY = 4.dp) {
            Box(modifier) { content() }
        }
    }
}

/** The elevated surface around a Fluent menu list. */
@Composable
fun MenuPopover(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Box(
        modifier
            .shadow(8.dp, shape, colors.shadow)
            .background(colors.neutralBackground1, shape)
            .clip(shape)
            .semantics { role = SemanticsRole.Menu },
    ) {
        content()
    }
}

/** A vertical Fluent menu list with 4dp inset and 128dp minimum item width. */
@Composable
fun MenuList(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(modifier.padding(4.dp).verticalScroll(rememberScrollState()), FluentMenuPolicy) {
        content()
    }
}

/**
 * A Fluent 2 menu row. Items are 32dp high with a 6dp inset and a 4dp rounded
 * state layer; the label uses body1 at neutralForeground2.
 */
@Composable
fun MenuItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val background = animateColorAsState(
        when {
            !enabled -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            source.isHovered.value || source.isFocused.value -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val foreground = animateColorAsState(
        if (enabled) colors.neutralForeground2 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Row(
        modifier
            .heightIn(min = 32.dp)
            .background(background, shape)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 6.dp)
            .semantics {
                role = SemanticsRole.MenuItem
                disabled = !enabled
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Center,
    ) {
        icon?.let {
            CompositionLocalProvider(LocalContentColor provides foreground) {
                Icon(it, null, Modifier.size(20.dp))
            }
        }
        CompositionLocalProvider(
            LocalContentColor provides foreground,
            LocalTextStyle provides FluentTheme.typography.body1,
            content = content,
        )
    }
}

@Composable
fun MenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    MenuItem(onClick, modifier, icon, enabled) { Text(text) }
}

/** A divider between Fluent menu groups. */
@Composable
fun MenuDivider(modifier: Modifier = Modifier) {
    Box(modifier.padding(vertical = 4.dp).height(1.dp).background(FluentTheme.colors.neutralStroke2)) {}
}

private val FluentMenuPolicy = MeasurePolicy { scope, children, constraints ->
    val minWidth = with(scope.density) { 128.dp.roundToPx() }.coerceAtMost(constraints.maxWidth)
    val first = children.map { child ->
        child.measure(Constraints(0, constraints.maxWidth, 0, constraints.maxHeight))
    }
    val width = first.maxOfOrNull { it.width }?.coerceAtLeast(minWidth) ?: minWidth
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
