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
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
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
    fun outlinedAndTextButtonsKeepContentVisibleOnHover() {
        val outlinedSource = MutableInteractionSource()
        UiComposition().use { ui ->
            ui.setContent {
                MaterialTheme {
                    Column {
                        OutlinedButton(
                            onClick = {},
                            modifier = Modifier.size(120.dp, 40.dp),
                            colors = ButtonColors(Color.White, Color.Red, Color.White, Color.Gray),
                            interactionSource = outlinedSource,
                        ) { Text("Hover") }
                        TextButton(
                            onClick = {},
                            modifier = Modifier.size(120.dp, 40.dp),
                            colors = ButtonColors(Color.White, Color.Red, Color.White, Color.Gray),
                        ) { Text("Hover") }
                    }
                }
            }
            val renderer = SoftwareRenderer(160, 100, Color.White)
            fun redCount(top: Int, bottom: Int): Int {
                renderer.render(ui.render(160, 100))
                var count = 0
                for (y in top until bottom) for (x in 0 until 120) {
                    val pixel = Color.fromArgb(renderer.pixels[y * 160 + x])
                    if (pixel.red > 150 && pixel.green < 100 && pixel.blue < 100) count++
                }
                return count
            }
            assertTrue(redCount(0, 40) > 0)
            assertTrue(redCount(40, 80) > 0)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(60f, 20f)))
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            redCount(0, 40)
            ui.sendFrame(160_000_000L)
            renderer.render(ui.render(160, 100))
            assertTrue(outlinedSource.isHovered.value, "outlined button was not hovered")
            assertTrue(renderer.pixels[10 * 160 + 12] != Color.White.toArgb(), "hover overlay did not apply")
            assertTrue(redCount(0, 40) > 0, "OutlinedButton lost its content on hover")
            assertTrue(redCount(40, 80) > 0, "TextButton content disappeared while OutlinedButton was hovered")
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(60f, 60f)))
            ui.sendFrame(170_000_000L)
            ui.sendFrame(245_000_000L)
            redCount(40, 80)
            ui.sendFrame(330_000_000L)
            renderer.render(ui.render(160, 100))
            assertTrue(renderer.pixels[50 * 160 + 12] != Color.White.toArgb(), "TextButton hover overlay did not apply")
            assertTrue(redCount(40, 80) > 0, "TextButton lost its content on hover")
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
            ui.sendFrame(400_000_000L)
            ui.sendFrame(800_000_000L)
            draw()
            assertEquals(red, pixel(23, 4))
            assertEquals(blue, pixel(25, 4))
            assertEquals(red, pixel(39, 17))
            assertEquals(blue, pixel(44, 38))
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
            progress.value = 0f
            draw()
            ui.sendFrame(900_000_000L)
            ui.sendFrame(1_300_000_000L)
            draw()
            assertFalse(renderer.pixels.contains(red))
            progress.value = 1f
            draw()
            ui.sendFrame(1_400_000_000L)
            ui.sendFrame(1_800_000_000L)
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
    fun navigationSelectionAnimatesBetweenInactiveAndActiveColors() {
        val selected = mutableStateOf(true)
        val colors = lightColorScheme()
        UiComposition().use { ui ->
            ui.setContent {
                MaterialTheme(colors) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selected.value,
                            onClick = {},
                            icon = {
                                Box(Modifier.size(24.dp).background(LocalContentColor.current)) {}
                            },
                        )
                    }
                }
            }
            fun iconColor(): Color {
                val brush = ui.render(240, 100).commands.filterIsInstance<DrawCommand.DrawRect>()
                    .single { it.rect.width == 24f }.brush as Brush.Solid
                return brush.color
            }
            assertEquals(colors.onSecondaryContainer, iconColor())
            selected.value = false
            ui.render(240, 100)
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            val mid = iconColor()
            assertNotEquals(colors.onSecondaryContainer, mid)
            assertNotEquals(colors.onSurfaceVariant, mid)
            ui.sendFrame(160_000_000L)
            assertEquals(colors.onSurfaceVariant, iconColor())
        }
    }

    @Test
    fun outlinedTextFieldLabelFloatsAndShrinksOnFocus() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val value = mutableStateOf("")
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    OutlinedTextField(
                        value = value.value,
                        onValueChange = { value.value = it },
                        label = "Name",
                        leadingIcon = { Box(Modifier.size(24.dp)) {} },
                    )
                }
            }
            fun label(): DrawCommand.DrawText = ui.render(240, 100).commands
                .filterIsInstance<DrawCommand.DrawText>()
                .single { it.layout.lines.singleOrNull()?.text == "Name" }
            val initial = label()
            assertEquals(52f, initial.origin.x)
            val initialY = initial.origin.y
            val initialHeight = initial.layout.height
            val initialWidth = initial.layout.width
            assertTrue(initialY > 0f)

            val point = Offset(120f, initial.origin.y - 5f)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            ui.render(240, 100)
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            val lifting = label()
            assertTrue(
                lifting.origin.y < initialY && lifting.origin.y > 0f,
                "label did not animate upward: $initialY -> ${lifting.origin.y}",
            )
            assertTrue(
                lifting.layout.height < initialHeight && lifting.layout.height > 16,
                "label did not shrink smoothly: $initialHeight -> ${lifting.layout.height}",
            )
            assertTrue(lifting.layout.width < initialWidth, "label did not narrow while floating")
            ui.sendFrame(160_000_000L)
            val floating = label()
            assertEquals(16f, floating.origin.x)
            assertEquals(0f, floating.origin.y)
            assertTrue(floating.layout.height < initialHeight)
            assertTrue(floating.layout.width < initialWidth)

            ui.clearFocus()
            ui.render(240, 100)
            ui.sendFrame(200_000_000L)
            ui.sendFrame(275_000_000L)
            val falling = label()
            assertTrue(
                falling.origin.y > 0f && falling.origin.y < initialY,
                "label did not animate back down: ${falling.origin.y}",
            )
            assertTrue(
                falling.layout.height > 16 && falling.layout.height < initialHeight,
                "label did not grow back smoothly: ${falling.layout.height}",
            )
            ui.sendFrame(360_000_000L)
            val collapsed = label()
            assertEquals(52f, collapsed.origin.x)
            assertEquals(initialY, collapsed.origin.y)
            assertEquals(initialHeight, collapsed.layout.height)
            assertEquals(initialWidth, collapsed.layout.width)
            assertFalse(ui.recomposer.frameClock.hasAwaiters())
        }
    }

    @Test
    fun dropdownMenuFadesInAndKeepsContentUntilExitCompletes() {
        val expanded = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.fillMaxSize()) {
                    DropdownMenu(expanded = expanded.value, onDismissRequest = {}) {
                        DropdownMenuItem("Item", {})
                    }
                }
            }
            fun hasItem(): Boolean {
                fun List<DrawCommand>.containsItem(): Boolean = any { command ->
                    when (command) {
                        is DrawCommand.DrawText ->
                            command.layout.lines.any { line -> line.text == "Item" }
                        is DrawCommand.DrawLayer -> command.content.commands.containsItem()
                        else -> false
                    }
                }
                return ui.render(200, 120).commands.containsItem()
            }
            assertFalse(hasItem())
            expanded.value = true
            ui.render(200, 120)
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            assertTrue(hasItem(), "menu was not composed during enter animation")
            ui.sendFrame(160_000_000L)
            ui.render(200, 120)
            expanded.value = false
            ui.render(200, 120)
            ui.sendFrame(200_000_000L)
            ui.sendFrame(250_000_000L)
            assertTrue(hasItem(), "menu was removed before its exit animation completed")
            ui.sendFrame(350_000_000L)
            assertFalse(hasItem(), "menu content was not removed after exit animation")
        }
    }

    @Test
    fun modalBottomSheetSlidesInAndOutThroughSheetState() {
        val state = SheetState(SheetValue.Expanded)
        val hide = mutableStateOf(false)
        UiComposition().use { ui ->
            ui.setContent {
                ModalBottomSheet(onDismissRequest = {}, sheetState = state) {
                    Box(Modifier.size(20.dp, 100.dp).background(Color.Red)) {}
                }
                LaunchedEffect(hide.value) {
                    if (hide.value) state.hide()
                }
            }
            val renderer = SoftwareRenderer(120, 200, Color.White)
            fun redCount(): Int {
                renderer.render(ui.render(120, 200))
                return renderer.pixels.count { pixel ->
                    val color = Color.fromArgb(pixel)
                    color.red > 200 && color.green < 200 && color.blue < 200
                }
            }
            assertEquals(0, redCount())
            ui.sendFrame(0L)
            ui.sendFrame(110_000_000L)
            val entering = redCount()
            ui.sendFrame(300_000_000L)
            val expanded = redCount()
            assertTrue(entering in 1 until expanded, "sheet did not slide in: entering=$entering expanded=$expanded")
            hide.value = true
            redCount()
            ui.sendFrame(400_000_000L)
            ui.sendFrame(490_000_000L)
            assertTrue(redCount() > 0, "sheet disappeared before hide animation completed")
            ui.sendFrame(700_000_000L)
            assertEquals(0, redCount(), "sheet remained after hide animation")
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
            fun thumbX(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawCircle>()
                .maxBy { it.radius }.let { it.center.x - it.radius }
            fun dotWidth(shapes: List<DrawCommand>) = shapes.filterIsInstance<DrawCommand.DrawCircle>()
                .filter { it.center.y >= 52f }
                .maxOfOrNull { it.radius * 2f } ?: 0f
            fun markWidth(shapes: List<DrawCommand>): Float {
                val scales = ArrayList<Float>()
                var scale = 1f
                var width = 0f
                for (command in shapes) {
                    when (command) {
                        is DrawCommand.PushTransform -> {
                            scales.add(scale)
                            scale *= kotlin.math.abs(command.matrix.a)
                        }
                        DrawCommand.PopTransform -> {
                            if (scales.isNotEmpty()) scale = scales.removeAt(scales.lastIndex)
                        }
                        is DrawCommand.DrawPath -> width = maxOf(width, command.path.bounds().width * scale)
                        else -> Unit
                    }
                }
                return width
            }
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
