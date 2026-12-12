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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.UiNode
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TransitionLayoutTest {
    private val linear = tween(100, LinearEasing)

    @Test
    fun childrenShareFramesAndRetargetFromTheirDisplayedValues() {
        val target = mutableStateOf(false)
        lateinit var transition: Transition<Boolean>
        lateinit var alpha: State<Float>
        lateinit var width: State<Dp>
        lateinit var count: State<Int>
        lateinit var color: State<Color>
        var observed = Triple(false, false, false)
        UiComposition().use { ui ->
            ui.setContent {
                transition = updateTransition(target.value)
                alpha = transition.animateFloat(linear) { if (it) 1f else 0f }
                width = transition.animateDp(tween(200, LinearEasing)) { if (it) 200.dp else 0.dp }
                count = transition.animateInt(linear) { if (it) Int.MAX_VALUE else Int.MIN_VALUE }
                color = transition.animateColor(linear) { if (it) Color.White else Color.Black }
                Box { observed = Triple(transition.currentState, transition.targetState, transition.isRunning) }
            }
            target.value = true
            ui.render(300, 100)
            assertEquals(Triple(false, true, true), observed)
            ui.frame(0)
            ui.frame(50)
            assertEquals(0.5f, alpha.value)
            assertEquals(50.dp, width.value)
            assertEquals(0, count.value)
            assertEquals(lerp(Color.Black, Color.White, 0.5f), color.value)
            ui.frame(100)
            assertEquals(1f, alpha.value)
            assertEquals(100.dp, width.value)
            assertEquals(Triple(false, true, true), observed)

            target.value = false
            ui.render(300, 100)
            assertEquals(Triple(false, false, true), observed)
            assertEquals(100.dp, width.value)
            ui.frame(110)
            ui.frame(160)
            assertEquals(0.5f, alpha.value)
            assertEquals(75.dp, width.value)
            ui.frame(310)
            assertEquals(0.dp, width.value)
            assertEquals(Int.MIN_VALUE, count.value)
            assertEquals(Triple(false, false, false), observed)
            assertFalse(ui.recomposer.hasPendingWork)

            target.value = true
            ui.render(300, 100)
            ui.frame(320)
            ui.frame(520)
            assertEquals(Triple(true, true, false), observed)
        }
    }

    @Test
    fun removingLastMovingChildSettlesAndDisposingTransitionCancelsItsFrame() {
        val target = mutableStateOf(0)
        val show = mutableStateOf(true)
        val moving = mutableStateOf(true)
        lateinit var transition: Transition<Int>
        lateinit var snapped: State<Int>
        lateinit var animated: State<Int>
        UiComposition().use { ui ->
            ui.setContent {
                if (show.value) {
                    transition = updateTransition(target.value)
                    snapped = transition.animateInt(tween(0)) { it }
                    if (moving.value) animated = transition.animateInt(linear) { it }
                }
            }
            target.value = 100
            ui.render(300, 100)
            ui.frame(0)
            ui.frame(30)
            assertEquals(30, animated.value)
            assertEquals(100, snapped.value)
            moving.value = false
            ui.render(300, 100)
            assertEquals(100, transition.currentState)
            assertFalse(transition.isRunning)
            assertFalse(ui.recomposer.hasPendingWork)
            target.value = 200
            ui.render(300, 100)
            assertEquals(200, snapped.value)
            assertEquals(200, transition.currentState)
            assertFalse(ui.recomposer.hasPendingWork)

            moving.value = true
            ui.render(300, 100)
            target.value = 300
            ui.render(300, 100)
            ui.frame(40)
            ui.frame(60)
            assertTrue(transition.isRunning)
            show.value = false
            ui.render(300, 100)
            assertFalse(transition.isRunning)
            assertFalse(ui.recomposer.hasPendingWork)
            ui.frame(500)
            assertEquals(220, animated.value)
        }
    }

    @Test
    fun rowPlacesSiblingAtAnimatedWidthAndResizesBothAxes() {
        val desired = mutableStateOf(IntSize(20, 10))
        lateinit var animated: UiNode
        lateinit var child: UiNode
        lateinit var sibling: UiNode
        UiComposition().use { ui ->
            ui.setContent {
                Row {
                    Box(Modifier.animateContentSize(linear)) {
                        animated = currentUiScope.node
                        val size = desired.value
                        Box(Modifier.size(size.width.dp, size.height.dp)) { child = currentUiScope.node }
                    }
                    Box(Modifier.size(8.dp)) { sibling = currentUiScope.node }
                }
            }
            fun checkSize(width: Int, height: Int) {
                assertEquals(IntSize(width, height), animated.size)
                assertEquals(width.toFloat(), sibling.bounds.left)
                assertEquals(animated.bounds.left, child.bounds.left)
                assertEquals(animated.bounds.top, child.bounds.top)
            }
            ui.render(300, 100)
            checkSize(20, 10)
            desired.value = IntSize(100, 50)
            ui.render(300, 100)
            checkSize(20, 10)
            assertEquals(IntSize(100, 50), child.size)
            ui.frame(0)
            ui.frame(50)
            checkSize(60, 30)
            desired.value = IntSize(40, 70)
            ui.render(300, 100)
            checkSize(60, 30)
            ui.frame(60)
            ui.frame(110)
            checkSize(50, 50)
            ui.frame(160)
            checkSize(40, 70)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun constraintsClampImmediatelyAndRemovalReleasesFrameWaiter() {
        val minWidth = mutableStateOf(0)
        val duration = mutableStateOf(100)
        val show = mutableStateOf(true)
        lateinit var animated: UiNode
        UiComposition().use { ui ->
            ui.setContent {
                if (show.value) {
                    Layout(measurePolicy = { scope, children, constraints ->
                        val child = children.single().measure(constraints.copy(minWidth = minWidth.value))
                        scope.layout(child.width, child.height) { x, y -> child.place(x, y) }
                    }) {
                        Box(Modifier.animateContentSize(tween(duration.value, LinearEasing))) {
                            animated = currentUiScope.node
                            Spacer(Modifier.size(80.dp, 20.dp))
                        }
                    }
                }
            }
            ui.render(100, 100)
            assertEquals(80, animated.width)
            ui.render(20, 100)
            assertEquals(20, animated.width)
            assertFalse(ui.recomposer.hasPendingWork)
            ui.render(100, 100)
            ui.frame(0)
            ui.frame(50)
            assertEquals(50, animated.width)
            minWidth.value = 70
            ui.render(100, 100)
            assertEquals(70, animated.width)
            ui.frame(60)
            ui.frame(110)
            assertEquals(75, animated.width)
            duration.value = 0
            ui.render(100, 100)
            assertEquals(80, animated.width)
            assertFalse(ui.recomposer.hasPendingWork)
            duration.value = 100
            minWidth.value = 0
            ui.render(20, 100)
            ui.render(100, 100)
            assertTrue(ui.recomposer.hasPendingWork)
            show.value = false
            ui.render(100, 100)
            assertFalse(ui.recomposer.hasPendingWork)
        }
    }

    @Test
    fun retargetAfterOvershootStartsFromOccupiedBounds() {
        val desiredWidth = mutableStateOf(20)
        val spec = mutableStateOf(tween(100, Easing { it * 3f }))
        lateinit var animated: UiNode
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.animateContentSize(spec.value).size(desiredWidth.value.dp, 20.dp)) {
                    animated = currentUiScope.node
                }
            }
            ui.render(300, 100)
            desiredWidth.value = 280
            ui.render(300, 100)
            ui.frame(0)
            ui.frame(50)
            assertEquals(300, animated.width)
            spec.value = linear
            desiredWidth.value = 100
            ui.render(300, 100)
            ui.frame(60)
            ui.frame(110)
            assertEquals(200, animated.width)
            ui.frame(160)
            assertEquals(100, animated.width)
        }
    }

    private fun UiComposition.frame(millis: Long) {
        sendFrame(millis * 1_000_000L)
        render(300, 100)
    }
}
