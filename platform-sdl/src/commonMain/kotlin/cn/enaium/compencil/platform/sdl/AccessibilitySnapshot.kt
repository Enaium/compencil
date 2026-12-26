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

import cn.enaium.compencil.ui.CollectionInfo
import cn.enaium.compencil.ui.CollectionItemInfo
import cn.enaium.compencil.ui.LiveRegionMode
import cn.enaium.compencil.ui.ProgressBarMode
import cn.enaium.compencil.ui.ProgressBarRangeInfo
import cn.enaium.compencil.ui.ScrollAxisRange
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.TextInputState
import cn.enaium.compencil.ui.TextRange

internal const val A11Y_ACTION_CLICK = 1
internal const val A11Y_ACTION_LONG_CLICK = 2
internal const val A11Y_ACTION_DISMISS = 3
internal const val A11Y_ACTION_COPY = 4
internal const val A11Y_ACTION_PASTE = 5
internal const val A11Y_ACTION_CUT = 6
internal const val A11Y_ACTION_SELECT_ALL = 7
internal const val A11Y_ACTION_IME_ACTION = 8
internal const val A11Y_ACTION_SET_TEXT = 9
internal const val A11Y_ACTION_FOCUS = 10
internal const val A11Y_ACTION_SCROLL_BY = 11
internal const val A11Y_ACTION_CUSTOM = 12
internal const val A11Y_ACTION_INSERT_TEXT = 13

internal data class AccessibilitySnapshot(
    val pixelWidth: Int,
    val pixelHeight: Int,
    val root: AccessibilitySnapshotNode?,
)

internal data class AccessibilitySnapshotActions(
    val click: Boolean,
    val longClick: Boolean,
    val dismiss: Boolean,
    val copy: Boolean,
    val paste: Boolean,
    val cut: Boolean,
    val selectAll: Boolean,
    val imeAction: Boolean,
    val setText: Boolean,
    val insertText: Boolean,
    val focus: Boolean,
    val scrollBy: Boolean,
    val customActions: List<String>,
)

internal data class AccessibilitySnapshotProgress(
    val current: Float,
    val rangeStart: Float,
    val rangeEnd: Float,
    val steps: Int,
    val mode: ProgressBarMode,
)

internal data class AccessibilitySnapshotScroll(
    val current: Float,
    val max: Float,
    val reverse: Boolean,
)

internal data class AccessibilitySnapshotNode(
    val id: Long,
    val tag: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val role: SemanticsRole?,
    val label: String?,
    val contentDescription: String?,
    val stateDescription: String?,
    val text: String?,
    val editableText: String?,
    val inputText: String?,
    val error: String?,
    val paneTitle: String?,
    val liveRegion: LiveRegionMode?,
    val selected: Boolean?,
    val disabled: Boolean?,
    val checked: Boolean?,
    val toggleableState: Boolean?,
    val heading: Boolean,
    val editable: Boolean,
    val password: Boolean,
    val focused: Boolean,
    val maxTextLength: Int?,
    val progress: AccessibilitySnapshotProgress?,
    val collection: CollectionInfo?,
    val collectionItem: CollectionItemInfo?,
    val verticalScroll: AccessibilitySnapshotScroll?,
    val horizontalScroll: AccessibilitySnapshotScroll?,
    val editorText: String?,
    val editorSelectionStart: Int,
    val editorSelectionEnd: Int,
    val actions: AccessibilitySnapshotActions,
    val children: List<AccessibilitySnapshotNode>,
)

private class SnapshotBudget(var nodes: Int = 0)

/**
 * Serializes a semantics tree for the Android Native host. Callbacks are not
 * serialized; the host reconstructs them as requests routed back to the SDL
 * composition thread by node id and action code.
 */
internal fun SemanticsNode.toAccessibilitySnapshot(): AccessibilitySnapshotNode =
    toAccessibilitySnapshot(SnapshotBudget(), 0) ?: error("Semantics root exceeds snapshot limits")

