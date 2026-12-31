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
package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CompositeLayoutTest {
    private val colors = lightColorScheme()

    @Test
    fun listRowsMeasureTextAfterReservingSideSlotsAndAlignWrappedContentToTheTop() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            ui.setContent {
                MaterialTheme(colors) {
                    Column {
                        ListItem({ Text("One") })
                        ListItem({ Text("Two") }, supportingContent = { Text("Subtitle") })
                        ListItem({ Text("Three") },
                            leadingContent = { Box(Modifier.size(24.dp).background(Color.Red)) {} },
                            supportingContent = { Text("This supporting text wraps across multiple lines") },
                            trailingContent = { Text("9m") })
                    }
                }
            }
            val frame = ui.render(236, 400)
            val rows = frame.commands.filterIsInstance<DrawCommand.DrawRect>().filter { it.brush == Brush.Solid(colors.surface) }
            assertEquals(listOf(56f, 72f), rows.take(2).map { it.rect.height })
            assertTrue(rows.last().rect.height >= 88f)
            val leading = frame.commands.filterIsInstance<DrawCommand.DrawRect>().single { it.brush == Brush.Solid(Color.Red) }.rect
            val title = frame.text("Three")
            val metadata = frame.text("9m")
            val supporting = frame.commands.filterIsInstance<DrawCommand.DrawText>().single { it.layout.lines.first().text.startsWith("This") }
            assertTrue(supporting.layout.lines.size > 1)
            assertEquals(rows.last().rect.top + 12f, leading.top)
            assertEquals(leading.top, title.origin.y)
            assertEquals(leading.top, metadata.origin.y)
            assertEquals(colors.onSurfaceVariant, metadata.color)
            assertEquals(16, metadata.layout.lineHeight)
            if (direction == LayoutDirection.Ltr) {
                assertEquals(16f, leading.left)
                assertEquals(leading.right + 16f, title.origin.x)
                assertEquals(220f, metadata.origin.x + metadata.layout.width)
            } else {
                assertEquals(220f, leading.right)
                assertEquals(leading.left - 16f, title.origin.x + title.layout.width)
                assertEquals(16f, metadata.origin.x)
            }
        }
    }

    @Test
    fun navigationSelectionMovesThePillAndKeepsIconAndLabelColorsDistinct() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            val saved = mutableStateOf(false)
            ui.setContent {
                MaterialTheme(colors) {
                    NavigationBar {
                        NavigationBarItem(!saved.value, { saved.value = false },
                            icon = { Box(Modifier.size(24.dp).background(LocalContentColor.current)) {} }, label = "Home")
                        NavigationBarItem(saved.value, { saved.value = true },
                            icon = { Box(Modifier.size(24.dp).background(LocalContentColor.current)) {} }, label = "Saved")
                    }
                }
            }
            val initial = ui.render(240, 100)
            saved.value = true
            ui.render(240, 100)
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            ui.sendFrame(160_000_000L)
            val next = ui.render(240, 100)
            for ((frame, label) in listOf(initial to "Home", next to "Saved")) {
                val pill = frame.commands.filterIsInstance<DrawCommand.DrawRoundRect>().single { it.brush == Brush.Solid(colors.secondaryContainer) }.rect
                val icon = frame.commands.filterIsInstance<DrawCommand.DrawRect>().single { it.brush == Brush.Solid(colors.onSecondaryContainer) }.rect
                val text = frame.text(label)
                assertEquals(64f, pill.width)
                assertEquals(32f, pill.height)
                assertEquals(pill.left + 20f, icon.left)
                assertEquals(pill.top + 4f, icon.top)
                assertEquals(pill.bottom + 4f, text.origin.y)
                assertEquals(colors.onSurface, text.color)
                val selectedOnLeft = (label == "Home") != direction.isRtl
                assertTrue(if (selectedOnLeft) pill.right < 120 else pill.left > 120)
            }
        }
    }

    @Test
    fun disabledAssistChipKeepsItsSlotInsetsAndDimsBothForegrounds() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            ui.setContent {
                MaterialTheme(colors) {
                    AssistChip({}, "Suggest", enabled = false, leadingIcon = {
                        Box(Modifier.size(18.dp).background(LocalContentColor.current)) {}
                    })
                }
            }
            val frame = ui.render(220, 80)
            val outline = frame.commands.filterIsInstance<DrawCommand.DrawBorder>().single()
            val disabled = colors.onSurface.withAlpha(0.38f)
            val icon = frame.commands.filterIsInstance<DrawCommand.DrawRect>().single { it.brush == Brush.Solid(disabled) }.rect
            val label = frame.text("Suggest")
            assertEquals(32f, outline.rect.height)
            val textEnd = label.origin.x + label.layout.width
            if (direction.isRtl) {
                assertEquals(8f, outline.rect.right - icon.right)
                assertEquals(8f, icon.left - textEnd)
                assertEquals(16f, label.origin.x - outline.rect.left)
            } else {
                assertEquals(8f, icon.left - outline.rect.left)
                assertEquals(8f, label.origin.x - icon.right)
                assertEquals(16f, outline.rect.right - textEnd)
            }
            assertEquals(disabled, label.color)
            assertEquals(colors.onSurface.withAlpha(0.12f), outline.color)
        }
    }

    @Test
    fun outlinedFieldFloatsItsLabelAcrossFocusAndRetainsTheEditorThroughTyping() {
        UiComposition().use { ui ->
            val value = mutableStateOf("")
            ui.setContent {
                MaterialTheme(colors) {
                    OutlinedTextField(value.value, { value.value = it }, label = "Name", placeholder = "Enter name",
                        isError = true, leadingIcon = { Box(Modifier.size(24.dp).background(LocalContentColor.current)) {} },
                        trailingIcon = { Box(Modifier.size(24.dp).background(LocalContentColor.current)) {} })
                }
            }
            val initial = ui.render(240, 100)
            val initialLabel = initial.text("Name")
            assertEquals(52f, initialLabel.origin.x)
            assertEquals(colors.error, initialLabel.color)
            assertTrue(initial.commands.filterIsInstance<DrawCommand.DrawText>().none { it.layout.lines.first().text == "Enter name" })
            val point = Offset(120f, initialLabel.origin.y - 5f)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
            ui.render(240, 100)
            ui.sendFrame(0L)
            ui.sendFrame(75_000_000L)
            ui.sendFrame(160_000_000L)
            val focused = ui.render(240, 100)
            val caption = focused.text("Name")
            val hint = focused.text("Enter name")
            val outline = focused.commands.filterIsInstance<DrawCommand.DrawPath>()
                .maxBy { it.path.bounds().width * it.path.bounds().height }
            var outlineOffsetY = 0f
            var currentOffsetY = 0f
            val transforms = ArrayList<Float>()
            for (command in focused.commands) {
                when (command) {
                    is DrawCommand.PushTransform -> {
                        transforms.add(currentOffsetY)
                        currentOffsetY += command.matrix.ty
                    }
                    DrawCommand.PopTransform -> {
                        if (transforms.isNotEmpty()) currentOffsetY = transforms.removeAt(transforms.lastIndex)
                    }
                    is DrawCommand.DrawPath -> if (command === outline) outlineOffsetY = currentOffsetY
                    else -> Unit
                }
            }
            val outlineTop = outline.path.bounds().top + outlineOffsetY
            assertEquals(16f, caption.origin.x)
            assertTrue(caption.origin.y < outlineTop && caption.origin.y + caption.layout.height > outlineTop)
            assertEquals(colors.error, (outline.brush as Brush.Solid).color)
            assertEquals(initialLabel.origin.x, hint.origin.x)
            assertTrue(ui.textInput("Ada"))
            val entered = ui.render(240, 100)
            assertEquals(hint.origin, entered.text("Ada").origin)
            assertNotNull(ui.focusedNode)
            val slots = entered.commands.filterIsInstance<DrawCommand.DrawRect>()
            assertTrue(slots.any { it.rect.width == 24f && it.brush == Brush.Solid(colors.onSurfaceVariant) })
            assertTrue(slots.any { it.rect.width == 24f && it.brush == Brush.Solid(colors.error) })
        }
    }

    @Test
    fun narrowDialogStacksConfirmAboveDismissAndMirrorsTheirEndAlignment() {
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            ui.setContent {
                MaterialTheme(colors) {
                    AlertDialog({}, confirmButton = { Box(Modifier.size(140.dp, 40.dp).background(Color.Red)) {} },
                        dismissButton = { Box(Modifier.size(120.dp, 40.dp).background(Color.Blue)) {} },
                        title = { Text("Remove route?") }, text = { Text("Your saved route will be removed.") })
                }
            }
            ui.render(320, 360)
            ui.sendFrame(0L)
            ui.sendFrame(200_000_000L)
            fun actions(width: Int): Pair<Rect, Rect> {
                val shapes = ui.render(width, 360).commands.filterIsInstance<DrawCommand.DrawRect>()
                return shapes.single { it.brush == Brush.Solid(Color.Red) }.rect to shapes.single { it.brush == Brush.Solid(Color.Blue) }.rect
            }
            val (confirm, dismiss) = actions(320)
            assertEquals(confirm.bottom + 8f, dismiss.top)
            if (direction.isRtl) assertEquals(confirm.left, dismiss.left) else assertEquals(confirm.right, dismiss.right)
            val (wideConfirm, wideDismiss) = actions(640)
            assertEquals(wideConfirm.top, wideDismiss.top)
            if (direction.isRtl) assertEquals(wideConfirm.right + 8f, wideDismiss.left)
            else assertEquals(wideDismiss.right + 8f, wideConfirm.left)
        }
    }

    private fun DisplayList.text(value: String) = commands.filterIsInstance<DrawCommand.DrawText>()
        .single { it.layout.lines.singleOrNull()?.text == value }
}
