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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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

import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

/**
 * Associates OpenGL offscreen pools with the renderer context that owns
 * their raw texture/framebuffer ids so context recovery can close them before
 * the old context is destroyed.
 */
internal object OpenGlContextTracker {
    private class Entry(val contextId: Long, val pool: OpenGlOffscreenFramePool)

    private val lock = reentrantLock()
    private val entries = ArrayList<Entry>()
    private var nextContextId = 0L
    private var currentContextId = 0L

    fun newContext(): Long = lock.withLock {
        nextContextId += 1L
        currentContextId = nextContextId
        currentContextId
    }

    fun currentContext(): Long = lock.withLock { currentContextId }

    fun register(pool: OpenGlOffscreenFramePool, contextId: Long) {
        if (contextId == 0L) return
        lock.withLock { entries.add(Entry(contextId, pool)) }
    }

    fun unregister(pool: OpenGlOffscreenFramePool) {
        lock.withLock { entries.removeAll { it.pool === pool } }
    }

    fun invalidate(contextId: Long) {
        if (contextId == 0L) return
        val affected = lock.withLock {
            if (currentContextId == contextId) currentContextId = 0L
            val matches = entries.filter { it.contextId == contextId }.map { it.pool }
            entries.removeAll { it.contextId == contextId }
            matches
        }
        for (pool in affected) runCatching { pool.close() }
    }
}
