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
import kotlin.test.assertTrue

class MaterialMotionTest {
    @Test
    fun buttonHoverAndPressBlendThenSettle() {
        var clicks = 0
        UiComposition().use { ui ->
            ui.setContent {
                Button(
                    onClick = { clicks++ }, modifier = Modifier.size(48.dp, 40.dp), elevation = 0.dp,
                    colors = ButtonColors(Color.Black, Color.White, Color.Gray, Color.Black),
                ) {}
            }
            val renderer = SoftwareRenderer(60, 40)
            fun brightness(): Int {
                renderer.render(ui.render(60, 40))
                return Color.fromArgb(renderer.pixels[20 * 60 + 24]).red
            }
            val point = Offset(24f, 20f)
            assertEquals(0, brightness())
            ui.pointerEvent(PointerEvent(PointerEventType.Move, point))
            assertEquals(0, brightness())
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            val entering = brightness()
            ui.sendFrame(160_000_000L)
            val hovered = brightness()
            assertTrue(entering > 0 && entering < hovered)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
            assertEquals(hovered, brightness())
            ui.sendFrame(170_000_000L)
            ui.sendFrame(245_000_000L)
            val pressing = brightness()
            ui.sendFrame(340_000_000L)
            assertTrue(pressing > hovered && pressing < brightness())
            ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            assertEquals(1, clicks)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(59f, 39f)))
            brightness()
            ui.sendFrame(350_000_000L)
            ui.sendFrame(550_000_000L)
            assertEquals(0, brightness())
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
        }
    }

    @Test
    fun progressTravelsOnFramesAndStopsAtExactDeterminateValues() {
        val progress = mutableStateOf<Float?>(null)
        UiComposition().use { ui ->
            ui.density = Density(2f, 1f)
            ui.setContent {
                Column {
                    LinearProgressIndicator(progress = progress.value, color = Color.Red, trackColor = Color.Blue)
                    CircularProgressIndicator(Modifier.size(24.dp), progress.value, Color.Red, Color.Blue)
                }
            }
            val renderer = SoftwareRenderer(100, 60, Color.White)
            fun draw() = renderer.render(ui.render(100, 60))
            fun pixel(x: Int, y: Int) = renderer.pixels[y * 100 + x]
            val red = Color.Red.toArgb()
            val blue = Color.Blue.toArgb()
            ui.sendFrame(0L)
            draw()
            assertEquals(red, pixel(5, 4))
            assertEquals(blue, pixel(60, 4))
            assertEquals(red, pixel(31, 12))
            assertEquals(Color.White.toArgb(), pixel(24, 32))
            ui.sendFrame(350_000_000L)
            draw()
            assertEquals(blue, pixel(5, 4))
            assertEquals(red, pixel(60, 4))
            assertEquals(blue, pixel(31, 12))
            assertEquals(red, pixel(44, 38))
            progress.value = 0.25f
            draw()
            assertEquals(red, pixel(23, 4))
            assertEquals(blue, pixel(25, 4))
            assertEquals(red, pixel(39, 17))
            assertEquals(blue, pixel(44, 38))
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
            progress.value = 0f
            draw()
            assertFalse(renderer.pixels.contains(red))
            progress.value = 1f
            draw()
            assertFalse(renderer.pixels.contains(blue))
            assertEquals(Color.White.toArgb(), pixel(24, 32))
            progress.value = null
            draw()
            assertTrue(ui.recomposer.frameClock.hasAwaiters())
            ui.setContent {}
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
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
            fun shapes(): List<DrawCommand> = ui.render(80, 80).commands
            fun thumbX(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawRect>()
                .single { it.rect.width == 24f }.rect.left
            fun dotWidth(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawRect>()
                .singleOrNull { it.rect.top >= 52f }?.rect?.width ?: 0f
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
