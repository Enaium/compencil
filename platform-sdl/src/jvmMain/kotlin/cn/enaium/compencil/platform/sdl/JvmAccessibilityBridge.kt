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
import cn.enaium.compencil.platform.AccessibilityAction
import cn.enaium.compencil.platform.SemanticsAccessibilityTree
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDLWindow
import java.awt.Dimension
import java.awt.Point
import java.awt.Rectangle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.accessibility.Accessible
import javax.accessibility.AccessibleAction
import javax.accessibility.AccessibleComponent
import javax.accessibility.AccessibleContext
import javax.accessibility.AccessibleRole
import javax.accessibility.AccessibleSelection
import javax.accessibility.AccessibleState
import javax.accessibility.AccessibleStateSet
import javax.accessibility.AccessibleText
import javax.accessibility.AccessibleValue
import javax.swing.text.AttributeSet

/**
 * Desktop accessibility bridge backed by the JDK's Java Accessibility API.
 *
 * The live semantics tree is projected into an [Accessible] hierarchy that
 * screen readers and JDK accessibility bridges can query. Actions route back
 * through the retained [SemanticsAccessibilityTree] onto the SDL UI thread.
 * The in-process tree remains available for automation and diagnostics.
 */
internal class JvmAccessibilityBridge(
    private val window: SDLWindow,
) : SdlAccessibilityBridge {
    private val tree = SemanticsAccessibilityTree()
    private var rootAccessible: JvmAccessible? = null
    private var pixelWidth = 1
    private var pixelHeight = 1

    override val inProcessTree: SemanticsAccessibilityTree get() = tree

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        this.pixelWidth = maxOf(pixelWidth, 1)
        this.pixelHeight = maxOf(pixelHeight, 1)
        tree.update(root, pixelWidth, pixelHeight)
        var nextFocus: JvmAccessible? = null
        val nextRoot = root?.let { node ->
            build(node, null, mutableMapOf(), { nextFocus = it })
        }
        rootAccessible = nextRoot
        JvmAccessibilityRegistry.update(window.id, nextRoot)
        if (nextRoot != null) {
            JvmAccessibilityRegistry.focusedChanged(nextRoot, nextFocus)
        }
    }

    private fun build(
        node: SemanticsNode,
        parent: JvmAccessible?,
        visited: MutableMap<Long, JvmAccessible>,
        onFocus: (JvmAccessible?) -> Unit,
    ): JvmAccessible {
        val childNodes = node.children.map { build(it, null, visited, onFocus) }
        val accessible = JvmAccessible(node, this, childNodes, parent)
        childNodes.forEach { it.parent = accessible }
        if (node.focused) onFocus(accessible)
        visited[node.id] = accessible
        return accessible
    }

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        tree.setActionDispatcher(dispatcher)
    }

    internal fun perform(nodeId: Long, action: AccessibilityAction): Boolean =
        tree.performAction(nodeId, action)

    override fun close() {
        JvmAccessibilityRegistry.remove(window.id)
        rootAccessible = null
        tree.clear()
    }

    internal fun bounds(node: Rect): Rectangle = Rectangle(
        node.left.toInt(),
        node.top.toInt(),
        maxOf(1, node.width.toInt()),
        maxOf(1, node.height.toInt()),
    )
}

/** Process-local registry of projected desktop accessibility roots keyed by SDL window id. */
object JvmAccessibility {
    /** Returns the latest accessible root for [windowId], if a window has rendered. */
    fun root(windowId: Int): Accessible? = JvmAccessibilityRegistry.root(windowId)
}

private object JvmAccessibilityRegistry {
    private val roots = ConcurrentHashMap<Int, JvmAccessible>()

    fun update(windowId: Int, root: JvmAccessible?) {
        if (root == null) roots.remove(windowId) else roots[windowId] = root
    }

    fun remove(windowId: Int) {
        roots.remove(windowId)
    }

    fun root(windowId: Int): JvmAccessible? = roots[windowId]

    fun focusedChanged(root: JvmAccessible, focused: JvmAccessible?) {
        if (focused != null) {
            root.context.firePropertyChange(AccessibleContext.ACCESSIBLE_ACTIVE_DESCENDANT_PROPERTY, null, focused)
        }
    }
}

private class JvmAccessible(
    val node: SemanticsNode,
    val bridge: JvmAccessibilityBridge,
    children: List<JvmAccessible>,
    var parent: JvmAccessible?,
) : Accessible {
    var children: List<JvmAccessible> = children
    val context: AccessibleContext by lazy { JvmAccessibleContext(this) }
    override fun getAccessibleContext(): AccessibleContext = context

    val nodeId: Long get() = node.id
    val properties get() = node.properties

    fun updateChildren(next: List<JvmAccessible>) {
        children = next
    }
}

