/*
 * Copyright © 2026 Coil Contributors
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

package cn.enaium.compencil.coil.memory

import kotlin.jvm.JvmOverloads

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.PlatformContext

/** An LRU cache of decoded images. */
interface MemoryCache {

    /** Current size in bytes. */
    val size: Long

    /** Maximum size in bytes. */
    var maxSize: Long

    /** Maximum size this cache was created with. */
    val initialMaxSize: Long

    /** Keys currently present. */
    val keys: Set<Key>

    operator fun get(key: Key): Value?

    operator fun set(key: Key, value: Value)

    fun remove(key: Key): Boolean

    fun trimToSize(size: Long)

    fun clear()

    /** A memory cache key with optional request-specific extras. */
    class Key @JvmOverloads constructor(
        val key: String,
        extras: Map<String, String> = emptyMap(),
    ) {
        val extras: Map<String, String> = extras.toMap()

        fun copy(
            key: String = this.key,
            extras: Map<String, String> = this.extras,
        ) = Key(key, extras)

        override fun equals(other: Any?): Boolean =
            this === other || (other is Key && key == other.key && extras == other.extras)

        override fun hashCode(): Int = 31 * key.hashCode() + extras.hashCode()

        override fun toString(): String = "Key(key=$key, extras=$extras)"
    }

    /** A cached image and its metadata. */
    class Value @JvmOverloads constructor(
        val image: Image,
        extras: Map<String, Any> = emptyMap(),
    ) {
        val extras: Map<String, Any> = extras.toMap()

        fun copy(
            image: Image = this.image,
            extras: Map<String, Any> = this.extras,
        ) = Value(image, extras)

        override fun equals(other: Any?): Boolean =
            this === other || (other is Value && image == other.image && extras == other.extras)

        override fun hashCode(): Int = 31 * image.hashCode() + extras.hashCode()

        override fun toString(): String = "Value(image=$image, extras=$extras)"
    }

    /** Builder for the default LRU memory cache. */
    class Builder {

        private var maxSizeBytesFactory: () -> Long = { DEFAULT_MAX_SIZE }
        private var strongReferencesEnabled = true
        private var weakReferencesEnabled = true

        fun maxSizeBytes(size: Long) = apply {
            maxSizeBytesFactory = { size.coerceAtLeast(0L) }
        }

        fun maxSizeBytes(size: () -> Long) = apply {
            maxSizeBytesFactory = { size().coerceAtLeast(0L) }
        }

        fun maxSizePercent(
            context: PlatformContext,
            percent: Double = 0.25,
        ) = apply {
            require(percent in 0.0..1.0) { "percent must be in the range [0.0, 1.0]." }
            maxSizeBytes(((DEFAULT_MAX_SIZE * percent).toLong()).coerceAtLeast(0L))
        }

        fun strongReferencesEnabled(enable: Boolean) = apply {
            strongReferencesEnabled = enable
        }

        fun weakReferencesEnabled(enable: Boolean) = apply {
            weakReferencesEnabled = enable
        }

        fun build(): MemoryCache = RealMemoryCache(
            maxSize = maxSizeBytesFactory().coerceAtLeast(0L),
            strongReferencesEnabled = strongReferencesEnabled,
            weakReferencesEnabled = weakReferencesEnabled,
        )
    }

    companion object {
        internal const val DEFAULT_MAX_SIZE: Long = 32L * 1024L * 1024L
    }
}
