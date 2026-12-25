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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedTransitionTest {

    @Test
    fun matchingKeyAnimatesBoundsThroughOverlay() {
        val visible = mutableStateOf(true)
        val offsetX = mutableStateOf(0)
        lateinit var sharedState: SharedContentState
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout {
                    val state = rememberSharedContentState("card")
                    sharedState = state
                    Row {
                        if (offsetX.value > 0) {
                            Spacer(Modifier.size(offsetX.value.dp, 12.dp))
                        }
                        if (visible.value) {
                            Box(
                                Modifier
                                    .sharedElement(state, "card") {
                                        Box(Modifier.size(16.dp).background(Color.Red)) {}
                                    }
                                    .size(16.dp)
                                    .background(Color.Blue),
                            ) {}
                        }
                    }
                }
            }
            val initial = ui.draw()
            assertEquals(Color.Blue, initial.pixel(4, 4))
            assertFalse(sharedState.isMatchFound)
            assertEquals(Rect(0f, 0f, 16f, 16f), sharedState.bounds)

            visible.value = false
            ui.draw()
            offsetX.value = 40
            visible.value = true
            ui.draw()
            assertTrue(sharedState.isMatchFound)
            assertEquals(Rect(40f, 0f, 56f, 16f), sharedState.bounds)

            val starting = ui.draw(0)
            assertEquals(Color.Red, starting.pixel(4, 4))
            assertEquals(Color.White, starting.pixel(44, 4))

            ui.draw(150)
            val middle = ui.draw(300)
            assertEquals(Color.White, middle.pixel(4, 4))
            assertEquals(Color.Red, middle.pixel(25, 4))
            assertEquals(Color.White, middle.pixel(44, 4))
            assertEquals(0.5f, sharedState.progress, absoluteTolerance = 0.01f)

            val finished = ui.draw(450)
            assertFalse(sharedState.isMatchFound)
            assertEquals(Rect(40f, 0f, 56f, 16f), sharedState.bounds)
            assertEquals(Color.White, finished.pixel(4, 4))
            assertEquals(Color.Blue, finished.pixel(44, 4))
        }
    }

    @Test
    fun sharedOverlayIsRelativeToPaddedContentOrigin() {
        val visible = mutableStateOf(true)
        val offsetX = mutableStateOf(0)
        lateinit var sharedState: SharedContentState
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout(Modifier.size(100.dp, 60.dp).padding(16.dp)) {
                    val state = rememberSharedContentState("padded")
                    sharedState = state
                    Row {
                        if (offsetX.value > 0) {
                            Spacer(Modifier.size(offsetX.value.dp, 12.dp))
                        }
                        if (visible.value) {
                            Box(
                                Modifier
                                    .sharedElement(state, "padded") {
                                        Box(Modifier.size(16.dp).background(Color.Red)) {}
                                    }
                                    .size(16.dp),
                            ) {}
                        }
                    }
                }
            }
            ui.draw()
            assertEquals(Rect(16f, 16f, 32f, 32f), sharedState.bounds)

            visible.value = false
            ui.draw()
            offsetX.value = 40
            visible.value = true
            ui.draw()
            assertTrue(sharedState.isMatchFound)
            assertEquals(Rect(56f, 16f, 72f, 32f), sharedState.bounds)

            val starting = ui.draw(0)
            assertEquals(Color.Red, starting.pixel(20, 20))
            assertEquals(Color.White, starting.pixel(36, 20))

            ui.draw(150)
            val middle = ui.draw(300)
            assertEquals(Color.Red, middle.pixel(40, 20))
        }
    }

    @Test
    fun cancellingSharedOverlayResetsSupersededState() {
        val visible = mutableStateOf(true)
        val phase = mutableStateOf(0)
        val stateA = SharedContentState("card")
        val stateB = SharedContentState("card")
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout {
                    val offset = when (phase.value) {
                        0 -> 0
                        1 -> 40
                        else -> 60
                    }
                    Row {
                        if (offset > 0) Spacer(Modifier.size(offset.dp, 12.dp))
                        if (visible.value) {
                            if (phase.value == 2) {
                                Box(
                                    Modifier
                                        .sharedElement(stateB, "card") {
                                            Box(Modifier.size(16.dp).background(Color.Green)) {}
                                        }
                                        .size(16.dp),
                                ) {}
                            } else {
                                Box(
                                    Modifier
                                        .sharedElement(stateA, "card") {
                                            Box(Modifier.size(16.dp).background(Color.Red)) {}
                                        }
                                        .size(16.dp),
                                ) {}
                            }
                        }
                    }
                }
            }
            ui.draw()
            visible.value = false
            ui.draw()
            phase.value = 1
            visible.value = true
            ui.draw()
            ui.draw(0)
            ui.draw(150)
            assertTrue(stateA.isMatchFound)
            assertEquals(Rect(40f, 0f, 56f, 16f), stateA.bounds)

            phase.value = 2
            ui.draw()
            assertFalse(stateA.isMatchFound)
            assertEquals(1f, stateA.progress)
            assertEquals(Rect(40f, 0f, 56f, 16f), stateA.bounds)
            assertEquals(stateA.bounds, stateA.currentBounds)
            assertTrue(stateB.isMatchFound)
            assertEquals(Rect(60f, 0f, 76f, 16f), stateB.bounds)
        }
    }

    @Test
    fun disposingSharedTransitionResetsActiveStates() {
        val visible = mutableStateOf(true)
        val offsetX = mutableStateOf(0)
        lateinit var sharedState: SharedContentState
        val ui = UiComposition()
        try {
            ui.setContent {
                SharedTransitionLayout {
                    val state = rememberSharedContentState("dispose")
                    sharedState = state
                    Row {
                        if (offsetX.value > 0) {
                            Spacer(Modifier.size(offsetX.value.dp, 12.dp))
                        }
                        if (visible.value) {
                            Box(
                                Modifier
                                    .sharedElement(state, "dispose") {
                                        Box(Modifier.size(16.dp).background(Color.Red)) {}
                                    }
                                    .size(16.dp),
                            ) {}
                        }
                    }
                }
            }
            ui.draw()
            visible.value = false
            ui.draw()
            offsetX.value = 40
            visible.value = true
            ui.draw()
            ui.draw(0)
            ui.draw(150)
            assertTrue(sharedState.isMatchFound)
            assertTrue(sharedState.progress < 1f)

            ui.close()
            assertFalse(sharedState.isMatchFound)
            assertEquals(1f, sharedState.progress)
            assertEquals(sharedState.bounds, sharedState.currentBounds)
        } finally {
            ui.close()
        }
    }

    @Test
    fun sharedBoundsHonorsBoundsTransformAndClip() {
        val visible = mutableStateOf(true)
        val offsetX = mutableStateOf(0)
        lateinit var sharedState: SharedContentState
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout {
                    val state = rememberSharedContentState("bounds")
                    sharedState = state
                    Row {
                        if (offsetX.value > 0) Spacer(Modifier.size(offsetX.value.dp, 12.dp))
                        if (visible.value) {
                            Box(
                                Modifier
                                    .sharedBounds(
                                        state,
                                        "bounds",
                                        boundsTransform = { _, _ -> tween(100, LinearEasing) },
                                        clip = true,
                                    ) {
                                        Box(Modifier.size(16.dp).background(Color.Red)) {}
                                    }
                                    .size(16.dp)
                                    .background(Color.Blue),
                            ) {}
                        }
                    }
                }
            }
            ui.draw()
            visible.value = false
            ui.draw()
            offsetX.value = 40
            visible.value = true
            ui.draw()
            ui.draw(0)
            ui.draw(50)
            val middle = ui.draw(100)
            assertEquals(Rect(20f, 0f, 36f, 16f), sharedState.currentBounds)
            assertEquals(0.5f, sharedState.progress, absoluteTolerance = 0.01f)
            assertEquals(Color.Red, middle.pixel(25, 8))
            assertEquals(Color.White, middle.pixel(4, 8))
            val finished = ui.draw(150)
            assertEquals(Rect(40f, 0f, 56f, 16f), sharedState.bounds)
            assertFalse(sharedState.isMatchFound)
            assertEquals(Color.Blue, finished.pixel(44, 8))
        }
    }

    @Test
    fun animateBoundsInterpolatesNodeWithoutOverlayContent() {
        val visible = mutableStateOf(true)
        val offsetX = mutableStateOf(0)
        lateinit var sharedState: SharedContentState
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout {
                    val state = rememberSharedContentState("self")
                    sharedState = state
                    Row {
                        if (offsetX.value > 0) Spacer(Modifier.size(offsetX.value.dp, 12.dp))
                        if (visible.value) {
                            Box(
                                Modifier
                                    .animateBounds(
                                        state,
                                        boundsTransform = { _, _ -> tween(100, LinearEasing) },
                                    )
                                    .size(16.dp)
                                    .background(Color.Blue),
                            ) {}
                        }
                    }
                }
            }
            ui.draw()
            visible.value = false
            ui.draw()
            offsetX.value = 40
            visible.value = true
            ui.draw()
            ui.draw(0)
            ui.draw(50)
            val middle = ui.draw(100)
            assertEquals(Rect(20f, 0f, 36f, 16f), sharedState.currentBounds)
            assertEquals(Color.Blue, middle.pixel(24, 8))
            assertEquals(Color.White, middle.pixel(4, 8))
            val finished = ui.draw(150)
            assertEquals(Color.Blue, finished.pixel(44, 8))
            assertEquals(Color.White, finished.pixel(24, 8))
        }
    }

    private fun UiComposition.draw(millis: Long? = null): SoftwareRenderer {
        if (millis != null) sendFrame(millis * 1_000_000L)
        val renderer = SoftwareRenderer(100, 60, Color.White)
        renderer.render(render(renderer.width, renderer.height))
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int) = Color.fromArgb(pixels[y * width + x])
}
