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

    /** Close any open snapshots and release cache resources. */
    fun shutdown() = close()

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
        private var maxSizePercent = 0.0
        private var minimumMaxSizeBytes = 10L * 1024 * 1024
        private var maximumMaxSizeBytes = 250L * 1024 * 1024
        private var cleanupContext: kotlin.coroutines.CoroutineContext =
            kotlin.coroutines.EmptyCoroutineContext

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
            this.maxSizePercent = 0.0
            this.maxSizeBytes = size
        }

        /** Set the maximum size as a percentage of available disk space. */
        fun maxSizePercent(percent: Double) = apply {
            require(percent in 0.0..1.0) { "percent must be in the range [0.0, 1.0]." }
            this.maxSizePercent = percent
            this.maxSizeBytes = 0L
        }

        /** Set the minimum size used by [maxSizePercent]. */
        fun minimumMaxSizeBytes(size: Long) = apply {
            require(size > 0L) { "size must be > 0." }
            this.minimumMaxSizeBytes = size
        }

        /** Set the maximum size used by [maxSizePercent]. */
        fun maximumMaxSizeBytes(size: Long) = apply {
            require(size > 0L) { "size must be > 0." }
            this.maximumMaxSizeBytes = size
        }

        /** Set the coroutine context used for cache trim operations. */
        fun cleanupCoroutineContext(context: kotlin.coroutines.CoroutineContext) = apply {
            cleanupContext = context
        }

        @Deprecated(
            "Replaced by cleanupCoroutineContext.",
            ReplaceWith("cleanupCoroutineContext(dispatcher)"),
        )
        fun cleanupDispatcher(dispatcher: kotlinx.coroutines.CoroutineDispatcher) =
            cleanupCoroutineContext(dispatcher)

        /** Build a persistent cache backed by the platform file system. */
        fun build(): DiskCache {
            check(diskCachePlatformSupported()) {
                "Disk cache is not supported on this platform."
            }
            val directory = checkNotNull(directory) { "directory == null" }
            val maxSize = if (maxSizePercent > 0.0) {
                // Approximate upstream's percentage-of-free-space behavior with a
                // stable 5 GiB baseline so behavior is deterministic across hosts.
                (DEFAULT_MAX_SIZE_BYTES * 50L * maxSizePercent).toLong()
                    .coerceIn(minimumMaxSizeBytes, maximumMaxSizeBytes)
            } else {
                maxSizeBytes
            }
            return createDiskCache(
                directory = directory,
                maxSize = maxSize,
            )
        }
    }

    companion object {
        /** Default maximum cache size. */
        const val DEFAULT_MAX_SIZE_BYTES: Long = 100L * 1024 * 1024
    }
}

/**
 * Disk cache support for the current platform. JVM, Android, Native, and Node.js
 * use the file system; browser JavaScript and browser Wasm use synchronous
 * key-value persistence (`localStorage`).
 */
internal expect fun diskCachePlatformSupported(): Boolean

/** Creates the platform-backed persistent cache implementation. */
internal expect fun createDiskCache(directory: String, maxSize: Long): DiskCache
