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
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.widthIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScrollTest {

    @Test
    fun horizontalScrollStartsAtLogicalStartInRtl() {
        val state = ScrollState()
        val ui = UiComposition()
        val renderer = SoftwareRenderer(100, 20, Color.White)
        try {
            ui.density = Density(1f, 1f)
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                Box(Modifier.size(100.dp, 20.dp).horizontalScroll(state)) {
                    Row(Modifier.width(300.dp).height(20.dp)) {
                        Box(Modifier.size(100.dp, 20.dp).background(Color.Red)) {}
                        Box(Modifier.size(200.dp, 20.dp).background(Color.Blue)) {}
                    }
                }
            }
            fun draw() = renderer.render(ui.render(100, 20))
            draw()
            assertEquals(Color.Red, Color.fromArgb(renderer.pixels[10 * 100 + 50]))
            state.scrollTo(200)
            draw()
            assertEquals(Color.Blue, Color.fromArgb(renderer.pixels[10 * 100 + 50]))

            state.scrollTo(0)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(90f, 10f)))
            assertEquals(32, state.value)
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(90f, 10f)))
        } finally {
            renderer.close()
            ui.close()
        }
    }

    @Test
    fun shrinkingViewportRevealsTheFocusedLastEditorBeforeItLosesInput() {
        for (lazy in listOf(false, true)) {
            UiComposition().use { ui ->
                val scroll = ScrollState()
                var committed = ""
                ui.setContent {
                    if (lazy) {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(14) { Spacer(Modifier.height(52.dp)) }
                            item { Spacer(Modifier.height(44.dp)) }
                            item { BasicTextField("", { committed = it }, Modifier.fillMaxWidth().height(56.dp)) }
                        }
                    } else {
                        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                            repeat(14) { Spacer(Modifier.height(52.dp)) }
                            Spacer(Modifier.height(44.dp))
                            BasicTextField("", { committed = it }, Modifier.fillMaxWidth().height(56.dp))
                        }
                    }
                }
                repeat(3) { ui.render(480, 828) }
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 800f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 800f)))
                val editor = kotlin.test.assertNotNull(ui.focusedNode)
                ui.render(480, 491)
                assertEquals(editor, ui.focusedNode)
                val bounds = kotlin.test.assertNotNull(ui.textInputBounds)
                assertEquals(56f, bounds.height)
                assertEquals(491f, bounds.bottom)
                if (!lazy) assertEquals(337, scroll.value)
                assertTrue(ui.textInput("你"))
                assertEquals("你", committed)
                ui.render(480, 828)
                assertEquals(editor, ui.focusedNode)
                val restored = kotlin.test.assertNotNull(ui.textInputBounds)
                assertEquals(56f, restored.height)
                assertTrue(restored.bottom <= 828f)
            }
        }
    }

    @Test
    fun scrollViewportWrapsContentWhenParentOnlyBoundsTheMainAxis() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var vertical = Rect.Empty
            var horizontal = Rect.Empty
            ui.setContent {
                Column {
                    Box(
                        Modifier.width(100.dp).heightIn(max = 200.dp)
                            .verticalScroll(ScrollState()).onPlaced { vertical = it.boundsInRoot() },
                    ) {
                        Box(Modifier.width(100.dp).height(40.dp)) {}
                    }
                    Box(
                        Modifier.height(20.dp).widthIn(max = 100.dp)
                            .horizontalScroll(ScrollState()).onPlaced { horizontal = it.boundsInRoot() },
                    ) {
                        Box(Modifier.width(40.dp).height(20.dp)) {}
                    }
                }
            }
            ui.render(120, 300)
            assertEquals(40f, vertical.height)
            assertEquals(40f, horizontal.width)
        }
    }

    @Test
    fun positiveWheelDeltaMovesContentTowardTheEnd() {
        val state = ScrollState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                Box(Modifier.size(300.dp, 200.dp).verticalScroll(state)) {
                    Box(Modifier.size(300.dp, 1000.dp)) {}
                }
            }
            composition.render(320, 240)
            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(100f, 80f),
                    scrollDelta = 120f,
                ),
            )
            assertEquals(120, state.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun dragScrollsVerticalContent() {
        val state = ScrollState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                Box(Modifier.size(300.dp, 200.dp).verticalScroll(state)) {
                    Box(Modifier.size(300.dp, 1000.dp)) {}
                }
            }
            composition.render(320, 240)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(100f, 120f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(100f, 40f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(100f, 40f)))
            assertEquals(72, state.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun unconsumedScrollPropagatesToTheParent() {
        val outer = ScrollState()
        val inner = ScrollState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                Box(Modifier.size(300.dp, 200.dp).verticalScroll(outer)) {
                    Box(Modifier.size(300.dp, 1000.dp)) {
                        Box(Modifier.size(300.dp, 100.dp).verticalScroll(inner)) {
                            Box(Modifier.size(300.dp, 50.dp)) {}
                        }
                    }
                }
            }
            composition.render(320, 240)
            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(100f, 60f),
                    scrollDelta = 80f,
                ),
            )
            assertEquals(0, inner.value)
            assertTrue(outer.value > 0, "parent did not receive the unconsumed delta")
        } finally {
            composition.close()
        }
    }

    @Test
    fun jitterBelowTouchSlopDoesNotConsumeScrollableClicks() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val scroll = ScrollState()
            var clicks = 0
            ui.setContent {
                Box(Modifier.size(100.dp, 100.dp).verticalScroll(scroll)) {
                    Box(Modifier.size(100.dp, 300.dp)) {
                        Box(Modifier.size(100.dp, 80.dp).clickable { clicks++ }) {}
                    }
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 40f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 41f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 41f)))
            assertEquals(1, clicks)
            assertEquals(0, scroll.value)
        }
    }

    @Test
    fun dragPastTouchSlopScrollsAndCancelsClick() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val scroll = ScrollState()
            var clicks = 0
            ui.setContent {
                Box(Modifier.size(100.dp, 100.dp).verticalScroll(scroll)) {
                    Box(Modifier.size(100.dp, 300.dp)) {
                        Box(Modifier.size(100.dp, 200.dp).clickable { clicks++ }) {}
                    }
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 80f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 20f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 20f)))
            assertEquals(0, clicks)
            assertEquals(52, scroll.value)
        }
    }

    @Test
    fun draggingAtScrollEdgeStillCancelsClick() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val scroll = ScrollState()
            var clicks = 0
            ui.setContent {
                Box(Modifier.size(100.dp, 100.dp).verticalScroll(scroll)) {
                    Box(Modifier.size(100.dp, 100.dp).clickable { clicks++ }) {}
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 50f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 70f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 70f)))
            assertEquals(0, clicks)
            assertEquals(0, scroll.value)
        }
    }

    @Test
    fun horizontalJitterDoesNotClaimVerticalScrollOrCancelClick() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val scroll = ScrollState()
            var clicks = 0
            ui.setContent {
                Box(Modifier.size(100.dp, 100.dp).verticalScroll(scroll)) {
                    Box(Modifier.size(100.dp, 300.dp)) {
                        Box(Modifier.size(100.dp, 80.dp).clickable { clicks++ }) {}
                    }
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 40f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(60f, 40f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(60f, 40f)))
            assertEquals(1, clicks)
            assertEquals(0, scroll.value)
        }
    }

    @Test
    fun releaseFlingFollowsFramesAndNewInputStopsOrRestartsIt() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 1000.dp)) {} }
            }
            ui.render(100, 100)
            fun pointer(type: PointerEventType, y: Float, time: Long) =
                ui.pointerEvent(PointerEvent(type, Offset(50f, y), uptimeMillis = time))
            pointer(PointerEventType.Press, 90f, 0)
            pointer(PointerEventType.Move, 70f, 20)
            pointer(PointerEventType.Move, 50f, 40)
            pointer(PointerEventType.Release, 50f, 45)
            assertEquals(32, state.value)
            ui.sendFrame(50_000_000)
            ui.sendFrame(70_000_000)
            assertTrue(state.value in 48..49)
            val atPress = state.value
            pointer(PointerEventType.Press, 90f, 80)
            ui.sendFrame(100_000_000)
            assertEquals(atPress, state.value)
            pointer(PointerEventType.Move, 60f, 110)
            pointer(PointerEventType.Release, 60f, 110)
            ui.sendFrame(120_000_000)
            ui.sendFrame(140_000_000)
            assertTrue(state.value > atPress + 30)
            state.scrollTo(120)
            ui.sendFrame(160_000_000)
            assertEquals(120, state.value)
        } finally { ui.close() }
    }
}
