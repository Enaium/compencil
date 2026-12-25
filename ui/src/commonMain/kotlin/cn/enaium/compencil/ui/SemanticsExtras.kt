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

/** Compose-compatible receiver type for semantics property blocks. */
typealias SemanticsPropertyReceiver = SemanticsConfiguration

/** Replaces the semantics of this node and all descendants with [properties]. */
class ClearAndSetSemanticsElement(val properties: SemanticsProperties) : ModifierElement

/** Adds semantics at this node and merges the semantics of all descendants into it. */
fun Modifier.semantics(
    mergeDescendants: Boolean,
    properties: SemanticsConfiguration.() -> Unit,
): Modifier {
    val built = SemanticsConfiguration().apply(properties).build()
    return then(SemanticsElement(built.copy(mergeDescendants = mergeDescendants || built.mergeDescendants)))
}

/** Clears semantics from this node's descendants and replaces them with [properties]. */
fun Modifier.clearAndSetSemantics(properties: SemanticsConfiguration.() -> Unit): Modifier =
    then(ClearAndSetSemanticsElement(SemanticsConfiguration().apply(properties).build()))

/** Clears semantics from this node's descendants and replaces them with [properties]. */
fun Modifier.clearAndSetSemantics(properties: SemanticsProperties): Modifier =
    then(ClearAndSetSemanticsElement(properties))

/** Sets a test identifier on the semantics node. */
fun Modifier.testTag(tag: String): Modifier = semantics { testTag = tag }

/** Removes this node and its descendants from accessibility output. */
fun Modifier.hideFromAccessibility(): Modifier = semantics { hideFromAccessibility = true }

/** Removes this node and its descendants from accessibility output while keeping layout intact. */
fun Modifier.invisibleToUser(): Modifier = semantics { invisibleToUser = true }

internal fun mergeSemanticsProperties(
    outer: SemanticsProperties?,
    inner: SemanticsProperties?,
): SemanticsProperties? {
    if (outer == null) return inner
    if (inner == null) return outer
    val actions = LinkedHashMap<String, () -> Boolean>(inner.customActions)
    actions.putAll(outer.customActions)
    return SemanticsProperties(
        role = outer.role ?: inner.role,
        label = outer.label ?: inner.label,
        contentDescription = outer.contentDescription ?: inner.contentDescription,
        stateDescription = outer.stateDescription ?: inner.stateDescription,
        selected = outer.selected ?: inner.selected,
        disabled = if (outer.disabled == true || inner.disabled == true) true else outer.disabled ?: inner.disabled,
        checked = outer.checked ?: inner.checked,
        toggleableState = outer.toggleableState ?: inner.toggleableState,
        onClick = outer.onClick ?: inner.onClick,
        text = outer.text ?: inner.text,
        editableText = outer.editableText ?: inner.editableText,
        testTag = outer.testTag ?: inner.testTag,
        heading = outer.heading || inner.heading,
        progressBarRangeInfo = outer.progressBarRangeInfo ?: inner.progressBarRangeInfo,
        collectionInfo = outer.collectionInfo ?: inner.collectionInfo,
        collectionItemInfo = outer.collectionItemInfo ?: inner.collectionItemInfo,
        error = outer.error ?: inner.error,
        maxTextLength = outer.maxTextLength ?: inner.maxTextLength,
        horizontalScrollAxisRange = outer.horizontalScrollAxisRange ?: inner.horizontalScrollAxisRange,
        verticalScrollAxisRange = outer.verticalScrollAxisRange ?: inner.verticalScrollAxisRange,
        focused = outer.focused || inner.focused,
        editable = outer.editable || inner.editable,
        password = outer.password || inner.password,
        isTraversalGroup = outer.isTraversalGroup || inner.isTraversalGroup,
        invisibleToUser = outer.invisibleToUser || inner.invisibleToUser,
        hideFromAccessibility = outer.hideFromAccessibility || inner.hideFromAccessibility,
        liveRegion = outer.liveRegion ?: inner.liveRegion,
        paneTitle = outer.paneTitle ?: inner.paneTitle,
        inputText = outer.inputText ?: inner.inputText,
        onLongClick = outer.onLongClick ?: inner.onLongClick,
        onDismiss = outer.onDismiss ?: inner.onDismiss,
        onSetText = outer.onSetText ?: inner.onSetText,
        onInsertTextAtCursor = outer.onInsertTextAtCursor ?: inner.onInsertTextAtCursor,
        onCopy = outer.onCopy ?: inner.onCopy,
        onPaste = outer.onPaste ?: inner.onPaste,
        onCut = outer.onCut ?: inner.onCut,
        onSelectAll = outer.onSelectAll ?: inner.onSelectAll,
        onImeAction = outer.onImeAction ?: inner.onImeAction,
        onScrollBy = outer.onScrollBy ?: inner.onScrollBy,
        customActions = actions,
        mergeDescendants = outer.mergeDescendants || inner.mergeDescendants,
    )
}