private fun SemanticsNode.toAccessibilitySnapshot(
    budget: SnapshotBudget,
    depth: Int,
): AccessibilitySnapshotNode? {
    if (depth > MAX_DEPTH || budget.nodes >= MAX_NODES) return null
    budget.nodes++
    val p = properties
    val actions = AccessibilitySnapshotActions(
        click = p.onClick != null,
        longClick = p.onLongClick != null,
        dismiss = p.onDismiss != null,
        copy = p.onCopy != null,
        paste = p.onPaste != null,
        cut = p.onCut != null,
        selectAll = p.onSelectAll != null,
        imeAction = p.onImeAction != null,
        setText = p.onSetText != null,
        insertText = p.onInsertTextAtCursor != null,
        focus = requestFocus != null,
        scrollBy = p.onScrollBy != null ||
            p.horizontalScrollAxisRange?.scrollBy != null ||
            p.verticalScrollAxisRange?.scrollBy != null,
        customActions = p.customActions.keys.toList(),
    )
    return AccessibilitySnapshotNode(
        id = id,
        tag = tag,
        left = bounds.left,
        top = bounds.top,
        right = bounds.right,
        bottom = bounds.bottom,
        role = p.role,
        label = p.label,
        contentDescription = p.contentDescription,
        stateDescription = p.stateDescription,
        text = p.text,
        editableText = p.editableText,
        inputText = p.inputText,
        error = p.error,
        paneTitle = p.paneTitle,
        liveRegion = p.liveRegion,
        selected = p.selected,
        disabled = p.disabled,
        checked = p.checked,
        toggleableState = p.toggleableState,
        heading = p.heading,
        editable = p.editable,
        password = p.password,
        focused = focused || p.focused,
        maxTextLength = p.maxTextLength,
        progress = p.progressBarRangeInfo?.let {
            AccessibilitySnapshotProgress(
                current = it.current,
                rangeStart = it.range.start,
                rangeEnd = it.range.endInclusive,
                steps = it.steps,
                mode = it.mode,
            )
        },
        collection = p.collectionInfo,
        collectionItem = p.collectionItemInfo,
        verticalScroll = p.verticalScrollAxisRange?.toSnapshot(),
        horizontalScroll = p.horizontalScrollAxisRange?.toSnapshot(),
        editorText = editor?.text,
        editorSelectionStart = editor?.selection?.start ?: 0,
        editorSelectionEnd = editor?.selection?.end ?: 0,
        actions = actions,
        children = buildList {
            for (child in children) {
                if (budget.nodes >= MAX_NODES) break
                child.toAccessibilitySnapshot(budget, depth + 1)?.let(::add)
            }
        },
    )
}

private fun ScrollAxisRange.toSnapshot() = AccessibilitySnapshotScroll(
    current = value(),
    max = maxValue(),
    reverse = reverseScrolling,
)

private fun AccessibilitySnapshotScroll.toAxisRange(): ScrollAxisRange = ScrollAxisRange(
    value = { current },
    maxValue = { max },
    reverseScrolling = reverse,
)

