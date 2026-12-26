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

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.ScrollAxisRange
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SemanticsAccessibilityTreeTest {
    @Test
    fun retainsTreeAndDispatchesActionsThroughRegisteredDispatcher() {
        val tree = SemanticsAccessibilityTree()
        var clicks = 0
        var focusRequests = 0
        var custom = 0
        val button = SemanticsNode(
            "Button",
            Rect(0f, 0f, 80f, 40f),
            SemanticsProperties(
                role = SemanticsRole.Button,
                label = "Save",
                testTag = "save",
                onClick = { clicks++ },
                customActions = mapOf("refresh" to { custom++; true }),
            ),
            id = 11,
            requestFocus = { focusRequests++ },
        )
        val disabled = SemanticsNode(
            "Button",
            Rect(80f, 0f, 160f, 40f),
            SemanticsProperties(role = SemanticsRole.Button, label = "Disabled", onClick = { clicks += 10 }, disabled = true),
            id = 12,
        )
        val root = SemanticsNode("Root", Rect(0f, 0f, 320f, 200f), SemanticsProperties(), listOf(button, disabled), id = 1)
        tree.update(root, 640, 400)

        assertEquals(640, tree.pixelWidth)
        assertEquals(400, tree.pixelHeight)
        assertEquals(listOf(1L, 11L, 12L), tree.nodes().map { it.id })
        assertEquals(button, tree.findNode(11))
        assertEquals(button, tree.findNodeByTestTag("save"))
        assertNull(tree.findNode(99))
        assertNull(tree.findNodeByTestTag("missing"))

        val queued = mutableListOf<() -> Unit>()
        tree.setActionDispatcher { queued.add(it) }
        assertTrue(tree.performAction(11, AccessibilityAction.Click))
        assertEquals(0, clicks)
        assertEquals(1, queued.size)
        queued.removeAt(0).invoke()
        assertEquals(1, clicks)
        assertEquals(1, focusRequests)

        assertTrue(tree.performAction(11, AccessibilityAction.Focus))
        queued.removeAt(0).invoke()
        assertEquals(2, focusRequests)

        assertTrue(tree.performAction(11, AccessibilityAction.Custom("refresh")))
        queued.removeAt(0).invoke()
        assertEquals(1, custom)

        assertFalse(tree.performAction(11, AccessibilityAction.Custom("missing")))
        assertFalse(tree.performAction(12, AccessibilityAction.Click))
        assertFalse(tree.performAction(99, AccessibilityAction.Click))
        assertEquals(0, queued.size)
    }

    @Test
    fun actionsRunImmediatelyWithoutDispatcherAndCoverEditableScrollAndDismiss() {
        val tree = SemanticsAccessibilityTree()
        var text = "initial"
        var scrolled: Pair<Float, Float>? = null
        var dismissed = 0
        val field = SemanticsNode(
            "TextField",
            Rect(0f, 0f, 100f, 30f),
            SemanticsProperties(
                role = SemanticsRole.TextField,
                testTag = "field",
                editableText = text,
                onSetText = { value -> text = value; true },
            ),
            id = 2,
        )
        val scroll = SemanticsNode(
            "Scroll",
            Rect(0f, 40f, 100f, 80f),
            SemanticsProperties(
                onScrollBy = { x, y -> scrolled = x to y; true },
                onDismiss = { dismissed++ },
            ),
            id = 3,
        )
        val root = SemanticsNode("Root", Rect(0f, 0f, 100f, 100f), SemanticsProperties(), listOf(field, scroll), id = 1)
        tree.update(root, 100, 100)

        assertTrue(tree.performAction(2, AccessibilityAction.SetText("updated")))
        assertEquals("updated", text)
        assertTrue(tree.performAction(3, AccessibilityAction.ScrollBy(0f, 24f)))
        assertEquals(0f to 24f, scrolled)
        assertTrue(tree.performAction(3, AccessibilityAction.Dismiss))
        assertEquals(1, dismissed)
        assertFalse(tree.performAction(2, AccessibilityAction.LongClick))
        assertFalse(tree.performAction(3, AccessibilityAction.Focus))

        tree.clear()
        assertNull(tree.root)
        assertTrue(tree.nodes().isEmpty())
        assertEquals(0, tree.pixelWidth)
        assertEquals(0, tree.pixelHeight)
    }

    @Test
    fun scrollByFallsBackToAxisRangeCallbacks() {
        val tree = SemanticsAccessibilityTree()
        val vertical = mutableListOf<Float>()
        val horizontal = mutableListOf<Float>()
        val node = SemanticsNode(
            "Scroll",
            Rect(0f, 0f, 100f, 80f),
            SemanticsProperties(
                verticalScrollAxisRange = ScrollAxisRange(
                    value = { 0f },
                    maxValue = { 100f },
                    scrollBy = { vertical.add(it) },
                ),
                horizontalScrollAxisRange = ScrollAxisRange(
                    value = { 0f },
                    maxValue = { 100f },
                    scrollBy = { horizontal.add(it) },
                ),
            ),
            id = 4,
        )
        tree.update(node, 100, 80)
        assertTrue(tree.performAction(4, AccessibilityAction.ScrollBy(0f, 24f)))
        assertEquals(listOf(24f), vertical)
        assertTrue(horizontal.isEmpty())
        assertTrue(tree.performAction(4, AccessibilityAction.ScrollBy(12f, 0f)))
        assertEquals(listOf(12f), horizontal)
        assertTrue(tree.performAction(4, AccessibilityAction.ScrollBy(3f, 4f)))
        assertEquals(listOf(24f, 4f), vertical)
        assertEquals(listOf(12f, 3f), horizontal)
        assertFalse(tree.performAction(4, AccessibilityAction.ScrollBy(0f, 0f)))
    }

    @Test
    fun updateReplacesSnapshotAtomically() {
        val tree = SemanticsAccessibilityTree()
        val first = SemanticsNode(
            "Button",
            Rect(0f, 0f, 10f, 10f),
            SemanticsProperties(label = "First"),
            id = 1,
        )
        tree.update(first, 10, 10)
        assertNotNull(tree.findNode(1))
        val second = SemanticsNode(
            "Button",
            Rect(0f, 0f, 20f, 20f),
            SemanticsProperties(label = "Second"),
            id = 2,
        )
        tree.update(second, 20, 20)
        assertNull(tree.findNode(1))
        assertEquals("Second", tree.findNode(2)?.properties?.label)
        assertEquals(20, tree.pixelWidth)
    }
}
