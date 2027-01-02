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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel

/**
 * Runs [effect] after the current composition pass has finished applying.
 */
@GroupFreeComposable
@NonRestartableComposable
@Composable
fun SideEffect(effect: () -> Unit) {
    val scope = currentComposer.scope
    val pass = currentComposer.passId
    scope.recomposer.runAfterComposition {
        if (!scope.isDisposed && !scope.firstComposition && scope.passId == pass) effect()
    }
}

internal class DisposableEffectHolder : RememberObserver {

    var keys: List<Any?>? = null

    private var onDispose: (() -> Unit)? = null

    private var disposed = true

    private var generation = 0

    fun set(
        keys: List<Any?>,
        effect: () -> DisposableEffectResult,
        schedule: (() -> Unit) -> Unit,
    ) {
        dispose()
        this.keys = keys
        disposed = false
        onDispose = null
        val token = ++generation
        schedule {
            if (disposed || token != generation) return@schedule
            onDispose = effect().dispose
        }
    }

    fun dispose() {
        generation++
        if (disposed) return
        disposed = true
        val dispose = onDispose
        onDispose = null
        dispose?.invoke()
    }

    override fun onForgotten() = dispose()
}

/**
 * Runs [effect] when entering the composition and disposes its result when the
 * keys change or the composable leaves the composition.
 */
@Composable
fun DisposableEffect(key1: Any?, effect: DisposableEffectScope.() -> DisposableEffectResult) {
    val composer = currentComposer
    val holder = composer.remember { DisposableEffectHolder() }
    val keys = listOf(key1)
    if (holder.keys != keys) {
        holder.set(keys, { DisposableEffectScope().effect() }) { action ->
            composer.scope.recomposer.runAfterComposition(action)
        }
    }
}

@Composable
fun DisposableEffect(
    key1: Any?,
    key2: Any?,
    effect: DisposableEffectScope.() -> DisposableEffectResult,
) {
    val composer = currentComposer
    val holder = composer.remember { DisposableEffectHolder() }
    val keys = listOf(key1, key2)
    if (holder.keys != keys) {
        holder.set(keys, { DisposableEffectScope().effect() }) { action ->
            composer.scope.recomposer.runAfterComposition(action)
        }
    }
}

@Composable
fun DisposableEffect(
    vararg keys: Any?,
    effect: DisposableEffectScope.() -> DisposableEffectResult,
) {
    val composer = currentComposer
    val holder = composer.remember { DisposableEffectHolder() }
    val keyList = keys.toList()
    if (holder.keys != keyList) {
        holder.set(keyList, { DisposableEffectScope().effect() }) { action ->
            composer.scope.recomposer.runAfterComposition(action)
        }
    }
}

class DisposableEffectScope internal constructor() {

    fun onDispose(onDisposeEffect: () -> Unit): DisposableEffectResult =
        DisposableEffectResult(onDisposeEffect)
}

class DisposableEffectResult internal constructor(
    internal val dispose: () -> Unit,
)

internal class LaunchedEffectHolder(var key: List<Any?>? = null) : RememberObserver {

    var singleKey: Any? = null

    var hasSingleKey: Boolean = false

    var job: Job? = null

    var generation: Int = 0

    var disposed: Boolean = false

    fun dispose() {
        if (disposed) return
        disposed = true
        job?.cancel()
        job = null
    }

    override fun onForgotten() = dispose()
}

/**
 * Launches [block] in the composition's effect scope whenever a key changes.
 */
@Composable
fun LaunchedEffect(key1: Any?, block: suspend CoroutineScope.() -> Unit) {
    val composer = currentComposer
    val scope = composer.scope
    val holder = remember { LaunchedEffectHolder() }
    if (!holder.hasSingleKey || holder.singleKey != key1 || holder.job == null) {
        holder.job?.cancel()
        holder.hasSingleKey = true
        holder.singleKey = key1
        holder.key = null
        val generation = ++holder.generation
        scope.recomposer.runAfterComposition {
            if (!holder.disposed && generation == holder.generation) {
                holder.job = scope.recomposer.launchEffect(block)
            }
        }
    }
}

@Composable
fun LaunchedEffect(key1: Any?, key2: Any?, block: suspend CoroutineScope.() -> Unit) {
    val keys = listOf(key1, key2)
    @Suppress("UNCHECKED_CAST")
    LaunchedEffect(keys, block)
}

@Composable
fun LaunchedEffect(
    vararg keys: Any?,
    block: suspend CoroutineScope.() -> Unit,
) {
    val composer = currentComposer
    val scope = composer.scope
    val holder = remember { LaunchedEffectHolder() }
    val keyList = keys.toList()
    if (holder.key != keyList || holder.job == null) {
        holder.job?.cancel()
        holder.hasSingleKey = false
        holder.key = keyList
        val generation = ++holder.generation
        scope.recomposer.runAfterComposition {
            if (!holder.disposed && generation == holder.generation) {
                holder.job = scope.recomposer.launchEffect(block)
            }
        }
    }
}

private class RememberedCoroutineScope(val scope: CoroutineScope) : RememberObserver {
    override fun onForgotten() = scope.cancel()
}

/**
 * Returns a coroutine scope tied to the lifetime of the current composition.
 */
@Composable
fun rememberCoroutineScope(): CoroutineScope {
    val composer = currentComposer
    return composer.remember { RememberedCoroutineScope(composer.scope.recomposer.createCoroutineScope()) }.scope
}
