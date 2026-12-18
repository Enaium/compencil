/*
 * MIT License
 *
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

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FluentCompositeTest {
    @Test
    fun iconButtonAndCompoundLabelFitAtBothDensitiesAndMirror() {
        for (density in FluentDensity.entries) for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            ui.density = Density(1f, 1.5f)
            ui.setContent {
                FluentTheme(density = density) {
                    Column {
                        Button({}, icon = Icons.Add) { Text("Add") }
                        CompoundButton({}, "Create meeting", "Start with an agenda", enabled = false)
                    }
                }
            }
            val display = ui.render(300, 240)
            val runs = display.commands.filterIsInstance<DrawCommand.DrawText>()
            var iconBounds: Rect? = null
            var iconPathCount = 0
            var transform = Matrix.Identity
            val transformStack = ArrayList<Matrix>()
            for (command in display.commands) {
                when (command) {
                    is DrawCommand.PushTransform -> {
                        transformStack.add(transform)
                        transform *= command.matrix
                    }
                    DrawCommand.PopTransform -> {
                        if (transformStack.isNotEmpty()) {
                            transform = transformStack.removeAt(transformStack.lastIndex)
                        }
                    }
                    is DrawCommand.DrawPath -> {
                        iconPathCount++
                        iconBounds = command.path.transformed(transform).bounds()
                    }
                    else -> Unit
                }
            }
            assertEquals(1, iconPathCount)
            val icon = checkNotNull(iconBounds)
            val centerX = (icon.left + icon.right) / 2f
            assertTrue(kotlin.math.abs(icon.width - icon.height) < .01f)
            val label = runs.single { it.layout.lines.first().text == "Add" }
            val gap = if (direction == LayoutDirection.Ltr) label.origin.x - (centerX + 10)
                else centerX - 10 - label.origin.x - label.layout.width
            assertEquals(if (density == FluentDensity.Compact) 4f else 6f, gap)
            assertTrue(kotlin.math.abs((icon.top + icon.bottom) / 2f -
                (label.origin.y + label.layout.height / 2f)) <= 1)
            val compound = ui.nodes().single { it.properties.role == SemanticsRole.Button && it.properties.disabled == true }
            for (run in runs.filter { it != label }) {
                assertEquals(lightFluentColorScheme().neutralForegroundDisabled, run.color)
                assertTrue(compound.bounds.top < run.origin.y && compound.bounds.bottom >= run.origin.y + run.layout.height)
            }
            assertNull(compound.properties.onClick)
        }
    }

    @Test
    fun wrappedCheckboxLabelTogglesOnceAndDisabledLabelIgnoresPresses() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            val checked = mutableStateOf(false)
            val enabled = mutableStateOf(true)
            var clicks = 0
            ui.layoutDirection = direction
            ui.setContent {
                Checkbox(checked.value, { checked.value = it; clicks++ }, enabled = enabled.value,
                    label = "Include the meeting notes")
            }
            val label = ui.render(116, 180).commands.filterIsInstance<DrawCommand.DrawText>().single()
            assertTrue(label.layout.lines.size > 1)
            val point = Offset(label.origin.x + 2, label.origin.y + label.layout.lines.last().top + 2)
            fun pressLabel() {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            }
            pressLabel()
            ui.render(116, 180)
            val node = ui.nodes().single { it.properties.role == SemanticsRole.Checkbox }
            assertEquals(true, node.properties.checked)
            assertEquals("Include the meeting notes", node.properties.label)
            assertEquals(1, clicks)
            enabled.value = false
            ui.render(116, 180)
            pressLabel()
            assertEquals(1, clicks)
            assertNull(ui.nodes().single { it.properties.role == SemanticsRole.Checkbox }.properties.onClick)
        }
    }

    @Test
    fun fieldLabelNamesEditableValueAndIconSlotsReserveBothLogicalEdges() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            val value = mutableStateOf("")
            ui.layoutDirection = direction
            ui.setContent {
                TextField(value.value, { value.value = it }, label = "Project title", isError = value.value.isEmpty(),
                    validationMessage = if (value.value.isEmpty()) "Enter a title" else null,
                    leadingIcon = { Icon(Icons.Search, "Leading", Modifier.size(20.dp)) },
                    trailingIcon = { IconButton({ value.value = "" }, Icons.Close, "Clear title") })
            }
            val display = ui.render(260, 100)
            val label = display.commands.filterIsInstance<DrawCommand.DrawText>().single { it.layout.lines.first().text == "Project title" }
            val editor = ui.nodes().single { it.properties.role == SemanticsRole.TextField }
            assertEquals("Project title", editor.properties.label)
            assertEquals(lightFluentColorScheme().neutralForeground1, label.color)
            assertEquals("Enter a title", editor.properties.stateDescription)
            val validation = display.commands.filterIsInstance<DrawCommand.DrawText>().single { it.layout.lines.first().text == "Enter a title" }
            assertEquals(lightFluentColorScheme().fieldErrorForeground, validation.color)
            val field = display.commands.filterIsInstance<DrawCommand.DrawBorder>().single().rect
            val bottomPixel = (field.bottom.toInt() - 1) * 260 + field.center.x.toInt()
            val renderer = SoftwareRenderer(260, 100)
            renderer.render(display)
            assertEquals(lightFluentColorScheme().fieldErrorBorder.toArgb(), renderer.pixels[bottomPixel])
            assertEquals(20, label.layout.lineHeight)
            val leading = ui.nodes().single { it.properties.contentDescription == "Leading" }.bounds
            val clear = ui.nodes().single { it.properties.label == "Clear title" }
            val trailing = clear.bounds
            assertEquals(32f, trailing.width)
            val (left, right) = if (direction == LayoutDirection.Ltr) leading to trailing else trailing to leading
            assertEquals(4f, editor.bounds.left - left.right)
            assertEquals(4f, right.left - editor.bounds.right)
            assertNotNull(editor.requestFocus).invoke()
            renderer.render(ui.render(260, 100))
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            ui.sendFrame(160_000_000L)
            renderer.render(ui.render(260, 100))
            assertEquals(lightFluentColorScheme().brandForeground.toArgb(), renderer.pixels[bottomPixel])
            assertEquals(renderer.pixels[bottomPixel], renderer.pixels[bottomPixel - 260])
            assertTrue(ui.textInput("Plan"))
            assertEquals("Plan", value.value)
            ui.render(260, 100)
            assertNull(ui.nodes().single { it.properties.role == SemanticsRole.TextField }.properties.stateDescription)
            assertNotNull(clear.properties.onClick).invoke()
            assertEquals("", value.value)
        }
    }

    @Test
    fun intentIconAndBodyKeepTheirHierarchyAcrossThemesAndWidths() {
        for (colors in listOf(lightFluentColorScheme(), darkFluentColorScheme())) UiComposition().use { ui ->
            ui.setContent {
                FluentTheme(colorScheme = colors) { MessageBar(FluentMessageBarIntent.Success, title = "Saved") { Text("Ready for review") } }
            }
            for (width in listOf(400, 140)) {
                val display = ui.render(width, 120)
                val runs = display.commands.filterIsInstance<DrawCommand.DrawText>()
                val title = runs.first()
                val body = runs.last()
                assertEquals(colors.neutralForeground1, title.color)
                assertEquals(colors.neutralForeground1, body.color)
                val icon = ui.nodes().single { it.properties.contentDescription == "Success" }.bounds
                assertEquals(20f, icon.width)
                assertEquals(8f, title.origin.x - icon.right)
                assertTrue(display.commands.filterIsInstance<DrawCommand.DrawBorder>().any { it.color == colors.statusSuccessBorder })
                if (width == 400) assertEquals(title.origin.y, body.origin.y)
                else assertTrue(body.origin.y >= title.origin.y + title.layout.height)
            }
        }
    }

    @Test
    fun splitMenuHasAnIndependentMirroredActivationTarget() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            var exports = 0
            var opens = 0
            ui.layoutDirection = direction
            ui.setContent { SplitButton({ exports++ }, { opens++ }, "Choose format") { Text("Export") } }
            ui.render(220, 48)
            val main = ui.nodes().single { it.properties.role == SemanticsRole.Button && it.properties.label == "Export" }
            val menu = ui.nodes().single { it.properties.label == "Choose format" }
            assertEquals(direction == LayoutDirection.Ltr, menu.bounds.center.x > main.bounds.center.x)
            assertFalse(menu.bounds.overlaps(main.bounds))
            assertTrue(menu.bounds.width >= 24)
            for (node in listOf(menu, main)) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, node.bounds.center))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, node.bounds.center))
            }
            assertEquals(1, exports)
            assertEquals(1, opens)
        }
    }

    @Test
    fun personaAndActionRemainSeparateInsideTheDefaultCard() {
        for (colors in listOf(lightFluentColorScheme(), darkFluentColorScheme())) UiComposition().use { ui ->
            ui.setContent {
                FluentTheme(colorScheme = colors) {
                    Card {
                        Persona("Maya Chen", secondaryText = "Project designer")
                        Button({}) { Text("View profile") }
                    }
                }
            }
            val display = ui.render(300, 180)
            val runs = display.commands.filterIsInstance<DrawCommand.DrawText>()
            val name = runs.single { it.layout.lines.first().text == "Maya Chen" }
            val details = runs.single { it.layout.lines.first().text == "Project designer" }
            val profile = ui.nodes().single { it.properties.role == SemanticsRole.Button }
            assertEquals(52f, name.origin.x) // 12 dp card inset, 32 dp avatar and 8 dp gap
            assertEquals(name.origin.x, details.origin.x)
            assertEquals(colors.neutralForeground2, details.color)
            assertEquals(12f, profile.bounds.left)
            assertEquals(12f, profile.bounds.top - (details.origin.y + details.layout.height))
        }
    }

    @Test
    fun checkedAndDisabledCheckboxesUseDifferentMarksInBothThemes() {
        for (colors in listOf(lightFluentColorScheme(), darkFluentColorScheme())) UiComposition().use { ui ->
            ui.setContent {
                FluentTheme(colorScheme = colors) {
                    Column {
                        Checkbox(true, {}, label = "Include notes")
                        Checkbox(true, {}, enabled = false, label = "Include archive")
                    }
                }
            }
            val display = ui.render(240, 100)
            val renderer = SoftwareRenderer(240, 100)
            renderer.render(display)
            assertEquals(colors.brandForeground.toArgb(), renderer.pixels[11 * 240 + 11])
            val marks = display.commands.filterIsInstance<DrawCommand.DrawPath>()
            assertEquals(listOf(colors.neutralForegroundInverted,
                colors.neutralForegroundDisabled), marks.map { (it.brush as Brush.Solid).color })
        }
    }

    private fun UiComposition.nodes(): Sequence<SemanticsNode> {
        fun SemanticsNode.descendants(): Sequence<SemanticsNode> = sequence {
            yield(this@descendants)
            for (child in children) yieldAll(child.descendants())
        }
        return assertNotNull(semanticsTree()).descendants()
    }
}
