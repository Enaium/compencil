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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals

class OnSizeChangedTest {

    @Test
    fun onSizeChangedReportsInitialSizeOnlyWhenItChanges() {
        UiComposition().use { ui ->
            val width = mutableStateOf(12)
            val reports = ArrayList<IntSize>()
            ui.setContent {
                Box(Modifier.width(width.value.dp).height(8.dp).onSizeChanged { reports += it }) {}
            }
            ui.render(100, 100)
            assertEquals(listOf(IntSize(12, 8)), reports)
            ui.render(100, 100)
            assertEquals(1, reports.size)

            width.value = 24
            ui.render(100, 100)
            assertEquals(listOf(IntSize(12, 8), IntSize(24, 8)), reports)
        }
    }
}
