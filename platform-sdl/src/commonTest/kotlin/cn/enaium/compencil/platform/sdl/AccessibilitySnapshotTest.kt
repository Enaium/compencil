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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.CollectionInfo
import cn.enaium.compencil.ui.CollectionItemInfo
import cn.enaium.compencil.ui.LiveRegionMode
import cn.enaium.compencil.ui.ProgressBarMode
import cn.enaium.compencil.ui.ProgressBarRangeInfo
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccessibilitySnapshotTest {
    @Test
    fun roundTripsNestedTreeAndReconstructsActions() {
        val tree = SemanticsNode(
            id = 42L,
            tag = "root",
            bounds = Rect(0f, 0f, 320f, 200f),
            properties = SemanticsProperties(
                role = SemanticsRole.Dialog,
                label = "Dialog",
                paneTitle = "Settings",
                liveRegion = LiveRegionMode.Polite,
                collectionInfo = CollectionInfo(2, 3, false),
                collectionItemInfo = CollectionItemInfo(1, 1, 2, 1),
                verticalScrollAxisRange = cn.enaium.compencil.ui.ScrollAxisRange(
                    value = { 12f },
                    maxValue = { 240f },
                    reverseScrolling = true,
                    scrollBy = {},
                ),
                onClick = {},
                onLongClick = {},
                onDismiss = {},
                onCopy = { true },
                onPaste = { true },
                onCut = { true },
                onSelectAll = { true },
                onImeAction = { true },
                onSetText = { true },
                onInsertTextAtCursor = { true },
                onScrollBy = { _, _ -> true },
                customActions = mapOf("Pin" to { true }),
            ),
            children = listOf(
                SemanticsNode(
                    id = 77L,
                    tag = "field",
                    bounds = Rect(8f, 16f, 220f, 64f),
                    properties = SemanticsProperties(
                        role = SemanticsRole.TextField,
                        label = "Name",
                        contentDescription = "Editable name",
                        stateDescription = "Filled",
                        text = "Ada",
                        editableText = "Ada",
                        inputText = "Ada",
                        error = "Required",
                        disabled = false,
                        heading = true,
                        editable = true,
                        password = true,
                        maxTextLength = 64,
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = 0.5f,
                            range = 0f..1f,
                            steps = 4,
                            mode = ProgressBarMode.Determinate,
                        ),
                        selected = true,
                        checked = true,
                        toggleableState = true,
                        focused = true,
                        onClick = {},
                        onSetText = { true },
                    ),
                    focused = true,
                    requestFocus = {},
                    editor = cn.enaium.compencil.ui.TextInputState(
                        text = "Ada",
                        selection = cn.enaium.compencil.ui.TextRange(1, 3),
                    ),
                ),
            ),
        )
        val encoded = encodeAccessibilitySnapshot(
            AccessibilitySnapshot(640, 480, tree.toAccessibilitySnapshot()),
        )
        val decoded = assertNotNull(decodeAccessibilitySnapshot(encoded))
        assertEquals(640, decoded.pixelWidth)
        assertEquals(480, decoded.pixelHeight)
        val root = assertNotNull(decoded.root)
        assertEquals(42L, root.id)
        assertEquals(SemanticsRole.Dialog, root.role)
        assertEquals(LiveRegionMode.Polite, root.liveRegion)
        assertEquals(12f, root.verticalScroll?.current)
        assertEquals(240f, root.verticalScroll?.max)
        assertEquals(true, root.verticalScroll?.reverse)
        assertEquals(listOf("Pin"), root.actions.customActions)
        assertEquals(1, root.children.size)
        val child = root.children.single()
        assertEquals("Name", child.label)
        assertEquals("Editable name", child.contentDescription)
        assertEquals("Filled", child.stateDescription)
        assertEquals("Required", child.error)
        assertEquals(64, child.maxTextLength)
        assertEquals(ProgressBarMode.Determinate, child.progress?.mode)
        assertEquals(0.5f, child.progress?.current)
        assertEquals(1, child.editorSelectionStart)
        assertEquals(3, child.editorSelectionEnd)
        assertEquals(2, root.collection?.rowCount)
        assertEquals(3, root.collection?.columnCount)
        assertEquals(1, root.collectionItem?.rowIndex)
        assertEquals(2, root.collectionItem?.columnIndex)

        val calls = mutableListOf<Triple<Long, Int, String?>>()
        val reconstructed = root.toSemanticsNode { id, action, text ->
            calls += Triple(id, action, text)
            true
        }
        val properties = reconstructed.properties
        assertEquals(SemanticsRole.Dialog, properties.role)
        assertEquals("Settings", properties.paneTitle)
        assertEquals(2, properties.collectionInfo?.rowCount)
        assertEquals(12f, properties.verticalScrollAxisRange?.value?.invoke())
        assertEquals(240f, properties.verticalScrollAxisRange?.maxValue?.invoke())
        assertEquals(true, properties.verticalScrollAxisRange?.reverseScrolling)
        val restoredChild = reconstructed.children.single()
        assertEquals(77L, restoredChild.id)
        assertTrue(restoredChild.focused)
        assertNotNull(restoredChild.requestFocus)
        assertEquals("Ada", restoredChild.editor?.text)
        assertEquals(1, restoredChild.editor?.selection?.start)
        assertEquals(3, restoredChild.editor?.selection?.end)
        assertEquals(4, restoredChild.properties.progressBarRangeInfo?.steps)

        properties.onClick?.invoke()
        properties.onLongClick?.invoke()
        properties.onDismiss?.invoke()
        properties.onCopy?.invoke()
        properties.onPaste?.invoke()
        properties.onCut?.invoke()
        properties.onImeAction?.invoke()
        assertEquals(true, properties.onSetText?.invoke("Grace"))
        assertEquals(true, properties.onInsertTextAtCursor?.invoke("!"))
        assertEquals(true, properties.customActions["Pin"]?.invoke())
        assertEquals(true, restoredChild.properties.onSetText?.invoke("Grace Hopper"))
        restoredChild.requestFocus?.invoke()
        assertEquals(
            listOf(
                Triple(42L, A11Y_ACTION_CLICK, null),
                Triple(42L, A11Y_ACTION_LONG_CLICK, null),
                Triple(42L, A11Y_ACTION_DISMISS, null),
                Triple(42L, A11Y_ACTION_COPY, null),
                Triple(42L, A11Y_ACTION_PASTE, null),
                Triple(42L, A11Y_ACTION_CUT, null),
                Triple(42L, A11Y_ACTION_IME_ACTION, null),
                Triple(42L, A11Y_ACTION_SET_TEXT, "Grace"),
                Triple(42L, A11Y_ACTION_INSERT_TEXT, "!"),
                Triple(42L, A11Y_ACTION_CUSTOM, "Pin"),
                Triple(77L, A11Y_ACTION_SET_TEXT, "Grace Hopper"),
                Triple(77L, A11Y_ACTION_FOCUS, null),
            ),
            calls,
        )
    }

    @Test
    fun truncatesLongStringsAndExcessNodesWithinDecoderLimits() {
        val hugeLabel = "a".repeat((1 shl 20) + 64)
        val longTree = SemanticsNode(
            id = 1L,
            tag = "root",
            bounds = Rect(0f, 0f, 10f, 10f),
            properties = SemanticsProperties(label = hugeLabel),
        )
        val decodedString = assertNotNull(
            decodeAccessibilitySnapshot(
                encodeAccessibilitySnapshot(AccessibilitySnapshot(10, 10, longTree.toAccessibilitySnapshot())),
            ),
        )
        assertEquals(1 shl 20, decodedString.root?.label?.length)

        val manyChildren = SemanticsNode(
            id = 1L,
            tag = "root",
            bounds = Rect(0f, 0f, 10f, 10f),
            properties = SemanticsProperties(),
            children = List(8200) { index ->
                SemanticsNode(
                    id = (index + 2).toLong(),
                    tag = "child",
                    bounds = Rect(0f, 0f, 1f, 1f),
                    properties = SemanticsProperties(label = index.toString()),
                )
            },
        )
        val decodedTree = assertNotNull(
            decodeAccessibilitySnapshot(
                encodeAccessibilitySnapshot(AccessibilitySnapshot(10, 10, manyChildren.toAccessibilitySnapshot())),
            ),
        )
        assertEquals(8191, decodedTree.root?.children?.size)
    }

    @Test
    fun handlesEmptyAndMalformedSnapshots() {
        val empty = assertNotNull(
            decodeAccessibilitySnapshot(encodeAccessibilitySnapshot(AccessibilitySnapshot(10, 20, null))),
        )
        assertEquals(10, empty.pixelWidth)
        assertEquals(20, empty.pixelHeight)
        assertNull(empty.root)

        assertNull(decodeAccessibilitySnapshot(byteArrayOf(1, 2, 3)))
        val encoded = encodeAccessibilitySnapshot(
            AccessibilitySnapshot(
                1,
                1,
                AccessibilitySnapshotNode(
                    id = 1,
                    tag = "root",
                    left = 0f,
                    top = 0f,
                    right = 1f,
                    bottom = 1f,
                    role = null,
                    label = null,
                    contentDescription = null,
                    stateDescription = null,
                    text = null,
                    editableText = null,
                    inputText = null,
                    error = null,
                    paneTitle = null,
                    liveRegion = null,
                    selected = null,
                    disabled = null,
                    checked = null,
                    toggleableState = null,
                    heading = false,
                    editable = false,
                    password = false,
                    focused = false,
                    maxTextLength = null,
                    progress = null,
                    collection = null,
                    collectionItem = null,
                    verticalScroll = null,
                    horizontalScroll = null,
                    editorText = null,
                    editorSelectionStart = 0,
                    editorSelectionEnd = 0,
                    actions = AccessibilitySnapshotActions(
                        click = false,
                        longClick = false,
                        dismiss = false,
                        copy = false,
                        paste = false,
                        cut = false,
                        selectAll = false,
                        imeAction = false,
                        setText = false,
                        insertText = false,
                        focus = false,
                        scrollBy = false,
                        customActions = emptyList(),
                    ),
                    children = emptyList(),
                ),
            ),
        )
        assertNull(decodeAccessibilitySnapshot(encoded.copyOf(encoded.size - 1)))
        assertNull(decodeAccessibilitySnapshot(encoded + byteArrayOf(0)))
    }
}
