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
import cn.enaium.compencil.ui.BackEvent

data class WindowConfig(
    val title: String,
    val width: Int,
    val height: Int,
    val resizable: Boolean = true,
)

/** A platform entry point that creates a window and drives a UiComposition. */
interface ApplicationHost {

    fun run(config: WindowConfig, content: @Composable () -> Unit)
}

/**
 * Bridges the platform's back intent to the active window-scoped dispatcher.
 *
 * Hosts can call this from a platform callback thread. The result is delivered
 * on the window event-loop thread, where the UI composition lives, so callers
 * must marshal it back to their UI thread when presenting a fallback.
 */
interface PlatformBackBridge {

    /**
     * Enqueues a back intent. Returns false when no window is currently running
     * and the platform should apply its default behavior immediately.
     */
    fun dispatchBack(event: BackEvent, onResult: (Boolean) -> Unit): Boolean
}
