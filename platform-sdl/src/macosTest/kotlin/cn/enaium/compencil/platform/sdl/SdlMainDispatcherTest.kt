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

package cn.enaium.compencil.platform.sdl

import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SdlMainDispatcherTest {

    @Test
    fun immediateRunsInlineOnMainLoopThreadAndQueuesOffIt() {
        val dispatcher = SdlMainDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher.immediate)
        var ran = false
        try {
            markSdlMainLoopThread(false)
            assertTrue(dispatcher.immediate.isDispatchNeeded(EmptyCoroutineContext))
            scope.launch { ran = true }
            assertFalse(ran)
            dispatcher.drain(16)
            assertTrue(ran)

            ran = false
            markSdlMainLoopThread(true)
            assertFalse(dispatcher.immediate.isDispatchNeeded(EmptyCoroutineContext))
            scope.launch { ran = true }
            assertTrue(ran)

            ran = false
            assertTrue(dispatcher.isDispatchNeeded(EmptyCoroutineContext))
            CoroutineScope(SupervisorJob() + dispatcher).launch { ran = true }
            assertFalse(ran)
            dispatcher.drain(16)
            assertTrue(ran)
        } finally {
            markSdlMainLoopThread(false)
        }
    }

    @Test
    fun backgroundDispatchWaitsForMainLoopDrain() = runBlocking {
        val dispatcher = SdlMainDispatcher()
        markSdlMainLoopThread(true)
        try {
            var ran = false
            withContext(Dispatchers.Default) {
                dispatcher.dispatch(EmptyCoroutineContext, Runnable { ran = true })
            }
            assertTrue(dispatcher.hasPendingWork())
            assertFalse(ran)
            dispatcher.drain(16)
            assertTrue(ran)
            assertFalse(dispatcher.hasPendingWork())
        } finally {
            markSdlMainLoopThread(false)
        }
    }
}
