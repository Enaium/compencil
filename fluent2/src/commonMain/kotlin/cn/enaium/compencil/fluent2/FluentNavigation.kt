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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DrawerWidth = 320.dp

private enum class ChevronDirection {
    Right,
    Down,
}

/**
 * Draws a two-line Fluent chevron on a 20dp grid, rotated [rotation] degrees
 * clockwise around the glyph centre.
 */
@Composable
private fun ChevronGlyph(
    rotation: Float,
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
    direction: ChevronDirection = ChevronDirection.Right,
) {
    Canvas(modifier) {
        val scale = size.width / 20f
        val radians = rotation.toDouble() * PI / 180.0
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        fun point(x: Float, y: Float): Offset {
            val dx = x - 10f
            val dy = y - 10f
            return Offset((10f + dx * cosine - dy * sine) * scale, (10f + dx * sine + dy * cosine) * scale)
        }
        fun chevron(first: Offset, middle: Offset, last: Offset) {
            drawLine(first, middle, color, 1.5f * scale)
            drawLine(middle, last, color, 1.5f * scale)
        }
        when (direction) {
            ChevronDirection.Right -> chevron(point(8f, 5f), point(12f, 10f), point(8f, 15f))
            ChevronDirection.Down -> chevron(point(5f, 8f), point(10f, 13f), point(15f, 8f))
        }
    }
}

// ---------------------------------------------------------------------------
// Accordion
// ---------------------------------------------------------------------------

private class AccordionItemContext(
    val expanded: State<Boolean>,
    val enabled: State<Boolean>,
    val toggle: () -> Unit,
)

private val LocalAccordionItem = staticCompositionLocalOf<AccordionItemContext?> { null }

/**
 * A vertical stack of [AccordionItem]s.
 *
 * Each item owns its expanded state unless the controlled [AccordionItem]
 * overload is used. Several items may stay open at the same time.
 */
@Composable
fun Accordion(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), content = { content() })
}

/**
 * A Fluent 2 accordion item with an uncontrolled expanded state.
 *
 * [AccordionHeader] toggles the item and [AccordionPanel] renders its content
 * only while the item is open.
 */
@Composable
fun AccordionItem(
    modifier: Modifier = Modifier,
    defaultExpanded: Boolean = false,
    enabled: Boolean = true,
    onExpandedChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val expanded = remember { mutableStateOf(defaultExpanded) }
    AccordionItemSurface(
        modifier = modifier,
        expanded = expanded.value,
        enabled = enabled,
        onToggle = {
            val next = !expanded.value
            expanded.value = next
            onExpandedChange(next)
        },
        content = content,
    )
}

/**
 * A Fluent 2 accordion item whose expanded state is owned by the caller.
 */
@Composable
fun AccordionItem(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    AccordionItemSurface(
        modifier = modifier,
        expanded = expanded,
        enabled = enabled,
        onToggle = { onExpandedChange(!expanded) },
        content = content,
    )
}

@Composable
private fun AccordionItemSurface(
    modifier: Modifier,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val latestToggle = rememberUpdatedState(onToggle)
    val expandedState = remember { mutableStateOf(expanded) }
    expandedState.value = expanded
    val enabledState = remember { mutableStateOf(enabled) }
    enabledState.value = enabled
    val context = remember { AccordionItemContext(expandedState, enabledState) { latestToggle.value() } }
    Column(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalAccordionItem provides context) {
            content()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(FluentTheme.colors.neutralStroke2)) {}
    }
}

/**
 * A 44dp Fluent accordion header that toggles its enclosing [AccordionItem].
 *
 * A leading 20dp chevron points right while collapsed and rotates down while
 * the item is expanded.
 */
@Composable
fun AccordionHeader(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val item = LocalAccordionItem.current
    val expanded = item?.expanded?.value ?: false
    val enabled = item?.enabled?.value ?: true
    val interactive = enabled && item != null
    val source = remember { MutableInteractionSource() }
    val focus = animatedFocus(source, interactive)
    val rotation = animateFloatAsState(if (expanded) 90f else 0f, ControlMotion).value
    val foreground = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val background = animateColorAsState(
        when {
            !interactive -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            source.isHovered.value -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(background, shape)
            .let { base ->
                if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .clickable(interactive, source) { item?.toggle?.invoke() }
            .hoverable(interactive, source)
            .focusable(interactive, source)
            .semantics {
                role = SemanticsRole.Button
                disabled = !enabled
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            }
            .padding(start = 10.dp, end = 12.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        ChevronGlyph(rotation, foreground)
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), foreground)
        }
        CompositionLocalProvider(
            LocalContentColor provides foreground,
            LocalTextStyle provides typography.body1,
        ) {
            content()
        }
    }
}

