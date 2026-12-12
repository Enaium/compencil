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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.material3.AssistChip
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Checkbox
import cn.enaium.compencil.material3.ExtendedFloatingActionButton
import cn.enaium.compencil.material3.FilledTonalButton
import cn.enaium.compencil.material3.FilterChip
import cn.enaium.compencil.material3.FloatingActionButton
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.OutlinedTextField
import cn.enaium.compencil.material3.RadioButton
import cn.enaium.compencil.material3.Slider
import cn.enaium.compencil.material3.Switch
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.material3.TextField
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import kotlin.math.roundToInt

internal val materialEntries: List<GalleryEntry> = listOf(
    GalleryEntry("Buttons", GalleryCategory.Actions, GalleryArt.Buttons,
        "Adjust a basket with filled, tonal, outlined and text buttons.",
        listOf("Button", "FilledTonalButton", "OutlinedButton", "TextButton", "ButtonColors", "ButtonDefaults")) { BasketButtons() },
    GalleryEntry("Icon buttons", GalleryCategory.Actions, GalleryArt.Buttons,
        "Save a place to favorites with a single icon action.", listOf("IconButton")) { FavoriteButton() },
    GalleryEntry("Floating action buttons", GalleryCategory.Actions, GalleryArt.Fab,
        "Create notes with icon-only and extended floating action buttons.",
        listOf("FloatingActionButton", "ExtendedFloatingActionButton")) { NoteActions() },
    GalleryEntry("Chips", GalleryCategory.Inputs, GalleryArt.Chips,
        "Filter nearby places and ask for a suggestion from the matching results.",
        listOf("AssistChip", "FilterChip")) { PlaceChips() },
    GalleryEntry("Checkboxes", GalleryCategory.Inputs, GalleryArt.Selection,
        "Check off individual items on a packing list.", listOf("Checkbox", "CheckboxColors", "CheckboxDefaults")) { PackingChecklist() },
    GalleryEntry("Radio buttons", GalleryCategory.Inputs, GalleryArt.Selection,
        "Choose one travel pace from a group of alternatives.", listOf("RadioButton", "RadioButtonColors", "RadioButtonDefaults")) { TravelPace() },
    GalleryEntry("Switches", GalleryCategory.Inputs, GalleryArt.Switch,
        "Turn trip reminders on or off.", listOf("Switch")) { ReminderSwitch() },
    GalleryEntry("Sliders", GalleryCategory.Inputs, GalleryArt.Slider,
        "Adjust the size of a live reading sample.", listOf("Slider")) { ReadingSlider() },
    GalleryEntry("Text fields", GalleryCategory.Inputs, GalleryArt.Field,
        "Edit a place name and a short description with filled and outlined fields.",
        listOf("TextField", "OutlinedTextField")) { PlaceFields() },
) + materialSurfaceEntries + materialNavigationEntries + materialFeedbackEntries + materialExtraEntries + materialAdvancedEntries

internal fun Modifier.materialAction(name: String): Modifier = semantics {
    role = SemanticsRole.Button
    label = name
}

@Composable
private fun BasketButtons() {
    val count = remember { mutableStateOf(1) }
    SampleNote("Items in basket: ${count.value}")
    SampleGroup("Filled") {
        Button({ count.value++ }, Modifier.materialAction("Add one item")) { Text("Add one item") }
    }
    SampleGroup("Filled tonal") {
        FilledTonalButton({ count.value += 5 }, Modifier.materialAction("Add five items")) { Text("Add five items") }
    }
    SampleGroup("Outlined") {
        OutlinedButton({ count.value-- }, Modifier.materialAction("Remove one item"), enabled = count.value > 0) {
            Text("Remove one item")
        }
    }
    SampleGroup("Text") {
        TextButton({ count.value = 0 }, Modifier.materialAction("Empty basket"), enabled = count.value > 0) {
            Text("Empty basket")
        }
    }
}

@Composable
private fun FavoriteButton() {
    val saved = remember { mutableStateOf(false) }
    val action = if (saved.value) "Remove from favorites" else "Add to favorites"
    SampleGroup("Lake lookout") {
        Row(verticalAlignment = Alignment.Center) {
            IconButton({ saved.value = !saved.value }, Modifier.materialAction(action)) {
                Icon(if (saved.value) Icons.Check else Icons.Favorite, null)
            }
            Spacer(Modifier.width(8.dp))
            Text(if (saved.value) "Saved to favorites" else "Save to favorites")
        }
    }
}