internal fun AccessibilitySnapshotNode.toSemanticsNode(
    dispatch: (nodeId: Long, action: Int, text: String?) -> Boolean,
): SemanticsNode {
    fun act(action: Int, text: String? = null): Boolean = dispatch(id, action, text)
    val p = SemanticsProperties(
        role = role,
        label = label,
        contentDescription = contentDescription,
        stateDescription = stateDescription,
        selected = selected,
        disabled = disabled,
        checked = checked,
        toggleableState = toggleableState,
        onClick = if (actions.click) {
            { act(A11Y_ACTION_CLICK) }
        } else null,
        text = text,
        editableText = editableText,
        inputText = inputText,
        error = error,
        paneTitle = paneTitle,
        liveRegion = liveRegion,
        focused = focused,
        editable = editable,
        password = password,
        heading = heading,
        maxTextLength = maxTextLength,
        progressBarRangeInfo = progress?.let {
            ProgressBarRangeInfo(
                current = it.current,
                range = it.rangeStart..it.rangeEnd,
                steps = it.steps,
                mode = it.mode,
            )
        },
        collectionInfo = collection,
        collectionItemInfo = collectionItem,
        verticalScrollAxisRange = verticalScroll?.toAxisRange(),
        horizontalScrollAxisRange = horizontalScroll?.toAxisRange(),
        onLongClick = if (actions.longClick) {
            { act(A11Y_ACTION_LONG_CLICK) }
        } else null,
        onDismiss = if (actions.dismiss) {
            { act(A11Y_ACTION_DISMISS) }
        } else null,
        onSetText = if (actions.setText) {
            { value -> act(A11Y_ACTION_SET_TEXT, value) }
        } else null,
        onInsertTextAtCursor = if (actions.insertText) {
            { value -> act(A11Y_ACTION_INSERT_TEXT, value) }
        } else null,
        onCopy = if (actions.copy) {
            { act(A11Y_ACTION_COPY) }
        } else null,
        onPaste = if (actions.paste) {
            { act(A11Y_ACTION_PASTE) }
        } else null,
        onCut = if (actions.cut) {
            { act(A11Y_ACTION_CUT) }
        } else null,
        onSelectAll = if (actions.selectAll) {
            { act(A11Y_ACTION_SELECT_ALL) }
        } else null,
        onImeAction = if (actions.imeAction) {
            { act(A11Y_ACTION_IME_ACTION) }
        } else null,
        onScrollBy = if (actions.scrollBy) {
            { x, y -> act(A11Y_ACTION_SCROLL_BY, "$x,$y") }
        } else null,
        customActions = actions.customActions.associateWith { label ->
            { act(A11Y_ACTION_CUSTOM, label) }
        },
    )
    return SemanticsNode(
        tag = tag,
        bounds = cn.enaium.compencil.geometry.Rect(left, top, right, bottom),
        properties = p,
        children = children.map { it.toSemanticsNode(dispatch) },
        id = id,
        focused = focused,
        requestFocus = if (actions.focus) {
            { act(A11Y_ACTION_FOCUS) }
        } else null,
        editor = editorText?.let {
            TextInputState(
                text = it,
                selection = TextRange(editorSelectionStart, editorSelectionEnd),
            )
        },
    )
}

private const val SNAPSHOT_MAGIC = 0x43434131
private const val SNAPSHOT_VERSION = 1
private const val MAX_NODES = 8192
private const val MAX_DEPTH = 256
private const val MAX_STRING_BYTES = 1 shl 20

private fun truncateUtf8(bytes: ByteArray, maxBytes: Int): ByteArray {
    if (bytes.size <= maxBytes) return bytes
    var end = maxBytes
    while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--
    return bytes.copyOf(end)
}

internal fun encodeAccessibilitySnapshot(snapshot: AccessibilitySnapshot): ByteArray {
    val fitted = snapshot.fitSnapshot()
    val writer = SnapshotWriter()
    writer.writeInt(SNAPSHOT_MAGIC)
    writer.writeInt(SNAPSHOT_VERSION)
    writer.writeInt(fitted.pixelWidth)
    writer.writeInt(fitted.pixelHeight)
    fitted.root?.let { node ->
        writer.writeBoolean(true)
        writer.writeNode(node)
    } ?: writer.writeBoolean(false)
    return writer.toByteArray()
}

private fun AccessibilitySnapshot.fitSnapshot(): AccessibilitySnapshot {
    val budget = SnapshotBudget()
    fun fit(node: AccessibilitySnapshotNode, depth: Int): AccessibilitySnapshotNode? {
        if (depth > MAX_DEPTH || budget.nodes >= MAX_NODES) return null
        budget.nodes++
        val fittedChildren = ArrayList<AccessibilitySnapshotNode>(node.children.size.coerceAtMost(16))
        for (child in node.children) {
            if (budget.nodes >= MAX_NODES) break
            fit(child, depth + 1)?.let(fittedChildren::add)
        }
        return node.copy(children = fittedChildren)
    }
    return AccessibilitySnapshot(
        pixelWidth = pixelWidth.coerceAtLeast(0),
        pixelHeight = pixelHeight.coerceAtLeast(0),
        root = root?.let { fit(it, 0) },
    )
}

