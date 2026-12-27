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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Immutable

/**
 * A destination resolved from a [NavKey].
 *
 * [contentKey] identifies the content and decorator state across back-stack
 * changes. Entries that share a content key are treated as the same screen.
 */
@Immutable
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
