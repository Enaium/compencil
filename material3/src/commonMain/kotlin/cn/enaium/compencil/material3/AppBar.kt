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

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(modifier.fillMaxWidth().height(64.dp).background(containerColor)) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Center,
            ) {
                navigationIcon?.invoke()
                Box(
                    Modifier.weight(1f).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleLarge, content = title)
                }
                actions?.invoke()
            }
        }
    }
}

@Composable
fun NavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val resolvedColor = if (tonalElevation > Dp.Zero) {
        lerp(containerColor, MaterialTheme.colorScheme.surfaceTint, (tonalElevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        containerColor
    }
    Row(
        modifier = modifier.fillMaxWidth().then(BarItemHeight).background(resolvedColor),
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun NavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    alwaysShowLabel: Boolean = true,
    colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    DestinationItem(
        selected, onClick, icon, modifier.weight(1f), label, enabled, rail = false,
        alwaysShowLabel = alwaysShowLabel, colors = colors, interactionSource = interactionSource,
    )
}

@Composable
fun NavigationRail(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val resolvedColor = if (tonalElevation > Dp.Zero) {
        lerp(containerColor, MaterialTheme.colorScheme.surfaceTint, (tonalElevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        containerColor
    }
    Column(
        modifier = modifier.width(80.dp).fillMaxHeight().background(resolvedColor).padding(vertical = 4.dp),
        verticalArrangement = VerticalArrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun NavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    alwaysShowLabel: Boolean = true,
    colors: NavigationRailItemColors = NavigationRailItemDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    DestinationItem(
        selected, onClick, icon, modifier.fillMaxWidth(), label, enabled, rail = true,
        alwaysShowLabel = alwaysShowLabel, colors = colors, interactionSource = interactionSource,
    )
}

private val BarItemHeight = MaterialSizeLimits(minHeight = 80.dp)
private val RailItemHeight = MaterialSizeLimits(minHeight = 56.dp)
private val DestinationShape = RoundedCornerShape(50)

@Composable
private fun DestinationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier,
    label: String?,
    enabled: Boolean,
    rail: Boolean,
    alwaysShowLabel: Boolean,
    colors: NavigationBarItemColors,
    interactionSource: MutableInteractionSource?,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val selection = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val inactiveIcon = if (enabled) colors.unselectedIconColor else colors.disabledIconColor
    val activeIcon = if (enabled) colors.selectedIconColor else colors.disabledIconColor
    val iconColor = lerp(inactiveIcon, activeIcon, selection)
    val inactiveLabel = if (enabled) colors.unselectedTextColor else colors.disabledTextColor
    val activeLabel = if (enabled) colors.selectedTextColor else colors.disabledTextColor
    val labelColor = lerp(inactiveLabel, activeLabel, selection)
    val layer = stateLayerAlpha(source, enabled)
    val fill = lerp(
        Color.Transparent,
        if (enabled) colors.selectedIndicatorColor else colors.disabledIndicatorColor,
        selection,
    )
    val indicator = iconColor.withAlpha(layer).compositeOver(fill)
    Column(
        modifier
            .then(if (rail) RailItemHeight else BarItemHeight)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(bottom = if (label == null) 0.dp else 4.dp),
        verticalArrangement = VerticalArrangement.Center,
        horizontalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.background(indicator, DestinationShape).padding(
                horizontal = if (rail) 16.dp else 20.dp,
                vertical = if (rail && label == null) 16.dp else 4.dp,
            ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
        }
        if (label != null && (alwaysShowLabel || selected)) {
            Spacer(Modifier.height(4.dp))
            Text(label, color = labelColor, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun TabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth()) {
            content()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant)) {}
    }
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val color = if (enabled) {
        lerp(scheme.onSurfaceVariant, scheme.primary, position)
    } else scheme.onSurface.withAlpha(0.38f)
    val layer = stateLayerAlpha(source, enabled)
    Column(
        modifier
            .weight(1f)
            .let { if (layer > 0f) it.background(color.withAlpha(layer)) else it }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            icon?.invoke()
            if (text != null) {
                if (icon != null) Spacer(Modifier.height(4.dp))
                Text(text, color = color, style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .width(24.dp * position)
                .height(2.dp)
                .background(scheme.primary),
        ) {}
    }
}
