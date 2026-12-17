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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.remember

/** The selection range inside one registered selectable text node. */
data class Selection(
    val selectableId: Long,
    val start: Int,
    val end: Int,
) {
    val min: Int get() = minOf(start, end)
    val max: Int get() = maxOf(start, end)
    val isCollapsed: Boolean get() = start == end
}

/** Exposes programmatic text selection for a [SelectionContainer] subtree. */
interface SelectionRegistrar {

    /** The current selection, or null when nothing is selected. */
    val selection: Selection?

    /** Whether a non-empty range is selected. */
    val hasSelection: Boolean get() = selection?.let { !it.isCollapsed } ?: false

    /** Returns the selected text, preserving annotated spans where available. */
    fun getSelectedText(): AnnotatedString?

    /** Copies the selected text through the clipboard available to the container. */
    fun copySelection(): Boolean

    /** Clears the current selection. */
    fun clearSelection()

    /** Selects all text of the first selectable node in the container. */
    fun selectAll()
}

/** Property view of [SelectionRegistrar.getSelectedText]. */
val SelectionRegistrar.selectedText: AnnotatedString? get() = getSelectedText()

/** The selection registrar provided to the subtree of a [SelectionContainer]. */
val LocalSelectionRegistrar = compositionLocalOf<SelectionRegistrar?> { null }

/** Highlight color used behind selected glyphs. */
internal val SelectionHighlightColor: Color = Color(0x5533B5E5u)

/** Internal contract implemented by text nodes that take part in container selection. */
internal interface SelectableTextNode {
    val selectableNode: UiNode
    fun selectableContent(): AnnotatedString

    /**
     * Maps a root-space position to a UTF-16 offset in [selectableContent].
     * When [clamped] is false, positions outside the rendered text return null.
     */
    fun selectionOffsetAt(rootPosition: Offset, clamped: Boolean): Int?

    /** Local rectangles covering [range], in the node's content coordinates. */
    fun selectionRects(range: TextRange): List<Rect>
}

internal interface SelectionRegistry : SelectionRegistrar {
    fun register(node: SelectableTextNode)
    fun unregister(node: SelectableTextNode)
}

internal class SelectionDrag {
    var active: Boolean = false
    var selectableId: Long = -1
    var anchor: Int = 0
}

