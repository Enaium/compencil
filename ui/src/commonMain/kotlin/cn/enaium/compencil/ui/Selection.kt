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
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import kotlin.math.roundToInt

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

    /** All selectable texts currently registered in the container. */
    val selectableTexts: List<AnnotatedString> get() = emptyList()

    /** Selects [range] in the first selectable node. */
    fun select(range: TextRange) {
        selectAll()
    }

    /** Extends the current selection by one word. */
    fun extendSelectionByWord() = Unit

    /** Monotonic revision used by wrapper state to observe selection changes. */
    val selectionVersion: Int get() = 0

    /** Current selection range, when one is active. */
    val selectedRange: TextRange? get() = null
}

/** Property view of [SelectionRegistrar.getSelectedText]. */
val SelectionRegistrar.selectedText: AnnotatedString? get() = getSelectedText()

/** The selection registrar provided to the subtree of a [SelectionContainer]. */
val LocalSelectionRegistrar = compositionLocalOf<SelectionRegistrar?> { null }

/** Highlight color used behind selected glyphs. */
internal val SelectionHighlightColor: Color = Color(0x5533B5E5u)

/** Colors used to paint selection highlights and drag handles. */
data class SelectionColors(
    val handleColor: Color,
    val backgroundColor: Color,
)

/** Selection colors used by text selection drawing. */
val LocalSelectionColors = compositionLocalOf {
    SelectionColors(
        handleColor = Color(0xFF6750A4u),
        backgroundColor = SelectionHighlightColor,
    )
}

/** Internal contract implemented by text nodes that take part in container selection. */
internal interface SelectableTextNode {
    val selectableNode: UiNode
    var selectionRegistrar: SelectionRegistrar?
    fun selectableContent(): AnnotatedString

    /**
     * Maps a root-space position to a UTF-16 offset in [selectableContent].
     * When [clamped] is false, positions outside the rendered text return null.
     */
    fun selectionOffsetAt(rootPosition: Offset, clamped: Boolean): Int?

    /** Local rectangles covering [range], in the node's content coordinates. */
    fun selectionRects(range: TextRange): List<Rect>

    /** Local anchor for a selection handle at [offset], in the node's content coordinates. */
    fun selectionHandlePosition(offset: Int): Offset? {
        val content = selectableContent().text
        if (content.isEmpty()) return null
        val clamped = offset.coerceIn(0, content.length)
        if (clamped < content.length) {
            val from = content.boundary(clamped)
            val to = content.nextBoundary(from)
            val rect = selectionRects(TextRange(from, to)).firstOrNull() ?: return null
            return Offset(rect.left, rect.bottom)
        }
        val from = content.boundary((content.length - 1).coerceAtLeast(0))
        val to = content.boundary(content.length)
        val rect = selectionRects(TextRange(from, to)).lastOrNull() ?: return null
        return Offset(rect.right, rect.bottom)
    }
}

/** Which end of the active selection a drag handle controls. */
internal enum class SelectionHandle {
    Start,
    End,
}

/** Which handle is being dragged and the offset held fixed at the other end. */
internal class SelectionHandleDrag {
    var handle: SelectionHandle? = null
    var anchor: Int = 0
    var selectableId: Long = -1
}

 internal interface SelectionRegistry : SelectionRegistrar {
    fun register(node: SelectableTextNode)
    fun unregister(node: SelectableTextNode)
}

internal fun SelectableTextNode.updateSelectionRegistrar(registrar: SelectionRegistrar?) {
    val previous = selectionRegistrar
    if (previous === registrar) {
        (registrar as? SelectionRegistry)?.register(this)
        return
    }
    (previous as? SelectionRegistry)?.unregister(this)
    selectionRegistrar = registrar
    (registrar as? SelectionRegistry)?.register(this)
}

internal class SelectionDrag {
    var active: Boolean = false
    var selectableId: Long = -1
    var anchor: Int = 0
}

