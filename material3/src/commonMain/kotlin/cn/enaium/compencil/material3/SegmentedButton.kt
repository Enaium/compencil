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
import cn.enaium.compencil.foundation.Icon as MaterialIcon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Stable
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.DynamicContentColor
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.semanticsDynamic
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.widthIn

private val SegmentedButtonHeight = 40.dp
private val SegmentedButtonMinWidth = 48.dp
private val SegmentedButtonCorner = CornerSize.Absolute(20.dp)
private val SegmentedButtonZeroCorner = CornerSize.Absolute(0.dp)
private val SegmentedButtonOverlap = 1.dp
private val SingleSegmentShape = RoundedCornerShape(
    SegmentedButtonCorner,
    SegmentedButtonCorner,
    SegmentedButtonCorner,
    SegmentedButtonCorner,
)
private val SegmentStartShape = RoundedCornerShape(
    SegmentedButtonCorner,
    SegmentedButtonZeroCorner,
    SegmentedButtonZeroCorner,
    SegmentedButtonCorner,
)
private val SegmentEndShape = RoundedCornerShape(
    SegmentedButtonZeroCorner,
    SegmentedButtonCorner,
    SegmentedButtonCorner,
    SegmentedButtonZeroCorner,
)
private val SegmentMiddleShape = RoundedCornerShape(
    SegmentedButtonZeroCorner,
    SegmentedButtonZeroCorner,
    SegmentedButtonZeroCorner,
    SegmentedButtonZeroCorner,
)

/** Set by [MultiChoiceSegmentedButtonRow] so its buttons render a check icon. */
private val LocalMultiSelectSegmentedRow = staticCompositionLocalOf { false }

/** Colors used by [SegmentedButton]. */
data class SegmentedButtonColors(
    val unselectedContainerColor: Color,
    val unselectedContentColor: Color,
    val selectedContainerColor: Color,
    val selectedContentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
    val borderColor: Color,
    val disabledBorderColor: Color,
) {

    fun containerColor(enabled: Boolean, selected: Boolean): Color = when {
        !enabled -> disabledContainerColor
        selected -> selectedContainerColor
        else -> unselectedContainerColor
    }

    fun contentColor(enabled: Boolean, selected: Boolean): Color = when {
        !enabled -> disabledContentColor
        selected -> selectedContentColor
        else -> unselectedContentColor
    }
}

/** Defaults for segmented buttons and their rows. */
internal val ColorScheme.resolvedSegmentedButtonColors: SegmentedButtonColors
    get() = cachedSegmentedButtonColors ?: SegmentedButtonColors(
        unselectedContainerColor = Color.Transparent,
        unselectedContentColor = onSurface,
        selectedContainerColor = secondaryContainer,
        selectedContentColor = onSecondaryContainer,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = onSurface.withAlpha(0.38f),
        borderColor = outline,
        disabledBorderColor = onSurface.withAlpha(0.12f),
    ).also { cachedSegmentedButtonColors = it }

object SegmentedButtonDefaults {

    /** The 40dp container height. */
    val MinHeight: Dp = SegmentedButtonHeight

    /** The 48dp minimum container width. */
    val MinWidth: Dp = SegmentedButtonMinWidth

    @Composable
    fun colors(
        unselectedContainerColor: Color = Color.Transparent,
        unselectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        selectedContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        borderColor: Color = MaterialTheme.colorScheme.outline,
        disabledBorderColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
    ): SegmentedButtonColors = SegmentedButtonColors(
        unselectedContainerColor = unselectedContainerColor,
        unselectedContentColor = unselectedContentColor,
        selectedContainerColor = selectedContainerColor,
        selectedContentColor = selectedContentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
        borderColor = borderColor,
        disabledBorderColor = disabledBorderColor,
    )

    fun borderStroke(color: Color): BorderStroke = BorderStroke(1.dp, color)

