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
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals

class TimePickerInteractionTest {
    @Test
    fun dialPointerSelectsHourThenMinute() {
        UiComposition().use { ui ->
            val state = TimePickerState(9, 30, false)
            ui.setContent { MaterialTheme(lightColorScheme()) { TimePicker(state) } }
            repeat(2) { ui.render(320, 420) }
            val dial = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == "Time dial" }
            checkNotNull(dial)
            fun clickAt(fractionX: Float, fractionY: Float) {
                val position = Offset(
                    dial.bounds.left + dial.bounds.width * fractionX,
                    dial.bounds.top + dial.bounds.height * fractionY,
                )
                ui.pointerEvent(PointerEvent(PointerEventType.Press, position))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, position))
                repeat(2) { ui.render(320, 420) }
            }
            clickAt(0.5f, 0.08f) // 12 o'clock
            assertEquals(0, state.hour)
            clickAt(0.92f, 0.5f) // 3 o'clock, now minute mode
            assertEquals(15, state.minute)
        }
    }

    @Test
    fun timeInputAcceptsTwoDigitMinuteEntry() {
        UiComposition().use { ui ->
            val state = TimePickerState(9, 0, false)
            ui.setContent { MaterialTheme(lightColorScheme()) { TimeInput(state) } }
            repeat(2) { ui.render(320, 180) }
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.render(320, 180)
            ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true))
            ui.textInput("3")
            ui.render(320, 180)
            ui.textInput("0")
            ui.render(320, 180)
            assertEquals(30, state.minute)
        }
    }

    private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
        yield(this@tree)
        for (child in children) yieldAll(child.tree())
    }
}
