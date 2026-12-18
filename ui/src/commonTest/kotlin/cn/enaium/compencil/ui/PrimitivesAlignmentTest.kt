/*
 * MIT License
 *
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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class PrimitivesAlignmentTest {

    @Test
    fun singleChildRowAndColumnHonorTheirArrangements() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                Column(Modifier.size(40.dp, 80.dp)) {
                    Row(
                        Modifier.size(40.dp),
                        horizontalArrangement = HorizontalArrangement.Center,
                        verticalAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(10.dp).semantics { testTag = "row-child" }) {}
                    }
                    Column(
                        Modifier.size(40.dp),
                        verticalArrangement = VerticalArrangement.Center,
                        horizontalAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(10.dp).semantics { testTag = "column-child" }) {}
                    }
                }
            }
            ui.render(40, 80)
            fun SemanticsNode.descendants(): List<SemanticsNode> =
                children + children.flatMap { it.descendants() }
            val nodes = ui.semanticsTree()!!.descendants()
            val rowChild = nodes.first { it.properties.testTag == "row-child" }
            val columnChild = nodes.first { it.properties.testTag == "column-child" }
            assertEquals(Rect(15f, 15f, 25f, 25f), rowChild.bounds)
            assertEquals(Rect(15f, 55f, 25f, 65f), columnChild.bounds)
        }
    }
}
