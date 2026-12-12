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
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLWindowFlags
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.UIKit.*
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER
import kotlin.test.*

class UIKitAccessibilityTest {
    @Test
    fun sdlWindowPublishesRetainedUIKitElements() {
        SDL.setMainReady()
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            SDL.createWindow("Accessibility", 160, 100, SDLWindowFlags.HIDDEN).use { window ->
                val properties = SDL_GetWindowProperties(window.nativePtr)
                val pointer = assertNotNull(SDL_GetPointerProperty(properties, SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER, null))
                val nativeWindow = interpretObjCPointer<UIWindow>(pointer.rawValue)
                // The test runner creates a hidden SDL window without a presented scene.
                nativeWindow.setFrame(CGRectMake(0.0, 0.0, 160.0, 100.0))
                val view = assertNotNull(nativeWindow.rootViewController?.view)
                view.setFrame(nativeWindow.bounds)
                val foreign = UIAccessibilityElement(accessibilityContainer = view)
                view.accessibilityElements = listOf(foreign)
                val later = UIAccessibilityElement(accessibilityContainer = view)
                var clicks = 0
                var focusRequests = 0
                val control = SemanticsNode("control", Rect(10f, 20f, 30f, 80f),
                    SemanticsProperties(role = SemanticsRole.Button, label = "Before", onClick = { clicks++ }),
                    id = 23, requestFocus = { focusRequests++ })
                val root = SemanticsNode("root", Rect(0f, 0f, 100f, 100f), SemanticsProperties(), listOf(control), id = 1)
                assertNotNull(createSdlAccessibilityBridge(window)).use { bridge ->
                    view.accessibilityElements = view.accessibilityElements.orEmpty() + later
                    bridge.sync(root, 100, 100)
                    val container = view.accessibilityElements.orEmpty().filterIsInstance<UIView>().single()
                    assertNull(container.hitTest(CGPointMake(1.0, 1.0), withEvent = null))
                    val element = container.accessibilityElements.orEmpty().filterIsInstance<UIAccessibilityElement>().single()
                    assertEquals("23", element.accessibilityIdentifier())
                    assertEquals("Before", element.accessibilityLabel())
                    assertEquals(UIAccessibilityTraitButton, element.accessibilityTraits())
                    val expected = view.bounds.useContents {
                        assertTrue(size.width > 0.0 && size.height > 0.0)
                        UIAccessibilityConvertFrameToScreenCoordinates(CGRectMake(size.width * .1, size.height * .2,
                            size.width * .2, size.height * .6), view)
                    }
                    assertEquals(expected, element.accessibilityFrame())
                    element.accessibilityElementDidBecomeFocused()
                    assertEquals(1, focusRequests)
                    assertTrue(element.accessibilityActivate())
                    assertEquals(1, clicks)
                    assertEquals(2, focusRequests)
                    val updated = control.copy(properties = SemanticsProperties(role = SemanticsRole.Switch, label = "After",
                        checked = true, disabled = true, stateDescription = "On", onClick = { error("disabled") }))
                    bridge.sync(root.copy(children = listOf(updated)), 100, 100)
                    assertEquals(element, container.accessibilityElements?.single())
                    assertEquals("After", element.accessibilityLabel())
                    assertEquals("On", element.accessibilityValue())
                    assertTrue(element.accessibilityTraits() and UIAccessibilityTraitSelected != 0uL)
                    assertTrue(element.accessibilityTraits() and UIAccessibilityTraitNotEnabled != 0uL)
                    assertFalse(element.accessibilityActivate())
                    bridge.sync(null, 100, 100)
                    assertTrue(container.accessibilityElements.orEmpty().isEmpty())
                    assertNull(element.accessibilityContainer())
                    assertFalse(element.accessibilityActivate())
                }
                assertEquals(listOf(foreign, later), view.accessibilityElements)
            }
        } finally {
            SDL.quit()
        }
    }
}
