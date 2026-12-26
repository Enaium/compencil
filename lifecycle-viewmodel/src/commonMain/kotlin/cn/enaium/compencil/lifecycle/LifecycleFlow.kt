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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.lifecycle.viewmodel.defaultViewModelScopeContext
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
    state: LifecycleState,
    block: suspend CoroutineScope.() -> Unit,
) = lifecycle.repeatOnLifecycle(state, block)

/**
 * A [CoroutineScope] bound to a [LifecycleOwner]. It is cancelled when the
 * owner reaches [LifecycleState.DESTROYED].
 */
interface LifecycleCoroutineScope : CoroutineScope {
    /** Runs [block] whenever the lifecycle is at least [LifecycleState.CREATED]. */
    fun launchWhenCreated(block: suspend CoroutineScope.() -> Unit): Job

    /** Runs [block] whenever the lifecycle is at least [LifecycleState.STARTED]. */
    fun launchWhenStarted(block: suspend CoroutineScope.() -> Unit): Job

    /** Runs [block] whenever the lifecycle is at least [LifecycleState.RESUMED]. */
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
        SupervisorJob() + defaultViewModelScopeContext()

    init {
        if (lifecycle.currentState == LifecycleState.DESTROYED) {
            cancel()
        } else {
            lifecycle.addObserver(this)
        }
    }

