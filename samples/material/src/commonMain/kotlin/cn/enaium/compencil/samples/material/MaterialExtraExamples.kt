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
import cn.enaium.compencil.material3.CenterAlignedTopAppBar
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.InputChip
import cn.enaium.compencil.material3.LargeTopAppBar
import cn.enaium.compencil.material3.LoadingIndicator
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.MediumTopAppBar
import cn.enaium.compencil.material3.PrimaryTabRow
import cn.enaium.compencil.material3.ScrollableTab
import cn.enaium.compencil.material3.ScrollableTabRow
import cn.enaium.compencil.material3.SecondaryTabRow
import cn.enaium.compencil.material3.SuggestionChip
import cn.enaium.compencil.material3.Tab
import cn.enaium.compencil.material3.TabRow
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width

internal val materialExtraEntries: List<GalleryEntry> = listOf(
    GalleryEntry(
        "App bars", GalleryCategory.Navigation, GalleryArt.AppBar,
        "Compare the centered, medium and large Material 3 top app bars.",
        listOf("CenterAlignedTopAppBar", "MediumTopAppBar", "LargeTopAppBar"),
    ) { AppBarSamples() },
    GalleryEntry(
        "Scrollable tabs", GalleryCategory.Navigation, GalleryArt.Tabs,
        "Browse a long set of destinations with scrollable, primary and secondary tabs.",
        listOf("ScrollableTabRow", "ScrollableTab", "PrimaryTabRow", "SecondaryTabRow",
            "PrimaryScrollableTabRow", "SecondaryScrollableTabRow"),
    ) { TabSamples() },
    GalleryEntry(
        "Chips and indicators", GalleryCategory.Inputs, GalleryArt.Chips,
        "Offer suggestions, complete a filter chip and show a loading state.",
        listOf("SuggestionChip", "InputChip", "LoadingIndicator"),
    ) { ChipAndLoadingSamples() },
    GalleryEntry(
        "Theme", GalleryCategory.Layout, GalleryArt.Type,
        "Inspect Material 3 color roles, type scale and shape tokens.",
        listOf("MaterialTheme", "ColorScheme", "lightColorScheme", "darkColorScheme", "Typography", "Shapes",
            "contentColorFor"),
    ) { ThemeSamples() },
)

@Composable
private fun AppBarSamples() {
    SampleGroup("Center aligned") {
        CenterAlignedTopAppBar(
            title = { Text("Inbox", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = { IconButton({}) { Icon(Icons.Menu, null) } },
            actions = { IconButton({}) { Icon(Icons.Search, null) } },
        )
    }
    SampleGroup("Medium") {
        MediumTopAppBar(
            title = { Text("Projects", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = { IconButton({}) { Icon(Icons.Menu, null) } },
        )
    }
    SampleGroup("Large") {
        LargeTopAppBar(
            title = { Text("Library", style = MaterialTheme.typography.headlineMedium) },
            navigationIcon = { IconButton({}) { Icon(Icons.Menu, null) } },
        )
    }
}

@Composable
private fun TabSamples() {
    val selected = remember { mutableStateOf(0) }
    val labels = listOf("Overview", "Activity", "Members", "Settings", "Billing", "History")
    SampleGroup("Scrollable") {
        ScrollableTabRow(selectedTabIndex = selected.value) {
            labels.forEachIndexed { index, label ->
                ScrollableTab(selected = selected.value == index, onClick = { selected.value = index }, text = label)
            }
        }
    }
    SampleGroup("Primary") {
        PrimaryTabRow(selectedTabIndex = selected.value.coerceAtMost(2)) {
            listOf("Overview", "Activity", "Members").forEachIndexed { index, label ->
                Tab(selected = selected.value.coerceAtMost(2) == index, onClick = { selected.value = index }, text = label)
            }
        }
    }
    SampleGroup("Secondary") {
        SecondaryTabRow(selectedTabIndex = selected.value.coerceAtMost(2)) {
            listOf("Overview", "Activity", "Members").forEachIndexed { index, label ->
                Tab(selected = selected.value.coerceAtMost(2) == index, onClick = { selected.value = index }, text = label)
            }
        }
    }
}

@Composable
private fun ChipAndLoadingSamples() {
    val selected = remember { mutableStateOf(false) }
    SampleGroup("Chips") {
        Row(verticalAlignment = Alignment.Center, horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp)) {
            SuggestionChip(onClick = {}, label = "Nearby")
            InputChip(selected = selected.value, onClick = { selected.value = !selected.value }, label = "Coffee",
                avatar = {
                    Spacer(Modifier.size(24.dp, 24.dp).background(MaterialTheme.colorScheme.primary, cn.enaium.compencil.graphics.CircleShape))
                })
        }
    }
    SampleGroup("Loading") {
        Column {
            LoadingIndicator(Modifier.size(40.dp))
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun ThemeSamples() {
    val scheme = MaterialTheme.colorScheme
    SampleGroup("Color roles") {
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp)) {
            listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.error).forEach { color ->
                Box(Modifier.size(40.dp).background(color, RoundedCornerShape(8.dp))) {}
            }
        }
        Text("Primary · Secondary · Tertiary · Error", style = MaterialTheme.typography.bodyMedium)
    }
    SampleGroup("Typography") {
        Text("Display large", style = MaterialTheme.typography.displayLarge)
        Text("Headline medium", style = MaterialTheme.typography.headlineMedium)
        Text("Body large", style = MaterialTheme.typography.bodyLarge)
    }
    SampleGroup("Shapes") {
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp)) {
            listOf(MaterialTheme.shapes.extraSmall, MaterialTheme.shapes.medium, MaterialTheme.shapes.large).forEach { shape ->
                Box(Modifier.size(48.dp).background(scheme.secondaryContainer, shape)) {}
            }
        }
    }
}
