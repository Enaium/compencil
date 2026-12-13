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


package cn.enaium.compencil.runtime

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlin.coroutines.CoroutineContext

/**
 * Dispatches frame callbacks from the platform loop into coroutines.
 *
 * Animations and frame-driven effects use [withFrameNanos] to suspend until the
 * next frame is produced by the platform host.
 */
interface MonotonicFrameClock : CoroutineContext.Element {

    companion object Key : CoroutineContext.Key<MonotonicFrameClock>

    override val key: CoroutineContext.Key<MonotonicFrameClock>
        get() = Key

    suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R
}

/** Suspends until the next frame and returns the frame time in nanoseconds. */
suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
    val clock = kotlin.coroutines.coroutineContext[MonotonicFrameClock]
        ?: error("No MonotonicFrameClock is installed in the coroutine context")
    return clock.withFrameNanos(onFrame)
}

/** Suspends until the next frame and returns the frame time in milliseconds. */
suspend fun <R> withFrameMillis(onFrame: (Long) -> R): R = withFrameNanos { onFrame(it / 1_000_000L) }

/**
 * A frame clock that broadcasts a single time value to every waiter.
 *
 * The platform loop owns the clock and calls [sendFrame] once per frame.
 */
class BroadcastFrameClock : MonotonicFrameClock {

    private val awaiters = ArrayList<CancellableContinuation<Any?>>()

    private val lock = reentrantLock()

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R =
        suspendCancellableCoroutine { continuation ->
            lock.withLock { awaiters.add(continuation) }
            continuation.invokeOnCancellation {
                lock.withLock { awaiters.remove(continuation) }
            }
        }.let { time ->
            @Suppress("UNCHECKED_CAST")
            onFrame(time as Long)
        }

    fun sendFrame(timeNanos: Long) {
        val current = lock.withLock {
            if (awaiters.isEmpty()) return
            awaiters.toList().also { awaiters.clear() }
        }
        for (awaiter in current) {
            if (awaiter.isActive) {
                awaiter.resumeWith(Result.success(timeNanos))
            }
        }
    }

    fun hasAwaiters(): Boolean = lock.withLock { awaiters.isNotEmpty() }
}
