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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.semantics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlowTest {

    @Test
    fun flowRowWrapsAtTheAvailableWidth() {
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                FlowRow(
                    modifier = Modifier.size(200.dp, 300.dp),
                    horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(5.dp),
                    maxItemsInEachRow = 3,
                ) {
                    repeat(7) { index ->
                        Box(Modifier.size(60.dp, 30.dp).semantics { label = "item$index" }) {}
                    }
                }
            }
            composition.render(200, 300)
            val items = semanticsItems(composition.semanticsTree())
            assertEquals(7, items.size)
            assertEquals(0f, items.getValue("item0").left)
            assertEquals(70f, items.getValue("item1").left)
            assertEquals(140f, items.getValue("item2").left)
            assertEquals(0f, items.getValue("item3").left)
            assertEquals(35f, items.getValue("item3").top)
            assertEquals(0f, items.getValue("item6").left)
            assertEquals(70f, items.getValue("item6").top)
        } finally {
            composition.close()
        }
    }

    @Test
    fun flowRowAlignsEachItemWithinItsLine() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                FlowRow(
                    modifier = Modifier.size(200.dp, 100.dp),
                    itemVerticalAlignment = Alignment.BottomCenter,
                ) {
                    Box(Modifier.size(30.dp, 20.dp).semantics { label = "small" }) {}
                    Box(Modifier.size(30.dp, 60.dp).semantics { label = "large" }) {}
                }
            }
            ui.render(200, 100)
            val items = semanticsItems(ui.semanticsTree())
            // The 20px child aligns to the bottom of the 60px line.
            assertEquals(40f, items.getValue("small").top)
            assertEquals(0f, items.getValue("large").top)
        }
    }

    @Test
    fun flowColumnAlignsEachItemWithinItsColumn() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                FlowColumn(
                    modifier = Modifier.size(200.dp, 100.dp),
                    itemHorizontalAlignment = Alignment.CenterEnd,
                ) {
                    Box(Modifier.size(20.dp, 30.dp).semantics { label = "narrow" }) {}
                    Box(Modifier.size(60.dp, 30.dp).semantics { label = "wide" }) {}
                }
            }
            ui.render(200, 100)
            val items = semanticsItems(ui.semanticsTree())
            // The narrow child aligns to the end of the 60px column.
            assertEquals(40f, items.getValue("narrow").left)
            assertEquals(0f, items.getValue("wide").left)
        }
    }

    @Test
    fun flowColumnItemHorizontalAlignmentMirrorsInRtl() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                FlowColumn(
                    modifier = Modifier.size(200.dp, 100.dp),
                    itemHorizontalAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.size(20.dp, 30.dp).semantics { label = "narrow" }) {}
                    Box(Modifier.size(60.dp, 30.dp).semantics { label = "wide" }) {}
                }
            }
            ui.render(200, 100)
            val items = semanticsItems(ui.semanticsTree())
            // Start is the right edge in RTL, so the narrow child mirrors.
            assertEquals(40f, items.getValue("narrow").left)
            assertEquals(0f, items.getValue("wide").left)
        }
    }

    @Test
    fun flowRowMaxIntrinsicWidthRespectsMaxItemsPerRow() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var intrinsicWidth = -1
            ui.setContent {
                Layout(
                    measurePolicy = MeasurePolicy { scope, measurables, _ ->
                        intrinsicWidth = measurables[0].maxIntrinsicWidth(0)
                        scope.layout(500, 500)
                    },
                ) {
                    FlowRow(
                        horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                        verticalArrangement = VerticalArrangement.spacedBy(5.dp),
                        maxItemsInEachRow = 3,
                    ) {
                        repeat(7) { Box(Modifier.size(60.dp, 30.dp)) {} }
                    }
                }
            }
            ui.render(500, 500)
            assertEquals(200, intrinsicWidth)
        }
    }

    @Test
    fun flowColumnMaxIntrinsicHeightRespectsMaxItemsPerColumn() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var intrinsicHeight = -1
            ui.setContent {
                Layout(
                    measurePolicy = MeasurePolicy { scope, measurables, _ ->
                        intrinsicHeight = measurables[0].maxIntrinsicHeight(0)
                        scope.layout(500, 500)
                    },
                ) {
                    FlowColumn(
                        verticalArrangement = VerticalArrangement.spacedBy(10.dp),
                        horizontalArrangement = HorizontalArrangement.spacedBy(5.dp),
                        maxItemsInEachColumn = 3,
                    ) {
                        repeat(7) { Box(Modifier.size(30.dp, 60.dp)) {} }
                    }
                }
            }
            ui.render(500, 500)
            assertEquals(200, intrinsicHeight)
        }
    }

    @Test
    fun flowColumnWrapsAtTheAvailableHeight() {
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                FlowColumn(
                    modifier = Modifier.size(200.dp, 200.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(10.dp),
                    horizontalArrangement = HorizontalArrangement.spacedBy(5.dp),
                    maxItemsInEachColumn = 3,
                ) {
                    repeat(7) { index ->
                        Box(Modifier.size(30.dp, 60.dp).semantics { label = "item$index" }) {}
                    }
                }
            }
            composition.render(200, 200)
            val items = semanticsItems(composition.semanticsTree())
            assertEquals(7, items.size)
            assertEquals(0f, items.getValue("item0").top)
            assertEquals(70f, items.getValue("item1").top)
            assertEquals(140f, items.getValue("item2").top)
            assertEquals(0f, items.getValue("item3").top)
            assertEquals(35f, items.getValue("item3").left)
            assertTrue(items.getValue("item6").left > 60f)
        } finally {
            composition.close()
        }
    }

    private fun semanticsItems(root: SemanticsNode?): Map<String, cn.enaium.compencil.geometry.Rect> {
        val result = HashMap<String, cn.enaium.compencil.geometry.Rect>()
        fun visit(node: SemanticsNode) {
            node.properties.label?.let { label -> result[label] = node.bounds }
            node.children.forEach(::visit)
        }
        root?.let(::visit)
        return result
    }
}
