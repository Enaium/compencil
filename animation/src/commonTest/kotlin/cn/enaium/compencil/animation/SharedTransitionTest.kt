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

    private fun UiComposition.draw(millis: Long? = null): SoftwareRenderer {
        if (millis != null) sendFrame(millis * 1_000_000L)
        val renderer = SoftwareRenderer(100, 60, Color.White)
        renderer.render(render(renderer.width, renderer.height))
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int) = Color.fromArgb(pixels[y * width + x])
}
