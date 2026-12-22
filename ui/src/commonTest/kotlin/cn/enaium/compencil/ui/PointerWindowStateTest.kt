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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PointerWindowStateTest {

    @Test
    fun pointerInputReceivesPressurePrimaryTypeAndHoverTransitions() {
        UiComposition().use { ui ->
            val events = mutableListOf<PointerInputChange>()
            ui.setContent {
                Box(
                    Modifier.size(100.dp).pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                events.addAll(event.changes)
                            }
                        }
                    },
                ) {}
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Enter,
                    Offset(10f, 10f),
                    pointerId = 7,
                    pointerType = PointerType.Stylus,
                    pressure = 0.35f,
                    isPrimary = false,
                ),
            )
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Press,
                    Offset(10f, 10f),
                    pointerId = 7,
                    pointerType = PointerType.Stylus,
                    pressure = 0.75f,
                    isPrimary = false,
                ),
            )
            ui.pointerEvent(PointerEvent(PointerEventType.Exit, Offset(10f, 10f), pointerId = 7))
            assertTrue(events.any { it.type == PointerEventType.Enter })
            val press = events.first { it.type == PointerEventType.Press }
            assertEquals(7, press.id)
            assertEquals(PointerType.Stylus, press.pointerType)
            assertEquals(0.75f, press.pressure, 0.001f)
            assertFalse(press.isPrimary)
            assertTrue(events.any { it.type == PointerEventType.Exit })
        }
    }

    @Test
    fun windowFocusedUpdatesLocalWindowInfo() {
        UiComposition().use { ui ->
            var focused = true
            ui.setContent {
                focused = LocalWindowInfo.current.isWindowFocused
            }
            ui.render(100, 100)
            assertTrue(focused)
            ui.windowFocused = false
            ui.render(100, 100)
            assertFalse(focused)
            ui.windowFocused = true
            ui.render(100, 100)
            assertTrue(focused)
        }
    }
}
