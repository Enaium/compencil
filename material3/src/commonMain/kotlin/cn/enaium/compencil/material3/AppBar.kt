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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.Stable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.DynamicColorText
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
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.WindowInsets
import cn.enaium.compencil.ui.windowInsetsPadding
import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.AnimationState
import cn.enaium.compencil.animation.DecayAnimationSpec
import cn.enaium.compencil.animation.exponentialDecay
import cn.enaium.compencil.animation.spring
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.ui.NestedScrollConnection
import cn.enaium.compencil.ui.NestedScrollSource
import cn.enaium.compencil.ui.Velocity
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember

/** Colors used by a Material 3 top app bar. */
data class TopAppBarColors(
    val containerColor: Color,
    val scrolledContainerColor: Color,
    val navigationIconContentColor: Color,
    val titleContentColor: Color,
    val actionIconContentColor: Color,
)

/** Defaults for [TopAppBar] colors, insets, and expanded height. */
object TopAppBarDefaults {

    val TopAppBarExpandedHeight: Dp = 64.dp

    val MediumTopAppBarExpandedHeight: Dp = 112.dp

    val LargeTopAppBarExpandedHeight: Dp = 152.dp

    val windowInsets: WindowInsets
        get() = WindowInsets()

    @Composable
    fun topAppBarColors(
        containerColor: Color = MaterialTheme.colorScheme.surface,
        scrolledContainerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        navigationIconContentColor: Color = MaterialTheme.colorScheme.onSurface,
        titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): TopAppBarColors = TopAppBarColors(
        containerColor = containerColor,
        scrolledContainerColor = scrolledContainerColor,
        navigationIconContentColor = navigationIconContentColor,
        titleContentColor = titleContentColor,
        actionIconContentColor = actionIconContentColor,
    )

    @Composable
    fun pinnedScrollBehavior(state: TopAppBarState = rememberTopAppBarState()): TopAppBarScrollBehavior =
        TopAppBarScrollBehaviorImpl(state, isPinned = true)

    @Composable
    fun enterAlwaysScrollBehavior(
        state: TopAppBarState = rememberTopAppBarState(),
        snapAnimationSpec: AnimationSpec = spring(),
        flingAnimationSpec: DecayAnimationSpec = exponentialDecay(),
    ): TopAppBarScrollBehavior = TopAppBarScrollBehaviorImpl(
        state = state,
        isPinned = false,
        snapAnimationSpec = snapAnimationSpec,
        flingAnimationSpec = flingAnimationSpec,
    )

    @Composable
    fun exitUntilCollapsedScrollBehavior(
        state: TopAppBarState = rememberTopAppBarState(),
        snapAnimationSpec: AnimationSpec = spring(),
        flingAnimationSpec: DecayAnimationSpec = exponentialDecay(),
    ): TopAppBarScrollBehavior = TopAppBarScrollBehaviorImpl(
        state = state,
        isPinned = false,
        snapAnimationSpec = snapAnimationSpec,
        flingAnimationSpec = flingAnimationSpec,
        collapse = true,
    )
}

/** Remembers a [TopAppBarState] with the supplied initial offsets. */
@Composable
fun rememberTopAppBarState(
    initialHeightOffsetLimit: Float = -Float.MAX_VALUE,
    initialHeightOffset: Float = 0f,
    initialContentOffset: Float = 0f,
): TopAppBarState = remember {
    TopAppBarState(
        initialHeightOffsetLimit = initialHeightOffsetLimit,
        initialHeightOffset = initialHeightOffset,
        initialContentOffset = initialContentOffset,
    )
}

/** State shared by a [TopAppBarScrollBehavior]. */
class TopAppBarState(
    initialHeightOffsetLimit: Float = -Float.MAX_VALUE,
    initialHeightOffset: Float = 0f,
    initialContentOffset: Float = 0f,
) {
    private val heightOffsetLimitState = mutableStateOf(initialHeightOffsetLimit)
    private val heightOffsetState = mutableStateOf(initialHeightOffset)
    private val contentOffsetState = mutableStateOf(initialContentOffset)

    var heightOffsetLimit: Float
        get() = heightOffsetLimitState.value
        set(value) { heightOffsetLimitState.value = value }

    var heightOffset: Float
        get() = heightOffsetState.value
        set(value) { heightOffsetState.value = value.coerceIn(heightOffsetLimit, 0f) }

    var contentOffset: Float
        get() = contentOffsetState.value
        set(value) { contentOffsetState.value = value.coerceIn(-heightOffsetLimit, 0f) }

    val overlappedFraction: Float
        get() = if (heightOffsetLimit == 0f) 0f else (heightOffset / heightOffsetLimit).coerceIn(0f, 1f)
}

