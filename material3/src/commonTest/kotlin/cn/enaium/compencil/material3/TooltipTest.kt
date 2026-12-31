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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerType
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertNull

class TooltipTest {
    @Test
    fun touchTapDoesNotFocusTooltipTrigger() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                TooltipBox("Tip", Modifier.size(100.dp, 40.dp)) {
                    Text("Trigger")
                }
            }
            ui.render(200, 100)
            val point = Offset(20f, 20f)
            ui.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Press,
                    position = point,
                    pointerType = PointerType.Touch,
                    uptimeMillis = 0,
                ),
            )
            ui.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Release,
                    position = point,
                    pointerType = PointerType.Touch,
                    uptimeMillis = 20,
                ),
            )
            ui.render(200, 100)
            assertNull(ui.focusedNode)
        }
    }
}