internal class SelectionRegistrarImpl(private val composition: UiComposition) :
    SelectionRegistry, SelectionRegistrar {

    private val nodes = ArrayList<SelectableTextNode>()
    private val nodeContents = HashMap<SelectableTextNode, String>()
    private val selectionState = mutableStateOf<Selection?>(null)
    private var selectionRevision by mutableStateOf(0)
    private val drag = SelectionDrag()
    private val handleDrag = SelectionHandleDrag()

    override val selectionVersion: Int get() = selectionRevision

    override val selectedRange: TextRange?
        get() = selectionState.value?.let { TextRange(it.min, it.max) }

    var clipboard: ClipboardManager? = null

    internal val activeSelection: Selection?
        get() = selectionState.value

    override val selection: Selection?
        get() {
            pruneDeadNodes()
            return selectionState.value
        }

    private fun isLive(node: SelectableTextNode): Boolean =
        composition.layoutFrame <= 1L ||
            node.selectableNode.placedFrame == composition.layoutFrame

    private fun pruneDeadNodes() {
        val frame = composition.layoutFrame
        if (frame <= 1L) return
        val dead = nodes.filter { it.selectableNode.placedFrame >= 0L && it.selectableNode.placedFrame < frame }
        if (dead.isNotEmpty()) {
            nodes.removeAll(dead)
            for (node in dead) nodeContents.remove(node)
            selectionRevision++
        }
        val selected = selectionState.value
        if (selected != null && nodes.none {
                it.selectableNode.semanticsId == selected.selectableId && isLive(it)
            }
        ) {
            selectionState.value = null
            selectionRevision++
            drag.active = false
            handleDrag.handle = null
        }
    }

    override fun register(node: SelectableTextNode) {
        val content = node.selectableContent().text
        val existing = nodes.any { it === node }
        val previousContent = nodeContents.put(node, content)
        if (!existing) {
            nodes.add(node)
            selectionRevision++
            if (composition.layoutFrame > 1L) {
                val frame = composition.layoutFrame
                val dead = nodes.filter {
                    it !== node && it.selectableNode.placedFrame >= 0L &&
                        it.selectableNode.placedFrame < frame
                }
                if (dead.isNotEmpty()) {
                    nodes.removeAll(dead)
                    for (deadNode in dead) nodeContents.remove(deadNode)
                    selectionRevision++
                }
                val selected = selectionState.value
                if (selected != null && nodes.none {
                        it.selectableNode.semanticsId == selected.selectableId && isLive(it)
                    }
                ) {
                    selectionState.value = null
                    selectionRevision++
                    drag.active = false
                    handleDrag.handle = null
                }
            }
        } else if (previousContent != content) {
            selectionRevision++
        }
    }

    override fun unregister(node: SelectableTextNode) {
        val removed = nodes.removeAll { it === node }
        nodeContents.remove(node)
        if (removed) {
            selectionRevision++
            if (selectionState.value?.selectableId == node.selectableNode.semanticsId) clearSelection()
        }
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
        val selected = selectionState.value ?: return null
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
        if (selectionState.value == null) return
        selectionState.value = null
        selectionRevision++
        drag.active = false
        handleDrag.handle = null
        composition.requestFrame()
    }

    override fun selectAll() {
        val node = liveNodes().firstOrNull() ?: return
        val length = node.selectableContent().length
        setSelection(node.selectableNode.semanticsId, 0, length)
    }

    override val selectableTexts: List<AnnotatedString>
        get() = liveNodes().map { it.selectableContent() }

    override fun select(range: TextRange) {
        val node = liveNodes().firstOrNull() ?: return
        setSelection(node.selectableNode.semanticsId, range.start, range.end)
    }

    override fun extendSelectionByWord() {
        val current = selectionState.value
        val node = current?.let { nodeById(it.selectableId) } ?: liveNodes().firstOrNull() ?: return
        val content = node.selectableContent().text
        if (content.isEmpty()) return
        val nodeId = node.selectableNode.semanticsId
        if (current == null || current.selectableId != nodeId) {
            val firstWord = content.indexOfFirst { it.isWordCharacter() }
            val offset = if (firstWord < 0) 0 else firstWord
            val range = wordRangeAt(content, offset) ?: return
            setSelection(nodeId, range.start, range.end)
            return
        }
        val end = current.max
        val currentWord = wordRangeAt(content, end)
        val nextWordEnd = if (currentWord != null && currentWord.end > end && currentWord.start < end) {
            currentWord.end
        } else {
            var cursor = end
            while (cursor < content.length && !content[cursor].isWordCharacter()) cursor++
            if (cursor >= content.length) return
            wordRangeAt(content, cursor)?.end ?: return
        }
        if (nextWordEnd > end) {
            setSelection(nodeId, current.min, nextWordEnd)
        }
    }

    internal fun setSelection(selectableId: Long, start: Int, end: Int) {
        pruneDeadNodes()
        val contentLength = nodeById(selectableId)?.selectableContent()?.length ?: return
        val next = Selection(
            selectableId,
            start.coerceIn(0, contentLength),
            end.coerceIn(0, contentLength),
        )
        if (next == selectionState.value) return
        selectionState.value = next
        selectionRevision++
        composition.requestFrame()
    }

    internal fun selectWordAt(position: Offset): Boolean {
        val hit = liveNodes().mapNotNull { node ->
            node.selectionOffsetAt(position, clamped = false)?.let { node to it }
        }.firstOrNull() ?: return false
        val (node, offset) = hit
        val range = wordRangeAt(node.selectableContent().text, offset) ?: return false
        drag.active = false
        handleDrag.handle = null
        setSelection(node.selectableNode.semanticsId, range.start, range.end)
        return true
    }

    internal fun selectionBoundsInRoot(): Rect? {
        val selected = selectionState.value ?: return null
        if (selected.isCollapsed) return null
        val node = nodeById(selected.selectableId) ?: return null
        val rects = node.selectionRects(TextRange(selected.min, selected.max))
        if (rects.isEmpty()) return null
        val offsetX = node.selectableNode.contentX.toFloat()
        val offsetY = node.selectableNode.contentY.toFloat()
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        for (rect in rects) {
            left = minOf(left, rect.left + offsetX)
            top = minOf(top, rect.top + offsetY)
            right = maxOf(right, rect.right + offsetX)
            bottom = maxOf(bottom, rect.bottom + offsetY)
        }
        return if (left <= right && top <= bottom) Rect(left, top, right, bottom) else null
    }

    internal fun handlePositionInRoot(handle: SelectionHandle): Offset? {
        val selected = selectionState.value ?: return null
        if (selected.isCollapsed) return null
        val node = nodeById(selected.selectableId) ?: return null
        val offset = if (handle == SelectionHandle.Start) selected.min else selected.max
        val local = node.selectionHandlePosition(offset) ?: return null
        return Offset(
            local.x + node.selectableNode.contentX,
            local.y + node.selectableNode.contentY,
        )
    }

    @Suppress("UNUSED_PARAMETER")
    internal fun beginHandleDrag(handle: SelectionHandle, position: Offset): Boolean {
        val selected = selectionState.value ?: return false
        if (selected.isCollapsed) return false
        handlePositionInRoot(handle) ?: return false
        handleDrag.handle = handle
        handleDrag.anchor = if (handle == SelectionHandle.Start) selected.max else selected.min
        handleDrag.selectableId = selected.selectableId
        drag.active = false
        return true
    }

    internal fun dragHandle(position: Offset) {
        handleDrag.handle ?: return
        val node = nodeById(handleDrag.selectableId) ?: run {
            endHandleDrag()
            return
        }
        val offset = node.selectionOffsetAt(position, clamped = true) ?: return
        setSelection(handleDrag.selectableId, handleDrag.anchor, offset)
    }

    internal fun endHandleDrag() {
        handleDrag.handle = null
        handleDrag.selectableId = -1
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
    val gesture = remember { SelectionGesture() }
    val doubleTapSlop = with(LocalDensity.current) { 24.dp.toPx() }
    var composedModifier = modifier
    if (interactive != null) {
        composedModifier = composedModifier
            .pointerInput { change ->
                when (change.type) {
                    PointerEventType.Press -> if (change.button == PointerButton.Primary) {
                        val now = change.uptimeMillis
                        val current = interactive.activeSelection
                        val dx = change.position.x - gesture.lastPressPosition.x
                        val dy = change.position.y - gesture.lastPressPosition.y
                        val isDouble = current != null && current.isCollapsed &&
                            gesture.lastPressTime != 0L &&
                            now - gesture.lastPressTime <= ViewConfiguration.Default.doubleTapTimeoutMillis &&
                            dx * dx + dy * dy <= doubleTapSlop * doubleTapSlop
                        if (isDouble && interactive.selectWordAt(change.position)) {
                            gesture.lastPressTime = 0L
                            gesture.lastPressPosition = Offset.Zero
                            gesture.selecting = false
                        } else {
                            gesture.lastPressTime = now
                            gesture.lastPressPosition = change.position
                            gesture.selecting = true
                            interactive.beginSelection(change.position)
                        }
                    }
                    PointerEventType.Move -> if (change.pressed && gesture.selecting) {
                        interactive.dragSelection(change.position)
                    }
                    PointerEventType.Release -> {
                        if (gesture.selecting) interactive.endSelection()
                        gesture.selecting = false
                    }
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
        if (interactive != null) SelectionOverlay(interactive)
    }
}

private class SelectionGesture {
    var selecting: Boolean = false
    var lastPressTime: Long = 0L
    var lastPressPosition: Offset = Offset.Zero
}

private class HandleGesture {
    var active: Boolean = false
}

internal data class SelectionToolbarItem(
    val label: String,
    val onClick: () -> Unit,
)

@Composable
private fun SelectionOverlay(registrar: SelectionRegistrarImpl) {
    val selection = registrar.activeSelection
    if (selection == null || selection.isCollapsed) return
    SelectionToolbarPopup(
        bounds = { registrar.selectionBoundsInRoot() },
        items = listOf(
            SelectionToolbarItem("Copy") {
                if (registrar.copySelection()) registrar.clearSelection()
            },
            SelectionToolbarItem("Select all") { registrar.selectAll() },
        ),
    )
    SelectionHandlePopup(
        anchorPosition = { registrar.handlePositionInRoot(SelectionHandle.Start) },
        onBegin = { position -> registrar.beginHandleDrag(SelectionHandle.Start, position) },
        onDrag = { position -> registrar.dragHandle(position) },
        onEnd = { registrar.endHandleDrag() },
    )
    SelectionHandlePopup(
        anchorPosition = { registrar.handlePositionInRoot(SelectionHandle.End) },
        onBegin = { position -> registrar.beginHandleDrag(SelectionHandle.End, position) },
        onDrag = { position -> registrar.dragHandle(position) },
        onEnd = { registrar.endHandleDrag() },
    )
}

@Composable
internal fun SelectionToolbarPopup(
    bounds: () -> Rect?,
    items: List<SelectionToolbarItem>,
) {
    val density = LocalDensity.current
    val marginPx = with(density) { 8.dp.toPx() }
    val gapPx = with(density) { 8.dp.toPx() }
    val provider = PopupPositionProvider { _, windowSize, _, popupSize ->
        val anchor = bounds()
        if (anchor == null) {
            IntOffset.Zero
        } else {
            val margin = marginPx.roundToInt()
            val maxX = (windowSize.width - marginPx - popupSize.width).roundToInt().coerceAtLeast(margin)
            val maxY = (windowSize.height - marginPx - popupSize.height).roundToInt().coerceAtLeast(margin)
            val centerX = (anchor.left + anchor.right) * 0.5f
            val x = (centerX - popupSize.width * 0.5f).roundToInt().coerceIn(margin, maxX)
            var y = (anchor.top - gapPx - popupSize.height).roundToInt()
            if (y < margin) y = (anchor.bottom + gapPx).roundToInt()
            IntOffset(x, y.coerceIn(margin, maxY))
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = null,
        properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
    ) {
        Row(Modifier.background(Color(0xFF2C2C2E)).padding(horizontal = 4.dp, vertical = 4.dp)) {
            for (item in items) {
                SelectionToolbarAction(item.label, item.onClick)
            }
        }
    }
}

@Composable
private fun SelectionToolbarAction(label: String, onClick: () -> Unit) {
    Box(
        Modifier.semantics {
            this.label = label
            role = SemanticsRole.Button
        }.clickable { onClick() }.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, color = Color.White, style = TextStyle(fontSize = 14.sp), maxLines = 1)
    }
}

@Composable
internal fun SelectionHandlePopup(
    anchorPosition: () -> Offset?,
    onBegin: (Offset) -> Boolean,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit,
) {
    val handleColor = LocalSelectionColors.current.handleColor
    val gesture = remember { HandleGesture() }
    val provider = PopupPositionProvider { _, windowSize, _, popupSize ->
        val anchor = anchorPosition()
        if (anchor == null) {
            IntOffset.Zero
        } else {
            val x = (anchor.x - popupSize.width * 0.5f).roundToInt()
                .coerceIn(0, (windowSize.width - popupSize.width).coerceAtLeast(0))
            val y = anchor.y.roundToInt()
                .coerceIn(0, (windowSize.height - popupSize.height).coerceAtLeast(0))
            IntOffset(x, y)
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = null,
        properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
    ) {
        Box(
            Modifier.size(32.dp, 44.dp).pointerInput { change ->
                when (change.type) {
                    PointerEventType.Press -> if (change.button == PointerButton.Primary) {
                        gesture.active = onBegin(change.position)
                    }
                    PointerEventType.Move -> if (gesture.active && change.pressed) {
                        onDrag(change.position)
                    }
                    PointerEventType.Release -> if (gesture.active) {
                        onEnd()
                        gesture.active = false
                    }
                    else -> Unit
                }
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = with(density) { 6.5.dp.toPx() }
                val stem = with(density) { 2.dp.toPx() }
                val center = Offset(size.width * 0.5f, with(density) { 24.dp.toPx() })
                drawLine(Offset(size.width * 0.5f, 0f), center, handleColor, stem)
                drawCircle(center, radius + with(density) { 1.5.dp.toPx() }, Color.White)
                drawCircle(center, radius, handleColor)
            }
        }
    }
}

@Composable
internal fun FieldSelectionOverlay(node: BasicTextFieldNode) {
    val focused = node.focusState.value
    val selection = node.selectionState.value
    if (!focused || !node.enabled || selection.collapsed) return
    SelectionToolbarPopup(
        bounds = { node.selectionBoundsInRoot() },
        items = listOf(
            SelectionToolbarItem("Cut") {
                node.composition.requestFocus(node)
                if (node.cutSelection()) node.collapseSelection()
            },
            SelectionToolbarItem("Copy") {
                node.composition.requestFocus(node)
                if (node.copySelection()) node.collapseSelection()
            },
            SelectionToolbarItem("Paste") {
                node.composition.requestFocus(node)
                node.pasteFromClipboard()
            },
            SelectionToolbarItem("Select all") {
                node.composition.requestFocus(node)
                node.selectAllText()
            },
        ),
    )
    SelectionHandlePopup(
        anchorPosition = { node.selectionHandlePositionInRoot(SelectionHandle.Start) },
        onBegin = {
            node.composition.requestFocus(node)
            node.beginHandleDrag(SelectionHandle.Start)
        },
        onDrag = { position -> node.dragSelectionHandle(position) },
        onEnd = { node.endHandleDrag() },
    )
    SelectionHandlePopup(
        anchorPosition = { node.selectionHandlePositionInRoot(SelectionHandle.End) },
        onBegin = {
            node.composition.requestFocus(node)
            node.beginHandleDrag(SelectionHandle.End)
        },
        onDrag = { position -> node.dragSelectionHandle(position) },
        onEnd = { node.endHandleDrag() },
    )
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


private fun Char.isWordCharacter(): Boolean = isLetterOrDigit() || this == '_' || this == '\''

internal fun wordRangeAt(text: String, offset: Int): TextRange? {
    if (text.isEmpty()) return null
    var index = offset.coerceIn(0, text.length)
    if (index == text.length) index = text.length - 1
    index = text.boundary(index)
    if (!text[index].isWordCharacter() && index > 0 && text[index - 1].isWordCharacter()) {
        index = text.boundary(index - 1)
    }
    if (text[index].isWordCharacter()) {
        var start = index
        while (start > 0 && text[start - 1].isWordCharacter()) start--
        var end = index + 1
        while (end < text.length && text[end].isWordCharacter()) end++
        val from = text.boundary(start)
        val to = text.boundary(end)
        return if (from < to) TextRange(from, to) else null
    }
    val from = text.boundary(index)
    val to = text.nextBoundary(from)
    return if (from < to) TextRange(from, to) else null
}
