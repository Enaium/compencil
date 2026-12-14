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

package cn.enaium.compencil.paging

import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PagingSourceTest {

    @Test
    fun loadReturnsPageKeysAndPlaceholderCounts() = runTest {
        val source = ListPagingSource((1..30).toList())

        val page = assertIs<PagingSource.LoadResult.Page<Int, Int>>(
            source.load(PagingSource.LoadParams.Refresh(null, 10, true)),
        )

        assertEquals((1..10).toList(), page.data)
        assertEquals(null, page.prevKey)
        assertEquals(10, page.nextKey)
        assertEquals(0, page.itemsBefore)
        assertEquals(20, page.itemsAfter)
    }

    @Test
    fun refreshKeyAnchorsAroundTheMiddleOfTheLoadSize() {
        val source = ListPagingSource((1..30).toList())
        val state = PagingState(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = (1..10).toList(),
                    prevKey = null,
                    nextKey = 10,
                    itemsBefore = 0,
                    itemsAfter = 20,
                ),
            ),
            anchorPosition = 7,
            config = PagingConfig(pageSize = 10, initialLoadSize = 20),
            leadingPlaceholderCount = 0,
        )

        assertEquals(0, source.getRefreshKey(state))
    }


    @Test
    fun presenterAppliesAStaticListAndExposesIt() = runTest {
        val presenter = object : PagingDataPresenter<Int>(EmptyCoroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<Int>) = Unit
        }

        presenter.collectFrom(PagingData.from(listOf(10, 20, 30)))

        assertEquals(3, presenter.size)
        assertEquals(10, presenter.peek(0))
        assertEquals(30, presenter.get(2))
        assertEquals(listOf(10, 20, 30), presenter.snapshot().items)
    }

    @Test
    fun invalidationIsOneWayAndObservable() {
        val source = ListPagingSource((1..3).toList())
        var callbacks = 0
        source.registerInvalidatedCallback { callbacks++ }

        assertFalse(source.invalid)
        source.invalidate()
        source.invalidate()

        assertTrue(source.invalid)
        assertEquals(1, callbacks)
    }

    private class ListPagingSource(private val data: List<Int>) : PagingSource<Int, Int>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> {
            val start = (params.key ?: 0).coerceIn(0, data.size)
            val end = (start + params.loadSize).coerceAtMost(data.size)
            return LoadResult.Page(
                data = data.subList(start, end),
                prevKey = if (start == 0) null else start - 1,
                nextKey = if (end == data.size) null else end,
                itemsBefore = start,
                itemsAfter = data.size - end,
            )
        }

        override fun getRefreshKey(state: PagingState<Int, Int>): Int? =
            state.anchorPosition?.let { (it - state.config.initialLoadSize / 2).coerceAtLeast(0) }
    }
}
