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
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.FloatingActionButton
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.NavigationBar
import cn.enaium.compencil.material3.NavigationBarItem
import cn.enaium.compencil.material3.NavigationRail
import cn.enaium.compencil.material3.NavigationRailItem
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.Tab
import cn.enaium.compencil.material3.TabRow
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.weight

internal val materialNavigationEntries = listOf(
    GalleryEntry("Top app bars", GalleryCategory.Navigation, GalleryArt.AppBar,
        "Move between a travel journal and its saved places using app bar actions.", listOf("TopAppBar")) { JournalBar() },
    GalleryEntry("Navigation bars", GalleryCategory.Navigation, GalleryArt.Navigation,
        "Move between labeled destinations along the bottom of a page.",
        listOf("NavigationBar", "NavigationBarItem")) { DestinationBar() },
    GalleryEntry("Navigation rails", GalleryCategory.Navigation, GalleryArt.Navigation,
        "Switch destinations from a vertical rail beside the page content.",
        listOf("NavigationRail", "NavigationRailItem")) { DestinationRail() },
    GalleryEntry("Tabs", GalleryCategory.Navigation, GalleryArt.Tabs,
        "Switch between a route overview and its walking directions.", listOf("TabRow", "Tab")) { RouteTabs() },
    GalleryEntry("Scaffold", GalleryCategory.Layout, GalleryArt.Layout,
        "Add entries to a notebook with a top bar, content area, bottom bar and floating action button.",
        listOf("Scaffold")) { NotebookScaffold() },
)

private data class Destination(val title: String, val icon: ImageVector, val content: String)

private val destinations = listOf(
    Destination("Explore", Icons.Home, "Explore the coastal walking route."),
    Destination("Saved", Icons.Favorite, "Lake lookout is in your saved places."),
    Destination("Profile", Icons.Person, "You have visited eight places."),
)

@Composable
private fun JournalBar() {
    val saved = remember { mutableStateOf(false) }
    SampleGroup("Travel journal") {
        TopAppBar(
            title = { Text(if (saved.value) "Saved places" else "Journal") },
            navigationIcon = {
                IconButton({ saved.value = false }, Modifier.materialAction("Open journal"), enabled = saved.value) {
                    Icon(Icons.Home, null)
                }
            },
            actions = {
                IconButton({ saved.value = true }, Modifier.materialAction("Open saved places"), enabled = !saved.value) {
                    Icon(Icons.Favorite, null)
                }
            },
        )
        SampleNote(if (saved.value) "Lake lookout · Saved yesterday" else "Saturday · A walk by the lake")
    }
}

private fun destinationModifier(destination: Destination, current: Boolean) = Modifier.semantics {
    role = SemanticsRole.Tab
    label = destination.title
    selected = current
}

@Composable
private fun DestinationBar() {
    val page = remember { mutableStateOf(0) }
    SampleGroup("Bottom navigation") {
        SampleNote(destinations[page.value].content)
        NavigationBar {
            for ((index, destination) in destinations.withIndex()) {
                NavigationBarItem(selected = index == page.value, onClick = { page.value = index },
                    icon = { Icon(destination.icon, null) }, modifier = destinationModifier(destination, index == page.value),
                    label = destination.title)
            }
        }
    }
}

@Composable
private fun DestinationRail() {
    val page = remember { mutableStateOf(0) }
    SampleGroup("Side navigation") {
        Row(Modifier.fillMaxWidth().height(224.dp)) {
            NavigationRail {
                for ((index, destination) in destinations.withIndex()) {
                    NavigationRailItem(selected = index == page.value, onClick = { page.value = index },
                        icon = { Icon(destination.icon, null) }, modifier = destinationModifier(destination, index == page.value),
                        label = destination.title)
                }
            }
            Column(Modifier.weight(1f).padding(12.dp)) {
                Text(destinations[page.value].title, style = MaterialTheme.typography.titleMedium)
                Text(destinations[page.value].content, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val routeTabs = listOf("Overview", "Directions")

@Composable
private fun RouteTabs() {
    val page = remember { mutableStateOf(0) }
    SampleGroup("Riverside walk") {
        TabRow(page.value) {
            for ((index, title) in routeTabs.withIndex()) {
                Tab(selected = index == page.value, onClick = { page.value = index },
                    modifier = Modifier.semantics {
                        role = SemanticsRole.Tab
                        label = title
                        selected = index == page.value
                    },
                    text = title)
            }
        }
        SampleNote(if (page.value == 0) "An easy 3 km walk along the river." else "Start at the old bridge and follow the west bank.")
    }
}

@Composable
private fun NotebookScaffold() {
    val count = remember { mutableStateOf(0) }
    SampleGroup("Travel notebook") {
        Scaffold(
            modifier = Modifier.fillMaxWidth().height(236.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            topBar = { TopAppBar(title = { Text("Notebook") }) },
            floatingActionButton = {
                FloatingActionButton({ count.value++ }, Modifier.materialAction("Add a notebook entry")) { Icon(Icons.Add, null) }
            },
            bottomBar = {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text("Entries: ${count.value}", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.labelLarge)
                }
            },
        ) { _ ->
            Text(if (count.value == 0) "Your notebook is empty." else "Latest entry: Field note ${count.value}",
                modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
