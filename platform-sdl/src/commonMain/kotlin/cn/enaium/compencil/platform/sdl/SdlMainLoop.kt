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

package cn.enaium.compencil.platform.sdl

/**
 * Hooks the SDL event loop into the platform's main coroutine dispatcher.
 *
 * JVM/Android hosts with a platform Main dispatcher, and browser targets, keep
 * their existing dispatcher. On non-Darwin native targets Compencil installs an
 * SDL-loop main dispatcher so `Dispatchers.Main.immediate` and `viewModelScope`
 * run on the window loop thread instead of falling back to
 * `Dispatchers.Default`.
 */
internal interface SdlMainLoop {
    /** Installs the platform main dispatcher when the runtime lacks one. */
    fun install() = Unit

    /** Marks the calling thread as the active SDL main-loop thread. */
    fun enter() = Unit

    /** Executes pending main-dispatcher tasks on the loop thread. */
    fun drain(maxTasks: Int = 256) = Unit

    /** Whether the loop should skip waiting to drain queued main tasks. */
    fun hasPendingWork(): Boolean = false

    /** Clears the main-loop thread marker when the loop exits. */
    fun leave() = Unit
}

internal object NoopSdlMainLoop : SdlMainLoop

internal expect fun sdlMainLoop(): SdlMainLoop
