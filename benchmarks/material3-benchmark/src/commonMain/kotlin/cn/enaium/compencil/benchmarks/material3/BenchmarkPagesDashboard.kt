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

import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.material3.AssistChip
import cn.enaium.compencil.material3.Badge
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.CircularProgressIndicator
import cn.enaium.compencil.material3.ElevatedCard
import cn.enaium.compencil.material3.FilledTonalButton
import cn.enaium.compencil.material3.FilterChip as MaterialFilterChip
import cn.enaium.compencil.material3.HorizontalDivider
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.LinearProgressIndicator
import cn.enaium.compencil.material3.ListItem
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.NavigationBar
import cn.enaium.compencil.material3.NavigationBarItem
import cn.enaium.compencil.material3.OutlinedCard
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.TextButton
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.widthIn

@Composable
internal fun DashboardBenchmark(state: BenchmarkPageState) {
    val dynamic = state.dynamic
    val scheme = MaterialTheme.colorScheme
    val stats = state.dataset.dashboardStats
    val charts = state.dataset.dashboardCharts
    val progressItems = state.dataset.dashboardProgress
    val activities = state.dataset.dashboardActivities
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard") },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Search, contentDescription = null) }
                    IconButton(onClick = {}) { Icon(Icons.Settings, contentDescription = null) }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                val selected = dynamic.tabIndex % 4
                val icons = listOf(Icons.Home, Icons.Favorite, Icons.Person, Icons.Settings)
                val labels = listOf("Home", "Saved", "Profile", "Settings")
                repeat(4) { index ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = {},
                        icon = { Icon(icons[index], contentDescription = null) },
                        label = labels[index],
                    )
                }
            }
        },
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state.dashboardState,
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
        ) {
            item(key = "dashboard-welcome", contentType = "welcome") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Welcome back", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Live metric updates ${dynamic.counter} · ${dynamic.textPhase}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    if (state.workload.animatedComponents > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
            items(
                count = stats.size,
                key = { "dashboard-stat-${stats[it].id}" },
                contentType = { "stat" },
            ) { index ->
                DashboardStatCard(stats[index], state)
            }
            items(
                count = charts.size,
                key = { "dashboard-chart-${charts[it].id}" },
                contentType = { "chart" },
            ) { index ->
                DashboardChartCard(charts[index], state)
            }
            items(
                count = progressItems.size,
                key = { "dashboard-progress-${progressItems[it].id}" },
                contentType = { "progress" },
            ) { index ->
                DashboardProgressRow(progressItems[index], state)
            }
            items(
                count = activities.size,
                key = { "dashboard-activity-${activities[it].id}" },
                contentType = { "activity" },
            ) { index ->
                DashboardActivityRow(activities[index], state)
            }
        }
    }
}

