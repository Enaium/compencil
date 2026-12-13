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

package cn.enaium.compencil.ui

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** The edge from which a predictive back gesture entered. */
enum class BackEdge {
    Left,
    Right,
    Unknown,
}

/**
 * A platform-independent back intent.
 *
 * Platform integrations may provide gesture progress and the edge that started
 * the gesture. A regular button/key back uses the default completed event.
 */
data class BackEvent(
    val progress: Float = 1f,
    val edge: BackEdge = BackEdge.Unknown,
    val touchX: Float = 0f,
    val touchY: Float = 0f,
)

enum class BackResult {
    Consumed,
    NotConsumed,
}

/** A registered back callback. The dispatcher only invokes enabled entries. */
fun interface BackHandlerEntry {
    val enabled: Boolean
        get() = true

    fun onBack(event: BackEvent): BackResult
}

/** A handler that can receive the lifecycle of a predictive back gesture. */
interface PredictiveBackHandler : BackHandlerEntry {
    fun onBackStarted(event: BackEvent) {}

    fun onBackProgressed(event: BackEvent) {}

    fun onBackCancelled() {}

    fun onBackCommitted() {}
}

/** Removes a handler from a [BackDispatcher]. */
fun interface DisposableHandle {
    fun dispose()
}

/**
 * Window-scoped back event registry. Navigation libraries can register an
 * ordinary [BackHandlerEntry]; they do not need to depend on a navigation
 * implementation inside the UI runtime.
 *
 * A predictive gesture starts at most one session. [dispatchBackStarted]
 * returns true only when the most recent enabled handler implements
 * [PredictiveBackHandler] and accepted the gesture. Progress, cancellation and
 * commit then apply to that captured handler, so a handler registered during
 * the gesture cannot steal it.
 */
interface BackDispatcher {
    fun register(entry: BackHandlerEntry): DisposableHandle

    /** Dispatches a completed back intent through the enabled handler chain. */
    fun dispatchBack(event: BackEvent = BackEvent()): BackResult

    /**
     * Starts a predictive gesture if the topmost enabled handler supports it.
     * Returns false when the platform should use a normal [dispatchBack] on
     * release instead.
     */
    fun dispatchBackStarted(event: BackEvent): Boolean

    /** Reports gesture progress to the captured predictive handler. */
    fun dispatchBackProgressed(event: BackEvent)

    /** Cancels the current predictive gesture and rolls its preview back. */
    fun dispatchBackCancelled()

    /**
     * Commits the current predictive gesture. Returns [BackResult.NotConsumed]
     * when no predictive session is active.
     */
    fun dispatchBackCommitted(): BackResult

    val hasEnabledHandlers: Boolean
}

/** Provides the dispatcher for the current window/composition. */
interface BackDispatcherOwner {
    val backDispatcher: BackDispatcher
}

/**
 * The dispatcher supplied by [UiComposition]. Applications outside a
 * composition can use [UiComposition.backDispatcher] directly.
 */
val LocalBackDispatcher = staticCompositionLocalOf<BackDispatcher?> { null }

internal class BackDispatcherImpl : BackDispatcher {

    private val entries = ArrayList<BackHandlerEntry>()
    private var predictiveHandler: PredictiveBackHandler? = null

    override val hasEnabledHandlers: Boolean get() = entries.any { it.enabled }

    override fun register(entry: BackHandlerEntry): DisposableHandle {
        entries.add(entry)
        return DisposableHandle {
            if (entries.remove(entry) && predictiveHandler === entry) {
                predictiveHandler = null
                entry.onBackCancelled()
            }
        }
    }

    override fun dispatchBack(event: BackEvent): BackResult {
        // Snapshot so a handler can register or dispose handlers while it is
        // running without changing the set observed by this dispatch.
        val snapshot = entries.toList()
        for (index in snapshot.indices.reversed()) {
            val entry = snapshot[index]
            if (!entry.enabled) continue
            if (entry.onBack(event) == BackResult.Consumed) return BackResult.Consumed
        }
        return BackResult.NotConsumed
    }

    override fun dispatchBackStarted(event: BackEvent): Boolean {
        // A second start cancels the preview that was never committed.
        dispatchBackCancelled()
        val entry = entries.lastOrNull { it.enabled } ?: return false
        val predictive = entry as? PredictiveBackHandler ?: return false
        predictiveHandler = predictive
        try {
            predictive.onBackStarted(event)
        } catch (error: Throwable) {
            predictiveHandler = null
            throw error
        }
        return true
    }

    override fun dispatchBackProgressed(event: BackEvent) {
        val handler = activePredictiveHandler() ?: return
        handler.onBackProgressed(event)
    }

    override fun dispatchBackCancelled() {
        val handler = predictiveHandler ?: return
        predictiveHandler = null
        handler.onBackCancelled()
    }

    override fun dispatchBackCommitted(): BackResult {
        val handler = activePredictiveHandler() ?: return BackResult.NotConsumed
        predictiveHandler = null
        handler.onBackCommitted()
        return BackResult.Consumed
    }

    private fun activePredictiveHandler(): PredictiveBackHandler? {
        val handler = predictiveHandler ?: return null
        if (!handler.enabled) {
            predictiveHandler = null
            handler.onBackCancelled()
            return null
        }
        return handler
    }

    internal fun clear() {
        val handler = predictiveHandler
        predictiveHandler = null
        handler?.onBackCancelled()
        entries.clear()
    }
}

/**
 * Registers [onBack] for the lifetime of the current composition entry.
 *
 * The handler is registered after the composition effect is applied. It is
 * removed automatically when the composable leaves the composition. The
 * most recently registered enabled handler has priority.
 */
@Composable
fun BackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
) {
    val dispatcher = LocalBackDispatcher.current ?: return
    val enabledState = rememberUpdatedState(enabled)
    val callback = rememberUpdatedState(onBack)
    val entry = remember(dispatcher) {
        object : BackHandlerEntry {
            override val enabled: Boolean get() = enabledState.value
            override fun onBack(event: BackEvent): BackResult {
                callback.value()
                return BackResult.Consumed
            }
        }
    }
    DisposableEffect(dispatcher, entry) {
        val registration = dispatcher.register(entry)
        onDispose { registration.dispose() }
    }
}
