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
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import kotlinx.browser.document
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WasmAccessibilityBrowserTest {

    private var canvas: HTMLCanvasElement? = null
    private var bridge: WasmDomAccessibilityBridge? = null

    @AfterTest
    fun cleanup() {
        bridge?.close()
        canvas?.parentNode?.removeChild(canvas!!)
    }

    @Test
    fun semanticsArePublishedToDomAndActionsDispatchThroughTree() {
        val canvas = (document.createElement("canvas") as HTMLCanvasElement).apply {
            width = 100
            height = 50
            style.position = "fixed"
            style.left = "0px"
            style.top = "0px"
            style.width = "200px"
            style.height = "100px"
            document.body!!.appendChild(this)
        }
        this.canvas = canvas
        val bridge = WasmDomAccessibilityBridge()
        this.bridge = bridge
        var clicks = 0
        bridge.setActionDispatcher { it() }
        val root = SemanticsNode(
            tag = "root",
            bounds = Rect(0f, 0f, 100f, 50f),
            properties = SemanticsProperties(),
            id = 1,
            children = listOf(
                SemanticsNode(
                    tag = "action",
                    bounds = Rect(10f, 5f, 40f, 20f),
                    properties = SemanticsProperties(
                        role = SemanticsRole.Button,
                        label = "Increment",
                        onClick = { clicks++ },
                    ),
                    id = 2,
                ),
            ),
        )
        bridge.sync(root, 100, 50)
        val button = document.querySelector("[role='button']") as? HTMLElement
        assertTrue(button != null, "button semantics were not published to the DOM")
        assertEquals("Increment", button!!.getAttribute("aria-label"))
        assertEquals("-1", button.getAttribute("tabindex"))
        assertTrue(button.getAttribute("style")!!.contains("left: 20px"), button.getAttribute("style"))
        button.click()
        assertEquals(1, clicks)
        assertTrue(bridge.inProcessTree.findNode(2) != null)
        bridge.performClickForTest(2)
        assertEquals(2, clicks)

        bridge.sync(root.copy(children = emptyList()), 100, 50)
        assertTrue(document.querySelector("[role='button']") == null)
        assertTrue(bridge.inProcessTree.findNode(2) == null)
        assertFalse(bridge.performClickForTest(1))
    }

    @Test
    fun focusFollowsNonEditableSemanticsWithoutDispatchingFocusAgain() {
        val canvas = (document.createElement("canvas") as HTMLCanvasElement).apply {
            width = 100
            height = 50
            document.body!!.appendChild(this)
        }
        this.canvas = canvas
        val bridge = WasmDomAccessibilityBridge()
        this.bridge = bridge
        var focusActions = 0
        bridge.setActionDispatcher { it() }
        val node = SemanticsNode(
            tag = "focused",
            bounds = Rect(0f, 0f, 50f, 20f),
            properties = SemanticsProperties(
                role = SemanticsRole.Button,
                label = "Focused",
                focused = true,
            ),
            id = 5,
            focused = true,
            requestFocus = { focusActions++ },
        )
        bridge.sync(node, 100, 50)
        val element = document.querySelector("[aria-label='Focused']") as? HTMLElement
        assertTrue(element != null)
        assertEquals(element, document.activeElement)
        assertEquals(0, focusActions)

        bridge.sync(node.copy(focused = false, properties = node.properties.copy(focused = false)), 100, 50)
        assertTrue(document.activeElement !== element)
    }

    private fun WasmDomAccessibilityBridge.performClickForTest(id: Long): Boolean =
        inProcessTree.performAction(id, AccessibilityAction.Click)
}
