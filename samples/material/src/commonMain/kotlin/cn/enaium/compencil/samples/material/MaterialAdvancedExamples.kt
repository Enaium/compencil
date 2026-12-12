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
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.BottomAppBar
import cn.enaium.compencil.material3.BottomSheetDefaults
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.ButtonGroup
import cn.enaium.compencil.material3.CarouselItem
import cn.enaium.compencil.material3.CarouselState
import cn.enaium.compencil.material3.DatePicker
import cn.enaium.compencil.material3.DatePickerDialog
import cn.enaium.compencil.material3.DockedSearchBar
import cn.enaium.compencil.material3.DropdownMenuItem
import cn.enaium.compencil.material3.ElevatedButton
import cn.enaium.compencil.material3.BottomSheetScaffold
import cn.enaium.compencil.material3.BottomSheetScaffoldState
import cn.enaium.compencil.material3.FilledIconToggleButton
import cn.enaium.compencil.material3.FilledTonalIconToggleButton
import cn.enaium.compencil.material3.OutlinedIconToggleButton
import cn.enaium.compencil.material3.SheetState
import cn.enaium.compencil.material3.SheetValue
import cn.enaium.compencil.material3.rememberBottomSheetScaffoldState
import cn.enaium.compencil.material3.LargeFloatingActionButton
import cn.enaium.compencil.material3.IconToggleButton
import cn.enaium.compencil.material3.FilledIconButton
import cn.enaium.compencil.material3.FilledTonalIconButton
import cn.enaium.compencil.material3.OutlinedIconButton
import cn.enaium.compencil.material3.SmallFloatingActionButton
import cn.enaium.compencil.material3.ExposedDropdownMenuBox
import cn.enaium.compencil.material3.FloatingActionButton
import cn.enaium.compencil.material3.HorizontalMultiBrowseCarousel
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.ModalBottomSheet
import cn.enaium.compencil.material3.ModalNavigationDrawer
import cn.enaium.compencil.material3.NavigationDrawer
import cn.enaium.compencil.material3.NavigationDrawerItem
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.PlainTooltip
import cn.enaium.compencil.material3.PullToRefreshBox
import cn.enaium.compencil.material3.SwipeToDismissBox
import cn.enaium.compencil.material3.rememberSwipeToDismissBoxState
import cn.enaium.compencil.material3.RichTooltip
import cn.enaium.compencil.material3.SearchBar
import cn.enaium.compencil.material3.SegmentedButton
import cn.enaium.compencil.material3.SegmentedButtonDefaults
import cn.enaium.compencil.material3.SplitButton
import cn.enaium.compencil.material3.VerticalFloatingActionButton
import cn.enaium.compencil.material3.SelectField
import cn.enaium.compencil.material3.SingleChoiceSegmentedButtonRow
import cn.enaium.compencil.material3.TimePicker
import cn.enaium.compencil.material3.TimePickerDialog
import cn.enaium.compencil.material3.TooltipBox
import cn.enaium.compencil.material3.rememberDatePickerState
import cn.enaium.compencil.material3.rememberTimePickerState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.graphics.RoundedCornerShape

