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

import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PagingDataTransformsJvmTest {

    @Test
    fun executorTransformsRunThroughTheProvidedExecutor() = runTest {
        val mapCalls = AtomicInteger()
        val filterCalls = AtomicInteger()
        val flatMapCalls = AtomicInteger()
        val separatorCalls = AtomicInteger()
        val mapExecutor = Executor {
            mapCalls.incrementAndGet()
            it.run()
        }
        val filterExecutor = Executor {
            filterCalls.incrementAndGet()
            it.run()
        }
        val flatMapExecutor = Executor {
            flatMapCalls.incrementAndGet()
            it.run()
        }
        val separatorExecutor = Executor {
            separatorCalls.incrementAndGet()
            it.run()
        }
        val presenter = object : PagingDataPresenter<Int>(EmptyCoroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<Int>) = Unit
        }
        val pagingData = PagingData.from(listOf(1, 2, 3))
            .map(mapExecutor) { it * 10 }
            .filter(filterExecutor) { it != 20 }
            .flatMap(flatMapExecutor) { listOf(it, -it) }
            .insertSeparators(executor = separatorExecutor) { before, _ ->
                if (before == null) 0 else null
            }

        presenter.collectFrom(pagingData)

        assertEquals(listOf(0, 10, -10, 30, -30), presenter.snapshot().items)
        assertTrue(mapCalls.get() > 0)
        assertTrue(filterCalls.get() > 0)
        assertTrue(flatMapCalls.get() > 0)
        assertTrue(separatorCalls.get() > 0)
    }

    @Test
    fun insertSeparatorsExecutorOverloadAcceptsTerminalSeparatorType() = runTest {
        val executorCalls = AtomicInteger()
        val directExecutor = Executor {
            executorCalls.incrementAndGet()
            it.run()
        }
        val presenter = object : PagingDataPresenter<Int>(EmptyCoroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<Int>) = Unit
        }
        val pagingData = PagingData.from(listOf(1, 2))
            .insertSeparators(
                terminalSeparatorType = TerminalSeparatorType.SOURCE_COMPLETE,
                executor = directExecutor,
            ) { before, after ->
                if (before == null || after == null) 0 else null
            }

        presenter.collectFrom(pagingData)

        assertEquals(listOf(0, 1, 2, 0), presenter.snapshot().items)
        assertTrue(executorCalls.get() > 0)
    }
}