    /**
     * The shape of the segment at [index] in a row of [count] segments.
     *
     * Only the row's outer corners are rounded (20dp); interior corners are
     * square (0dp), so adjacent segments form one continuous container.
     */
    fun itemShape(index: Int, count: Int): Shape {
        if (count <= 1) return SingleSegmentShape
        val start = index.coerceIn(0, count - 1)
        return when (start) {
            0 -> SegmentStartShape
            count - 1 -> SegmentEndShape
            else -> SegmentMiddleShape
        }
    }

    /** An 18dp check icon shown for a selected multi-choice segment. */
    @Composable
    fun Icon(selected: Boolean, modifier: Modifier = Modifier) {
        val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
        if (position > 0f) {
            Box(
                modifier.alpha(position).scale(0.7f + 0.3f * position),
                contentAlignment = Alignment.Center,
            ) {
                MaterialIcon(
                    Icons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp * position),
                )
            }
        }
    }
}

/** A row of mutually exclusive segmented buttons. */
@Composable
fun SingleChoiceSegmentedButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMultiSelectSegmentedRow provides false) {
        Layout(modifier.fillMaxWidth(), SegmentedButtonRowPolicy) {
            content()
        }
    }
}

/** A row of independently toggleable segmented buttons. */
@Composable
fun MultiChoiceSegmentedButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMultiSelectSegmentedRow provides true) {
        Layout(modifier.fillMaxWidth(), SegmentedButtonRowPolicy) {
            content()
        }
    }
}

/**
 * A Material 3 segmented button.
 *
 * The container is 40dp high with a 1dp outline, a secondary container fill
 * when selected, and only the shape's outer corners rounded. Pass
 * [SegmentedButtonDefaults.itemShape] for the position in the row.
 *
 * Inside [MultiChoiceSegmentedButtonRow] a selected segment prepends an 18dp
 * check icon; use [SegmentedButtonDefaults.Icon] to place one manually in
 * single-choice rows.
 */
@Composable
fun SegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val selection = remember { SegmentedSelection() }
    selection.state.value = selected
    selection.plain = selected
    SegmentedButtonContent(selection, onClick, shape, modifier, enabled, content)
}

private class SegmentedSemanticsHolder {
    var multiSelect = false
    var enabled = true
}

@Stable
private class SegmentedSelection {
    val state = mutableStateOf(false)
    var plain: Boolean = false
    var compositionColor: Boolean = false
}

private class SegmentedContentColorState(
    private val selection: SegmentedSelection,
    private val colors: SegmentedButtonColors,
    private val enabled: Boolean,
) : State<Color> {
    override val value: Color
        get() = colors.contentColor(enabled, selection.state.value)
}

private val SegmentedButtonPadding = Modifier.padding(horizontal = 12.dp)

@Composable
private fun SegmentedButtonContent(
    selection: SegmentedSelection,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = LocalColorScheme.current.resolvedSegmentedButtonColors
    val source = remember { MutableInteractionSource() }
    val multiSelect = LocalMultiSelectSegmentedRow.current
    val holder = remember { SegmentedSemanticsHolder() }
    holder.multiSelect = multiSelect
    holder.enabled = enabled
    val semantics = remember {
        Modifier.semanticsDynamic {
            val selected = selection.state.value
            SemanticsProperties(
                role = if (holder.multiSelect) SemanticsRole.Checkbox else SemanticsRole.RadioButton,
                checked = if (holder.multiSelect) selected else null,
                selected = if (holder.multiSelect) null else selected,
                disabled = !holder.enabled,
            )
        }
    }
    val interaction = remember(enabled, source, onClick) {
        Modifier
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
    }
    val geometry = remember(modifier, shape, enabled) {
        modifier
            .height(SegmentedButtonHeight)
            .widthIn(min = SegmentedButtonMinWidth)
            .clip(shape)
    }
    val visual = remember(geometry, colors, enabled) {
        geometry.drawBehind {
            val selected = selection.state.value
            val outline = if (enabled) colors.borderColor else colors.disabledBorderColor
            val container = colors.containerColor(enabled, selected)
            val contentColor = colors.contentColor(enabled, selected)
            val layer = directStateLayerAlpha(source, enabled)
            val fill = if (layer > 0f) contentColor.withAlpha(layer).compositeOver(container) else container
            val borderWidth = with(density) { 1.dp.toPx() }
            when (val resolved = shape.createOutline(size, layoutDirection, density)) {
                is cn.enaium.compencil.graphics.Outline.RoundedRectangle -> {
                    drawRoundRect(resolved.rect, resolved.cornerRadius, fill)
                    drawBorder(resolved.rect, resolved.cornerRadius, outline, borderWidth)
                }
                is cn.enaium.compencil.graphics.Outline.Rectangle -> {
                    drawRect(resolved.rect, fill)
                    drawBorder(resolved.rect, cn.enaium.compencil.geometry.CornerRadius.Zero, outline, borderWidth)
                }
                is cn.enaium.compencil.graphics.Outline.Arbitrary -> {
                    drawPath(resolved.path, fill)
                    drawPath(resolved.path, outline, stroke = cn.enaium.compencil.graphics.Stroke(width = borderWidth))
                }
            }
        }
    }
    val base = remember(visual, interaction, semantics)  { visual.then(interaction).then(semantics) }
    val baseModifier = remember(base) { base.then(SegmentedButtonPadding) }
    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.labelLarge) {
        Box(
            baseModifier,
            contentAlignment = Alignment.Center,
        ) {
            SegmentedButtonFrame(selection, colors, enabled, multiSelect, content)
        }
    }
}

