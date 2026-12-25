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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class LayoutScopesTest {

    @Test
    fun boxScopeAlignsAndMatchesParentWithoutAffectingSize() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var aligned = Rect.Empty
            var matched = Rect.Empty
            ui.setContent {
                Box(Modifier.size(100.dp, 80.dp)) {
                    Box(Modifier.align(Alignment.BottomEnd).size(20.dp, 10.dp)
                        .onPlaced { aligned = it.boundsInRoot() }) {}
                    Box(Modifier.matchParentSize().onPlaced { matched = it.boundsInRoot() }) {}
                }
            }
            ui.render(120, 120)
            val root = ui.root.children.single()
            assertEquals(100, root.width)
            assertEquals(80, root.height)
            assertEquals(Rect(80f, 70f, 100f, 80f), aligned)
            assertEquals(Rect(0f, 0f, 100f, 80f), matched)
        }
    }

    @Test
    fun rowWeightsDistributeRemainingSpaceAndHonorFillFalse() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var first = Rect.Empty
            var second = Rect.Empty
            var third = Rect.Empty
            ui.setContent {
                Row(Modifier.size(100.dp, 40.dp)) {
                    Box(Modifier.size(20.dp, 10.dp).onPlaced { first = it.boundsInRoot() }) {}
                    Box(Modifier.weight(1f).onPlaced { second = it.boundsInRoot() }) {}
                    Box(Modifier.weight(2f).onPlaced { third = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 40)
            assertEquals(20f, first.width)
            assertEquals(27f, second.width)
            assertEquals(53f, third.width)
            assertEquals(20f, second.left)
            assertEquals(47f, third.left)
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var nonFill = Rect.Empty
            var fill = Rect.Empty
            ui.setContent {
                Row(Modifier.size(100.dp, 20.dp)) {
                    Box(Modifier.weight(1f, fill = false).size(10.dp, 20.dp)
                        .onPlaced { nonFill = it.boundsInRoot() }) {}
                    Box(Modifier.weight(1f).onPlaced { fill = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 20)
            assertEquals(10f, nonFill.width)
            assertEquals(90f, fill.width)
            assertEquals(10f, fill.left)
        }
    }

    @Test
    fun columnWeightsAndAlignByUseCrossAxisAnchorLines() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var first = Rect.Empty
            var second = Rect.Empty
            ui.setContent {
                Column(Modifier.size(40.dp, 100.dp)) {
                    Box(Modifier.weight(1f).onPlaced { first = it.boundsInRoot() }) {}
                    Box(Modifier.weight(1f).onPlaced { second = it.boundsInRoot() }) {}
                }
            }
            ui.render(40, 100)
            assertEquals(50f, first.height)
            assertEquals(50f, second.height)
            assertEquals(50f, second.top)
        }
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var short = Rect.Empty
            var tall = Rect.Empty
            ui.setContent {
                Row(Modifier.size(100.dp, 40.dp)) {
                    Box(Modifier.size(20.dp, 10.dp).alignBy(Alignment.BottomCenter)
                        .onPlaced { short = it.boundsInRoot() }) {}
                    Box(Modifier.size(20.dp, 20.dp).alignBy(Alignment.BottomCenter)
                        .onPlaced { tall = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 40)
            assertEquals(10f, short.top)
            assertEquals(0f, tall.top)
            assertEquals(20f, short.bottom)
            assertEquals(20f, tall.bottom)
        }
    }

    @Test
    fun rtlWithWeightPlacesFirstChildAtTheEnd() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.layoutDirection = LayoutDirection.Rtl
            var first = Rect.Empty
            var second = Rect.Empty
            ui.setContent {
                Row(Modifier.size(100.dp, 20.dp)) {
                    Box(Modifier.weight(1f).onPlaced { first = it.boundsInRoot() }) {}
                    Box(Modifier.weight(1f).onPlaced { second = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 20)
            assertEquals(50f, first.left)
            assertEquals(0f, second.left)
        }
    }
}
