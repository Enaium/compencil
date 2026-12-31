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

import cn.enaium.compencil.graphics.ImageBitmap

/** Data volumes defined by the benchmark reference. */
object BenchmarkCounts {
    const val FEED_ITEMS = 10_000
    const val PRODUCT_ITEMS = 5_000
    const val CONVERSATIONS = 5_000
    const val MESSAGE_BUBBLES = 2_000
    const val SETTINGS_TOGGLES = 300
    const val SETTINGS_RADIOS = 50
    const val SETTINGS_SLIDERS = 50
    const val SETTINGS_SEGMENTED = 50
    const val SETTINGS_LIST_ITEMS = 500
    const val SETTINGS_DROPDOWNS = 50
    const val SETTINGS_CHIP_ROWS = 50
    const val SETTINGS_CHIPS_PER_ROW = 4
    const val DASHBOARD_STAT_CARDS = 100
    const val DASHBOARD_CHARTS = 20
    const val DASHBOARD_PROGRESS = 100
    const val DASHBOARD_ACTIVITIES = 500
    const val COMPONENT_GROUPS = 10
    const val NESTED_HORIZONTAL_ITEMS = 40
    const val NESTED_INNER_COLUMN_ITEMS = 60
    const val NESTED_LAZY_ITEMS = 120
    const val NESTED_GRID_ITEMS = 80
    const val OVERLAY_ITEMS = 1_000
    const val OVERLAY_MENU_ITEMS = 4
    const val OVERLAY_DIALOGS = 3
}

enum class FeedKind { TEXT, IMAGE, GALLERY, POLL }

data class FeedItem(
    val id: Int,
    val author: String,
    val handle: String,
    val timestamp: String,
    val title: String,
    val body: String,
    val hashtags: List<String>,
    val kind: FeedKind,
    val avatarIndex: Int,
    val imageIndex: Int,
    val secondImageIndex: Int,
    val likes: Int,
    val comments: Int,
    val shares: Int,
    val bookmarked: Boolean,
)

data class Product(
    val id: Int,
    val title: String,
    val category: String,
    val priceCents: Int,
    val rating: Float,
    val reviews: Int,
    val imageIndex: Int,
    val badge: String,
    val inStock: Boolean,
)

data class Conversation(
    val id: Int,
    val name: String,
    val preview: String,
    val timestamp: String,
    val unread: Int,
    val avatarIndex: Int,
    val pinned: Boolean,
    val muted: Boolean,
)

data class MessageBubble(
    val id: Int,
    val fromMe: Boolean,
    val text: String,
    val timestamp: String,
    val attachment: Boolean,
    val read: Boolean,
)

data class DashboardStat(
    val id: Int,
    val label: String,
    val value: String,
    val delta: String,
    val accentIndex: Int,
)

data class DashboardChart(
    val id: Int,
    val title: String,
    val mode: Int,
    val seed: Int,
)

data class DashboardProgress(
    val id: Int,
    val label: String,
    val progress: Float,
)

data class DashboardActivity(
    val id: Int,
    val title: String,
    val subtitle: String,
    val avatarIndex: Int,
    val accentIndex: Int,
)

enum class SettingKind {
    HEADER,
    SWITCH,
    CHECKBOX,
    RADIO,
    SLIDER,
    SEGMENTED,
    LIST_ITEM,
    DROPDOWN,
    CHIPS,
}

data class SettingRow(
    val key: String,
    val kind: SettingKind,
    val title: String,
    val subtitle: String = "",
    val index: Int = 0,
    val value: Float = 0f,
    val selected: Boolean = false,
    val labels: List<String> = emptyList(),
)

/**
 * Fixed-seed dataset shared by the benchmark pages.
 *
 * Expensive lists are generated lazily and exactly once per dataset so page
 * composition never creates benchmark data inside a composable.
 */
class BenchmarkDataset(val seed: Long) {
    private val feedRng = BenchmarkRandom(seed xor 0x10L)
    private val productRng = BenchmarkRandom(seed xor 0x20L)
    private val messageRng = BenchmarkRandom(seed xor 0x30L)
    private val settingsRng = BenchmarkRandom(seed xor 0x40L)
    private val dashboardRng = BenchmarkRandom(seed xor 0x50L)