/** Scroll behavior contract for top app bars. */
interface TopAppBarScrollBehavior {
    val state: TopAppBarState
    val isPinned: Boolean
    val snapAnimationSpec: AnimationSpec
    val flingAnimationSpec: DecayAnimationSpec
    val nestedScrollConnection: NestedScrollConnection
}

private class TopAppBarScrollBehaviorImpl(
    override val state: TopAppBarState,
    override val isPinned: Boolean,
    override val snapAnimationSpec: AnimationSpec = spring(),
    override val flingAnimationSpec: DecayAnimationSpec = exponentialDecay(),
    private val collapse: Boolean = false,
) : TopAppBarScrollBehavior {

    override val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.Drag || available.y == 0f) return Offset.Zero
            val previous = state.heightOffset
            val next = (previous + available.y).coerceIn(state.heightOffsetLimit, 0f)
            state.heightOffset = next
            state.contentOffset = next
            return Offset(0f, next - previous)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            val target = when {
                isPinned -> 0f
                collapse -> if (available.y < 0f) state.heightOffsetLimit else 0f
                else -> if (available.y < 0f) state.heightOffsetLimit else 0f
            }
            state.heightOffset = target
            state.contentOffset = target
            return Velocity.Zero
        }
    }
}

@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        navigationIconContentColor = contentColor,
        titleContentColor = contentColor,
    ),
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val resolvedColor = if (scrollBehavior != null && scrollBehavior.state.overlappedFraction > 0f) {
        lerp(colors.containerColor, colors.scrolledContainerColor, scrollBehavior.state.overlappedFraction)
    } else {
        colors.containerColor
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(expandedHeight)
            .background(resolvedColor)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.navigationIconContentColor) {
                navigationIcon?.invoke()
            }
            Box(
                Modifier.weight(1f).padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.titleLarge,
                    LocalContentColor provides colors.titleContentColor,
                    content = title,
                )
            }
            CompositionLocalProvider(LocalContentColor provides colors.actionIconContentColor) {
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
    val selectionState = animateFloatAsState(if (selected) 1f else 0f, ControlMotion)
    val layerState = animatedStateLayerAlpha(source, enabled)
    val inactiveIcon = if (enabled) colors.unselectedIconColor else colors.disabledIconColor
    val activeIcon = if (enabled) colors.selectedIconColor else colors.disabledIconColor
    val inactiveLabel = if (enabled) colors.unselectedTextColor else colors.disabledTextColor
    val activeLabel = if (enabled) colors.selectedTextColor else colors.disabledTextColor
    val labelColor = if (selected) activeLabel else inactiveLabel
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
        DestinationIcon(
            selectionState = selectionState,
            layerState = layerState,
            inactiveIcon = inactiveIcon,
            activeIcon = activeIcon,
            selectedIndicatorColor = colors.selectedIndicatorColor,
            disabledIndicatorColor = colors.disabledIndicatorColor,
            enabled = enabled,
            rail = rail,
            label = label,
            icon = icon,
        )
        if (label != null && (alwaysShowLabel || selected)) {
            Spacer(Modifier.height(4.dp))
            Text(label, color = labelColor, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DestinationIcon(
    selectionState: State<Float>,
    layerState: State<Float>,
    inactiveIcon: Color,
    activeIcon: Color,
    selectedIndicatorColor: Color,
    disabledIndicatorColor: Color,
    enabled: Boolean,
    rail: Boolean,
    label: String?,
    icon: @Composable () -> Unit,
) {
    val selection = selectionState.value.coerceIn(0f, 1f)
    val iconColor = lerp(inactiveIcon, activeIcon, selection)
    val layer = layerState.value.coerceIn(0f, 1f)
    val fill = lerp(
        Color.Transparent,
        if (enabled) selectedIndicatorColor else disabledIndicatorColor,
        selection,
    )
    val indicator = iconColor.withAlpha(layer).compositeOver(fill)
    Box(
        Modifier.background(indicator, DestinationShape).padding(
            horizontal = if (rail) 16.dp else 20.dp,
            vertical = if (rail && label == null) 16.dp else 4.dp,
        ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
    }
}

@Composable
fun TabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TabRowFrame(modifier, content)
}

@Composable
private fun TabRowFrame(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().background(scheme.surface)) {
        Row(Modifier.fillMaxWidth()) {
            content()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant)) {}
    }
}

@Stable
private class TabHolder(text: String?, icon: (@Composable () -> Unit)?) {
    val source = MutableInteractionSource()
    val selectedState = mutableStateOf(false)
    val textState = mutableStateOf(text)
    val iconState = mutableStateOf(icon)
    var textValue: String? = text
    var iconValue: (@Composable () -> Unit)? = icon
    var onClick: () -> Unit = {}
    var enabled: Boolean = true
}

private class TabLabelColor(
    private val selectedState: State<Boolean>,
    private val activeColor: Color,
    private val inactiveColor: Color,
) : State<Color> {
    override val value: Color
        get() = if (selectedState.value) activeColor else inactiveColor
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
    val holder = remember { TabHolder(text, icon) }
    val selectedState = holder.selectedState
    selectedState.value = selected
    if (holder.textValue != text) {
        holder.textValue = text
        holder.textState.value = text
    }
    if (holder.iconValue !== icon) {
        holder.iconValue = icon
        holder.iconState.value = icon
    }
    holder.onClick = onClick
    holder.enabled = enabled
    TabContent(selectedState, holder, modifier, enabled)
}

private val TabGapModifier = Modifier.height(8.dp)

@Composable
private fun TabContent(
    selectedState: MutableState<Boolean>,
    holder: TabHolder,
    modifier: Modifier,
    enabled: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val source = holder.source
    val interaction = remember(enabled, source, holder) {
        Modifier
            .clickable(enabled, source) { holder.onClick() }
            .hoverable(enabled, source)
            .focusable(enabled, source)
    }
    val weighted = remember(modifier) { modifier.weight(1f) }
    val colored = remember(weighted, scheme) {
        weighted.drawBehind {
            val selected = selectedState.value
            val color = when {
                !holder.enabled -> scheme.onSurface.withAlpha(0.38f)
                selected -> scheme.primary
                else -> scheme.onSurfaceVariant
            }
            val layer = directStateLayerAlpha(source, holder.enabled)
            if (layer > 0f) {
                drawRect(Rect(0f, 0f, size.width, size.height), color.withAlpha(layer))
            }
        }
    }
    val tabModifier = remember(colored, interaction) {
        colored.then(interaction).padding(vertical = 10.dp)
    }
    val indicatorModifier = remember(selectedState, scheme.primary) {
        Modifier.width(24.dp).height(2.dp).drawBehind {
            if (selectedState.value) {
                drawRect(Rect(0f, 0f, size.width, size.height), scheme.primary)
            }
        }
    }
    Column(
        tabModifier,
        horizontalAlignment = Alignment.Center,
    ) {
        TabLabel(selectedState, holder, enabled, scheme)
        Spacer(TabGapModifier)
        Spacer(indicatorModifier)
    }
}

@Composable
private fun TabLabel(
    selectedState: State<Boolean>,
    holder: TabHolder,
    enabled: Boolean,
    scheme: cn.enaium.compencil.material3.ColorScheme,
) {
    val text = holder.textState.value
    val icon = holder.iconState.value
    val active = enabled && holder.enabled
    if (icon == null) {
        if (text != null) {
            val activeColor = if (active) scheme.primary else scheme.onSurface.withAlpha(0.38f)
            val inactiveColor = if (active) scheme.onSurfaceVariant else scheme.onSurface.withAlpha(0.38f)
            val colorState = remember(selectedState, activeColor, inactiveColor) {
                TabLabelColor(selectedState, activeColor, inactiveColor)
            }
            DynamicColorText(text, colorState, style = MaterialTheme.typography.titleSmall)
        }
        return
    }
    val selected = selectedState.value
    val color = when {
        !active -> scheme.onSurface.withAlpha(0.38f)
        selected -> scheme.primary
        else -> scheme.onSurfaceVariant
    }
    CompositionLocalProvider(LocalContentColor provides color) {
        icon.invoke()
        if (text != null) {
            Spacer(Modifier.height(4.dp))
            Text(text, color = color, style = MaterialTheme.typography.titleSmall)
        }
    }
}
