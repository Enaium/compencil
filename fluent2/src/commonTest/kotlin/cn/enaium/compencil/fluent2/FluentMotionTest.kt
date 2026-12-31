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
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
            assertNotEquals(red, pixel(76, 4))
            ui.sendFrame(400_000_000L)
            ui.sendFrame(475_000_000L)
            draw()
            assertTrue(ui.recomposer.frameClock.hasAwaiters())
            ui.sendFrame(560_000_000L)
            draw()
            assertNotEquals(red, pixel(74, 4))
            assertEquals(red, pixel(76, 4))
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
            fun thumbX(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawCircle>()
                .single { it.radius == 7f }.let { it.center.x - it.radius }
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

    @Test
    fun sliderExternalValueAnimatesAndPressedDragSnapsToThePointer() {
        val value = mutableStateOf(0.2f)
        val colors = lightFluentColorScheme()
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme(colorScheme = colors) {
                    Slider(value.value, { value.value = it })
                }
            }
            val renderer = SoftwareRenderer(120, 32, Color.White)
            fun draw() = renderer.render(ui.render(120, 32))
            fun pixel(x: Int): Int = renderer.pixels[16 * 120 + x]
            draw()
            assertEquals(colors.neutralStroke1.toArgb(), pixel(60))
            value.value = 0.8f
            draw()
            assertEquals(colors.neutralStroke1.toArgb(), pixel(60))
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            draw()
            assertEquals(colors.brandBackground.toArgb(), pixel(60))
            ui.sendFrame(170_000_000L)
            draw()
            assertEquals(colors.brandBackground.toArgb(), pixel(60))
            value.value = 0.2f
            draw()
            assertEquals(colors.brandBackground.toArgb(), pixel(60))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 16f)))
            draw()
            assertEquals(0f, value.value)
            assertEquals(colors.neutralStroke1.toArgb(), pixel(60))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 16f)))
        }
    }

    @Test
    fun dialogScrimAndSurfaceFadeAndScaleInOnFrames() {
        val show = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    if (show.value) {
                        Dialog(onDismissRequest = {}) {
                            Box(Modifier.size(40.dp).background(Color.Red)) {}
                        }
                    }
                }
            }
            val renderer = SoftwareRenderer(200, 100, Color.White)
            fun render() = renderer.render(ui.render(200, 100))
            fun pixel(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * 200 + x])
            render()
            assertEquals(Color.White, pixel(100, 50))
            show.value = true
            render()
            assertEquals(Color.White, pixel(100, 50))
            ui.sendFrame(0L)
            ui.sendFrame(100_000_000L)
            render()
            val mid = pixel(100, 50)
            assertNotEquals(Color.Red, mid)
            assertNotEquals(Color.White, mid)
            ui.sendFrame(250_000_000L)
            render()
            assertEquals(Color.Red, pixel(100, 50))
            assertNotEquals(Color.White, pixel(4, 4))
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
        }
    }

    @Test
    fun accordionExpansionAnimatesHeightAndRetainsPanelThroughCollapse() {
        val expanded = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    Accordion {
                        AccordionItem(expanded.value, { expanded.value = it }) {
                            AccordionHeader("Shipping")
                            AccordionPanel { Text("Carrier details") }
                        }
                    }
                }
            }
            ui.render(400, 300)
            assertNull(ui.findLabel("Carrier details"))
            expanded.value = true
            ui.render(400, 300)
            val entering = assertNotNull(ui.findLabel("Carrier details"))
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            ui.render(400, 300)
            val mid = assertNotNull(ui.findLabel("Carrier details"))
            ui.sendFrame(250_000_000L)
            ui.render(400, 300)
            val expandedPanel = assertNotNull(ui.findLabel("Carrier details"))
            assertTrue(mid.bounds.height > entering.bounds.height, "panel did not grow: ${entering.bounds} -> ${mid.bounds}")
            assertTrue(expandedPanel.bounds.height > mid.bounds.height, "panel did not finish growing")
            expanded.value = false
            ui.render(400, 300)
            assertNotNull(ui.findLabel("Carrier details"))
            ui.sendFrame(300_000_000L)
            ui.sendFrame(350_000_000L)
            ui.render(400, 300)
            assertNotNull(ui.findLabel("Carrier details"))
            ui.sendFrame(500_000_000L)
            ui.render(400, 300)
            assertNull(ui.findLabel("Carrier details"))
        }
    }

    @Test
    fun toastHostAnimatesEntryAndRetainsToastUntilExitCompletes() {
        val state = ToastHostState()
        UiComposition().use { ui ->
            ui.setContent {
                FluentTheme {
                    ToastHost(state) { Box(Modifier.fillMaxSize()) {} }
                }
            }
            ui.render(320, 200)
            val id = state.showToast("Saved")
            ui.render(320, 200)
            ui.render(320, 200)
            assertNotNull(ui.findLabel("Saved"))
            ui.sendFrame(0L)
            ui.sendFrame(100_000_000L)
            ui.sendFrame(240_000_000L)
            ui.render(320, 200)
            assertNotNull(ui.findLabel("Saved"))
            state.dismissToast(id)
            ui.render(320, 200)
            assertNotNull(ui.findLabel("Saved"))
            ui.sendFrame(300_000_000L)
            ui.sendFrame(350_000_000L)
            ui.render(320, 200)
            assertNotNull(ui.findLabel("Saved"))
            ui.sendFrame(500_000_000L)
            ui.render(320, 200)
            assertNull(ui.findLabel("Saved"))
        }
    }

    private fun UiComposition.findLabel(label: String): SemanticsNode? {
        fun SemanticsNode.descendants(): Sequence<SemanticsNode> = sequence {
            yield(this@descendants)
            for (child in children) yieldAll(child.descendants())
        }
        return semanticsTree()?.let { root -> root.descendants().firstOrNull { it.properties.label == label } }
    }
}
