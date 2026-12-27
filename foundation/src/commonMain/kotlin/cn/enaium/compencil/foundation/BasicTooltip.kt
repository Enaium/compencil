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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LiveRegionMode
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.detectTapGestures
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.semantics
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume

/** Priority used to serialize foundation mutations such as tooltip visibility. */
enum class MutatePriority {
    Default,
    UserInput,
    PreventUserInput,
}

/** Serializes mutations with optional priority boundaries. */
class MutatorMutex {

    private val mutex = Mutex()
    private var activeJob: Job? = null
    private var activePriority: Int = Int.MIN_VALUE

    /** Runs [block] exclusively. */
    suspend fun <R> mutate(
        priority: MutatePriority = MutatePriority.Default,
        block: suspend () -> R,
    ): R = coroutineScope {
        val job = coroutineContext[Job]
        val active = activeJob
        if (job != null && active != null && active !== job && priority.ordinal >= activePriority) {
            active.cancel()
        }
        mutex.withLock {
            if (job != null) {
                activeJob = job
                activePriority = priority.ordinal
            }
            try {
                block()
            } finally {
                if (activeJob === job) {
                    activeJob = null
                    activePriority = Int.MIN_VALUE
                }
            }
        }
    }

    /** Runs [block] with [receiver] exclusively. */
    suspend fun <T, R> mutateWith(
        receiver: T,
        priority: MutatePriority = MutatePriority.Default,
        block: suspend T.() -> R,
    ): R = mutate(priority) {
        receiver.block()
    }

    /** Attempts to run [block] without suspending. */
    fun tryMutate(block: () -> Unit): Boolean {
        if (!mutex.tryLock()) return false
        return try {
            block()
            true
        } finally {
            mutex.unlock()
        }
    }
}

/** Visibility state for [BasicTooltipBox]. */
interface BasicTooltipState {
    val isVisible: Boolean
    val isPersistent: Boolean
    suspend fun show(mutatePriority: MutatePriority = MutatePriority.Default)
    fun dismiss()
    fun onDispose()
}

private class BasicTooltipStateImpl(
    initialIsVisible: Boolean,
    override val isPersistent: Boolean,
    private val mutatorMutex: MutatorMutex,
) : BasicTooltipState {

    private var visible by mutableStateOf(initialIsVisible)
    private var dismissContinuation: CancellableContinuation<Unit>? = null

    override val isVisible: Boolean get() = visible

    override suspend fun show(mutatePriority: MutatePriority) {
        mutatorMutex.mutate(mutatePriority) {
            val awaitDismiss: suspend () -> Unit = {
                suspendCancellableCoroutine { continuation ->
                    visible = true
                    dismissContinuation = continuation
                    continuation.invokeOnCancellation {
                        if (dismissContinuation === continuation) dismissContinuation = null
                    }
                }
            }
            try {
                if (isPersistent) {
                    awaitDismiss()
                } else {
                    withTimeoutOrNull(BasicTooltipDefaults.TooltipDuration) { awaitDismiss() }
                }
            } finally {
                visible = false
                dismissContinuation = null
            }
        }
    }

    override fun dismiss() {
        visible = false
        val continuation = dismissContinuation
        dismissContinuation = null
        if (continuation != null && continuation.isActive) continuation.resume(Unit)
    }

    override fun onDispose() {
        dismiss()
    }
}

/** Default values for foundation tooltips. */
object BasicTooltipDefaults {
    const val TooltipDuration: Long = 1500L
    val GlobalMutatorMutex: MutatorMutex = MutatorMutex()
}

/** Creates a [BasicTooltipState] for use with [BasicTooltipBox]. */
fun BasicTooltipState(
    initialIsVisible: Boolean = false,
    isPersistent: Boolean = true,
    mutatorMutex: MutatorMutex = BasicTooltipDefaults.GlobalMutatorMutex,
): BasicTooltipState = BasicTooltipStateImpl(initialIsVisible, isPersistent, mutatorMutex)

/** Remembers a [BasicTooltipState]. */
@Composable
fun rememberBasicTooltipState(
    initialIsVisible: Boolean = false,
    isPersistent: Boolean = true,
    mutatorMutex: MutatorMutex = BasicTooltipDefaults.GlobalMutatorMutex,
): BasicTooltipState = remember(isPersistent, mutatorMutex) {
    BasicTooltipState(initialIsVisible, isPersistent, mutatorMutex)
}

/**
 * Shows [tooltip] in a popup anchored to [content] while [state] is visible.
 *
 * Hovering or focusing the content shows non-persistent tooltips for
 * [BasicTooltipDefaults.TooltipDuration] when user input is enabled.
 */
@Composable
fun BasicTooltipBox(
    positionProvider: PopupPositionProvider,
    tooltip: @Composable () -> Unit,
    state: BasicTooltipState,
    modifier: Modifier = Modifier,
    focusable: Boolean = true,
    enableUserInput: Boolean = true,
    propagateMinConstraints: Boolean = false,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    var trigger = modifier
    if (enableUserInput) {
        trigger = trigger
            .hoverable(interactionSource = interactionSource)
            .pointerInput(state) {
                detectTapGestures(
                    onLongPress = {
                        scope.launch { state.show(MutatePriority.UserInput) }
                    },
                )
            }
            .semantics {
                onLongClick {
                    scope.launch { state.show(MutatePriority.UserInput) }
                }
            }
    }
    val hovered = interactionSource.isHovered.value
    val wasActive = remember { mutableStateOf(false) }
    LaunchedEffect(enableUserInput, hovered) {
        if (!enableUserInput) return@LaunchedEffect
        if (hovered) {
            wasActive.value = true
            state.show(MutatePriority.UserInput)
        } else if (wasActive.value) {
            wasActive.value = false
            state.dismiss()
        }
    }
    DisposableEffect(state) {
        onDispose { state.onDispose() }
    }
    Box(
        modifier = trigger,
        propagateMinConstraints = propagateMinConstraints,
    ) {
        if (state.isVisible) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { state.dismiss() },
                properties = PopupProperties(
                    focusable = focusable,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                Box(
                    Modifier.semantics {
                        liveRegion = LiveRegionMode.Assertive
                        paneTitle = "Tooltip"
                    },
                ) {
                    tooltip()
                }
            }
        }
        content()
    }
}
