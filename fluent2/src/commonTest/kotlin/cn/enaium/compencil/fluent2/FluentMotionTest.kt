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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FluentMotionTest {
    @Test
    fun toggleBlendsToSelectedColorOnClickAndPreservesDisabledFill() {
        val checked = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        val colors = lightFluentColorScheme()
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme(colorScheme = colors) {
                    ToggleButton(checked.value, { checked.value = !checked.value }, Modifier.size(48.dp, 32.dp), enabled.value) {}
                }
            }
            val renderer = SoftwareRenderer(60, 40)
            fun fill(): Color {
                renderer.render(ui.render(60, 40))
                return Color.fromArgb(renderer.pixels[16 * 60 + 24])
            }
            val point = Offset(24f, 16f)
            assertEquals(colors.neutralBackground1, fill())
            ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(59f, 39f)))
            assertTrue(checked.value)
            assertEquals(colors.neutralBackground1, fill())
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            assertTrue(fill().red in colors.neutralBackgroundSelected.red + 1 until colors.neutralBackground1.red)
            ui.sendFrame(160_000_000L)
            assertEquals(colors.neutralBackgroundSelected, fill())
            enabled.value = false
            fill()
            ui.sendFrame(170_000_000L)
            ui.sendFrame(340_000_000L)
            assertEquals(colors.neutralBackgroundDisabled, fill())
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
        }
    }

    @Test
    fun spinnerRotatesAndBarTravelsUntilRemovedOrDeterminate() {
        val progress = mutableStateOf<Float?>(null)
        val spinning = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.density = Density(2f, 1f)
            ui.setContent {
                Column {
                    ProgressBar(value = progress.value, color = Color.Red)
                    if (spinning.value) Spinner(Modifier.size(24.dp), color = Color.Red)
                }
            }
            val renderer = SoftwareRenderer(100, 60, Color.White)
            fun draw() = renderer.render(ui.render(100, 60))
            fun pixel(x: Int, y: Int) = renderer.pixels[y * 100 + x]
            val red = Color.Red.toArgb()
            ui.sendFrame(0L)
            draw()
            assertEquals(red, pixel(8, 4))
            assertNotEquals(red, pixel(50, 4))
            assertEquals(red, pixel(39, 17))
            ui.sendFrame(350_000_000L)
            draw()
            assertNotEquals(red, pixel(8, 4))
            assertEquals(red, pixel(50, 4))
            assertNotEquals(red, pixel(39, 17))
            assertEquals(red, pixel(9, 47))
            assertEquals(Color.White.toArgb(), pixel(24, 32))
            progress.value = 0.25f
            ui.layoutDirection = LayoutDirection.Rtl
            draw()
            assertNotEquals(red, pixel(74, 4))
            assertEquals(red, pixel(76, 4))
            assertTrue(ui.recomposer.frameClock.hasAwaiters())
            spinning.value = false
            draw()
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
            assertEquals(Color.White.toArgb(), pixel(9, 47))
        }
    }

    @Test
    fun selectionMarksAndRtlThumbReverseFromDisplayedGeometry() {
        val checked = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        UiComposition().use { ui ->
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                Column {
                    Switch(checked.value, { checked.value = it }, enabled = enabled.value)
                    Checkbox(checked.value, null, enabled = enabled.value)
                    RadioButton(checked.value, null, enabled = enabled.value)
                }
            }
            fun shapes(): List<DrawCommand> = ui.render(80, 120).commands
            fun thumbX(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawRect>()
                .single { it.rect.width == 14f }.rect.left
            fun dotWidth(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawRect>()
                .singleOrNull { it.rect.top >= 36f }?.rect?.width ?: 0f
            fun markWidth(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawPath>()
                .maxOfOrNull { it.path.bounds().width } ?: 0f
            fun click() {
                val point = Offset(10f, 10f)
                ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            }
            val off = shapes()
            assertEquals(0f, dotWidth(off))
            assertEquals(0f, markWidth(off))
            click()
            assertTrue(checked.value)
            assertEquals(thumbX(off), thumbX(shapes()))
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            val turningOn = shapes()
            assertTrue(thumbX(turningOn) < thumbX(off))
            assertTrue(dotWidth(turningOn) > 0f && markWidth(turningOn) > 0f)
            click()
            assertFalse(checked.value)
            assertEquals(thumbX(turningOn), thumbX(shapes()))
            ui.sendFrame(80_000_000L)
            ui.sendFrame(155_000_000L)
            val turningOff = shapes()
            assertTrue(thumbX(turningOff) > thumbX(turningOn) && thumbX(turningOff) < thumbX(off))
            assertTrue(dotWidth(turningOff) < dotWidth(turningOn))
            assertTrue(markWidth(turningOff) < markWidth(turningOn))
            ui.sendFrame(300_000_000L)
            val settled = shapes()
            assertEquals(thumbX(off), thumbX(settled))
            assertEquals(0f, dotWidth(settled))
            assertEquals(0f, markWidth(settled))
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
            enabled.value = false
            shapes()
            click()
            assertFalse(checked.value)
        }
    }
}
