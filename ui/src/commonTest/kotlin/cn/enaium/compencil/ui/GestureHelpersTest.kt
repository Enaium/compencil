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

class GestureHelpersTest {

    @Test
    fun awaitEachGestureAndFirstDownRunOncePerTap() {
        UiComposition().use { ui ->
            val downs = mutableListOf<Offset>()
            val ups = mutableListOf<Offset>()
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 60.dp).pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            downs.add(down.localPosition)
                            val up = waitForUpOrCancellation()
                            if (up != null) ups.add(up.localPosition)
                        }
                    },
                ) {}
            }
            ui.render(100, 60)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 12f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 12f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(40f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(40f, 30f)))
            assertEquals(listOf(Offset(10f, 12f), Offset(40f, 30f)), downs)
            assertEquals(listOf(Offset(10f, 12f), Offset(40f, 30f)), ups)
        }
    }

    @Test
    fun dragAndAxisDragFollowThePointerUntilRelease() {
        UiComposition().use { ui ->
            val drags = mutableListOf<Offset>()
            val horizontal = mutableListOf<Float>()
            var completed = false
            var horizontalCompleted = false
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(200.dp, 80.dp).pointerInput(Unit) {
                            awaitPointerEventScope {
                                val down = awaitFirstDown()
                                completed = drag(down.id) { change ->
                                    drags.add(change.position - change.previousPosition)
                                }
                            }
                        },
                    ) {}
                    Box(
                        Modifier.size(200.dp, 80.dp).pointerInput(Unit) {
                            awaitPointerEventScope {
                                val down = awaitFirstDown()
                                horizontalCompleted = horizontalDrag(down.id) { change ->
                                    horizontal.add(change.position.x - change.previousPosition.x)
                                }
                            }
                        },
                    ) {}
                }
            }
            ui.render(200, 160)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(25f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(25f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(40f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(40f, 30f)))
            assertTrue(completed)
            assertEquals(listOf(Offset(15f, 0f), Offset(0f, 20f), Offset(15f, 0f)), drags)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 100f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(25f, 100f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(25f, 120f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(40f, 120f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(40f, 120f)))
            assertTrue(horizontalCompleted)
            assertEquals(listOf(15f, 15f), horizontal)
        }
    }
}
