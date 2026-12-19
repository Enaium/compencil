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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AnimationUiTest {

    private val linear = tween(100, LinearEasing)

    @Test
    fun crossfadeRetainsNullableCardAndItsPixelsAcrossInterruptions() {
        val target = mutableStateOf<String?>(null)
        val duration = mutableStateOf(100)
        val active = mutableSetOf<String?>()
        UiComposition().use { ui ->
            ui.setContent {
                Crossfade(target.value, animationSpec = tween(duration.value, LinearEasing)) { card ->
                    DisposableEffect(Unit) {
                        active.add(card)
                        onDispose { active.remove(card) }
                    }
                    val color = remember {
                        mutableStateOf(when (card) {
                            "lake" -> Color.Blue
                            "hill" -> Color.Green
                            else -> Color.Red
                        })
                    }
                    Box(Modifier.size(12.dp).background(color.value).clickable { color.value = Color.Yellow }) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(4, 4))
            ui.click(4, 4)
            target.value = "lake"
            assertEquals(Color.Yellow, ui.draw().pixel(4, 4))
            ui.draw(0)
            val lakeMidpoint = ui.draw(50).pixel(4, 4)
            assertTrue(lakeMidpoint.red in 1..254 && lakeMidpoint.blue in 1..254)
            target.value = "hill"
            assertEquals(lakeMidpoint, ui.draw().pixel(4, 4))
            assertEquals(setOf(null, "lake", "hill"), active)
            ui.draw(60)
            val hillMidpoint = ui.draw(110).pixel(4, 4)
            assertNotEquals(lakeMidpoint, hillMidpoint)
            target.value = null
            assertEquals(hillMidpoint, ui.draw().pixel(4, 4))
            ui.draw(120)
            val returning = ui.draw(170).pixel(4, 4)
            assertTrue(returning.red > hillMidpoint.red)
            duration.value = 40
            assertEquals(returning, ui.draw().pixel(4, 4))
            ui.draw(180)
            assertEquals(Color.Yellow, ui.draw(220).pixel(4, 4))
            assertEquals(setOf<String?>(null), active)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun reversingSlidePreservesPaintedPositionOpacityAndHitTarget() {
        val visible = mutableStateOf(true)
        var clicks = 0
        UiComposition().use { ui ->
            ui.setContent {
                AnimatedVisibility(visible.value, enter = slideInVertically((-16).dp, linear) + fadeIn(linear),
                    exit = slideOutVertically(24.dp, linear) + fadeOut(linear)) {
                    Box(Modifier.size(8.dp, 12.dp).background(Color.Red).clickable { clicks++ }) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(4, 1))
            visible.value = false
            ui.draw()
            ui.draw(0)
            val outgoing = ui.draw(50)
            assertEquals(Color.White, outgoing.pixel(4, 11))
            val faded = outgoing.pixel(4, 12)
            assertTrue(faded.red == 255 && faded.green in 126..129 && faded.blue in 126..129)
            assertEquals(faded, outgoing.pixel(4, 23))
            ui.click(4, 21)
            val clicksDuringSlide = clicks
            visible.value = true
            assertTrue(outgoing.pixels.contentEquals(ui.draw().pixels))
            ui.draw(60)
            val returning = ui.draw(110)
            assertEquals(Color.White, returning.pixel(4, 5))
            assertTrue(returning.pixel(4, 6).green in 62..66)
            assertEquals(Color.Red, ui.draw(160).pixel(4, 0))
            visible.value = false
            ui.draw()
            ui.draw(170)
            assertEquals(Color.White, ui.draw(270).pixel(4, 24))
            ui.click(4, 25)
            assertEquals(clicksDuringSlide, clicks)
            assertEquals(1, clicksDuringSlide)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun fadeKeepsItsSpaceUntilTheSpringSettles() {
        val visible = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.setContent {
                Row {
                    AnimatedVisibility(visible.value, exit = fadeOut(spring(100))) {
                        Box(Modifier.size(12.dp).background(Color.Red)) {}
                    }
                    Box(Modifier.size(8.dp).background(Color.Blue)) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(0, 0))
            visible.value = false
            ui.draw()
            ui.draw(0)
            val fading = ui.draw(20)
            assertTrue(fading.pixel(0, 0).green in 1..254)
            assertEquals(Color.Blue, fading.pixel(12, 4))
            val overshoot = ui.draw(50)
            assertEquals(Color.White, overshoot.pixel(0, 0))
            assertEquals(Color.Blue, overshoot.pixel(12, 4))
            assertEquals(Color.Blue, ui.draw(100).pixel(0, 4))
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun animatedSizeClipsPaintAndInputAtItsIntermediateEdge() {
        val width = mutableStateOf(20)
        var clicks = 0
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.animateContentSize(linear)) {
                    Box(Modifier.size(width.value.dp, 20.dp).background(Color.Red).clickable { clicks++ }) {}
                }
            }
            ui.draw()
            width.value = 80
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            assertEquals(Color.Red, middle.pixel(49, 5))
            assertEquals(Color.White, middle.pixel(50, 5))
            ui.click(50, 5)
            assertEquals(0, clicks)
            ui.click(49, 5)
            assertEquals(1, clicks)
            assertEquals(Color.Red, ui.draw(100).pixel(79, 5))
            ui.click(79, 5)
            assertEquals(2, clicks)
        }
    }

    @Test
    fun stateValuesRetargetFromDisplayedSizeColorAndOpacity() {
        val expanded = mutableStateOf(false)
        lateinit var count: State<Int>
        UiComposition().use { ui ->
            ui.setContent {
                val width by animateDpAsState(if (expanded.value) 80.dp else 20.dp, linear)
                val opacity by animateFloatAsState(if (expanded.value) 1f else 0f, linear)
                val color by animateColorAsState(if (expanded.value) Color.Blue else Color.Red, linear)
                count = animateIntAsState(if (expanded.value) Int.MAX_VALUE else Int.MIN_VALUE, linear)
                Box(Modifier.size(width, 10.dp).alpha(opacity).background(color)) {}
            }
            expanded.value = true
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            assertEquals(0, count.value)
            val mixed = middle.pixel(49, 3)
            assertTrue(mixed.green in 126..129 && mixed.red in 189..193 && mixed.blue in 189..193)
            assertEquals(Color.White, middle.pixel(50, 3))
            expanded.value = false
            assertEquals(mixed, ui.draw().pixel(49, 3))
            ui.draw(60)
            val returning = ui.draw(110)
            assertTrue(returning.pixel(34, 3).green > mixed.green)
            assertEquals(Color.White, returning.pixel(35, 3))
            assertEquals(Color.White, ui.draw(160).pixel(0, 0))
            assertEquals(Int.MIN_VALUE, count.value)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun transitionAndStateUseTheSameSubMillisecondFramePosition() {
        val moving = mutableStateOf(false)
        val short = tween(10, LinearEasing)
        UiComposition().use { ui ->
            ui.setContent {
                val trip = updateTransition(moving.value)
                val position by trip.animateDp(short) { if (it) 80.dp else 0.dp }
                val width by animateDpAsState(if (moving.value) 80.dp else 0.dp, short)
                Box(Modifier.offset(x = position)) { Box(Modifier.size(4.dp).background(Color.Red)) {} }
                Box(Modifier.offset(y = 6.dp)) { Box(Modifier.size(width, 4.dp).background(Color.Blue)) {} }
            }
            moving.value = true
            ui.draw()
            ui.sendFrame(900_000L)
            ui.sendFrame(5_400_000L)
            val middle = ui.draw()
            assertEquals(Color.White, middle.pixel(35, 1))
            assertEquals(Color.Red, middle.pixel(36, 1))
            assertEquals(Color.Blue, middle.pixel(35, 7))
            assertEquals(Color.White, middle.pixel(36, 7))
            ui.sendFrame(10_900_000L)
            val end = ui.draw()
            assertEquals(Color.Red, end.pixel(80, 1))
            assertEquals(Color.Blue, end.pixel(79, 7))
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun animatableReplacesAnActiveSequenceAndSnapCancelsTheReplacement() {
        val width = AnimatableFloat(10f)
        lateinit var scope: CoroutineScope
        UiComposition().use { ui ->
            ui.setContent {
                scope = rememberCoroutineScope()
                Box(Modifier.size(width.value.value.dp, 10.dp).background(Color.Blue)) {}
            }
            val first = scope.launch {
                width.animateTo(90f, linear)
                width.animateTo(10f, linear)
            }
            ui.draw(0)
            assertEquals(Color.Blue, ui.draw(50).pixel(49, 2))
            val replacement = scope.launch { width.animateTo(30f, linear) }
            assertTrue(first.isCancelled)
            ui.draw(60)
            val returning = ui.draw(110)
            assertEquals(Color.Blue, returning.pixel(39, 2))
            assertEquals(Color.White, returning.pixel(40, 2))
            width.snapTo(5f)
            assertTrue(replacement.isCancelled)
            val snapped = ui.draw(300)
            assertEquals(Color.Blue, snapped.pixel(4, 2))
            assertEquals(Color.White, snapped.pixel(5, 2))
            val replay = scope.launch {
                width.animateTo(80f, linear)
                width.animateTo(5f, linear)
            }
            ui.draw(310)
            assertEquals(Color.Blue, ui.draw(410).pixel(79, 2))
            ui.draw(420)
            val descending = ui.draw(470)
            assertEquals(Color.Blue, descending.pixel(41, 2))
            assertEquals(Color.White, descending.pixel(43, 2))
            assertEquals(Color.White, ui.draw(520).pixel(5, 2))
            assertTrue(replay.isCompleted && !replay.isCancelled)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun materialCurveAndDampedSpringHaveDifferentVisibleTravel() {
        val expanded = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                val width by animateDpAsState(if (expanded.value) 80.dp else 0.dp, tween(100))
                Box(Modifier.size(width, 10.dp).background(Color.Red)) {}
                Box(Modifier.background(Color.Blue).animateContentSize(spring(100))) {
                    Box(Modifier.size(5.dp, if (expanded.value) 40.dp else 0.dp)) {}
                }
            }
            ui.draw()
            expanded.value = true
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            // Standard easing has covered 77.56% of the distance by half time.
            assertEquals(Color.Red, middle.pixel(61, 2))
            assertEquals(Color.White, middle.pixel(62, 2))
            assertEquals(Color.Blue, middle.pixel(2, 41))
            assertEquals(Color.White, middle.pixel(2, 42))
            val end = ui.draw(100)
            assertEquals(Color.Red, end.pixel(79, 2))
            assertEquals(Color.Blue, end.pixel(2, 39))
            assertEquals(Color.White, end.pixel(2, 40))
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun capturedVisibilityReplaysTheLastFrameAfterContentIsRemoved() {
        val visible = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.setContent {
                CapturedAnimatedVisibility(visible.value, exit = fadeOut(tween(100, LinearEasing))) {
                    Box(Modifier.size(20.dp).background(Color.Red)) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(5, 5))
            visible.value = false
            assertEquals(Color.Red, ui.draw().pixel(5, 5))
            val middle = ui.draw(50)
            assertTrue(middle.pixel(5, 5).red in 128..255)
            assertEquals(Color.White, ui.draw(220).pixel(5, 5))
        }
    }

    @Test
    fun capturedVisibilitySlidesItsLastFrame() {
        val visible = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.setContent {
                CapturedAnimatedVisibility(visible.value, exit = slideOutVertically(24.dp, linear)) {
                    Box(Modifier.size(12.dp).background(Color.Red)) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(4, 4))
            visible.value = false
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            assertEquals(Color.White, middle.pixel(4, 4))
            assertTrue(middle.pixel(4, 16).red > 0)
        }
    }

    @Test
    fun animatedContentHonorsTransitionSpec() {
        val first = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.setContent {
                AnimatedContent(
                    targetState = first.value,
                    animationSpec = tween(100, LinearEasing),
                    transitionSpec = {
                        fadeIn(tween(100, LinearEasing)) togetherWith
                            (slideOutVertically(24.dp, tween(100, LinearEasing)) + fadeOut(tween(100, LinearEasing)))
                    },
                ) { state ->
                    Box(Modifier.size(20.dp).background(if (state) Color.Red else Color.Blue)) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(4, 4))
            first.value = false
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            val shifted = middle.pixel(4, 24)
            assertTrue(shifted.red > 200 && shifted.blue in 1..254, "exit transition did not slide: $shifted")
            val end = ui.draw(150)
            assertEquals(Color.Blue, end.pixel(4, 4))
        }
    }

    @Test
    fun mutableTransitionStateStaysBusyUntilExitCompletes() {
        val visible = MutableTransitionState(true)
        UiComposition().use { ui ->
            ui.setContent {
                CapturedAnimatedVisibility(visible, exit = fadeOut(tween(100, LinearEasing))) {
                    Box(Modifier.size(20.dp).background(Color.Red)) {}
                }
            }
            ui.draw()
            assertTrue(visible.isIdle)
            visible.targetState = false
            ui.draw()
            assertFalse(visible.isIdle)
            assertTrue(visible.currentState)
            ui.draw(0)
            ui.draw(50)
            assertFalse(visible.isIdle)
            assertTrue(visible.currentState)
            ui.draw(150)
            ui.draw()
            assertTrue(visible.isIdle)
            assertFalse(visible.currentState)
        }
    }

    @Test
    fun capturedVisibilityScalesItsLastFrame() {
        val visible = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.setContent {
                CapturedAnimatedVisibility(visible.value, exit = scaleOut(0.5f, linear)) {
                    Box(Modifier.size(20.dp).background(Color.Red)) {}
                }
            }
            assertEquals(Color.Red, ui.draw().pixel(10, 10))
            visible.value = false
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            assertEquals(Color.White, middle.pixel(1, 1))
            assertTrue(middle.pixel(10, 10).red > 0)
            assertEquals(Color.White, ui.draw(220).pixel(10, 10))
        }
    }

    private fun UiComposition.draw(millis: Long? = null): SoftwareRenderer {
        if (millis != null) sendFrame(millis * 1_000_000L)
        val renderer = SoftwareRenderer(100, 60, Color.White)
        renderer.render(render(renderer.width, renderer.height))
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int) = Color.fromArgb(pixels[y * width + x])

    private fun UiComposition.click(x: Int, y: Int) {
        val position = Offset(x.toFloat(), y.toFloat())
        pointerEvent(PointerEvent(PointerEventType.Press, position))
        pointerEvent(PointerEvent(PointerEventType.Release, position))
    }
}
