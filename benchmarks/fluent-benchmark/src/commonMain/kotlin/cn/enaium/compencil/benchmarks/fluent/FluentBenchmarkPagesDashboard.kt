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

import cn.enaium.compencil.fluent2.Avatar
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Card
import cn.enaium.compencil.fluent2.CardFooter
import cn.enaium.compencil.fluent2.CardHeader
import cn.enaium.compencil.fluent2.CardPreview
import cn.enaium.compencil.fluent2.CounterBadge
import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.IconButton
import cn.enaium.compencil.fluent2.ListItem
import cn.enaium.compencil.fluent2.Persona
import cn.enaium.compencil.fluent2.ProgressBar
import cn.enaium.compencil.fluent2.Spinner
import cn.enaium.compencil.fluent2.Tab
import cn.enaium.compencil.fluent2.TabList
import cn.enaium.compencil.fluent2.Tag
import cn.enaium.compencil.fluent2.ToggleButton
import cn.enaium.compencil.fluent2.Toolbar
import cn.enaium.compencil.fluent2.ToolbarButton
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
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
import cn.enaium.compencil.ui.widthIn

@Composable
internal fun DashboardBenchmark(state: BenchmarkPageState) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    val stats = state.dataset.dashboardStats
    val charts = state.dataset.dashboardCharts
    val progressItems = state.dataset.dashboardProgress
    val activities = state.dataset.dashboardActivities
    Column(Modifier.fillMaxSize().background(colors.neutralBackground2)) {
        Toolbar(Modifier.fillMaxWidth().background(colors.neutralBackground1)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
            ) {
                Text("Dashboard", Modifier.weight(1f), style = typography.subtitle1)
                ToolbarButton(onClick = {}, icon = Icons.Search, label = "Search")
                ToolbarButton(onClick = {}, icon = Icons.Settings, label = "Settings")
            }
        }
        Divider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = state.dashboardState,
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
        ) {
            item(key = "dashboard-welcome", contentType = "welcome") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Welcome back", style = typography.title2)
                    Text(
                        "Live metric updates ${dynamic.counter} · ${dynamic.textPhase}",
                        style = typography.body1,
                        color = colors.neutralForeground2,
                    )
                    if (state.workload.animatedComponents > 0) {
                        Spacer(Modifier.height(8.dp))
                        ProgressBar(Modifier.fillMaxWidth())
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
        Divider()
        TabList(Modifier.fillMaxWidth().background(colors.neutralBackground1)) {
            Row(Modifier.fillMaxWidth()) {
                val selected = dynamic.tabIndex % 4
                val labels = listOf("Home", "Saved", "Profile", "Settings")
                val icons = listOf(Icons.Home, Icons.Favorite, Icons.Person, Icons.Settings)
                repeat(4) { index ->
                    Tab(
                        text = labels[index],
                        selected = selected == index,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        icon = icons[index],
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardStatCard(stat: DashboardStat, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val accent = accentColor(colors, stat.accentIndex + state.dynamic.colorPhase)
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(accent)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Offset(size.width / 2f, size.height / 2f), size.width * 0.22f, colors.brandBackground)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stat.label, style = typography.caption1, color = colors.neutralForeground2)
                Text(stat.value, style = typography.title3, color = colors.neutralForeground1)
            }
            Text(stat.delta, style = typography.caption1, color = colors.brandForeground)
            Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DashboardChartCard(chart: DashboardChart, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val phase = state.dynamic.chartPhase + state.dynamic.counter
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
            Text(chart.title, Modifier.weight(1f), style = typography.subtitle2)
            CounterBadge(count = phase % 100)
        }
        Canvas(Modifier.fillMaxWidth().height(112.dp)) {
            drawRoundRect(Rect(0f, 0f, size.width, size.height), 8f, colors.neutralBackground3)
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
                        if (index % 2 == 0) colors.brandBackground else colors.statusSuccessForeground,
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
                    previous?.let { drawLine(it, point, colors.brandBackground, 2.5f) }
                    drawCircle(point, 3.5f, colors.statusWarningForeground)
                    previous = point
                }
            }
        }
    }
}

@Composable
private fun DashboardProgressRow(item: DashboardProgress, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val progress = ((item.progress + state.dynamic.progressPhase) % 1f)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(10.dp),
    ) {
        if (state.workload.animatedComponents > 0 && item.id % 7 == 0) {
            Spinner(Modifier.size(26.dp))
        } else {
            ProgressBar(Modifier.size(26.dp), value = progress)
        }
        Column(Modifier.weight(1f)) {
            Text(item.label, style = typography.caption1, color = colors.neutralForeground1)
            ProgressBar(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                value = progress,
                color = colors.brandBackground,
            )
        }
        Text("${(progress * 100).toInt()}%", style = typography.caption1, color = colors.neutralForeground3)
    }
}

