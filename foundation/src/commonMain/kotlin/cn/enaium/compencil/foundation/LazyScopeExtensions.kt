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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.VerticalArrangement

/** Array and indexed item overloads for lazy item scopes. */
fun <T> LazyItemsScope.items(
    items: Array<T>,
    key: ((item: T) -> Any?)? = null,
    contentType: ((item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(item: T) -> Unit,
) {
    items(items.asList(), key, contentType, itemContent)
}

fun <T> LazyItemsScope.itemsIndexed(
    items: List<T>,
    key: ((index: Int, item: T) -> Any?)? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    items(
        count = items.size,
        key = key?.let { select -> { index -> select(index, items[index]) } },
        contentType = contentType?.let { select -> { index -> select(index, items[index]) } },
    ) { index -> itemContent(index, items[index]) }
}

fun <T> LazyItemsScope.itemsIndexed(
    items: Array<T>,
    key: ((index: Int, item: T) -> Any?)? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    itemsIndexed(items.asList(), key, contentType, itemContent)
}

/** Array and indexed item overloads for lazy grid scopes. */
private fun <T> gridSpan(
    span: LazyGridItemSpanScope.(T) -> GridItemSpan,
): LazyGridItemSpanScope.(T) -> GridItemSpan = { value -> span.invoke(this, value) }

fun <T> LazyGridScope.items(
    items: Array<T>,
    key: ((item: T) -> Any?)? = null,
    span: ((LazyGridItemSpanScope.(item: T) -> GridItemSpan))? = null,
    contentType: ((item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(item: T) -> Unit,
) {
    this.items(
        items = items.asList(),
        key = key,
        span = span?.let { gridSpan(it) },
        contentType = contentType,
        itemContent = itemContent,
    )
}

fun <T> LazyGridScope.itemsIndexed(
    items: List<T>,
    key: ((index: Int, item: T) -> Any?)? = null,
    span: ((LazyGridItemSpanScope.(index: Int, item: T) -> GridItemSpan))? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    this.items(
        count = items.size,
        key = key?.let { select -> { index -> select(index, items[index]) } },
        span = span?.let { select ->
            val adapted: LazyGridItemSpanScope.(Int) -> GridItemSpan = { index ->
                select.invoke(this, index, items[index])
            }
            adapted
        },
        contentType = contentType?.let { select -> { index -> select(index, items[index]) } },
    ) { index -> itemContent(index, items[index]) }
}

fun <T> LazyGridScope.itemsIndexed(
    items: Array<T>,
    key: ((index: Int, item: T) -> Any?)? = null,
    span: ((LazyGridItemSpanScope.(index: Int, item: T) -> GridItemSpan))? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
) {
    itemsIndexed(items.asList(), key, span, contentType, itemContent)
}

/** Default cache-window configuration for lazy lists. */
object LazyListDefaults {
    @Composable
    fun cacheWindow(state: LazyListState): LazyLayoutCacheWindow =
        cn.enaium.compencil.foundation.lazy.layout.LazyListDefaults.cacheWindow()
}

/** Default cache-window configuration for lazy grids. */
object LazyGridDefaults {
    @Composable
    fun cacheWindow(state: LazyGridState): LazyLayoutCacheWindow = DefaultLazyCacheWindow
}

/** Default cache-window configuration for lazy staggered grids. */
object LazyStaggeredGridDefaults {
    @Composable
    fun cacheWindow(state: LazyStaggeredGridState): LazyLayoutCacheWindow = DefaultLazyCacheWindow
}

/** Cross-axis lane sizing for staggered grids. */
sealed class StaggeredGridCells {
    data class Fixed(val count: Int) : StaggeredGridCells() {
        init {
            require(count > 0) { "count must be positive: $count" }
        }
    }

    data class Adaptive(val minSize: Dp) : StaggeredGridCells() {
        init {
            require(minSize.value > 0f) { "minSize must be positive: $minSize" }
        }
    }

    data class FixedSize(val size: Dp) : StaggeredGridCells() {
        init {
            require(size.value > 0f) { "size must be positive: $size" }
        }
    }
}

private fun StaggeredGridCells.toGridCells(): GridCells = when (this) {
    is StaggeredGridCells.Fixed -> GridCells.Fixed(count)
    is StaggeredGridCells.Adaptive -> GridCells.Adaptive(minSize)
    is StaggeredGridCells.FixedSize -> GridCells.FixedSize(size)
}

/** Staggered grid overload accepting [StaggeredGridCells]. */
@Composable
fun LazyVerticalStaggeredGrid(
    columns: StaggeredGridCells,
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: Insets = Insets.Zero,
    verticalItemSpacing: Dp = Dp.Zero,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyStaggeredGridScope.() -> Unit,
) = LazyVerticalStaggeredGrid(
    columns = columns.toGridCells(),
    modifier = modifier,
    state = state,
    contentPadding = contentPadding,
    verticalItemSpacing = verticalItemSpacing,
    horizontalArrangement = horizontalArrangement,
    userScrollEnabled = userScrollEnabled,
    cacheWindow = cacheWindow,
    reverseLayout = reverseLayout,
    content = content,
)

/** Staggered grid overload accepting [StaggeredGridCells]. */
@Composable
fun LazyHorizontalStaggeredGrid(
    rows: StaggeredGridCells,
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: Insets = Insets.Zero,
    horizontalItemSpacing: Dp = Dp.Zero,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    userScrollEnabled: Boolean = true,
    cacheWindow: LazyLayoutCacheWindow = DefaultLazyCacheWindow,
    reverseLayout: Boolean = false,
    content: LazyStaggeredGridScope.() -> Unit,
) = LazyHorizontalStaggeredGrid(
    rows = rows.toGridCells(),
    modifier = modifier,
    state = state,
    contentPadding = contentPadding,
    horizontalItemSpacing = horizontalItemSpacing,
    verticalArrangement = verticalArrangement,
    userScrollEnabled = userScrollEnabled,
    cacheWindow = cacheWindow,
    reverseLayout = reverseLayout,
    content = content,
)
