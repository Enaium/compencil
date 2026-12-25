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

/**
 * Observes state reads per target and reports changes through [onCommit].
 *
 * This is the lightweight counterpart of Compose's `SnapshotStateObserver`:
 * call [observeReads] while evaluating a target, then call [drainChanges] (or
 * [notifyObjectsInitialized]) after a state change to notify affected targets.
 */
class SnapshotStateObserver(
    private val onCommit: (context: Any?, apply: () -> Unit) -> Unit = { _, apply -> apply() },
) {

    private class Scope(
        val target: Any?,
        var onChanged: (Any?) -> Unit,
        val reads: LinkedHashSet<Any> = LinkedHashSet(),
        var pending: Boolean = false,
    )

    private val scopes = LinkedHashMap<Any?, Scope>()
    private val invalid = LinkedHashSet<Scope>()
    private var currentScope: Scope? = null
    private var started = false
    private var readHandle: ObserverHandle? = null
    private var writeHandle: ObserverHandle? = null

    /** Starts observing state reads and writes. Safe to call repeatedly. */
    fun start() {
        if (started) return
        started = true
        readHandle = Snapshot.observe(
            readObserver = { state ->
                currentScope?.reads?.add(state)
            },
        )
        writeHandle = Snapshot.observe(
            writeObserver = { state ->
                for (scope in scopes.values) {
                    if (state in scope.reads && invalid.add(scope)) scope.pending = true
                }
            },
        )
    }

    /** Stops observing. Existing scopes remain queryable until [clear]. */
    fun stop() {
        if (!started) return
        started = false
        readHandle?.close()
        writeHandle?.close()
        readHandle = null
        writeHandle = null
        invalid.clear()
        scopes.values.forEach { it.pending = false }
    }

    /** Discards all recorded read sets and pending notifications. */
    fun clear() {
        scopes.clear()
        invalid.clear()
        currentScope = null
    }

    /**
     * Evaluates [block] for [target] and records the state objects it reads.
     * [onChanged] receives the target when any of those states changes.
     */
    fun <T> observeReads(target: T, onChanged: (T) -> Unit, block: () -> Unit) {
        if (!started) start()
        val key: Any? = target
        val scope = scopes.getOrPut(key) { Scope(key, { onChanged(target) }) }
        scope.onChanged = { onChanged(target) }
        scope.reads.clear()
        val previous = currentScope
        currentScope = scope
        try {
            block()
        } finally {
            currentScope = previous
        }
    }

    /** Sends pending apply notifications and drains all changed targets. */
    fun notifyObjectsInitialized() {
        Snapshot.sendApplyNotifications()
        drainChanges()
    }

    /** Invokes change callbacks for targets invalidated since the last drain. */
    fun drainChanges() {
        if (invalid.isEmpty()) return
        val pending = invalid.toList()
        invalid.clear()
        for (scope in pending) {
            if (!scope.pending) continue
            scope.pending = false
            onCommit(scope.target) { scope.onChanged(scope.target) }
        }
    }

    /** Returns true when a target has a pending callback. */
    fun hasPendingChanges(): Boolean = invalid.isNotEmpty()
}
