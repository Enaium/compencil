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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SdlLazyTextEngineTest {

    @Test
    fun platformEngineIsCreatedOnlyOnFirstUseAndClosedWithTheWindow() {
        var created = 0
        var closed = 0
        val delegate = object : TextEngine, AutoCloseable {
            override fun measureAdvance(request: TextMeasureRequest): Float = 17f
            override fun layout(request: TextMeasureRequest): TextLayout = error("layout not used")
            override fun close() {
                closed++
            }
        }
        val lazy = SdlLazyTextEngine {
            created++
            delegate
        }
        assertEquals(0, created)
        val request = TextMeasureRequest(
            text = "a",
            style = TextStyle(),
            maxWidth = 100,
            maxHeight = 100,
            density = Density.Default,
            layoutDirection = LayoutDirection.Ltr,
        )
        assertEquals(17f, lazy.measureAdvance(request))
        assertEquals(1, created)
        assertFalse(closed > 0)
        lazy.measureAdvance(request)
        assertEquals(1, created)
        lazy.close()
        assertEquals(1, closed)
    }

    @Test
    fun unavailablePlatformEngineFallsBackToBitmapTextWithoutBeingOwned() {
        val lazy = SdlLazyTextEngine { null }
        val request = TextMeasureRequest(
            text = "ab",
            style = TextStyle(),
            maxWidth = 100,
            maxHeight = 100,
            density = Density.Default,
            layoutDirection = LayoutDirection.Ltr,
        )
        assertTrue(lazy.measureAdvance(request) > 0f)
        lazy.close()
    }
}
