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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalWindowSize
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

/** The available navigation layout families for [NavigationSuiteScaffold]. */
enum class NavigationSuiteType {
    /** Chooses a layout from the available window width. */
    Auto,

    /** A bottom navigation bar. */
    Compact,

    /** A navigation rail. */
    Medium,

    /** A permanent navigation drawer. */
    Expanded,
}

/** Container and content colors for a [NavigationSuiteScaffold]. */
data class NavigationSuiteColors(
    val containerColor: Color,
    val contentColor: Color,
    val elevation: Dp = 0.dp,
)

/** Creates the default navigation suite colors from the current theme. */
@Composable
fun navigationSuiteColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = 0.dp,
): NavigationSuiteColors = NavigationSuiteColors(containerColor, contentColor, elevation)

/** Defaults for [NavigationSuiteScaffold]. */
object NavigationSuiteScaffoldDefaults {

    @Composable
    fun navigationSuiteColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        elevation: Dp = 0.dp,
    ): NavigationSuiteColors = NavigationSuiteColors(containerColor, contentColor, elevation)

    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        elevation: Dp = 0.dp,
    ): NavigationSuiteColors = navigationSuiteColors(containerColor, contentColor, elevation)

    /** Resolves an automatic layout type for [width]. */
    fun navigationSuiteType(width: Dp): NavigationSuiteType = when {
        width < 600.dp -> NavigationSuiteType.Compact
        width < 840.dp -> NavigationSuiteType.Medium
        else -> NavigationSuiteType.Expanded
    }
}

/** Colors for a navigation bar or navigation rail destination. */
data class NavigationBarItemColors(
    val selectedIconColor: Color,
    val selectedTextColor: Color,
    val selectedIndicatorColor: Color,
    val unselectedIconColor: Color,
    val unselectedTextColor: Color,
    val disabledIconColor: Color,
    val disabledTextColor: Color,
    val disabledIndicatorColor: Color = disabledIconColor.withAlpha(0.12f),
)

/** Defaults for [NavigationBarItem] and [ShortNavigationBarItem]. */
object NavigationBarItemDefaults {

    @Composable
    fun colors(
        selectedIconColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        selectedIndicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(0.38f),
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(0.38f),
        disabledIndicatorColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
    ): NavigationBarItemColors = NavigationBarItemColors(
        selectedIconColor = selectedIconColor,
        selectedTextColor = selectedTextColor,
        selectedIndicatorColor = selectedIndicatorColor,
        unselectedIconColor = unselectedIconColor,
        unselectedTextColor = unselectedTextColor,
        disabledIconColor = disabledIconColor,
        disabledTextColor = disabledTextColor,
        disabledIndicatorColor = disabledIndicatorColor,
    )
}

typealias NavigationRailItemColors = NavigationBarItemColors

/** Defaults for [NavigationRailItem]. */
object NavigationRailItemDefaults {

    @Composable
    fun colors(
        selectedIconColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        selectedIndicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(0.38f),
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(0.38f),
        disabledIndicatorColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
    ): NavigationRailItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = selectedIconColor,
        selectedTextColor = selectedTextColor,
        selectedIndicatorColor = selectedIndicatorColor,
        unselectedIconColor = unselectedIconColor,
        unselectedTextColor = unselectedTextColor,
        disabledIconColor = disabledIconColor,
        disabledTextColor = disabledTextColor,
        disabledIndicatorColor = disabledIndicatorColor,
    )
}

/** Defaults for [NavigationBar] and [ShortNavigationBar] containers. */
object NavigationBarDefaults {

    val containerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer

    val contentColor: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
}

private val SuiteBarHeight = 80.dp
private val SuiteRailWidth = 80.dp
private val DrawerWidth = 240.dp
private val SuiteItemShape = RoundedCornerShape(50)
private val SuiteRailItemHeight = 56.dp

/** The receiver of the items block passed to [NavigationSuiteScaffold]. */
interface NavigationSuiteScope {

    @Composable
    fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        label: (@Composable () -> Unit)? = null,
        alwaysShowLabel: Boolean = true,
        colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
        interactionSource: MutableInteractionSource? = null,
    )
}

