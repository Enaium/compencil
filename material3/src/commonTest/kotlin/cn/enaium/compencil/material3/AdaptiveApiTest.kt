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
import cn.enaium.compencil.geometry.DpSize
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class AdaptiveApiTest {

    @Test
    fun windowSizeClassUsesMaterialBreakpoints() {
        assertEquals(WindowWidthSizeClass.Compact, WindowSizeClass.calculate(400f, 400f).widthSizeClass)
        assertEquals(WindowWidthSizeClass.Medium, WindowSizeClass.calculate(700f, 400f).widthSizeClass)
        assertEquals(WindowWidthSizeClass.Expanded, WindowSizeClass.calculate(1000f, 400f).widthSizeClass)
        assertEquals(WindowHeightSizeClass.Compact, WindowSizeClass.calculate(1000f, 400f).heightSizeClass)
        assertEquals(WindowHeightSizeClass.Medium, WindowSizeClass.calculate(1000f, 600f).heightSizeClass)
        assertEquals(WindowHeightSizeClass.Expanded, WindowSizeClass.calculate(1000f, 1000f).heightSizeClass)
        assertEquals(
            WindowWidthSizeClass.Medium,
            WindowSizeClass.calculateFromSize(DpSize(700.dp, 400.dp)).widthSizeClass,
        )
        assertEquals(
            WindowWidthSizeClass.Expanded,
            WindowSizeClass.calculateFromSize(IntSize(2000, 800), Density(2f, 1f)).widthSizeClass,
        )
    }
}
