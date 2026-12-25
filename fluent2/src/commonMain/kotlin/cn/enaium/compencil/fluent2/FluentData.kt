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
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.key as composeKey
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Table
// ---------------------------------------------------------------------------

/**
 * A Fluent 2 table root.
 *
 * Rows are 44dp high, use [TableHeader] and [TableBody] for the two sections,
 * and divide each row with a 1dp [FluentColorScheme.neutralStroke2] line.
 * Columns are sized by [Modifier.weight] on the cells so header and body cells
 * stay aligned when the table is resized.
 */
@Composable
fun Table(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(FluentTheme.colors.neutralBackground2)
            .semantics { role = SemanticsRole.Table },
    ) {
        content()
    }
}

/** The header section of a [Table]. */
@Composable
fun TableHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        content()
    }
}

/** The body section of a [Table]. */
@Composable
fun TableBody(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        content()
    }
}

/**
 * A 44dp Fluent table row with a bottom divider.
 *
 * [selected] paints the row with [FluentColorScheme.neutralBackgroundSelected];
 * hovering paints it with [FluentColorScheme.neutralBackgroundHover]. Pass
 * [onClick] to make the whole row interactive, otherwise it only tracks hover
 * and selection state.
 */
@Composable
fun TableRow(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered = source.isHovered.value
    val pressed = source.isPressed.value
    val background = when {
        !enabled -> Color.Transparent
        selected && pressed -> colors.neutralBackgroundPressed
        selected -> colors.neutralBackgroundSelected
        pressed -> colors.neutralBackgroundPressed
        hovered -> colors.neutralBackgroundHover
        else -> Color.Transparent
    }
    val fill = animateColorAsState(background, ControlMotion).value
    val click = onClick
    val interactive = click != null
    var rowModifier = modifier
        .fillMaxWidth()
        .background(fill)
        .hoverable(enabled, source)
    if (interactive) {
        rowModifier = rowModifier
            .clickable(enabled, source, onClick = click)
            .focusable(enabled, source)
    }
    Column(
        rowModifier.semantics {
            role = SemanticsRole.Row
            this.selected = selected
            disabled = !enabled
        },
    ) {
        Row(
            Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.Center,
            content = { content() },
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.neutralStroke2)) {}
    }
}

/**
 * A 44dp table cell with 8dp vertical and 16dp horizontal padding.
 * Use [Modifier.weight] to make the column flexible.
 */
@Composable
fun TableCell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { role = SemanticsRole.Cell },
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

/** The direction shown by a sortable [TableHeaderCell]. */
enum class FluentTableSortDirection {
    Ascending,
    Descending,
}

/**
 * A sortable Fluent table header cell.
 *
 * Supplying [onSort] makes the whole cell clickable and renders the two-chevron
 * sort indicator. [sortDirection] selects which chevron is emphasized; `null`
 * renders both chevrons in the muted color.
 */
@Composable
fun TableHeaderCell(
    modifier: Modifier = Modifier,
    sortDirection: FluentTableSortDirection? = null,
    onSort: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val sortable = onSort != null
    val background = when {
        !sortable -> Color.Transparent
        source.isPressed.value -> colors.neutralBackgroundPressed
        source.isHovered.value -> colors.neutralBackgroundHover
        else -> Color.Transparent
    }
    val fill = animateColorAsState(background, ControlMotion).value
    val click = onSort
    var cellModifier = modifier
        .heightIn(min = 44.dp)
        .background(fill)
        .semantics {
            role = SemanticsRole.ColumnHeader
            stateDescription = when (sortDirection) {
                FluentTableSortDirection.Ascending -> "Sorted ascending"
                FluentTableSortDirection.Descending -> "Sorted descending"
                null -> null
            }
        }
    if (click != null) {
        cellModifier = cellModifier
            .clickable(interactionSource = source, onClick = click)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source)
    }
    Box(
        cellModifier.padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                CompositionLocalProvider(
                    LocalTextStyle provides FluentTheme.typography.body1Strong,
                    content = content,
                )
            }
            if (sortable || sortDirection != null) {
                SortIndicator(sortDirection)
            }
        }
    }
}