private class JvmAccessibleContext(private val owner: JvmAccessible) : AccessibleContext() {
    override fun getAccessibleRole(): AccessibleRole = roleFor(owner.properties.role)
    override fun getAccessibleName(): String? = owner.properties.label ?: owner.properties.contentDescription
    override fun getAccessibleDescription(): String? = owner.properties.stateDescription ?: owner.properties.contentDescription
    override fun getAccessibleParent(): Accessible? = owner.parent
    override fun getAccessibleIndexInParent(): Int = owner.parent?.children?.indexOf(owner) ?: -1
    override fun getAccessibleChildrenCount(): Int = owner.children.size
    override fun getAccessibleChild(i: Int): Accessible? = owner.children.getOrNull(i)
    override fun getLocale(): Locale = Locale.getDefault()

    override fun getAccessibleStateSet(): AccessibleStateSet {
        val states = AccessibleStateSet()
        val p = owner.properties
        if (p.disabled != true) states.add(AccessibleState.ENABLED)
        if (p.focused || owner.node.focused) states.add(AccessibleState.FOCUSED)
        if (p.selected == true) states.add(AccessibleState.SELECTED)
        if (p.checked == true) states.add(AccessibleState.CHECKED)
        if (p.editable || p.editableText != null || owner.node.editor != null ||
            p.role == SemanticsRole.TextField || p.role == SemanticsRole.EditableText
        ) {
            states.add(AccessibleState.EDITABLE)
        }
        if (p.role == SemanticsRole.Dialog || p.role == SemanticsRole.Menu) states.add(AccessibleState.MODAL)
        return states
    }

    override fun getAccessibleComponent(): AccessibleComponent = Component(owner)
    override fun getAccessibleAction(): AccessibleAction? {
        val p = owner.properties
        return if (p.onClick != null || owner.node.requestFocus != null || p.onLongClick != null) Action(owner) else null
    }

    override fun getAccessibleValue(): AccessibleValue? {
        val info = owner.properties.progressBarRangeInfo ?: return null
        return object : AccessibleValue {
            override fun getCurrentAccessibleValue(): Number = info.current
            override fun setCurrentAccessibleValue(value: Number): Boolean = false
            override fun getMinimumAccessibleValue(): Number = info.range.start
            override fun getMaximumAccessibleValue(): Number = info.range.endInclusive
        }
    }

    override fun getAccessibleText(): AccessibleText? {
        val text = owner.node.editor?.text ?: owner.properties.editableText ?: owner.properties.text ?: return null
        return Text(owner, text)
    }

    override fun getAccessibleSelection(): AccessibleSelection? = null

    private class Component(private val owner: JvmAccessible) : AccessibleComponent {
        override fun getFont(): java.awt.Font? = null
        override fun setFont(font: java.awt.Font?) {}
        override fun getFontMetrics(font: java.awt.Font?): java.awt.FontMetrics? = null
        override fun isFocusTraversable(): Boolean = owner.properties.disabled != true
        private fun bounds(): Rectangle = owner.node.bounds.let {
            Rectangle(it.left.toInt(), it.top.toInt(), maxOf(1, it.width.toInt()), maxOf(1, it.height.toInt()))
        }
        override fun getBackground(): java.awt.Color? = null
        override fun setBackground(c: java.awt.Color?) {}
        override fun getForeground(): java.awt.Color? = null
        override fun setForeground(c: java.awt.Color?) {}
        override fun getCursor(): java.awt.Cursor? = null
        override fun setCursor(cursor: java.awt.Cursor?) {}
        override fun isEnabled(): Boolean = owner.properties.disabled != true

        override fun setEnabled(b: Boolean) {}
        override fun isVisible(): Boolean = true
        override fun setVisible(b: Boolean) {}
        override fun isShowing(): Boolean = true
        override fun contains(p: Point): Boolean = bounds().contains(p)
        override fun getLocationOnScreen(): Point = bounds().location
        override fun getLocation(): Point = bounds().location
        override fun setLocation(p: Point?) {}
        override fun getSize(): Dimension = bounds().size
        override fun setSize(d: Dimension?) {}
        override fun getBounds(): Rectangle = bounds()
        override fun setBounds(r: Rectangle?) {}
        override fun getAccessibleAt(p: Point): Accessible? =
            owner.children.firstOrNull { it.node.bounds.contains(cn.enaium.compencil.geometry.Offset(p.x.toFloat(), p.y.toFloat())) }

        override fun requestFocus() {
            if (owner.properties.disabled != true) {
                owner.bridge.perform(owner.nodeId, AccessibilityAction.Focus)
            }
        }

