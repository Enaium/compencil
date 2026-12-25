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

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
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
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.foundation.horizontalScroll
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.WindowInsets
import cn.enaium.compencil.ui.windowInsetsPadding

private val AppBarMotion = tween(200)

@Composable
fun CenterAlignedTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    expandedHeight: Dp = 64.dp,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        navigationIconContentColor = contentColor,
        titleContentColor = contentColor,
    ),
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Box(
        modifier.fillMaxWidth().height(expandedHeight).background(colors.containerColor)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides colors.navigationIconContentColor) {
                navigationIcon?.invoke()
            }
            Spacer(Modifier.weight(1f))
            CompositionLocalProvider(LocalContentColor provides colors.actionIconContentColor) {
                actions?.invoke()
            }
        }
        Box(Modifier.fillMaxWidth().height(expandedHeight).padding(horizontal = 72.dp), Alignment.Center) {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.titleLarge,
                LocalContentColor provides colors.titleContentColor,
                content = title,
            )
        }
    }
}

@Composable
fun MediumTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    expandedHeight: Dp = TopAppBarDefaults.MediumTopAppBarExpandedHeight,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        navigationIconContentColor = contentColor,
        titleContentColor = contentColor,
    ),
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Box(
        modifier.fillMaxWidth().height(expandedHeight).background(colors.containerColor)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides colors.navigationIconContentColor) {
                navigationIcon?.invoke()
            }
            Spacer(Modifier.weight(1f))
            CompositionLocalProvider(LocalContentColor provides colors.actionIconContentColor) {
                actions?.invoke()
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 64.dp).height(48.dp), Alignment.CenterStart) {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.titleLarge,
                LocalContentColor provides colors.titleContentColor,
                content = title,
            )
        }
    }
}

@Composable
fun LargeTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    expandedHeight: Dp = TopAppBarDefaults.LargeTopAppBarExpandedHeight,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        navigationIconContentColor = contentColor,
        titleContentColor = contentColor,
    ),
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Box(
        modifier.fillMaxWidth().height(expandedHeight).background(colors.containerColor)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides colors.navigationIconContentColor) {
                navigationIcon?.invoke()
            }
            Spacer(Modifier.weight(1f))
            CompositionLocalProvider(LocalContentColor provides colors.actionIconContentColor) {
                actions?.invoke()
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 88.dp).height(64.dp), Alignment.CenterStart) {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.headlineMedium,
                LocalContentColor provides colors.titleContentColor,
                content = title,
            )
        }
    }
}

@Composable
fun ScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Int = 52,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth().background(containerColor)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = edgePadding.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(0.dp),
        ) {
            content()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant)) {}
    }
}

@Composable
fun ScrollableTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, AppBarMotion).value
    val layer = stateLayerAlpha(source, enabled)
    val inactive = if (enabled) scheme.onSurfaceVariant else scheme.onSurface.withAlpha(0.38f)
    val active = if (enabled) scheme.onSurface else inactive
    val contentColor = animateColorAsState(lerp(inactive, active, position), AppBarMotion).value
    val indicatorColor = animateColorAsState(lerp(Color.Transparent, scheme.primary, position), AppBarMotion).value
    val background = if (layer > 0f) scheme.onSurface.withAlpha(layer).compositeOver(Color.Transparent) else Color.Transparent
    Column(
        modifier
            .width(120.dp)
            .height(48.dp)
            .background(background)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source),
        verticalArrangement = cn.enaium.compencil.ui.VerticalArrangement.Center,
        horizontalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                icon?.invoke()
                if (text != null) Text(text, style = MaterialTheme.typography.titleSmall, color = contentColor)
            }
            Box(Modifier.height(2.dp).width(56.dp * position).background(indicatorColor)) {}
        }
    }
}

@Composable
fun PrimaryTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = TabRow(selectedTabIndex, modifier, content)

@Composable
fun SecondaryTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = TabRow(selectedTabIndex, modifier.background(MaterialTheme.colorScheme.surfaceContainer), content)

@Composable
fun SuggestionChip(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val color = if (enabled) scheme.onSurfaceVariant else scheme.onSurface.withAlpha(0.38f)
    val layer = stateLayerAlpha(source, enabled)
    Row(
        modifier
            .height(32.dp)
            .background(color.withAlpha(layer))
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        icon?.invoke()
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
fun InputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    avatar: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val baseColor = if (enabled) scheme.onSurface else scheme.onSurface.withAlpha(0.38f)
    val selectedFill = if (enabled) scheme.secondaryContainer else scheme.onSurface.withAlpha(0.12f)
    val fill = selectedFill.withAlpha(selectedFill.alphaFloat * position)
    val layer = stateLayerAlpha(source, enabled)
    val container = baseColor.withAlpha(layer).compositeOver(fill)
    val contentColor = if (enabled) lerp(scheme.onSurface, scheme.onSecondaryContainer, position) else baseColor
    Row(
        modifier
            .height(32.dp)
            .background(container)
            .border(1.dp, scheme.outline, cn.enaium.compencil.graphics.RoundedCornerShape(8.dp))
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(start = if (avatar == null) 12.dp else 8.dp, end = 12.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
    ) {
        avatar?.invoke()
        Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
        trailingIcon?.invoke()
    }
}

@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    CircularProgressIndicator(modifier)
}
