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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Rect

enum class SemanticsRole {
    Button,
    Checkbox,
    RadioButton,
    Switch,
    Slider,
    TextField,
    Tab,
    Image,
    Link,
    Dialog,
    Menu,
    MenuItem,
    Table,
    Row,
    Cell,
    ColumnHeader,
    NavigationBar,
    TabRow,
    Text,
    EditableText,
    Heading,
    DropdownList,
    ProgressBar,
    List,
    ListItem,
    Toolbar,
    Card,
    Chip,
    Icon,
    ImageButton,
    ToggleButton,
    RadioGroup,
    Grid,
    Drawer,
    ModalDialog,
    PopUp,
}

/** Describes the row and column structure of a collection semantics node. */
data class CollectionInfo(
    val rowCount: Int,
    val columnCount: Int,
    val hierarchical: Boolean,
)

/** Describes the position and span of an item inside a collection. */
data class CollectionItemInfo(
    val rowIndex: Int,
    val rowSpan: Int,
    val columnIndex: Int,
    val columnSpan: Int,
)

/** Whether a live region announces changes politely or assertively. */
enum class LiveRegionMode {
    Polite,
    Assertive,
}

/** Whether a progress indicator reports a determinate value or an indeterminate one. */
enum class ProgressBarMode {
    Determinate,
    Indeterminate,
}

/** The numeric state of a progress or range indicator. */
data class ProgressBarRangeInfo(
    val current: Float,
    val range: ClosedFloatingPointRange<Float>,
    val steps: Int = 0,
    val mode: ProgressBarMode = ProgressBarMode.Determinate,
) {
    companion object {
        val Indeterminate: ProgressBarRangeInfo =
            ProgressBarRangeInfo(0f, 0f..0f, 0, ProgressBarMode.Indeterminate)
    }
}

/** The current and maximum scroll position of an axis, plus an optional scroll action. */
data class ScrollAxisRange(
    val value: () -> Float,
    val maxValue: () -> Float,
    val reverseScrolling: Boolean = false,
    val scrollBy: ((Float) -> Unit)? = null,
)

/** A named custom accessibility action exposed by a semantics node. */
data class CustomAccessibilityAction(
    val label: String,
    val action: () -> Boolean,
)

/**
 * The accessibility and test contract of a UI node.
 */
data class SemanticsProperties(
    val role: SemanticsRole? = null,
    val label: String? = null,
    val contentDescription: String? = null,
    val stateDescription: String? = null,
    val selected: Boolean? = null,
    val disabled: Boolean? = null,
    val checked: Boolean? = null,
    val toggleableState: Boolean? = null,
    val onClick: (() -> Unit)? = null,
    val text: String? = null,
    val editableText: String? = null,
    val testTag: String? = null,
    val heading: Boolean = false,
    val progressBarRangeInfo: ProgressBarRangeInfo? = null,
    val collectionInfo: CollectionInfo? = null,
    val collectionItemInfo: CollectionItemInfo? = null,
    val error: String? = null,
    val maxTextLength: Int? = null,
    val horizontalScrollAxisRange: ScrollAxisRange? = null,
    val verticalScrollAxisRange: ScrollAxisRange? = null,
    val focused: Boolean = false,
    val editable: Boolean = false,
    val password: Boolean = false,
    val isTraversalGroup: Boolean = false,
    val invisibleToUser: Boolean = false,
    val hideFromAccessibility: Boolean = false,
    val liveRegion: LiveRegionMode? = null,
    val paneTitle: String? = null,
    val inputText: String? = null,
    val onLongClick: (() -> Unit)? = null,
    val onDismiss: (() -> Unit)? = null,
    val onSetText: ((String) -> Boolean)? = null,
    val onInsertTextAtCursor: ((String) -> Boolean)? = null,
    val onCopy: (() -> Boolean)? = null,
    val onPaste: (() -> Boolean)? = null,
    val onCut: (() -> Boolean)? = null,
    val onSelectAll: (() -> Boolean)? = null,
    val onImeAction: (() -> Boolean)? = null,
    val onScrollBy: ((Float, Float) -> Boolean)? = null,
    val customActions: Map<String, () -> Boolean> = emptyMap(),
    val mergeDescendants: Boolean = false,
)

/** A node in the semantics tree. */
data class SemanticsNode(
    val tag: String,
    val bounds: Rect,
    val properties: SemanticsProperties,
    val children: List<SemanticsNode> = emptyList(),
    val id: Long = 0,
    val focused: Boolean = false,
    val requestFocus: (() -> Unit)? = null,
    val editor: TextInputState? = null,
)

/** A mutable builder for [SemanticsProperties]. */
class SemanticsConfiguration {

    var role: SemanticsRole? = null
    var label: String? = null
    var contentDescription: String? = null
    var stateDescription: String? = null
    var selected: Boolean? = null
    var disabled: Boolean? = null
    var checked: Boolean? = null
    var toggleableState: Boolean? = null
    var onClick: (() -> Unit)? = null
    var text: String? = null
    var editableText: String? = null
    var testTag: String? = null
    var heading: Boolean = false
    var progressBarRangeInfo: ProgressBarRangeInfo? = null
    var collectionInfo: CollectionInfo? = null
    var collectionItemInfo: CollectionItemInfo? = null
    var error: String? = null
    var maxTextLength: Int? = null
    var horizontalScrollAxisRange: ScrollAxisRange? = null
    var verticalScrollAxisRange: ScrollAxisRange? = null
    var focused: Boolean = false
    var editable: Boolean = false
    var password: Boolean = false
    var isTraversalGroup: Boolean = false
    var invisibleToUser: Boolean = false
    var hideFromAccessibility: Boolean = false
    var liveRegion: LiveRegionMode? = null
    var paneTitle: String? = null
    var inputText: String? = null
    var onLongClick: (() -> Unit)? = null
    var onDismiss: (() -> Unit)? = null
    var onSetText: ((String) -> Boolean)? = null
    var onInsertTextAtCursor: ((String) -> Boolean)? = null
    var onCopy: (() -> Boolean)? = null
    var onPaste: (() -> Boolean)? = null
    var onCut: (() -> Boolean)? = null
    var onSelectAll: (() -> Boolean)? = null
    var onImeAction: (() -> Boolean)? = null
    var onScrollBy: ((Float, Float) -> Boolean)? = null
    var customActions: Map<String, () -> Boolean> = emptyMap()
    var mergeDescendants: Boolean = false

