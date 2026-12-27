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

import cn.enaium.compencil.lifecycle.viewmodel.defaultViewModelScopeContext
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.produceState
import cn.enaium.compencil.runtime.rememberUpdatedState
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Suspends until this coroutine is cancelled and runs [block] whenever the
 * lifecycle is at least [state], cancelling and restarting [block] as the
 * lifecycle enters and leaves that state.
 */
suspend fun LifecycleOwner.repeatOnLifecycle(
    state: Lifecycle.State,
    block: suspend CoroutineScope.() -> Unit,
) = lifecycle.repeatOnLifecycle(state, block)

/**
 * A [CoroutineScope] bound to a [LifecycleOwner]. It is cancelled when the
 * owner reaches [Lifecycle.State.DESTROYED].
 */
interface LifecycleCoroutineScope : CoroutineScope {
    /** Runs [block] whenever the lifecycle is at least [Lifecycle.State.CREATED]. */
    fun launchWhenCreated(block: suspend CoroutineScope.() -> Unit): Job

    /** Runs [block] whenever the lifecycle is at least [Lifecycle.State.STARTED]. */
    fun launchWhenStarted(block: suspend CoroutineScope.() -> Unit): Job

    /** Runs [block] whenever the lifecycle is at least [Lifecycle.State.RESUMED]. */
    fun launchWhenResumed(block: suspend CoroutineScope.() -> Unit): Job
}

private val lifecycleScopeLock = SynchronizedObject()
private val lifecycleScopes = HashMap<Lifecycle, LifecycleCoroutineScope>()

/**
 * Returns a [LifecycleCoroutineScope] owned by this lifecycle. The scope is
 * created on first access and cancelled when the lifecycle is destroyed.
 */
val LifecycleOwner.lifecycleScope: LifecycleCoroutineScope
    get() {
        synchronized(lifecycleScopeLock) {
            lifecycleScopes[lifecycle]?.let { return it }
        }
        val created = LifecycleCoroutineScopeImpl(lifecycle)
        return synchronized(lifecycleScopeLock) {
            lifecycleScopes[lifecycle]?.let { existing ->
                created.dispose()
                existing
            } ?: created.also { lifecycleScopes[lifecycle] = it }
        }
    }

private class LifecycleCoroutineScopeImpl(
    private val lifecycle: Lifecycle,
) : LifecycleCoroutineScope, LifecycleEventObserver {

    override val coroutineContext: CoroutineContext =
        defaultViewModelScopeContext() + SupervisorJob()

    init {
        if (lifecycle.currentState == Lifecycle.State.DESTROYED) {
            cancel()
        } else {
            lifecycle.addObserver(this)
        }
    }

    override fun launchWhenCreated(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(Lifecycle.State.CREATED, block)

    override fun launchWhenStarted(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(Lifecycle.State.STARTED, block)

    override fun launchWhenResumed(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(Lifecycle.State.RESUMED, block)

    private fun launchWhen(
        state: Lifecycle.State,
        block: suspend CoroutineScope.() -> Unit,
    ): Job = launch {
        lifecycle.repeatOnLifecycle(state) {
            block()
        }
    }

    fun dispose() {
        lifecycle.removeObserver(this)
        cancel()
    }

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event != Lifecycle.Event.ON_DESTROY) return
        lifecycle.removeObserver(this)
        synchronized(lifecycleScopeLock) {
            if (lifecycleScopes[lifecycle] === this) lifecycleScopes.remove(lifecycle)
        }
        cancel()
    }
}

/**
 * Suspends until this coroutine is cancelled (or the lifecycle is destroyed)
 * and runs [block] whenever the lifecycle is at least [state]. Leaving that
 * state cancels the running block; re-entering it starts a fresh block.
 */
suspend fun Lifecycle.repeatOnLifecycle(
    state: Lifecycle.State,
    block: suspend CoroutineScope.() -> Unit,
) {
    require(state != Lifecycle.State.INITIALIZED) {
        "repeatOnLifecycle cannot be used with INITIALIZED"
    }
    if (currentState == Lifecycle.State.DESTROYED) return
    coroutineScope {
        val scope = this
        withContext(defaultViewModelScopeContext()) {
            val events = Channel<Lifecycle.Event>(Channel.UNLIMITED)
            var receivedEvent = false
            val observer = LifecycleEventObserver { _, event ->
                receivedEvent = true
                events.trySend(event)
            }
            addObserver(observer)
            var active = false
            var blockJob: Job? = null

            fun startBlock() {
                active = true
                val job = scope.launch(start = CoroutineStart.LAZY) { block() }
                blockJob = job
                job.start()
            }

            try {
                if (!receivedEvent && currentState.isAtLeast(state)) {
                    startBlock()
                }
                for (event in events) {
                    if (event == Lifecycle.Event.ON_ANY) continue
                    if (event == Lifecycle.Event.ON_DESTROY) break
                    val target = event.targetState
                    val nowActive = target != null && target.isAtLeast(state)
                    if (nowActive) {
                        if (!active) startBlock()
                    } else if (active) {
                        active = false
                        blockJob?.cancelAndJoin()
                        blockJob = null
                    }
                }
            } finally {
                removeObserver(observer)
                active = false
                blockJob?.cancel()
                events.close()
            }
        }
    }
}

/**
 * Collects values from this [Flow] into a [State] while [lifecycleOwner] is at
 * least [minActiveState].
 */
@Composable
fun <T> Flow<T>.collectAsStateWithLifecycle(
    initialValue: T,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    context: CoroutineContext = EmptyCoroutineContext,
): State<T> {
    val flow = this
    return produceState(initialValue, flow, lifecycleOwner, minActiveState, context) {
        val state = this
        withContext(context) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(minActiveState) {
                flow.collect { state.value = it }
            }
        }
    }
}