/** A [AccordionHeader] with a plain body1 label. */
@Composable
fun AccordionHeader(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    AccordionHeader(modifier, icon) {
        Text(text)
    }
}

/**
 * The collapsible body of an [AccordionItem].
 *
 * The panel composes nothing once its item settles collapsed, animates its
 * height while opening and closing, uses 12dp horizontal margins, and adds
 * 12dp of bottom padding before the item divider.
 */
@Composable
fun AccordionPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val item = LocalAccordionItem.current
    val panel: @Composable () -> Unit = {
        val colors = FluentTheme.colors
        Column(modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            CompositionLocalProvider(
                LocalContentColor provides colors.neutralForeground1,
                LocalTextStyle provides FluentTheme.typography.body1,
                content = content,
            )
        }
    }
    if (item == null) {
        panel()
    } else {
        FluentDisclosure(expanded = item.expanded.value) { panel() }
    }
}

// ---------------------------------------------------------------------------
// Breadcrumb
// ---------------------------------------------------------------------------

/**
 * A 32dp Fluent breadcrumb trail. Place [BreadcrumbItem]s and
 * [BreadcrumbDivider]s inside.
 */
@Composable
fun Breadcrumb(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier.height(32.dp), verticalAlignment = Alignment.Center, content = { content() })
}

/** A horizontal breadcrumb segment that vertically centres its content. */
@Composable
fun BreadcrumbItem(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier.height(32.dp), verticalAlignment = Alignment.Center, content = { content() })
}

/**
 * A Fluent breadcrumb link.
 *
 * Links use body1 at neutralForeground2; hovering switches the label to the
 * brand foreground on a neutral hover layer. [current] renders the active page
 * at neutralForeground1 with body1Strong and without interaction.
 */
@Composable
fun BreadcrumbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    current: Boolean = false,
    icon: ImageVector? = null,
) {
    BreadcrumbButton(onClick, modifier, current, icon) {
        Text(text)
    }
}

/** A [BreadcrumbButton] with custom content. */
@Composable
fun BreadcrumbButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    current: Boolean = false,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val source = remember { MutableInteractionSource() }
    val interactive = !current
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val focus = animatedFocus(source, interactive)
    val hovered = interactive && source.isHovered.value
    val pressed = interactive && source.isPressed.value
    val background = animateColorAsState(
        when {
            pressed -> colors.neutralBackgroundPressed
            hovered -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val foreground = animateColorAsState(
        when {
            current -> colors.neutralForeground1
            pressed -> colors.brandBackgroundPressed
            hovered -> colors.brandForeground
            else -> colors.neutralForeground2
        },
        ControlMotion,
    ).value
    Row(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(background, shape)
            .let { base ->
                if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .clickable(interactive, source, onClick = onClick)
            .hoverable(interactive, source)
            .focusable(interactive, source)
            .padding(horizontal = 6.dp)
            .semantics {
                role = SemanticsRole.Link
                selected = current
                disabled = current
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), foreground)
        }
        CompositionLocalProvider(
            LocalContentColor provides foreground,
            LocalTextStyle provides if (current) typography.body1Strong else typography.body1,
            content = content,
        )
    }
}

/** A 12dp chevron separating two breadcrumb items. */
@Composable
fun BreadcrumbDivider(modifier: Modifier = Modifier) {
    val color = FluentTheme.colors.neutralForeground3
    Canvas(modifier.size(12.dp)) {
        val scale = size.width / 12f
        fun point(x: Float, y: Float) = Offset(x * scale, y * scale)
        drawLine(point(4f, 2.5f), point(8f, 6f), color, 1.4f * scale)
        drawLine(point(8f, 6f), point(4f, 9.5f), color, 1.4f * scale)
    }
}

// ---------------------------------------------------------------------------
// Tabs
// ---------------------------------------------------------------------------

/** A horizontal Fluent tab strip. */
@Composable
fun TabList(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier, horizontalArrangement = HorizontalArrangement.Start) { content() }
}