internal fun decodeAccessibilitySnapshot(bytes: ByteArray): AccessibilitySnapshot? = runCatching {
    val reader = SnapshotReader(bytes)
    if (reader.readInt() != SNAPSHOT_MAGIC) return null
    if (reader.readInt() != SNAPSHOT_VERSION) return null
    val width = reader.readInt()
    val height = reader.readInt()
    if (width < 0 || height < 0) return null
    val root = if (reader.readBoolean()) reader.readNode(depth = 0, nodes = IntArray(1)) else null
    if (!reader.atEnd()) return null
    AccessibilitySnapshot(width, height, root)
}.getOrNull()

private class SnapshotWriter {
    private var buffer = ByteArray(256)
    private var size = 0

    private fun ensure(extra: Int) {
        if (size + extra <= buffer.size) return
        var next = buffer.size * 2
        while (next < size + extra) next *= 2
        buffer = buffer.copyOf(next)
    }

    fun writeByte(value: Int) {
        ensure(1)
        buffer[size++] = value.toByte()
    }

    fun writeBoolean(value: Boolean) = writeByte(if (value) 1 else 0)

    fun writeInt(value: Int) {
        ensure(4)
        buffer[size++] = (value ushr 24).toByte()
        buffer[size++] = (value ushr 16).toByte()
        buffer[size++] = (value ushr 8).toByte()
        buffer[size++] = value.toByte()
    }

    fun writeLong(value: Long) {
        ensure(8)
        for (shift in 56 downTo 0 step 8) buffer[size++] = (value ushr shift).toByte()
    }

    fun writeFloat(value: Float) = writeInt(value.toRawBits())

    fun writeNullableInt(value: Int?) {
        if (value == null) {
            writeBoolean(false)
        } else {
            writeBoolean(true)
            writeInt(value)
        }
    }

    fun writeNullableBoolean(value: Boolean?) {
        if (value == null) {
            writeByte(0)
        } else {
            writeByte(if (value) 2 else 1)
        }
    }

    fun writeString(value: String?) {
        if (value == null) {
            writeBoolean(false)
            return
        }
        writeBoolean(true)
        val bytes = truncateUtf8(value.encodeToByteArray(), MAX_STRING_BYTES)
        writeInt(bytes.size)
        ensure(bytes.size)
        bytes.copyInto(buffer, size)
        size += bytes.size
    }