/**
 * Collects the current and future values of this [StateFlow] into a [State]
 * while [lifecycleOwner] is at least [minActiveState].
 */
@Composable
fun <T> StateFlow<T>.collectAsStateWithLifecycle(
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    context: CoroutineContext = EmptyCoroutineContext,
): State<T> {
    val initial = value
    val flow: Flow<T> = this
    return flow.collectAsStateWithLifecycle(
        initialValue = initial,
        lifecycleOwner = lifecycleOwner,
        minActiveState = minActiveState,
        context = context,
    )
}

/**
 * Collects this flow only while [lifecycle] is at least [minActiveState].
 *
 * Cancelling the returned flow cancels the upstream collection; moving below
 * [minActiveState] cancels and restarts the upstream collection on re-entry.
 */
fun <T> Flow<T>.flowWithLifecycle(
    lifecycle: Lifecycle,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
): Flow<T> = channelFlow {
    lifecycle.repeatOnLifecycle(minActiveState) {
        this@flowWithLifecycle.collect { send(it) }
    }
    close()
}

/**
 * Invokes [onEvent] whenever [event] is dispatched by [lifecycleOwner].
 */
@Composable
fun LifecycleEventEffect(
    event: Lifecycle.Event,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onEvent: (Lifecycle.Event) -> Unit,
) {
    require(event != Lifecycle.Event.ON_DESTROY) {
        "LifecycleEventEffect cannot be used to listen for Lifecycle.Event.ON_DESTROY, since " +
            "Compose disposes of the composition before ON_DESTROY observers are invoked."
    }
    val currentOnEvent = rememberUpdatedState(onEvent)
    DisposableEffect(lifecycleOwner, event) {
        val observer = LifecycleEventObserver { _, lifecycleEvent ->
            if (lifecycleEvent == event || event == Lifecycle.Event.ON_ANY) {
                currentOnEvent.value(lifecycleEvent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

/** Result invoked when a start effect stops or its composition is disposed. */
interface LifecycleStopOrDisposeEffectResult {
    fun runStopOrDisposeEffect()
}

/** Scope passed to [LifecycleStartEffect]. */
class LifecycleStartStopEffectScope(override val lifecycle: Lifecycle) : LifecycleOwner {

    inline fun onStopOrDispose(
        crossinline onStopOrDisposeEffect: LifecycleOwner.() -> Unit,
    ): LifecycleStopOrDisposeEffectResult {
        val owner = this
        return object : LifecycleStopOrDisposeEffectResult {
            override fun runStopOrDisposeEffect() {
                with(owner) { onStopOrDisposeEffect() }
            }
        }
    }
}

/** Result invoked when a resume effect pauses or its composition is disposed. */
interface LifecyclePauseOrDisposeEffectResult {
    fun runPauseOrOnDisposeEffect()
}

/** Scope passed to [LifecycleResumeEffect]. */
class LifecycleResumePauseEffectScope(override val lifecycle: Lifecycle) : LifecycleOwner {

    inline fun onPauseOrDispose(
        crossinline onPauseOrDisposeEffect: LifecycleOwner.() -> Unit,
    ): LifecyclePauseOrDisposeEffectResult {
        val owner = this
        return object : LifecyclePauseOrDisposeEffectResult {
            override fun runPauseOrOnDisposeEffect() {
                with(owner) { onPauseOrDisposeEffect() }
            }
        }
    }
}

typealias LifecycleStartEffectScope = LifecycleStartStopEffectScope
typealias LifecycleStartEffectResult = LifecycleStopOrDisposeEffectResult
typealias LifecycleResumeEffectScope = LifecycleResumePauseEffectScope
typealias LifecycleResumeEffectResult = LifecyclePauseOrDisposeEffectResult
typealias LifecycleStopEffectScope = LifecycleStartStopEffectScope
typealias LifecyclePauseEffectScope = LifecycleResumePauseEffectScope

@Composable
private fun LifecycleStartEffectInternal(
    keys: List<Any?>,
    lifecycleOwner: LifecycleOwner,
    effects: LifecycleStartStopEffectScope.() -> LifecycleStopOrDisposeEffectResult,
) {
    val currentEffects = rememberUpdatedState(effects)
    val combined = arrayOfNulls<Any?>(keys.size + 1)
    combined[0] = lifecycleOwner
    for (index in keys.indices) combined[index + 1] = keys[index]
    DisposableEffect(*combined) {
        val lifecycle = lifecycleOwner.lifecycle
        val scope = LifecycleStartStopEffectScope(lifecycle)
        var active = false
        var generation = 0
        var result: LifecycleStopOrDisposeEffectResult? = null

        fun start() {
            if (active) return
            active = true
            val token = ++generation
            val next = currentEffects.value.invoke(scope)
            if (!active || generation != token) {
                next.runStopOrDisposeEffect()
                return
            }
            result = next
        }

        fun stop() {
            if (!active) return
            active = false
            generation++
            val pending = result
            result = null
            pending?.runStopOrDisposeEffect()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) start()
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
        }
    }
}

/** Runs [effects] while the lifecycle is at least STARTED. */
@Composable
fun LifecycleStartEffect(
    key1: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleStartStopEffectScope.() -> LifecycleStopOrDisposeEffectResult,
) = LifecycleStartEffectInternal(listOf(key1), lifecycleOwner, effects)

/** Runs [effects] while the lifecycle is at least STARTED. */
@Composable
fun LifecycleStartEffect(
    key1: Any?,
    key2: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleStartStopEffectScope.() -> LifecycleStopOrDisposeEffectResult,
) = LifecycleStartEffectInternal(listOf(key1, key2), lifecycleOwner, effects)

/** Runs [effects] while the lifecycle is at least STARTED. */
@Composable
fun LifecycleStartEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleStartStopEffectScope.() -> LifecycleStopOrDisposeEffectResult,
) = LifecycleStartEffectInternal(keys.toList(), lifecycleOwner, effects)

@Composable
private fun LifecycleResumeEffectInternal(
    keys: List<Any?>,
    lifecycleOwner: LifecycleOwner,
    effects: LifecycleResumePauseEffectScope.() -> LifecyclePauseOrDisposeEffectResult,
) {
    val currentEffects = rememberUpdatedState(effects)
    val combined = arrayOfNulls<Any?>(keys.size + 1)
    combined[0] = lifecycleOwner
    for (index in keys.indices) combined[index + 1] = keys[index]
    DisposableEffect(*combined) {
        val lifecycle = lifecycleOwner.lifecycle
        val scope = LifecycleResumePauseEffectScope(lifecycle)
        var active = false
        var generation = 0
        var result: LifecyclePauseOrDisposeEffectResult? = null

        fun start() {
            if (active) return
            active = true
            val token = ++generation
            val next = currentEffects.value.invoke(scope)
            if (!active || generation != token) {
                next.runPauseOrOnDisposeEffect()
                return
            }
            result = next
        }

        fun stop() {
            if (!active) return
            active = false
            generation++
            val pending = result
            result = null
            pending?.runPauseOrOnDisposeEffect()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
        }
    }
}

/** Runs [effects] while the lifecycle is RESUMED. */
@Composable
fun LifecycleResumeEffect(
    key1: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleResumePauseEffectScope.() -> LifecyclePauseOrDisposeEffectResult,
) = LifecycleResumeEffectInternal(listOf(key1), lifecycleOwner, effects)

/** Runs [effects] while the lifecycle is RESUMED. */
@Composable
fun LifecycleResumeEffect(
    key1: Any?,
    key2: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleResumePauseEffectScope.() -> LifecyclePauseOrDisposeEffectResult,
) = LifecycleResumeEffectInternal(listOf(key1, key2), lifecycleOwner, effects)

/** Runs [effects] while the lifecycle is RESUMED. */
@Composable
fun LifecycleResumeEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: LifecycleResumePauseEffectScope.() -> LifecyclePauseOrDisposeEffectResult,
) = LifecycleResumeEffectInternal(keys.toList(), lifecycleOwner, effects)