    val feed: List<FeedItem> by lazy {
        List(BenchmarkCounts.FEED_ITEMS) { index ->
            val author = NAMES[feedRng.nextInt(NAMES.size)]
            val kind = when (feedRng.nextInt(100)) {
                in 0 until 35 -> FeedKind.TEXT
                in 35 until 70 -> FeedKind.IMAGE
                in 70 until 88 -> FeedKind.GALLERY
                else -> FeedKind.POLL
            }
            val hashtagCount = 1 + feedRng.nextInt(3)
            val hashtags = List(hashtagCount) { "#" + TOPICS[feedRng.nextInt(TOPICS.size)] }
            val bodyWords = 10 + feedRng.nextInt(44)
            FeedItem(
                id = index,
                author = author,
                handle = "@${author.lowercase()}_${index % 97}",
                timestamp = "${1 + feedRng.nextInt(59)}m",
                title = TOPIC_PHRASES[feedRng.nextInt(TOPIC_PHRASES.size)] + " #${index + 1}",
                body = sentence(feedRng, bodyWords),
                hashtags = hashtags,
                kind = kind,
                avatarIndex = feedRng.nextInt(BenchmarkImages.COUNT),
                imageIndex = feedRng.nextInt(BenchmarkImages.COUNT),
                secondImageIndex = feedRng.nextInt(BenchmarkImages.COUNT),
                likes = 10 + feedRng.nextInt(99_000),
                comments = feedRng.nextInt(3_000),
                shares = feedRng.nextInt(1_500),
                bookmarked = feedRng.nextInt(5) == 0,
            )
        }
    }

    val products: List<Product> by lazy {
        List(BenchmarkCounts.PRODUCT_ITEMS) { index ->
            val category = CATEGORIES[productRng.nextInt(CATEGORIES.size)]
            Product(
                id = index,
                title = "${ADJECTIVES[productRng.nextInt(ADJECTIVES.size)]} $category ${index + 1}",
                category = category,
                priceCents = 499 + productRng.nextInt(49_900),
                rating = 3.2f + productRng.nextInt(18) / 10f,
                reviews = productRng.nextInt(12_000),
                imageIndex = productRng.nextInt(BenchmarkImages.COUNT),
                badge = BADGES[productRng.nextInt(BADGES.size)],
                inStock = productRng.nextInt(10) != 0,
            )
        }
    }

    val conversations: List<Conversation> by lazy {
        List(BenchmarkCounts.CONVERSATIONS) { index ->
            val name = NAMES[messageRng.nextInt(NAMES.size)]
            Conversation(
                id = index,
                name = "$name ${index % 100}",
                preview = sentence(messageRng, 6 + messageRng.nextInt(14)),
                timestamp = "${1 + messageRng.nextInt(23)}:${messageRng.nextInt(60).toString().padStart(2, '0')}",
                unread = if (messageRng.nextInt(4) == 0) 1 + messageRng.nextInt(99) else 0,
                avatarIndex = messageRng.nextInt(BenchmarkImages.COUNT),
                pinned = messageRng.nextInt(16) == 0,
                muted = messageRng.nextInt(9) == 0,
            )
        }
    }

    val bubbles: List<MessageBubble> by lazy {
        List(BenchmarkCounts.MESSAGE_BUBBLES) { index ->
            MessageBubble(
                id = index,
                fromMe = messageRng.nextInt(2) == 0,
                text = sentence(messageRng, 4 + messageRng.nextInt(24)),
                timestamp = "${9 + messageRng.nextInt(12)}:${messageRng.nextInt(60).toString().padStart(2, '0')}",
                attachment = messageRng.nextInt(7) == 0,
                read = messageRng.nextBoolean(),
            )
        }
    }