    fun writeNode(node: AccessibilitySnapshotNode) {
        writeLong(node.id)
        writeString(node.tag)
        writeFloat(node.left)
        writeFloat(node.top)
        writeFloat(node.right)
        writeFloat(node.bottom)
        writeInt(node.role?.ordinal ?: -1)
        writeString(node.label)
        writeString(node.contentDescription)
        writeString(node.stateDescription)
        writeString(node.text)
        writeString(node.editableText)
        writeString(node.inputText)
        writeString(node.error)
        writeString(node.paneTitle)
        writeInt(node.liveRegion?.ordinal ?: -1)
        writeNullableBoolean(node.selected)
        writeNullableBoolean(node.disabled)
        writeNullableBoolean(node.checked)
        writeNullableBoolean(node.toggleableState)
        writeBoolean(node.heading)
        writeBoolean(node.editable)
        writeBoolean(node.password)
        writeBoolean(node.focused)
        writeNullableInt(node.maxTextLength)
        val progress = node.progress
        if (progress == null) {
            writeBoolean(false)
        } else {
            writeBoolean(true)
            writeFloat(progress.current)
            writeFloat(progress.rangeStart)
            writeFloat(progress.rangeEnd)
            writeInt(progress.steps)
            writeInt(progress.mode.ordinal)
        }
        val collection = node.collection
        if (collection == null) {
            writeBoolean(false)
        } else {
            writeBoolean(true)
            writeInt(collection.rowCount)
            writeInt(collection.columnCount)
            writeBoolean(collection.hierarchical)
        }
        val item = node.collectionItem
        if (item == null) {
            writeBoolean(false)
        } else {
            writeBoolean(true)
            writeInt(item.rowIndex)
            writeInt(item.rowSpan)
            writeInt(item.columnIndex)
            writeInt(item.columnSpan)
        }
        writeScroll(node.verticalScroll)
        writeScroll(node.horizontalScroll)
        writeString(node.editorText)
        writeInt(node.editorSelectionStart)
        writeInt(node.editorSelectionEnd)
        val actions = node.actions
        writeBoolean(actions.click)
        writeBoolean(actions.longClick)
        writeBoolean(actions.dismiss)
        writeBoolean(actions.copy)
        writeBoolean(actions.paste)
        writeBoolean(actions.cut)
        writeBoolean(actions.selectAll)
        writeBoolean(actions.imeAction)
        writeBoolean(actions.setText)
        writeBoolean(actions.insertText)
        writeBoolean(actions.focus)
        writeBoolean(actions.scrollBy)
        writeInt(actions.customActions.size)
        actions.customActions.forEach(::writeString)
        writeInt(node.children.size)
        node.children.forEach(::writeNode)
    }

    private fun writeScroll(scroll: AccessibilitySnapshotScroll?) {
        if (scroll == null) {
            writeBoolean(false)
        } else {
            writeBoolean(true)
            writeFloat(scroll.current)
            writeFloat(scroll.max)
            writeBoolean(scroll.reverse)
        }
    }

    fun toByteArray(): ByteArray = buffer.copyOf(size)
}

private class SnapshotReader(private val bytes: ByteArray) {
    private var position = 0

    fun atEnd(): Boolean = position == bytes.size

    private fun need(count: Int) {
        if (count < 0 || position + count > bytes.size) error("Truncated accessibility snapshot")
    }

    fun readByte(): Int {
        need(1)
        return bytes[position++].toInt() and 0xFF
    }

    fun readBoolean(): Boolean = when (val value = readByte()) {
        0 -> false
        1 -> true
        else -> error("Invalid boolean $value")
    }

    fun readInt(): Int {
        need(4)
        val value = ((bytes[position].toInt() and 0xFF) shl 24) or
            ((bytes[position + 1].toInt() and 0xFF) shl 16) or
            ((bytes[position + 2].toInt() and 0xFF) shl 8) or
            (bytes[position + 3].toInt() and 0xFF)
        position += 4
        return value
    }

    fun readLong(): Long {
        need(8)
        var value = 0L
        repeat(8) { value = (value shl 8) or (bytes[position++].toLong() and 0xFF) }
        return value
    }

    fun readFloat(): Float = Float.fromBits(readInt())

    fun readNullableInt(): Int? = if (readBoolean()) readInt() else null

    fun readNullableBoolean(): Boolean? = when (val value = readByte()) {
        0 -> null
        1 -> false
        2 -> true
        else -> error("Invalid nullable boolean $value")
    }

    fun readString(): String? {
        if (!readBoolean()) return null
        val size = readInt()
        if (size < 0 || size > MAX_STRING_BYTES) error("Invalid string size $size")
        need(size)
        val value = bytes.decodeToString(position, position + size, throwOnInvalidSequence = true)
        position += size
        return value
    }

    private fun readEnumOrdinal(size: Int): Int {
        val ordinal = readInt()
        if (ordinal < -1 || ordinal >= size) error("Invalid enum ordinal $ordinal")
        return ordinal
    }

