/*
 * Copyright 2025 The Android Open Source Project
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

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.channels.Channel

/**
 * Dispatches Paging presenter work onto the composition's frame loop.
 *
 * Paging's presenter mutates a PageStore that the UI thread also reads. A
 * plain Unconfined dispatcher would let IO continuations mutate it from a
 * background thread. The drain effect first waits for work, then waits for a
 * frame and drains the queue on the UI thread, so the app stays idle when no
 * paging work is pending.
 */
internal class FrameUiDispatcher : CoroutineDispatcher() {
    private val tasks = Channel<Runnable>(Channel.UNLIMITED)
    private val wakeups = Channel<Unit>(Channel.CONFLATED)

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        tasks.trySend(block)
        wakeups.trySend(Unit)
    }

    suspend fun awaitTask() {
        wakeups.receive()
    }

    fun drain() {
        while (true) {
            val task = tasks.tryReceive().getOrNull() ?: return
            task.run()
        }
    }
}

/** Fallback context for direct LazyPagingItems tests; composition uses [FrameUiDispatcher]. */
internal val uiDispatcher: CoroutineContext = Dispatchers.Unconfined
