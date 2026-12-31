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

/** The Material 3 stress pages described by the benchmark reference. */
enum class BenchmarkPage(val title: String) {
    DASHBOARD("Dashboard"),
    SOCIAL_FEED("Social Feed"),
    PRODUCT_CATALOG("Product Catalog"),
    MESSAGES("Messages"),
    SETTINGS("Settings"),
    COMPONENTS("Components"),
    NESTED_SCROLL("Nested Scroll"),
    EXTREME_STRESS("Extreme Stress"),
    OVERLAYS("Overlays"),
}

/** Dynamic workload levels L0 through L4. */
enum class WorkloadLevel(
    val level: Int,
    val animatedComponents: Int,
    val updateScale: Int,
) {
    L0(level = 0, animatedComponents = 0, updateScale = 0),
    L1(level = 1, animatedComponents = 50, updateScale = 1),
    L2(level = 2, animatedComponents = 200, updateScale = 2),
    L3(level = 3, animatedComponents = 500, updateScale = 3),
    L4(level = 4, animatedComponents = 1000, updateScale = 4);

    companion object {
        fun parse(value: String): WorkloadLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.level.toString() == value }
                ?: error("Unknown workload level: $value")
    }
}

/**
 * One automated benchmark scenario.
 *
 * [pages] contains one page for single-page runs or all pages for long-running
 * and soak scenarios that periodically switch pages.
 */
data class BenchmarkScenario(
    val id: String,
    val name: String,
    val pages: List<BenchmarkPage>,
    val durationSeconds: Int,
    val scrollMode: AutoScrollMode,
    val minSpeedPxPerSecond: Float,
    val maxSpeedPxPerSecond: Float,
    val workloadLevel: WorkloadLevel,
    val seed: Long,
    val edgePauseMs: Long = 300L,
    val repeat: Boolean = true,
    val productColumns: Int? = null,
    val imageHeavy: Boolean = false,
) {
    val page: BenchmarkPage get() = pages.first()
    val cyclesPages: Boolean get() = pages.size > 1

    fun scrollConfig(seedOffset: Int = 0): AutoScrollConfig = AutoScrollConfig(
        mode = scrollMode,
        minSpeedPxPerSecond = minSpeedPxPerSecond,
        maxSpeedPxPerSecond = maxSpeedPxPerSecond,
        edgePauseMs = edgePauseMs,
        repeat = repeat,
        randomSeed = seed + seedOffset,
    )

    init {
        require(id.isNotBlank()) { "Scenario id must not be blank" }
        require(pages.isNotEmpty()) { "Scenario must contain at least one page" }
        require(durationSeconds > 0) { "Scenario duration must be positive" }
        require(minSpeedPxPerSecond > 0f && maxSpeedPxPerSecond >= minSpeedPxPerSecond) {
            "Invalid scroll speed range: $minSpeedPxPerSecond..$maxSpeedPxPerSecond"
        }
        require(edgePauseMs >= 0L) { "edgePauseMs must be non-negative" }
        require(productColumns == null || productColumns in 1..6) { "productColumns must be in 1..6" }
    }
}