    val settingsRows: List<SettingRow> by lazy {
        buildList {
            add(SettingRow("settings-header-toggles", SettingKind.HEADER, "Switches and checkboxes"))
            repeat(BenchmarkCounts.SETTINGS_TOGGLES) { index ->
                add(
                    SettingRow(
                        key = "setting-toggle-$index",
                        kind = if (index % 2 == 0) SettingKind.SWITCH else SettingKind.CHECKBOX,
                        title = "${SETTING_LABELS[settingsRng.nextInt(SETTING_LABELS.size)]} ${index + 1}",
                        subtitle = "Synced with ${SETTING_GROUPS[settingsRng.nextInt(SETTING_GROUPS.size)]}",
                        index = index,
                        selected = settingsRng.nextInt(2) == 0,
                    ),
                )
            }
            add(SettingRow("settings-header-radio", SettingKind.HEADER, "Radio options"))
            repeat(BenchmarkCounts.SETTINGS_RADIOS) { index ->
                add(
                    SettingRow(
                        key = "setting-radio-$index",
                        kind = SettingKind.RADIO,
                        title = "${SETTING_GROUPS[settingsRng.nextInt(SETTING_GROUPS.size)]} mode ${index + 1}",
                        subtitle = "Choose one option",
                        index = index,
                        selected = index % 7 == 0,
                    ),
                )
            }
            add(SettingRow("settings-header-slider", SettingKind.HEADER, "Sliders"))
            repeat(BenchmarkCounts.SETTINGS_SLIDERS) { index ->
                add(
                    SettingRow(
                        key = "setting-slider-$index",
                        kind = SettingKind.SLIDER,
                        title = "${SETTING_LABELS[settingsRng.nextInt(SETTING_LABELS.size)]} level",
                        index = index,
                        value = settingsRng.nextFloat(),
                    ),
                )
            }
            add(SettingRow("settings-header-segmented", SettingKind.HEADER, "Segmented buttons"))
            repeat(BenchmarkCounts.SETTINGS_SEGMENTED) { index ->
                add(
                    SettingRow(
                        key = "setting-segmented-$index",
                        kind = SettingKind.SEGMENTED,
                        title = "Density ${index + 1}",
                        index = index,
                        selected = index % 3 == 0,
                    ),
                )
            }
            add(SettingRow("settings-header-list", SettingKind.HEADER, "List items"))
            repeat(BenchmarkCounts.SETTINGS_LIST_ITEMS) { index ->
                add(
                    SettingRow(
                        key = "setting-list-$index",
                        kind = SettingKind.LIST_ITEM,
                        title = "${SETTING_LABELS[settingsRng.nextInt(SETTING_LABELS.size)]} ${index + 1}",
                        subtitle = sentence(settingsRng, 5 + settingsRng.nextInt(8)),
                        index = index,
                        selected = settingsRng.nextInt(4) == 0,
                    ),
                )
            }
            add(SettingRow("settings-header-dropdown", SettingKind.HEADER, "Dropdown fields"))
            repeat(BenchmarkCounts.SETTINGS_DROPDOWNS) { index ->
                add(
                    SettingRow(
                        key = "setting-dropdown-$index",
                        kind = SettingKind.DROPDOWN,
                        title = "Option group ${index + 1}",
                        index = index,
                        labels = listOf("Default", "Compact", "Expanded"),
                    ),
                )
            }
            add(SettingRow("settings-header-chips", SettingKind.HEADER, "Filter chips"))
            repeat(BenchmarkCounts.SETTINGS_CHIP_ROWS) { row ->
                val labels = List(BenchmarkCounts.SETTINGS_CHIPS_PER_ROW) { chip ->
                    "${CHIP_LABELS[settingsRng.nextInt(CHIP_LABELS.size)]} ${row * 4 + chip + 1}"
                }
                add(
                    SettingRow(
                        key = "setting-chips-$row",
                        kind = SettingKind.CHIPS,
                        title = "",
                        index = row,
                        labels = labels,
                    ),
                )
            }
        }
    }

    val dashboardStats: List<DashboardStat> by lazy {
        List(BenchmarkCounts.DASHBOARD_STAT_CARDS) { index ->
            DashboardStat(
                id = index,
                label = METRICS[index % METRICS.size] + " ${index + 1}",
                value = formatNumber(10_000 + dashboardRng.nextInt(9_000_000)),
                delta = (if (dashboardRng.nextBoolean()) "+" else "-") + (1 + dashboardRng.nextInt(29)) + "%",
                accentIndex = index % 5,
            )
        }
    }

