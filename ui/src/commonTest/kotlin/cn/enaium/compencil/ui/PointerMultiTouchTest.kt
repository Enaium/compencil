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

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PointerMultiTouchTest {

    @Test
    fun multiPointerInputEventCarriesAllCapturedPointers() {
        UiComposition().use { ui ->
            val batches = ArrayList<List<Triple<Int, Offset, Offset>>>()
            ui.setContent {
                Box(
                    Modifier.size(100.dp).pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                batches.add(
                                    event.changes.map {
                                        Triple(it.id, it.previousPosition, it.position)
                                    },
                                )
                            }
                        }
                    },
                ) {}
            }
            ui.render(120, 120)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 20f), pointerId = 1))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(60f, 20f), pointerId = 2))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(30f, 40f), pointerId = 1))
            assertEquals(2, batches[2].size)
            assertEquals(setOf(1, 2), batches[2].map { it.first }.toSet())
            assertEquals(Offset(20f, 20f), batches[2].first { it.first == 1 }.second)
            assertEquals(Offset(30f, 40f), batches[2].first { it.first == 1 }.third)
            assertEquals(Offset(60f, 20f), batches[2].first { it.first == 2 }.third)
        }
    }

    @Test
    fun pointerInputPassesAreDeliveredSequentially() {
        UiComposition().use { ui ->
            val passes = ArrayList<PointerEventPass>()
            ui.setContent {
                Box(
                    Modifier.size(100.dp).pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                passes.add(awaitPointerEvent(PointerEventPass.Initial).pass)
                                passes.add(awaitPointerEvent(PointerEventPass.Main).pass)
                                passes.add(awaitPointerEvent(PointerEventPass.Final).pass)
                            }
                        }
                    },
                ) {}
            }
            ui.render(120, 120)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 20f)))
            assertEquals(
                listOf(PointerEventPass.Initial, PointerEventPass.Main, PointerEventPass.Final),
                passes,
            )
        }
    }

    @Test
    fun pointerChangePositionHelpersAndBoundsWork() {
        val change = PointerInputChange(
            position = Offset(12f, 10f),
            previousPosition = Offset(4f, 10f),
            pressed = true,
            type = PointerEventType.Move,
            size = IntSize(100, 60),
            localPosition = Offset(12f, 10f),
            localPreviousPosition = Offset(4f, 10f),
        )
        assertEquals(Offset(8f, 0f), change.positionChange())
        assertEquals(Offset(8f, 0f), change.positionChangeIgnoreConsumed())
        assertFalse(change.isOutOfBounds())
        assertTrue(change.consumePositionChange())
        assertEquals(Offset.Zero, change.positionChangeIgnoreConsumed())
        val outside = PointerInputChange(
            position = Offset(120f, 10f),
            previousPosition = Offset(120f, 10f),
            pressed = true,
            type = PointerEventType.Move,
            size = IntSize(100, 60),
            localPosition = Offset(120f, 10f),
        )
        assertTrue(outside.isOutOfBounds())
    }
}
