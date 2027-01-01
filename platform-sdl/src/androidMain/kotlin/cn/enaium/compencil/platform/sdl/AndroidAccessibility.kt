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

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.widget.FrameLayout
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDLWindow

internal actual fun createSdlAccessibilityBridge(window: SDLWindow): SdlAccessibilityBridge? =
    AndroidAccessibilityHost.current()?.let(::AndroidAccessibilityBridge)

internal actual fun createSdlPlatformViewHost(window: SDLWindow): SdlPlatformViewHost? = null

private class AndroidAccessibilityBridge(
    private val overlay: AndroidAccessibilityOverlay,
) : SdlAccessibilityBridge {
    override val requiresSync: Boolean get() = overlay.requiresSync

    override fun consumeSyncRequest(): Boolean = overlay.consumeSyncRequest()

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        overlay.submit(root, pixelWidth, pixelHeight)
    }

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        overlay.setActionDispatcher(dispatcher)
    }

    override fun close() {
        overlay.clear()
    }
}

internal object AndroidAccessibilityHost {
    @Volatile
    private var current: AndroidAccessibilityOverlay? = null

    fun install(activity: Activity, parent: ViewGroup): AndroidAccessibilityOverlay {
        val overlay = AndroidAccessibilityOverlay(activity)
        parent.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        current = overlay
        return overlay
    }

    fun uninstall(parent: ViewGroup, overlay: AndroidAccessibilityOverlay) {
        if (current === overlay) current = null
        overlay.release()
        parent.removeView(overlay)
    }

    fun current(): AndroidAccessibilityOverlay? = current
}

/**
 * A transparent virtual accessibility tree layered above the SDL surface.
 * The view itself does not consume touches when touch exploration is off.
 */