internal class SelectionRegistrarImpl(private val composition: UiComposition) :
    SelectionRegistry, SelectionRegistrar {

    private val nodes = ArrayList<SelectableTextNode>()
    private var currentSelection: Selection? = null
    private val drag = SelectionDrag()

    var clipboard: ClipboardManager? = null

    override val selection: Selection?
        get() {
            pruneDeadNodes()
            return currentSelection
        }

    private fun isLive(node: SelectableTextNode): Boolean =
        composition.layoutFrame <= 1L ||
            node.selectableNode.placedFrame == composition.layoutFrame

    private fun pruneDeadNodes() {
        val frame = composition.layoutFrame
        if (frame <= 1L) return
        nodes.removeAll { it.selectableNode.placedFrame >= 0L && it.selectableNode.placedFrame < frame }
        val selected = currentSelection
        if (selected != null && nodes.none {
                it.selectableNode.semanticsId == selected.selectableId && isLive(it)
            }
        ) {
            currentSelection = null
            drag.active = false
        }
    }

    override fun register(node: SelectableTextNode) {
        if (nodes.none { it === node }) nodes.add(node)
        if (composition.layoutFrame > 1L) {
            nodes.removeAll { it !== node && it.selectableNode.placedFrame >= 0L &&
                it.selectableNode.placedFrame < composition.layoutFrame }
            val selected = currentSelection
            if (selected != null && nodes.none {
                    it.selectableNode.semanticsId == selected.selectableId && isLive(it)
                }
            ) {
                currentSelection = null
                drag.active = false
            }
        }
    }

    override fun unregister(node: SelectableTextNode) {
        nodes.removeAll { it === node }
        if (currentSelection?.selectableId == node.selectableNode.semanticsId) clearSelection()
    }

    private fun liveNodes(): List<SelectableTextNode> {
        pruneDeadNodes()
        return if (composition.layoutFrame <= 1L) nodes.toList()
        else nodes.filter { isLive(it) }
    }

    private fun nodeById(id: Long): SelectableTextNode? {
        pruneDeadNodes()
        return nodes.firstOrNull { it.selectableNode.semanticsId == id }
    }

    override fun getSelectedText(): AnnotatedString? {
        pruneDeadNodes()
        val selected = currentSelection ?: return null
        if (selected.isCollapsed) return null
        val node = nodeById(selected.selectableId) ?: return null
        val content = node.selectableContent()
        val start = selected.min.coerceIn(0, content.length)
        val end = selected.max.coerceIn(start, content.length)
        if (start == end) return null
        return content.subSequence(start, end)
    }

    override fun copySelection(): Boolean {
        val text = getSelectedText() ?: return false
        val manager = clipboard ?: return false
        manager.setText(text)
        return true
    }

    override fun clearSelection() {
        if (currentSelection == null) return
        currentSelection = null
        drag.active = false
        composition.requestFrame()
    }

    override fun selectAll() {
        val node = liveNodes().firstOrNull() ?: return
        val length = node.selectableContent().length
        setSelection(node.selectableNode.semanticsId, 0, length)
    }

    internal fun setSelection(selectableId: Long, start: Int, end: Int) {
        pruneDeadNodes()
        val contentLength = nodeById(selectableId)?.selectableContent()?.length ?: return
        val next = Selection(
            selectableId,
            start.coerceIn(0, contentLength),
            end.coerceIn(0, contentLength),
        )
        if (next == currentSelection) return
        currentSelection = next
        composition.requestFrame()
    }

    internal fun beginSelection(position: Offset, dragState: SelectionDrag = drag) {
        val hit = liveNodes().mapNotNull { node ->
            node.selectionOffsetAt(position, clamped = false)?.let { node to it }
        }.firstOrNull()
        if (hit == null) {
            dragState.active = false
            clearSelection()
            return
        }
        val (node, offset) = hit
        dragState.active = true
        dragState.selectableId = node.selectableNode.semanticsId
        dragState.anchor = offset
        setSelection(dragState.selectableId, offset, offset)
    }

    internal fun dragSelection(position: Offset, dragState: SelectionDrag = drag) {
        if (!dragState.active) return
        val node = nodeById(dragState.selectableId)
        if (node == null) {
            dragState.active = false
            return
        }
        val offset = node.selectionOffsetAt(position, clamped = true) ?: return
        setSelection(dragState.selectableId, dragState.anchor, offset)
    }

    internal fun endSelection() {
        drag.active = false
    }
}

@Composable
fun rememberSelectionRegistrar(): SelectionRegistrar {
    val composition = currentUiScope.composition
    return remember { SelectionRegistrarImpl(composition) }
}

private val SelectionContainerPolicy = MeasurePolicy { scope, measurables, constraints ->
    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placeables = measurables.map { it.measure(childConstraints) }
    val width = constraints.constrainWidth(placeables.maxOfOrNull { it.width } ?: constraints.minWidth)
    val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: constraints.minHeight)
    scope.layout(width, height) { originX, originY ->
        placeables.forEach { placeable -> placeable.place(originX, originY) }
    }
}

/**
 * Hosts selectable [Text]/[BasicText] content. Pointer drags select text,
 * Ctrl/Cmd+C copies it through [LocalClipboardManager], and contained text
 * nodes draw selection highlights through the provided registrar.
 */
@Composable
fun SelectionContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val registrar = rememberSelectionRegistrar()
    SelectionContainer(modifier = modifier, registrar = registrar, content = content)
}

