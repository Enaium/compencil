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

@file:OptIn(
    kotlin.ExperimentalStdlibApi::class,
    kotlin.experimental.ExperimentalNativeApi::class,
)

package cn.enaium.compencil.platform.sdl

import kotlin.concurrent.Volatile
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlin.native.concurrent.ThreadLocal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.channels.Channel

/**
 * Installs a main dispatcher for native targets that kotlinx.coroutines leaves
 * without one (Linux, Windows and Android Native). Apple targets keep their
 * Darwin main queue dispatcher.
 *
 * The dispatcher queues work for the SDL event-loop thread; [SdlMainLoop.enter]
 * and [SdlMainLoop.drain] are called by the host loop.
 */
@Suppress("DEPRECATION")
@EagerInitialization
private val initializeSdlNativeMainDispatcher: Unit = SdlNativeMainLoop.install()

@ThreadLocal
private var sdlMainLoopThread = false

internal fun isSdlMainLoopThread(): Boolean = sdlMainLoopThread

internal fun markSdlMainLoopThread(active: Boolean) {
    sdlMainLoopThread = active
}

/**
 * A queue-backed main dispatcher. [immediate] executes inline when already on
 * the SDL loop thread; [dispatch] always enqueues for the loop thread.
 */
internal class SdlMainDispatcher : MainCoroutineDispatcher() {
    private val queue = Channel<Runnable>(Channel.UNLIMITED)
    private val immediateDispatcher = SdlImmediateMainDispatcher(this)

    @Volatile
    private var pending = false

    override val immediate: MainCoroutineDispatcher
        get() = immediateDispatcher

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        enqueue(block)
    }

    internal fun enqueue(block: Runnable) {
        pending = true
        queue.trySend(block)
    }

    internal fun drain(maxTasks: Int) {
        var drained = 0
        while (drained < maxTasks) {
            val block = queue.tryReceive().getOrNull()
            if (block == null) {
                pending = false
                return
            }
            block.run()
            drained++
        }
    }

    internal fun hasPendingWork(): Boolean = pending

    override fun toString(): String = "Dispatchers.Main (Compencil SDL)"
}

private class SdlImmediateMainDispatcher(
    private val owner: SdlMainDispatcher,
) : MainCoroutineDispatcher() {
    override val immediate: MainCoroutineDispatcher
        get() = this

    override fun isDispatchNeeded(context: CoroutineContext): Boolean =
        !isSdlMainLoopThread()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        owner.enqueue(block)
    }

    override fun toString(): String = "Dispatchers.Main.immediate (Compencil SDL)"
}

private object SdlNativeMainLoop : SdlMainLoop {
    private val dispatcher = SdlMainDispatcher()

    @Volatile
    private var installed = false

    override fun install() {
        if (Platform.osFamily != OsFamily.LINUX &&
            Platform.osFamily != OsFamily.WINDOWS &&
            Platform.osFamily != OsFamily.ANDROID
        ) {
            return
        }
        if (installed) return
        installed = true
        if (hasUsableMainDispatcher()) return
        injectMain(dispatcher)
    }

    override fun enter() {
        markSdlMainLoopThread(true)
    }

    override fun drain(maxTasks: Int) {
        if (isSdlMainLoopThread()) dispatcher.drain(maxTasks)
    }

    override fun hasPendingWork(): Boolean =
        isSdlMainLoopThread() && dispatcher.hasPendingWork()

    override fun leave() {
        markSdlMainLoopThread(false)
    }
}

private fun hasUsableMainDispatcher(): Boolean =
    try {
        Dispatchers.Main.immediate.isDispatchNeeded(EmptyCoroutineContext)
        true
    } catch (_: NotImplementedError) {
        false
    } catch (_: IllegalStateException) {
        false
    }

@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
private fun injectMain(dispatcher: MainCoroutineDispatcher) {
    Dispatchers.injectMain(dispatcher)
}

internal actual fun sdlMainLoop(): SdlMainLoop =
    when (Platform.osFamily) {
        OsFamily.LINUX, OsFamily.WINDOWS, OsFamily.ANDROID -> SdlNativeMainLoop
        else -> NoopSdlMainLoop
    }
