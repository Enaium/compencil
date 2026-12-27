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

package cn.enaium.compencil.lifecycle

import kotlinx.coroutines.suspendCancellableCoroutine

private fun Lifecycle.Event.enters(state: Lifecycle.State): Boolean = when (state) {
    Lifecycle.State.CREATED -> this == Lifecycle.Event.ON_CREATE
    Lifecycle.State.STARTED -> this == Lifecycle.Event.ON_START
    Lifecycle.State.RESUMED -> this == Lifecycle.Event.ON_RESUME
    else -> false
}

/**
 * Runs [block] once this lifecycle is at least [state], or throws
 * [LifecycleDestroyedException] if it reaches DESTROYED first.
 */
suspend fun <R> Lifecycle.withStateAtLeast(
    state: Lifecycle.State,
    block: () -> R,
): R {
    require(state >= Lifecycle.State.CREATED) {
        "target state must be CREATED or greater, found $state"
    }
    if (currentState == Lifecycle.State.DESTROYED) throw LifecycleDestroyedException()
    if (currentState.isAtLeast(state)) return block()

    return suspendCancellableCoroutine { continuation ->
        lateinit var observer: LifecycleEventObserver
        var completed = false

        fun finish(result: () -> Unit) {
            if (completed) return
            completed = true
            removeObserver(observer)
            result()
        }

        observer = LifecycleEventObserver { _, event ->
            when {
                event.enters(state) -> finish {
                    continuation.resumeWith(runCatching(block))
                }
                event == Lifecycle.Event.ON_DESTROY -> finish {
                    continuation.resumeWith(Result.failure(LifecycleDestroyedException()))
                }
            }
        }
        continuation.invokeOnCancellation {
            completed = true
            removeObserver(observer)
        }
        if (!continuation.isActive) return@suspendCancellableCoroutine
        addObserver(observer)
        if (completed) {
            removeObserver(observer)
            return@suspendCancellableCoroutine
        }

        when {
            currentState == Lifecycle.State.DESTROYED -> finish {
                continuation.resumeWith(Result.failure(LifecycleDestroyedException()))
            }
            currentState.isAtLeast(state) -> finish {
                continuation.resumeWith(runCatching(block))
            }
        }
    }
}

/** Runs [block] once this lifecycle is at least CREATED. */
suspend fun <R> Lifecycle.withCreated(block: () -> R): R =
    withStateAtLeast(Lifecycle.State.CREATED, block)

/** Runs [block] once this lifecycle is at least STARTED. */
suspend fun <R> Lifecycle.withStarted(block: () -> R): R =
    withStateAtLeast(Lifecycle.State.STARTED, block)

/** Runs [block] once this lifecycle is at least RESUMED. */
suspend fun <R> Lifecycle.withResumed(block: () -> R): R =
    withStateAtLeast(Lifecycle.State.RESUMED, block)

/** [LifecycleOwner] overload of [Lifecycle.withStateAtLeast]. */
suspend fun <R> LifecycleOwner.withStateAtLeast(
    state: Lifecycle.State,
    block: () -> R,
): R = lifecycle.withStateAtLeast(state, block)

/** [LifecycleOwner] overload of [Lifecycle.withCreated]. */
suspend fun <R> LifecycleOwner.withCreated(block: () -> R): R =
    lifecycle.withCreated(block)

/** [LifecycleOwner] overload of [Lifecycle.withStarted]. */
suspend fun <R> LifecycleOwner.withStarted(block: () -> R): R =
    lifecycle.withStarted(block)

/** [LifecycleOwner] overload of [Lifecycle.withResumed]. */
suspend fun <R> LifecycleOwner.withResumed(block: () -> R): R =
    lifecycle.withResumed(block)
