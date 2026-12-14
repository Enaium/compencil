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

package cn.enaium.compencil.paging.testing.internal

import kotlinx.atomicfu.atomic

internal class AtomicInt(initialValue: Int) {
    private val delegate = atomic(initialValue)

    fun get(): Int = delegate.value

    fun set(value: Int) {
        delegate.value = value
    }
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

internal class AtomicRef<T>(initialValue: T) {
    private val delegate = atomic(initialValue)

    fun get(): T = delegate.value

    fun set(value: T) {
        delegate.value = value
    }

    fun getAndSet(value: T): T = delegate.getAndSet(value)
}
