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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntrinsicsTest {

    @Test
    fun intrinsicQueriesReturnContentSizes() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var rowWidth = -1
            var columnHeight = -1
            var paddedWidth = -1
            var textWidth = -1
            val expectedTextWidth = TextMeasurer(BitmapTextEngine, Density(1f, 1f), LayoutDirection.Ltr)
                .measure("Hello", TextStyle())
                .width
            ui.setContent {
                Layout(
                    measurePolicy = MeasurePolicy { scope, measurables, constraints ->
                        rowWidth = measurables[0].maxIntrinsicWidth(0)
                        columnHeight = measurables[1].maxIntrinsicHeight(100)
                        paddedWidth = measurables[2].minIntrinsicWidth(0)
                        textWidth = measurables[3].maxIntrinsicWidth(0)
                        scope.layout(constraints.minWidth, constraints.minHeight)
                    },
                ) {
                    Row(horizontalArrangement = HorizontalArrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(20.dp, 10.dp)) {}
                        Box(Modifier.size(30.dp, 20.dp)) {}
                    }
                    Column(verticalArrangement = VerticalArrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(10.dp, 12.dp)) {}
                        Box(Modifier.size(15.dp, 18.dp)) {}
                    }
                    Box(Modifier.padding(4.dp)) {
                        Box(Modifier.size(20.dp, 10.dp)) {}
                    }
                    Text("Hello")
                }
            }
            ui.render(200, 200)
            assertEquals(60, rowWidth)
            assertEquals(35, columnHeight)
            assertEquals(28, paddedWidth)
            assertEquals(expectedTextWidth, textWidth)
        }
    }

    @Test
    fun heightIntrinsicMinMatchesTallestChildAndFillsDivider() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Text("Hello")
                    Divider(Modifier.fillMaxHeight())
                }
            }
            ui.render(200, 200)
            val row = ui.root.children.single()
            val text = row.children[0]
            val divider = row.children[1]
            assertTrue(text.height > 1, "expected text to have a non-trivial height")
            assertEquals(text.height, row.height)
            assertEquals(row.height, divider.height)
        }
    }

    @Test
    fun intrinsicSizeModifiersSizeNodeToContent() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Column {
                    Row(Modifier.width(IntrinsicSize.Max)) {
                        Box(Modifier.size(20.dp, 10.dp)) {}
                        Box(Modifier.size(30.dp, 10.dp)) {}
                    }
                    Column(Modifier.height(IntrinsicSize.Max)) {
                        Box(Modifier.size(10.dp, 12.dp)) {}
                        Box(Modifier.size(10.dp, 18.dp)) {}
                    }
                }
            }
            ui.render(200, 200)
            val outer = ui.root.children.single()
            val row = outer.children[0]
            val column = outer.children[1]
            assertEquals(50, row.width)
            assertEquals(30, column.height)
        }
    }
}
