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

package cn.enaium.compencil.paging.sample

import cn.enaium.compencil.paging.PagingConfig
import cn.enaium.compencil.paging.PagingSource
import cn.enaium.compencil.paging.PagingState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DemoPagingSourceTest {

    @Test
    fun prependStopsAtTheRefreshPageBoundary() = runTest {
        val source = DemoPagingSource(failAppends = false)
        val refresh = assertIs<PagingSource.LoadResult.Page<Int, Int>>(
            source.load(PagingSource.LoadParams.Refresh(10, 40, true)),
        )
        val prepend = assertIs<PagingSource.LoadResult.Page<Int, Int>>(
            source.load(PagingSource.LoadParams.Prepend(requireNotNull(refresh.prevKey), 20, true)),
        )

        assertEquals((11..50).toList(), refresh.data)
        assertEquals((1..10).toList(), prepend.data)
        assertTrue(prepend.data.last() < refresh.data.first())
    }

    @Test
    fun refreshKeyAddsTheLoadedWindowOffsetWithoutPlaceholders() {
        val source = DemoPagingSource(failAppends = false)
        val state = PagingState(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = (21..40).toList(),
                    prevKey = 20,
                    nextKey = 40,
                    itemsBefore = 20,
                    itemsAfter = 460,
                ),
            ),
            anchorPosition = 5,
            config = PagingConfig(pageSize = 20, initialLoadSize = 40, enablePlaceholders = false),
            leadingPlaceholderCount = 0,
        )

        assertEquals(5, source.getRefreshKey(state))
    }
}
