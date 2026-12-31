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

package cn.enaium.compencil.benchmarks.fluent

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.fluent2.Accordion
import cn.enaium.compencil.fluent2.AccordionItem
import cn.enaium.compencil.fluent2.AccordionHeader
import cn.enaium.compencil.fluent2.AccordionPanel
import cn.enaium.compencil.fluent2.Badge
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Card
import cn.enaium.compencil.fluent2.Checkbox
import cn.enaium.compencil.fluent2.CompoundButton
import cn.enaium.compencil.fluent2.CounterBadge
import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.Field
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.IconButton
import cn.enaium.compencil.fluent2.ListItem
import cn.enaium.compencil.fluent2.ProgressBar
import cn.enaium.compencil.fluent2.RadioButton
import cn.enaium.compencil.fluent2.Rating
import cn.enaium.compencil.fluent2.Select
import cn.enaium.compencil.fluent2.Slider
import cn.enaium.compencil.fluent2.SpinButton
import cn.enaium.compencil.fluent2.Spinner
import cn.enaium.compencil.fluent2.Switch
import cn.enaium.compencil.fluent2.Tab
import cn.enaium.compencil.fluent2.TabList
import cn.enaium.compencil.fluent2.Tag
import cn.enaium.compencil.fluent2.TagGroup
import cn.enaium.compencil.fluent2.Textarea
import cn.enaium.compencil.fluent2.TextField
import cn.enaium.compencil.fluent2.ToggleButton
import cn.enaium.compencil.fluent2.Toolbar
import cn.enaium.compencil.fluent2.ToolbarButton
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.fluent2.lightFluentColorScheme
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyRow
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.widthIn
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun FluentBenchmarkPage(state: BenchmarkPageState) {
    val scheme = if (state.darkTheme) darkFluentColorScheme() else lightFluentColorScheme()
    FluentTheme(colorScheme = scheme) {
        SideEffect { state.counters.pageCompositions++ }
        Box(Modifier.fillMaxSize().background(FluentTheme.colors.neutralBackground2)) {
            when (state.page) {
                BenchmarkPage.DASHBOARD -> DashboardBenchmark(state)
                BenchmarkPage.SOCIAL_FEED -> SocialFeedBenchmark(state)
                BenchmarkPage.PRODUCT_CATALOG -> ProductCatalogBenchmark(state)
                BenchmarkPage.MESSAGES -> MessagesBenchmark(state)
                BenchmarkPage.SETTINGS -> SettingsBenchmark(state)
                BenchmarkPage.COMPONENTS -> ComponentsBenchmark(state)
                BenchmarkPage.NESTED_SCROLL -> NestedScrollBenchmark(state)
                BenchmarkPage.EXTREME_STRESS -> ExtremeStressBenchmark(state)
                BenchmarkPage.OVERLAYS -> OverlaysBenchmark(state)
            }
        }
    }
}

@Composable
internal fun SettingsBenchmark(state: BenchmarkPageState) {
    val rows = state.dataset.settingsRows
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state.settingsState,
        verticalArrangement = VerticalArrangement.spacedBy(2.dp),
    ) {
        items(
            count = rows.size,
            key = { rows[it].key },
            contentType = { rows[it].kind },
        ) { index ->
            SettingRowView(rows[index], state)
        }
    }
}

