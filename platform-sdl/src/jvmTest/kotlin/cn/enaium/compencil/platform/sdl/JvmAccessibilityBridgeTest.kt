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
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowFlags
import javax.accessibility.AccessibleRole
import javax.accessibility.AccessibleState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmAccessibilityBridgeTest {
    @Test
    fun javaAccessibleTreeProjectsRolesStatesBoundsTextAndActions() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("JVM accessibility", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                var clicks = 0
                var focusRequests = 0
                val button = SemanticsNode(
                    "Button",
                    Rect(10f, 20f, 90f, 60f),
                    SemanticsProperties(
                        role = SemanticsRole.Button,
                        label = "Activate",
                        onClick = { clicks++ },
                    ),
                    id = 7,
                    requestFocus = { focusRequests++ },
                )
                val field = SemanticsNode(
                    "Field",
                    Rect(10f, 90f, 120f, 32f),
                    SemanticsProperties(
                        role = SemanticsRole.TextField,
                        label = "Name",
                        editableText = "hello",
                    ),
                    id = 8,
                    focused = true,
                )
                val root = SemanticsNode(
                    "Root",
                    Rect(0f, 0f, 160f, 130f),
                    SemanticsProperties(),
                    listOf(button, field),
                    id = 1,
                )
                val bridge = assertNotNull(createSdlAccessibilityBridge(window))
                val queued = ArrayList<() -> Unit>()
                bridge.setActionDispatcher { queued += it }
                bridge.sync(root, 320, 260)

                val accessible = assertNotNull(JvmAccessibility.root(window.id))
                val context = accessible.getAccessibleContext()
                assertEquals(2, context.accessibleChildrenCount)

                val buttonAccessible = assertNotNull(context.getAccessibleChild(0))
                val buttonContext = buttonAccessible.getAccessibleContext()
                assertEquals(AccessibleRole.PUSH_BUTTON, buttonContext.accessibleRole)
                assertEquals("Activate", buttonContext.accessibleName)
                assertTrue(buttonContext.accessibleStateSet.contains(AccessibleState.ENABLED))
                assertEquals(80, buttonContext.accessibleComponent.bounds.width)
                assertEquals(40, buttonContext.accessibleComponent.bounds.height)
                val actions = assertNotNull(buttonContext.accessibleAction)
                assertTrue(actions.accessibleActionCount >= 2)
                val clickIndex = (0 until actions.accessibleActionCount)
                    .first { actions.getAccessibleActionDescription(it) == "click" }
                assertTrue(actions.doAccessibleAction(clickIndex))
                assertEquals(0, clicks)
                assertTrue(queued.isNotEmpty())
                queued.removeAt(0).invoke()
                assertEquals(1, clicks)

                val fieldAccessible = assertNotNull(context.getAccessibleChild(1))
                val fieldContext = fieldAccessible.getAccessibleContext()
                assertEquals(AccessibleRole.TEXT, fieldContext.accessibleRole)
                assertEquals("Name", fieldContext.accessibleName)
                assertTrue(fieldContext.accessibleStateSet.contains(AccessibleState.FOCUSED))
                assertTrue(fieldContext.accessibleStateSet.contains(AccessibleState.EDITABLE))
                val text = assertNotNull(fieldContext.accessibleText)
                assertEquals(5, text.charCount)
                assertTrue(text.getAtIndex(javax.accessibility.AccessibleText.CHARACTER, 0) == "h")

                bridge.sync(null, 320, 260)
                assertNull(JvmAccessibility.root(window.id))
                bridge.close()
            }
        } finally {
            SDL.quit()
        }
    }
}
