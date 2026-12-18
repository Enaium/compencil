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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals

class SdlInputAreaTest {

    @Test
    fun editorBelowKeyboardFallsBackToCaretArea() {
        val editor = Rect(10f, 420f, 200f, 460f)
        val caret = Rect(20f, 430f, 22f, 450f)
        val area = inputArea(editor, caret, 1.0, 1.0, availableHeight = 400.0)
        assertEquals(10, area.x)
        assertEquals(430, area.y)
        assertEquals(190, area.width)
        assertEquals(20, area.height)
        assertEquals(10, area.cursor)
    }

    @Test
    fun editorFullyAboveKeyboardUsesWholeBounds() {
        val editor = Rect(10f, 100f, 200f, 150f)
        val caret = Rect(20f, 120f, 22f, 140f)
        val area = inputArea(editor, caret, 1.0, 1.0, availableHeight = 400.0)
        assertEquals(100, area.y)
        assertEquals(50, area.height)
    }
}