/**
 * A Fluent 2 tab. The selected tab uses a body1Strong label at
 * neutralForeground1 and a 2dp brand indicator along its bottom edge.
 */
@Composable
fun Tab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Tab(selected, onClick, modifier, enabled, icon) {
        Text(text)
    }
}

/** A [Tab] with custom content. */
@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val isSelected = selected
    val focus = animatedFocus(source, enabled)
    val indicator = animateFloatAsState(if (selected) 1f else 0f, ControlMotion)
    val hovered = enabled && source.isHovered.value
    val background = animateColorAsState(
        when {
            !enabled -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            hovered -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    )
    val foreground = animateColorAsState(
        when {
            !enabled -> colors.neutralForegroundDisabled
            selected -> colors.neutralForeground1
            hovered -> colors.neutralForeground1
            else -> colors.neutralForeground2
        },
        ControlMotion,
    )
    Box(
        modifier
            .height(32.dp)
            .clip(shape)
            .drawWithContent {
                val outline = shape.createOutline(size, layoutDirection, density)
                val fill = background.value
                when (outline) {
                    is Outline.RoundedRectangle -> drawRoundRect(outline.rect, outline.cornerRadius, fill)
                    is Outline.Rectangle -> drawRect(outline.rect, fill)
                    is Outline.Arbitrary -> drawPath(outline.path, fill)
                }
                drawContent()
                val progress = indicator.value.coerceIn(0f, 1f)
                if (selected || progress > 0f) {
                    val horizontalPadding = with(density) { 8.dp.toPx() }
                    val indicatorWidth = with(density) { 32.dp.toPx() }
                        .coerceAtMost((size.width - horizontalPadding * 2f).coerceAtLeast(0f))
                    if (indicatorWidth > 0f) {
                        val indicatorHeight = with(density) { 2.dp.toPx() }
                        val left = (size.width - indicatorWidth) * 0.5f
                        val top = size.height - indicatorHeight
                        drawRoundRect(
                            Rect(left, top, left + indicatorWidth, size.height),
                            with(density) { 1.dp.toPx() },
                            colors.brandBackground.withAlpha(progress),
                        )
                    }
                }
                if (focus > 0f) {
                    val width = with(density) { 2.dp.toPx() }
                    val color = colors.strokeFocus.withAlpha(focus)
                    when (outline) {
                        is Outline.RoundedRectangle -> drawBorder(outline.rect, outline.cornerRadius, color, width)
                        is Outline.Rectangle -> drawBorder(outline.rect, CornerRadius.Zero, color, width)
                        is Outline.Arbitrary -> drawPath(outline.path, color, Stroke(width = width))
                    }
                }
            }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .semantics {
                role = SemanticsRole.Tab
                this.selected = isSelected
                disabled = !enabled
            },
    ) {
        Row(
            Modifier.fillMaxHeight().padding(horizontal = 8.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                AnimatedContentColor(foreground) {
                    Icon(icon, null, Modifier.size(20.dp))
                }
            }
            CompositionLocalProvider(
                LocalTextStyle provides if (selected) typography.body1Strong else typography.body1,
            ) {
                AnimatedContentColor(foreground, content)
            }
        }
    }
}

@Composable
private fun AnimatedContentColor(color: State<Color>, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides color.value, content = content)
}

// ---------------------------------------------------------------------------
// Toolbar
// ---------------------------------------------------------------------------

/** A 40dp Fluent toolbar with 4dp gaps between its actions. */
@Composable
fun Toolbar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().height(40.dp).padding(horizontal = 4.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Center,
        content = { content() },
    )
}

/** A subtle 32dp toolbar button. */
@Composable
fun ToolbarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    label: String? = null,
) {
    ToolbarAction(onClick, modifier, enabled, checked = false, toggleable = false, iconOnly = icon != null && label == null,
        label = label) {
        if (icon != null) Icon(icon, null, Modifier.size(20.dp))
        if (label != null) Text(label)
    }
}

/** A [ToolbarButton] with custom content. */
@Composable
fun ToolbarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    ToolbarAction(onClick, modifier, enabled, checked = false, toggleable = false, label = null, content = content)
}

/**
 * A subtle toolbar toggle button. The checked state uses a selected neutral
 * background and neutralForeground1 content.
 */