/** A [TableHeaderCell] with a plain text label. */
@Composable
fun TableHeaderCell(
    text: String,
    modifier: Modifier = Modifier,
    sortDirection: FluentTableSortDirection? = null,
    onSort: (() -> Unit)? = null,
) {
    TableHeaderCell(modifier, sortDirection, onSort) {
        Text(
            text,
            style = FluentTheme.typography.body1Strong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SortIndicator(direction: FluentTableSortDirection?) {
    val colors = FluentTheme.colors
    val inactive = colors.neutralForeground3
    val active = colors.neutralForeground1
    val upColor = animateColorAsState(
        if (direction == FluentTableSortDirection.Ascending) active else inactive,
        ControlMotion,
    ).value
    val downColor = animateColorAsState(
        if (direction == FluentTableSortDirection.Descending) active else inactive,
        ControlMotion,
    ).value
    Canvas(Modifier.size(16.dp)) {
        val unit = size.width / 16f
        val stroke = 1.5f * unit
        fun chevron(up: Boolean, color: Color) {
            val tipY = if (up) 4.5f else 11.5f
            val tailY = if (up) 8.5f else 7.5f
            drawLine(Offset(4f * unit, tailY * unit), Offset(8f * unit, tipY * unit), color, stroke)
            drawLine(Offset(8f * unit, tipY * unit), Offset(12f * unit, tailY * unit), color, stroke)
        }
        chevron(up = true, color = upColor)
        chevron(up = false, color = downColor)
    }
}

/**
 * A fixed 44dp selection cell with a centered Fluent checkbox.
 * Pass `null` for [onCheckedChange] to render a read-only checkbox.
 */
@Composable
fun TableSelectionCell(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .width(44.dp)
            .height(44.dp)
            .semantics { role = SemanticsRole.Cell },
        contentAlignment = Alignment.Center,
    ) {
        Checkbox(checked, onCheckedChange, enabled = enabled)
    }
}

/** An empty 44dp selection cell, used as the header placeholder above [TableSelectionCell]s. */
@Composable
fun TableSelectionCell(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(44.dp)
            .height(44.dp)
            .semantics { role = SemanticsRole.Cell },
    ) {}
}

// ---------------------------------------------------------------------------
// Tree
// ---------------------------------------------------------------------------

private const val TreeIndentUnitDp = 20f
private const val TreeChevronSizeDp = 16f
private const val TreeRowHeightDp = 32f

private val LocalTreeLevel = staticCompositionLocalOf { 1 }
private val LocalTreeVisible = staticCompositionLocalOf { true }

private class TreeItemState(
    val value: String,
    val expanded: Boolean,
    val branch: Boolean,
    val selected: Boolean,
    val onClick: (() -> Unit)?,
    val onExpandedChange: (Boolean) -> Unit,
)

private val LocalTreeItemState = staticCompositionLocalOf<TreeItemState?> { null }

/** Whether a [TreeItem] renders its expand chevron. */
enum class FluentTreeItemType {
    Leaf,
    Branch,
}

/**
 * The root of a Fluent 2 tree.
 *
 * Item depth starts at 1. Every nested [TreeItem] adds one level of 20dp
 * indentation through [TreeItemLayout]. Collapsed branches do not compose their
 * descendants.
 */
@Composable
fun Tree(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalTreeLevel provides 1, LocalTreeVisible provides true) {
            content()
        }
    }
}

/**
 * A Fluent tree item.
 *
 * [value] identifies the item for callers. [expanded] controls a [FluentTreeItemType.Branch]
 * item; when it is `false`, descendants nested in [content] are not composed.
 * [content] contains the item's [TreeItemLayout] followed by any nested
 * [TreeItem]s. [selected] paints the current item with the brand selection
 * background and a 3dp brand indicator.
 */
@Composable
fun TreeItem(
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    itemType: FluentTreeItemType = FluentTreeItemType.Leaf,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (!LocalTreeVisible.current) return
    val level = LocalTreeLevel.current
    val branch = itemType == FluentTreeItemType.Branch
    val state = remember(value, expanded, branch, selected, onClick, onExpandedChange) {
        TreeItemState(
            value = value,
            expanded = expanded,
            branch = branch,
            selected = selected,
            onClick = onClick,
            onExpandedChange = onExpandedChange,
        )
    }
    Column(modifier.fillMaxWidth()) {
        CompositionLocalProvider(
            LocalTreeLevel provides level + 1,
            LocalTreeVisible provides (if (branch) expanded else true),
            LocalTreeItemState provides state,
            content = content,
        )
    }
}

/**
 * The 32dp row of a [TreeItem].
 *
 * [icon] is a 20dp leading glyph, [primary] is the body1 label,
 * [secondary] is an optional caption1 description and [actions] is a trailing
 * slot. The chevron is 16dp, the row indents 20dp per tree level, and selection
 * shows a brand-tinted background with a 3dp brand indicator.
 */
