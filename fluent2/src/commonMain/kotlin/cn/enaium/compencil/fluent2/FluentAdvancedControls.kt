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

import cn.enaium.compencil.animation.AnimatedVisibility
import cn.enaium.compencil.animation.EnterTransition
import cn.enaium.compencil.animation.ExitTransition
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalPopupHost
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PopupLayout
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.rotate
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.widthIn

/**
 * A Fluent 2 tag picker. Selected values are rendered as dismissible tags in a
 * 32dp trigger, and the option list opens in a PopupHost surface. Callers in a
 * plain test tree without [cn.enaium.compencil.ui.PopupHost] get an inline list.
 */
@Composable
fun TagPicker(
    selectedOptions: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    options: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "Select tags",
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val source = remember { MutableInteractionSource() }
    val open = remember { mutableStateOf(false) }
    val selected = remember { mutableStateOf(selectedOptions) }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val host = LocalPopupHost.current
    val density = LocalDensity.current
    val popupWidth = with(density) { anchor.value.width.toDp() }.coerceIn(180.dp, 360.dp)
    val published = remember { mutableStateOf(false) }
    val labelColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val containerColor = animateColorAsState(
        if (enabled) colors.neutralBackground1 else Color.Transparent,
        ControlMotion,
    ).value
    val strokeColor = animateColorAsState(
        when {
            !enabled -> colors.neutralStrokeDisabled
            source.isFocused.value -> colors.strokeFocus
            else -> colors.neutralStroke1
        },
        ControlMotion,
    ).value
    val chevronColor = animateColorAsState(
        if (enabled) colors.neutralForeground3 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val placeholderColor = animateColorAsState(
        if (enabled) colors.neutralForeground3 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val chevronRotation = animateFloatAsState(if (open.value) 180f else 0f, ControlMotion).value.coerceIn(0f, 180f)
    SideEffect { selected.value = selectedOptions }
    fun toggle(option: String) {
        val next = if (option in selected.value) selected.value - option else selected.value + option
        selected.value = next
        onSelectionChange(next)
        open.value = false
    }
    LaunchedEffect(open.value, host, anchor.value, popupWidth) {
        if (host == null) return@LaunchedEffect
        if (!open.value) {
            if (published.value) {
                host.dismiss()
                published.value = false
            }
            return@LaunchedEffect
        }
        host.show {
            Box(Modifier.fillMaxSize().modal { open.value = false }) {
                PopupLayout(anchor = anchor.value, gap = 4.dp) {
                    FluentAppear(scaleFrom = 0.96f, offsetFromY = 4.dp) {
                        MenuPopover(Modifier.width(popupWidth)) {
                            MenuList {
                                if (options.isEmpty()) {
                                    Text("No options", Modifier.padding(8.dp), color = colors.neutralForeground3,
                                        style = typography.body1)
                                } else for (option in options) {
                                    Option(option, option in selected.value, { toggle(option) })
                                }
                            }
                        }
                    }
                }
            }
        }
        published.value = true
    }
    DisposableEffect(host) {
        onDispose { if (published.value) host?.dismiss() }
    }
    Column(modifier) {
        if (label != null) Text(label, Modifier.padding(bottom = 2.dp), style = typography.body1, color = labelColor)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 32.dp).onPlaced { anchor.value = it }
                .background(containerColor, shape)
                .border(1.dp, strokeColor, shape)
                .clickable(enabled, source) { open.value = !open.value }
                .hoverable(enabled, source).focusable(enabled, source)
                .semantics {
                    role = cn.enaium.compencil.ui.SemanticsRole.Button
                    this.label = label ?: placeholder
                    stateDescription = selected.value.joinToString(", ")
                    this.disabled = !enabled
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        ) {
            FlowRow(Modifier.weight(1f), horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                if (selected.value.isEmpty()) {
                    Text(placeholder, style = typography.body1, color = placeholderColor)
                } else for (tag in selected.value) {
                    Tag(tag, dismissible = true, onDismiss = { toggle(tag) })
                }
            }
            Canvas(Modifier.size(12.dp).rotate(chevronRotation)) {
                val unit = size.width / 12f
                drawLine(Offset(2f * unit, 4f * unit), Offset(6f * unit, 8f * unit), chevronColor, unit)
                drawLine(Offset(6f * unit, 8f * unit), Offset(10f * unit, 4f * unit), chevronColor, unit)
            }
        }
        if (host == null) {
            AnimatedVisibility(
                visible = open.value,
                enter = EnterTransition(FluentEnterMotion, initialOffsetY = 4.dp, initialScale = 0.96f),
                exit = ExitTransition(FluentExitMotion, targetScale = 0.96f),
            ) {
                Box(Modifier.padding(top = 4.dp).widthIn(min = 180.dp, max = 360.dp)) {
                    MenuPopover { MenuList { for (option in options) Option(option, option in selected.value, { toggle(option) }) } }
                }
            }
        }
    }
}

/** A single-select Fluent select built on the shared [Dropdown]. */
@Composable
fun Select(
    options: List<String>,
    selectedOption: String?,
    onSelectionChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select an option",
    label: String? = null,
    enabled: Boolean = true,
    width: Dp = 240.dp,
) {
    Box(modifier.width(width)) {
        Dropdown(
            selectedOptions = listOfNotNull(selectedOption),
            onSelectionChange = { next -> next.firstOrNull()?.let(onSelectionChange) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = placeholder,
            multiselect = false,
            enabled = enabled,
            options = options,
            label = label,
        )
    }
}

/** A 20dp information trigger that shows a Fluent tooltip on hover or focus. */
@Composable
fun InfoButton(info: String, modifier: Modifier = Modifier) {
    Tooltip(info) {
        Box(
            modifier.size(20.dp).semantics { label = info; role = cn.enaium.compencil.ui.SemanticsRole.Button },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(14.dp).clip(RoundedCornerShape(50)).border(1.dp, FluentTheme.colors.neutralForeground2,
                RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Text("i", style = FluentTheme.typography.caption1, color = FluentTheme.colors.neutralForeground2)
            }
        }
    }
}

/** One item registered with [Overflow]. */
class OverflowItem internal constructor(val key: Any, val content: @Composable () -> Unit)

/** Registration scope for [Overflow]. */
class OverflowScope internal constructor() {
    internal val items = ArrayList<OverflowItem>()

    fun item(key: Any, content: @Composable () -> Unit) {
        items += OverflowItem(key, content)
    }
}

/**
 * A compact row that shows the first [maxVisible] items and a menu with the
 * remaining items. The row uses 4dp gaps and a 32dp overflow trigger.
 */
@Composable
fun Overflow(
    modifier: Modifier = Modifier,
    maxVisible: Int = 3,
    content: OverflowScope.() -> Unit,
) {
    val scope = remember { OverflowScope() }
    scope.items.clear()
    scope.content()
    val visible = scope.items.take(maxVisible.coerceAtLeast(0))
    val remaining = scope.items.drop(maxVisible.coerceAtLeast(0))
    val open = remember { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp), verticalAlignment = Alignment.Center) {
        for (item in visible) Box(Modifier) { item.content() }
        if (remaining.isNotEmpty()) {
            MenuButton(
                open = open.value,
                onOpenChange = { open.value = it },
                content = {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(FluentTheme.radii.small))
                        .background(FluentTheme.colors.neutralBackground1),
                        Alignment.Center) { Icon(Icons.MoreVert, "More", Modifier.size(16.dp)) }
                },
                menuContent = {
                    for (item in remaining) {
                        MenuItem(onClick = { open.value = false }) {
                            Text(item.key.toString())
                            Box(Modifier) { item.content() }
                        }
                    }
                },
            )
        }
    }
}

/** A Fluent color picker row. [SwatchPicker] is the v9-compatible swatch grid. */
@Composable
fun ColorPicker(
    colors: List<Color>,
    selected: Color,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier,
) = SwatchPicker(colors, selected, onSelect, modifier)
