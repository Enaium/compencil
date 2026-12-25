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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class CarouselInteractionTest {
    @Test
    fun draggingSnapsToTheNextItem() {
        UiComposition().use { ui ->
            val state = CarouselState(4)
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    HorizontalMultiBrowseCarousel(state = state) { index ->
                        CarouselItem { Text("Item $index", Modifier.fillMaxSize()) }
                    }
                }
            }
            repeat(2) { ui.render(360, 232) }
            val carousel = ui.semanticsTree()?.tree()?.firstOrNull {
                it.properties.stateDescription == "1 of 4"
            }
            checkNotNull(carousel)
            val start = Offset(carousel.bounds.left + carousel.bounds.width * 0.75f, carousel.bounds.top + carousel.bounds.height / 2f)
            val end = Offset(carousel.bounds.left + carousel.bounds.width * 0.15f, start.y)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, start))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, end))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, end))
            repeat(3) { ui.render(360, 232) }
            assertEquals(1, state.currentIndex)
        }
    }

    @Test
    fun smallJitterInsideCarouselDoesNotConsumeClicks() {
        UiComposition().use { ui ->
            val state = CarouselState(4)
            var clicks = 0
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    HorizontalMultiBrowseCarousel(
                        state = state,
                        modifier = Modifier.size(360.dp, 232.dp),
                    ) { index ->
                        CarouselItem {
                            Box(Modifier.fillMaxSize().clickable { if (index == 0) clicks++ }) {}
                        }
                    }
                }
            }
            repeat(2) { ui.render(360, 232) }
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(80f, 100f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(81f, 100f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(81f, 100f)))
            assertEquals(1, clicks)
            assertEquals(0, state.currentIndex)
        }
    }

    private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
        yield(this@tree)
        for (child in children) yieldAll(child.tree())
    }
}
