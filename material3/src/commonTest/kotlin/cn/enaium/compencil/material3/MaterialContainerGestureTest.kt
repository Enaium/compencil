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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MaterialContainerGestureTest {

    @Test
    fun smallJitterInsideSwipeToDismissAllowsClick() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var clicks = 0
            val state = SwipeToDismissBoxState()
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    SwipeToDismissBox(
                        state = state,
                        backgroundContent = {},
                        modifier = Modifier.size(200.dp, 60.dp),
                    ) {
                        Box(Modifier.fillMaxSize().clickable { clicks++ }) {}
                    }
                }
            }
            ui.render(200, 60)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(100f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(101f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(101f, 30f)))
            assertEquals(1, clicks)
            assertEquals(0f, state.offset)
        }
    }

    @Test
    fun swipePastTouchSlopDismissesToEnd() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = SwipeToDismissBoxState()
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    SwipeToDismissBox(
                        state = state,
                        backgroundContent = {},
                        modifier = Modifier.size(200.dp, 60.dp),
                    ) {
                        Box(Modifier.fillMaxSize()) {}
                    }
                }
            }
            ui.render(200, 60)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(180f, 30f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(180f, 30f)))
            assertEquals(SwipeToDismissBoxValue.StartToEnd, state.currentValue)
        }
    }

    @Test
    fun pullPastTouchSlopTriggersRefresh() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var refreshes = 0
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    PullToRefreshBox(
                        isRefreshing = false,
                        onRefresh = { refreshes++ },
                        modifier = Modifier.size(200.dp, 100.dp),
                    ) {
                        Box(Modifier.fillMaxSize()) {}
                    }
                }
            }
            ui.render(200, 200)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(100f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(100f, 180f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(100f, 180f)))
            assertEquals(1, refreshes)
        }
    }

    @Test
    fun pullToRefreshExposesStateFractionAndCustomIndicator() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var indicators = 0
            var observedFraction = 0f
            var refreshes = 0
            val state = PullToRefreshState()
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    PullToRefreshBox(
                        isRefreshing = false,
                        onRefresh = { refreshes++ },
                        modifier = Modifier.size(200.dp, 100.dp),
                        state = state,
                        indicator = {
                            indicators++
                            observedFraction = state.distanceFraction
                            Box(Modifier.size(10.dp)) {}
                        },
                    ) {
                        Box(Modifier.fillMaxSize()) {}
                    }
                }
            }
            ui.render(200, 100)
            assertEquals(0f, state.distanceFraction)
            val initialIndicators = indicators
            assertEquals(0f, observedFraction)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(100f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(100f, 110f)))
            assertTrue(state.distanceFraction > 0f)
            ui.render(200, 100)
            assertTrue(indicators > initialIndicators)
            assertTrue(observedFraction > 0f)
            assertTrue(!state.isBeyondThreshold)
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(100f, 110f)))
            assertEquals(0f, state.distanceFraction)
            assertEquals(0, refreshes)
        }
    }

    @Test
    fun pullToRefreshHonorsContentAlignment() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    PullToRefreshBox(
                        isRefreshing = false,
                        onRefresh = {},
                        modifier = Modifier.size(200.dp, 100.dp),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        Box(Modifier.size(20.dp, 20.dp).semantics { label = "child" }) {}
                    }
                }
            }
            ui.render(200, 100)
            var bounds: Rect? = null
            fun visit(node: SemanticsNode) {
                if (node.properties.label == "child") bounds = node.bounds
                node.children.forEach(::visit)
            }
            ui.semanticsTree()?.let(::visit)
            val placed = assertNotNull(bounds)
            assertEquals(180f, placed.left)
            assertEquals(80f, placed.top)
        }
    }

    @Test
    fun smallJitterInsidePullToRefreshAllowsClick() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var clicks = 0
            var refreshes = 0
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    PullToRefreshBox(
                        isRefreshing = false,
                        onRefresh = { refreshes++ },
                        modifier = Modifier.size(200.dp, 100.dp),
                    ) {
                        Box(Modifier.fillMaxSize().clickable { clicks++ }) {}
                    }
                }
            }
            ui.render(200, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(100f, 50f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(100f, 51f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(100f, 51f)))
            assertEquals(1, clicks)
            assertEquals(0, refreshes)
        }
    }
}
