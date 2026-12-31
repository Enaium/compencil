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

package cn.enaium.compencil.benchmarks.material3

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyRow
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.material3.AssistChip
import cn.enaium.compencil.material3.Badge
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.Checkbox
import cn.enaium.compencil.material3.CircularProgressIndicator
import cn.enaium.compencil.material3.FilledTonalButton
import cn.enaium.compencil.material3.FilterChip as MaterialFilterChip
import cn.enaium.compencil.material3.FloatingActionButton
import cn.enaium.compencil.material3.HorizontalDivider
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.InputChip
import cn.enaium.compencil.material3.LinearProgressIndicator
import cn.enaium.compencil.material3.ListItem
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.OutlinedTextField
import cn.enaium.compencil.material3.RadioButton
import cn.enaium.compencil.material3.SegmentedButton
import cn.enaium.compencil.material3.SegmentedButtonDefaults
import cn.enaium.compencil.material3.SelectField
import cn.enaium.compencil.material3.SingleChoiceSegmentedButtonRow
import cn.enaium.compencil.material3.Slider
import cn.enaium.compencil.material3.SuggestionChip
import cn.enaium.compencil.material3.Switch
import cn.enaium.compencil.material3.Tab
import cn.enaium.compencil.material3.TabRow
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.material3.darkColorScheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.ui.Box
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