@Composable
private fun DashboardActivityRow(activity: DashboardActivity, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    ListItem(
        primaryText = activity.title,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        secondaryText = activity.subtitle,
        leading = { FluentBenchmarkAvatar(activity.avatarIndex + state.dynamic.imagePhase, 36.dp) },
        trailing = {
            Text("${activity.id % 60}m", style = typography.caption1, color = colors.neutralForeground3)
        },
    )
    Divider(Modifier.padding(horizontal = 16.dp))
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
    FluentCardProbe(state.counters)
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    when (item.id % 3) {
        0 -> Card(modifier) { FeedCardBody(item, state, dynamic) }
        1 -> Card(modifier) { FeedCardBody(item, state, dynamic) }
        else -> Card(modifier) { FeedCardBody(item, state, dynamic) }
    }
}

@Composable
private fun FeedCardBody(item: FeedItem, state: BenchmarkPageState, dynamic: DynamicWorkloadState) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val showImage = state.imageHeavy || item.kind == FeedKind.IMAGE || item.kind == FeedKind.GALLERY
    Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            Persona(
                name = item.author,
                secondaryText = item.handle,
                avatar = {
                    FluentBenchmarkAvatar(
                        (item.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT,
                        38.dp,
                    )
                },
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Text(item.title, style = typography.subtitle2, maxLines = 2)
        Text(
            item.body,
            style = typography.body1,
            color = colors.neutralForeground2,
            maxLines = when (item.kind) {
                FeedKind.TEXT -> if (item.id % 4 == 0) 8 else 4
                FeedKind.POLL -> 3
                else -> 2
            },
        )
        if (showImage) {
            FluentBenchmarkImage(
                item.imageIndex + dynamic.imagePhase,
                Modifier.fillMaxWidth().height(if (item.kind == FeedKind.GALLERY) 128.dp else 172.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            if (item.kind == FeedKind.GALLERY || state.imageHeavy) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
                    repeat(2) { slot ->
                        FluentBenchmarkImage(
                            item.secondImageIndex + slot + dynamic.imagePhase,
                            Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }
            }
        }
        if (item.kind == FeedKind.POLL) {
            PollBars(item.id, dynamic.chartPhase)
        }
        if (item.hashtags.isNotEmpty()) {
            Row(horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
                item.hashtags.forEachIndexed { tagIndex, hashtag ->
                    ToggleButton(
                        checked = ((item.id + tagIndex + dynamic.colorPhase) % 2) == 0,
                        onClick = {},
                    ) {
                        Text(hashtag, style = typography.caption1)
                    }
                }
            }
        }
        Divider()
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Favorite, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                "${item.likes + dynamic.likeCounter}",
                style = typography.caption1,
                color = colors.neutralForeground2,
            )
            IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                Icon(Icons.MoreVert, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                "${item.comments + item.shares}",
                style = typography.caption1,
                color = colors.neutralForeground2,
            )
            Spacer(Modifier.weight(1f))
            Button(onClick = {}, appearance = FluentButtonAppearance.Subtle) { Text("Share") }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Center,
            horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        ) {
            FluentBenchmarkAvatar(item.avatarIndex + 1, 24.dp)
            Text(
                "Top comment: ${item.body.take(42)}…",
                style = typography.caption1,
                color = colors.neutralForeground2,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (item.comments > 1000) CounterBadge(count = item.comments / 1000)
        }
    }
}

@Composable
private fun PollBars(id: Int, chartPhase: Int) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    Column(verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
        repeat(3) { option ->
            val fraction = 0.22f + ((id + option * 9 + chartPhase) % 65) / 100f
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Center,
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            ) {
                Text("Option ${option + 1}", style = typography.caption1)
                ProgressBar(
                    modifier = Modifier.weight(1f),
                    value = fraction,
                    color = if (option == 0) colors.brandBackground else colors.statusSuccessForeground,
                )
                Text("${(fraction * 100).toInt()}%", style = typography.caption1)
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
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    Card(Modifier.fillMaxWidth()) {
        CardPreview(Modifier.fillMaxWidth()) {
            FluentBenchmarkImage(
                product.imageIndex + dynamic.imagePhase,
                Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(4.dp)),
            )
        }
        CardHeader(
            header = { Text(product.title, style = typography.subtitle2, maxLines = 2) },
            description = { Text(priceText(product.priceCents), style = typography.body1Strong, color = colors.brandForeground) },
        )
        Column(verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.brandForeground)
                Text(
                    "${(product.rating * 10).toInt() / 10.0} (${product.reviews})",
                    style = typography.caption1,
                    color = colors.neutralForeground2,
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                Tag(product.badge)
                if (!product.inStock) {
                    Text("Out", style = typography.caption1, color = colors.statusDangerForeground)
                }
            }
            ToggleButton(
                checked = ((product.id + dynamic.colorPhase) % 2) == 0,
                onClick = {},
                modifier = Modifier.widthIn(max = 140.dp),
            ) {
                Text(if ((product.id + dynamic.chipPhase) % 2 == 0) product.category else "Deal", style = typography.caption1)
            }
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = product.inStock,
                appearance = FluentButtonAppearance.Primary,
            ) {
                Text("Add", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ProductListCard(product: Product, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = HorizontalArrangement.spacedBy(10.dp)) {
            FluentBenchmarkImage(
                product.imageIndex + dynamic.imagePhase,
                Modifier.size(92.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(Modifier.weight(1f), verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.Center) {
                    Text(
                        product.title,
                        modifier = Modifier.weight(1f),
                        style = typography.subtitle2,
                        maxLines = 2,
                    )
                    Tag(product.badge)
                }
                Text(priceText(product.priceCents), style = typography.subtitle2, color = colors.brandForeground)
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                    Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.brandForeground)
                    Text(
                        "${(product.rating * 10).toInt() / 10.0} · ${product.reviews} reviews",
                        style = typography.caption1,
                        color = colors.neutralForeground2,
                    )
                }
                Row(verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                    ToggleButton(
                        checked = ((product.id + dynamic.colorPhase) % 2) == 0,
                        onClick = {},
                        modifier = Modifier.widthIn(max = 130.dp),
                    ) {
                        Text(if ((product.id + dynamic.chipPhase) % 2 == 0) product.category else "Featured", style = typography.caption1)
                    }
                    Button(onClick = {}, enabled = product.inStock, appearance = FluentButtonAppearance.Primary) { Text("Add") }
                }
            }
        }
    }
}

@Composable
internal fun MessagesBenchmark(state: BenchmarkPageState) {
    val conversations = state.dataset.conversations
    val bubbles = state.dataset.bubbles
    val colors = FluentTheme.colors
    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(0.42f).fillMaxSize(),
            state = state.conversationState,
        ) {
            item(key = "messages-header", contentType = "header") {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("Inbox", style = FluentTheme.typography.subtitle2)
                    Text(
                        "${conversations.size} conversations",
                        style = FluentTheme.typography.caption1,
                        color = colors.neutralForeground3,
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
        Box(Modifier.size(1.dp).fillMaxSize().background(colors.neutralStroke2)) {}
        LazyColumn(
            modifier = Modifier.weight(0.58f).fillMaxSize(),
            state = state.bubbleState,
            verticalArrangement = VerticalArrangement.spacedBy(4.dp),
        ) {
            item(key = "bubbles-header", contentType = "header") {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("Selected thread", style = FluentTheme.typography.subtitle2)
                    Text(
                        "${bubbles.size} messages · update ${state.dynamic.textPhase}",
                        style = FluentTheme.typography.caption1,
                        color = colors.neutralForeground3,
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
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    Row(
        Modifier.fillMaxWidth()
            .background(if (conversation.pinned) colors.neutralBackground3 else colors.neutralBackground1)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(6.dp),
    ) {
        FluentBenchmarkAvatar((conversation.avatarIndex + dynamic.imagePhase) % BenchmarkImages.COUNT, 32.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Center) {
                Text(
                    conversation.name,
                    modifier = Modifier.weight(1f),
                    style = typography.body1Strong,
                    maxLines = 1,
                )
                if (conversation.pinned) {
                    Icon(Icons.Star, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.brandForeground)
                }
            }
            Text(
                conversation.preview,
                style = typography.caption1,
                color = colors.neutralForeground2,
                maxLines = 1,
            )
            Text(
                conversation.timestamp,
                style = typography.caption1,
                color = colors.neutralForeground3,
                maxLines = 1,
            )
        }
        if (conversation.unread > 0) {
            CounterBadge(count = conversation.unread, max = 99)
        }
    }
    Divider()
}

@Composable
private fun MessageBubbleRow(bubble: MessageBubble, state: BenchmarkPageState) {
    FluentCardProbe(state.counters)
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val dynamic = state.dynamic
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = if (bubble.fromMe) HorizontalArrangement.End else HorizontalArrangement.Start,
        verticalAlignment = Alignment.Center,
    ) {
        if (!bubble.fromMe) {
            FluentBenchmarkAvatar(bubble.id + dynamic.imagePhase, 22.dp)
            Spacer(Modifier.size(3.dp))
        }
        Box(
            Modifier.widthIn(max = 164.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (bubble.fromMe) colors.brandBackground else colors.neutralBackground3)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Column {
                Text(
                    bubble.text,
                    style = typography.caption1,
                    color = if (bubble.fromMe) colors.onBrand else colors.neutralForeground1,
                    maxLines = 4,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Center,
                ) {
                    Text(bubble.timestamp, style = typography.caption1, color = colors.neutralForeground3)
                    if (bubble.attachment) {
                        Icon(Icons.Add, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.neutralForeground3)
                    }
                    if (bubble.fromMe) {
                        Text(
                            if (bubble.read) "read ${dynamic.counter % 10}" else "sent",
                            style = typography.caption1,
                            color = colors.neutralForeground3,
                        )
                    }
                }
            }
        }
    }
}
