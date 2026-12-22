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
import kotlin.test.assertTrue

class TransformGestureTest {

    @Test
    fun detectTransformGesturesReportsPanZoomAndRotationAcrossPointers() {
        UiComposition().use { ui ->
            val gestures = mutableListOf<List<Float>>()
            ui.setContent {
                Box(
                    Modifier.size(200.dp).pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, zoom, rotation ->
                            gestures += listOf(centroid.x, centroid.y, pan.x, pan.y, zoom, rotation)
                        }
                    },
                ) {}
            }
            ui.render(240, 240)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(40f, 40f), pointerId = 1, pointerType = PointerType.Touch))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(60f, 40f), pointerId = 2, pointerType = PointerType.Touch))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(30f, 40f), pointerId = 1, pointerType = PointerType.Touch))
            assertEquals(1, gestures.size)
            val first = gestures[0]
            assertEquals(45f, first[0], 0.01f)
            assertEquals(40f, first[1], 0.01f)
            assertEquals(-5f, first[2], 0.01f)
            assertEquals(0f, first[3], 0.01f)
            assertEquals(1.5f, first[4], 0.01f)
            assertEquals(0f, first[5], 0.01f)

            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(60f, 60f), pointerId = 2, pointerType = PointerType.Touch))
            assertEquals(2, gestures.size)
            val second = gestures[1]
            assertEquals(45f, second[0], 0.01f)
            assertEquals(50f, second[1], 0.01f)
            assertEquals(0f, second[2], 0.01f)
            assertEquals(10f, second[3], 0.01f)
            assertEquals(36.055f / 30f, second[4], 0.01f)
            assertEquals(0.588f, second[5], 0.01f)
        }
    }

    @Test
    fun transformableReportsSinglePointerPanAfterTouchSlop() {
        UiComposition().use { ui ->
            val transforms = mutableListOf<Triple<Float, Offset, Float>>()
            ui.setContent {
                val state = rememberTransformableState { zoom, pan, rotation ->
                    transforms += Triple(zoom, pan, rotation)
                }
                Box(Modifier.size(200.dp).transformable(state)) {}
            }
            ui.render(240, 240)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 20f), pointerId = 1))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(25f, 20f), pointerId = 1))
            assertTrue(transforms.isEmpty())
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(40f, 20f), pointerId = 1))
            assertEquals(1, transforms.size)
            assertEquals(1f, transforms[0].first)
            assertEquals(Offset(15f, 0f), transforms[0].second)
            assertEquals(0f, transforms[0].third)
        }
    }
}
