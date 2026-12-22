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

package cn.enaium.compencil.graphics

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class TintCacheTest {

    @Test
    fun repeatedTintTransformsReuseTheImmutableDisplayList() {
        val source = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 10f, 10f), Brush.Solid(Color.Red))
            drawCircle(cn.enaium.compencil.geometry.Offset(5f, 5f), 3f, Brush.Solid(Color.Green))
        }.build()
        val first = source.tintSrcIn(Color.Blue)
        val second = source.tintSrcIn(Color.Blue)
        assertSame(first, second)
        val changed = source.tintSrcIn(Color.White)
        assertSame(changed, source.tintSrcIn(Color.White))
        val unsupported = DisplayListBuilder().apply {
            drawRect(Rect(0f, 0f, 10f, 10f), Brush.Shader(Shader { _, _ -> Color.Red }))
        }.build()
        assertNull(unsupported.tintSrcIn(Color.Blue))
        assertNull(unsupported.tintSrcIn(Color.Blue))
        assertEquals(Color.Blue, (first!!.commands.first() as DrawCommand.DrawRect).brush.let {
            (it as Brush.Solid).color
        })
    }
}
