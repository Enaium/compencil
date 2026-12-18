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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ZIndexCoordinatesTest {

    @Test
    fun zIndexControlsSiblingDrawAndPointerOrder() {
        UiComposition().use { ui ->
            val redOnTop = mutableStateOf(true)
            var redClicks = 0
            var blueClicks = 0
            ui.setContent {
                Box(Modifier.size(20.dp)) {
                    Box(
                        Modifier.size(20.dp)
                            .zIndex(if (redOnTop.value) 1f else 0f)
                            .background(Color.Red)
                            .clickable { redClicks++ },
                    ) {}
                    Box(
                        Modifier.size(20.dp)
                            .zIndex(if (redOnTop.value) 0f else 1f)
                            .background(Color.Blue)
                            .clickable { blueClicks++ },
                    ) {}
                }
            }
            val renderer = SoftwareRenderer(20, 20, Color.White)
            fun draw() = renderer.render(ui.render(20, 20))
            fun tap() {
                val point = Offset(10f, 10f)
                ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            }
            try {
                draw()
                assertEquals(Color.Red, Color.fromArgb(renderer.pixels[10 * 20 + 10]))
                tap()
                assertEquals(1, redClicks)
                assertEquals(0, blueClicks)

                redOnTop.value = false
                draw()
                assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[10 * 20 + 10]))
                tap()
                assertEquals(1, redClicks)
                assertEquals(1, blueClicks)
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun onPlacedExposesLocalParentAndRootCoordinates() {
        UiComposition().use { ui ->
            var parent: LayoutCoordinates? = null
            var child: LayoutCoordinates? = null
            ui.setContent {
                Box(Modifier.padding(start = 10.dp, top = 5.dp).onPlaced { parent = it }) {
                    Box(
                        Modifier.size(20.dp)
                            .onGloballyPositioned { child = it },
                    ) {}
                }
            }
            ui.render(100, 50)
            val parentCoordinates = assertNotNull(parent)
            val childCoordinates = assertNotNull(child)
            assertEquals(IntSize(20, 20), childCoordinates.size)
            assertEquals(Offset.Zero, parentCoordinates.positionInRoot())
            assertEquals(Offset(10f, 5f), childCoordinates.positionInRoot())
            assertEquals(Rect(10f, 5f, 30f, 25f), childCoordinates.boundsInRoot())
            assertEquals(Offset(10f, 5f), childCoordinates.positionInParent())
            assertEquals(Rect(10f, 5f, 30f, 25f), childCoordinates.boundsInParent())
            assertEquals(Offset(12f, 8f), parentCoordinates.localPositionOf(childCoordinates, Offset(2f, 3f)))
            assertEquals(Offset(-8f, -2f), childCoordinates.localPositionOf(parentCoordinates, Offset(2f, 3f)))
            assertNotNull(childCoordinates.parentLayoutCoordinates)
        }
    }
}
