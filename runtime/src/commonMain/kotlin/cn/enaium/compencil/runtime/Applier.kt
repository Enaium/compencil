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
 * Applies composition tree mutations to a retained node structure.
 *
 * Custom hosts can use an applier for non-UI trees while sharing the
 * composition runtime. The UI host uses its own retained-tree integration.
 */
interface Applier<N> {

    /** The node currently receiving inserted or removed children. */
    val current: N

    fun onBeginChanges() {}

    fun onEndChanges() {}

    fun insertTopDown(index: Int, instance: N) {}

    fun insertBottomUp(index: Int, instance: N) {}

    fun remove(index: Int, count: Int)

    fun move(from: Int, to: Int, count: Int)

    fun down(node: N)

    fun up()

    fun clear()
}

/** Base applier that maintains a node stack and delegates child mutations. */
abstract class AbstractApplier<N : Any>(
    root: N,
) : Applier<N> {

    private val stack = ArrayList<N>(8).also { it.add(root) }

    final override val current: N
        get() = stack.last()

    protected val root: N
        get() = stack[0]

    override fun down(node: N) {
        stack.add(node)
    }

    override fun up() {
        check(stack.size > 1) { "Cannot call up() past the applier root" }
        stack.removeAt(stack.lastIndex)
    }

    override fun clear() {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    /** Inserts a node at [index] in the current parent. */
    abstract override fun insertTopDown(index: Int, instance: N)

    abstract override fun insertBottomUp(index: Int, instance: N)

    abstract override fun remove(index: Int, count: Int)

    abstract override fun move(from: Int, to: Int, count: Int)
}