    val dashboardCharts: List<DashboardChart> by lazy {
        List(BenchmarkCounts.DASHBOARD_CHARTS) { index ->
            DashboardChart(
                id = index,
                title = CHART_TITLES[index % CHART_TITLES.size] + " ${index + 1}",
                mode = index % 2,
                seed = dashboardRng.nextInt(100_000),
            )
        }
    }

    val dashboardProgress: List<DashboardProgress> by lazy {
        List(BenchmarkCounts.DASHBOARD_PROGRESS) { index ->
            DashboardProgress(
                id = index,
                label = TASK_LABELS[index % TASK_LABELS.size] + " ${index + 1}",
                progress = (index % 100) / 100f,
            )
        }
    }

    val dashboardActivities: List<DashboardActivity> by lazy {
        List(BenchmarkCounts.DASHBOARD_ACTIVITIES) { index ->
            DashboardActivity(
                id = index,
                title = ACTIVITY_TITLES[index % ACTIVITY_TITLES.size] + " #${index + 1}",
                subtitle = sentence(dashboardRng, 5 + dashboardRng.nextInt(9)),
                avatarIndex = dashboardRng.nextInt(BenchmarkImages.COUNT),
                accentIndex = index % 5,
            )
        }
    }

    fun itemCount(page: BenchmarkPage): Int = when (page) {
        BenchmarkPage.DASHBOARD -> BenchmarkCounts.DASHBOARD_STAT_CARDS +
            BenchmarkCounts.DASHBOARD_CHARTS +
            BenchmarkCounts.DASHBOARD_PROGRESS +
            BenchmarkCounts.DASHBOARD_ACTIVITIES

        BenchmarkPage.SOCIAL_FEED -> BenchmarkCounts.FEED_ITEMS
        BenchmarkPage.PRODUCT_CATALOG -> BenchmarkCounts.PRODUCT_ITEMS
        BenchmarkPage.MESSAGES -> BenchmarkCounts.CONVERSATIONS + BenchmarkCounts.MESSAGE_BUBBLES
        BenchmarkPage.SETTINGS -> settingsRows.size
        BenchmarkPage.COMPONENTS -> BenchmarkCounts.COMPONENT_GROUPS
        BenchmarkPage.NESTED_SCROLL -> BenchmarkCounts.NESTED_HORIZONTAL_ITEMS +
            BenchmarkCounts.NESTED_INNER_COLUMN_ITEMS +
            BenchmarkCounts.NESTED_LAZY_ITEMS +
            BenchmarkCounts.NESTED_GRID_ITEMS

        BenchmarkPage.EXTREME_STRESS -> BenchmarkCounts.FEED_ITEMS
        BenchmarkPage.OVERLAYS -> BenchmarkCounts.OVERLAY_ITEMS + BenchmarkCounts.OVERLAY_DIALOGS
    }
}

/** Cached image bitmaps shared by every page. */
object BenchmarkImages {
    const val COUNT = 16

    val bitmaps: List<ImageBitmap> by lazy {
        List(COUNT) { createBitmap(it) }
    }

    fun image(index: Int): ImageBitmap {
        val normalized = ((index % COUNT) + COUNT) % COUNT
        return bitmaps[normalized]
    }

    private fun createBitmap(index: Int): ImageBitmap {
        val size = 32
        val base = IMAGE_COLORS[index % IMAGE_COLORS.size]
        val accent = IMAGE_COLORS[(index * 7 + 3) % IMAGE_COLORS.size]
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val t = ((x + y + index * 5) % 32) / 31f
                val r = (((base shr 16) and 0xFF) * (1f - t) + ((accent shr 16) and 0xFF) * t).toInt()
                val g = (((base shr 8) and 0xFF) * (1f - t) + ((accent shr 8) and 0xFF) * t).toInt()
                val b = ((base and 0xFF) * (1f - t) + (accent and 0xFF) * t).toInt()
                val checker = if (((x / 4 + y / 4 + index) and 1) == 0) 1f else 0.86f
                pixels[y * size + x] = (0xFF shl 24) or
                    ((r * checker).toInt() shl 16) or
                    ((g * checker).toInt() shl 8) or
                    (b * checker).toInt()
            }
        }
        return ImageBitmap(size, size, pixels)
    }

    private val IMAGE_COLORS = intArrayOf(
        0xFF6750A4.toInt(),
        0xFF7D5260.toInt(),
        0xFF006A6A.toInt(),
        0xFF0061A4.toInt(),
        0xFF7A5900.toInt(),
        0xFF8F4C38.toInt(),
        0xFF386A20.toInt(),
        0xFF4A5C92.toInt(),
    )
}

