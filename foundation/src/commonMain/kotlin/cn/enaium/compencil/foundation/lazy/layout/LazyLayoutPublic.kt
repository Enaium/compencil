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

package cn.enaium.compencil.foundation.lazy.layout

import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Placeable
import cn.enaium.compencil.ui.Placement
import cn.enaium.compencil.ui.SubcomposeLayout

/** Prefetch scheduler type shared with the flattened foundation package. */
typealias LazyLayoutPrefetchState = cn.enaium.compencil.foundation.LazyLayoutPrefetchState

/** Remembers a lazy prefetch state from the flattened foundation package. */
@Composable
fun rememberLazyLayoutPrefetchState(maxPrefetchCount: Int = 2): LazyLayoutPrefetchState =
    cn.enaium.compencil.foundation.rememberLazyLayoutPrefetchState(maxPrefetchCount)

/** Scope exposed to a [LazyLayoutMeasurePolicy]. */
interface LazyLayoutMeasureScope : MeasureScope {
    /** Composes the item at [index] and returns its measurable children. */
    fun compose(index: Int): List<Measurable>

    /** Measures the item at [index] with [constraints]. */
    fun measure(index: Int, constraints: Constraints): List<Placeable> =
        compose(index).map { it.measure(constraints) }
}

/** Measurement policy for [LazyLayout]. */
fun interface LazyLayoutMeasurePolicy {
    fun measure(scope: LazyLayoutMeasureScope, constraints: Constraints): MeasureResult
}

/**
 * Public custom lazy-layout entry point backed by [LazyLayoutItemProvider].
 *
 * The layout composes items on demand during measurement and delegates all
 * placement and measurement decisions to [measurePolicy].
 */
@Composable
fun LazyLayout(
    itemProvider: () -> LazyLayoutItemProvider,
    modifier: Modifier = Modifier,
    prefetchState: LazyLayoutPrefetchState? = null,
    measurePolicy: LazyLayoutMeasurePolicy,
) {
    SubcomposeLayout(modifier) { constraints ->
        val provider = itemProvider()
        val subcomposeScope = this
        val scope = object : LazyLayoutMeasureScope {
            override val density: Density get() = subcomposeScope.density
            override val layoutDirection: LayoutDirection get() = subcomposeScope.layoutDirection
            override fun layout(width: Int, height: Int, placement: Placement): MeasureResult =
                subcomposeScope.layout(width, height, placement)

            override fun compose(index: Int): List<Measurable> {
                val itemCount = provider.itemCount
                require(index in 0 until itemCount) {
                    "Index $index is out of bounds for itemCount $itemCount"
                }
                val key = provider.getKey(index)
                return subcomposeScope.subcompose(key) {
                    provider.Item(index, key)
                }
            }
        }
        val result = measurePolicy.measure(scope, constraints)
        prefetchState?.let { prefetch ->
            for (index in prefetch.takeScheduled()) {
                if (index in 0 until provider.itemCount) scope.compose(index)
            }
        }
        result
    }
}
