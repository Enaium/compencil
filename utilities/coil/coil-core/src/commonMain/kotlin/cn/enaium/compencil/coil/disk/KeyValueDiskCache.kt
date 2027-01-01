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

package cn.enaium.compencil.coil.disk

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Synchronous key-value storage used by browser disk caches.
 *
 * Browser implementations map this to `localStorage`; tests and
 * non-persistent hosts can provide an in-memory implementation. Values are
 * opaque strings and keys are already namespaced by the cache directory.
 */
internal interface DiskCacheKeyValueStorage {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

internal class InMemoryDiskCacheStorage : DiskCacheKeyValueStorage {
    private val values = LinkedHashMap<String, String>()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String) {
        values[key] = value
    }
    override fun remove(key: String) {
        values.remove(key)
    }
}

/**
 * A [DiskCache] backed by a synchronous key-value store.
 *
 * This is the browser/WebAssembly persistence implementation: each entry is
 * stored as two Base64 fields plus an index entry, so a cache survives page
 * reloads without exposing file-system APIs. LRU trimming and corruption
 * recovery follow [DirectoryDiskCache].
 */
@OptIn(ExperimentalEncodingApi::class)
internal class KeyValueDiskCache(
    override val directory: String,
    override val maxSize: Long,
    private val storage: DiskCacheKeyValueStorage,
) : DiskCache {

    private val lock = SynchronizedObject()
    private val prefix = "compencil-disk:${sha256Hex(directory)}:"
    private val indexKey = prefix + "index"
    private val entries = mutableMapOf<String, Entry>()
    private var currentSize = 0L
    private var accessCounter = 0L
    private var closed = false

    init {
        synchronized(lock) {
            loadIndexLocked()
            trimLocked()
            persistIndexLocked()
        }
    }

    override val size: Long get() = synchronized(lock) { currentSize }

    override fun openSnapshot(key: String): DiskCache.Snapshot? = synchronized(lock) {
        if (closed) return@synchronized null
        val hash = sha256Hex(key)
        val entry = entries[hash] ?: return@synchronized null
        val payload = readEntryLocked(hash)
        if (payload == null) {
            removeEntryLocked(hash)
            persistIndexLocked()
            return@synchronized null
        }
        touchLocked(entry)
        SnapshotImpl(key, payload.first, payload.second)
    }

    override fun openEditor(key: String): DiskCache.Editor? = synchronized(lock) {
        if (closed) null else EditorImpl(key)
    }

    override fun remove(key: String): Boolean = synchronized(lock) {
        if (closed) return@synchronized false
        val removed = removeEntryLocked(sha256Hex(key))
        if (removed) persistIndexLocked()
        removed
    }

    override fun clear() = synchronized(lock) {
        if (closed) return@synchronized
        entries.keys.forEach { storage.remove(entryKey(it)) }
        entries.clear()
        currentSize = 0L
        persistIndexLocked()
    }

    override fun close() = synchronized(lock) {
        if (closed) return@synchronized
        persistIndexLocked()
        closed = true
    }

    private fun loadIndexLocked() {
        val text = storage.get(indexKey) ?: return
        for (line in text.lineSequence()) {
            if (line.isBlank() || line == INDEX_HEADER) continue
            val parts = line.split('\t')
            if (parts.size != 3) continue
            val hash = parts[0]
            val size = parts[1].toLongOrNull() ?: continue
            val access = parts[2].toLongOrNull() ?: continue
            if (hash.length != 64 || size <= 0L) continue
            if (storage.get(entryKey(hash)) == null) continue
            entries[hash] = Entry(hash, size, access)
            currentSize += size
            accessCounter = maxOf(accessCounter, access)
        }
        accessCounter++
    }

    private fun readEntryLocked(hash: String): Pair<ByteArray, ByteArray>? {
        val encoded = storage.get(entryKey(hash)) ?: return null
        return runCatching {
            val separator = encoded.indexOf('|')
            require(separator >= 0)
            val metadata = if (separator == 0) ByteArray(0) else Base64.decode(encoded.substring(0, separator))
            val data = if (separator == encoded.length - 1) ByteArray(0) else Base64.decode(encoded.substring(separator + 1))
            metadata to data
        }.getOrNull()
    }

    private fun writeEntryLocked(hash: String, metadata: ByteArray, data: ByteArray): Boolean {
        val payload = Base64.encode(metadata) + "|" + Base64.encode(data)
        storage.put(entryKey(hash), payload)
        val size = HEADER_SIZE.toLong() + metadata.size + data.size
        val entry = entries[hash]
        if (entry == null) {
            entries[hash] = Entry(hash, size, 0L)
            currentSize += size
        } else {
            currentSize += size - entry.size
            entry.size = size
        }
        touchLocked(entries.getValue(hash))
        trimLocked()
        persistIndexLocked()
        return true
    }

    private fun touchLocked(entry: Entry) {
        entry.access = ++accessCounter
    }

    private fun trimLocked() {
        while (currentSize > maxSize && entries.isNotEmpty()) {
            val oldest = entries.values.minByOrNull { it.access } ?: break
            removeEntryLocked(oldest.hash)
        }
    }

    private fun removeEntryLocked(hash: String): Boolean {
        val entry = entries.remove(hash) ?: return false
        storage.remove(entryKey(hash))
        currentSize = (currentSize - entry.size).coerceAtLeast(0L)
        return true
    }

    private fun persistIndexLocked() {
        val text = buildString {
            append(INDEX_HEADER)
            append('\n')
            entries.values.sortedBy { it.access }.forEach { entry ->
                append(entry.hash)
                append('\t')
                append(entry.size)
                append('\t')
                append(entry.access)
                append('\n')
            }
        }
        storage.put(indexKey, text)
    }

    private fun entryKey(hash: String): String = prefix + "entry:" + hash

    private inner class SnapshotImpl(
        private val key: String,
        override val metadata: ByteArray,
        override val data: ByteArray,
    ) : DiskCache.Snapshot {
        override fun close() = Unit
        override fun closeAndOpenEditor(): DiskCache.Editor? = openEditor(key)
    }

    private inner class EditorImpl(
        private val key: String,
    ) : DiskCache.Editor {
        override var metadata: ByteArray = ByteArray(0)
        override var data: ByteArray = ByteArray(0)
        private var finished = false

        override fun commit() = synchronized(lock) {
            if (finished || closed) return@synchronized
            finished = true
            writeEntryLocked(sha256Hex(key), metadata, data)
        }

        override fun commitAndOpenSnapshot(): DiskCache.Snapshot? {
            commit()
            return openSnapshot(key)
        }

        override fun abort() {
            finished = true
        }
    }

    private class Entry(val hash: String, var size: Long, var access: Long)

    private companion object {
        const val INDEX_HEADER = "CCKV1"
        const val HEADER_SIZE: Int = 12
    }
}