@Composable
private fun NoteActions() {
    val notes = remember { mutableStateOf(0) }
    val lists = remember { mutableStateOf(0) }
    SampleNote("Notes: ${notes.value}   Checklists: ${lists.value}")
    SampleGroup("Standard") {
        FloatingActionButton({ notes.value++ }, Modifier.materialAction("Create a note")) { Icon(Icons.Add, null) }
    }
    SampleGroup("Extended") {
        ExtendedFloatingActionButton({ lists.value++ }, Modifier.materialAction("New checklist")) {
            Icon(Icons.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("New checklist")
        }
    }
}

private val places = listOf("Canal path", "Market square", "Hilltop orchard")

@Composable
private fun PlaceChips() {
    val nearby = remember { mutableStateOf(false) }
    val index = remember { mutableStateOf(0) }
    val count = if (nearby.value) 2 else places.size
    SampleGroup("Filter") {
        FilterChip(nearby.value, {
            nearby.value = !nearby.value
            if (nearby.value && index.value >= 2) index.value = 0
        }, "Nearby only", Modifier.materialAction("Nearby only").semantics { selected = nearby.value })
        SampleNote("$count matching places")
    }
    SampleGroup("Assist") {
        AssistChip({ index.value = (index.value + 1) % count }, "Suggest a place",
            Modifier.materialAction("Suggest a place"), leadingIcon = { Icon(Icons.Search, null, Modifier.size(18.dp)) })
        SampleNote(places[index.value])
    }
}

@Composable
private fun PackingChecklist() {
    val map = remember { mutableStateOf(true) }
    val water = remember { mutableStateOf(false) }
    SampleGroup("Packing list") {
        PackingItem("Trail map", map.value) { map.value = it }
        PackingItem("Water bottle", water.value) { water.value = it }
        SampleNote(when {
            map.value && water.value -> "Ready to go"
            map.value || water.value -> "One item left to pack"
            else -> "Nothing packed yet"
        })
    }
}

@Composable
private fun PackingItem(name: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.Center) {
        Checkbox(checked, change, Modifier.semantics { label = name })
        Spacer(Modifier.width(12.dp))
        Text(name)
    }
}

@Composable
private fun TravelPace() {
    val pace = remember { mutableStateOf("Leisurely") }
    SampleGroup("Travel pace") {
        for (option in travelPaces) {
            Row(verticalAlignment = Alignment.Center) {
                RadioButton(pace.value == option, { pace.value = option }, Modifier.semantics { label = option })
                Spacer(Modifier.width(12.dp))
                Text(option)
            }
        }
        SampleNote("Selected pace: ${pace.value}")
    }
}

private val travelPaces = listOf("Leisurely", "Brisk")

@Composable
private fun ReminderSwitch() {
    val enabled = remember { mutableStateOf(false) }
    SampleGroup("Trip reminders") {
        Row(verticalAlignment = Alignment.Center) {
            Switch(enabled.value, { enabled.value = it }, Modifier.semantics { label = "Trip reminders" })
            Spacer(Modifier.width(12.dp))
            Text(if (enabled.value) "Reminders on" else "Reminders off")
        }
        SampleNote(if (enabled.value) "Reminder set for departure day." else "No reminders scheduled.")
    }
}

@Composable
private fun ReadingSlider() {
    val size = remember { mutableStateOf(20) }
    SampleGroup("Reading size") {
        SampleNote("${size.value} sp")
        Slider(size.value.toFloat(), { size.value = it.roundToInt() },
            modifier = Modifier.semantics {
                role = SemanticsRole.Slider
                label = "Reading size"
                stateDescription = "${size.value} sp"
            }, valueRange = 14f..32f)
        Text("A walk by the sea", style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = size.value.sp, lineHeight = (size.value + 6).sp))
    }
}

@Composable
private fun PlaceFields() {
    val name = remember { mutableStateOf("Lake lookout") }
    val description = remember { mutableStateOf("") }
    SampleGroup("Filled") {
        TextField(name.value, { name.value = it }, Modifier.fillMaxWidth(), label = "Place name",
            placeholder = "Enter a place", leadingIcon = { Icon(Icons.Search, null) },
            trailingIcon = {
                IconButton({ name.value = "" }, Modifier.materialAction("Clear place name"), enabled = name.value.isNotEmpty()) {
                    Icon(Icons.Close, null)
                }
            })
    }
    SampleGroup("Outlined") {
        OutlinedTextField(description.value, { description.value = it }, Modifier.fillMaxWidth(),
            label = "Short description", placeholder = "What makes this place special?", singleLine = false,
            isError = description.value.length > 40)
        val remaining = 40 - description.value.length
        SampleNote(if (remaining >= 0) "$remaining characters remaining" else "${-remaining} characters over the limit")
    }
    if (name.value.isNotBlank()) SampleNote("Place: ${name.value}")
}
