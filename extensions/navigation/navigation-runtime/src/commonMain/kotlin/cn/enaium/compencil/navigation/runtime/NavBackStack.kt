/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.runtime.mutableStateOf

/**
 * An observable mutable back stack of [NavKey] values.
 *
 * Reads of [size], indexed values, and derived collection operations subscribe
 * the calling composition to changes. Every structural mutation invalidates
 * those subscribers.
 */
class NavBackStack<T : NavKey> internal constructor(
    private val base: MutableList<T>,
) : AbstractMutableList<T>() {

    private var version by mutableStateOf(0L)

    constructor() : this(ArrayList())

    constructor(vararg elements: T) : this(elements.toMutableList())

    override val size: Int
        get() {
            observe()
            return base.size
        }

    override fun get(index: Int): T {
        observe()
        return base[index]
    }

    override fun add(index: Int, element: T) {
        base.add(index, element)
        bump()
    }

    override fun removeAt(index: Int): T {
        observe()
        return base.removeAt(index).also { bump() }
    }

    override fun set(index: Int, element: T): T {
        observe()
        return base.set(index, element).also { bump() }
    }

    override fun clear() {
        if (base.isEmpty()) return
        base.clear()
        bump()
    }

    override fun addAll(index: Int, elements: Collection<T>): Boolean {
        if (elements.isEmpty()) return false
        observe()
        val changed = base.addAll(index, elements)
        if (changed) bump()
        return changed
    }

    override fun removeAll(elements: Collection<T>): Boolean {
        if (base.isEmpty() || elements.isEmpty()) return false
        observe()
        val changed = base.removeAll(elements.toSet())
        if (changed) bump()
        return changed
    }

    override fun retainAll(elements: Collection<T>): Boolean {
        if (base.isEmpty()) return false
        observe()
        val changed = base.retainAll(elements.toSet())
        if (changed) bump()
        return changed
    }

    private fun observe() {
        @Suppress("UNUSED_VARIABLE")
        val observed = version
    }

    private fun bump() {
        version++
    }
}
