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