@Composable
private fun SegmentedButtonFrame(
    selection: SegmentedSelection,
    colors: SegmentedButtonColors,
    enabled: Boolean,
    multiSelect: Boolean,
    content: @Composable () -> Unit,
) {
    if (multiSelect) {
        Row(
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Center,
        ) {
            MultiSelectCheck(selection.state)
            SegmentedButtonLabel(selection, colors, enabled, content)
        }
        return
    }
    Row(verticalAlignment = Alignment.Center) {
        SegmentedButtonLabel(selection, colors, enabled, content)
    }
}

@Composable
private fun MultiSelectCheck(selectedState: State<Boolean>) {
    val selected = selectedState.value
    if (!selected) return
    Box(
        Modifier.scale(1f),
        contentAlignment = Alignment.Center,
    ) {
        MaterialIcon(
            Icons.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SegmentedButtonLabel(
    selection: SegmentedSelection,
    colors: SegmentedButtonColors,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val colorState = remember(selection, colors, enabled) {
        SegmentedContentColorState(selection, colors, enabled)
    }
    val color = if (selection.compositionColor) {
        colors.contentColor(enabled, selection.state.value)
    } else {
        colors.contentColor(enabled, selection.plain)
    }
    DynamicContentColor(colorState, color, content) {
        selection.compositionColor = true
        selection.state.value
    }
}

private val SegmentedButtonRowPolicy = MeasurePolicy { scope, children, constraints ->
    val count = children.size
    if (count == 0) {
        scope.layout(constraints.constrainWidth(constraints.minWidth), constraints.constrainHeight(0)) { _, _ -> }
    } else {
        val overlap = with(scope.density) { SegmentedButtonOverlap.roundToPx() }
        val bounded = constraints.maxWidth != Int.MAX_VALUE
        val widthPerSegment = if (bounded) {
            ((constraints.maxWidth + overlap * (count - 1)) / count).coerceAtLeast(0)
        } else {
            children.maxOf { it.measure(Constraints()).width }
        }
        val placeables = children.map { child ->
            child.measure(
                Constraints(
                    widthPerSegment,
                    widthPerSegment,
                    constraints.minHeight,
                    constraints.maxHeight,
                ),
            )
        }
        val totalWidth = widthPerSegment * count - overlap * (count - 1)
        val width = constraints.constrainWidth(totalWidth.coerceAtLeast(0))
        val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: 0)
        scope.layout(width, height) { originX, originY ->
            placeables.forEachIndexed { index, placeable ->
                val fromStart = index * (widthPerSegment - overlap)
                val x = if (scope.layoutDirection.isRtl) width - fromStart - placeable.width else fromStart
                placeable.place(originX + x, originY)
            }
        }
    }
}
