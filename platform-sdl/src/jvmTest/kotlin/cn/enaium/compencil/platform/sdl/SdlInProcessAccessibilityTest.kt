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
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SdlInProcessAccessibilityTest {
    @Test
    fun fallbackBridgeSyncsSemanticsAndDispatchesActions() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Accessibility fallback", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                var clicks = 0
                var focusRequests = 0
                val button = SemanticsNode(
                    "Button",
                    Rect(10f, 20f, 90f, 60f),
                    SemanticsProperties(
                        role = SemanticsRole.Button,
                        label = "Activate",
                        testTag = "activate",
                        onClick = { clicks++ },
                    ),
                    id = 7,
                    requestFocus = { focusRequests++ },
                )
                val root = SemanticsNode("Root", Rect(0f, 0f, 320f, 200f), SemanticsProperties(), listOf(button), id = 1)

                val bridge = assertNotNull(createSdlAccessibilityBridge(window))
                val tree = assertNotNull(bridge.inProcessTree)
                val queued = mutableListOf<() -> Unit>()
                bridge.setActionDispatcher { queued.add(it) }
                bridge.sync(root, 640, 400)

                assertEquals(640, tree.pixelWidth)
                assertEquals(400, tree.pixelHeight)
                assertEquals(button, tree.findNode(7))
                assertEquals(button, tree.findNodeByTestTag("activate"))
                assertTrue(tree.performAction(7, AccessibilityAction.Click))
                assertEquals(0, clicks)
                queued.removeAt(0).invoke()
                assertEquals(1, clicks)
                assertEquals(1, focusRequests)

                bridge.sync(null, 640, 400)
                assertNull(tree.findNode(7))
                assertFalse(tree.performAction(7, AccessibilityAction.Click))

                bridge.close()
                assertNull(tree.root)
                assertNull(tree.findNode(1))
            }
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun textEditingAccessibilityActionsDispatchWithoutLosingSemantics() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Accessibility text", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                var inserted = ""
                var copied = 0
                var pasted = 0
                var cut = 0
                var selected = 0
                var ime = 0
                val field = SemanticsNode(
                    "Field",
                    Rect(0f, 0f, 100f, 30f),
                    SemanticsProperties(
                        role = SemanticsRole.TextField,
                        editableText = "hello",
                        onInsertTextAtCursor = { inserted = it; true },
                        onCopy = { copied++; true },
                        onPaste = { pasted++; true },
                        onCut = { cut++; true },
                        onSelectAll = { selected++; true },
                        onImeAction = { ime++; true },
                    ),
                    id = 3,
                )
                val bridge = assertNotNull(createSdlAccessibilityBridge(window))
                val tree = assertNotNull(bridge.inProcessTree)
                bridge.setActionDispatcher { it() }
                bridge.sync(field, 100, 30)
                assertTrue(tree.performAction(3, AccessibilityAction.InsertTextAtCursor("!")))
                assertTrue(tree.performAction(3, AccessibilityAction.Copy))
                assertTrue(tree.performAction(3, AccessibilityAction.Paste))
                assertTrue(tree.performAction(3, AccessibilityAction.Cut))
                assertTrue(tree.performAction(3, AccessibilityAction.SelectAll))
                assertTrue(tree.performAction(3, AccessibilityAction.ImeAction))
                assertEquals("!", inserted)
                assertEquals(1, copied)
                assertEquals(1, pasted)
                assertEquals(1, cut)
                assertEquals(1, selected)
                assertEquals(1, ime)
                bridge.close()
            }
        } finally {
            SDL.quit()
        }
    }
}