    fun readNode(depth: Int, nodes: IntArray): AccessibilitySnapshotNode {
        if (depth > MAX_DEPTH) error("Semantics tree is too deep")
        if (++nodes[0] > MAX_NODES) error("Semantics tree is too large")
        val id = readLong()
        val tag = readString() ?: error("Missing semantics tag")
        val left = readFloat()
        val top = readFloat()
        val right = readFloat()
        val bottom = readFloat()
        val role = readEnumOrdinal(SemanticsRole.entries.size).let { if (it < 0) null else SemanticsRole.entries[it] }
        val label = readString()
        val contentDescription = readString()
        val stateDescription = readString()
        val text = readString()
        val editableText = readString()
        val inputText = readString()
        val error = readString()
        val paneTitle = readString()
        val liveRegion = readEnumOrdinal(LiveRegionMode.entries.size).let {
            if (it < 0) null else LiveRegionMode.entries[it]
        }
        val selected = readNullableBoolean()
        val disabled = readNullableBoolean()
        val checked = readNullableBoolean()
        val toggleableState = readNullableBoolean()
        val heading = readBoolean()
        val editable = readBoolean()
        val password = readBoolean()
        val focused = readBoolean()
        val maxTextLength = readNullableInt()
        val progress = if (readBoolean()) {
            val current = readFloat()
            val rangeStart = readFloat()
            val rangeEnd = readFloat()
            val steps = readInt()
            val modeOrdinal = readEnumOrdinal(ProgressBarMode.entries.size)
            if (modeOrdinal < 0) error("Missing progress mode")
            AccessibilitySnapshotProgress(
                current = current,
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                steps = steps,
                mode = ProgressBarMode.entries[modeOrdinal],
            )
        } else null
        val collection = if (readBoolean()) {
            CollectionInfo(readInt(), readInt(), readBoolean())
        } else null
        val collectionItem = if (readBoolean()) {
            CollectionItemInfo(readInt(), readInt(), readInt(), readInt())
        } else null
        val verticalScroll = readScroll()
        val horizontalScroll = readScroll()
        val editorText = readString()
        val editorSelectionStart = readInt()
        val editorSelectionEnd = readInt()
        val actions = AccessibilitySnapshotActions(
            click = readBoolean(),
            longClick = readBoolean(),
            dismiss = readBoolean(),
            copy = readBoolean(),
            paste = readBoolean(),
            cut = readBoolean(),
            selectAll = readBoolean(),
            imeAction = readBoolean(),
            setText = readBoolean(),
            insertText = readBoolean(),
            focus = readBoolean(),
            scrollBy = readBoolean(),
            customActions = List(readCount()) { readString() ?: error("Missing custom action label") },
        )
        val children = List(readCount()) { readNode(depth + 1, nodes) }
        return AccessibilitySnapshotNode(
            id = id,
            tag = tag,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            role = role,
            label = label,
            contentDescription = contentDescription,
            stateDescription = stateDescription,
            text = text,
            editableText = editableText,
            inputText = inputText,
            error = error,
            paneTitle = paneTitle,
            liveRegion = liveRegion,
            selected = selected,
            disabled = disabled,
            checked = checked,
            toggleableState = toggleableState,
            heading = heading,
            editable = editable,
            password = password,
            focused = focused,
            maxTextLength = maxTextLength,
            progress = progress,
            collection = collection,
            collectionItem = collectionItem,
            verticalScroll = verticalScroll,
            horizontalScroll = horizontalScroll,
            editorText = editorText,
            editorSelectionStart = editorSelectionStart,
            editorSelectionEnd = editorSelectionEnd,
            actions = actions,
            children = children,
        )
    }

    private fun readScroll(): AccessibilitySnapshotScroll? = if (readBoolean()) {
        AccessibilitySnapshotScroll(readFloat(), readFloat(), readBoolean())
    } else null

    private fun readCount(): Int {
        val count = readInt()
        if (count < 0 || count > MAX_NODES) error("Invalid list size $count")
        return count
    }
}
