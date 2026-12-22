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
import cn.enaium.compencil.graphics.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClickableTextTest {

    @Test
    fun clickableTextReportsNearestCharacterOffset() {
        UiComposition().use { ui ->
            val offsets = ArrayList<Int>()
            ui.setContent {
                Box(Modifier.size(200.dp, 40.dp)) {
                    ClickableText(
                        text = AnnotatedString("hello world"),
                        onClick = { offsets += it },
                    )
                }
            }
            ui.render(200, 40)
            fun tap(x: Float, y: Float) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(x, y)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(x, y)))
            }
            tap(1f, 8f)
            tap(50f, 8f)
            assertEquals(2, offsets.size)
            assertTrue(offsets[0] in 0..11)
            assertTrue(offsets[1] in offsets[0]..11)
            assertTrue(offsets[1] >= offsets[0])
            assertTrue(offsets[1] > 0)
        }
    }
}
