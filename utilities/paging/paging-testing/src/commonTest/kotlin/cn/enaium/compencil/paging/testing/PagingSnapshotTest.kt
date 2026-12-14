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

package cn.enaium.compencil.paging.testing

import cn.enaium.compencil.paging.Pager
import cn.enaium.compencil.paging.PagingConfig
import cn.enaium.compencil.paging.PagingData
import cn.enaium.compencil.paging.PagingSource
import cn.enaium.compencil.paging.PagingState
import cn.enaium.compencil.paging.filter
import cn.enaium.compencil.paging.flatMap
import cn.enaium.compencil.paging.insertFooterItem
import cn.enaium.compencil.paging.insertHeaderItem
import cn.enaium.compencil.paging.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PagingSnapshotTest {

    @Test
    fun snapshotLoadsAppendedPages() = runTest {
        val factory = (1..40).toList().asPagingSourceFactory()
        val pager = Pager(
            PagingConfig(pageSize = 5, initialLoadSize = 10, prefetchDistance = 2),
            pagingSourceFactory = { factory() },
        )

        val snapshot = pager.flow.asSnapshot {
            scrollTo(11)
        }

        assertEquals((1..15).toList(), snapshot)
    }

    @Test
    fun snapshotAppliesPagingDataTransforms() = runTest {
        val snapshot = flowOf(PagingData.from((1..10).toList()))
            .map { data: PagingData<Int> ->
                data.map { value: Int -> value * 10 }.filter { value: Int -> value % 20 == 0 }
            }
            .asSnapshot()

        assertEquals(listOf(20, 40, 60, 80, 100), snapshot)
    }


    @Test
    fun snapshotAppliesSeparatorAndFlatMapTransforms() = runTest {
        val snapshot = flowOf(PagingData.from(listOf(1, 2)))
            .map { data: PagingData<Int> ->
                data.insertHeaderItem(item = 0)
                    .insertFooterItem(item = 3)
                    .flatMap { value -> listOf("item-$value") }
            }
            .asSnapshot()

        assertEquals(listOf("item-0", "item-1", "item-2", "item-3"), snapshot)
    }

    @Test
    fun testPagerExposesSequentialPages() = runTest {
        val pager = TestPager(
            PagingConfig(pageSize = 3, initialLoadSize = 6),
            ListPagingSource((1..10).toList()),
        )

        val first = assertIs<PagingSource.LoadResult.Page<Int, Int>>(pager.refresh())
        val second = assertIs<PagingSource.LoadResult.Page<Int, Int>>(pager.append())

        assertEquals(listOf(1, 2, 3, 4, 5, 6), first.data)
        assertEquals(listOf(7, 8, 9), second.data)
        assertEquals(9, second.nextKey)
    }

    @Test
    fun errorRecoveryCanReturnTheLoadedSnapshot() = runTest {
        val pager = Pager(
            PagingConfig(pageSize = 3, initialLoadSize = 6, prefetchDistance = 1),
            pagingSourceFactory = { FailingAppendPagingSource((1..20).toList()) },
        )

        val snapshot = pager.flow.asSnapshot(
            onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT },
        ) {
            appendScrollWhile { true }
        }

        assertEquals(listOf(1, 2, 3, 4, 5, 6), snapshot)
    }

    @Test
    fun staticListFactoryLoadsData() = runTest {
        val source = (1..5).toList()
        val factory = source.asPagingSourceFactory()
        val first = assertIs<PagingSource.LoadResult.Page<Int, Int>>(
            factory().load(PagingSource.LoadParams.Refresh(null, 5, false)),
        )

        assertEquals((1..5).toList(), first.data)
    }

    private class ListPagingSource(private val data: List<Int>) : PagingSource<Int, Int>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> {
            val start = (params.key ?: 0).coerceIn(0, data.size)
            val end = (start + params.loadSize).coerceAtMost(data.size)
            return LoadResult.Page(
                data = data.subList(start, end),
                prevKey = if (start == 0) null else start - 1,
                nextKey = if (end == data.size) null else end,
            )
        }

        override fun getRefreshKey(state: PagingState<Int, Int>): Int? = null
    }

    private class FailingAppendPagingSource(private val data: List<Int>) :
        PagingSource<Int, Int>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> {
            if (params is LoadParams.Append) {
                return LoadResult.Error(IllegalStateException("append failed"))
            }
            val end = (params.key ?: 0).let { start ->
                (start + params.loadSize).coerceAtMost(data.size)
            }
            return LoadResult.Page(
                data = data.subList(0, end),
                prevKey = null,
                nextKey = if (end == data.size) null else end,
            )
        }

        override fun getRefreshKey(state: PagingState<Int, Int>): Int? = null
    }
}
