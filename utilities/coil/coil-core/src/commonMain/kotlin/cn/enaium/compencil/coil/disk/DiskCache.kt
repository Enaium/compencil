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

/**
 * A persistent LRU cache for encoded image data.
 *
 * Entries are stored as an opaque metadata byte array and an encoded data
 * byte array. The metadata format is owned by the caller; the network
 * fetcher uses it to persist HTTP response metadata.
 */
interface DiskCache {

    /** Current size of the cache in bytes, including entry headers. */
    val size: Long

    /** Maximum size of the cache in bytes. */
    val maxSize: Long

    /** Directory that contains the cache files. */
    val directory: String

    /**
     * Open the entry associated with [key] for reading.
     *
     * Close the returned [Snapshot] when finished.
     */
    fun openSnapshot(key: String): Snapshot?

    /**
     * Open the entry associated with [key] for writing.
     *
     * Call [Editor.commit], [Editor.commitAndOpenSnapshot] or [Editor.abort]
     * when finished.
     */
    fun openEditor(key: String): Editor?

    /** Remove the entry associated with [key]. */
    fun remove(key: String): Boolean

    /** Remove all entries. */
    fun clear()

    /** Flush pending state and release the cache. */
    fun close()

    interface Snapshot : AutoCloseable {
        /** Metadata bytes associated with the entry. */
        val metadata: ByteArray

        /** Encoded data bytes associated with the entry. */
        val data: ByteArray

        override fun close()

        /** Close this snapshot and open an editor for the same key. */
        fun closeAndOpenEditor(): Editor?
    }

    interface Editor {
        /** Metadata to persist on [commit]. */
        var metadata: ByteArray

        /** Encoded data to persist on [commit]. */
        var data: ByteArray

        /** Persist this entry and release the editor. */
        fun commit()

        /** Persist this entry and open a snapshot for it. */
        fun commitAndOpenSnapshot(): Snapshot?

        /** Discard this edit. */
        fun abort()
    }

    class Builder {

        private var directory: String? = null
        private var maxSizeBytes = DEFAULT_MAX_SIZE_BYTES

        /**
         * Set the directory that stores cache entries.
         *
         * Only one cache instance may use a directory at a time.
         */
        fun directory(directory: String) = apply {
            this.directory = directory
        }

        /** Set the maximum cache size in bytes. */
        fun maxSizeBytes(size: Long) = apply {
            require(size > 0L) { "size must be > 0." }
            this.maxSizeBytes = size
        }

        /** Build a persistent cache backed by the platform file system. */
        fun build(): DiskCache {
            check(diskCachePlatformSupported()) {
                "Disk cache is not supported on this platform."
            }
            val directory = checkNotNull(directory) { "directory == null" }
            return DirectoryDiskCache(
                directory = directory,
                maxSize = maxSizeBytes,
            )
        }
    }

    companion object {
        /** Default maximum cache size. */
        const val DEFAULT_MAX_SIZE_BYTES: Long = 100L * 1024 * 1024
    }
}

/**
 * Disk cache support for the current platform.
 *
 * Browser JavaScript and all Wasm targets intentionally do not provide a
 * synchronous file system. Node.js JavaScript is supported by kotlinx-io.
 */
internal expect fun diskCachePlatformSupported(): Boolean
