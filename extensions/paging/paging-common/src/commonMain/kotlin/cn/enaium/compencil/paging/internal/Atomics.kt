/*
 * Copyright 2023 The Android Open Source Project
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.paging.internal

import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.reentrantLock

internal class CopyOnWriteArrayList<T> : Iterable<T> {
    private val lock = reentrantLock()
    private var values: List<T> = emptyList()

    fun add(value: T): Boolean {
        lock.lock()
        try {
            values = values + value
            return true
        } finally {
            lock.unlock()
        }
    }

    fun remove(value: T): Boolean {
        lock.lock()
        try {
            val index = values.indexOf(value)
            if (index < 0) return false
            values = values.toMutableList().also { it.removeAt(index) }
            return true
        } finally {
            lock.unlock()
        }
    }

    override fun iterator(): Iterator<T> {
        lock.lock()
        try {
            return values.iterator()
        } finally {
            lock.unlock()
        }
    }
}

internal class AtomicInt(initialValue: Int) {
    private val delegate = atomic(initialValue)

    fun getAndIncrement(): Int = delegate.getAndIncrement()

    fun incrementAndGet(): Int = delegate.incrementAndGet()

    fun decrementAndGet(): Int = delegate.decrementAndGet()

    fun get(): Int = delegate.value
}

internal class AtomicBoolean(initialValue: Boolean) {
    private val delegate = atomic(initialValue)

    fun get(): Boolean = delegate.value

    fun set(value: Boolean) {
        delegate.value = value
    }

    fun compareAndSet(expect: Boolean, update: Boolean): Boolean {
        return delegate.compareAndSet(expect, update)
    }
}