@Composable
fun MaterialBenchmarkPage(state: BenchmarkPageState) {
    val scheme = if (state.darkTheme) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = scheme) {
        SideEffect { state.counters.pageCompositions++ }
        Box(Modifier.fillMaxSize().background(scheme.background)) {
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
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    when (row.kind) {
        SettingKind.HEADER -> {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, bottom = 4.dp, end = 16.dp)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
            }
        }

        SettingKind.SWITCH -> {
            BenchmarkCardProbe(state.counters)
            val checked = row.selected xor (row.index % 11 == dynamic.colorPhase % 11)
            ListItem(
                modifier = Modifier.fillMaxWidth(),
                headlineContent = { Text(row.title, style = MaterialTheme.typography.bodyLarge) },
                supportingContent = { Text(row.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) },
                trailingContent = { Switch(checked = checked, onCheckedChange = {}) },
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = scheme.outlineVariant)
        }

        SettingKind.CHECKBOX -> {
            BenchmarkCardProbe(state.counters)
            val checked = row.selected xor (row.index % 9 == dynamic.colorPhase % 9)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                Checkbox(checked = checked, onCheckedChange = {})
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.bodyLarge)
                    Text(row.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = scheme.outlineVariant)
        }

        SettingKind.RADIO -> {
            BenchmarkCardProbe(state.counters)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = row.selected, onClick = {})
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.bodyLarge)
                    Text(row.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        SettingKind.SLIDER -> {
            BenchmarkCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.Center) {
                    Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${((row.value + dynamic.progressPhase) % 1f * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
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
            BenchmarkCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(row.title, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    repeat(3) { index ->
                        SegmentedButton(
                            selected = ((row.index + dynamic.tabIndex) % 3) == index,
                            onClick = {},
                            shape = SegmentedButtonDefaults.itemShape(index, 3),
                        ) {
                            Text("Option ${index + 1}")
                        }
                    }
                }
            }
        }

        SettingKind.LIST_ITEM -> {
            BenchmarkCardProbe(state.counters)
            ListItem(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                headlineContent = { Text(row.title, style = MaterialTheme.typography.bodyLarge) },
                supportingContent = { Text(row.subtitle, maxLines = 1, color = scheme.onSurfaceVariant) },
                leadingContent = { BenchmarkAvatar(row.index + dynamic.imagePhase, 36.dp) },
                trailingContent = {
                    Icon(
                        if (row.selected) Icons.Check else Icons.MoreVert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                },
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = scheme.outlineVariant)
        }

        SettingKind.DROPDOWN -> {
            BenchmarkCardProbe(state.counters)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val options = row.labels
                SelectField(
                    value = options[(row.index + dynamic.tabIndex) % options.size],
                    onClick = {},
                    label = row.title,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SettingKind.CHIPS -> {
            BenchmarkCardProbe(state.counters)
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
                verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                maxItemsInEachRow = 3,
            ) {
                row.labels.forEachIndexed { chipIndex, label ->
                    MaterialFilterChip(
                        selected = ((row.index + chipIndex + dynamic.colorPhase) % 2) == 0,
                        onClick = {},
                        label = label,
                    )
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
        Text("Material 3 components", style = MaterialTheme.typography.headlineSmall)
        repeat(BenchmarkCounts.COMPONENT_GROUPS) { group ->
            ComponentGroup(group, state)
        }
    }
}

@Composable
private fun ComponentGroup(group: Int, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    val animated = state.workload.animatedComponents > 0
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            Text("Component group ${group + 1}", style = MaterialTheme.typography.titleSmall)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Button(onClick = {}, contentPadding = 10.dp) { Text("Filled") }
                FilledTonalButton(onClick = {}, contentPadding = 10.dp) { Text("Tonal") }
                OutlinedButton(onClick = {}, contentPadding = 10.dp) { Text("Outlined") }
                TextButton(onClick = {}) { Text("Text") }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Center,
            ) {
                IconButton(onClick = {}) { Icon(Icons.Favorite, contentDescription = null) }
                IconButton(onClick = {}) { Icon(Icons.Search, contentDescription = null) }
                FloatingActionButton(onClick = {}) { Icon(Icons.Add, contentDescription = null) }
                Badge { Text("${(group + dynamic.colorPhase) % 100}") }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
                verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                maxItemsInEachRow = 2,
            ) {
                AssistChip(onClick = {}, label = "Assist ${group + 1}")
                MaterialFilterChip(
                    selected = ((group + dynamic.colorPhase) % 2) == 0,
                    onClick = {},
                    label = "Filter",
                )
                SuggestionChip(onClick = {}, label = "Suggest")
                InputChip(selected = group % 2 == 0, onClick = {}, label = "Input $group")
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Center,
            ) {
                Checkbox(checked = (group + dynamic.colorPhase) % 2 == 0, onCheckedChange = {})
                RadioButton(selected = (group + dynamic.tabIndex) % 2 == 0, onClick = {})
                Switch(checked = (group + dynamic.counter) % 2 == 0, onCheckedChange = {})
                Text("Selection", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = ((group / 10f) + dynamic.progressPhase) % 1f,
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                repeat(3) { index ->
                    SegmentedButton(
                        selected = ((group + dynamic.tabIndex) % 3) == index,
                        onClick = {},
                        shape = SegmentedButtonDefaults.itemShape(index, 3),
                    ) {
                        Text("S${index + 1}")
                    }
                }
            }
            TabRow(selectedTabIndex = (group + dynamic.tabIndex) % 3) {
                repeat(3) { index ->
                    Tab(
                        selected = ((group + dynamic.tabIndex) % 3) == index,
                        onClick = {},
                        text = "Tab ${index + 1}",
                    )
                }
            }
            OutlinedTextField(
                value = "Benchmark ${group + 1} · ${dynamic.textPhase}",
                onValueChange = {},
                label = "Labeled field",
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    progress = if (animated) null else ((group + 1) / 11f),
                    color = scheme.primary,
                    trackColor = scheme.surfaceVariant,
                )
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    progress = ((group + dynamic.progressPhase) % 1f),
                    color = scheme.secondary,
                    trackColor = scheme.surfaceVariant,
                )
                LinearProgressIndicator(
                    modifier = Modifier.weight(1f),
                    progress = if (animated && group % 2 == 0) null else ((group + dynamic.progressPhase) % 1f),
                    color = scheme.primary,
                    trackColor = scheme.surfaceVariant,
                )
            }
            ListItem(
                headlineContent = { Text("List item $group") },
                supportingContent = { Text("Supporting text · ${dynamic.textPhase}", color = scheme.onSurfaceVariant) },
                leadingContent = { BenchmarkAvatar(group + dynamic.imagePhase, 32.dp) },
                trailingContent = { Badge { Text("${group + 1}") } },
            )
            HorizontalDivider(color = scheme.outlineVariant)
        }
    }
}

@Composable
internal fun NestedScrollBenchmark(state: BenchmarkPageState) {
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    val density = LocalDensity.current
    val collapseRangePx = with(density) { 96.dp.toPx() }.coerceAtLeast(1f)
    val collapse = (state.nestedOuterScroll.value / collapseRangePx).coerceIn(0f, 1f)
    val headerHeight = (140f - 64f * collapse).dp
    Column(Modifier.fillMaxSize().verticalScroll(state.nestedOuterScroll)) {
        Box(
            Modifier.fillMaxWidth().height(headerHeight).background(scheme.primaryContainer).padding(16.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column {
                Text("Collapsing toolbar", style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer)
                Text(
                    "scroll=${state.nestedOuterScroll.value} · update ${dynamic.counter}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onPrimaryContainer,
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
                BenchmarkCardProbe(state.counters)
                MaterialFilterChip(
                    selected = ((index + dynamic.colorPhase) % 3) == 0,
                    onClick = {},
                    label = "Filter ${index + 1}",
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(300.dp).clip(RoundedCornerShape(12.dp))) {
            Column(
                Modifier.fillMaxSize().verticalScroll(state.nestedVerticalInnerScroll),
                verticalArrangement = VerticalArrangement.spacedBy(6.dp),
            ) {
                repeat(BenchmarkCounts.NESTED_INNER_COLUMN_ITEMS) { index ->
                    BenchmarkCardProbe(state.counters)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Center,
                        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                    ) {
                        BenchmarkAvatar(index + dynamic.imagePhase, 28.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Inner column row ${index + 1}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Nested vertical scroll · ${dynamic.textPhase}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = scheme.outlineVariant)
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
                    BenchmarkCardProbe(state.counters)
                    Box(
                        Modifier.fillMaxWidth().background(scheme.surfaceContainerHigh).padding(10.dp),
                    ) {
                        Text("Sticky lazy header", style = MaterialTheme.typography.titleSmall)
                    }
                }
                items(
                    count = BenchmarkCounts.NESTED_LAZY_ITEMS,
                    key = { "nested-lazy-$it" },
                    contentType = { index -> if (index % 2 == 0) "text" else "image" },
                ) { index ->
                    BenchmarkCardProbe(state.counters)
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.Center,
                            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                        ) {
                            if (index % 2 == 1) {
                                BenchmarkImage(index + dynamic.imagePhase, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Lazy nested item ${index + 1}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Keyed content type · ${index % 2}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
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
                    BenchmarkCardProbe(state.counters)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(8.dp)) {
                            BenchmarkImage(
                                index + dynamic.imagePhase,
                                Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Text("Grid ${index + 1}", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
        repeat(8) { index ->
            BenchmarkCardProbe(state.counters)
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.Center,
                    horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
                ) {
                    BenchmarkAvatar(index + dynamic.imagePhase, 32.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Outer column card ${index + 1}", style = MaterialTheme.typography.bodyMedium)
                        Text("Trailing content", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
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
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    val feed = state.dataset.feed
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Extreme Stress", style = MaterialTheme.typography.titleMedium)
                Text(
                    "10K feed · ${state.workload.animatedComponents} animations · update ${dynamic.counter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Badge { Text("${state.workload.animatedComponents}") }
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

    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(6.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (index % 3 == 0) scheme.primary.withAlpha(0.25f + 0.75f * alpha) else scheme.secondary.withAlpha(0.25f + 0.75f * alpha)),
    ) {}
}

@Composable
private fun ExtremeFeedCard(item: FeedItem, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    val variant = item.id % 4
    Card(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                BenchmarkAvatar((item.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT, 32.dp)
                Column(Modifier.weight(1f)) {
                    Text(item.author, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        "${item.handle} · ${variant + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Badge { Text("${(dynamic.likeCounter + item.id) % 100}") }
            }
            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            if (variant == 0 || variant == 2) {
                BenchmarkImage(
                    item.imageIndex + dynamic.imagePhase,
                    Modifier.fillMaxWidth().height(if (variant == 0) 128.dp else 72.dp).clip(RoundedCornerShape(10.dp)),
                )
            }
            if (variant == 1) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = ((item.id % 10) / 10f + dynamic.progressPhase) % 1f,
                    color = scheme.primary,
                    trackColor = scheme.surfaceVariant,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
                verticalArrangement = VerticalArrangement.spacedBy(4.dp),
                maxItemsInEachRow = 3,
            ) {
                repeat(2) { index ->
                    MaterialFilterChip(
                        selected = ((item.id + index + dynamic.colorPhase) % 2) == 0,
                        onClick = {},
                        label = "Tag ${index + 1}",
                    )
                }
                if (variant % 2 == 0) {
                    AssistChip(onClick = {}, label = "Open")
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
                IconButton(onClick = {}) { Icon(Icons.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) }
                Text(
                    "${item.likes + dynamic.likeCounter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                if (variant == 3) {
                    TextButton(onClick = {}) { Text("Action") }
                }
                IconButton(onClick = {}) { Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp)) }
            }
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = scheme.outlineVariant)
}