    override fun launchWhenCreated(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(LifecycleState.CREATED, block)

    override fun launchWhenStarted(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(LifecycleState.STARTED, block)

    override fun launchWhenResumed(block: suspend CoroutineScope.() -> Unit): Job =
        launchWhen(LifecycleState.RESUMED, block)

    private fun launchWhen(
        state: LifecycleState,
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

    override fun onStateChanged(source: LifecycleOwner, event: LifecycleEvent) {
        if (event != LifecycleEvent.ON_DESTROY) return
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
    state: LifecycleState,
    block: suspend CoroutineScope.() -> Unit,
) {
    require(state != LifecycleState.INITIALIZED) {
        "repeatOnLifecycle cannot be used with INITIALIZED"
    }
    coroutineScope {
        val events = Channel<LifecycleEvent>(Channel.UNLIMITED)
        var receivedEvent = false
        val observer = LifecycleEventObserver { _, event ->
            receivedEvent = true
            events.trySend(event)
        }
        addObserver(observer)
        val scope = this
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
                if (event == LifecycleEvent.ON_ANY) continue
                if (event == LifecycleEvent.ON_DESTROY) break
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

/**
 * Collects values from this [Flow] into a [State] while [lifecycleOwner] is at
 * least [minActiveState]. When the owner is null the flow is collected
 * unconditionally.
 */
@Composable
fun <T> Flow<T>.collectAsStateWithLifecycle(
    initialValue: T,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    minActiveState: LifecycleState = LifecycleState.STARTED,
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
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    minActiveState: LifecycleState = LifecycleState.STARTED,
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
    minActiveState: LifecycleState = LifecycleState.STARTED,
): Flow<T> = channelFlow {
    lifecycle.repeatOnLifecycle(minActiveState) {
        this@flowWithLifecycle.collect { send(it) }
    }
}

/**
 * Invokes [onEvent] whenever [event] is dispatched by [lifecycleOwner].
 */
@Composable
fun LifecycleEventEffect(
    event: LifecycleEvent,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    onEvent: (LifecycleEvent) -> Unit,
) {
    val currentOnEvent = rememberUpdatedState(onEvent)
    DisposableEffect(lifecycleOwner, event) {
        val observer = LifecycleEventObserver { _, lifecycleEvent ->
            if (lifecycleEvent == event || event == LifecycleEvent.ON_ANY) {
                currentOnEvent.value(lifecycleEvent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

/** The scope used by [LifecycleStartEffect] to register disposal actions. */
fun interface LifecycleStartEffectScope {
    /** Registers [effect] to run when the lifecycle stops or the effect leaves. */
    fun onStopOrDispose(effect: () -> Unit): LifecycleStartEffectResult
}

/** The result returned by [LifecycleStartEffectScope.onStopOrDispose]. */
class LifecycleStartEffectResult internal constructor(
    internal val effects: List<() -> Unit>,
)

/** The scope used by [LifecycleResumeEffect] to register disposal actions. */
fun interface LifecycleResumeEffectScope {
    /** Registers [effect] to run when the lifecycle pauses or the effect leaves. */
    fun onPauseOrDispose(effect: () -> Unit): LifecycleResumeEffectResult
}

/** The result returned by [LifecycleResumeEffectScope.onPauseOrDispose]. */
class LifecycleResumeEffectResult internal constructor(
    internal val effects: List<() -> Unit>,
)

/** Alias describing the stop side of [LifecycleStartEffect]. */
typealias LifecycleStopEffectScope = LifecycleStartEffectScope

/** Alias describing the pause side of [LifecycleResumeEffect]. */
typealias LifecyclePauseEffectScope = LifecycleResumeEffectScope

private class StartEffectScopeBuilder : LifecycleStartEffectScope {

    val effects = ArrayList<() -> Unit>()

    override fun onStopOrDispose(effect: () -> Unit): LifecycleStartEffectResult {
        effects.add(effect)
        return LifecycleStartEffectResult(effects.toList())
    }
}

private class ResumeEffectScopeBuilder : LifecycleResumeEffectScope {

    val effects = ArrayList<() -> Unit>()

    override fun onPauseOrDispose(effect: () -> Unit): LifecycleResumeEffectResult {
        effects.add(effect)
        return LifecycleResumeEffectResult(effects.toList())
    }
}

@Composable
private fun LifecycleStartEffectInternal(
    keys: List<Any?>,
    lifecycleOwner: LifecycleOwner,
    effects: LifecycleStartEffectScope.() -> LifecycleStartEffectResult,
) {
    val currentEffects = rememberUpdatedState(effects)
    val combined = arrayOfNulls<Any?>(keys.size + 1)
    combined[0] = lifecycleOwner
    for (index in keys.indices) combined[index + 1] = keys[index]
    DisposableEffect(*combined) {
        val lifecycle = lifecycleOwner.lifecycle
        var active = false
        var generation = 0
        var disposers: List<() -> Unit> = emptyList()

        fun start() {
            if (active) return
            active = true
            val token = ++generation
            val builder = StartEffectScopeBuilder()
            val result = currentEffects.value.invoke(builder)
            if (!active || generation != token) {
                // The lifecycle stopped re-entrantly while the effect body was running.
                for (dispose in result.effects) dispose()
                return
            }
            disposers = result.effects
        }

        fun stop() {
            if (!active) return
            active = false
            generation++
            val pending = disposers
            disposers = emptyList()
            for (dispose in pending) dispose()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                LifecycleEvent.ON_START, LifecycleEvent.ON_RESUME -> start()
                LifecycleEvent.ON_STOP, LifecycleEvent.ON_DESTROY -> stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(LifecycleState.STARTED)) start()
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
        }
    }
}

/**
 * Runs [effects] while the lifecycle is at least STARTED and runs the
 * registered stop effects when it stops, the keys change, or this leaves the
 * composition.
 */
@Composable
fun LifecycleStartEffect(
    key1: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleStartEffectScope.() -> LifecycleStartEffectResult,
) = LifecycleStartEffectInternal(listOf(key1), lifecycleOwner, effects)

@Composable
fun LifecycleStartEffect(
    key1: Any?,
    key2: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleStartEffectScope.() -> LifecycleStartEffectResult,
) = LifecycleStartEffectInternal(listOf(key1, key2), lifecycleOwner, effects)

@Composable
fun LifecycleStartEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleStartEffectScope.() -> LifecycleStartEffectResult,
) = LifecycleStartEffectInternal(keys.toList(), lifecycleOwner, effects)

@Composable
private fun LifecycleResumeEffectInternal(
    keys: List<Any?>,
    lifecycleOwner: LifecycleOwner,
    effects: LifecycleResumeEffectScope.() -> LifecycleResumeEffectResult,
) {
    val currentEffects = rememberUpdatedState(effects)
    val combined = arrayOfNulls<Any?>(keys.size + 1)
    combined[0] = lifecycleOwner
    for (index in keys.indices) combined[index + 1] = keys[index]
    DisposableEffect(*combined) {
        val lifecycle = lifecycleOwner.lifecycle
        var active = false
        var generation = 0
        var disposers: List<() -> Unit> = emptyList()

        fun start() {
            if (active) return
            active = true
            val token = ++generation
            val builder = ResumeEffectScopeBuilder()
            val result = currentEffects.value.invoke(builder)
            if (!active || generation != token) {
                // The lifecycle paused/stopped re-entrantly while the effect body was running.
                for (dispose in result.effects) dispose()
                return
            }
            disposers = result.effects
        }

        fun stop() {
            if (!active) return
            active = false
            generation++
            val pending = disposers
            disposers = emptyList()
            for (dispose in pending) dispose()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                LifecycleEvent.ON_RESUME -> start()
                LifecycleEvent.ON_PAUSE, LifecycleEvent.ON_STOP, LifecycleEvent.ON_DESTROY -> stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(LifecycleState.RESUMED)) start()
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
        }
    }
}

/**
 * Runs [effects] while the lifecycle is RESUMED and runs the registered pause
 * effects when it pauses, the keys change, or this leaves the composition.
 */
@Composable
fun LifecycleResumeEffect(
    key1: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleResumeEffectScope.() -> LifecycleResumeEffectResult,
) = LifecycleResumeEffectInternal(listOf(key1), lifecycleOwner, effects)

@Composable
fun LifecycleResumeEffect(
    key1: Any?,
    key2: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleResumeEffectScope.() -> LifecycleResumeEffectResult,
) = LifecycleResumeEffectInternal(listOf(key1, key2), lifecycleOwner, effects)

@Composable
fun LifecycleResumeEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = checkNotNull(LocalLifecycleOwner.current) {
        "No LifecycleOwner was provided via LocalLifecycleOwner"
    },
    effects: LifecycleResumeEffectScope.() -> LifecycleResumeEffectResult,
) = LifecycleResumeEffectInternal(keys.toList(), lifecycleOwner, effects)
