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

import cn.enaium.compencil.platform.SemanticsAccessibilityTree
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.sdl.SDLWindow

internal interface SdlAccessibilityBridge : AutoCloseable {
    /** Whether the host currently has an accessibility consumer requesting the virtual tree. */
    val requiresSync: Boolean get() = true

    /** Returns true once after a previously inactive host requested its first tree. */
    fun consumeSyncRequest(): Boolean = false

    /** The retained in-process tree for fallback bridges, or null for native system bridges. */
    val inProcessTree: SemanticsAccessibilityTree? get() = null

    fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int)

    /** Routes accessibility actions onto the composition's UI thread. */
    fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {}

    /** Polls platform action requests from the host frame loop when needed. */
    fun poll() {}
}

/**
 * Hosts without a native accessibility API retain the latest semantics tree
 * in-process. Actions still dispatch onto the SDL UI thread through the
 * registered dispatcher; system assistive technologies cannot discover this
 * tree because it is not published to the platform accessibility service.
 */
internal class InProcessSdlAccessibilityBridge : SdlAccessibilityBridge {
    private val tree = SemanticsAccessibilityTree()

    override val inProcessTree: SemanticsAccessibilityTree get() = tree

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        tree.update(root, pixelWidth, pixelHeight)
    }

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        tree.setActionDispatcher(dispatcher)
    }

    override fun close() {
        tree.clear()
    }
}

internal expect fun createSdlAccessibilityBridge(window: SDLWindow): SdlAccessibilityBridge?
