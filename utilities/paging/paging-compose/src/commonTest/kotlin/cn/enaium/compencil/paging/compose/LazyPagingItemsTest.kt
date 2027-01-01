/*
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.paging.compose

import cn.enaium.compencil.paging.ItemSnapshotList
import cn.enaium.compencil.paging.Pager
import cn.enaium.compencil.paging.PagingConfig
import cn.enaium.compencil.paging.PagingData
import cn.enaium.compencil.paging.PagingSource
import cn.enaium.compencil.paging.PagingState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class LazyPagingItemsTest {

    @Test
    fun presentsStaticPagingDataWithoutAComposition() = runTest {
        val items = LazyPagingItems(flowOf(PagingData.from(listOf(10, 20, 30, 40, 50))))

        items.collectPagingData()

        assertEquals(5, items.itemCount)
        assertEquals(10, items.peek(0))
        assertEquals(50, items.get(4))
    }


    @Test
    fun presenterEventsDrainOnTheFrameDispatcher() = runTest {
        val dispatcher = FrameUiDispatcher()
        val items = LazyPagingItems(flowOf(PagingData.from(listOf(1, 2, 3))), dispatcher)
        val collection = launch { items.collectPagingData() }
        repeat(4) {
            runCurrent()
            dispatcher.drain()
        }

        assertEquals(3, items.itemCount)
        assertEquals(2, items.peek(1))
        collection.cancel()
    }

    @Test
    fun placeholderIndexesStayAlignedWhilePagingLoads() = runTest {
        val pager = Pager(
            PagingConfig(
                pageSize = 20,
                initialLoadSize = 40,
                prefetchDistance = 10,
                enablePlaceholders = true,
            ),
            pagingSourceFactory = { OffsetPagingSource() },
        )
        val items = LazyPagingItems(pager.flow)
        val collection = launch { items.collectPagingData() }
        runCurrent()
        assertEquals(500, items.itemCount)

        items[71]
        runCurrent()
        advanceUntilIdle()

        assertEquals(500, items.itemCount)
        assertEquals(72, items.peek(71))
        collection.cancel()
    }

    @Test
    fun exposesPlaceholderKeysForLazyItems() = runTest {
        val items = LazyPagingItems(flowOf(PagingData.from(listOf(10, 20, 30))))

        items.collectPagingData()

        assertEquals(10, items.itemKey<Int> { it }(0))
        assertEquals("number", items.itemContentType<Int> { "number" }(1))
    }

    @Test
    fun itemSnapshotListExtensionsHandlePlaceholders() {
        val snapshot = ItemSnapshotList(2, 1, listOf(10, 20))
        assertEquals(10, snapshot.itemKey<Int> { it }(2))
        assertEquals("number", snapshot.itemContentType<Int> { "number" }(3))
        assertNotEquals(snapshot.itemKey<Int>()(0), snapshot.itemKey<Int>()(1))
        assertEquals(PagingPlaceholderContentType, snapshot.itemContentType<Int> { "number" }(0))
        assertEquals(null, snapshot.itemContentType<Int>()(2))
    }

    private class OffsetPagingSource : PagingSource<Int, Int>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> {
            val start = when (params) {
                is LoadParams.Refresh -> params.key ?: 0
                is LoadParams.Append -> params.key
                is LoadParams.Prepend -> (params.key - params.loadSize + 1).coerceAtLeast(0)
            }
            val end = when (params) {
                is LoadParams.Prepend -> (params.key + 1).coerceAtMost(500)
                else -> (start + params.loadSize).coerceAtMost(500)
            }
            return LoadResult.Page(
                data = (start until end).map { it + 1 },
                prevKey = if (start == 0) null else start - 1,
                nextKey = if (end == 500) null else end,
                itemsBefore = start,
                itemsAfter = 500 - end,
            )
        }

        override fun getRefreshKey(state: PagingState<Int, Int>): Int? {
            val offset = if (state.config.enablePlaceholders) {
                0
            } else {
                state.pages.firstOrNull()?.itemsBefore ?: 0
            }
            return state.anchorPosition?.plus(offset)?.minus(state.config.initialLoadSize / 2)
                ?.coerceAtLeast(0)
        }
    }
}