internal val materialAdvancedEntries: List<GalleryEntry> = listOf(
    GalleryEntry("Navigation drawers", GalleryCategory.Navigation, GalleryArt.Navigation,
        "Browse destinations in permanent, dismissible or modal drawers.",
        listOf("NavigationDrawer", "NavigationDrawerItem", "ModalNavigationDrawer",
            "DismissibleNavigationDrawer", "PermanentNavigationDrawer")) { DrawerSamples() },
    GalleryEntry("Bottom sheets", GalleryCategory.Surfaces, GalleryArt.Dialog,
        "Reveal a modal sheet with a drag handle and a 640dp maximum width.",
        listOf("ModalBottomSheet", "BottomSheetDefaults", "SheetState", "SheetValue", "rememberModalBottomSheetState",
            "BottomSheetScaffold", "BottomSheetScaffoldState", "rememberBottomSheetScaffoldState")) { SheetSamples() },
    GalleryEntry("Bottom app bars", GalleryCategory.Navigation, GalleryArt.AppBar,
        "Keep global actions and a floating action button above a bottom app bar.",
        listOf("BottomAppBar")) { BottomBarSamples() },
    GalleryEntry("Tooltips", GalleryCategory.Feedback, GalleryArt.Dialog,
        "Explain an action with plain and rich Material 3 tooltips.",
        listOf("TooltipBox", "PlainTooltip", "RichTooltip")) { TooltipSamples() },
    GalleryEntry("Search bars", GalleryCategory.Inputs, GalleryArt.Field,
        "Search from a docked or full-screen Material 3 search bar.",
        listOf("SearchBar", "DockedSearchBar", "SearchBarDefaults")) { SearchSamples() },
    GalleryEntry("Selects", GalleryCategory.Inputs, GalleryArt.Field,
        "Choose a value from an exposed dropdown menu anchored to a read-only field.",
        listOf("ExposedDropdownMenuBox", "SelectField", "ExposedDropdownMenuDefaults")) { SelectSamples() },
    GalleryEntry("Segmented buttons", GalleryCategory.Inputs, GalleryArt.Buttons,
        "Switch between three connected options with a single-choice segmented row.",
        listOf("SegmentedButton", "SingleChoiceSegmentedButtonRow", "MultiChoiceSegmentedButtonRow", "SegmentedButtonDefaults", "SegmentedButtonColors")) { SegmentedSamples() },
    GalleryEntry("Date pickers", GalleryCategory.Inputs, GalleryArt.Field,
        "Pick a date from a Material 3 calendar with month navigation.",
        listOf("DatePicker", "DatePickerState", "DatePickerDate", "DatePickerDialog", "rememberDatePickerState")) { DateSamples() },
    GalleryEntry("Time pickers", GalleryCategory.Inputs, GalleryArt.Field,
        "Pick an hour and minute from a Material 3 clock dial.",
        listOf("TimePicker", "TimePickerState", "TimePickerDialog", "TimeInput", "rememberTimePickerState")) { TimeSamples() },
    GalleryEntry("Carousels", GalleryCategory.Motion, GalleryArt.Motion,
        "Browse featured cards in a horizontal Material 3 carousel.",
        listOf("HorizontalMultiBrowseCarousel", "CarouselState", "CarouselItem", "rememberCarouselState")) { CarouselSamples() },
    GalleryEntry("Button groups", GalleryCategory.Actions, GalleryArt.Buttons,
        "Lay out a connected group of Material 3 action buttons.",
        listOf("ButtonGroup", "ButtonGroupDefaults")) { ButtonGroupSamples() },
    GalleryEntry("Swipe to dismiss", GalleryCategory.Motion, GalleryArt.Motion,
        "Swipe a notification away with a 40% dismissal threshold.",
        listOf("SwipeToDismissBox", "SwipeToDismissBoxState", "SwipeToDismissBoxValue", "rememberSwipeToDismissBoxState")) { SwipeSamples() },
    GalleryEntry("Pull to refresh", GalleryCategory.Motion, GalleryArt.Motion,
        "Pull down to reveal a refresh indicator and trigger a reload.",
        listOf("PullToRefreshBox", "PullToRefreshState")) { PullSamples() },
    GalleryEntry("Expressive actions", GalleryCategory.Actions, GalleryArt.Buttons,
        "Combine a primary action and a menu in a connected split button.",
        listOf("SplitButton", "VerticalFloatingActionButton")) { ExpressiveSamples() },
    GalleryEntry("Button variants", GalleryCategory.Actions, GalleryArt.Buttons,
        "Compare elevated buttons, small and large FABs, and icon button variants.",
        listOf("ElevatedButton", "SmallFloatingActionButton", "LargeFloatingActionButton",
            "FilledIconButton", "FilledTonalIconButton", "OutlinedIconButton", "IconToggleButton",
            "FilledIconToggleButton", "FilledTonalIconToggleButton", "OutlinedIconToggleButton")) { ButtonVariantSamples() },
)