@Composable
private fun DashboardStatCard(stat: DashboardStat, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val accent = accentColor(scheme, stat.accentIndex + state.dynamic.colorPhase)
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(accent)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Offset(size.width / 2f, size.height / 2f), size.width * 0.22f, scheme.primary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stat.label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Text(stat.value, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            }
            Text(stat.delta, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
            Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DashboardChartCard(chart: DashboardChart, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val phase = state.dynamic.chartPhase + state.dynamic.counter
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                Text(chart.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Badge { Text("${phase % 100}") }
            }
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.fillMaxWidth().height(112.dp)) {
                val background = scheme.surfaceVariant
                drawRoundRect(Rect(0f, 0f, size.width, size.height), 8f, background)
                if (chart.mode == 0) {
                    val count = 9
                    val gap = size.width * 0.018f
                    val barWidth = (size.width - gap * (count + 1)) / count
                    for (index in 0 until count) {
                        val seed = ((chart.seed shr (index % 8)) and 0xF) + phase + index * 3
                        val fraction = 0.16f + (seed.mod(72)) / 100f
                        val barHeight = size.height * 0.82f * fraction
                        val left = gap + index * (barWidth + gap)
                        drawRoundRect(
                            Rect(left, size.height - barHeight, left + barWidth, size.height),
                            barWidth * 0.22f,
                            if (index % 2 == 0) scheme.primary else scheme.secondary,
                        )
                    }
                } else {
                    val count = 9
                    var previous: Offset? = null
                    for (index in 0 until count) {
                        val seed = ((chart.seed shr ((index + phase) % 12)) and 0xF) + index * 5
                        val fraction = 0.2f + (seed.mod(68)) / 100f
                        val point = Offset(
                            x = size.width * (index + 0.5f) / count,
                            y = size.height * (1f - fraction),
                        )
                        previous?.let { drawLine(it, point, scheme.primary, 2.5f) }
                        drawCircle(point, 3.5f, scheme.secondary)
                        previous = point
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardProgressRow(item: DashboardProgress, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val progress = ((item.progress + state.dynamic.progressPhase) % 1f)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            progress = if (state.workload.animatedComponents > 0 && item.id % 7 == 0) null else progress,
            color = scheme.primary,
            trackColor = scheme.surfaceVariant,
        )
        Column(Modifier.weight(1f)) {
            Text(item.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                progress = progress,
                color = scheme.primary,
                trackColor = scheme.surfaceVariant,
            )
        }
        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun DashboardActivityRow(activity: DashboardActivity, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        headlineContent = { Text(activity.title, style = MaterialTheme.typography.titleSmall) },
        supportingContent = { Text(activity.subtitle, maxLines = 1, color = scheme.onSurfaceVariant) },
        leadingContent = { BenchmarkAvatar(activity.avatarIndex + state.dynamic.imagePhase, 36.dp) },
        trailingContent = {
            Text("${activity.id % 60}m", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        },
    )
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = scheme.outlineVariant)
}

@Composable
internal fun SocialFeedBenchmark(state: BenchmarkPageState) {
    val feed = state.dataset.feed
    val dynamic = state.dynamic
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state.feedState,
        verticalArrangement = VerticalArrangement.spacedBy(8.dp),
    ) {
        items(
            count = feed.size,
            key = { "feed-${feed[it].id}" },
            contentType = { index -> feed[index].kind },
        ) { index ->
            FeedCard(feed[index], state, dynamic)
        }
    }
}

@Composable
private fun FeedCard(item: FeedItem, state: BenchmarkPageState, dynamic: DynamicWorkloadState) {
    BenchmarkCardProbe(state.counters)
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    when (item.id % 3) {
        0 -> Card(modifier) { FeedCardBody(item, state, dynamic) }
        1 -> ElevatedCard(modifier) { FeedCardBody(item, state, dynamic) }
        else -> OutlinedCard(modifier) { FeedCardBody(item, state, dynamic) }
    }
}

@Composable
private fun FeedCardBody(item: FeedItem, state: BenchmarkPageState, dynamic: DynamicWorkloadState) {
    val scheme = MaterialTheme.colorScheme
    val showImage = state.imageHeavy || item.kind == FeedKind.IMAGE || item.kind == FeedKind.GALLERY
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            BenchmarkAvatar((item.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT, 38.dp)
            Column(Modifier.weight(1f)) {
                Text(item.author, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    "${item.handle} · ${item.timestamp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(
                item.body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = when (item.kind) {
                    FeedKind.TEXT -> if (item.id % 4 == 0) 8 else 4
                    FeedKind.POLL -> 3
                    else -> 2
                },
            )
            if (showImage) {
                Spacer(Modifier.height(8.dp))
                BenchmarkImage(
                    item.imageIndex + dynamic.imagePhase,
                    Modifier.fillMaxWidth().height(if (item.kind == FeedKind.GALLERY) 128.dp else 172.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                if (item.kind == FeedKind.GALLERY || state.imageHeavy) {
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
                        repeat(2) { slot ->
                            BenchmarkImage(
                                item.secondImageIndex + slot + dynamic.imagePhase,
                                Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }
            }
            if (item.kind == FeedKind.POLL) {
                Spacer(Modifier.height(8.dp))
                PollBars(item.id, dynamic.chartPhase)
            }
            if (item.hashtags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
                    item.hashtags.forEachIndexed { tagIndex, hashtag ->
                        MaterialFilterChip(
                            selected = ((item.id + tagIndex + dynamic.colorPhase) % 2) == 0,
                            onClick = {},
                            label = hashtag,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Favorite, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    "${item.likes + dynamic.likeCounter}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    "${item.comments + item.shares}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {}) { Text("Share") }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            ) {
                BenchmarkAvatar(item.avatarIndex + 1, 24.dp)
                Text(
                    "Top comment: ${item.body.take(42)}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                if (item.comments > 1000) Badge { Text("${item.comments / 1000}K") }
            }
        }
    }
}

@Composable
private fun PollBars(id: Int, chartPhase: Int) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
        repeat(3) { option ->
            val fraction = 0.22f + ((id + option * 9 + chartPhase) % 65) / 100f
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            ) {
                Text("Option ${option + 1}", style = MaterialTheme.typography.labelSmall)
                LinearProgressIndicator(
                    modifier = Modifier.weight(1f),
                    progress = fraction,
                    color = if (option == 0) scheme.primary else scheme.secondary,
                    trackColor = scheme.surfaceVariant,
                )
                Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun ProductCatalogBenchmark(state: BenchmarkPageState) {
    val products = state.dataset.products
    if (state.productColumns != null) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(state.productColumns),
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            state = state.productGridState,
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            items(
                count = products.size,
                key = { "product-grid-${products[it].id}" },
                contentType = { index -> products[index].category },
            ) { index ->
                ProductGridCard(products[index], state)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state.productListState,
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
        ) {
            items(
                count = products.size,
                key = { "product-list-${products[it].id}" },
                contentType = { index -> products[index].category },
            ) { index ->
                ProductListCard(products[index], state)
            }
        }
    }
}

@Composable
private fun ProductGridCard(product: Product, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            BenchmarkImage(product.imageIndex + dynamic.imagePhase, Modifier.fillMaxWidth().height(96.dp))
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
                Text(product.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                Text(
                    priceText(product.priceCents),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                )
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                    Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = scheme.primary)
                    Text(
                        "${(product.rating * 10).toInt() / 10.0} (${product.reviews})",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                    Badge { Text(product.badge) }
                    if (!product.inStock) {
                        Text("Out", style = MaterialTheme.typography.labelSmall, color = scheme.error)
                    }
                }
                AssistChip(
                    onClick = {},
                    label = if ((product.id + dynamic.chipPhase) % 2 == 0) product.category else "Deal",
                    modifier = Modifier.widthIn(max = 140.dp),
                )
                FilledTonalButton(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 8.dp,
                    enabled = product.inStock,
                ) {
                    Text("Add", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ProductListCard(product: Product, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = HorizontalArrangement.spacedBy(10.dp)) {
            BenchmarkImage(
                product.imageIndex + dynamic.imagePhase,
                Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)),
            )
            Column(Modifier.weight(1f), verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.Center) {
                    Text(
                        product.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                    )
                    Badge { Text(product.badge) }
                }
                Text(priceText(product.priceCents), style = MaterialTheme.typography.titleMedium, color = scheme.primary)
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                    Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(15.dp), tint = scheme.primary)
                    Text(
                        "${(product.rating * 10).toInt() / 10.0} · ${product.reviews} reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {},
                        label = if ((product.id + dynamic.chipPhase) % 2 == 0) product.category else "Featured",
                        modifier = Modifier.widthIn(max = 130.dp),
                    )
                    Button(onClick = {}, enabled = product.inStock, contentPadding = 12.dp) { Text("Add") }
                }
            }
        }
    }
}

@Composable
internal fun MessagesBenchmark(state: BenchmarkPageState) {
    val conversations = state.dataset.conversations
    val bubbles = state.dataset.bubbles
    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(0.42f).fillMaxSize(),
            state = state.conversationState,
        ) {
            item(key = "messages-header", contentType = "header") {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("Inbox", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${conversations.size} conversations",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                count = conversations.size,
                key = { "conversation-${conversations[it].id}" },
                contentType = { if (conversations[it].unread > 0) "unread" else "read" },
            ) { index ->
                ConversationRow(conversations[index], state)
            }
        }
        Box(Modifier.width(1.dp).fillMaxSize().background(MaterialTheme.colorScheme.outlineVariant)) {}
        LazyColumn(
            modifier = Modifier.weight(0.58f).fillMaxSize(),
            state = state.bubbleState,
            verticalArrangement = VerticalArrangement.spacedBy(4.dp),
        ) {
            item(key = "bubbles-header", contentType = "header") {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("Selected thread", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${bubbles.size} messages · update ${state.dynamic.textPhase}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                count = bubbles.size,
                key = { "bubble-${bubbles[it].id}" },
                contentType = { if (bubbles[it].fromMe) "outgoing" else "incoming" },
            ) { index ->
                MessageBubbleRow(bubbles[index], state)
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    Row(
        Modifier.fillMaxWidth()
            .background(if (conversation.pinned) scheme.secondaryContainer.withAlpha(0.35f) else scheme.surface)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
    ) {
        BenchmarkAvatar((conversation.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT, 32.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Center) {
                Text(
                    conversation.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                if (conversation.pinned) {
                    Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(12.dp), tint = scheme.primary)
                }
            }
            Text(
                conversation.preview,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                conversation.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.outline,
                maxLines = 1,
            )
        }
        if (conversation.unread > 0) {
            Badge { Text(if (conversation.unread > 99) "99+" else conversation.unread.toString()) }
        }
    }
    HorizontalDivider(color = scheme.outlineVariant)
}

@Composable
private fun MessageBubbleRow(bubble: MessageBubble, state: BenchmarkPageState) {
    BenchmarkCardProbe(state.counters)
    val scheme = MaterialTheme.colorScheme
    val dynamic = state.dynamic
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = if (bubble.fromMe) HorizontalArrangement.End else HorizontalArrangement.Start,
        verticalAlignment = Alignment.Center,
    ) {
        if (!bubble.fromMe) {
            BenchmarkAvatar(bubble.id + dynamic.imagePhase, 22.dp)
            Spacer(Modifier.width(3.dp))
        }
        Box(
            Modifier.widthIn(max = 164.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (bubble.fromMe) scheme.primaryContainer else scheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Column {
                Text(
                    bubble.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bubble.fromMe) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 4,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Center,
                ) {
                    Text(bubble.timestamp, style = MaterialTheme.typography.labelSmall, color = scheme.outline)
                    if (bubble.attachment) {
                        Icon(Icons.Add, contentDescription = null, modifier = Modifier.size(12.dp), tint = scheme.outline)
                    }
                    if (bubble.fromMe) {
                        Text(
                            if (bubble.read) "read ${dynamic.counter % 10}" else "sent",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.outline,
                        )
                    }
                }
            }
        }
    }
}