@Composable
fun TreeItemLayout(
    primary: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    secondary: String? = null,
    actions: @Composable () -> Unit = {},
) {
    val colors = FluentTheme.colors
    val state = LocalTreeItemState.current
    val source = remember { MutableInteractionSource() }
    val selected = state?.selected == true
    val expanded = state?.expanded == true
    val branch = state?.branch == true
    val depth = (LocalTreeLevel.current - 2).coerceAtLeast(0)
    val selectedBackground = lerp(
        colors.neutralBackground1,
        colors.brandBackground,
        if (colors.isLight) 0.08f else 0.22f,
    )
    val background = when {
        selected && source.isPressed.value -> lerp(selectedBackground, colors.brandBackground, 0.10f)
        selected && source.isHovered.value -> lerp(selectedBackground, colors.brandBackground, 0.05f)
        selected -> selectedBackground
        source.isPressed.value -> colors.subtleBackgroundPressed
        source.isHovered.value -> colors.subtleBackgroundHover
        else -> Color.Transparent
    }
    val fill = animateColorAsState(background, ControlMotion).value
    val foreground = animateColorAsState(
        if (selected) colors.neutralForeground1 else colors.neutralForeground2,
        ControlMotion,
    ).value
    val chevronProgress = animateFloatAsState(if (expanded) 1f else 0f, ControlMotion).value
    val focusProgress = animatedFocus(source, true)
    val focusShape = RoundedCornerShape(FluentTheme.radii.small)
    val click = state?.onClick

    var rowModifier = modifier
        .fillMaxWidth()
        .heightIn(min = TreeRowHeightDp.dp)
        .background(fill)
        .hoverable(interactionSource = source)
        .focusable(interactionSource = source)
    if (click != null) {
        rowModifier = rowModifier.clickable(interactionSource = source, onClick = click)
    }
    if (focusProgress > 0f) {
        rowModifier = rowModifier.border(2.dp, colors.strokeFocus.withAlpha(focusProgress), focusShape)
    }

    Row(
        rowModifier
            .padding(
                start = (TreeIndentUnitDp * depth.toFloat()).dp,
                end = 8.dp,
            )
            .semantics {
                label = primary.ifEmpty { state?.value ?: "" }
                this.selected = selected
                if (branch) stateDescription = if (expanded) "Expanded" else "Collapsed"
            },
        verticalAlignment = Alignment.Center,
    ) {
        val indicatorColor = animateColorAsState(
            if (selected) colors.brandBackground else Color.Transparent,
            ControlMotion,
        ).value
        Box(
            Modifier.width(3.dp).height(TreeRowHeightDp.dp)
                .background(indicatorColor),
        ) {}
        Box(
            Modifier
                .width(TreeChevronSizeDp.dp)
                .height(TreeChevronSizeDp.dp)
                .let { base ->
                    if (branch) {
                        base
                            .semantics {
                                role = SemanticsRole.Button
                                contentDescription = if (expanded) "Collapse" else "Expand"
                            }
                            .clickable {
                                state.onExpandedChange(!expanded)
                            }
                    } else {
                        base
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (branch) {
                TreeChevron(chevronProgress, colors.neutralForeground3)
            }
        }
        if (icon != null) {
            val iconTint = animateColorAsState(
                if (selected) colors.brandForeground else colors.neutralForeground3,
                ControlMotion,
            ).value
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(start = 4.dp, end = 8.dp).size(20.dp),
                tint = iconTint,
            )
        } else {
            Box(Modifier.width(8.dp)) {}
        }
        Column(Modifier.weight(1f)) {
            Text(
                primary,
                style = FluentTheme.typography.body1,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (secondary != null) {
                Text(
                    secondary,
                    style = FluentTheme.typography.caption1,
                    color = colors.neutralForeground3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.padding(start = 8.dp)) {
            CompositionLocalProvider(
                LocalContentColor provides foreground,
                content = actions,
            )
        }
    }
}

@Composable
private fun TreeChevron(progress: Float, color: Color) {
    Canvas(Modifier.size(TreeChevronSizeDp.dp)) {
        val unit = size.width / TreeChevronSizeDp
        val angle = progress * (PI / 2.0).toFloat()
        val cosA = cos(angle)
        val sinA = sin(angle)
        val center = TreeChevronSizeDp / 2f
        fun rotate(x: Float, y: Float): Offset {
            val dx = x - center
            val dy = y - center
            return Offset(
                (center + dx * cosA - dy * sinA) * unit,
                (center + dx * sinA + dy * cosA) * unit,
            )
        }
        val stroke = 1.5f * unit
        drawLine(rotate(5.5f, 3.5f), rotate(10.5f, 8f), color, stroke)
        drawLine(rotate(10.5f, 8f), rotate(5.5f, 12.5f), color, stroke)
    }
}

// ---------------------------------------------------------------------------
// DataGrid
// ---------------------------------------------------------------------------

/**
 * A column description for [DataGrid].
 *
 * [weight] distributes the available width between columns, [comparator]
 * enables sorting when the header is clicked and [cell] renders one row value.
 * A column without a comparator renders a static header.
 */
data class DataGridColumn<T>(
    val key: Any,
    val title: String,
    val weight: Float = 1f,
    val comparator: Comparator<T>? = null,
    val cell: @Composable (T) -> Unit,
)

/**
 * A Fluent 2 data grid built on [Table].
 *
 * Rows are keyed by [key]. Clicking a sortable header cycles ascending and
 * descending order; clicking another header starts ascending. When
 * [onSelectionChange] is provided a selection checkbox column is rendered, and
 * [selectedKey] matches [key] for the selected row. Clicking the selected row's
 * checkbox reports `null` to clear the selection.
 *
 * The grid does not paginate, virtualize, or scroll; callers are expected to
 * place it in a sized container.
 */
@Composable
fun <T> DataGrid(
    rows: List<T>,
    columns: List<DataGridColumn<T>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    selectedKey: Any? = null,
    onSelectionChange: ((T?) -> Unit)? = null,
    emptyState: @Composable () -> Unit = { DataGridEmptyState() },
) {
    val sortKey = remember { mutableStateOf<Any?>(null) }
    val ascending = remember { mutableStateOf(true) }
    val selectable = onSelectionChange != null
    val selectHandler: ((T?) -> Unit)? = onSelectionChange

    val orderedRows: List<T> = remember(rows, columns, sortKey.value, ascending.value) {
        val sortColumn = sortKey.value?.let { active -> columns.firstOrNull { it.key == active } }
        val comparator = sortColumn?.comparator
        if (comparator == null) {
            rows
        } else {
            rows.sortedWith(if (ascending.value) comparator else comparator.reversed())
        }
    }

    Table(modifier) {
        TableHeader {
            TableRow {
                if (selectable) TableSelectionCell()
                for (column in columns) {
                    val columnComparator = column.comparator
                    val direction = if (columnComparator != null && sortKey.value == column.key) {
                        if (ascending.value) FluentTableSortDirection.Ascending else FluentTableSortDirection.Descending
                    } else {
                        null
                    }
                    val onSort: (() -> Unit)? = if (columnComparator == null) {
                        null
                    } else {
                        {
                            if (sortKey.value == column.key) {
                                ascending.value = !ascending.value
                            } else {
                                sortKey.value = column.key
                                ascending.value = true
                            }
                        }
                    }
                    TableHeaderCell(
                        text = column.title,
                        modifier = Modifier.weight(column.weight.coerceAtLeast(0.01f)),
                        sortDirection = direction,
                        onSort = onSort,
                    )
                }
            }
        }
        TableBody {
            if (orderedRows.isEmpty()) {
                TableRow {
                    Box(
                        Modifier.weight(1f).height(44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        emptyState()
                    }
                }
            } else {
                for (row in orderedRows) {
                    val rowKey = key(row)
                    composeKey(rowKey) {
                        val selected = selectedKey != null && selectedKey == rowKey
                        TableRow(selected = selected) {
                            if (selectHandler != null) {
                                TableSelectionCell(
                                    checked = selected,
                                    onCheckedChange = { checked ->
                                        selectHandler.invoke(if (checked) row else null)
                                    },
                                )
                            }
                            for (column in columns) {
                                TableCell(Modifier.weight(column.weight.coerceAtLeast(0.01f))) {
                                    column.cell(row)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The default empty content of a [DataGrid]. */
@Composable
fun DataGridEmptyState(
    modifier: Modifier = Modifier,
    message: String = "No data",
) {
    Box(
        modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            message,
            style = FluentTheme.typography.body1,
            color = FluentTheme.colors.neutralForeground3,
        )
    }
}
