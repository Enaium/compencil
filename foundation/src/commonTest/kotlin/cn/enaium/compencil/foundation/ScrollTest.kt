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

    @Test
    fun releaseFlingIncludesPendingMovementWhenSamplesShareATimestamp() {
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
            pointer(PointerEventType.Move, 50f, 20)
            pointer(PointerEventType.Release, 50f, 24)
            assertEquals(32, state.value)
            ui.sendFrame(50_000_000)
            ui.sendFrame(66_000_000)
            assertTrue(
                state.value > 70,
                "pending final movement did not contribute to fling velocity: ${state.value}",
            )
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelScrollEasesAndGlidesAfterInputStops() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 1000.dp)) {} }
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = 120f,
                    isPreciseWheel = true,
                ),
            )
            assertEquals(0, state.value, "precise wheel must not jump before the next frame")
            ui.sendFrame(16_000_000)
            val first = state.value
            assertTrue(first in 1..60, "precise wheel should ease into the delta: $first")
            ui.sendFrame(32_000_000)
            val second = state.value
            assertTrue(second > first, "precise wheel stopped instead of gliding: $first -> $second")
            var frameTime = 48_000_000L
            repeat(30) {
                ui.sendFrame(frameTime)
                frameTime += 16_000_000L
            }
            assertTrue(state.value in 119..120, "precise wheel did not settle at the target: ${state.value}")
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelFasterInputMovesFasterThanSlowInput() {
        fun run(secondInputTimeMillis: Long): Triple<Int, Int, Int> {
            val state = ScrollState()
            val ui = UiComposition()
            try {
                ui.setContent {
                    Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 2000.dp)) {} }
                }
                ui.render(100, 100)
                fun scroll(delta: Float, at: Long) = ui.pointerEvent(
                    PointerEvent(
                        PointerEventType.Scroll,
                        Offset(50f, 50f),
                        scrollDelta = delta,
                        uptimeMillis = at,
                        isPreciseWheel = true,
                    ),
                )
                scroll(40f, 10_000L)
                ui.sendFrame(16_000_000)
                val before = state.value
                scroll(40f, secondInputTimeMillis)
                ui.sendFrame(32_000_000)
                val after = state.value
                var frame = 48_000_000L
                repeat(80) {
                    ui.sendFrame(frame)
                    frame += 16_000_000L
                }
                return Triple(before, after, state.value)
            } finally {
                ui.close()
            }
        }
        val slow = run(10_100L)
        val fast = run(10_008L)
        assertEquals(slow.first, fast.first)
        assertTrue(
            fast.second - fast.first > slow.second - slow.first,
            "faster precise wheel input should move faster: slow=${slow.first}..${slow.second}, " +
                "fast=${fast.first}..${fast.second}",
        )
        assertTrue(
            fast.second - fast.first >= 40,
            "instant precise wheel should respond much faster than slow input: " +
                "fast=${fast.first}..${fast.second}",
        )
        assertTrue(slow.third > 150, "slow precise wheel should glide with inertia: ${slow.third}")
        assertTrue(
            fast.third > slow.third + 300,
            "fast flick should glide much farther than slow input: slow=${slow.third}, fast=${fast.third}",
        )
        assertTrue(fast.third > 500, "fast flick did not carry enough inertia: ${fast.third}")
    }

    @Test
    fun preciseWheelKeepsAnimatingWhenHoveredClickableItemChanges() {
        fun run(clickableItems: Boolean): List<Int> {
            val state = ScrollState()
            val ui = UiComposition()
            try {
                ui.setContent {
                    Box(Modifier.size(120.dp).verticalScroll(state)) {
                        Column(Modifier.fillMaxWidth()) {
                            repeat(80) {
                                val base = Modifier.fillMaxWidth().height(24.dp)
                                if (clickableItems) Box(base.clickable {}) {} else Box(base) {}
                            }
                        }
                    }
                }
                ui.render(120, 120)
                val positions = ArrayList<Int>()
                var eventTime = 100_000L
                var frameTime = 16_666_667L
                repeat(14) {
                    repeat(2) {
                        ui.pointerEvent(
                            PointerEvent(
                                PointerEventType.Scroll,
                                Offset(60f, 70f),
                                scrollDelta = 6f,
                                uptimeMillis = eventTime,
                                isPreciseWheel = true,
                            ),
                        )
                        eventTime += 8L
                    }
                    ui.sendFrame(frameTime)
                    frameTime += 16_666_667L
                    positions.add(state.value)
                }
                repeat(40) {
                    ui.sendFrame(frameTime)
                    frameTime += 16_666_667L
                    positions.add(state.value)
                }
                return positions
            } finally {
                ui.close()
            }
        }
        val plain = run(clickableItems = false)
        val clickable = run(clickableItems = true)
        assertEquals(plain, clickable, "changing hovered clickable items must not cancel wheel motion")
        assertTrue(plain.last() > 168, "wheel gesture should continue gliding: ${plain.last()}")
        assertTrue(plain.zipWithNext().count { (first, second) -> second > first } >= 15)
    }

    @Test
    fun preciseWheelScrollsUpwardWithTheSameSmoothing() {
        val state = ScrollState(initial = 500)
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 3000.dp)) {} }
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = -120f,
                    isPreciseWheel = true,
                ),
            )
            assertEquals(500, state.value, "upward precise wheel must not jump before a frame")
            ui.sendFrame(16_000_000)
            val first = state.value
            assertTrue(first in 440..499, "upward precise wheel did not move smoothly: $first")
            ui.sendFrame(32_000_000)
            val second = state.value
            assertTrue(second < first, "upward precise wheel should keep animating: $first -> $second")
            var frameTime = 48_000_000L
            repeat(30) {
                ui.sendFrame(frameTime)
                frameTime += 16_000_000L
            }
            assertTrue(state.value in 380..381, "upward precise wheel did not settle: ${state.value}")
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelFramesStayContinuousThroughRelease() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 3000.dp)) {} }
            }
            ui.render(100, 100)
            val positions = ArrayList<Int>()
            val inputFrames = 15
            var eventTime = 100_000L
            var frameTime = 16_666_667L
            repeat(inputFrames) {
                repeat(2) {
                    ui.pointerEvent(
                        PointerEvent(
                            PointerEventType.Scroll,
                            Offset(50f, 50f),
                            scrollDelta = 8f,
                            uptimeMillis = eventTime,
                            isPreciseWheel = true,
                        ),
                    )
                    eventTime += 8L
                }
                ui.sendFrame(frameTime)
                frameTime += 16_666_667L
                positions.add(state.value)
            }
            repeat(80) {
                ui.sendFrame(frameTime)
                frameTime += 16_666_667L
                positions.add(state.value)
            }
            val deltas = positions.zipWithNext { first, second -> second - first }
            val postRelease = deltas.drop(inputFrames - 1)
            val movingFrames = postRelease.count { it > 0 }
            assertTrue(movingFrames >= 20, "flick should keep animating after input stops: $movingFrames")
            assertTrue(
                positions.last() > 240,
                "flick should glide past the raw input distance: ${positions.last()}",
            )
            val steadyInputMax = deltas.drop(3).take(inputFrames - 3).max()
            val releaseMax = postRelease.max()
            assertTrue(
                releaseMax <= steadyInputMax + 3,
                "release should not spike after input stops: steady=$steadyInputMax, release=$releaseMax",
            )
            for (i in 1 until postRelease.size - 1) {
                val previous = postRelease[i - 1]
                val current = postRelease[i]
                val next = postRelease[i + 1]
                if (previous > 1) {
                    assertTrue(
                        current <= previous * 1.5f + 2f,
                        "scroll frames are not continuous after release: " +
                            "${postRelease.subList(maxOf(0, i - 2), minOf(postRelease.size, i + 3))}",
                    )
                }
                assertTrue(
                    !(previous > 3 && current * 100 < previous * 65 && next * 100 > previous * 115),
                    "scroll velocity dipped and jumped back after release: " +
                        "${postRelease.subList(maxOf(0, i - 2), minOf(postRelease.size, i + 3))}",
                )
            }
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelFlickGlidesAcrossFramesAfterRelease() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 3000.dp)) {} }
            }
            ui.render(100, 100)
            fun scroll(delta: Float, at: Long) = ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = delta,
                    uptimeMillis = at,
                    isPreciseWheel = true,
                ),
            )
            scroll(40f, 10_000L)
            scroll(40f, 10_008L)
            ui.sendFrame(16_000_000)
            ui.sendFrame(32_000_000)
            val positions = ArrayList<Int>()
            var frame = 48_000_000L
            repeat(80) {
                ui.sendFrame(frame)
                frame += 16_000_000L
                positions.add(state.value)
            }
            val increasingFrames = positions.zipWithNext().count { (first, second) -> second > first }
            assertTrue(increasingFrames >= 15, "flick should animate across frames: $increasingFrames")
            val afterInput = positions.indexOfFirst { it > 80 }
            assertTrue(afterInput >= 0, "flick did not cross the raw input distance: $positions")
            val glideFrames = positions.drop(afterInput).zipWithNext().count { (first, second) -> second > first }
            assertTrue(
                glideFrames >= 5,
                "flick should keep gliding after passing the input total instead of stopping immediately: $glideFrames",
            )
            assertTrue(positions.last() > 700, "flick did not travel far enough: ${positions.last()}")
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelInstantLargeDeltaRespondsImmediately() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 2000.dp)) {} }
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = 120f,
                    isPreciseWheel = true,
                ),
            )
            assertEquals(0, state.value, "precise wheel must not jump before the next frame")
            ui.sendFrame(16_000_000)
            val first = state.value
            assertTrue(first >= 25, "instant large precise wheel should move immediately: $first")
            assertTrue(first < 60, "precise wheel should keep an eased first frame: $first")
            ui.sendFrame(32_000_000)
            val second = state.value
            assertTrue(second > first, "large precise wheel should keep animating: $first -> $second")
            assertTrue(second < 120, "large precise wheel should not finish in one frame: $second")
            var frameTime = 48_000_000L
            repeat(30) {
                ui.sendFrame(frameTime)
                frameTime += 16_000_000L
            }
            assertTrue(state.value in 119..120, "instant precise wheel did not settle: ${state.value}")
        } finally {
            ui.close()
        }
    }

    @Test
    fun preciseWheelFallsBackToHorizontalScrollForOneAxisInput() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp, 100.dp).horizontalScroll(state)) {
                    Row(Modifier.width(1000.dp).height(100.dp)) {}
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = 90f,
                    isPreciseWheel = true,
                ),
            )
            assertEquals(0, state.value)
            ui.sendFrame(16_000_000)
            val first = state.value
            assertTrue(first in 1..60, "horizontal precise wheel should ease into the delta: $first")
            var frameTime = 32_000_000L
            repeat(31) {
                ui.sendFrame(frameTime)
                frameTime += 16_000_000L
            }
            assertTrue(state.value in 89..90, "horizontal precise wheel did not settle: ${state.value}")
        } finally {
            ui.close()
        }
    }

    @Test
    fun touchPressCancelsPreciseWheelGlide() {
        val state = ScrollState()
        val ui = UiComposition()
        try {
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(state)) { Box(Modifier.size(100.dp, 1000.dp)) {} }
            }
            ui.render(100, 100)
            ui.pointerEvent(
                PointerEvent(
                    PointerEventType.Scroll,
                    Offset(50f, 50f),
                    scrollDelta = 120f,
                    isPreciseWheel = true,
                ),
            )
            ui.sendFrame(16_000_000)
            assertTrue(state.value > 0)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(50f, 50f)))
            val pressed = state.value
            ui.sendFrame(32_000_000)
            ui.sendFrame(48_000_000)
            assertEquals(pressed, state.value, "touch press should stop the wheel glide")
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(50f, 50f)))
        } finally {
            ui.close()
        }
    }
}
