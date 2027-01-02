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
import kotlin.concurrent.Volatile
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

/** Returns the frame clock of the active composition, when called while composing. */
fun currentBroadcastFrameClock(): BroadcastFrameClock? {
    val composer = ActiveComposition.composer ?: return null
    return composer.scope.recomposer.frameClock
}

/** A non-suspending callback executed once per frame. Returning false unregisters it. */
fun interface FrameCallback {
    fun onFrame(frameTimeNanos: Long): Boolean
}

/**
 * A frame clock that broadcasts a single time value to every waiter.
 *
 * The platform loop owns the clock and calls [sendFrame] once per frame.
 */
class BroadcastFrameClock : MonotonicFrameClock {

    private var awaiters = ArrayList<CancellableContinuation<Any?>>(8)
    private var dispatchingAwaiters = ArrayList<CancellableContinuation<Any?>>(8)
    private val callbacks = ArrayList<CallbackEntry>(8)
    private val dispatchingCallbacks = ArrayList<CallbackEntry>(8)

    private class CallbackEntry(val callback: FrameCallback) {
        @Volatile
        var active = true
    }

    private val lock = reentrantLock()

    @Volatile
    private var active = false

    private fun updateActiveLocked() {
        active = awaiters.isNotEmpty() || callbacks.isNotEmpty()
    }

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R =
        suspendCancellableCoroutine { continuation ->
            lock.withLock {
                awaiters.add(continuation)
                active = true
            }
            continuation.invokeOnCancellation {
                lock.withLock {
                    awaiters.remove(continuation)
                    updateActiveLocked()
                }
            }
        }.let { time ->
            @Suppress("UNCHECKED_CAST")
            onFrame(time as Long)
        }

    /**
     * Registers a callback invoked synchronously on every frame. These avoid a
     * coroutine continuation allocation per frame for continuous animations.
     */
    fun addFrameCallback(callback: FrameCallback): AutoCloseable {
        val entry = CallbackEntry(callback)
        lock.withLock {
            callbacks.add(entry)
            active = true
        }
        return AutoCloseable {
            if (entry.active) {
                entry.active = false
                lock.withLock {
                    callbacks.remove(entry)
                    updateActiveLocked()
                }
            }
        }
    }

    fun sendFrame(timeNanos: Long) {
        lock.withLock {
            if (awaiters.isEmpty() && callbacks.isEmpty()) {
                active = false
                return
            }
            val swap = awaiters
            awaiters = dispatchingAwaiters
            dispatchingAwaiters = swap
            dispatchingCallbacks.clear()
            dispatchingCallbacks.addAll(callbacks)
        }
        val currentAwaiters = dispatchingAwaiters
        for (i in currentAwaiters.indices) {
            val awaiter = currentAwaiters[i]
            if (awaiter.isActive) {
                awaiter.resumeWith(Result.success(timeNanos))
            }
        }
        currentAwaiters.clear()
        val currentCallbacks = dispatchingCallbacks
        var finished = false
        for (i in currentCallbacks.indices) {
            val entry = currentCallbacks[i]
            if (entry.active && !entry.callback.onFrame(timeNanos)) {
                entry.active = false
                finished = true
            }
        }
        currentCallbacks.clear()
        lock.withLock {
            if (finished) callbacks.removeAll { !it.active }
            updateActiveLocked()
        }
    }

    fun hasAwaiters(): Boolean = active
}