private data class SuiteItemColors(
    val iconColor: Color,
    val labelColor: Color,
    val indicator: Color,
)

@Composable
private fun suiteItemColors(
    selected: Boolean,
    enabled: Boolean,
    colors: NavigationBarItemColors,
    source: MutableInteractionSource,
): SuiteItemColors {
    val selection = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, enabled)
    val inactiveIcon = if (enabled) colors.unselectedIconColor else colors.disabledIconColor
    val activeIcon = if (enabled) colors.selectedIconColor else colors.disabledIconColor
    val iconColor = lerp(inactiveIcon, activeIcon, selection)
    val inactiveLabel = if (enabled) colors.unselectedTextColor else colors.disabledTextColor
    val activeLabel = if (enabled) colors.selectedTextColor else colors.disabledTextColor
    val labelColor = lerp(inactiveLabel, activeLabel, selection)
    val fill = lerp(
        Color.Transparent,
        if (enabled) colors.selectedIndicatorColor else colors.disabledIndicatorColor,
        selection,
    )
    return SuiteItemColors(iconColor, labelColor, iconColor.withAlpha(layer).compositeOver(fill))
}

private class NavigationSuiteScopeImpl(
    private val compact: Boolean,
    private val rail: Boolean,
) : NavigationSuiteScope {

    @Composable
    override fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        label: (@Composable () -> Unit)?,
        alwaysShowLabel: Boolean,
        colors: NavigationBarItemColors,
        interactionSource: MutableInteractionSource?,
    ) {
        val itemModifier = when {
            compact -> modifier.weight(1f)
            else -> modifier.fillMaxWidth()
        }
        when {
            compact -> NavigationSuiteBarItem(
                selected, onClick, icon, itemModifier, enabled, label, alwaysShowLabel, colors, interactionSource,
            )
            rail -> NavigationSuiteRailItem(
                selected, onClick, icon, itemModifier, enabled, label, alwaysShowLabel, colors, interactionSource,
            )
            else -> NavigationSuiteDrawerItem(
                selected, onClick, icon, itemModifier, enabled, label, colors, interactionSource,
            )
        }
    }
}

/**
 * A Material 3 navigation suite scaffold that adapts its navigation container
 * to the available window width.
 *
 * [NavigationSuiteType.Auto] selects a bottom bar on compact widths, a
 * navigation rail on medium widths and a permanent navigation drawer on
 * expanded widths. [content] fills the remaining space.
 */
@Composable
fun NavigationSuiteScaffold(
    navigationSuiteItems: @Composable NavigationSuiteScope.() -> Unit,
    modifier: Modifier = Modifier,
    layoutType: NavigationSuiteType = NavigationSuiteType.Auto,
    colors: NavigationSuiteColors = navigationSuiteColors(),
    containerColor: Color = colors.containerColor,
    contentColor: Color = colors.contentColor,
    content: @Composable () -> Unit = {},
) {
    val density = LocalDensity.current
    val windowWidth = LocalWindowSize.current.width
    val width = with(density) { if (windowWidth > 0) windowWidth.toDp() else 0.dp }
    val resolved = when (layoutType) {
        NavigationSuiteType.Auto -> NavigationSuiteScaffoldDefaults.navigationSuiteType(width)
        else -> layoutType
    }
    val resolvedColor = if (colors.elevation > Dp.Zero) {
        lerp(containerColor, MaterialTheme.colorScheme.surfaceTint, (colors.elevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        containerColor
    }
    val scope = NavigationSuiteScopeImpl(compact = resolved == NavigationSuiteType.Compact, rail = resolved == NavigationSuiteType.Medium)
    when (resolved) {
        NavigationSuiteType.Compact, NavigationSuiteType.Auto -> {
            Column(modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f)) { content() }
                Row(
                    Modifier.fillMaxWidth().height(SuiteBarHeight).background(resolvedColor).padding(horizontal = 8.dp),
                    horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        scope.navigationSuiteItems()
                    }
                }
            }
        }
        NavigationSuiteType.Medium -> {
            Row(modifier.fillMaxSize()) {
                Column(
                    Modifier.width(SuiteRailWidth).fillMaxHeight().background(resolvedColor).padding(vertical = 4.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        scope.navigationSuiteItems()
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            }
        }
        NavigationSuiteType.Expanded -> {
            Row(modifier.fillMaxSize()) {
                Column(
                    Modifier.width(DrawerWidth).fillMaxHeight().background(resolvedColor).padding(12.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        scope.navigationSuiteItems()
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
            }
        }
    }
}

@Composable
private fun NavigationSuiteBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    label: (@Composable () -> Unit)?,
    alwaysShowLabel: Boolean,
    colors: NavigationBarItemColors,
    interactionSource: MutableInteractionSource?,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val itemColors = suiteItemColors(selected, enabled, colors, source)
    Column(
        modifier
            .height(SuiteBarHeight)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(bottom = if (label == null) 0.dp else 4.dp),
        verticalArrangement = VerticalArrangement.Center,
        horizontalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.background(itemColors.indicator, SuiteItemShape).padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides itemColors.iconColor, content = icon)
        }
        if (label != null && (alwaysShowLabel || selected)) {
            Spacer(Modifier.height(4.dp))
            CompositionLocalProvider(LocalContentColor provides itemColors.labelColor, content = label)
        }
    }
}