@Composable
fun ToolbarToggleButton(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    label: String? = null,
) {
    ToolbarAction(onClick, modifier, enabled, checked = checked, toggleable = true, iconOnly = icon != null && label == null,
        label = label) {
        if (icon != null) Icon(icon, null, Modifier.size(20.dp))
        if (label != null) Text(label)
    }
}

/** A [ToolbarToggleButton] with custom content. */
@Composable
fun ToolbarToggleButton(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    ToolbarAction(onClick, modifier, enabled, checked = checked, toggleable = true, label = null, content = content)
}

/** A 1dp by 20dp divider between toolbar action groups. */
@Composable
fun ToolbarDivider(modifier: Modifier = Modifier) {
    Box(modifier.width(1.dp).height(20.dp).background(FluentTheme.colors.neutralStroke2)) {}
}

@Composable
private fun ToolbarAction(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    checked: Boolean,
    toggleable: Boolean,
    iconOnly: Boolean = false,
    label: String?,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val accessibilityLabel = label
    val isChecked = checked
    val focus = animatedFocus(source, enabled)
    val background = animateColorAsState(
        when {
            !enabled -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            source.isHovered.value -> colors.neutralBackgroundHover
            checked -> colors.neutralBackgroundSelected
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val foreground = animateColorAsState(
        when {
            !enabled -> colors.neutralForegroundDisabled
            checked || source.isHovered.value || source.isPressed.value -> colors.neutralForeground1
            else -> colors.neutralForeground2
        },
        ControlMotion,
    ).value
    Row(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(background, shape)
            .let { base ->
                if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = if (iconOnly) 6.dp else 8.dp)
            .semantics {
                role = SemanticsRole.Button
                this.label = accessibilityLabel
                disabled = !enabled
                if (toggleable) {
                    this.checked = isChecked
                    toggleableState = isChecked
                }
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides foreground,
            LocalTextStyle provides FluentTheme.typography.body1,
            content = content,
        )
    }
}

// ---------------------------------------------------------------------------
// Drawer and navigation
// ---------------------------------------------------------------------------

/**
 * A full-height Fluent overlay drawer on the leading edge.
 *
 * The 320dp panel is a window-level modal [Popup] drawn over a 40% (light) or
 * 50% (dark) black scrim. Clicking the scrim or pressing Escape calls
 * [onDismissRequest]; the modal also traps focus and restores the previous
 * focus when it leaves the composition. Opening slides the panel in from the
 * leading edge; closing animates it out before removing it from composition.
 */
@Composable
fun OverlayDrawer(
    open: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { AnimatableFloat(if (open) 1f else 0f) }
    val present = remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        if (open) {
            present.value = true
            progress.animateTo(1f, FluentEnterMotion)
        } else if (present.value) {
            progress.animateTo(0f, FluentExitMotion)
            present.value = false
        }
    }
    if (!present.value && !open) return
    val colors = FluentTheme.colors
    val value = progress.value.value.coerceIn(0f, 1f)
    val baseScrim = if (colors.isLight) 0.4f else 0.5f
    val slidePx = with(LocalDensity.current) { (DrawerWidth * (1f - value)).toPx() }
    val positionProvider = PopupPositionProvider { _, window, direction, popup ->
        IntOffset(
            x = if (direction.isRtl) window.width - popup.width + slidePx.roundToIntCompat()
            else -slidePx.roundToIntCompat(),
            y = 0,
        )
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            scrimAlpha = baseScrim * value,
            scrimColor = Color.Black,
        ),
    ) {
        DrawerSurface(modifier, colors.neutralBackground1, content = content)
    }
}

/**
 * A Fluent navigation drawer that participates in layout instead of
 * overlaying content. It is 320dp wide, fills the available height, and uses
 * neutralBackground2 to distinguish it from the page canvas.
 */
@Composable
fun InlineDrawer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    DrawerSurface(modifier, FluentTheme.colors.neutralBackground2, content = content)
}

@Composable
private fun DrawerSurface(
    modifier: Modifier,
    background: Color,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    Column(modifier.width(DrawerWidth).fillMaxHeight().background(background)) {
        CompositionLocalProvider(
            LocalContentColor provides colors.neutralForeground1,
            LocalTextStyle provides FluentTheme.typography.body1,
            content = content,
        )
    }
}

