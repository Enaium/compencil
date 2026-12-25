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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnchoredDraggableAndOverflowTest {

    @Test
    fun anchorsResolvePositionsAndThresholds() {
        val state = AnchoredDraggableState<Int>(
            initialValue = 0,
            positionalThreshold = { it * 0.5f },
            velocityThreshold = { 100f },
        )
        state.updateAnchors(
            DraggableAnchors<Int> {
                at(0, 0f)
                at(1, 100f)
            },
        )
        assertEquals(0f, state.offset)
        state.dispatchRawDelta(30f)
        assertEquals(30f, state.offset)
        assertEquals(0, state.currentValue)
        state.dispatchRawDelta(30f)
        assertEquals(60f, state.offset)
        assertEquals(1, state.currentValue)
        state.snapTo(0)
        assertEquals(0f, state.offset)
        assertEquals(0, state.settledValue)
        assertEquals(1, state.anchors.closestAnchor(0f, 200f))
        assertEquals(0, state.anchors.closestAnchor(80f, velocity = -200f, positionalThreshold = { it * 0.5f }, minFlingVelocity = 100f))
    }

    @Test
    fun flowRowOverflowIndicatorAppearsWhenLinesAreClipped() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                FlowRow(
                    modifier = Modifier.size(100.dp, 60.dp),
                    horizontalArrangement = HorizontalArrangement.spacedBy(0.dp),
                    maxItemsInEachRow = 10,
                    maxLines = 1,
                    overflow = FlowRowOverflow.expandIndicator {
                        Box(Modifier.size(20.dp).semantics { label = "more" }) {}
                    },
                ) {
                    repeat(5) { index ->
                        Box(Modifier.size(30.dp).semantics { label = "item$index" }) {}
                    }
                }
            }
            ui.render(100, 60)
            val labels = labels(ui.semanticsTree())
            assertTrue("more" in labels)
            assertTrue("item0" in labels)
        }
    }

    private fun labels(root: SemanticsNode?): Set<String> {
        val result = LinkedHashSet<String>()
        fun visit(node: SemanticsNode) {
            node.properties.label?.let(result::add)
            node.children.forEach(::visit)
        }
        root?.let(::visit)
        return result
    }
}
