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

import cn.enaium.compencil.animation.rememberRepeatingPhase
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PopupLayout
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawArc
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.textFieldContainer
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.PI
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Field
// ---------------------------------------------------------------------------

enum class FluentValidationState {
    None,
    Error,
    Warning,
    Success,
}

/**
 * A vertical form field: label, control, then hint and validation message.
 */
@Composable
fun Field(
    label: String? = null,
    hint: String? = null,
    validationMessage: String? = null,
    validationState: FluentValidationState = FluentValidationState.None,
    required: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    Column(modifier) {
        if (label != null) {
            Row(
                Modifier.padding(bottom = 2.dp),
                horizontalArrangement = HorizontalArrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Text(label, style = typography.body1, color = colors.neutralForeground1)
                if (required) {
                    Text("*", style = typography.body1, color = colors.fieldErrorForeground)
                }
            }
        }
        content()
        if (hint != null) {
            Text(
                hint,
                Modifier.padding(top = 2.dp),
                style = typography.caption1,
                color = colors.neutralForeground3,
            )
        }
        if (validationMessage != null) {
            val ink = when (validationState) {
                FluentValidationState.Error -> colors.fieldErrorForeground
                FluentValidationState.Warning -> colors.statusWarningForeground
                FluentValidationState.Success -> colors.statusSuccessForeground
                FluentValidationState.None -> colors.neutralForeground3
            }
            Row(
                Modifier.padding(top = 2.dp),
                horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.TopStart,
            ) {
                when (validationState) {
                    FluentValidationState.Error -> StatusIcon(
                        FluentMessageBarIntent.Error, ink, colors.neutralBackground1,
                        Modifier.padding(top = 2.dp).size(12.dp),
                    )
                    FluentValidationState.Warning -> StatusIcon(
                        FluentMessageBarIntent.Warning, ink, colors.neutralBackground1,
                        Modifier.padding(top = 2.dp).size(12.dp),
                    )
                    FluentValidationState.Success -> StatusIcon(
                        FluentMessageBarIntent.Success, ink, colors.neutralBackground1,
                        Modifier.padding(top = 2.dp).size(12.dp),
                    )
                    FluentValidationState.None -> Unit
                }
                Text(validationMessage, style = typography.caption1, color = ink)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// RadioGroup
// ---------------------------------------------------------------------------

/** The item slot of a [RadioGroup]. */
interface RadioGroupScope {

    @Composable
    fun Radio(
        value: String,
        label: String? = null,
        enabled: Boolean = true,
        modifier: Modifier = Modifier,
    )
}

private class RadioGroupContext(
    val value: String?,
    val onValueChange: (String) -> Unit,
)

private val LocalRadioGroupContext = compositionLocalOf<RadioGroupContext?> { null }

private object DefaultRadioGroupScope : RadioGroupScope {

    @Composable
    override fun Radio(value: String, label: String?, enabled: Boolean, modifier: Modifier) {
        val context = LocalRadioGroupContext.current
        if (context == null) {
            RadioButton(selected = false, onClick = null, modifier = modifier, enabled = false, label = label)
            return
        }
        RadioButton(
            selected = context.value == value,
            onClick = { context.onValueChange(value) },
            modifier = modifier,
            enabled = enabled,
            label = label,
        )
    }
}

/**
 * A vertical single-selection group whose items are declared through [RadioGroupScope.Radio].
 */
@Composable
fun RadioGroup(
    value: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    content: @Composable RadioGroupScope.() -> Unit,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    Column(modifier, verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        if (label != null) {
            Text(label, style = typography.body1, color = colors.neutralForeground1)
        }
        CompositionLocalProvider(LocalRadioGroupContext provides RadioGroupContext(value, onValueChange)) {
            DefaultRadioGroupScope.content()
        }
    }
}

// ---------------------------------------------------------------------------
// Dropdown
// ---------------------------------------------------------------------------

@Composable
fun Dropdown(
    selectedOptions: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select an option",
    multiselect: Boolean = false,
    enabled: Boolean = true,
    options: List<String>,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val radii = FluentTheme.radii
    val compact = FluentTheme.density == FluentDensity.Compact
    val height = if (compact) 24.dp else 32.dp
    val shape = RoundedCornerShape(radii.small)
    val source = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val open = remember { mutableStateOf(false) }
    val selection = remember { mutableStateOf(selectedOptions) }
    val liveOptions = remember { mutableStateOf(options) }
    val host = cn.enaium.compencil.ui.LocalPopupHost.current
    val publication = remember { PopupPublication() }
    SideEffect {
        selection.value = selectedOptions
        liveOptions.value = options
    }

    val text = if (selection.value.isEmpty()) placeholder else selection.value.joinToString(", ")
    val textColor = when {
        !enabled -> colors.neutralForegroundDisabled
        selection.value.isEmpty() -> colors.neutralForeground3
        else -> colors.neutralForeground1
    }
    val background = when {
        !enabled -> Color.Transparent
        source.isPressed.value -> colors.neutralBackgroundPressed
        source.isHovered.value -> colors.neutralBackgroundHover
        else -> colors.neutralBackground1
    }
    val stroke = when {
        !enabled -> colors.neutralStrokeDisabled
        source.isFocused.value -> colors.strokeFocus
        source.isHovered.value -> colors.neutralStrokeAccessible
        else -> colors.neutralStroke1
    }

    fun choose(option: String) {
        val next = if (multiselect) {
            if (option in selection.value) selection.value - option else selection.value + option
        } else {
            listOf(option)
        }
        selection.value = next
        onSelectionChange(next)
        if (!multiselect) open.value = false
    }

    LaunchedEffect(open.value, host) {
        if (host == null) return@LaunchedEffect
        if (open.value) {
            host.show {
                DropdownPopup(
                    anchor = anchor.value,
                    minWidth = anchor.value.width,
                    onDismiss = { open.value = false },
                ) {
                    DropdownOptions(liveOptions.value, selection.value) { choose(it) }
                }
            }
            publication.published = true
        } else if (publication.published) {
            host.dismiss()
            publication.published = false
        }
    }
    DisposableEffect(host) {
        onDispose {
            if (publication.published) host?.dismiss()
        }
    }

    Column(modifier) {
        if (label != null) {
            Text(
                label,
                Modifier.padding(bottom = 2.dp),
                style = typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .onPlaced { anchor.value = it }
                .clip(shape)
                .background(background, shape)
                .border(1.dp, stroke, shape)
                .clickable(enabled, source) { open.value = !open.value }
                .hoverable(enabled, source)
                .focusable(enabled, source)
                .padding(start = 13.dp, end = 8.dp)
                .semantics {
                    role = SemanticsRole.Button
                    if (label != null) this.label = label
                    stateDescription = text
                    disabled = !enabled
                },
            verticalAlignment = Alignment.Center,
        ) {
            Text(
                text,
                Modifier.weight(1f),
                style = typography.body1,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Chevron(
                expanded = open.value,
                color = if (enabled) colors.neutralForeground3 else colors.neutralForegroundDisabled,
            )
        }
        if (host == null && open.value) {
            Box(Modifier.padding(top = 4.dp)) {
                DropdownSurface(minWidth = 0f) {
                    DropdownOptions(liveOptions.value, selection.value) { choose(it) }
                }
            }
        }
    }
}

private class PopupPublication {
    var published: Boolean = false
}

@Composable
private fun DropdownPopup(anchor: Rect, minWidth: Float, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().modal(onDismiss)) {
        PopupLayout(anchor = anchor, gap = 4.dp) {
            DropdownSurface(minWidth) { content() }
        }
    }
}

@Composable
private fun DropdownSurface(minWidth: Float, content: @Composable () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val minimum = minWidth.roundToIntCompat()
    Layout(
        Modifier
            .shadow(8.dp, shape, colors.shadow)
            .background(colors.neutralBackground1, shape)
            .clip(shape),
        MeasurePolicy { scope, children, constraints ->
            // Overlay menus match the trigger width; the inline fallback gets a readable width.
            val fallback = with(scope.density) { 280.dp.roundToPx() }
            val maximum = with(scope.density) { 360.dp.roundToPx() }
            val desired = (if (minimum > 0) minimum else fallback)
                .coerceAtLeast(0)
                .coerceAtMost(maximum)
                .coerceAtMost(constraints.maxWidth)
                .coerceAtLeast(constraints.minWidth)
            val child = children.single().measure(
                Constraints(desired, desired, 0, constraints.maxHeight),
            )
            scope.layout(child.width, child.height) { originX, originY ->
                child.place(originX, originY)
            }
        },
    ) {
        Column(Modifier.padding(4.dp).semantics { role = SemanticsRole.Menu }) {
            content()
        }
    }
}

@Composable
private fun DropdownOptions(
    options: List<String>,
    selected: List<String>,
    onChoose: (String) -> Unit,
) {
    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
        options.forEach { option ->
            Option(
                text = option,
                selected = option in selected,
                onClick = { onChoose(option) },
            )
        }
    }
}

/**
 * A 32dp option row used by dropdowns, comboboxes and suggester lists.
 */
@Composable
fun Option(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    disabled: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val background = when {
        disabled -> Color.Transparent
        source.isPressed.value -> colors.neutralBackgroundPressed
        source.isHovered.value || source.isFocused.value -> colors.neutralBackgroundHover
        else -> Color.Transparent
    }
    val foreground = when {
        disabled -> colors.neutralForegroundDisabled
        selected -> colors.neutralForeground1
        else -> colors.neutralForeground2
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(shape)
            .background(background, shape)
            .clickable(!disabled, source, onClick = onClick)
            .hoverable(!disabled, source)
            .focusable(!disabled, source)
            .padding(start = 6.dp, end = 8.dp)
            .semantics {
                role = SemanticsRole.MenuItem
                this.label = text
                this.selected = selected
                this.disabled = disabled
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Center,
    ) {
        if (leading != null) {
            CompositionLocalProvider(LocalContentColor provides foreground, content = leading)
        }
        Box(Modifier.width(12.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(Icons.Check, null, Modifier.size(12.dp), tint = colors.brandForeground)
            }
        }
        Text(
            text,
            Modifier.weight(1f),
            style = FluentTheme.typography.body1,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Chevron(expanded: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(12.dp)) {
        val unit = size.width / 12f
        if (expanded) {
            drawLine(Offset(2f * unit, 8f * unit), Offset(6f * unit, 4f * unit), color, unit)
            drawLine(Offset(6f * unit, 4f * unit), Offset(10f * unit, 8f * unit), color, unit)
        } else {
            drawLine(Offset(2f * unit, 4f * unit), Offset(6f * unit, 8f * unit), color, unit)
            drawLine(Offset(6f * unit, 8f * unit), Offset(10f * unit, 4f * unit), color, unit)
        }
    }
}

// ---------------------------------------------------------------------------
// Combobox
// ---------------------------------------------------------------------------

@Composable
fun Combobox(
    value: String,
    onValueChange: (String) -> Unit,
    options: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    label: String? = null,
    onOptionSelected: ((String) -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val radii = FluentTheme.radii
    val compact = FluentTheme.density == FluentDensity.Compact
    val height = if (compact) 24.dp else 32.dp
    val shape = RoundedCornerShape(radii.small)
    val source = remember { MutableInteractionSource() }
    val chevronSource = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val open = remember { mutableStateOf(false) }
    val liveOptions = remember { mutableStateOf(options) }
    val host = cn.enaium.compencil.ui.LocalPopupHost.current
    val publication = remember { PopupPublication() }
    SideEffect { liveOptions.value = options }

    val focused = source.isFocused.value
    val borderColor = if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled
    val foreground = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled

    fun select(option: String) {
        onValueChange(option)
        onOptionSelected?.invoke(option)
        open.value = false
    }

    LaunchedEffect(open.value, host) {
        if (host == null) return@LaunchedEffect
        if (open.value) {
            host.show {
                DropdownPopup(
                    anchor = anchor.value,
                    minWidth = anchor.value.width,
                    onDismiss = { open.value = false },
                ) {
                    val query = value.trim()
                    val visible = if (query.isEmpty()) liveOptions.value
                    else liveOptions.value.filter { it.contains(query, ignoreCase = true) }
                    if (visible.isEmpty()) {
                        Text(
                            "No options",
                            Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            style = FluentTheme.typography.caption1,
                            color = FluentTheme.colors.neutralForeground3,
                        )
                    } else {
                        DropdownOptions(visible, listOf(value)) { select(it) }
                    }
                }
            }
            publication.published = true
        } else if (publication.published) {
            host.dismiss()
            publication.published = false
        }
    }
    DisposableEffect(host) {
        onDispose {
            if (publication.published) host?.dismiss()
        }
    }

    Column(modifier) {
        if (label != null) {
            Text(
                label,
                Modifier.padding(bottom = 2.dp),
                style = typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .onPlaced { anchor.value = it }
                .textFieldContainer()
                .clip(shape)
                .background(if (enabled) colors.neutralBackground1 else Color.Transparent, shape),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .border(1.dp, borderColor, shape)
                    .padding(start = 13.dp, end = 4.dp),
                verticalAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            this.label = label
                            disabled = !enabled
                        }
                        .padding(vertical = if (compact) 2.dp else 6.dp),
                    enabled = enabled,
                    textStyle = typography.body1,
                    singleLine = true,
                    interactionSource = source,
                    cursorColor = colors.brandBackground,
                    textColor = foreground,
                    placeholder = placeholder.takeIf { it.isNotEmpty() },
                )
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(radii.small))
                        .background(
                            if (enabled && chevronSource.isHovered.value) colors.neutralBackgroundHover
                            else Color.Transparent,
                            RoundedCornerShape(radii.small),
                        )
                        .clickable(enabled, chevronSource) { open.value = !open.value }
                        .hoverable(enabled, chevronSource)
                        .focusable(enabled, chevronSource)
                        .semantics {
                            role = SemanticsRole.Button
                            this.label = "Show options"
                            disabled = !enabled
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Chevron(
                        expanded = open.value,
                        color = if (enabled) colors.neutralForeground3 else colors.neutralForegroundDisabled,
                    )
                }
            }
            if (enabled) {
                Spacer(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(if (focused) 2.dp else 1.dp)
                        .background(if (focused) colors.brandForeground else colors.neutralStrokeAccessible),
                )
            }
        }
        if (host == null && open.value) {
            Box(Modifier.padding(top = 4.dp)) {
                DropdownSurface(minWidth = 0f) {
                    val query = value.trim()
                    val visible = if (query.isEmpty()) liveOptions.value
                    else liveOptions.value.filter { it.contains(query, ignoreCase = true) }
                    DropdownOptions(visible, listOf(value)) { select(it) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// SpinButton
// ---------------------------------------------------------------------------

/**
 * A 32dp numeric input with stacked increment and decrement chevrons.
 */
@Composable
fun SpinButton(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = Int.MIN_VALUE,
    max: Int = Int.MAX_VALUE,
    step: Int = 1,
    enabled: Boolean = true,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val compact = FluentTheme.density == FluentDensity.Compact
    val height = if (compact) 24.dp else 32.dp
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val stroke = if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled
    val canIncrease = enabled && value < max
    val canDecrease = enabled && value > min

    fun update(delta: Int) {
        val next = (value.toLong() + delta.toLong())
            .coerceIn(min.toLong(), max.toLong())
            .toInt()
        if (next != value) onValueChange(next)
    }

    Column(modifier) {
        if (label != null) {
            Text(
                label,
                Modifier.padding(bottom = 2.dp),
                style = typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
            )
        }
        Row(
            Modifier
                .width(120.dp)
                .height(height)
                .clip(shape)
                .background(if (enabled) colors.neutralBackground1 else Color.Transparent, shape)
                .border(1.dp, stroke, shape)
                .semantics {
                    stateDescription = value.toString()
                    if (label != null) this.label = label
                    disabled = !enabled
                },
            verticalAlignment = Alignment.Center,
        ) {
            Text(
                value.toString(),
                Modifier.weight(1f).padding(start = 10.dp, end = 4.dp),
                style = typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(Modifier.width(24.dp)) {
                SpinArrow(up = true, enabled = canIncrease, height = height / 2f) { update(step) }
                SpinArrow(up = false, enabled = canDecrease, height = height / 2f) { update(-step) }
            }
        }
    }
}

@Composable
private fun SpinArrow(up: Boolean, enabled: Boolean, height: Dp, onClick: () -> Unit) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(2.dp)
    Box(
        Modifier
            .size(24.dp, height)
            .clip(shape)
            .background(
                if (enabled && source.isHovered.value) colors.neutralBackgroundHover else Color.Transparent,
                shape,
            )
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .semantics {
                role = SemanticsRole.Button
                label = if (up) "Increase value" else "Decrease value"
                disabled = !enabled
            },
        contentAlignment = Alignment.Center,
    ) {
        val ink = if (enabled) colors.neutralForeground2 else colors.neutralForegroundDisabled
        Canvas(Modifier.size(12.dp)) {
            val unit = size.width / 12f
            if (up) {
                drawLine(Offset(3f * unit, 8f * unit), Offset(6f * unit, 5f * unit), ink, unit)
                drawLine(Offset(6f * unit, 5f * unit), Offset(9f * unit, 8f * unit), ink, unit)
            } else {
                drawLine(Offset(3f * unit, 4f * unit), Offset(6f * unit, 7f * unit), ink, unit)
                drawLine(Offset(6f * unit, 7f * unit), Offset(9f * unit, 4f * unit), ink, unit)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Rating
// ---------------------------------------------------------------------------

@Composable
fun Rating(
    value: Int,
    onValueChange: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    max: Int = 5,
    enabled: Boolean = true,
    label: String? = null,
) {
    val colors = FluentTheme.colors
    val interactive = enabled && onValueChange != null
    Column(modifier) {
        if (label != null) {
            Text(
                label,
                Modifier.padding(bottom = 2.dp),
                style = FluentTheme.typography.body1,
                color = if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
            )
        }
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(2.dp), verticalAlignment = Alignment.Center) {
            for (index in 1..max.coerceAtLeast(0)) {
                val filled = index <= value
                val source = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .let { base ->
                            if (interactive) {
                                base
                                    .clickable(true, source) { onValueChange?.invoke(index) }
                                    .hoverable(true, source)
                                    .focusable(true, source)
                            } else {
                                base
                            }
                        }
                        .semantics {
                            role = SemanticsRole.RadioButton
                            this.label = "$index of $max"
                            selected = filled
                            disabled = !enabled
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (filled) {
                        Icon(
                            Icons.Star,
                            null,
                            Modifier.size(20.dp),
                            tint = if (enabled) colors.brandForeground else colors.neutralForegroundDisabled,
                        )
                    } else {
                        StarOutline(
                            if (enabled) colors.neutralStroke1 else colors.neutralStrokeDisabled,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarOutline(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val unit = size.width / 24f
        val points = listOf(
            12f to 3f,
            15f to 9f,
            21f to 10f,
            17f to 14.5f,
            18f to 21f,
            12f to 18f,
            6f to 21f,
            7f to 14.5f,
            3f to 10f,
            9f to 9f,
        )
        val width = with(density) { 1.dp.toPx() }
        for (index in points.indices) {
            val (x1, y1) = points[index]
            val (x2, y2) = points[(index + 1) % points.size]
            drawLine(
                Offset(x1 * unit, y1 * unit),
                Offset(x2 * unit, y2 * unit),
                color,
                width,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Skeleton
// ---------------------------------------------------------------------------

enum class SkeletonShape {
    Rectangle,
    Circle,
    Line,
}

enum class SkeletonAnimation {
    Wave,
    Pulse,
    None,
}

private val LocalSkeletonAnimation = compositionLocalOf<SkeletonAnimation?> { null }

/**
 * Applies a skeleton animation to every [SkeletonItem] in [content].
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    animation: SkeletonAnimation = SkeletonAnimation.Wave,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSkeletonAnimation provides animation) {
        Column(modifier) {
            content()
        }
    }
}

/**
 * A single skeleton placeholder. Circle items use [size] as their diameter;
 * rectangles use [width] and [height]; lines are 8dp tall and fill the width.
 */
@Composable
fun SkeletonItem(
    shape: SkeletonShape = SkeletonShape.Rectangle,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    animation: SkeletonAnimation = LocalSkeletonAnimation.current ?: SkeletonAnimation.Wave,
    width: Dp? = null,
    height: Dp? = null,
) {
    val colors = FluentTheme.colors
    val circle = shape == SkeletonShape.Circle
    val shapeRadius = RoundedCornerShape(4.dp)
    val containerShape = if (circle) CircleShape else shapeRadius
    val sized = when (shape) {
        SkeletonShape.Circle -> modifier.size(size)
        SkeletonShape.Rectangle -> modifier.size(width ?: 48.dp, height ?: 16.dp)
        SkeletonShape.Line -> modifier
            .let { if (width != null) it.width(width) else it.fillMaxWidth() }
            .height(8.dp)
    }
    val phase = when (animation) {
        SkeletonAnimation.Wave -> rememberRepeatingPhase(1500).value
        SkeletonAnimation.Pulse -> rememberRepeatingPhase(2000).value
        SkeletonAnimation.None -> 0f
    }
    Box(sized.clip(containerShape)) {
        Canvas(Modifier.fillMaxSize()) {
            val width = this.size.width
            val height = this.size.height
            val radius = if (circle) height / 2f else with(density) { 4.dp.toPx() }
            val rect = Rect(0f, 0f, width, height)
            val base = colors.neutralBackground3
            val highlight = colors.neutralBackground1
            when (animation) {
                SkeletonAnimation.None -> drawRoundRect(rect, radius, base)
                SkeletonAnimation.Pulse -> {
                    val t = ((sin(phase * 2f * PI.toFloat()) + 1f) / 2f) * 0.6f
                    drawRoundRect(rect, radius, lerp(base, highlight, t))
                }
                SkeletonAnimation.Wave -> {
                    drawRoundRect(rect, radius, base)
                    val band = width * 0.5f
                    val left = -band + (width + band) * phase
                    drawRoundRect(
                        Rect(left, 0f, left + band, height),
                        radius,
                        highlight,
                        0.6f,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Link
// ---------------------------------------------------------------------------

@Composable
fun Link(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inline: Boolean = false,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered = source.isHovered.value
    val focused = source.isFocused.value
    val style = FluentTheme.typography.body1.copy(
        decoration = if (hovered || focused) cn.enaium.compencil.graphics.text.TextDecoration.Underline
        else cn.enaium.compencil.graphics.text.TextDecoration.None,
    )
    val color = when {
        !enabled -> colors.neutralForegroundDisabled
        hovered -> colors.brandBackgroundHover
        else -> colors.brandForeground
    }
    val shape = RoundedCornerShape(2.dp)
    Row(
        modifier
            .clip(shape)
            .let { if (focused && enabled) it.border(2.dp, colors.strokeFocus, shape) else it }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .semantics {
                role = SemanticsRole.Link
                label = text
                this.disabled = !enabled
            },
        verticalAlignment = Alignment.Center,
    ) {
        Text(text, style = style, color = color, maxLines = if (inline) Int.MAX_VALUE else 1)
    }
}

// ---------------------------------------------------------------------------
// AvatarGroup
// ---------------------------------------------------------------------------

/**
 * Overlaps 32dp avatars by 8dp and replaces items beyond [max] with a +N bubble.
 * The slot is expected to render 32dp avatars.
 */
@Composable
fun AvatarGroup(
    modifier: Modifier = Modifier,
    max: Int = 4,
    avatars: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val limit = max.coerceAtLeast(1)
    val total = remember { mutableStateOf(0) }
    val size = 32.dp
    val ringSize = 36.dp
    val stride = 24.dp
    val overflow = total.value > limit

    Layout(
        modifier,
        MeasurePolicy { scope, children, constraints ->
            val ringCount = limit + 1
            val avatarEnd = (children.size - ringCount - if (overflow) 1 else 0).coerceAtLeast(0)
            if (total.value != avatarEnd) total.value = avatarEnd
            val visible = if (avatarEnd > limit) limit + 1 else avatarEnd
            val sizePx = with(scope.density) { size.roundToPx() }
            val ringPx = with(scope.density) { ringSize.roundToPx() }
            val stridePx = with(scope.density) { stride.roundToPx() }
            val measured = children.mapIndexed { index, child ->
                when {
                    index < avatarEnd -> child.measure(Constraints.fixed(sizePx, sizePx))
                    overflow && index == avatarEnd -> child.measure(Constraints.fixed(sizePx, sizePx))
                    else -> child.measure(Constraints.fixed(ringPx, ringPx))
                }
            }
            val width = if (visible == 0) 0 else stridePx * (visible - 1) + sizePx
            scope.layout(width, if (visible == 0) 0 else sizePx) { originX, originY ->
                for (index in 0 until avatarEnd.coerceAtMost(limit)) {
                    measured[index].place(originX + index * stridePx, originY)
                }
                if (overflow) {
                    measured.getOrNull(avatarEnd)?.place(originX + limit * stridePx, originY)
                }
                val ringStart = avatarEnd + if (overflow) 1 else 0
                val inset = (ringPx - sizePx) / 2
                for (index in 0 until visible) {
                    val ring = measured.getOrNull(ringStart + index) ?: continue
                    ring.place(originX + index * stridePx - inset, originY - inset)
                }
            }
        },
    ) {
        avatars()
        if (overflow) {
            Box(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(colors.neutralBackground3, CircleShape)
                    .semantics {
                        label = "+${total.value - limit} more"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "+${total.value - limit}",
                    style = FluentTheme.typography.caption1,
                    color = colors.neutralForeground2,
                )
            }
        }
        repeat(limit + 1) { index ->
            Canvas(Modifier.size(ringSize)) {
                val visible = total.value.coerceAtMost(limit + 1)
                if (index < visible) {
                    drawArc(0f, 360f, colors.neutralBackground1, with(density) { 2.dp.toPx() })
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Tag and TagGroup
// ---------------------------------------------------------------------------

@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    dismissible: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    disabled: Boolean = false,
) {
    val colors = FluentTheme.colors
    val compact = FluentTheme.density == FluentDensity.Compact
    val height = if (compact) 20.dp else 24.dp
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val dismissSource = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(height)
            .clip(shape)
            .background(if (disabled) colors.neutralBackgroundDisabled else colors.neutralBackground2, shape)
            .border(1.dp, if (disabled) colors.neutralStrokeDisabled else colors.neutralStroke1, shape)
            .padding(start = 8.dp, end = if (dismissible) 4.dp else 8.dp)
            .semantics {
                label = text
                this.disabled = disabled
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = FluentTheme.typography.caption1,
            color = if (disabled) colors.neutralForegroundDisabled else colors.neutralForeground1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (dismissible) {
            val dismissShape = RoundedCornerShape(2.dp)
            Box(
                Modifier
                    .size(16.dp)
                    .clip(dismissShape)
                    .background(
                        if (!disabled && dismissSource.isHovered.value) colors.neutralBackgroundHover
                        else Color.Transparent,
                        dismissShape,
                    )
                    .clickable(!disabled, dismissSource) { onDismiss?.invoke() }
                    .hoverable(!disabled, dismissSource)
                    .focusable(!disabled, dismissSource)
                    .semantics {
                        role = SemanticsRole.Button
                        label = "Remove $text"
                        this.disabled = disabled
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Close,
                    null,
                    Modifier.size(12.dp),
                    tint = if (disabled) colors.neutralForegroundDisabled else colors.neutralForeground2,
                )
            }
        }
    }
}

@Composable
fun TagGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier,
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        verticalArrangement = VerticalArrangement.spacedBy(4.dp),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// SwatchPicker
// ---------------------------------------------------------------------------

@Composable
fun SwatchPicker(
    colors: List<Color>,
    selected: Color,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Center,
    ) {
        colors.forEach { color ->
            val isSelected = color == selected
            val source = remember { MutableInteractionSource() }
            val shape = CircleShape
            Box(
                Modifier
                    .size(24.dp)
                    .clip(shape)
                    .border(
                        2.dp,
                        if (isSelected) {
                            FluentTheme.colors.strokeFocus
                        } else {
                            FluentTheme.colors.neutralBackground1
                        },
                        shape,
                    )
                    .padding(2.dp)
                    .clickable(true, source) { onSelect(color) }
                    .hoverable(true, source)
                    .focusable(true, source)
                    .semantics {
                        role = SemanticsRole.RadioButton
                        contentDescription = color.hexLabel()
                        label = color.hexLabel()
                        checked = isSelected
                        this.selected = isSelected
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(color, CircleShape)
                        .border(1.dp, FluentTheme.colors.neutralStroke1, CircleShape),
                ) {}
            }
        }
    }
}

private fun Color.hexLabel(): String {
    val r = red.toString(16).padStart(2, '0')
    val g = green.toString(16).padStart(2, '0')
    val b = blue.toString(16).padStart(2, '0')
    return "#$r$g$b".uppercase()
}