    /** Marks this node as a heading for accessibility services. */
    fun heading() {
        heading = true
    }

    /** Sets the node's text content. */
    fun text(value: String) {
        text = value
    }

    /** Sets the node's editable text content. */
    fun editableText(value: String) {
        editableText = value
    }

    /** Adds a click action with an optional accessibility label. */
    @Suppress("UNUSED_PARAMETER")
    fun onClick(label: String? = null, action: () -> Unit) {
        onClick = action
    }

    /** Adds a long-click action. */
    fun onLongClick(action: () -> Unit) {
        onLongClick = action
    }

    /** Adds a long-click action with an accessibility label. */
    @Suppress("UNUSED_PARAMETER")
    fun onLongClick(label: String?, action: () -> Unit) {
        onLongClick = action
    }

    /** Adds a dismiss action. */
    fun onDismiss(action: () -> Unit) {
        onDismiss = action
    }

    /** Replaces all text with [value]. */
    fun onSetText(action: (String) -> Boolean) {
        onSetText = action
    }

    /** Inserts [value] at the current cursor position. */
    fun onInsertTextAtCursor(action: (String) -> Boolean) {
        onInsertTextAtCursor = action
    }

    fun onCopy(action: () -> Boolean) {
        onCopy = action
    }

    fun onPaste(action: () -> Boolean) {
        onPaste = action
    }

    fun onCut(action: () -> Boolean) {
        onCut = action
    }

    fun onSelectAll(action: () -> Boolean) {
        onSelectAll = action
    }

    fun onImeAction(action: () -> Boolean) {
        onImeAction = action
    }

    /** Describes the collection structure exposed to accessibility services. */
    fun collectionInfo(rowCount: Int, columnCount: Int, hierarchical: Boolean = false) {
        collectionInfo = CollectionInfo(rowCount, columnCount, hierarchical)
    }

    /** Describes the item position and span inside a collection. */
    fun collectionItemInfo(
        rowIndex: Int,
        rowSpan: Int,
        columnIndex: Int,
        columnSpan: Int,
    ) {
        collectionItemInfo = CollectionItemInfo(rowIndex, rowSpan, columnIndex, columnSpan)
    }

    /** Marks this node as reporting a validation error. */
    fun error(value: String) {
        error = value
    }

    /** Limits the number of characters accepted by an editable node. */
    fun maxTextLength(value: Int) {
        maxTextLength = value
    }

    /** Adds a scroll action receiving horizontal and vertical deltas. */
    fun scrollBy(action: (Float, Float) -> Boolean) {
        onScrollBy = action
    }

    /** Registers a named custom accessibility action. */
    fun customAction(label: String, action: () -> Boolean) {
        customActions = customActions + (label to action)
    }

    /** Registers a custom accessibility action object. */
    fun customAction(action: CustomAccessibilityAction) {
        customAction(action.label, action.action)
    }

    /** Replaces the custom accessibility action map. */
    fun customActions(actions: Map<String, () -> Boolean>) {
        customActions = actions
    }

    internal fun build(): SemanticsProperties = SemanticsProperties(
        role = role,
        label = label,
        contentDescription = contentDescription,
        stateDescription = stateDescription,
        selected = selected,
        disabled = disabled,
        checked = checked,
        toggleableState = toggleableState,
        onClick = onClick,
        text = text,
        editableText = editableText,
        testTag = testTag,
        heading = heading,
        progressBarRangeInfo = progressBarRangeInfo,
        collectionInfo = collectionInfo,
        collectionItemInfo = collectionItemInfo,
        error = error,
        maxTextLength = maxTextLength,
        horizontalScrollAxisRange = horizontalScrollAxisRange,
        verticalScrollAxisRange = verticalScrollAxisRange,
        focused = focused,
        editable = editable,
        password = password,
        isTraversalGroup = isTraversalGroup,
        invisibleToUser = invisibleToUser,
        hideFromAccessibility = hideFromAccessibility,
        liveRegion = liveRegion,
        paneTitle = paneTitle,
        inputText = inputText,
        onLongClick = onLongClick,
        onDismiss = onDismiss,
        onSetText = onSetText,
        onInsertTextAtCursor = onInsertTextAtCursor,
        onCopy = onCopy,
        onPaste = onPaste,
        onCut = onCut,
        onSelectAll = onSelectAll,
        onImeAction = onImeAction,
        onScrollBy = onScrollBy,
        customActions = customActions.toMap(),
        mergeDescendants = mergeDescendants,
    )
}

internal class ModalElement(
    val onDismissRequest: () -> Unit,
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
) : ModifierElement

/**
 * Restricts focus, semantics, and pointer dispatch to the topmost modal subtree.
 *
 * Modal layers are created through [Popup]; this modifier is the internal
 * retained-tree implementation behind a modal popup.
 */
internal fun Modifier.modal(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
): Modifier = then(ModalElement(onDismissRequest, dismissOnBackPress, dismissOnClickOutside))