@Composable
private fun SettingRowView(row: SettingRow, state: BenchmarkPageState) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    when (row.kind) {
        SettingKind.HEADER -> {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, bottom = 4.dp, end = 16.dp)) {
                Text(row.title, style = typography.subtitle2, color = colors.brandForeground)
            }
        }

        SettingKind.SWITCH -> {
            FluentCardProbe(state.counters)
            val checked = row.selected xor (row.index % 11 == dynamic.chipPhase % 11)
            ListItem(
                primaryText = row.title,
                modifier = Modifier.fillMaxWidth(),
                secondaryText = row.subtitle,
                trailing = {
                    Switch(checked = checked, onCheckedChange = {})
                },
            )
            Divider(Modifier.padding(horizontal = 16.dp))
        }

        SettingKind.CHECKBOX -> {
            FluentCardProbe(state.counters)
            val checked = row.selected xor (row.index % 9 == dynamic.colorPhase % 9)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                Checkbox(checked = checked, onCheckedChange = {})
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = typography.body1)
                    Text(row.subtitle, style = typography.caption1, color = colors.neutralForeground2)
                }
            }
            Divider(Modifier.padding(horizontal = 16.dp))
        }

        SettingKind.RADIO -> {
            FluentCardProbe(state.counters)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = row.selected, onClick = {})
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = typography.body1)
                    Text(row.subtitle, style = typography.caption1, color = colors.neutralForeground2)
                }
            }
        }

        SettingKind.SLIDER -> {
            FluentCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.Center) {
                    Text(row.title, Modifier.weight(1f), style = typography.body1)
                    Text(
                        "${((row.value + dynamic.progressPhase) % 1f * 100).toInt()}%",
                        style = typography.caption1,
                        color = colors.neutralForeground3,
                    )
                }
                Slider(
                    value = (row.value + dynamic.progressPhase) % 1f,
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SettingKind.SEGMENTED -> {
            FluentCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(row.title, style = typography.body1)
                Spacer(Modifier.height(6.dp))
                TabList(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth()) {
                        repeat(3) { index ->
                            Tab(
                                text = "Option ${index + 1}",
                                selected = ((row.index + dynamic.tabIndex) % 3) == index,
                                onClick = {},
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        SettingKind.LIST_ITEM -> {
            FluentCardProbe(state.counters)
            ListItem(
                primaryText = row.title,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                secondaryText = row.subtitle,
                leading = { FluentBenchmarkAvatar(row.index, 36.dp) },
                trailing = {
                    Icon(
                        if (row.selected) Icons.Check else Icons.MoreVert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.neutralForeground3,
                    )
                },
            )
            Divider(Modifier.padding(horizontal = 16.dp))
        }

        SettingKind.DROPDOWN -> {
            FluentCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val options = row.labels
                Field(label = row.title, modifier = Modifier.fillMaxWidth()) {
                    Select(
                        options = options,
                        selectedOption = options[(row.index + dynamic.tabIndex) % options.size],
                        onSelectionChange = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        SettingKind.CHIPS -> {
            FluentCardProbe(state.counters)
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
                verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                maxItemsInEachRow = 3,
            ) {
                row.labels.forEachIndexed { chipIndex, label ->
                    ToggleButton(
                        checked = ((row.index + chipIndex + dynamic.chipPhase) % 2) == 0,
                        onClick = {},
                    ) {
                        Text(label, style = typography.caption1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ComponentsBenchmark(state: BenchmarkPageState) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(state.componentsScroll).padding(12.dp),
        verticalArrangement = VerticalArrangement.spacedBy(10.dp),
    ) {
        Text("Fluent 2 components", style = FluentTheme.typography.title1)
        repeat(BenchmarkCounts.COMPONENT_GROUPS) { group ->
            ComponentGroup(group, state)
        }
    }
}

@Composable
private fun ComponentGroup(group: Int, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    val animated = state.workload.animatedComponents > 0
    Card(Modifier.fillMaxWidth()) {
        Text("Component group ${group + 1}", style = typography.subtitle2)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Button(onClick = {}, appearance = FluentButtonAppearance.Primary) { Text("Primary") }
            Button(onClick = {}, appearance = FluentButtonAppearance.Secondary) { Text("Secondary") }
            Button(onClick = {}, appearance = FluentButtonAppearance.Outline) { Text("Outline") }
            Button(onClick = {}, appearance = FluentButtonAppearance.Subtle) { Text("Text") }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Center,
        ) {
            IconButton(onClick = {}) { Icon(Icons.Favorite, contentDescription = null) }
            IconButton(onClick = {}) { Icon(Icons.Search, contentDescription = null) }
            CompoundButton(onClick = {}, label = "Compound", secondaryText = "Secondary", icon = Icons.Add)
            CounterBadge(count = (group + dynamic.colorPhase) % 100)
            Badge()
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
            verticalArrangement = VerticalArrangement.spacedBy(4.dp),
            maxItemsInEachRow = 2,
        ) {
            Tag("Tag ${group + 1}")
            ToggleButton(checked = ((group + dynamic.chipPhase) % 2) == 0, onClick = {}) {
                Text("Toggle", style = typography.caption1)
            }
            Tag("Status")
            ToggleButton(checked = ((group + dynamic.tabIndex) % 3) == 0, onClick = {}) {
                Text("Filter", style = typography.caption1)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Checkbox(checked = (group + dynamic.colorPhase) % 2 == 0, onCheckedChange = {})
            RadioButton(selected = (group + dynamic.tabIndex) % 2 == 0, onClick = {})
            Switch(checked = (group + dynamic.counter) % 2 == 0, onCheckedChange = {})
            Text("Selection", style = typography.caption1)
        }
        Slider(
            value = ((group / 10f) + dynamic.progressPhase) % 1f,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
        )
        TabList(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()) {
                val selected = (group + dynamic.tabIndex) % 3
                repeat(3) { index ->
                    Tab(
                        text = "S${index + 1}",
                        selected = selected == index,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        TextField(
            value = "Benchmark ${group + 1} · ${dynamic.textPhase}",
            onValueChange = {},
            label = "Labeled field",
            modifier = Modifier.fillMaxWidth(),
        )
        Textarea(
            value = "Notes ${group + 1}",
            onValueChange = {},
            label = "Notes",
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Center,
        ) {
            if (animated && group % 2 == 0) {
                Spinner(Modifier.size(28.dp))
            } else {
                Spinner(Modifier.size(28.dp))
            }
            ProgressBar(
                modifier = Modifier.weight(1f),
                value = if (animated && group % 2 == 0) null else ((group + dynamic.progressPhase) % 1f),
            )
            ProgressBar(
                modifier = Modifier.weight(1f),
                value = ((group + dynamic.progressPhase) % 1f),
                color = colors.statusSuccessForeground,
            )
        }
        Field(label = "Options", modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Select(
                    options = listOf("A", "B", "C"),
                    selectedOption = listOf("A", "B", "C")[(group + dynamic.tabIndex) % 3],
                    onSelectionChange = {},
                    modifier = Modifier.weight(1f),
                    width = 120.dp,
                )
                SpinButton(
                    value = group,
                    onValueChange = {},
                    modifier = Modifier.weight(1f),
                )
                Rating(value = (group % 5) + 1, onValueChange = null)
            }
        }
        Accordion(Modifier.fillMaxWidth()) {
            AccordionItem(expanded = group % 2 == 0, onExpandedChange = {}) {
                AccordionHeader("Details ${group + 1}")
                AccordionPanel {
                    Text("Accordion panel · ${dynamic.textPhase}", style = typography.caption1)
                }
            }
        }
        ListItem(
            primaryText = "List item $group",
            secondaryText = "Supporting text · ${dynamic.textPhase}",
            leading = { FluentBenchmarkAvatar(group + dynamic.imagePhase, 32.dp) },
            trailing = { CounterBadge(count = group + 1) },
        )
        Divider()
    }
}

@Composable
internal fun NestedScrollBenchmark(state: BenchmarkPageState) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    val density = LocalDensity.current
    val collapseRangePx = with(density) { 96.dp.toPx() }.coerceAtLeast(1f)
    val collapse = (state.nestedOuterScroll.value / collapseRangePx).coerceIn(0f, 1f)
    val headerHeight = (140f - 64f * collapse).dp
    Column(Modifier.fillMaxSize().verticalScroll(state.nestedOuterScroll)) {
        Box(
            Modifier.fillMaxWidth().height(headerHeight).background(colors.brandBackground).padding(16.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column {
                Text("Collapsing toolbar", style = typography.title2, color = colors.onBrand)
                Text(
                    "scroll=${state.nestedOuterScroll.value} · update ${dynamic.counter}",
                    style = typography.caption1,
                    color = colors.onBrand,
                )
            }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            state = state.nestedHorizontalState,
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            items(
                count = BenchmarkCounts.NESTED_HORIZONTAL_ITEMS,
                key = { "nested-horizontal-$it" },
                contentType = { "chip" },
            ) { index ->
                FluentCardProbe(state.counters)
                ToggleButton(
                    checked = ((index + dynamic.colorPhase) % 3) == 0,
                    onClick = {},
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    Text("Filter ${index + 1}", style = typography.caption1)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(300.dp).clip(RoundedCornerShape(12.dp))) {
            Column(
                Modifier.fillMaxSize().verticalScroll(state.nestedVerticalInnerScroll),
                verticalArrangement = VerticalArrangement.spacedBy(6.dp),
            ) {
                repeat(BenchmarkCounts.NESTED_INNER_COLUMN_ITEMS) { index ->
                    FluentCardProbe(state.counters)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Center,
                        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                    ) {
                        FluentBenchmarkAvatar(index + dynamic.imagePhase, 28.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Inner column row ${index + 1}", style = typography.body1)
                            Text(
                                "Nested vertical scroll · ${dynamic.textPhase}",
                                style = typography.caption1,
                                color = colors.neutralForeground2,
                            )
                        }
                    }
                    Divider(color = colors.neutralStroke2)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(520.dp).clip(RoundedCornerShape(12.dp))) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = state.nestedInnerListState,
                verticalArrangement = VerticalArrangement.spacedBy(4.dp),
            ) {
                stickyHeader(key = "nested-sticky-header") {
                    FluentCardProbe(state.counters)
                    Box(
                        Modifier.fillMaxWidth().background(colors.neutralBackground3).padding(10.dp),
                    ) {
                        Text("Sticky lazy header", style = typography.subtitle2)
                    }
                }
                items(
                    count = BenchmarkCounts.NESTED_LAZY_ITEMS,
                    key = { "nested-lazy-$it" },
                    contentType = { index -> if (index % 2 == 0) "text" else "image" },
                ) { index ->
                    FluentCardProbe(state.counters)
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Center,
                            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                        ) {
                            if (index % 2 == 1) {
                                FluentBenchmarkImage(
                                    index + dynamic.imagePhase,
                                    Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Lazy nested item ${index + 1}", style = typography.body1)
                                Text(
                                    "Keyed content type · ${index % 2}",
                                    style = typography.caption1,
                                    color = colors.neutralForeground2,
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(340.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                state = state.nestedGridState,
                verticalArrangement = VerticalArrangement.spacedBy(6.dp),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
            ) {
                items(
                    count = BenchmarkCounts.NESTED_GRID_ITEMS,
                    key = { "nested-grid-$it" },
                    contentType = { "grid-card" },
                ) { index ->
                    FluentCardProbe(state.counters)
                    Card(Modifier.fillMaxWidth()) {
                        FluentBenchmarkImage(
                            index + dynamic.imagePhase,
                            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Text("Grid ${index + 1}", style = typography.caption1, maxLines = 1)
                    }
                }
            }
        }
        repeat(8) { index ->
            FluentCardProbe(state.counters)
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Center,
                    horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                ) {
                    FluentBenchmarkAvatar(index + dynamic.imagePhase, 32.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Outer column card ${index + 1}", style = typography.body1)
                        Text("Trailing content", style = typography.caption1, color = colors.neutralForeground3)
                    }
                    Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun ExtremeStressBenchmark(state: BenchmarkPageState) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    val feed = state.dataset.feed
    Column(Modifier.fillMaxSize()) {
        Toolbar(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Extreme Stress", style = typography.subtitle1)
                    Text(
                        "10K feed · ${state.workload.animatedComponents} animations · update ${dynamic.counter}",
                        style = typography.caption1,
                        color = colors.neutralForeground3,
                    )
                }
                CounterBadge(count = state.workload.animatedComponents, max = 999)
            }
        }
        if (state.workload.animatedComponents > 0) {
            Box(Modifier.fillMaxWidth().height(104.dp).clipToBounds()) {
                FlowRow(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(2.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(2.dp),
                ) {
                    repeat(state.workload.animatedComponents) { index ->
                        StressAnimationCell(index, state)
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = state.extremeState,
            verticalArrangement = VerticalArrangement.spacedBy(6.dp),
        ) {
            items(
                count = feed.size,
                key = { "extreme-${feed[it].id}" },
                contentType = { index -> index % 4 },
            ) { index ->
                ExtremeFeedCard(feed[index], state)
            }
        }
    }
}

@Composable
private fun StressAnimationCell(index: Int, state: BenchmarkPageState) {
    val target = if (((index + state.dynamic.colorPhase) % 2) == 0) 1f else 0f
    val alpha = animateFloatAsState(
        targetValue = target,
        animationSpec = tween(240 + (index % 5) * 40),
    ).value
    val colors = FluentTheme.colors
    val base = if (index % 3 == 0) colors.brandBackground else colors.statusSuccessForeground
    Box(
        Modifier.size(6.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(base.withAlpha(0.25f + 0.75f * alpha)),
    ) {}
}

@Composable
private fun ExtremeFeedCard(item: FeedItem, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    val variant = item.id % 4
    Card(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            FluentBenchmarkAvatar((item.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT, 32.dp)
            Column(Modifier.weight(1f)) {
                Text(item.author, style = typography.subtitle2, maxLines = 1)
                Text(
                    "${item.handle} · ${variant + 1}",
                    style = typography.caption1,
                    color = colors.neutralForeground3,
                    maxLines = 1,
                )
            }
            CounterBadge(count = (dynamic.likeCounter + item.id) % 100)
        }
        Text(item.title, style = typography.body1Strong, maxLines = 2)
        if (variant == 0 || variant == 2) {
            FluentBenchmarkImage(
                item.imageIndex + dynamic.imagePhase,
                Modifier.fillMaxWidth().height(if (variant == 0) 128.dp else 72.dp).clip(RoundedCornerShape(8.dp)),
            )
        }
        if (variant == 1) {
            ProgressBar(
                modifier = Modifier.fillMaxWidth(),
                value = ((item.id % 10) / 10f + dynamic.progressPhase) % 1f,
                color = colors.brandBackground,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
            verticalArrangement = VerticalArrangement.spacedBy(4.dp),
            maxItemsInEachRow = 3,
        ) {
            repeat(2) { index ->
                ToggleButton(checked = ((item.id + index + dynamic.colorPhase) % 2) == 0, onClick = {}) {
                    Text("Tag ${index + 1}", style = typography.caption1)
                }
            }
            if (variant % 2 == 0) {
                Tag("Open")
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(
                "${item.likes + dynamic.likeCounter}",
                style = typography.caption1,
                color = colors.neutralForeground2,
            )
            Spacer(Modifier.weight(1f))
            if (variant == 3) {
                Button(onClick = {}, appearance = FluentButtonAppearance.Subtle) { Text("Action") }
            }
        }
    }
}
