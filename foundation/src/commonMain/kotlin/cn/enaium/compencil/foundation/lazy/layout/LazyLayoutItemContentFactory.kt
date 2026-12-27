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

package cn.enaium.compencil.foundation.lazy.layout

import cn.enaium.compencil.runtime.Composable

/**
 * Supplies item metadata and content for a custom lazy layout.
 */
interface LazyLayoutItemProvider {

    val itemCount: Int

    fun getKey(index: Int): Any

    fun getContentType(index: Int): Any? = null

    /** Index of [key], or -1 when the key is not currently present. */
    fun getIndex(key: Any): Int = -1

    @Composable
    fun Item(index: Int, key: Any)
}

/**
 * Caches composable item lambdas produced by a [LazyLayoutItemProvider] so
 * custom lazy layouts can keep item content stable across measure passes.
 */
class LazyLayoutItemContentFactory(
    private val itemProvider: () -> LazyLayoutItemProvider,
    private val content: @Composable (index: Int, key: Any, contentType: Any?) -> Unit,
) {

    private inner class Entry(
        var index: Int,
        val key: Any,
        var contentType: Any?,
    ) {
        val lambda: @Composable () -> Unit = { content(index, key, contentType) }
    }

    private val cache = HashMap<Any, Entry>()

    /** Returns a stable composable lambda for [key] at [index]. */
    fun getContent(index: Int, key: Any, contentType: Any?): @Composable () -> Unit {
        val entry = cache[key]
        if (entry != null) {
            entry.index = index
            entry.contentType = contentType
            return entry.lambda
        }
        return Entry(index, key, contentType).also { cache[key] = it }.lambda
    }

    /** Drops cached item lambdas after the item provider changes. */
    fun clearCache() {
        cache.clear()
    }

    /** Returns the provider's item count for convenience. */
    val itemCount: Int get() = itemProvider().itemCount
}
