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

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

/**
 * A journal-free LRU disk cache.
 *
 * Each entry is a single file with a small header followed by the metadata
 * and encoded data byte arrays. Entry updates are written to a temporary file
 * and moved into place so readers never observe a partially written entry.
 * An index file records recency across process restarts.
 */
internal class DirectoryDiskCache(
    override val directory: String,
    override val maxSize: Long,
) : DiskCache {

    private val lock = SynchronizedObject()
    private val fileSystem: FileSystem = SystemFileSystem
    private val directoryPath = Path(directory)
    private val indexPath = Path(directory, INDEX_FILE)
    private val indexTmpPath = Path(directory, INDEX_TMP_FILE)

    private val entries = mutableMapOf<String, Entry>()
    private var currentSize = 0L
    private var accessCounter = 0L
    private var closed = false

    init {
        synchronized(lock) {
            fileSystem.createDirectories(directoryPath)
            loadEntriesLocked()
            trimLocked()
            persistIndexLocked()
        }
    }

    override val size: Long get() = synchronized(lock) { currentSize }

    override fun openSnapshot(key: String): DiskCache.Snapshot? = synchronized(lock) {
        if (closed) return@synchronized null
        val hash = sha256Hex(key)
        val entry = entries[hash] ?: return@synchronized null
        val payload = readEntry(entry)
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
        val hash = sha256Hex(key)
        val removed = removeEntryLocked(hash)
        if (removed) persistIndexLocked()
        removed
    }

    override fun clear() = synchronized(lock) {
        if (closed) return@synchronized
        runCatching {
            fileSystem.list(directoryPath).forEach { path ->
                if (path.name.endsWith(ENTRY_SUFFIX)) {
                    runCatching { fileSystem.delete(path, mustExist = false) }
                }
            }
        }
        entries.clear()
        currentSize = 0L
        persistIndexLocked()
    }

    override fun close() = synchronized(lock) {
        if (closed) return@synchronized
        persistIndexLocked()
        closed = true
    }

    private fun loadEntriesLocked() {
        val indexed = readIndex()
        runCatching {
            fileSystem.list(directoryPath).forEach { path ->
                when {
                    path.name.endsWith(ENTRY_SUFFIX) -> {
                        val hash = path.name.removeSuffix(ENTRY_SUFFIX)
                        if (hash.length != 64) {
                            runCatching { fileSystem.delete(path, mustExist = false) }
                            return@forEach
                        }
                        val size = fileSystem.metadataOrNull(path)?.size ?: 0L
                        if (size <= 0L) {
                            runCatching { fileSystem.delete(path, mustExist = false) }
                            return@forEach
                        }
                        val index = indexed[hash]
                        val access = index?.access ?: 0L
                        entries[hash] = Entry(hash, size, access)
                        accessCounter = maxOf(accessCounter, access)
                    }
                    path.name.endsWith(TMP_SUFFIX) -> {
                        runCatching { fileSystem.delete(path, mustExist = false) }
                    }
                }
            }
        }
        indexed.keys.forEach { hash ->
            if (hash !in entries) {
                runCatching { fileSystem.delete(entryPath(hash), mustExist = false) }
            }
        }
        accessCounter += 1L
        currentSize = entries.values.sumOf { it.size }
    }

    private fun readIndex(): Map<String, IndexEntry> {
        if (!fileSystem.exists(indexPath)) return emptyMap()
        return runCatching {
            val text = fileSystem.source(indexPath).buffered().use { it.readByteArray().decodeToString() }
            val result = mutableMapOf<String, IndexEntry>()
            text.lineSequence().forEach { line ->
                if (line.isBlank() || line == INDEX_HEADER) return@forEach
                val parts = line.split('\t')
                if (parts.size != 3) return@forEach
                val hash = parts[0]
                val size = parts[1].toLongOrNull() ?: return@forEach
                val access = parts[2].toLongOrNull() ?: return@forEach
                if (hash.length == 64 && size > 0L) {
                    result[hash] = IndexEntry(access)
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun readEntry(entry: Entry): Pair<ByteArray, ByteArray>? {
        val path = entryPath(entry.hash)
        return try {
            fileSystem.source(path).buffered().use { source ->
                val magic = source.readByteArray(MAGIC.size)
                if (!magic.contentEquals(MAGIC)) return@use null
                val metadataLength = source.readInt()
                val dataLength = source.readInt()
                if (metadataLength < 0 || dataLength < 0) return@use null
                val expectedSize = HEADER_SIZE.toLong() + metadataLength + dataLength
                if (expectedSize != entry.size) return@use null
                val metadata = source.readByteArray(metadataLength)
                val data = source.readByteArray(dataLength)
                if (!source.exhausted()) return@use null
                metadata to data
            }
        } catch (_: Exception) {
            removeEntryLocked(entry.hash)
            null
        }
    }

    private fun writeEntryLocked(hash: String, metadata: ByteArray, data: ByteArray): Boolean {
        val target = entryPath(hash)
        val temporary = Path(directory, "$hash$TMP_SUFFIX")
        return try {
            fileSystem.createDirectories(directoryPath)
            val sink = fileSystem.sink(temporary).buffered()
            try {
                sink.write(MAGIC)
                sink.writeInt(metadata.size)
                sink.writeInt(data.size)
                sink.write(metadata)
                sink.write(data)
                sink.flush()
            } finally {
                sink.close()
            }
            move(temporary, target)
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
            true
        } catch (_: Exception) {
            runCatching { fileSystem.delete(temporary, mustExist = false) }
            false
        }
    }

    private fun move(source: Path, target: Path) {
        try {
            fileSystem.atomicMove(source, target)
            return
        } catch (_: UnsupportedOperationException) {
            // Fall through to the non-atomic copy path.
        }
        runCatching { fileSystem.delete(target, mustExist = false) }
        val input = fileSystem.source(source).buffered()
        val output = fileSystem.sink(target).buffered()
        try {
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.readAtMostTo(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
            }
            output.flush()
        } finally {
            input.close()
            output.close()
        }
        fileSystem.delete(source, mustExist = false)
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
        runCatching { fileSystem.delete(entryPath(hash), mustExist = false) }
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
        }.encodeToByteArray()
        runCatching {
            val sink = fileSystem.sink(indexTmpPath).buffered()
            try {
                sink.write(text)
                sink.flush()
            } finally {
                sink.close()
            }
            move(indexTmpPath, indexPath)
        }
    }

    private fun entryPath(hash: String): Path = Path(directory, "$hash$ENTRY_SUFFIX")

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

    private class Entry(
        val hash: String,
        var size: Long,
        var access: Long,
    )

    private class IndexEntry(
        val access: Long,
    )

    private companion object {
        const val ENTRY_SUFFIX = ".entry"
        const val TMP_SUFFIX = ".tmp"
        const val INDEX_FILE = "index"
        const val INDEX_TMP_FILE = "index.tmp"
        const val INDEX_HEADER = "CCIDX1"
        val MAGIC = byteArrayOf('C'.code.toByte(), 'C'.code.toByte(), 'D'.code.toByte(), '1'.code.toByte())
        const val HEADER_SIZE: Int = 12
    }
}
