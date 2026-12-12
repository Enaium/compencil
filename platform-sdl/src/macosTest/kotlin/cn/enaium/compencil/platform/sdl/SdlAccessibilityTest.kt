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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.TextInputState
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.focusable
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowFlags
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import platform.AppKit.*
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSMakeRange
import platform.darwin.sel_registerName
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_COCOA_WINDOW_POINTER
import kotlin.test.*

class SdlAccessibilityTest {
    @Test
    fun retainedElementsOnCocoaWindowExposeUpdatesActionsAndScreenBounds() {
        SDL.setMainReady()
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Accessibility", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                val props = SDL_GetWindowProperties(window.nativePtr)
                val pointer = assertNotNull(SDL_GetPointerProperty(props, SDL_PROP_WINDOW_COCOA_WINDOW_POINTER, null))
                val cocoa = interpretObjCPointer<NSWindow>(pointer.rawValue)
                val view = assertNotNull(cocoa.contentView)
                val sibling = NSButton(CGRectMake(0.0, 0.0, 8.0, 8.0))
                view.addSubview(sibling)
                val inserted = NSButton(CGRectMake(8.0, 0.0, 8.0, 8.0))
                var clicks = 0
                var focusRequests = 0
                val button = SemanticsNode("control", Rect(20f, 30f, 100f, 80f),
                    SemanticsProperties(role = SemanticsRole.Button, label = "Before", onClick = { clicks++ }),
                    id = 17, requestFocus = { focusRequests++ })
                val root = SemanticsNode("root", Rect(0f, 0f, 320f, 200f), SemanticsProperties(), listOf(button), id = 1)
                val press = sel_registerName("accessibilityPerformPress")
                assertNotNull(createSdlAccessibilityBridge(window)).use { bridge ->
                    view.addSubview(inserted)
                    bridge.sync(root, 320, 200)
                    val element = assertNotNull(cocoa.findSemanticElement("17"))
                    assertEquals(NSAccessibilityButtonRole, element.accessibilityRole())
                    assertEquals("Before", element.accessibilityLabel())
                    assertEquals(cocoa, element.accessibilityWindow())
                    assertTrue(element.isAccessibilitySelectorAllowed(press))
                    assertTrue(element.accessibilityPerformPress())
                    assertEquals(1, clicks)
                    assertEquals(1, focusRequests)
                    element.setAccessibilityFocused(true)
                    assertEquals(2, focusRequests)
                    val expectedFrame = NSAccessibilityFrameInView(view, CGRectMake(10.0, if (view.isFlipped()) 15.0 else 60.0, 40.0, 25.0))
                    assertEquals(expectedFrame, element.accessibilityFrame())

                    val toggle = button.copy(properties = SemanticsProperties(role = SemanticsRole.Switch,
                        label = "Updated", checked = true, selected = true, disabled = true,
                        stateDescription = "On", onClick = { error("disabled toggle activated") }), focused = true)
                    bridge.sync(root.copy(children = listOf(toggle)), 320, 200)
                    assertEquals(element, cocoa.findSemanticElement("17"))
                    assertEquals(NSAccessibilityCheckBoxRole, element.accessibilityRole())
                    assertEquals(NSAccessibilitySwitchSubrole, element.accessibilitySubrole())
                    assertEquals("Updated", element.accessibilityLabel())
                    assertEquals(true, element.accessibilityValue())
                    assertEquals("On", element.accessibilityValueDescription())
                    assertTrue(element.isAccessibilityFocused())
                    assertTrue(element.isAccessibilitySelected())
                    assertFalse(element.isAccessibilityEnabled())
                    assertFalse(element.isAccessibilitySelectorAllowed(press))
                    assertFalse(element.accessibilityPerformPress())
                    val editor = button.copy(properties = SemanticsProperties(role = SemanticsRole.TextField),
                        editor = TextInputState("A𐐀Z", TextRange(3, 1)))
                    bridge.sync(root.copy(children = listOf(editor)), 320, 200)
                    assertEquals(NSAccessibilityTextFieldRole, element.accessibilityRole())
                    assertEquals("A𐐀Z", element.accessibilityValue())
                    assertEquals(4L, element.accessibilityNumberOfCharacters())
                    assertEquals("𐐀", element.accessibilitySelectedText())
                    assertEquals(NSMakeRange(1u, 2u), element.accessibilitySelectedTextRange())
                    bridge.sync(root.copy(children = emptyList()), 320, 200)
                    assertNull(cocoa.findSemanticElement("17"))
                    assertNull(element.accessibilityParent())
                    assertFalse(element.accessibilityPerformPress())
                }
                assertNull(cocoa.findSemanticElement("1"))
                val children = view.accessibilityChildren().orEmpty()
                assertTrue(children.containsAll(NSAccessibilityUnignoredChildrenForOnlyChild(sibling)))
                assertTrue(children.containsAll(NSAccessibilityUnignoredChildrenForOnlyChild(inserted)))

                // A host with explicitly managed accessibility children must retain later additions too.
                val foreign = NSAccessibilityElement()
                view.setAccessibilityChildren(listOf(foreign))
                val later = NSAccessibilityElement()
                UiComposition().use { ui ->
                    var activated = false
                    ui.setContent { Text("Activate", Modifier.focusable().clickable { activated = true }) }
                    ui.render(320, 200)
                    val tree = assertNotNull(ui.semanticsTree())
                    val control = generateSequence(tree) { it.children.singleOrNull() }.first { it.properties.onClick != null }
                    assertNotNull(createSdlAccessibilityBridge(window)).use { bridge ->
                        view.setAccessibilityChildren(view.accessibilityChildren().orEmpty() + later)
                        bridge.sync(tree, 320, 200)
                        val accessible = assertNotNull(cocoa.findSemanticElement(control.id.toString()))
                        assertTrue(accessible.accessibilityPerformPress())
                        assertTrue(activated)
                        assertEquals(control.id, ui.focusedSemanticsId)
                        bridge.sync(ui.semanticsTree(), 320, 200)
                        assertTrue(accessible.isAccessibilityFocused())
                    }
                }
                assertEquals(listOf(foreign, later), view.accessibilityChildren())
            }
        } finally {
            SDL.quit()
        }
    }
}

private fun NSAccessibilityProtocol.findSemanticElement(id: String): NSAccessibilityElement? {
    if (this is NSAccessibilityElement && accessibilityIdentifier() == id) return this
    return accessibilityChildren()?.firstNotNullOfOrNull { (it as? NSAccessibilityProtocol)?.findSemanticElement(id) }
}
