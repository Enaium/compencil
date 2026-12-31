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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BenchmarkDatasetTest {
    @Test
    fun fixedSeedProducesStableDataAndCounts() {
        val first = BenchmarkDataset(1001L)
        val second = BenchmarkDataset(1001L)
        val different = BenchmarkDataset(1002L)

        assertEquals(BenchmarkCounts.FEED_ITEMS, first.feed.size)
        assertEquals(BenchmarkCounts.PRODUCT_ITEMS, first.products.size)
        assertEquals(BenchmarkCounts.CONVERSATIONS, first.conversations.size)
        assertEquals(BenchmarkCounts.MESSAGE_BUBBLES, first.bubbles.size)
        assertEquals(BenchmarkCounts.DASHBOARD_STAT_CARDS, first.dashboardStats.size)
        assertEquals(BenchmarkCounts.DASHBOARD_CHARTS, first.dashboardCharts.size)
        assertEquals(BenchmarkCounts.DASHBOARD_PROGRESS, first.dashboardProgress.size)
        assertEquals(BenchmarkCounts.DASHBOARD_ACTIVITIES, first.dashboardActivities.size)

        assertEquals(first.feed.first(), second.feed.first())
        assertEquals(first.feed.last(), second.feed.last())
        assertEquals(first.products[123], second.products[123])
        assertEquals(first.conversations.last(), second.conversations.last())
        assertEquals(first.bubbles[50], second.bubbles[50])
        assertEquals(first.settingsRows[200], second.settingsRows[200])
        assertNotEquals(first.feed.first(), different.feed.first())
        assertNotEquals(first.products[123], different.products[123])

        assertEquals(BenchmarkCounts.FEED_ITEMS, first.itemCount(BenchmarkPage.SOCIAL_FEED))
        assertEquals(BenchmarkCounts.PRODUCT_ITEMS, first.itemCount(BenchmarkPage.PRODUCT_CATALOG))
        assertEquals(
            BenchmarkCounts.CONVERSATIONS + BenchmarkCounts.MESSAGE_BUBBLES,
            first.itemCount(BenchmarkPage.MESSAGES),
        )
        assertTrue(first.feed.zipWithNext().all { (a, b) -> a.id + 1 == b.id })
        assertTrue(first.feed.any { it.kind == FeedKind.IMAGE })
        assertTrue(first.feed.any { it.kind == FeedKind.POLL })
        assertTrue(first.feed.map { it.body }.distinct().size > 9_000)
    }

    @Test
    fun settingsRowsMatchConfiguredComponentCounts() {
        val rows = BenchmarkDataset(7L).settingsRows
        assertEquals(BenchmarkCounts.SETTINGS_TOGGLES, rows.count {
            it.kind == SettingKind.SWITCH || it.kind == SettingKind.CHECKBOX
        })
        assertEquals(BenchmarkCounts.SETTINGS_RADIOS, rows.count { it.kind == SettingKind.RADIO })
        assertEquals(BenchmarkCounts.SETTINGS_SLIDERS, rows.count { it.kind == SettingKind.SLIDER })
        assertEquals(BenchmarkCounts.SETTINGS_SEGMENTED, rows.count { it.kind == SettingKind.SEGMENTED })
        assertEquals(BenchmarkCounts.SETTINGS_LIST_ITEMS, rows.count { it.kind == SettingKind.LIST_ITEM })
        assertEquals(BenchmarkCounts.SETTINGS_DROPDOWNS, rows.count { it.kind == SettingKind.DROPDOWN })
        assertEquals(
            BenchmarkCounts.SETTINGS_CHIP_ROWS * BenchmarkCounts.SETTINGS_CHIPS_PER_ROW,
            rows.filter { it.kind == SettingKind.CHIPS }.sumOf { it.labels.size },
        )
        assertEquals(rows.size, rows.map { it.key }.distinct().size)
    }

    @Test
    fun imageCacheIsSharedAndBounded() {
        assertSame(BenchmarkImages.image(0), BenchmarkImages.image(BenchmarkImages.COUNT))
        assertSame(BenchmarkImages.image(15), BenchmarkImages.image(-1))
        assertEquals(BenchmarkImages.COUNT, BenchmarkImages.bitmaps.size)
        assertEquals(32, BenchmarkImages.image(3).width)
        assertEquals(32, BenchmarkImages.image(3).height)
    }

    @Test
    fun builtInScenariosCoverTheDocumentedTable() {
        assertEquals(13, BenchmarkScenarios.all.size)
        assertEquals((1..13).map { "SC-" + it.toString().padStart(3, '0') }, BenchmarkScenarios.all.map { it.id })
        val ids = BenchmarkScenarios.all.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertEquals(300, BenchmarkScenarios.require("SC-001").durationSeconds)
        assertEquals(600, BenchmarkScenarios.require("SC-004").durationSeconds)
        assertEquals(3600, BenchmarkScenarios.require("SC-011").durationSeconds)
        assertEquals(86_400, BenchmarkScenarios.require("SC-012").durationSeconds)
        assertEquals(WorkloadLevel.L4, BenchmarkScenarios.require("SC-010").workloadLevel)
        assertEquals(BenchmarkPage.entries.toList(), BenchmarkScenarios.require("SC-012").pages)
        assertEquals(listOf(BenchmarkPage.OVERLAYS), BenchmarkScenarios.require("SC-013").pages)
        assertTrue(BenchmarkScenarios.all.all { it.seed > 0L })
    }
}
