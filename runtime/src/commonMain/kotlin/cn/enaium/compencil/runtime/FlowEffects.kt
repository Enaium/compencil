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

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext

/**
 * Receiver of a [produceState] producer. Values written to [value] update the
 * returned state; [awaitDispose] suspends until the producer is cancelled and
 * runs cleanup in a cancellation-safe finally block.
 */
interface ProduceStateScope<T> : State<T> {

    override var value: T

    suspend fun awaitDispose(onDispose: () -> Unit): Nothing
}

private class ProduceStateScopeImpl<T>(
    private val state: MutableState<T>,
) : ProduceStateScope<T> {

    override var value: T
        get() = state.value
        set(value) {
            state.value = value
        }

    override suspend fun awaitDispose(onDispose: () -> Unit): Nothing {
        try {
            awaitCancellation()
        } finally {
            onDispose()
        }
    }
}

@Composable
private fun <T> produceStateInternal(
    initialValue: T,
    keys: Array<out Any?>,
    producer: suspend ProduceStateScope<T>.() -> Unit,
): State<T> {
    val result = remember { mutableStateOf(initialValue) }
    val key = remember(keys) { keys.toList() }
    LaunchedEffect(key) {
        val scope = ProduceStateScopeImpl(result)
        scope.producer()
    }
    return result
}

/** Drives a state value from a suspending producer restarted when a key changes. */
@Composable
fun <T> produceState(
    initialValue: T,
    vararg keys: Any?,
    producer: suspend ProduceStateScope<T>.() -> Unit,
): State<T> = produceStateInternal(initialValue, keys, producer)

/** Drives a state value from a suspending producer that lives as long as the call site. */
@Composable
fun <T> produceState(
    initialValue: T,
    producer: suspend ProduceStateScope<T>.() -> Unit,
): State<T> = produceStateInternal(initialValue, emptyArray(), producer)

/** Collects this flow into a [State] using [initial] until the call leaves composition. */
@Composable
fun <T> Flow<T>.collectAsState(
    initial: T,
    context: CoroutineContext = kotlin.coroutines.EmptyCoroutineContext,
): State<T> = produceState(initial, this, context) {
    withContext(context) {
        collect { value = it }
    }
}

/** Collects this state flow into a [State], using its current value as the initial value. */
@Composable
fun <T> StateFlow<T>.collectAsState(
    context: CoroutineContext = kotlin.coroutines.EmptyCoroutineContext,
): State<T> {
    val initial = value
    return produceState(initial, this, context) {
        withContext(context) {
            collect { value = it }
        }
    }
}
