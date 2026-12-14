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

import cn.enaium.compencil.runtime.Composable

/**
 * A destination resolved from a [NavKey].
 *
 * [contentKey] identifies the content and decorator state across back-stack
 * changes. Entries that share a content key are treated as the same screen.
 */
class NavEntry<T : Any>(
    private val key: T,
    val contentKey: Any = defaultContentKey(key),
    val metadata: Map<String, Any> = emptyMap(),
    private val content: @Composable (T) -> Unit,
) {

    constructor(navEntry: NavEntry<T>, content: @Composable (T) -> Unit) : this(
        key = navEntry.key,
        contentKey = navEntry.contentKey,
        metadata = navEntry.metadata,
        content = content,
    )

    /** Invokes the destination content with the key that created this entry. */
    @Composable
    fun Content() {
        content(key)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as NavEntry<*>
        return key == other.key &&
            contentKey == other.contentKey &&
            metadata == other.metadata &&
            content === other.content
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + contentKey.hashCode()
        result = 31 * result + metadata.hashCode()
        result = 31 * result + content.hashCode()
        return result
    }

    override fun toString(): String =
        "NavEntry(key=$key, contentKey=$contentKey, metadata=$metadata, content=$content)"
}

@PublishedApi
internal fun defaultContentKey(key: Any): Any = "$key:${key::class}"
