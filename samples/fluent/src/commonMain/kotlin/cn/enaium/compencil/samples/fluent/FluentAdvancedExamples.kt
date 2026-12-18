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

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.fluent2.Accordion
import cn.enaium.compencil.fluent2.AccordionHeader
import cn.enaium.compencil.fluent2.AccordionItem
import cn.enaium.compencil.fluent2.AccordionPanel
import cn.enaium.compencil.fluent2.Avatar
import cn.enaium.compencil.fluent2.AvatarGroup
import cn.enaium.compencil.fluent2.Breadcrumb
import cn.enaium.compencil.fluent2.BreadcrumbButton
import cn.enaium.compencil.fluent2.BreadcrumbDivider
import cn.enaium.compencil.fluent2.BreadcrumbItem
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Combobox
import cn.enaium.compencil.fluent2.DataGrid
import cn.enaium.compencil.fluent2.DataGridColumn
import cn.enaium.compencil.fluent2.DrawerBody
import cn.enaium.compencil.fluent2.DrawerHeader
import cn.enaium.compencil.fluent2.Dropdown
import cn.enaium.compencil.fluent2.Field
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.Image
import cn.enaium.compencil.fluent2.InfoButton
import cn.enaium.compencil.fluent2.Overflow
import cn.enaium.compencil.fluent2.Select
import cn.enaium.compencil.fluent2.TagPicker
import cn.enaium.compencil.fluent2.InlineDrawer
import cn.enaium.compencil.fluent2.Link
import cn.enaium.compencil.fluent2.Nav
import cn.enaium.compencil.fluent2.NavItem
import cn.enaium.compencil.fluent2.Popover
import cn.enaium.compencil.fluent2.RadioGroup
import cn.enaium.compencil.fluent2.Rating
import cn.enaium.compencil.fluent2.Skeleton
import cn.enaium.compencil.fluent2.SkeletonAnimation
import cn.enaium.compencil.fluent2.SkeletonItem
import cn.enaium.compencil.fluent2.SkeletonShape
import cn.enaium.compencil.fluent2.SpinButton
import cn.enaium.compencil.fluent2.SwatchPicker
import cn.enaium.compencil.fluent2.Tab
import cn.enaium.compencil.fluent2.TabList
import cn.enaium.compencil.fluent2.Table
import cn.enaium.compencil.fluent2.TableBody
import cn.enaium.compencil.fluent2.TableCell
import cn.enaium.compencil.fluent2.TableHeader
import cn.enaium.compencil.fluent2.TableHeaderCell
import cn.enaium.compencil.fluent2.TableRow
import cn.enaium.compencil.fluent2.Tag
import cn.enaium.compencil.fluent2.TagGroup
import cn.enaium.compencil.fluent2.TeachingPopover
import cn.enaium.compencil.fluent2.TextField
import cn.enaium.compencil.fluent2.Toast
import cn.enaium.compencil.fluent2.Toolbar
import cn.enaium.compencil.fluent2.ToolbarButton
import cn.enaium.compencil.fluent2.Tooltip
import cn.enaium.compencil.fluent2.Tree
import cn.enaium.compencil.fluent2.FluentTreeItemType
import cn.enaium.compencil.fluent2.TreeItem
import cn.enaium.compencil.fluent2.TreeItemLayout
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.weight

internal val fluentAdvancedFamilies: List<FluentFamily> = listOf(
    FluentFamily.FieldSelection,
    FluentFamily.DropdownsAndTags,
    FluentFamily.NavigationAndDisclosure,
    FluentFamily.OverlaysAndMedia,
    FluentFamily.DataTables,
)

@Composable
internal fun FluentFieldSelectionExample() {
    val name = remember { mutableStateOf("Design review") }
    val radio = remember { mutableStateOf("standard") }
    val count = remember { mutableStateOf(3) }
    val rating = remember { mutableStateOf(4) }
    val swatch = remember { mutableStateOf(cn.enaium.compencil.geometry.Color.parse("#0F6CBD")) }
    AdvancedGroup("Field") {
        Field(label = "Project name", hint = "Shown to everyone in the workspace", required = true) {
            TextField(name.value, { name.value = it }, label = null)
        }
    }
    AdvancedGroup("Radio group") {
        RadioGroup(radio.value, { radio.value = it }, label = "Review mode") {
            Radio("standard", "Standard")
            Radio("strict", "Strict")
        }
    }
    AdvancedGroup("Spin button and rating") {
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(16.dp)) {
            SpinButton(count.value, { count.value = it }, min = 0, max = 16, label = "Reviewers")
            Rating(rating.value, { rating.value = it }, label = "Quality")
        }
    }
    AdvancedGroup("Swatch picker") {
        SwatchPicker(
            colors = listOf(
                cn.enaium.compencil.geometry.Color.parse("#0F6CBD"),
                cn.enaium.compencil.geometry.Color.parse("#107C10"),
                cn.enaium.compencil.geometry.Color.parse("#BC4B09"),
                cn.enaium.compencil.geometry.Color.parse("#B10E1C"),
            ),
            selected = swatch.value,
            onSelect = { swatch.value = it },
        )
    }
}

