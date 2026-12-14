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

import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiskCacheTest {

    @Test
    fun writesReadsAndPersistsEntries() {
        withCacheDirectory { directory ->
            val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
            val editor = cache.openEditor("https://example.com/a.png")
            assertNotNull(editor)
            editor.metadata = "meta".encodeToByteArray()
            editor.data = byteArrayOf(1, 2, 3, 4)
            editor.commit()

            assertEquals(20L, cache.size)
            cache.openSnapshot("https://example.com/a.png")?.use { snapshot ->
                assertContentEquals("meta".encodeToByteArray(), snapshot.metadata)
                assertContentEquals(byteArrayOf(1, 2, 3, 4), snapshot.data)
            }
            cache.close()

            val reopened = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
            reopened.openSnapshot("https://example.com/a.png")?.use { snapshot ->
                assertContentEquals(byteArrayOf(1, 2, 3, 4), snapshot.data)
            }
            reopened.remove("https://example.com/a.png")
            assertNull(reopened.openSnapshot("https://example.com/a.png"))
            reopened.close()
        }
    }

    @Test
    fun abortDoesNotCreateEntry() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        val editor = cache.openEditor("key")
        assertNotNull(editor)
        editor.data = byteArrayOf(9)
        editor.abort()
        assertNull(cache.openSnapshot("key"))
        cache.close()
    }

    @Test
    fun evictsLeastRecentlyUsedEntry() = withCacheDirectory { directory ->
        // Each empty-metadata entry has a 12-byte header plus 10 bytes of data.
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(44).build()
        write(cache, "a", ByteArray(10) { 1 })
        write(cache, "b", ByteArray(10) { 2 })
        cache.openSnapshot("a")?.close()
        write(cache, "c", ByteArray(10) { 3 })

        assertNotNull(cache.openSnapshot("a"))
        assertNull(cache.openSnapshot("b"))
        assertNotNull(cache.openSnapshot("c"))
        cache.close()
    }

    @Test
    fun corruptEntryIsDiscarded() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        write(cache, "key", byteArrayOf(1, 2, 3))
        val entry = directory.listFiles()!!.first { it.name.endsWith(".entry") }
        entry.writeBytes(byteArrayOf(0, 0, 0, 0))
        assertNull(cache.openSnapshot("key"))
        assertEquals(0L, cache.size)
        assertFalse(entry.exists())
        cache.close()
    }

    @Test
    fun snapshotCanReopenEditor() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        write(cache, "key", byteArrayOf(1))
        val snapshot = cache.openSnapshot("key")
        val editor = snapshot?.closeAndOpenEditor()
        assertNotNull(editor)
        editor.metadata = byteArrayOf(7)
        editor.data = byteArrayOf(8, 9)
        editor.commit()
        cache.openSnapshot("key")?.use {
            assertContentEquals(byteArrayOf(7), it.metadata)
            assertContentEquals(byteArrayOf(8, 9), it.data)
        }
        cache.close()
    }

    @Test
    fun clearRemovesAllEntries() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        write(cache, "a", byteArrayOf(1))
        write(cache, "b", byteArrayOf(2))
        cache.clear()
        assertEquals(0L, cache.size)
        assertNull(cache.openSnapshot("a"))
        assertNull(cache.openSnapshot("b"))
        cache.close()
    }

    @Test
    fun closedCacheRejectsMutations() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        write(cache, "key", byteArrayOf(1))
        val editor = cache.openEditor("pending")
        assertNotNull(editor)
        cache.close()

        assertFalse(cache.remove("key"))
        cache.clear()
        assertNull(cache.openEditor("pending"))
        editor.data = byteArrayOf(2)
        editor.commit()
        val reopened = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        assertNotNull(reopened.openSnapshot("key"))
        reopened.close()
    }

    @Test
    fun removesInterruptedTemporaryFilesOnOpen() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        write(cache, "key", byteArrayOf(1))
        cache.close()

        val temporary = directory.resolve(sha256Hex("key") + ".tmp")
        temporary.writeText("incomplete")
        assertTrue(temporary.exists())

        val reopened = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        reopened.openSnapshot("key")?.close()
        assertFalse(temporary.exists())
        reopened.close()
    }

    @Test
    fun concurrentCommitsProduceReadableEntries() = withCacheDirectory { directory ->
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        val executor = Executors.newFixedThreadPool(8)
        try {
            repeat(8) { thread ->
                executor.submit {
                    repeat(10) { index ->
                        write(cache, "key-$thread-$index", byteArrayOf(thread.toByte(), index.toByte()))
                    }
                }
            }
            executor.shutdown()
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS))

            repeat(8) { thread ->
                repeat(10) { index ->
                    cache.openSnapshot("key-$thread-$index")?.use {
                        assertContentEquals(byteArrayOf(thread.toByte(), index.toByte()), it.data)
                    }
                }
            }
        } finally {
            executor.shutdownNow()
            cache.close()
        }
    }

    private fun write(cache: DiskCache, key: String, data: ByteArray) {
        val editor = cache.openEditor(key)
        assertNotNull(editor)
        editor.data = data
        editor.commit()
    }

    private fun withCacheDirectory(block: (File) -> Unit) {
        val directory = Files.createTempDirectory("compencil-disk-cache").toFile()
        try {
            block(directory)
        } finally {
            directory.deleteRecursively()
        }
    }
}
