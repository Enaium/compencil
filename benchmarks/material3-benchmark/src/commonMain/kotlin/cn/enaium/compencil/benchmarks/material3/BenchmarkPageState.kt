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

import cn.enaium.compencil.foundation.LazyGridState
import cn.enaium.compencil.foundation.LazyListState
import cn.enaium.compencil.foundation.ScrollState
import cn.enaium.compencil.runtime.Stable

/** Real composition counters observed by SideEffect probes inside benchmark pages. */
@Stable
class BenchmarkCompositionCounters {
    var pageCompositions: Long = 0L
    var itemCompositions: Long = 0L
}

/** All retained scroll, data, and composition state for one active benchmark page. */
@Stable
class BenchmarkPageState(
    val page: BenchmarkPage,
    val dataset: BenchmarkDataset,
    val dynamic: DynamicWorkloadState,
    val workload: WorkloadConfig,
    val counters: BenchmarkCompositionCounters,
    val productColumns: Int? = null,
    val imageHeavy: Boolean = false,
    val darkTheme: Boolean = false,
) {
    val dashboardState = LazyListState()
    val feedState = LazyListState()
    val productListState = LazyListState()
    val productGridState = LazyGridState()
    val conversationState = LazyListState()
    val bubbleState = LazyListState()
    val settingsState = LazyListState()
    val componentsScroll = ScrollState()
    val nestedOuterScroll = ScrollState()
    val nestedHorizontalState = LazyListState()
    val nestedInnerListState = LazyListState()
    val nestedGridState = LazyGridState()
    val nestedVerticalInnerScroll = ScrollState()
    val extremeState = LazyListState()
    val overlaysGridState = LazyGridState()

    val scrollTarget: BenchmarkScrollTarget by lazy {
        when (page) {
            BenchmarkPage.DASHBOARD -> LazyListScrollTarget(dashboardState)
            BenchmarkPage.SOCIAL_FEED -> LazyListScrollTarget(feedState)
            BenchmarkPage.PRODUCT_CATALOG -> if (productColumns != null) {
                LazyGridScrollTarget(productGridState)
            } else {
                LazyListScrollTarget(productListState)
            }

            BenchmarkPage.MESSAGES -> CompositeScrollTarget(
                primary = LazyListScrollTarget(conversationState),
                secondaries = listOf(LazyListScrollTarget(bubbleState) to 1f),
            )

            BenchmarkPage.SETTINGS -> LazyListScrollTarget(settingsState)
            BenchmarkPage.COMPONENTS -> ScrollStateTarget(componentsScroll)
            BenchmarkPage.NESTED_SCROLL -> CompositeScrollTarget(
                primary = ScrollStateTarget(nestedOuterScroll),
                secondaries = listOf(LazyListScrollTarget(nestedHorizontalState) to 0.65f),
            )

            BenchmarkPage.EXTREME_STRESS -> LazyListScrollTarget(extremeState)
            BenchmarkPage.OVERLAYS -> LazyGridScrollTarget(overlaysGridState)
        }
    }
}