@Composable
internal fun FluentDropdownsAndTagsExample() {
    val selected = remember { mutableStateOf(listOf<String>()) }
    val combo = remember { mutableStateOf("") }
    val tags = remember { mutableStateOf(listOf("Design", "Research")) }
    AdvancedGroup("Dropdown") {
        Dropdown(selected.value, { selected.value = it }, options = listOf("Design", "Engineering", "Research"), label = "Team")
    }
    AdvancedGroup("Combobox") {
        Combobox(combo.value, { combo.value = it }, options = listOf("Alpha", "Beta", "Gamma"), label = "Search projects")
    }
    AdvancedGroup("Tags") {
        TagGroup {
            for (tag in tags.value) Tag(tag, dismissible = true, onDismiss = { tags.value = tags.value - tag })
            Tag("+ Add", onDismiss = null)
        }
    }
    AdvancedGroup("Avatars, link and skeleton") {
        Row(verticalAlignment = cn.enaium.compencil.geometry.Alignment.Center,
            horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(16.dp)) {
            AvatarGroup(max = 3) {
                Avatar("Maya Chen", size = 32.dp)
                Avatar("Noah Patel", size = 32.dp)
                Avatar("Lena Ortiz", size = 32.dp)
                Avatar("Sam Wu", size = 32.dp)
                Avatar("Ava Kim", size = 32.dp)
            }
            Link("Open project", onClick = {})
        }
        Skeleton(animation = SkeletonAnimation.Wave, modifier = Modifier.fillMaxWidth()) {
            SkeletonItem(SkeletonShape.Circle, size = 32.dp)
            Spacer(Modifier.padding(top = 6.dp))
            SkeletonItem(SkeletonShape.Line, width = 180.dp)
            SkeletonItem(SkeletonShape.Line, width = 120.dp)
        }
    }
}

@Composable
internal fun FluentNavigationAndDisclosureExample() {
    val tab = remember { mutableStateOf(0) }
    val selected = remember { mutableStateOf("Overview") }
    AdvancedGroup("Accordion") {
        Accordion {
            AccordionItem(defaultExpanded = true) {
                AccordionHeader("Shipping")
                AccordionPanel { Text("Orders ship within two business days.") }
            }
            AccordionItem {
                AccordionHeader("Returns")
                AccordionPanel { Text("Returns are accepted for 30 days.") }
            }
        }
    }
    AdvancedGroup("Breadcrumb and tabs") {
        Breadcrumb {
            BreadcrumbItem { BreadcrumbButton("Projects", onClick = {}) }
            BreadcrumbDivider()
            BreadcrumbItem { BreadcrumbButton("Notebook", onClick = {}) }
            BreadcrumbDivider()
            BreadcrumbItem { BreadcrumbButton("Notes", onClick = {}, current = true) }
        }
        TabList {
            listOf("Overview", "Activity", "Settings").forEachIndexed { index, label ->
                Tab(label, tab.value == index, { tab.value = index })
            }
        }
    }
    AdvancedGroup("Toolbar") {
        Toolbar {
            ToolbarButton({}, icon = Icons.Add, label = "Add")
            ToolbarButton({}, icon = Icons.Search, label = "Search")
            ToolbarButton({}, icon = Icons.Menu, label = "Menu")
        }
    }
    AdvancedGroup("Navigation drawer preview") {
        Box(Modifier.height(210.dp).fillMaxWidth()) {
            InlineDrawer {
                DrawerHeader("Notebook")
                DrawerBody {
                    Nav {
                        NavItem(selected.value == "Overview", { selected.value = "Overview" }, icon = Icons.Menu, label = "Overview")
                        NavItem(selected.value == "Activity", { selected.value = "Activity" }, icon = Icons.Search, label = "Activity")
                    }
                }
            }
        }
    }
}

