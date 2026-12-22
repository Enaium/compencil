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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class LazyStickyHeaderTest {

    @Test
    fun stickyHeaderStaysPinnedAfterScroll() {
        val state = LazyListState()
        val renderer = SoftwareRenderer(100, 100, Color.White)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    stickyHeader(key = "header") {
                        Box(Modifier.size(100.dp, 20.dp).background(Color.Red)) {}
                    }
                    items(20, key = { it }) {
                        Box(Modifier.size(100.dp, 20.dp).background(Color.Blue)) {}
                    }
                }
            }
            renderer.render(ui.render(100, 100))
            renderer.render(ui.render(100, 100))
            assertEquals(Color.Red.toArgb(), renderer.pixel(50, 5), "initial header was not visible")

            state.scrollToItem(5)
            repeat(2) { ui.render(100, 100) }
            renderer.render(ui.render(100, 100))
            assertEquals(Color.Red.toArgb(), renderer.pixel(50, 5), "sticky header was not pinned")
            assertEquals(Color.Red.toArgb(), renderer.pixel(50, 15), "sticky header height changed")
            assertEquals(Color.Blue.toArgb(), renderer.pixel(50, 60), "scrolled item was not visible")
        }
    }

    @Test
    fun horizontalRtlStickyHeaderKeepsPlacement() {
        val renderer = SoftwareRenderer(100, 40, Color.White)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                LazyRow(Modifier.size(100.dp, 40.dp)) {
                    stickyHeader(key = "header") {
                        Box(Modifier.size(20.dp, 40.dp).background(Color.Red)) {}
                    }
                    items(3, key = { it }) {
                        Box(Modifier.size(20.dp, 40.dp).background(Color.Blue)) {}
                    }
                }
            }
            repeat(3) { ui.render(100, 40) }
            renderer.render(ui.render(100, 40))
            assertEquals(Color.Red.toArgb(), renderer.pixel(90, 20), "RTL header was placed at the wrong edge")
            assertEquals(Color.Blue.toArgb(), renderer.pixel(30, 20), "RTL item was placed at the wrong edge")
        }
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int): Int = Color.fromArgb(pixels[y * width + x]).toArgb()
}