internal class AndroidAccessibilityOverlay(
    activity: Activity,
) : View(activity) {

    private val syncLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val accessibilityManager =
        activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    private var pendingSync: Triple<SemanticsNode?, Int, Int>? = null
    private var syncPosted = false
    @Volatile
    private var released = false
    private var lastFingerprint: String? = null
    private var pixelWidth = 1
    private var pixelHeight = 1
    private var rootNode: SemanticsNode? = null
    private var nodes = linkedMapOf<Int, SemanticsNode>()
    private var parents = linkedMapOf<Int, Int>()
    private var rootIds = mutableListOf<Int>()
    private val nodeIds = java.util.IdentityHashMap<SemanticsNode, Int>()
    private var accessibilityFocusedId: Int? = null
    private var hoveredId: Int? = null
    private val fallbackIds = LinkedHashMap<Long, Int>()
    private var nextFallbackId = 0x60000000
    @Volatile
    private var actionDispatcher: (() -> Unit) -> Unit = { it() }
    @Volatile
    private var active = false
    @Volatile
    private var syncRequested = false

    private val provider = object : AccessibilityNodeProvider() {
        override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? =
            if (virtualViewId == HOST_VIEW_ID) hostInfo() else nodeInfo(virtualViewId)

        override fun findAccessibilityNodeInfosByText(
            text: String?,
            virtualViewId: Int,
        ): MutableList<AccessibilityNodeInfo>? {
            if (text.isNullOrEmpty()) return null
            val query = text.lowercase()
            val result = mutableListOf<AccessibilityNodeInfo>()
            val candidates = if (virtualViewId == HOST_VIEW_ID) nodes.keys else nodes[virtualViewId]?.let { collectIds(it) }
            candidates?.forEach { id ->
                val node = nodes[id] ?: return@forEach
                val properties = node.properties
                val haystacks = listOfNotNull(
                    properties.label,
                    properties.text,
                    properties.editableText,
                    properties.contentDescription,
                    node.editor?.text,
                )
                if (haystacks.any { it.lowercase().contains(query) }) nodeInfo(id)?.let(result::add)
            }
            return result.ifEmpty { null }
        }

        override fun findFocus(focus: Int): AccessibilityNodeInfo? = when (focus) {
            AccessibilityNodeInfo.FOCUS_ACCESSIBILITY ->
                accessibilityFocusedId?.let(::nodeInfo)
            AccessibilityNodeInfo.FOCUS_INPUT -> nodes.entries.firstOrNull { it.value.focused }?.key?.let(::nodeInfo)
            else -> null
        }

        override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
            if (virtualViewId == HOST_VIEW_ID) return false
            val node = nodes[virtualViewId] ?: return false
            return performNodeAction(virtualViewId, node, action, arguments)
        }
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        isFocusable = false
        isFocusableInTouchMode = false
        isClickable = false
        isLongClickable = false
        setBackgroundColor(Color.TRANSPARENT)
    }

    fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        actionDispatcher = dispatcher
    }

    internal val requiresSync: Boolean
        get() = active || accessibilityManager?.isEnabled == true

    internal fun consumeSyncRequest(): Boolean {
        val requested = syncRequested
        syncRequested = false
        return requested
    }

    private fun activate() {
        if (!active) active = true
        syncRequested = true
    }

    fun submit(root: SemanticsNode?, width: Int, height: Int) {
        if (released) return
        val fingerprint = fingerprint(root, width, height)
        if (fingerprint == lastFingerprint) return
        lastFingerprint = fingerprint
        synchronized(syncLock) {
            pendingSync = Triple(root, width, height)
            if (!syncPosted) {
                syncPosted = true
                mainHandler.post(::drainPending)
            }
        }
    }

    fun clear() {
        lastFingerprint = null
        synchronized(syncLock) {
            pendingSync = null
        }
        mainHandler.post {
            if (released) return@post
            rootNode = null
            nodes = linkedMapOf()
            parents = linkedMapOf()
            rootIds = mutableListOf()
            accessibilityFocusedId = null
            hoveredId = null
        }
    }

    internal fun nodeIdForLabel(label: String): Int? {
        activate()
        return nodes.entries.firstOrNull { it.value.properties.label == label }?.key
    }

    fun release() {
        if (released) return
        released = true
        lastFingerprint = null
        synchronized(syncLock) {
            pendingSync = null
        }
        rootNode = null
        nodes = linkedMapOf()
        parents = linkedMapOf()
        rootIds = mutableListOf()
        nodeIds.clear()
        accessibilityFocusedId = null
        hoveredId = null
    }

    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider {
        activate()
        return provider
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.view.View"
    }

    private fun drainPending() {
        val pending = synchronized(syncLock) {
            val value = pendingSync
            pendingSync = null
            syncPosted = false
            value
        } ?: return
        if (released) return
        apply(pending.first, pending.second, pending.third)
    }

    private fun apply(root: SemanticsNode?, width: Int, height: Int) {
        pixelWidth = width.coerceAtLeast(1)
        pixelHeight = height.coerceAtLeast(1)
        rootNode = root
        nodes = linkedMapOf()
        parents = linkedMapOf()
        rootIds = mutableListOf()
        nodeIds.clear()
        var fallback = nextFallbackId
        fun visit(node: SemanticsNode, parentId: Int) {
            val id = virtualId(node, fallback++)
            nodeIds[node] = id
            nodes[id] = node
            parents[id] = parentId
            if (parentId == AccessibilityNodeProvider.HOST_VIEW_ID) rootIds.add(id)
            node.children.forEach { visit(it, id) }
        }
        root?.let { visit(it, AccessibilityNodeProvider.HOST_VIEW_ID) }
        nextFallbackId = fallback
        if (accessibilityFocusedId != null && accessibilityFocusedId !in nodes) {
            accessibilityFocusedId = null
        }
        if (hoveredId != null && hoveredId !in nodes) hoveredId = null
        sendContentChanged()
    }

    private fun virtualId(node: SemanticsNode, fallback: Int): Int {
        if (node.id > 0 && node.id <= Int.MAX_VALUE) return node.id.toInt()
        return fallbackIds.getOrPut(node.id) { fallback }
    }

    private fun hostInfo(): AccessibilityNodeInfo {
        val info = AccessibilityNodeInfo.obtain(this)
        info.packageName = context.packageName
        info.className = "android.view.View"
        val location = IntArray(2)
        getLocationOnScreen(location)
        info.setBoundsInScreen(Rect(location[0], location[1], location[0] + width, location[1] + height))
        info.isVisibleToUser = width > 0 && height > 0
        info.isEnabled = true
        rootIds.forEach { info.addChild(this, it) }
        return info
    }

    private fun nodeInfo(id: Int): AccessibilityNodeInfo? {
        val node = nodes[id] ?: return null
        val properties = node.properties
        val info = AccessibilityNodeInfo.obtain()
        info.setSource(this, id)
        info.packageName = context.packageName
        info.className = className(properties.role)
        info.setParent(this, parents[id] ?: AccessibilityNodeProvider.HOST_VIEW_ID)
        info.isEnabled = properties.disabled != true
        info.isClickable = properties.onClick != null && info.isEnabled
        info.isLongClickable = properties.onLongClick != null && info.isEnabled
        val checkable = properties.checked != null || properties.toggleableState != null ||
            properties.role == SemanticsRole.Checkbox || properties.role == SemanticsRole.RadioButton ||
            properties.role == SemanticsRole.Switch
        info.isCheckable = checkable
        info.isChecked = properties.checked ?: properties.toggleableState ?: false
        info.isSelected = properties.selected == true
        info.isFocusable = node.requestFocus != null || node.focused
        info.isFocused = node.focused
        info.isEditable = properties.editable || node.editor != null
        info.isPassword = properties.password
        info.isScrollable = properties.onScrollBy != null ||
            properties.horizontalScrollAxisRange != null || properties.verticalScrollAxisRange != null
        info.isVisibleToUser = true
        val editor = node.editor
        val text = editor?.text ?: properties.text ?: properties.editableText ?: properties.inputText
        val label = properties.label
        val description = properties.contentDescription ?: label?.takeIf {
            text == null && !info.isEditable
        }
        if (description != null) info.contentDescription = description
        if (text != null) info.text = text
        if (label != null && info.isEditable && Build.VERSION.SDK_INT >= 26) {
            info.hintText = label
        }
        properties.maxTextLength?.let { info.maxTextLength = it }
        if (Build.VERSION.SDK_INT >= 28 && properties.heading) info.isHeading = true
        if (Build.VERSION.SDK_INT >= 30) {
            properties.stateDescription?.let { info.stateDescription = it }
        }
        properties.stateDescription?.let { if (Build.VERSION.SDK_INT < 30) {
            info.extras.putCharSequence("stateDescription", it)
        } }
        if (editor != null) {
            info.setTextSelection(editor.selection.min, editor.selection.max)
        }
        val progress = properties.progressBarRangeInfo
        if (progress != null && progress.mode == cn.enaium.compencil.ui.ProgressBarMode.Determinate) {
            @Suppress("DEPRECATION")
            info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,
                progress.range.start,
                progress.range.endInclusive,
                progress.current,
            )
        }
        properties.collectionInfo?.let { collection ->
            @Suppress("DEPRECATION")
            info.collectionInfo = AccessibilityNodeInfo.CollectionInfo.obtain(
                collection.rowCount,
                collection.columnCount,
                collection.hierarchical,
            )
        }
        properties.collectionItemInfo?.let { item ->
            @Suppress("DEPRECATION")
            info.collectionItemInfo = AccessibilityNodeInfo.CollectionItemInfo.obtain(
                item.rowIndex,
                item.rowSpan,
                item.columnIndex,
                item.columnSpan,
                false,
            )
        }
        val location = IntArray(2)
        getLocationOnScreen(location)
        val sx = width.toFloat() / pixelWidth
        val sy = height.toFloat() / pixelHeight
        val bounds = node.bounds
        val left = (location[0] + bounds.left * sx).toInt()
        val top = (location[1] + bounds.top * sy).toInt()
        val right = (location[0] + bounds.right * sx).toInt()
        val bottom = (location[1] + bounds.bottom * sy).toInt()
        info.setBoundsInScreen(Rect(left, top, right, bottom))
        if (properties.disabled != true) {
            if (properties.onClick != null) info.addAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (properties.onLongClick != null) info.addAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)
            if (properties.onSetText != null) info.addAction(AccessibilityNodeInfo.ACTION_SET_TEXT)
            if (properties.onDismiss != null) {
                if (Build.VERSION.SDK_INT >= 21) info.addAction(AccessibilityNodeInfo.ACTION_DISMISS)
            }
            if (properties.onCopy != null) info.addAction(AccessibilityNodeInfo.ACTION_COPY)
            if (properties.onPaste != null) info.addAction(AccessibilityNodeInfo.ACTION_PASTE)
            if (properties.onCut != null) info.addAction(AccessibilityNodeInfo.ACTION_CUT)
            if (properties.onSelectAll != null) info.addAction(AccessibilityNodeInfo.ACTION_SET_SELECTION)
            if (properties.onImeAction != null && Build.VERSION.SDK_INT >= 30) {
                info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER)
            }
            if (properties.onScrollBy != null || properties.horizontalScrollAxisRange?.scrollBy != null ||
                properties.verticalScrollAxisRange?.scrollBy != null
            ) {
                info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            }
            if (node.requestFocus != null) info.addAction(AccessibilityNodeInfo.ACTION_FOCUS)
            if (id == accessibilityFocusedId) {
                info.addAction(AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
                info.isAccessibilityFocused = true
            } else {
                info.addAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
            }
            properties.customActions.keys.forEachIndexed { index, labelText ->
                info.addAction(AccessibilityNodeInfo.AccessibilityAction(CUSTOM_ACTION_BASE + index, labelText))
            }
        }
        node.children.forEach { child ->
            val childId = nodeIds[child]
            if (childId != null) info.addChild(this, childId)
        }
        return info
    }

    private fun performNodeAction(
        id: Int,
        node: SemanticsNode,
        action: Int,
        arguments: Bundle?,
    ): Boolean {
        val properties = node.properties
        if (properties.disabled == true) return false
        return when (action) {
            AccessibilityNodeInfo.ACTION_CLICK -> {
                val click = properties.onClick ?: return false
                dispatch { node.requestFocus?.invoke(); click() }
                true
            }
            AccessibilityNodeInfo.ACTION_LONG_CLICK -> {
                val longClick = properties.onLongClick ?: return false
                dispatch { node.requestFocus?.invoke(); longClick() }
                true
            }
            AccessibilityNodeInfo.ACTION_SET_TEXT -> {
                val setText = properties.onSetText ?: return false
                val value = arguments
                    ?.getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)
                    ?.toString() ?: return false
                dispatch { setText(value) }
                true
            }
            AccessibilityNodeInfo.ACTION_DISMISS -> {
                val dismiss = properties.onDismiss ?: return false
                dispatch(dismiss)
                true
            }
            AccessibilityNodeInfo.ACTION_COPY -> {
                val copy = properties.onCopy ?: return false
                dispatch { copy() }
                true
            }
            AccessibilityNodeInfo.ACTION_PASTE -> {
                val paste = properties.onPaste ?: return false
                dispatch { paste() }
                true
            }
            AccessibilityNodeInfo.ACTION_CUT -> {
                val cut = properties.onCut ?: return false
                dispatch { cut() }
                true
            }
            AccessibilityNodeInfo.ACTION_SET_SELECTION -> {
                val selectAll = properties.onSelectAll ?: return false
                dispatch { selectAll() }
                true
            }
            AccessibilityNodeInfo.ACTION_FOCUS -> {
                val focus = node.requestFocus ?: return false
                dispatch(focus)
                true
            }
            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                accessibilityFocusedId = id
                sendEvent(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED)
                true
            }
            AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> {
                if (accessibilityFocusedId != id) return false
                accessibilityFocusedId = null
                sendEvent(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)
                true
            }
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> performScroll(properties, 1f)
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> performScroll(properties, -1f)
            else -> when {
                Build.VERSION.SDK_INT >= 30 &&
                    action == AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id -> {
                    val imeAction = properties.onImeAction ?: return false
                    dispatch { imeAction() }
                    true
                }
                action >= CUSTOM_ACTION_BASE -> {
                    val label = properties.customActions.keys.elementAtOrNull(action - CUSTOM_ACTION_BASE)
                        ?: return false
                    val custom = properties.customActions[label] ?: return false
                    dispatch { custom() }
                    true
                }
                else -> false
            }
        }
    }

    private fun performScroll(properties: SemanticsProperties, direction: Float): Boolean {
        val delta = 256f * direction
        val callback = properties.onScrollBy
        if (callback != null) {
            dispatch { callback(0f, delta) }
            return true
        }
        val vertical = properties.verticalScrollAxisRange?.scrollBy
        if (vertical != null) {
            dispatch { vertical(delta) }
            return true
        }
        val horizontal = properties.horizontalScrollAxisRange?.scrollBy
        if (horizontal != null) {
            dispatch { horizontal(delta) }
            return true
        }
        return false
    }

    private fun sendEvent(virtualId: Int, eventType: Int) {
        val node = nodes[virtualId] ?: return
        val event = AccessibilityEvent.obtain(eventType)
        event.packageName = context.packageName
        event.className = className(node.properties.role)
        event.contentDescription = node.properties.contentDescription ?: node.properties.label
        event.isEnabled = node.properties.disabled != true
        event.setSource(this, virtualId)
        parent?.requestSendAccessibilityEvent(this, event)
    }

    private fun sendHoverEvent(virtualId: Int, eventType: Int) {
        val node = nodes[virtualId] ?: return
        val event = AccessibilityEvent.obtain(eventType)
        event.packageName = context.packageName
        event.className = className(node.properties.role)
        event.contentDescription = node.properties.contentDescription ?: node.properties.label
        event.setSource(this, virtualId)
        parent?.requestSendAccessibilityEvent(this, event)
    }

    private fun sendContentChanged() {
        if (accessibilityManager?.isEnabled != true || rootNode == null) return
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        event.packageName = context.packageName
        event.className = "android.view.View"
        event.contentChangeTypes = AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE
        event.setSource(this)
        parent?.requestSendAccessibilityEvent(this, event)
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (accessibilityManager?.isTouchExplorationEnabled != true) return false
        return when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                val next = nodeAt(event.x, event.y)
                if (next != hoveredId) {
                    hoveredId?.let { sendHoverEvent(it, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT) }
                    hoveredId = next
                    next?.let { sendHoverEvent(it, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER) }
                }
                next != null
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                hoveredId?.let { sendHoverEvent(it, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT) }
                hoveredId = null
                true
            }
            else -> super.onHoverEvent(event)
        }
    }

    private fun nodeAt(x: Float, y: Float): Int? {
        if (width <= 0 || height <= 0) return null
        val px = x * pixelWidth / width
        val py = y * pixelHeight / height
        var best: Int? = null
        var bestArea = Long.MAX_VALUE
        nodes.forEach { (id, node) ->
            val b = node.bounds
            if (px >= b.left && px <= b.right && py >= b.top && py <= b.bottom) {
                val area = (b.width * b.height).toLong()
                if (area in 1 until bestArea) {
                    best = id
                    bestArea = area
                }
            }
        }
        return best
    }

    private fun collectIds(node: SemanticsNode): List<Int> {
        val result = mutableListOf<Int>()
        fun visit(n: SemanticsNode) {
            nodeIds[n]?.let(result::add)
            n.children.forEach(::visit)
        }
        visit(node)
        return result
    }

    private fun dispatch(action: () -> Unit) {
        actionDispatcher { action() }
    }

    private fun className(role: SemanticsRole?): String = when (role) {
        SemanticsRole.Button, SemanticsRole.Tab, SemanticsRole.ToggleButton, SemanticsRole.ImageButton ->
            "android.widget.Button"
        SemanticsRole.Checkbox -> "android.widget.CheckBox"
        SemanticsRole.RadioButton -> "android.widget.RadioButton"
        SemanticsRole.Switch -> "android.widget.Switch"
        SemanticsRole.Slider -> "android.widget.SeekBar"
        SemanticsRole.TextField, SemanticsRole.EditableText -> "android.widget.EditText"
        SemanticsRole.Image -> "android.widget.ImageView"
        SemanticsRole.DropdownList -> "android.widget.Spinner"
        SemanticsRole.List, SemanticsRole.ListItem -> "android.widget.ListView"
        SemanticsRole.Grid -> "android.widget.GridView"
        SemanticsRole.Toolbar -> "android.widget.Toolbar"
        SemanticsRole.Text, SemanticsRole.Heading, SemanticsRole.Link -> "android.widget.TextView"
        else -> "android.view.View"
    }

    private fun fingerprint(root: SemanticsNode?, width: Int, height: Int): String {
        val builder = StringBuilder(128)
        builder.append(width).append('x').append(height)
        fun visit(node: SemanticsNode) {
            val p = node.properties
            builder.append('{').append(node.id).append('|').append(node.tag).append('|')
            builder.append(node.bounds.left).append(',').append(node.bounds.top).append(',')
                .append(node.bounds.right).append(',').append(node.bounds.bottom).append('|')
            builder.append(p.role).append('|').append(p.label).append('|').append(p.contentDescription)
                .append('|').append(p.stateDescription).append('|').append(p.selected).append('|')
                .append(p.disabled).append('|').append(p.checked).append('|').append(p.toggleableState)
                .append('|').append(p.text).append('|').append(p.editableText).append('|')
                .append(p.editable).append('|').append(p.password).append('|').append(p.heading)
                .append('|').append(p.liveRegion).append('|').append(p.paneTitle).append('|')
                .append(p.inputText).append('|').append(p.error).append('|').append(p.maxTextLength)
                .append('|').append(p.progressBarRangeInfo).append('|').append(p.collectionInfo)
                .append('|').append(p.collectionItemInfo).append('|').append(p.onClick != null)
                .append('|').append(p.onLongClick != null).append('|').append(p.onSetText != null)
                .append('|').append(p.onDismiss != null).append('|').append(p.onCopy != null)
                .append('|').append(p.onPaste != null).append('|').append(p.onCut != null)
                .append('|').append(p.onSelectAll != null).append('|').append(p.onImeAction != null)
                .append('|').append(p.onScrollBy != null).append('|').append(p.customActions.keys)
                .append('|').append(node.focused).append('|').append(node.requestFocus != null)
                .append('|').append(node.editor?.text).append('|').append(node.editor?.selection)
            node.children.forEach(::visit)
            builder.append('}')
        }
        root?.let(::visit) ?: builder.append('0')
        return builder.toString()
    }

    private companion object {
        private const val CUSTOM_ACTION_BASE = 0x7F010000
    }
}
