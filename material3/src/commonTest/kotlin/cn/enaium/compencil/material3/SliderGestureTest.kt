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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SliderGestureTest {
    @Test
    fun hoverMoveDoesNotDragAndPressedMoveUpdatesTheValue() {
        UiComposition().use { ui ->
            val value = mutableStateOf(0.2f)
            ui.setContent { MaterialTheme(lightColorScheme()) { Slider(value.value, { value.value = it }) } }
            ui.render(120, 44)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertEquals(0.2f, value.value)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(20f, 22f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertTrue(value.value > 0.6f, "pressed drag must update the slider, got ${value.value}")
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(80f, 22f)))
        }
    }

    @Test
    fun hoverMatchesRestAndPressNarrowsTheThumb() {
        UiComposition().use { ui ->
            val value = mutableStateOf(0.5f)
            val scheme = lightColorScheme()
            ui.setContent { MaterialTheme(scheme) { Slider(value.value, { value.value = it }) } }
            fun renderPixels(): List<Int> = SoftwareRenderer(120, 44, Color.White).use { renderer ->
                renderer.render(ui.render(120, 44))
                renderer.pixels.toList()
            }

            val rest = renderPixels()
            assertEquals(scheme.secondaryContainer, Color.fromArgb(rest[22 * 120 + 100]))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertEquals(rest, renderPixels(), "slider hover must not add a halo or widen the thumb")

            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(60f, 22f)))
            val pressed = renderPixels()
            val primaryPixelsAtCenter = (54..66).count {
                Color.fromArgb(pressed[22 * 120 + it]) == scheme.primary
            }
            assertEquals(2, primaryPixelsAtCenter, "pressed thumb must narrow from 4dp to 2dp")
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(60f, 22f)))
        }
    }

    @Test
    fun statefulSliderHoverMatchesRest() {
        UiComposition().use { ui ->
            val state = SliderState(0.5f)
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    Slider(state = state, onValueChange = { state.value = it })
                }
            }
            fun renderPixels(): List<Int> = SoftwareRenderer(120, 44, Color.White).use { renderer ->
                renderer.render(ui.render(120, 44))
                renderer.pixels.toList()
            }

            val rest = renderPixels()
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 22f)))
            assertEquals(rest, renderPixels(), "stateful slider hover must stay identical to rest")
        }
    }

    @Test
    fun statefulSliderUsesCustomColors() {
        UiComposition().use { ui ->
            val state = SliderState(0.5f)
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    Slider(
                        state = state,
                        onValueChange = {},
                        colors = SliderColors(
                            thumbColor = Color.Red,
                            activeTrackColor = Color.Green,
                            inactiveTrackColor = Color.Blue,
                        ),
                    )
                }
            }
            val colors = SoftwareRenderer(120, 44, Color.White).use { renderer ->
                renderer.render(ui.render(120, 44))
                renderer.pixels.map { Color.fromArgb(it) }.toSet()
            }
            assertTrue(Color.Green in colors, "custom active track color was ignored")
            assertTrue(Color.Blue in colors, "custom inactive track color was ignored")
            assertTrue(Color.Red in colors, "custom thumb color was ignored")
        }
    }

    @Test
    fun statefulSliderInvokesCustomSlotsAndUpdatesState() {
        UiComposition().use { ui ->
            val state = SliderState(0.2f)
            var thumbUses = 0
            var trackUses = 0
            var latest = -1f
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    Slider(
                        state = state,
                        onValueChange = { latest = it },
                        thumb = {
                            thumbUses++
                            Box(Modifier.size(10.dp).background(Color.Yellow)) {}
                        },
                        track = {
                            trackUses++
                            Box(Modifier.fillMaxWidth().height(8.dp).background(Color.Magenta)) {}
                        },
                    )
                }
            }
            val colors = SoftwareRenderer(120, 44, Color.White).use { renderer ->
                renderer.render(ui.render(120, 44))
                renderer.pixels.map { Color.fromArgb(it) }.toSet()
            }
            assertTrue(thumbUses > 0, "custom thumb was not composed")
            assertTrue(trackUses > 0, "custom track was not composed")
            assertTrue(Color.Yellow in colors)
            assertTrue(Color.Magenta in colors)

            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(82f, 22f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(82f, 22f)))
            assertTrue(state.value > 0.6f, "stateful slider did not update: ${state.value}")
            assertEquals(state.value, latest)
        }
    }
}