/** [SelectionContainer] with a caller-supplied registrar, useful for programmatic selection access. */
@Composable
fun SelectionContainer(
    modifier: Modifier = Modifier,
    registrar: SelectionRegistrar,
    content: @Composable () -> Unit,
) {
    val composition = currentUiScope.composition
    val clipboard = LocalClipboardManager.current
    if (registrar is SelectionRegistrarImpl) {
        registrar.clipboard = clipboard
    }
    val interactionSource = remember { MutableInteractionSource() }
    val node = currentUiScope.obtainLayout("SelectionContainer", SelectionContainerPolicy)
    node.measurePolicy = SelectionContainerPolicy
    val interactive = registrar as? SelectionRegistrarImpl
    var composedModifier = modifier
    if (interactive != null) {
        composedModifier = composedModifier
            .pointerInput { change ->
                when (change.type) {
                    PointerEventType.Press -> if (change.button == PointerButton.Primary) {
                        interactive.beginSelection(change.position)
                    }
                    PointerEventType.Move -> if (change.pressed) {
                        interactive.dragSelection(change.position)
                    }
                    PointerEventType.Release -> interactive.endSelection()
                    else -> Unit
                }
            }
            .onKeyEvent { event ->
                if (!event.isPressed) return@onKeyEvent false
                val primary = event.isCtrlPressed || event.isMetaPressed
                when (event.key) {
                    Key.C -> if (primary) registrar.copySelection() else false
                    Key.A -> if (primary) {
                        registrar.selectAll()
                        true
                    } else {
                        false
                    }
                    Key.Escape -> if (registrar.hasSelection) {
                        registrar.clearSelection()
                        true
                    } else {
                        false
                    }
                    else -> false
                }
            }
    }
    node.modifier = composedModifier.focusable(enabled = true, interactionSource = interactionSource)
    CompositionLocalProvider(LocalSelectionRegistrar provides registrar) {
        node.composeChildren(content)
    }
}

/** Shared highlight rectangles for a range of [TextNode] layout lines. */
internal fun plainTextSelectionRects(
    layout: cn.enaium.compencil.graphics.text.TextLayout,
    text: String,
    style: cn.enaium.compencil.graphics.text.TextStyle,
    measurer: cn.enaium.compencil.graphics.text.TextMeasurer,
    range: TextRange,
): List<Rect> {
    if (layout.lines.isEmpty() || range.collapsed) return emptyList()
    val from = range.min
    val to = range.max
    val result = ArrayList<Rect>(2)
    var offset = 0
    for (line in layout.lines) {
        val start = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
        else text.indexOf(line.text, offset).takeIf { it >= 0 } ?: offset
        val end = (if (line.sourceEnd >= 0) line.sourceEnd else start + line.text.length).coerceIn(start, text.length)
        val selStart = maxOf(from, start)
        val selEnd = minOf(to, end)
        if (selStart < selEnd) {
            fun x(index: Int): Float = when (index) {
                start -> 0f
                end -> line.width.toFloat()
                else -> measurer.measureAdvance(text.substring(start, index), style)
            }
            val left = line.left + x(selStart)
            val right = line.left + x(selEnd)
            result.add(Rect(left, line.top.toFloat(), right, (line.top + layout.lineHeight).toFloat()))
        }
        offset = end
        if (text.getOrNull(offset) == '\n') offset++
    }
    return result
}

/** Maps a root-space position onto a plain [TextNode]'s measured lines. */
internal fun plainTextOffsetAt(
    position: Offset,
    contentX: Int,
    contentY: Int,
    width: Int,
    height: Int,
    layout: cn.enaium.compencil.graphics.text.TextLayout,
    text: String,
    style: cn.enaium.compencil.graphics.text.TextStyle,
    measurer: cn.enaium.compencil.graphics.text.TextMeasurer,
    density: Density,
    clamped: Boolean,
): Int? {
    if (layout.lines.isEmpty()) return if (clamped) 0 else null
    val localX = position.x - contentX
    val localY = position.y - contentY
    if (!clamped) {
        if (localY < 0f || localY > height.toFloat()) return null
        if (localX < 0f || localX > width.toFloat()) return null
    }
    val lineIndex = ((localY / layout.lineHeight.coerceAtLeast(1)).toInt())
        .coerceIn(layout.lines.indices)
    var offset = 0
    for (i in 0..lineIndex) {
        val line = layout.lines[i]
        val start = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
        else text.indexOf(line.text, offset).takeIf { it >= 0 } ?: offset
        val end = (if (line.sourceEnd >= 0) line.sourceEnd else start + line.text.length).coerceIn(start, text.length)
        if (i == lineIndex) {
            val x = localX - line.left
            fun advance(index: Int): Float = when (index) {
                start -> 0f
                end -> line.width.toFloat()
                else -> measurer.measureAdvance(text.substring(start, index), style)
            }
            var low = start
            var high = end
            while (low < high) {
                val middle = text.boundary(low + (high - low) / 2).coerceAtLeast(low)
                val next = text.nextBoundary(middle).coerceAtMost(high)
                if (x < (advance(middle) + advance(next)) / 2f) high = middle else low = next
            }
            return text.boundary(low)
        }
        offset = end
        if (text.getOrNull(offset) == '\n') offset++
    }
    return text.boundary(offset)
}