@Composable
private fun DrawerSamples() {
    val selected = remember { mutableStateOf("Inbox") }
    SampleGroup("Permanent preview") {
        Row(Modifier.fillMaxWidth().height(240.dp)) {
            NavigationDrawer(Modifier.width(260.dp)) {
                NavigationDrawerItem("Inbox", selected.value == "Inbox", { selected.value = "Inbox" },
                    icon = { Icon(Icons.Search, null) })
                NavigationDrawerItem("Archive", selected.value == "Archive", { selected.value = "Archive" },
                    icon = { Icon(Icons.Menu, null) })
                NavigationDrawerItem("Settings", selected.value == "Settings", { selected.value = "Settings" })
            }
            Box(Modifier.padding(16.dp)) { SampleNote("Selected: ${selected.value}") }
        }
    }
}

@Composable
private fun SheetSamples() {
    val open = remember { mutableStateOf(false) }
    SampleGroup("Modal sheet") {
        OutlinedButton({ open.value = true }) { Text("Open bottom sheet") }
        SampleGroup("Persistent sheet") {
            BottomSheetScaffold(
                modifier = Modifier.fillMaxWidth().height(180.dp),
                sheetContent = { Text("Persistent sheet content") },
                scaffoldState = remember { BottomSheetScaffoldState(SheetState(SheetValue.Expanded)) },
            ) { Text("Scaffold body") }
        }
        if (open.value) {
            ModalBottomSheet(onDismissRequest = { open.value = false }) {
                Column(Modifier.padding(24.dp)) {
                    Text("Share this document", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    SampleNote("The sheet is capped at 640dp and uses 28dp top corners.")
                }
            }
        }
    }
}

@Composable
private fun BottomBarSamples() {
    SampleGroup("Bottom app bar") {
        BottomAppBar(
            floatingActionButton = {
                FloatingActionButton({}) { Icon(Icons.Add, null) }
            },
        ) {
            IconButton({}) { Icon(Icons.Search, null) }
            IconButton({}) { Icon(Icons.Menu, null) }
        }
    }
}

@Composable
private fun TooltipSamples() {
    SampleGroup("Hover or focus the button") {
        TooltipBox("Save changes") {
            OutlinedButton({}) { Text("Save") }
        }
        PlainTooltip("Plain tooltip")
        RichTooltip("Rich tooltip", "A longer explanation with an optional action.")
    }
}

@Composable
private fun SearchSamples() {
    val query = remember { mutableStateOf("") }
    val active = remember { mutableStateOf(false) }
    SampleGroup("Search bar") {
        SearchBar(query.value, { query.value = it }, active = active.value, placeholder = "Search", onActiveChange = { active.value = it })
    }
    SampleGroup("Docked search bar") {
        DockedSearchBar(query.value, { query.value = it }, active = false, placeholder = "Search")
    }
}

@Composable
private fun SelectSamples() {
    val value = remember { mutableStateOf("Comfortable") }
    val expanded = remember { mutableStateOf(false) }
    val options = listOf("Standard", "Comfortable", "Compact")
    SampleGroup("Exposed select") {
        ExposedDropdownMenuBox(expanded.value, { expanded.value = it }, Modifier.width(260.dp)) {
            SelectField(
                value = value.value,
                onClick = { expanded.value = true },
                label = "Density",
                modifier = Modifier.menuAnchor(),
            )
            ExposedDropdownMenu(expanded.value, { expanded.value = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = {
                        value.value = option
                        expanded.value = false
                    })
                }
            }
        }
        Text("Selected: ${value.value}", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SegmentedSamples() {
    val selected = remember { mutableStateOf(0) }
    SampleGroup("Single choice") {
        SingleChoiceSegmentedButtonRow {
            listOf("Day", "Week", "Month").forEachIndexed { index, label ->
                SegmentedButton(selected.value == index, { selected.value = index },
                    SegmentedButtonDefaults.itemShape(index, 3)) { Text(label) }
            }
        }
    }
}

@Composable
private fun DateSamples() {
    val date = rememberDatePickerState(2026, 12, 12)
    SampleGroup("Calendar") {
        DatePicker(date)
    }
}

@Composable
private fun TimeSamples() {
    val time = rememberTimePickerState(9, 30, false)
    SampleGroup("Clock dial") {
        TimePicker(time)
    }
}

@Composable
private fun CarouselSamples() {
    val state = remember { CarouselState(4) }
    SampleGroup("Multi-browse") {
        HorizontalMultiBrowseCarousel(state, Modifier.fillMaxWidth().height(170.dp)) { index ->
            CarouselItem(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(150.dp).background(
                    MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(16.dp)
                ).padding(16.dp)) {
                    Text("Slide ${index + 1}", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun ButtonGroupSamples() {
    SampleGroup("Spaced group") {
        ButtonGroup {
            Button({}) { Text("Back") }
            OutlinedButton({}) { Text("Next") }
        }
    }
}

@Composable
private fun SwipeSamples() {
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { true })
    SampleGroup("Swipe the notification") {
        SwipeToDismissBox(
            state = state,
            backgroundContent = {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp),
                    Alignment.CenterStart) { Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer) }
            },
            modifier = Modifier.fillMaxWidth().height(72.dp),
        ) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
                Alignment.CenterStart) { Text("Swipe this notification") }
        }
    }
}

@Composable
private fun PullSamples() {
    val refreshing = remember { mutableStateOf(false) }
    val count = remember { mutableStateOf(0) }
    SampleGroup("Pull the list") {
        PullToRefreshBox(isRefreshing = refreshing.value, onRefresh = {
            count.value++
            refreshing.value = true
        }, modifier = Modifier.fillMaxWidth().height(160.dp)) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp)) {
                Text("Refreshes: ${count.value}")
            }
        }
        if (refreshing.value) {
            Button({ refreshing.value = false }) { Text("Finish refresh") }
        }
    }
}

