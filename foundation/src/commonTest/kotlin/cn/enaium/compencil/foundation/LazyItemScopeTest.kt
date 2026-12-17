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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class LazyItemScopeTest {

    @Test
    fun fillParentMaxSizeFillsLazyViewport() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(200.dp, 100.dp)) {
                    item {
                        Box(
                            Modifier.fillParentMaxSize()
                                .background(Color.Red)
                                .semantics { label = "full" },
                        ) {}
                    }
                }
            }
            val renderer = SoftwareRenderer(200, 100, Color.White)
            try {
                renderer.render(ui.render(200, 100))
                val full = findLabel(ui.semanticsTree(), "full") ?: error("missing full item")
                assertEquals(200f, full.bounds.width)
                assertEquals(100f, full.bounds.height)
                assertEquals(Color.Red, pixel(renderer, 100, 50))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun fillParentMaxFractionsUseViewport() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(200.dp, 200.dp)) {
                    items(count = 2, key = { it }) { index ->
                        Box(
                            Modifier.fillParentMaxWidth(0.5f)
                                .fillParentMaxHeight(0.25f)
                                .semantics { label = "item$index" },
                        ) {}
                    }
                }
            }
            ui.render(200, 200)
            val first = findLabel(ui.semanticsTree(), "item0") ?: error("missing item0")
            val second = findLabel(ui.semanticsTree(), "item1") ?: error("missing item1")
            assertEquals(100f, first.bounds.width)
            assertEquals(50f, first.bounds.height)
            assertEquals(100f, second.bounds.width)
            assertEquals(50f, second.bounds.height)
            assertEquals(50f, second.bounds.top)
        }
    }

    @Test
    fun fillParentMaxWidthFillsUnboundedLazyRowMainAxis() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyRow(Modifier.size(200.dp, 100.dp)) {
                    item {
                        Box(
                            Modifier.fillParentMaxWidth()
                                .fillParentMaxHeight()
                                .background(Color.Blue)
                                .semantics { label = "rowItem" },
                        ) {}
                    }
                }
            }
            val renderer = SoftwareRenderer(200, 100, Color.White)
            try {
                renderer.render(ui.render(200, 100))
                val item = findLabel(ui.semanticsTree(), "rowItem") ?: error("missing row item")
                assertEquals(200f, item.bounds.width)
                assertEquals(100f, item.bounds.height)
                assertEquals(Color.Blue, pixel(renderer, 100, 50))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun animateItemKeepsItemLaidOut() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 100.dp)) {
                    item {
                        Box(
                            Modifier.animateItem()
                                .size(40.dp, 20.dp)
                                .semantics { label = "animated" },
                        ) {}
                    }
                }
            }
            ui.render(100, 100)
            val item = findLabel(ui.semanticsTree(), "animated") ?: error("missing animated item")
            assertEquals(40f, item.bounds.width)
            assertEquals(20f, item.bounds.height)
        }
    }

    private fun findLabel(node: SemanticsNode?, label: String): SemanticsNode? {
        if (node == null) return null
        if (node.properties.label == label) return node
        for (child in node.children) findLabel(child, label)?.let { return it }
        return null
    }

    private fun pixel(renderer: SoftwareRenderer, x: Int, y: Int): Color =
        Color.fromArgb(renderer.pixels[y * renderer.width + x])
}