/** A 44dp drawer header with a body1Strong title. */
@Composable
fun DrawerHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    Row(
        modifier.fillMaxWidth().height(44.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colors.neutralForeground1,
            LocalTextStyle provides FluentTheme.typography.body1Strong,
            content = content,
        )
    }
}

/** A [DrawerHeader] with a body1Strong title. */
@Composable
fun DrawerHeader(title: String, modifier: Modifier = Modifier) {
    DrawerHeader(modifier) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The scrollable body of a drawer.
 *
 * Apply this directly inside the drawer content column: it claims the
 * remaining height and scrolls when the navigation list is taller than the
 * viewport.
 */
@Composable
fun DrawerBody(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = VerticalArrangement.Top,
        content = { content() },
    )
}

/** A vertical Fluent navigation list. */
@Composable
fun Nav(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = VerticalArrangement.spacedBy(2.dp),
        content = { content() },
    )
}

/**
 * A 36dp Fluent navigation item (32dp in compact density) with a 4dp corner
 * radius, 20dp icon, and a 3dp brand indicator when selected.
 */
@Composable
fun NavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val height = if (FluentTheme.density == FluentDensity.Compact) 32.dp else 36.dp
    val isSelected = selected
    val focus = animatedFocus(source, enabled)
    val indicator = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    val background = animateColorAsState(
        when {
            !enabled -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            selected -> colors.neutralBackgroundSelected
            source.isHovered.value -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val foreground = animateColorAsState(
        when {
            !enabled -> colors.neutralForegroundDisabled
            selected -> colors.neutralForeground1
            source.isHovered.value -> colors.neutralForeground1
            else -> colors.neutralForeground2
        },
        ControlMotion,
    ).value
    val iconTint = animateColorAsState(
        when {
            !enabled -> colors.neutralForegroundDisabled
            selected -> colors.brandForeground
            source.isHovered.value -> colors.neutralForeground1
            else -> colors.neutralForeground2
        },
        ControlMotion,
    ).value
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(background, shape)
            .let { base ->
                if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(end = 8.dp)
            .semantics {
                role = SemanticsRole.Link
                this.selected = isSelected
                disabled = !enabled
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.width(3.dp).height(20.dp)
                .background(colors.brandBackground.withAlpha(indicator), RoundedCornerShape(1.5.dp)),
        ) {}
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), iconTint)
        }
        CompositionLocalProvider(
            LocalContentColor provides foreground,
            LocalTextStyle provides if (selected) typography.body1Strong else typography.body1,
        ) {
            Text(label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * A collapsible Fluent navigation category.
 *
 * The header matches [NavItem] metrics. A trailing 20dp chevron points down
 * while collapsed and rotates to point up while expanded. [content] is
 * indented beneath the header and reveals or collapses with height animation.
 */
@Composable
fun NavCategory(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val height = if (FluentTheme.density == FluentDensity.Compact) 32.dp else 36.dp
    val focus = animatedFocus(source, enabled)
    val rotation = animateFloatAsState(if (expanded) 180f else 0f, ControlMotion).value
    val background = animateColorAsState(
        when {
            !enabled -> Color.Transparent
            source.isPressed.value -> colors.neutralBackgroundPressed
            source.isHovered.value -> colors.neutralBackgroundHover
            else -> Color.Transparent
        },
        ControlMotion,
    ).value
    val foreground = animateColorAsState(
        when {
            !enabled -> colors.neutralForegroundDisabled
            source.isHovered.value -> colors.neutralForeground1
            else -> colors.neutralForeground2
        },
        ControlMotion,
    ).value
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(background, shape)
                .let { base ->
                    if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
                }
                .clickable(enabled, source) { onExpandedChange(!expanded) }
                .hoverable(enabled, source)
                .focusable(enabled, source)
                .padding(end = 8.dp)
                .semantics {
                    role = SemanticsRole.Button
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                    disabled = !enabled
                },
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Spacer(Modifier.width(3.dp))
            if (icon != null) {
                Icon(icon, null, Modifier.size(20.dp), foreground)
            }
            CompositionLocalProvider(
                LocalContentColor provides foreground,
                LocalTextStyle provides FluentTheme.typography.body1,
            ) {
                Text(label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ChevronGlyph(rotation, foreground, direction = ChevronDirection.Down)
        }
        FluentDisclosure(expanded = expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 26.dp),
                verticalArrangement = VerticalArrangement.spacedBy(2.dp),
                content = { content() },
            )
        }
    }
}
