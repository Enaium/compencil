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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.testTag
import kotlin.test.Test
import kotlin.test.assertEquals

class LazyPlacementTest {

    private fun SemanticsNode.descendants(): List<SemanticsNode> =
        children + children.flatMap { it.descendants() }

    @Test
    fun scrollingThenRemeasuringItemKeepsCachedChildAligned() {
        val state = LazyListState()
        val topPadding = mutableStateOf(0)
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(Modifier.fillMaxSize(), state = state) {
                    items(count = 30, key = { it }) { index ->
                        Column(
                            Modifier.fillMaxWidth().padding(
                                top = if (index == 1) topPadding.value.dp else 0.dp,
                            ),
                        ) {
                            Box(Modifier.size(20.dp).semantics { testTag = "child-$index" }) {}
                        }
                    }
                }
            }
            fun childTop(): Float =
                ui.semanticsTree()!!.descendants().first { it.properties.testTag == "child-1" }.bounds.top

            ui.render(200, 300)
            val initialTop = childTop()
            state.scrollBy(12f)
            ui.render(200, 300)
            val scrolledTop = childTop()
            assertEquals(initialTop - 12f, scrolledTop)

            topPadding.value = 4
            ui.render(200, 300)
            assertEquals(scrolledTop + 4f, childTop())
        }
    }
}
