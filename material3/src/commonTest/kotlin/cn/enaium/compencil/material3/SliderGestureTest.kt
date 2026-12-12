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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SliderGestureTest {
    @Test
    fun hoverMoveDoesNotDragAndPressedMoveUpdatesTheValue() {
        UiComposition().use { ui ->
            val value = mutableStateOf(0.2f)
            ui.setContent { MaterialTheme { Slider(value.value, { value.value = it }) } }
            ui.render(120, 44)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertEquals(0.2f, value.value)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 22f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertTrue(value.value > 0.6f, "pressed drag must update the slider, got ${value.value}")
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(80f, 22f)))
        }
    }
}
