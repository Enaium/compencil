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
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.LazyRow
import cn.enaium.compencil.foundation.rememberLazyListState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.weight

enum class FluentAlertIntent { Info, Success, Warning, Error }

@Composable
fun Alert(
    intent: FluentAlertIntent,
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val (backgroundTarget, foregroundTarget, borderTarget) = when (intent) {
        FluentAlertIntent.Info -> Triple(colors.neutralBackground3, colors.brandForeground, colors.neutralStroke1)
        FluentAlertIntent.Success -> Triple(colors.statusSuccessBackground, colors.statusSuccessForeground, colors.statusSuccessBorder)
        FluentAlertIntent.Warning -> Triple(colors.statusWarningBackground, colors.statusWarningForeground, colors.statusWarningBorder)
        FluentAlertIntent.Error -> Triple(colors.statusDangerBackground, colors.statusDangerForeground, colors.statusDangerBorder)
    }
    val background = animateColorAsState(backgroundTarget, ControlMotion).value
    val foreground = animateColorAsState(foregroundTarget, ControlMotion).value
    val border = animateColorAsState(borderTarget, ControlMotion).value
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Row(
        modifier.fillMaxWidth().background(background, shape).border(1.dp, border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp).semantics { role = cn.enaium.compencil.ui.SemanticsRole.Dialog; label = title },
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        StatusIcon(
            intent = when (intent) {
                FluentAlertIntent.Info -> FluentMessageBarIntent.Info
                FluentAlertIntent.Success -> FluentMessageBarIntent.Success
                FluentAlertIntent.Warning -> FluentMessageBarIntent.Warning
                FluentAlertIntent.Error -> FluentMessageBarIntent.Error
            },
            color = foreground,
            background = background,
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = FluentTheme.typography.body1Strong, color = colors.neutralForeground1)
        }
        action?.invoke()
    }
}

@Composable
fun List(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(2.dp)) { content() }
}

@Composable
fun ListItem(
    primaryText: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val fill = animateColorAsState(
        when {
            selected && source.isPressed.value -> colors.neutralBackgroundPressed
            selected -> colors.neutralBackgroundSelected
            source.isPressed.value && enabled -> colors.neutralBackgroundPressed
            source.isHovered.value && enabled -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val indicator = animateColorAsState(
        if (selected) colors.brandBackground else Color.Transparent,
        ControlMotion,
    ).value
    val startPadding = animateDpAsState(if (selected) 10.dp else 8.dp, ControlMotion).value
    val primaryColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val secondaryColor = animateColorAsState(
        if (enabled) colors.neutralForeground2 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    Box(
        modifier.height(44.dp).clip(shape).background(fill, shape)
            .let { if (onClick != null) it.clickable(enabled, source, onClick = onClick) else it }
            .hoverable(enabled, source).focusable(enabled && onClick != null, source),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(indicator)) {}
        Row(
            Modifier.fillMaxSize().padding(start = startPadding, end = 8.dp),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(primaryText, style = if (selected) FluentTheme.typography.body1Strong else FluentTheme.typography.body1,
                    color = primaryColor)
                if (secondaryText != null) Text(secondaryText, style = FluentTheme.typography.caption1,
                    color = secondaryColor)
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun Carousel(
    itemCount: Int,
    modifier: Modifier = Modifier,
    selectedIndex: Int = 0,
    onSelectedIndexChange: ((Int) -> Unit)? = null,
    itemContent: @Composable (Int) -> Unit,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0))
    val colors = FluentTheme.colors
    val visibleIndex = state.firstVisibleItemIndex.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    val scrolling = state.isScrollInProgress
    val activeIndex = remember { mutableStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        val target = selectedIndex.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
        if (target != state.firstVisibleItemIndex) state.scrollToItem(target)
    }
    LaunchedEffect(selectedIndex, scrolling) {
        if (!scrolling) activeIndex.value = selectedIndex
    }
    LaunchedEffect(visibleIndex, scrolling) {
        if (scrolling) {
            activeIndex.value = visibleIndex
            if (itemCount > 0 && visibleIndex != selectedIndex) onSelectedIndexChange?.invoke(visibleIndex)
        }
    }
    val displayedIndex = activeIndex.value.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    Column(modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            state = state,
            contentPadding = Insets(4.dp, 8.dp, 4.dp, 8.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            items(itemCount) { index -> itemContent(index) }
        }
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp), verticalAlignment = Alignment.Center) {
            for (index in 0 until itemCount) {
                val source = remember(index) { MutableInteractionSource() }
                val active = animateFloatAsState(if (index == displayedIndex) 1f else 0f, ControlMotion).value
                val dotWidth = 8.dp + 16.dp * active.coerceIn(0f, 1f)
                val dotColor = animateColorAsState(
                    if (index == displayedIndex) colors.brandBackground else colors.neutralStroke1,
                    ControlMotion,
                ).value
                Box(
                    Modifier.size(dotWidth, 8.dp)
                        .background(dotColor, RoundedCornerShape(50))
                        .clickable { state.scrollToItem(index); onSelectedIndexChange?.invoke(index) }
                        .hoverable(interactionSource = source)
                        .semantics {
                            role = SemanticsRole.Button
                            label = "Go to item ${index + 1}"
                            selected = index == displayedIndex
                        },
                ) {}
            }
        }
    }
}

@Composable
fun InfoLabel(text: String, info: String, modifier: Modifier = Modifier) {
    val colors = FluentTheme.colors
    Row(modifier, verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
        Text(text, style = FluentTheme.typography.body1Strong, color = colors.neutralForeground1)
        Box(
            Modifier.size(16.dp).border(1.dp, colors.neutralForeground3, RoundedCornerShape(50))
                .semantics { contentDescription = info; role = cn.enaium.compencil.ui.SemanticsRole.Button },
            Alignment.Center,
        ) {
            Text("i", style = FluentTheme.typography.caption1, color = colors.neutralForeground3)
        }
    }
}