@Composable
internal fun FluentOverlaysAndMediaExample() {
    val open = remember { mutableStateOf(false) }
    val teaching = remember { mutableStateOf(false) }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val bitmap = remember {
        ImageBitmap(48, 48, IntArray(48 * 48) { index ->
            val x = index % 48
            val y = index / 48
            if (x in 12..35 && y in 12..35) 0xff0f6cbdu.toInt() else 0xffd6e7f8u.toInt()
        })
    }
    AdvancedGroup("Tooltip and image") {
        Tooltip("Save your changes") { Button({}) { Text("Save") } }
        Row(horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(12.dp),
            verticalAlignment = cn.enaium.compencil.geometry.Alignment.Center) {
            Image(bitmap, "Project cover", Modifier.width(48.dp).height(48.dp))
            Text("48 × 48 media preview")
        }
    }
    AdvancedGroup("Popover and teaching popover") {
        Button({ open.value = !open.value }, modifier = Modifier.onPlaced { anchor.value = it.boundsInRoot() }) { Text("Open popover") }
        if (open.value) {
            Popover(onDismissRequest = { open.value = false }, anchor = anchor.value) {
                Text("A lightweight Fluent popover surface.")
            }
        }
        Spacer(Modifier.padding(top = 8.dp))
        Button({ teaching.value = !teaching.value }, modifier = Modifier.onPlaced { anchor.value = it.boundsInRoot() }) { Text("Teach me") }
        if (teaching.value) {
            TeachingPopover("Welcome to Compencil", "Build Fluent interfaces with a small Kotlin API.", { teaching.value = false }, anchor = anchor.value)
        }
    }
    AdvancedGroup("Toast") {
        Toast("Workspace saved", onDismiss = {})
    }
}

@Composable
internal fun FluentDataTablesExample() {
    val expanded = remember { mutableStateOf(true) }
    val selected = remember { mutableStateOf("alpha") }
    var sortAscending = remember { mutableStateOf(true) }
    val rows = listOf("alpha" to 42, "beta" to 17, "gamma" to 31)
    AdvancedGroup("Table") {
        Table(Modifier.fillMaxWidth()) {
            TableHeader {
                TableRow {
                    TableHeaderCell("Project", Modifier.weight(1f))
                    TableHeaderCell("Score", Modifier.weight(1f))
                }
            }
            TableBody {
                rows.forEach { (name, score) ->
                    TableRow(selected = selected.value == name, onClick = { selected.value = name }) {
                        TableCell(Modifier.weight(1f)) { Text(name) }
                        TableCell(Modifier.weight(1f)) { Text(score.toString()) }
                    }
                }
            }
        }
    }
    AdvancedGroup("Tree") {
        Tree {
            TreeItem("workspace", expanded.value, { expanded.value = it }, itemType = FluentTreeItemType.Branch) {
                TreeItemLayout("Workspace", secondary = "Three projects")
                TreeItem("project", true, {}, selected = true, itemType = FluentTreeItemType.Branch) {
                    TreeItemLayout("Design system")
                    TreeItem("file", true, {}) { TreeItemLayout("tokens.json") }
                }
            }
        }
    }
    AdvancedGroup("Data grid") {
        val data = listOf("Alpha" to 42, "Beta" to 17, "Gamma" to 31)
        DataGrid(
            rows = data,
            columns = listOf(
                DataGridColumn("name", "Name", 1f, Comparator { a, b -> a.first.compareTo(b.first) }) { Text(it.first) },
                DataGridColumn("score", "Score", 1f, Comparator { a, b -> a.second.compareTo(b.second) }) { Text(it.second.toString()) },
            ),
            key = { it.first },
            selectedKey = selected.value,
            onSelectionChange = { selected.value = it?.first ?: "" },
        )
    }
}

@Composable
private fun AdvancedGroup(title: String, content: @Composable () -> Unit) {
    cn.enaium.compencil.foundation.FlowRow(
        Modifier.fillMaxWidth().padding(bottom = FluentTheme.spacing.l),
        maxItemsInEachRow = 1,
        verticalArrangement = VerticalArrangement.spacedBy(FluentTheme.spacing.s),
    ) {
        Text(title, style = FluentTheme.typography.subtitle2, color = FluentTheme.colors.neutralForeground1)
        content()
    }
}

@Composable
internal fun FluentAdvancedInputsExample() {
    val tags = remember { mutableStateOf(listOf("Design")) }
    val choice = remember { mutableStateOf("Standard") }
    AdvancedGroup("Tag picker and select") {
        TagPicker(tags.value, { tags.value = it }, options = listOf("Design", "Research", "Marketing"), label = "Labels")
        Select(listOf("Standard", "Compact", "Comfortable"), choice.value, { choice.value = it }, label = "Density")
    }
    AdvancedGroup("Info button and overflow") {
        Row(verticalAlignment = cn.enaium.compencil.geometry.Alignment.Center,
            horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp)) {
            Text("Storage")
            InfoButton("Project storage is shared across the workspace.")
        }
        Overflow(maxVisible = 3) {
            item("edit") { Button({}) { Text("Edit") } }
            item("share") { Button({}) { Text("Share") } }
            item("copy") { Button({}) { Text("Copy") } }
            item("move") { Button({}) { Text("Move") } }
            item("delete") { Button({}) { Text("Delete") } }
        }
    }
}