private fun sentence(random: BenchmarkRandom, words: Int): String = buildString {
    repeat(words) { index ->
        if (index > 0) append(' ')
        val word = WORDS[random.nextInt(WORDS.size)]
        if (index == 0) {
            append(word.replaceFirstChar { it.uppercase() })
        } else {
            append(word)
        }
    }
    append('.')
}

private fun formatNumber(value: Int): String {
    if (value < 1_000) return value.toString()
    if (value < 1_000_000) return "${value / 1_000}.${(value % 1_000) / 100}K"
    return "${value / 1_000_000}.${(value % 1_000_000) / 100_000}M"
}

private val NAMES = arrayOf(
    "Avery", "Blake", "Casey", "Drew", "Emery", "Finley", "Harper", "Indigo",
    "Jordan", "Kai", "Logan", "Morgan", "Nova", "Oakley", "Parker", "Quinn",
    "Riley", "Sage", "Taylor", "Umber", "Vesper", "Wren", "Xen", "Yuki",
)

private val TOPICS = arrayOf(
    "material", "compose", "runtime", "geometry", "text", "vector", "layout", "motion",
    "graphics", "adaptive", "design", "systems", "testing", "crossplatform",
)

private val TOPIC_PHRASES = arrayOf(
    "A calmer layout system",
    "Why frame pacing matters",
    "Building adaptive surfaces",
    "Notes on retained trees",
    "Measuring input latency",
    "Smooth nested scrolling",
    "Composable state, carefully",
    "Text shaping in practice",
    "Shape and elevation details",
    "Testing rendering paths",
)

private val WORDS = arrayOf(
    "adaptive", "layout", "frame", "state", "render", "vector", "text", "motion",
    "surface", "elevation", "content", "scroll", "measure", "place", "animate",
    "compose", "snapshot", "material", "color", "shape", "clip", "image", "font",
    "density", "window", "pointer", "focus", "semantics", "cache", "reuse",
)

private val CATEGORIES = arrayOf(
    "Headphones", "Backpacks", "Sneakers", "Keyboards", "Lamps", "Mugs", "Monitors", "Jackets",
)

private val ADJECTIVES = arrayOf(
    "Compact", "Studio", "Everyday", "Premium", "Lightweight", "Classic", "Modular", "Outdoor",
)

private val BADGES = arrayOf("New", "Sale", "Limited", "Popular", "Eco")

private val SETTING_LABELS = arrayOf(
    "Sync preferences", "Smart suggestions", "Offline cache", "Background refresh",
    "Usage analytics", "Auto play", "Compact rows", "High contrast", "Quiet hours",
    "Data saver", "Haptic feedback", "Experimental layout",
)

private val SETTING_GROUPS = arrayOf("Display", "Network", "Privacy", "Storage", "Accessibility", "Account")

private val CHIP_LABELS = arrayOf("Design", "Motion", "Text", "Images", "Grid", "Lists", "A11y", "Input")

private val METRICS = arrayOf("Revenue", "Orders", "Active users", "Conversion", "Retention")

private val CHART_TITLES = arrayOf("Weekly trend", "Channel mix", "Hourly traffic", "Cohort growth")

private val TASK_LABELS = arrayOf("Indexing", "Uploading", "Syncing", "Shaping", "Rasterizing")

private val ACTIVITY_TITLES = arrayOf(
    "New order received", "Report exported", "Member joined", "Payment settled", "Review posted",
)