@Composable
private fun ExpressiveSamples() {
    SampleGroup("Split button") {
        SplitButton(onClick = {}, onMenuClick = {}) { Text("Create") }
    }
    SampleGroup("Vertical floating action button") {
        VerticalFloatingActionButton(onClick = {}) { Icon(Icons.Add, null) }
    }
}

@Composable
private fun ButtonVariantSamples() {
    val checked = remember { mutableStateOf(false) }
    SampleGroup("Elevated") { ElevatedButton({}) { Text("Elevated") } }
    SampleGroup("Floating action buttons") {
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Center) {
            SmallFloatingActionButton({}) { Icon(Icons.Add, null) }
            LargeFloatingActionButton({}) { Icon(Icons.Add, null, Modifier.size(32.dp)) }
        }
    }
    SampleGroup("Icon buttons") {
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Center) {
            FilledIconButton({}) { Icon(Icons.Add, null) }
            FilledTonalIconButton({}) { Icon(Icons.Search, null) }
            OutlinedIconButton({}) { Icon(Icons.Menu, null) }
            IconToggleButton(checked.value, { checked.value = it }) { Icon(Icons.Check, null) }
            FilledIconToggleButton(checked.value, { checked.value = it }) { Icon(Icons.Star, null) }
            FilledTonalIconToggleButton(checked.value, { checked.value = it }) { Icon(Icons.Favorite, null) }
            OutlinedIconToggleButton(checked.value, { checked.value = it }) { Icon(Icons.Search, null) }
        }
    }
}
