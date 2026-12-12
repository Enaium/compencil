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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.fluent2.Alert
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Card
import cn.enaium.compencil.fluent2.CardFooter
import cn.enaium.compencil.fluent2.CardHeader
import cn.enaium.compencil.fluent2.CardPreview
import cn.enaium.compencil.fluent2.Carousel
import cn.enaium.compencil.fluent2.FluentAlertIntent
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.InfoLabel
import cn.enaium.compencil.fluent2.InteractionTag
import cn.enaium.compencil.fluent2.Label
import cn.enaium.compencil.fluent2.List
import cn.enaium.compencil.fluent2.ListItem
import cn.enaium.compencil.fluent2.MenuButton
import cn.enaium.compencil.fluent2.MenuItemCheckbox
import cn.enaium.compencil.fluent2.MenuItemRadio
import cn.enaium.compencil.fluent2.MenuList
import cn.enaium.compencil.fluent2.MenuPopover
import cn.enaium.compencil.fluent2.MessageBarGroup
import cn.enaium.compencil.fluent2.TextField
import cn.enaium.compencil.fluent2.Textarea
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.width

@Composable
internal fun FluentTextareaExample() {
    val note = remember { mutableStateOf("") }
    val accepted = remember { mutableStateOf(false) }
    ExtraGroup("Multiline note") {
        Label("Note", required = true)
        Spacer(Modifier.padding(top = 4.dp))
        Textarea(note.value, { note.value = it }, label = null, placeholder = "Add a note", minLines = 4)
        Label("Project label")
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
            InteractionTag("Design", dismissible = true)
            InteractionTag("Research", dismissible = true)
        }
        InfoLabel("Shared with the team", "Everyone in the workspace can edit this note.")
    }
    ExtraGroup("Components") {
        Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            Button({ accepted.value = !accepted.value }, appearance = if (accepted.value) FluentButtonAppearance.Primary else FluentButtonAppearance.Secondary) {
                Text(if (accepted.value) "Accepted" else "Accept note")
            }
            MessageBarGroup { Alert(FluentAlertIntent.Info, "Changes save automatically") }
        }
    }
}

@Composable
internal fun FluentListExample() {
    val selected = remember { mutableStateOf("Design review") }
    ExtraGroup("Project list") {
        List {
            listOf("Design review", "Weekly planning", "Release checklist").forEach { title ->
                ListItem(title, selected = selected.value == title, onClick = { selected.value = title },
                    secondaryText = if (selected.value == title) "Selected" else "Open item")
            }
        }
    }
    ExtraGroup("Selected item") { ExtraDetail(selected.value) }
}

@Composable
internal fun FluentAlertExample() {
    Column(verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        for (intent in FluentAlertIntent.entries) {
            Alert(intent, "${intent.name} alert", action = { Button({}, content = { Text("Action") }) })
        }
    }
}

@Composable
internal fun FluentCarouselExample() {
    val selected = remember { mutableStateOf(0) }
    ExtraGroup("Featured projects") {
        Carousel(itemCount = 4, selectedIndex = selected.value, onSelectedIndexChange = { selected.value = it }) { index ->
            Card(Modifier.width(240.dp)) {
                Text("Project ${index + 1}", style = FluentTheme.typography.subtitle2)
                Text("A horizontal card in the Fluent carousel.", style = FluentTheme.typography.body1,
                    color = FluentTheme.colors.neutralForeground2)
            }
        }
    }
}

@Composable
internal fun FluentMenuOptionsExample() {
    val open = remember { mutableStateOf(false) }
    val checked = remember { mutableStateOf(true) }
    val chosen = remember { mutableStateOf("Comfortable") }
    ExtraGroup("Menu options") {
        MenuButton(open = open.value, onOpenChange = { open.value = it }, content = {
            Box(Modifier.background(FluentTheme.colors.brandBackground, cn.enaium.compencil.graphics.RoundedCornerShape(4.dp))
                .padding(horizontal = 13.dp, vertical = 6.dp)) {
                Text("Open options", color = FluentTheme.colors.onBrand, style = FluentTheme.typography.body1Strong)
            }
        }, menuContent = {
            MenuItemCheckbox(checked.value, { checked.value = it }, "Show completed")
            MenuItemRadio(chosen.value == "Comfortable", { chosen.value = "Comfortable" }, "Comfortable")
            MenuItemRadio(chosen.value == "Compact", { chosen.value = "Compact" }, "Compact")
        })
    }
    ExtraDetail("${if (checked.value) "Showing" else "Hiding"} completed · ${chosen.value}")
}

@Composable
internal fun FluentCardLayoutExample() {
    ExtraGroup("Card sections") {
        Card(Modifier.fillMaxWidth()) {
            CardHeader(header = { Text("Design system", style = FluentTheme.typography.subtitle2) },
                description = { Text("Shared foundations", style = FluentTheme.typography.caption1,
                    color = FluentTheme.colors.neutralForeground2) },
                action = { Button({}) { Text("Open") } })
            CardPreview { Text("Preview content") }
            CardFooter { Button({}, appearance = FluentButtonAppearance.Primary) { Text("Save") } }
        }
    }
}

@Composable
private fun ExtraGroup(title: String, content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(bottom = FluentTheme.spacing.l), maxItemsInEachRow = 1,
        verticalArrangement = VerticalArrangement.spacedBy(FluentTheme.spacing.s)) {
        Text(title, style = FluentTheme.typography.subtitle2, color = FluentTheme.colors.neutralForeground1)
        content()
    }
}

@Composable
private fun ExtraDetail(text: String) {
    Text(text, style = FluentTheme.typography.body1, color = FluentTheme.colors.neutralForeground1)
}