@Composable
private fun NavigationSuiteRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    label: (@Composable () -> Unit)?,
    alwaysShowLabel: Boolean,
    colors: NavigationBarItemColors,
    interactionSource: MutableInteractionSource?,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val itemColors = suiteItemColors(selected, enabled, colors, source)
    Column(
        modifier
            .height(SuiteRailItemHeight)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(bottom = if (label == null) 0.dp else 4.dp),
        verticalArrangement = VerticalArrangement.Center,
        horizontalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.background(itemColors.indicator, SuiteItemShape).padding(
                horizontal = 16.dp,
                vertical = if (label == null) 16.dp else 4.dp,
            ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides itemColors.iconColor, content = icon)
        }
        if (label != null && (alwaysShowLabel || selected)) {
            Spacer(Modifier.height(4.dp))
            CompositionLocalProvider(LocalContentColor provides itemColors.labelColor, content = label)
        }
    }
}

@Composable
private fun NavigationSuiteDrawerItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    label: (@Composable () -> Unit)?,
    colors: NavigationBarItemColors,
    interactionSource: MutableInteractionSource?,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val itemColors = suiteItemColors(selected, enabled, colors, source)
    Row(
        modifier
            .height(56.dp)
            .background(itemColors.indicator, SuiteItemShape)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 12.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides itemColors.iconColor, content = icon)
        }
        if (label != null) {
            CompositionLocalProvider(LocalContentColor provides itemColors.labelColor, content = label)
        }
    }
}

/**
 * A short Material 3 Expressive navigation bar. It is 64dp tall and holds
 * [ShortNavigationBarItem] destinations.
 */
@Composable
fun ShortNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = NavigationBarDefaults.containerColor,
    contentColor: Color = NavigationBarDefaults.contentColor,
    tonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val resolvedColor = if (tonalElevation > Dp.Zero) {
        lerp(containerColor, MaterialTheme.colorScheme.surfaceTint, (tonalElevation.value / 30f).coerceIn(0f, 0.12f))
    } else {
        containerColor
    }
    Row(
        modifier.fillMaxWidth().height(64.dp).background(resolvedColor).padding(horizontal = 8.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

/** A destination item for [ShortNavigationBar]. */
@Composable
fun ShortNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: (@Composable () -> Unit)? = null,
    alwaysShowLabel: Boolean = true,
    colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val itemColors = suiteItemColors(selected, enabled, colors, source)
    Column(
        modifier
            .weight(1f)
            .height(64.dp)
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source),
        verticalArrangement = VerticalArrangement.Center,
        horizontalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.background(itemColors.indicator, SuiteItemShape).padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides itemColors.iconColor, content = icon)
        }
        if (label != null && (alwaysShowLabel || selected)) {
            Spacer(Modifier.height(2.dp))
            CompositionLocalProvider(LocalContentColor provides itemColors.labelColor, content = label)
        }
    }
}