        override fun addFocusListener(l: java.awt.event.FocusListener?) {}
        override fun removeFocusListener(l: java.awt.event.FocusListener?) {}
    }

    private class Action(private val owner: JvmAccessible) : AccessibleAction {
        private val actions: List<Pair<String, AccessibilityAction>> = buildList {
            if (owner.properties.onClick != null) add("click" to AccessibilityAction.Click)
            if (owner.node.requestFocus != null) add("focus" to AccessibilityAction.Focus)
            if (owner.properties.onLongClick != null) add("long click" to AccessibilityAction.LongClick)
        }
        override fun getAccessibleActionCount(): Int = actions.size
        override fun getAccessibleActionDescription(i: Int): String? = actions.getOrNull(i)?.first
        override fun doAccessibleAction(i: Int): Boolean {
            if (owner.properties.disabled == true) return false
            val action = actions.getOrNull(i)?.second ?: return false
            return owner.bridge.perform(owner.nodeId, action)
        }
    }

    private class Text(private val owner: JvmAccessible, private val text: String) : AccessibleText {
        override fun getCharCount(): Int = text.length
        override fun getAtIndex(part: Int, index: Int): String? = when (part) {
            AccessibleText.CHARACTER -> text.getOrNull(index)?.toString()
            AccessibleText.WORD -> text.split(' ').getOrNull(index)
            AccessibleText.SENTENCE -> text.getOrNull(index)?.toString()
            else -> null
        }
        override fun getAfterIndex(part: Int, index: Int): String? = text.substring((index + 1).coerceIn(0, text.length))
        override fun getBeforeIndex(part: Int, index: Int): String? = text.substring(0, index.coerceIn(0, text.length))
        override fun getCaretPosition(): Int = owner.node.editor?.selection?.start ?: text.length
        override fun getCharacterAttribute(i: Int): AttributeSet? = null
        override fun getCharacterBounds(i: Int): Rectangle = owner.node.bounds.let {
            Rectangle(it.left.toInt(), it.top.toInt(), maxOf(1, it.width.toInt()), maxOf(1, it.height.toInt()))
        }
        override fun getIndexAtPoint(p: Point): Int = -1
        override fun getSelectedText(): String? {
            val selection = owner.node.editor?.selection ?: return null
            return text.substring(selection.min.coerceIn(0, text.length), selection.max.coerceIn(0, text.length))
        }
        override fun getSelectionStart(): Int = owner.node.editor?.selection?.start ?: -1
        override fun getSelectionEnd(): Int = owner.node.editor?.selection?.end ?: -1
    }
}

private fun roleFor(role: SemanticsRole?): AccessibleRole = when (role) {
    SemanticsRole.Button -> AccessibleRole.PUSH_BUTTON
    SemanticsRole.Checkbox, SemanticsRole.Switch -> AccessibleRole.CHECK_BOX
    SemanticsRole.RadioButton -> AccessibleRole.RADIO_BUTTON
    SemanticsRole.Slider -> AccessibleRole.SLIDER
    SemanticsRole.TextField, SemanticsRole.EditableText -> AccessibleRole.TEXT
    SemanticsRole.Text -> AccessibleRole.LABEL
    SemanticsRole.Image -> AccessibleRole.ICON
    SemanticsRole.Link -> AccessibleRole.HYPERLINK
    SemanticsRole.Dialog -> AccessibleRole.DIALOG
    SemanticsRole.Menu -> AccessibleRole.MENU
    SemanticsRole.MenuItem -> AccessibleRole.MENU_ITEM
    SemanticsRole.Tab -> AccessibleRole.PAGE_TAB
    SemanticsRole.TabRow -> AccessibleRole.PAGE_TAB_LIST
    SemanticsRole.Table -> AccessibleRole.TABLE
    SemanticsRole.Row -> AccessibleRole.PANEL
    SemanticsRole.Cell -> AccessibleRole.TABLE
    SemanticsRole.ColumnHeader -> AccessibleRole.COLUMN_HEADER
    SemanticsRole.Heading -> AccessibleRole.LABEL
    SemanticsRole.ProgressBar -> AccessibleRole.PROGRESS_BAR
    SemanticsRole.List -> AccessibleRole.LIST
    SemanticsRole.ListItem -> AccessibleRole.LIST_ITEM
    SemanticsRole.Toolbar -> AccessibleRole.TOOL_BAR
    SemanticsRole.NavigationBar -> AccessibleRole.TOOL_BAR
    SemanticsRole.DropdownList -> AccessibleRole.COMBO_BOX
    SemanticsRole.Card, SemanticsRole.Chip -> AccessibleRole.PANEL
    null -> AccessibleRole.PANEL
    else -> AccessibleRole.PANEL
}
