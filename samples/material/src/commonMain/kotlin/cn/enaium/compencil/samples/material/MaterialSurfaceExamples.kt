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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.Checkbox
import cn.enaium.compencil.material3.DropdownMenu
import cn.enaium.compencil.material3.DropdownMenuDivider
import cn.enaium.compencil.material3.DropdownMenuItem
import cn.enaium.compencil.material3.ElevatedCard
import cn.enaium.compencil.material3.HorizontalDivider
import cn.enaium.compencil.material3.ListItem
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.OutlinedCard
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.Switch
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.width

internal val materialSurfaceEntries = listOf(
    GalleryEntry("Cards", GalleryCategory.Surfaces, GalleryArt.Card,
        "Expand a field note on filled, elevated and outlined cards.",
        listOf("Card", "ElevatedCard", "OutlinedCard", "CardColors", "CardDefaults")) { FieldCards() },
    GalleryEntry("Surfaces", GalleryCategory.Surfaces, GalleryArt.Card,
        "Compare a flat surface with the same panel raised above the page.", listOf("Surface")) { ElevationSurface() },
    GalleryEntry("List items", GalleryCategory.Display, GalleryArt.List,
        "Use leading, supporting and trailing content to build a stop-by-stop checklist.",
        listOf("ListItem")) { ItineraryList() },
    GalleryEntry("Dividers", GalleryCategory.Layout, GalleryArt.Divider,
        "Separate the days of an itinerary with horizontal dividers.", listOf("HorizontalDivider")) { DayDividers() },
    GalleryEntry("Menus", GalleryCategory.Surfaces, GalleryArt.List,
        "Open an anchored route filter with menu items and a grouped divider.",
        listOf("DropdownMenu", "DropdownMenuItem", "DropdownMenuDivider")) { RouteMenu() },
)

@Composable
private fun FieldCards() {
    SampleGroup("Filled") {
        Card(Modifier.fillMaxWidth()) { FieldNote("Harbor", "Watch the ferries from the eastern pier.") }
    }
    SampleGroup("Elevated") {
        ElevatedCard(Modifier.fillMaxWidth()) { FieldNote("Orchard", "The gate opens at nine each morning.") }
    }
    SampleGroup("Outlined") {
        OutlinedCard(Modifier.fillMaxWidth()) { FieldNote("Hilltop", "Follow the marked path to the overlook.") }
    }
}

@Composable
private fun FieldNote(place: String, note: String) {
    val open = remember { mutableStateOf(false) }
    Column(Modifier.padding(16.dp)) {
        Text(place, style = MaterialTheme.typography.titleMedium)
        if (open.value) Text(note, style = MaterialTheme.typography.bodyMedium)
        val action = if (open.value) "Hide note" else "Read note"
        TextButton({ open.value = !open.value }, Modifier.materialAction("$action for $place")) { Text(action) }
    }
}

@Composable
private fun ElevationSurface() {
    val raised = remember { mutableStateOf(false) }
    SampleGroup("Tonal and shadow elevation") {
        Row(verticalAlignment = Alignment.Center) {
            Switch(raised.value, { raised.value = it }, Modifier.semantics { label = "Raise surface" })
            Spacer(Modifier.width(12.dp))
            Text("Raise surface")
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = if (raised.value) 3.dp else 0.dp,
            shadowElevation = if (raised.value) 6.dp else 0.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Field notes", style = MaterialTheme.typography.titleMedium)
                Text(if (raised.value) "6 dp shadow" else "Flat surface", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ItineraryList() {
    SampleGroup("Walking route") {
        ItineraryStop("Morning", "Market square", "Pick up lunch for the trail.")
        HorizontalDivider()
        ItineraryStop(null, "River path", "Walk along the west bank.")
        HorizontalDivider()
        ListItem(headlineContent = { Text("Trail ends at the station") }, trailingContent = { Text("16:30") })
    }
}

@Composable
private fun ItineraryStop(time: String?, name: String, description: String) {
    val visited = remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(name) },
        overlineContent = time?.let { { Text(it) } },
        supportingContent = { Text(if (visited.value) "Visited" else description) },
        leadingContent = { Icon(if (visited.value) Icons.Check else Icons.Star, null) },
        trailingContent = {
            Checkbox(visited.value, { visited.value = it }, Modifier.semantics { label = "Visited $name" })
        },
    )
}

@Composable
private fun DayDividers() {
    val show = remember { mutableStateOf(true) }
    SampleGroup("Weekend itinerary") {
        Row(verticalAlignment = Alignment.Center) {
            Switch(show.value, { show.value = it }, Modifier.semantics { label = "Show dividers" })
            Spacer(Modifier.width(12.dp))
            Text("Show dividers")
        }
        Column(Modifier.fillMaxWidth()) {
            Text("Friday · Arrive at the harbor", modifier = Modifier.padding(vertical = 12.dp))
            if (show.value) HorizontalDivider()
            Text("Saturday · Walk the coast", modifier = Modifier.padding(vertical = 12.dp))
            if (show.value) HorizontalDivider()
            Text("Sunday · Return by train", modifier = Modifier.padding(vertical = 12.dp))
        }
    }
}


@Composable
private fun RouteMenu() {
    val selected = remember { mutableStateOf("All routes") }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val expanded = remember { mutableStateOf(false) }
    val close = { expanded.value = false }
    SampleGroup("Route filter") {
        OutlinedButton(
            onClick = { expanded.value = true },
            modifier = Modifier.onPlaced {
                val bounds = it.boundsInRoot()
                if (anchor.value != bounds) anchor.value = bounds
            }.semantics { label = "Open route menu" },
        ) {
            Text("Filter routes")
        }
        SampleNote("Showing ${selected.value}")
    }
    DropdownMenu(expanded = expanded.value, onDismissRequest = close, anchor = anchor.value) {
        DropdownMenuItem("All routes", onClick = {
            selected.value = "All routes"
            close()
        })
        DropdownMenuItem("Coastal paths", onClick = {
            selected.value = "Coastal paths"
            close()
        })
        DropdownMenuDivider()
        DropdownMenuItem("Saved places", onClick = {
            selected.value = "Saved places"
            close()
        })
    }
}
