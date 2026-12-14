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

import cn.enaium.compencil.coil.Image
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/** Default LRU implementation used by image loaders. */
internal class RealMemoryCache(
    maxSize: Long,
    strongReferencesEnabled: Boolean,
    weakReferencesEnabled: Boolean,
) : MemoryCache {

    private val lock = SynchronizedObject()
    private val entries = LinkedHashMap<MemoryCache.Key, MemoryCache.Value>()
    private var maxSizeValue: Long = maxSize.coerceAtLeast(0L)

    override var maxSize: Long
        get() = synchronized(lock) { maxSizeValue }
        set(value) = synchronized(lock) {
            maxSizeValue = value.coerceAtLeast(0L)
            trimToSizeLocked(maxSizeValue)
        }

    override val initialMaxSize: Long = maxSize.coerceAtLeast(0L)

    private var currentSize: Long = 0L

    override val size: Long get() = synchronized(lock) { currentSize }

    override val keys: Set<MemoryCache.Key> get() = synchronized(lock) { entries.keys.toSet() }

    init {
        // The port keeps strong references. The flags are accepted for API
        // compatibility and can be wired to a weak cache in a later revision.
        if (!strongReferencesEnabled && !weakReferencesEnabled) {
            maxSizeValue = 0L
        }
    }

    override fun get(key: MemoryCache.Key): MemoryCache.Value? = synchronized(lock) {
        val value = entries.remove(key) ?: return@synchronized null
        entries[key] = value
        value
    }

    override fun set(key: MemoryCache.Key, value: MemoryCache.Value) = synchronized(lock) {
        entries.remove(key)?.let { currentSize -= it.image.size }
        if (value.image.size > maxSizeValue) return@synchronized
        entries[key] = value
        currentSize += value.image.size
        trimToSizeLocked(maxSizeValue)
    }

    override fun remove(key: MemoryCache.Key): Boolean = synchronized(lock) {
        val removed = entries.remove(key) ?: return@synchronized false
        currentSize -= removed.image.size
        true
    }

    override fun trimToSize(size: Long) = synchronized(lock) {
        trimToSizeLocked(size)
    }

    override fun clear() = synchronized(lock) {
        entries.clear()
        currentSize = 0L
    }

    private fun trimToSizeLocked(size: Long) {
        if (currentSize <= size) return
        val iterator = entries.entries.iterator()
        while (currentSize > size && iterator.hasNext()) {
            val entry = iterator.next()
            currentSize -= entry.value.image.size
            iterator.remove()
        }
    }
}
