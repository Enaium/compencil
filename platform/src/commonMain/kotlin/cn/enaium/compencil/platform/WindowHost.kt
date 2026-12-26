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

package cn.enaium.compencil.platform

import cn.enaium.compencil.runtime.Composable

/**
 * A live window owned by a [WindowHost].
 *
 * Each session owns a window-scoped composition, so content, focus, saved
 * state, and rendering are independent from other windows in the same host.
 * Methods that touch content must be called on the host's UI thread.
 */
interface WindowSession : AutoCloseable {

    /** Host-assigned identifier, unique for the lifetime of the host. */
    val id: Long

    /** The window's current configuration. */
    val config: WindowConfig

    /** False after [close] has been called or the user dismissed the window. */
    val isOpen: Boolean

    /**
     * Applies a new title, size, and resize hint to this open window. Web hosts
     * treat the size as a logical canvas viewport capped by the browser window
     * unless the host is configured to fill the viewport; SDL hosts resize the
     * native window.
     */
    fun updateConfig(config: WindowConfig)

    /** Replaces only this window's content. */
    fun setContent(content: @Composable () -> Unit)

    /** Closes this window and releases its composition; other windows keep running. */
    override fun close()
}

/**
 * A host that can own multiple independent windows.
 *
 * [WebApplicationHost][cn.enaium.compencil.platform.web.WebApplicationHost]
 * implements this directly. SDL applications use
 * [SdlWindowHost][cn.enaium.compencil.platform.sdl.SdlWindowHost] for
 * multi-window sessions; [ApplicationHost.run] remains the single-window entry
 * point on both hosts.
 */
interface WindowHost : AutoCloseable {

    /** Snapshot of currently open windows in creation order. */
    val windows: List<WindowSession>

    /**
     * Opens a new window and starts its window-scoped composition. The returned
     * session can update configuration or content and close independently of
     * other windows. Opening a window on a host without a running event loop
     * requires calling the host's run loop afterwards (SDL) or starts a
     * browser animation loop immediately (Web).
     */
    fun openWindow(config: WindowConfig, content: @Composable () -> Unit): WindowSession

    /** Closes every window in this host. */
    fun closeAll()

    override fun close() = closeAll()
}
