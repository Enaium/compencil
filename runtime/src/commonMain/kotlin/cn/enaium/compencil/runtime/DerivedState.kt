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

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private class DerivedStateImpl<T>(
    private val calculation: () -> T,
) : State<T> {

    private var cached: T? = null

    private var valid = false

    private var dependencies: List<Any> = emptyList()

    private var versions: IntArray = IntArray(0)

    override val value: T
        get() {
            if (Snapshot.current is MutableSnapshot) {
                // Do not let a transaction-local value leak into the global
                // derived cache. Reads still flow to the enclosing observer.
                return calculate()
            }
            if (!valid || dependenciesChanged()) {
                compute()
            }
            // A cached read still depends on the same states; forward them so
            // the enclosing composition scope is invalidated by changes.
            dependencies.forEach { notifyStateRead(it) }
            @Suppress("UNCHECKED_CAST")
            return cached as T
        }

    private fun calculate(): T {
        val previous = SnapshotObservation.readObserver
        SnapshotObservation.readObserver = { state -> previous?.invoke(state) }
        try {
            return calculation()
        } finally {
            SnapshotObservation.readObserver = previous
        }
    }

    private fun dependenciesChanged(): Boolean {
        for (index in dependencies.indices) {
            val dependency = dependencies[index]
            if (dependency is SnapshotStateRecord && dependency.version != versions[index]) {
                return true
            }
        }
        return false
    }

    private fun compute() {
        val found = LinkedHashSet<Any>()
        val previous = SnapshotObservation.readObserver
        SnapshotObservation.readObserver = { state ->
            found.add(state)
            previous?.invoke(state)
        }
        try {
            cached = calculation()
        } finally {
            SnapshotObservation.readObserver = previous
        }
        dependencies = found.toList()
        versions = IntArray(dependencies.size) { index ->
            (dependencies[index] as? SnapshotStateRecord)?.version ?: 0
        }
        valid = true
    }
}

/**
 * Creates a state derived from other states. The calculation is re-executed
 * lazily after any dependency changes.
 */
fun <T> derivedStateOf(calculation: () -> T): State<T> = DerivedStateImpl(calculation)

/**
 * Emits the result of [block] whenever one of the states read by [block]
 * changes. Values equal to the previous emission are skipped.
 */
fun <T> snapshotFlow(block: () -> T): Flow<T> = flow {
    var hasPrevious = false
    var previous: T? = null
    while (true) {
        val dependencies = LinkedHashSet<Any>()
        val changed = CompletableDeferred<Unit>()
        val written = LinkedHashSet<Any>()
        val writeHandle = Snapshot.observe(
            writeObserver = { state ->
                written.add(state)
                if (dependencies.contains(state)) changed.complete(Unit)
            },
        )
        try {
            val readHandle = Snapshot.observe(readObserver = { dependencies.add(it) })
            val value = try {
                block()
            } finally {
                readHandle.close()
            }
            if (!hasPrevious || previous != value) {
                emit(value)
                previous = value
                hasPrevious = true
            }
            if (changed.isCompleted || written.any { dependencies.contains(it) }) continue
            changed.await()
        } finally {
            writeHandle.close()
        }
    }
}

/**
 * Creates a lightweight computed state. Unlike [derivedStateOf], the
 * calculation is evaluated on every read and its result is never cached. This
 * is intended for cheap predicates and filtered values driven by rapidly
 * changing state.
 */
fun <T> computedStateOf(calculation: () -> T): State<T> = object : State<T> {
    override val value: T
        get() = calculation()
}
