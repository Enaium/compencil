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

import cn.enaium.compencil.foundation.LazyRow
import cn.enaium.compencil.foundation.rememberLazyListState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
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
    val (background, foreground, border) = when (intent) {
        FluentAlertIntent.Info -> Triple(colors.neutralBackground3, colors.neutralForeground3, colors.neutralStroke1)
        FluentAlertIntent.Success -> Triple(colors.statusSuccessBackground, colors.statusSuccessForeground, colors.statusSuccessBorder)
        FluentAlertIntent.Warning -> Triple(colors.statusWarningBackground, colors.statusWarningForeground, colors.statusWarningBorder)
        FluentAlertIntent.Error -> Triple(colors.statusDangerBackground, colors.statusDangerForeground, colors.statusDangerBorder)
    }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Row(
        modifier.fillMaxWidth().background(background, shape).border(1.dp, border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp).semantics { role = cn.enaium.compencil.ui.SemanticsRole.Dialog; label = title },
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(20.dp), Alignment.Center) {
            Box(Modifier.size(8.dp).background(foreground, RoundedCornerShape(50))) {}
        }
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
    val fill = when {
        selected -> colors.neutralBackgroundSelected
        source.isHovered.value && enabled -> colors.neutralBackgroundHover
        else -> Color.Transparent
    }
    Row(
        modifier.height(44.dp).background(fill, shape)
            .let { if (selected) it.border(1.dp, colors.neutralStroke1, shape) else it }
            .let { if (onClick != null) it.clickable(enabled, source, onClick = onClick) else it }
            .hoverable(enabled, source).focusable(enabled && onClick != null, source)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(primaryText, style = FluentTheme.typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled)
            if (secondaryText != null) Text(secondaryText, style = FluentTheme.typography.caption1,
                color = if (enabled) colors.neutralForeground2 else colors.neutralForegroundDisabled)
        }
        trailing?.invoke()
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
    val state = rememberLazyListState()
    val colors = FluentTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            state = state,
            contentPadding = Insets(4.dp, 0.dp, 4.dp, 0.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            items(itemCount) { index -> itemContent(index) }
        }
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp), verticalAlignment = Alignment.Center) {
            for (index in 0 until itemCount) {
                val source = remember(index) { MutableInteractionSource() }
                Box(
                    Modifier.size(if (index == selectedIndex) 24.dp else 8.dp, 8.dp)
                        .background(if (index == selectedIndex) colors.brandBackground else colors.neutralStroke1,
                            RoundedCornerShape(50))
                        .clickable { state.scrollToItem(index); onSelectedIndexChange?.invoke(index) }
                        .hoverable(interactionSource = source),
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
        Box(Modifier.size(16.dp).semantics { contentDescription = info; role = cn.enaium.compencil.ui.SemanticsRole.Button },
            Alignment.Center) {
            Text("i", style = FluentTheme.typography.caption1, color = colors.neutralForeground3)
        }
    }
}
