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

private class MovableContentHolder : RememberObserver {

    val table = SlotTable()
    var depth = 0
    var lastInvocationToken: Any? = null
    private var disposed = false

    fun enter(): Boolean {
        if (disposed || depth > 0) return false
        depth++
        table.reset()
        currentComposer.pushMovableTable(table)
        return true
    }

    fun disposeIfIdle() {
        if (disposed || depth > 0) return
        table.dispose()
        lastInvocationToken = null
    }

    fun exit(entered: Boolean) {
        if (!entered) return
        depth--
        try {
            currentComposer.popMovableTable()
        } finally {
            table.finishPass()
        }
    }

    override fun onForgotten() {
        if (disposed) return
        disposed = true
        table.dispose()
        lastInvocationToken = null
    }
}

private class MovableInvocationObserver(
    private val holder: MovableContentHolder,
) : RememberObserver {

    val token = Any()

    fun markInvoked() {
        holder.lastInvocationToken = token
    }

    override fun onForgotten() {
        // Dispose only when this is still the latest invocation site. If the same
        // movable content was re-invoked at another site this pass, retain its table.
        if (holder.lastInvocationToken === token) holder.disposeIfIdle()
    }
}

/**
 * Creates a composable lambda whose remembered slot state moves with the
 * lambda when it is invoked from a different call site. This is the runtime
 * foundation used by navigation and layout transitions that relocate content
 * without losing its retained state.
 */
@Composable
fun <T> movableContentOf(content: @Composable (T) -> Unit): @Composable (T) -> Unit {
    val holder = remember { MovableContentHolder() }
    return remember(holder, content) {
        val movable: @Composable (T) -> Unit = { value ->
            val invocation = remember { MovableInvocationObserver(holder) }
            invocation.markInvoked()
            val entered = holder.enter()
            try {
                content(value)
            } finally {
                holder.exit(entered)
            }
        }
        movable
    }
}

/**
 * Creates a movable composable lambda with an extension receiver.
 */
@Composable
fun <R, T> movableContentWithReceiverOf(content: @Composable R.(T) -> Unit): @Composable R.(T) -> Unit {
    val holder = remember { MovableContentHolder() }
    return remember(holder, content) {
        val movable: @Composable R.(T) -> Unit = { value ->
            val invocation = remember { MovableInvocationObserver(holder) }
            invocation.markInvoked()
            val entered = holder.enter()
            try {
                content(value)
            } finally {
                holder.exit(entered)
            }
        }
        movable
    }
}
