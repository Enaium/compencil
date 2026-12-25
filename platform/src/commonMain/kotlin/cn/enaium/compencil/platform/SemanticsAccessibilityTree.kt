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

package cn.enaium.compencil.platform

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.ui.SemanticsNode
import kotlin.concurrent.Volatile

/** An accessibility action accepted by [SemanticsAccessibilityTree.performAction]. */
sealed interface AccessibilityAction {
    /** Activates the node, focusing it first when it is focusable. */
    data object Click : AccessibilityAction

    /** Triggers the node's long-click action. */
    data object LongClick : AccessibilityAction

    /** Moves input or accessibility focus to the node. */
    data object Focus : AccessibilityAction

    /** Replaces an editable node's text through its set-text action. */
    data class SetText(val text: String) : AccessibilityAction

    /** Invokes a named custom accessibility action. */
    data class Custom(val label: String) : AccessibilityAction

    /** Scrolls a scrollable node by the given deltas in device pixels. */
    data class ScrollBy(val x: Float, val y: Float) : AccessibilityAction

    /** Dismisses the node's dialog or menu. */
    data object Dismiss : AccessibilityAction
}

/**
 * Shared in-process accessibility tree and action dispatcher.
 *
 * Hosts without a native accessibility API retain their latest [SemanticsNode]
 * tree here so host code, tests, and automation can query nodes and dispatch
 * actions. This bridge is intentionally explicit about its scope: it is not a
 * native platform accessibility tree and assistive technologies cannot discover
 * these nodes from the operating system. Hosts with a real system API (macOS,
 * iOS/tvOS, Android JVM, Web DOM) keep using that native bridge.
 *
 * The tree is immutable per frame; [update] replaces the snapshot atomically.
 * Actions are validated against the snapshot and then delivered through the
 * host's registered dispatcher so the owning UI thread performs them.
 */
class SemanticsAccessibilityTree {

    @Volatile
    private var rootNode: SemanticsNode? = null

    @Volatile
    private var pixelSize: IntSize = IntSize.Zero

    @Volatile
    private var actionDispatcher: ((() -> Unit) -> Unit)? = null

    /** Latest semantics root, or null before the first frame or after close. */
    val root: SemanticsNode? get() = rootNode

    /** Pixel width of the surface that produced [root]. */
    val pixelWidth: Int get() = pixelSize.width

    /** Pixel height of the surface that produced [root]. */
    val pixelHeight: Int get() = pixelSize.height

    /** Registers the marshaller that runs actions on the composition's UI thread. */
    fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        actionDispatcher = dispatcher
    }

    /** Replaces the retained tree with the latest rendered semantics snapshot. */
    fun update(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        require(pixelWidth >= 0 && pixelHeight >= 0) { "Pixel dimensions must not be negative" }
        rootNode = root
        pixelSize = IntSize(pixelWidth, pixelHeight)
    }

    /** Clears the retained tree. */
    fun clear() {
        rootNode = null
        pixelSize = IntSize.Zero
    }

    /** Returns every retained node in pre-order, or an empty list when no tree exists. */
    fun nodes(): List<SemanticsNode> {
        val root = rootNode ?: return emptyList()
        val result = ArrayList<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result.add(node)
            node.children.forEach(::visit)
        }
        visit(root)
        return result
    }

    /** Finds the first node with [id] in the latest tree. */
    fun findNode(id: Long): SemanticsNode? {
        fun find(node: SemanticsNode): SemanticsNode? {
            if (node.id == id) return node
            for (child in node.children) find(child)?.let { return it }
            return null
        }
        return rootNode?.let(::find)
    }

    /** Finds the first node carrying [testTag] in the latest tree. */
    fun findNodeByTestTag(testTag: String): SemanticsNode? {
        fun find(node: SemanticsNode): SemanticsNode? {
            if (node.properties.testTag == testTag) return node
            for (child in node.children) find(child)?.let { return it }
            return null
        }
        return rootNode?.let(::find)
    }

    /**
     * Performs [action] on node [id].
     *
     * Returns false when the node is missing, the action is unavailable, or the
     * node is disabled. When a dispatcher is installed the action lambda is
     * handed to it after validation; otherwise the action runs immediately.
     */
    fun performAction(id: Long, action: AccessibilityAction): Boolean {
        val node = findNode(id) ?: return false
        val properties = node.properties
        if (properties.disabled == true) return false
        val operation: () -> Unit = when (action) {
            AccessibilityAction.Click -> {
                val click = properties.onClick ?: return false
                {
                    node.requestFocus?.invoke()
                    click()
                }
            }
            AccessibilityAction.LongClick -> {
                val longClick = properties.onLongClick ?: return false
                {
                    node.requestFocus?.invoke()
                    longClick()
                }
            }
            AccessibilityAction.Focus -> {
                val requestFocus = node.requestFocus ?: return false
                { requestFocus() }
            }
            is AccessibilityAction.SetText -> {
                val setText = properties.onSetText ?: return false
                { setText(action.text) }
            }
            is AccessibilityAction.Custom -> {
                val custom = properties.customActions[action.label] ?: return false
                { custom() }
            }
            is AccessibilityAction.ScrollBy -> {
                val scrollBy = properties.onScrollBy ?: return false
                { scrollBy(action.x, action.y) }
            }
            AccessibilityAction.Dismiss -> {
                val dismiss = properties.onDismiss ?: return false
                { dismiss() }
            }
        }
        val dispatcher = actionDispatcher
        if (dispatcher != null) dispatcher(operation) else operation()
        return true
    }
}
