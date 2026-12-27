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

import androidx.arch.core.util.Function
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("DEPRECATION")
class LegacyPagingJvmTest {

    @Test
    fun factoryAsPagingSourceFactoryLoadsDataSourcePages() = runTest {
        val factory = object : DataSource.Factory<Int, Int>() {
            override fun create(): DataSource<Int, Int> = TestPageKeyedDataSource()
        }

        val pagingSourceFactory = factory.asPagingSourceFactory(Dispatchers.Unconfined)
        assertIs<SuspendingPagingSourceFactory<Int, Int>>(pagingSourceFactory)
        val pagingSource = pagingSourceFactory()
        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 6,
                placeholdersEnabled = false,
            ),
        )
        val page = assertIs<PagingSource.LoadResult.Page<Int, Int>>(result)

        assertEquals(listOf(1, 2), page.data)
        assertEquals(2, page.nextKey)
    }

    @Test
    fun legacyDataSourceFactoryFeedsPagerFlow() = runTest {
        val factory = object : DataSource.Factory<Int, Int>() {
            override fun create(): DataSource<Int, Int> = TestPageKeyedDataSource()
        }
        val pager = Pager(
            config = PagingConfig(
                pageSize = 2,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = factory.asPagingSourceFactory(Dispatchers.Unconfined),
        )
        val presenter = object : PagingDataPresenter<Int>(EmptyCoroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<Int>) = Unit
        }

        backgroundScope.launch {
            pager.flow.collect { pagingData ->
                presenter.collectFrom(pagingData)
            }
        }
        runCurrent()

        assertEquals(listOf(1, 2), presenter.snapshot().items)
    }

    @Test
    fun legacyDataSourceFactoryCreatesSourceOnFetchDispatcher() = runBlocking {
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "legacy-fetch")
        }
        val fetchDispatcher = executor.asCoroutineDispatcher()
        val createdThread = AtomicReference<String>()
        try {
            val factory = object : DataSource.Factory<Int, Int>() {
                override fun create(): DataSource<Int, Int> {
                    createdThread.set(Thread.currentThread().name)
                    return TestPageKeyedDataSource()
                }
            }
            val pager = Pager(
                config = PagingConfig(
                    pageSize = 2,
                    enablePlaceholders = false,
                ),
                pagingSourceFactory = factory.asPagingSourceFactory(fetchDispatcher),
            )

            async(Dispatchers.Default) {
                withTimeout(5_000) { pager.flow.first() }
            }.await()

            assertTrue(
                createdThread.get().startsWith("legacy-fetch"),
                "Factory.create ran on ${createdThread.get()}",
            )
        } finally {
            fetchDispatcher.close()
            executor.shutdownNow()
            executor.awaitTermination(1, TimeUnit.SECONDS)
        }
    }

    @Test
    fun pagedListBuilderDefaultsWorkWithoutMainDispatcher() {
        val list = PagedList.Builder<Int, Int>(
            TestAppendableDataSource(),
            PagedList.Config.Builder()
                .setPageSize(2)
                .setEnablePlaceholders(false)
                .setPrefetchDistance(1)
                .build(),
        ).build()
        val latch = CountDownLatch(1)
        val callback = object : PagedList.Callback() {
            override fun onChanged(position: Int, count: Int) = Unit

            override fun onInserted(position: Int, count: Int) {
                if (position == 2 && count == 2) {
                    latch.countDown()
                }
            }

            override fun onRemoved(position: Int, count: Int) = Unit
        }

        try {
            assertEquals(listOf(1, 2), list.toList())

            list.addWeakCallback(callback)
            list.loadAround(1)

            assertTrue(latch.await(5, TimeUnit.SECONDS), "append load did not complete")
            assertEquals(listOf(1, 2, 3, 4), list.toList())
        } finally {
            list.removeWeakCallback(callback)
            list.detach()
        }
    }

    @Test
    fun pageKeyedDataSourceBuildsPagedListWithFunctionMapping() {
        val dataSource = TestPageKeyedDataSource()
        val mappedFactory = object : DataSource.Factory<Int, Int>() {
            override fun create(): DataSource<Int, Int> = dataSource
        }.map(Function<Int, Int> { it * 10 })
        val list = PagedList.Builder<Int, Int>(
            mappedFactory.create(),
            PagedList.Config.Builder()
                .setPageSize(2)
                .setEnablePlaceholders(false)
                .build(),
        )
            .setNotifyDispatcher(Dispatchers.Unconfined)
            .setFetchDispatcher(Dispatchers.Unconfined)
            .build()

        assertEquals(listOf(10, 20), list.toList())
        assertEquals(2, list.loadedCount)
        assertFalse(list.isDetached)

        list.detach()
        assertTrue(list.isDetached)
    }

    @Test
    fun itemKeyedDataSourceBuildsPagedList() {
        val list = PagedList.Builder<Int, Int>(
            TestItemKeyedDataSource(),
            PagedList.Config.Builder()
                .setPageSize(2)
                .setEnablePlaceholders(false)
                .build(),
        )
            .setNotifyDispatcher(Dispatchers.Unconfined)
            .setFetchDispatcher(Dispatchers.Unconfined)
            .build()

        assertEquals(listOf(1, 2), list.toList())
    }

    @Test
    fun positionalDataSourceBuildsPagedListWithPlaceholders() {
        val list = PagedList.Builder<Int, Int>(
            TestPositionalDataSource(),
            PagedList.Config.Builder()
                .setPageSize(2)
                .setEnablePlaceholders(true)
                .build(),
        )
            .setNotifyDispatcher(Dispatchers.Unconfined)
            .setFetchDispatcher(Dispatchers.Unconfined)
            .build()

        assertEquals(4, list.size)
        assertEquals(2, list.loadedCount)
        assertEquals(10, list[0])
        assertEquals(20, list[1])
        assertEquals(null, list[2])
        assertEquals(null, list[3])
    }

    @Test
    fun topLevelConfigAndPagedListAcceptExecutors() {
        val directExecutor = Executor { it.run() }
        val list = PagedList(
            dataSource = TestPositionalDataSource(),
            config = Config(
                pageSize = 2,
                enablePlaceholders = false,
            ),
            notifyExecutor = directExecutor,
            fetchExecutor = directExecutor,
        )

        assertEquals(listOf(10, 20), list.toList())
    }

    private class TestPageKeyedDataSource : PageKeyedDataSource<Int, Int>() {
        override fun loadInitial(
            params: LoadInitialParams<Int>,
            callback: LoadInitialCallback<Int, Int>,
        ) {
            callback.onResult(listOf(1, 2), null, 2)
        }

        override fun loadBefore(
            params: LoadParams<Int>,
            callback: LoadCallback<Int, Int>,
        ) {
            callback.onResult(emptyList(), null)
        }

        override fun loadAfter(
            params: LoadParams<Int>,
            callback: LoadCallback<Int, Int>,
        ) {
            callback.onResult(emptyList(), null)
        }
    }

    private class TestAppendableDataSource : PageKeyedDataSource<Int, Int>() {
        override fun loadInitial(
            params: LoadInitialParams<Int>,
            callback: LoadInitialCallback<Int, Int>,
        ) {
            callback.onResult(listOf(1, 2), null, 2)
        }

        override fun loadBefore(
            params: LoadParams<Int>,
            callback: LoadCallback<Int, Int>,
        ) {
            callback.onResult(emptyList(), null)
        }

        override fun loadAfter(
            params: LoadParams<Int>,
            callback: LoadCallback<Int, Int>,
        ) {
            callback.onResult(listOf(3, 4), null)
        }
    }

    private class TestItemKeyedDataSource : ItemKeyedDataSource<Int, Int>() {
        override fun loadInitial(
            params: LoadInitialParams<Int>,
            callback: LoadInitialCallback<Int>,
        ) {
            callback.onResult(listOf(1, 2))
        }

        override fun loadAfter(
            params: LoadParams<Int>,
            callback: LoadCallback<Int>,
        ) {
            callback.onResult(emptyList())
        }

        override fun loadBefore(
            params: LoadParams<Int>,
            callback: LoadCallback<Int>,
        ) {
            callback.onResult(emptyList())
        }

        override fun getKey(item: Int): Int = item
    }

    private class TestPositionalDataSource : PositionalDataSource<Int>() {
        override fun loadInitial(
            params: LoadInitialParams,
            callback: LoadInitialCallback<Int>,
        ) {
            callback.onResult(listOf(10, 20), 0, 4)
        }

        override fun loadRange(
            params: LoadRangeParams,
            callback: LoadRangeCallback<Int>,
        ) {
            callback.onResult(listOf(30, 40))
        }
    }
}
