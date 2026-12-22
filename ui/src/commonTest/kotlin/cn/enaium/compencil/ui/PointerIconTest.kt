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

class PointerIconTest {

    @Test
    fun hoveredIconFollowsHitPathAndOverrideDescendants() {
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(50.dp).pointerHoverIcon(PointerIcon.Hand)) {
                    Box(Modifier.offset(10.dp, 10.dp).size(20.dp).pointerHoverIcon(PointerIcon.Text)) {}
                }
            }
            ui.render(80, 80)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(15f, 15f)))
            assertEquals(PointerIcon.Text, ui.pointerIcon)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(45f, 45f)))
            assertEquals(PointerIcon.Hand, ui.pointerIcon)
        }
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(50.dp).pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true)) {
                    Box(Modifier.offset(10.dp, 10.dp).size(20.dp).pointerHoverIcon(PointerIcon.Text)) {}
                }
            }
            ui.render(80, 80)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(15f, 15f)))
            assertEquals(PointerIcon.Hand, ui.pointerIcon)
        }
    }
}