/** Built-in scenarios SC-001 through SC-013. */
object BenchmarkScenarios {
    val all: List<BenchmarkScenario> = listOf(
        BenchmarkScenario(
            id = "SC-001",
            name = "Basic Feed",
            pages = listOf(BenchmarkPage.SOCIAL_FEED),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 350f,
            workloadLevel = WorkloadLevel.L0,
            seed = 1001L,
        ),
        BenchmarkScenario(
            id = "SC-002",
            name = "Fast Feed",
            pages = listOf(BenchmarkPage.SOCIAL_FEED),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 1200f,
            maxSpeedPxPerSecond = 1200f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1002L,
            edgePauseMs = 150L,
        ),
        BenchmarkScenario(
            id = "SC-003",
            name = "Variable Feed",
            pages = listOf(BenchmarkPage.SOCIAL_FEED),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.VARIABLE_SPEED,
            minSpeedPxPerSecond = 200f,
            maxSpeedPxPerSecond = 1200f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1003L,
            edgePauseMs = 400L,
        ),
        BenchmarkScenario(
            id = "SC-004",
            name = "Feed Dynamic",
            pages = listOf(BenchmarkPage.SOCIAL_FEED),
            durationSeconds = 600,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 700f,
            workloadLevel = WorkloadLevel.L3,
            seed = 1004L,
        ),
        BenchmarkScenario(
            id = "SC-005",
            name = "Image Feed",
            pages = listOf(BenchmarkPage.SOCIAL_FEED),
            durationSeconds = 600,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 700f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1005L,
            imageHeavy = true,
        ),
        BenchmarkScenario(
            id = "SC-006",
            name = "Product Grid",
            pages = listOf(BenchmarkPage.PRODUCT_CATALOG),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 700f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1006L,
            productColumns = 2,
        ),
        BenchmarkScenario(
            id = "SC-007",
            name = "Messages",
            pages = listOf(BenchmarkPage.MESSAGES),
            durationSeconds = 600,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 700f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1007L,
        ),
        BenchmarkScenario(
            id = "SC-008",
            name = "Components",
            pages = listOf(BenchmarkPage.COMPONENTS),
            durationSeconds = 600,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 700f,
            workloadLevel = WorkloadLevel.L2,
            seed = 1008L,
        ),
        BenchmarkScenario(
            id = "SC-009",
            name = "Nested Scroll",
            pages = listOf(BenchmarkPage.NESTED_SCROLL),
            durationSeconds = 600,
            scrollMode = AutoScrollMode.FLING,
            minSpeedPxPerSecond = 300f,
            maxSpeedPxPerSecond = 1600f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1009L,
            edgePauseMs = 120L,
        ),
        BenchmarkScenario(
            id = "SC-010",
            name = "Extreme Stress",
            pages = listOf(BenchmarkPage.EXTREME_STRESS),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.STRESS,
            minSpeedPxPerSecond = 400f,
            maxSpeedPxPerSecond = 2000f,
            workloadLevel = WorkloadLevel.L4,
            seed = 1010L,
            edgePauseMs = 80L,
        ),
        BenchmarkScenario(
            id = "SC-011",
            name = "Long Running",
            pages = BenchmarkPage.entries.toList(),
            durationSeconds = 3600,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 350f,
            maxSpeedPxPerSecond = 350f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1011L,
        ),
        BenchmarkScenario(
            id = "SC-012",
            name = "Soak Test",
            pages = BenchmarkPage.entries.toList(),
            durationSeconds = 24 * 60 * 60,
            scrollMode = AutoScrollMode.RANDOM,
            minSpeedPxPerSecond = 150f,
            maxSpeedPxPerSecond = 2000f,
            workloadLevel = WorkloadLevel.L2,
            seed = 1012L,
        ),
        BenchmarkScenario(
            id = "SC-013",
            name = "Overlays",
            pages = listOf(BenchmarkPage.OVERLAYS),
            durationSeconds = 300,
            scrollMode = AutoScrollMode.PING_PONG,
            minSpeedPxPerSecond = 300f,
            maxSpeedPxPerSecond = 300f,
            workloadLevel = WorkloadLevel.L1,
            seed = 1013L,
        ),
    )

    private val byId: Map<String, BenchmarkScenario> = all.associateBy { it.id }

    fun find(id: String): BenchmarkScenario? = byId[id.uppercase()]

    fun require(id: String): BenchmarkScenario = find(id) ?: error("Unknown scenario: $id")

    /** A short, deterministic single-page scenario used by smoke tests. */
    fun smoke(
        page: BenchmarkPage,
        id: String = "SMOKE-${page.name}",
        workloadLevel: WorkloadLevel = WorkloadLevel.L1,
        productColumns: Int? = if (page == BenchmarkPage.PRODUCT_CATALOG) 2 else null,
    ): BenchmarkScenario = BenchmarkScenario(
        id = id,
        name = "Smoke ${page.title}",
        pages = listOf(page),
        durationSeconds = 1,
        scrollMode = AutoScrollMode.PING_PONG,
        minSpeedPxPerSecond = 350f,
        maxSpeedPxPerSecond = 350f,
        workloadLevel = workloadLevel,
        seed = 9000L + page.ordinal,
        productColumns = productColumns,
    )
}

/** Frame-time budget targets derived from the reference tables. */
object BenchmarkBudgets {
    fun frameBudgetMs(refreshRateHz: Double): Double = 1000.0 / refreshRateHz

    /** Returns null for L4, whose acceptance criterion is completing without crash. */
    fun p95BudgetMs(refreshRateHz: Double, level: WorkloadLevel): Double? = when (level) {
        WorkloadLevel.L0, WorkloadLevel.L1 -> frameBudgetMs(refreshRateHz)
        WorkloadLevel.L2 -> frameBudgetMs(refreshRateHz) * 1.25
        WorkloadLevel.L3 -> frameBudgetMs(refreshRateHz) * 1.5
        WorkloadLevel.L4 -> null
    }
}
