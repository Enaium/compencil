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
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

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
    fun fillParentMaxUsesViewportInGrid() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(200.dp, 100.dp),
                ) {
                    item {
                        Box(
                            Modifier.fillParentMaxWidth(0.75f)
                                .fillParentMaxHeight(0.5f)
                                .semantics { label = "cell" },
                        ) {}
                    }
                }
            }
            ui.render(200, 100)
            val cell = findLabel(ui.semanticsTree(), "cell") ?: error("missing grid cell")
            assertEquals(150f, cell.bounds.width)
            assertEquals(50f, cell.bounds.height)
        }
    }

    @Test
    fun fillParentMaxUsesViewportInStaggeredGrid() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyVerticalStaggeredGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.size(200.dp, 100.dp),
                ) {
                    item {
                        Box(
                            Modifier.fillParentMaxWidth(0.75f)
                                .height(20.dp)
                                .semantics { label = "staggeredCell" },
                        ) {}
                    }
                }
            }
            repeat(3) { ui.render(200, 100) }
            val cell = findLabel(ui.semanticsTree(), "staggeredCell") ?: error("missing staggered cell")
            assertEquals(150f, cell.bounds.width)
        }
    }

    @Test
    fun animateItemScrollDoesNotRestartPlacementAnimation() {
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 100.dp), state = state) {
                    items(20) { _ ->
                        Box(Modifier.animateItem().fillMaxWidth().height(20.dp).background(Color.Red)) {}
                    }
                }
            }
            renderPixels(ui, 100, 100).let { renderer ->
                try {
                    assertEquals(Color.Red, pixel(renderer, 10, 10))
                } finally {
                    renderer.close()
                }
            }
            state.scrollBy(30f)
            ui.render(100, 100)
            ui.sendFrame(0L)
            ui.sendFrame(60_000_000L)
            renderPixels(ui, 100, 100).let { renderer ->
                try {
                    assertEquals(Color.Red, pixel(renderer, 10, 15))
                } finally {
                    renderer.close()
                }
            }
        }
    }

    @Test
    fun animateItemRetainsStateAcrossRecomposition() {
        val width = mutableStateOf(80)
        val bump = mutableStateOf(0)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.size(100.dp, 100.dp)) {
                    item {
                        val label = "item${bump.value}"
                        Box(
                            Modifier.animateItem()
                                .size(width.value.dp, 40.dp)
                                .background(Color.Blue)
                                .semantics { this.label = label },
                        ) {}
                    }
                }
            }
            renderPixels(ui, 100, 100).close()
            width.value = 60
            ui.render(100, 100)
            ui.sendFrame(0L)
            ui.sendFrame(80_000_000L)
            val mid = renderPixels(ui, 100, 100).let { renderer ->
                try {
                    pixel(renderer, 20, 20)
                } finally {
                    renderer.close()
                }
            }
            assertNotEquals(Color.Blue, mid)
            bump.value = 1
            ui.render(100, 100)
            val afterRecompose = renderPixels(ui, 100, 100).let { renderer ->
                try {
                    pixel(renderer, 20, 20)
                } finally {
                    renderer.close()
                }
            }
            assertEquals(mid, afterRecompose)
            ui.sendFrame(160_000_000L)
            val end = renderPixels(ui, 100, 100).let { renderer ->
                try {
                    pixel(renderer, 20, 20)
                } finally {
                    renderer.close()
                }
            }
            assertEquals(Color.Blue, end)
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

    private fun renderPixels(ui: UiComposition, width: Int, height: Int): SoftwareRenderer =
        SoftwareRenderer(width, height, Color.White).also { it.render(ui.render(width, height)) }

    private fun pixel(renderer: SoftwareRenderer, x: Int, y: Int): Color =
        Color.fromArgb(renderer.pixels[y * renderer.width + x])
}
