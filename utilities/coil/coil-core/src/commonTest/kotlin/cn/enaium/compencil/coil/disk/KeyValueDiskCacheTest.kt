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

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeyValueDiskCacheTest {

    @Test
    fun persistsEntriesAndMetadataAcrossInstances() {
        val storage = InMemoryDiskCacheStorage()
        val first = KeyValueDiskCache("browser-cache", 1_000_000, storage)
        val editor = assertNotNull(first.openEditor("key"))
        editor.metadata = byteArrayOf(1, 2)
        editor.data = byteArrayOf(3, 4, 5)
        editor.commit()
        assertTrue(first.size > 0)
        first.close()

        val second = KeyValueDiskCache("browser-cache", 1_000_000, storage)
        try {
            val snapshot = assertNotNull(second.openSnapshot("key"))
            assertContentEquals(byteArrayOf(1, 2), snapshot.metadata)
            assertContentEquals(byteArrayOf(3, 4, 5), snapshot.data)
            assertNotNull(snapshot.closeAndOpenEditor()).let { reopened ->
                reopened.data = byteArrayOf(9)
                reopened.commit()
            }
            assertContentEquals(byteArrayOf(9), assertNotNull(second.openSnapshot("key")).data)
            assertTrue(second.remove("key"))
            assertNull(second.openSnapshot("key"))
        } finally {
            second.close()
        }
    }

    @Test
    fun trimsLeastRecentlyUsedEntriesAndClearsStorage() {
        val storage = InMemoryDiskCacheStorage()
        val cache = KeyValueDiskCache("trim", 40, storage)
        try {
            for (index in 0 until 4) {
                val editor = assertNotNull(cache.openEditor("key-$index"))
                editor.data = ByteArray(8) { index.toByte() }
                editor.commit()
            }
            // Every entry costs HEADER_SIZE + 8 bytes, so the cache fits two.
            assertEquals(2, listOf(0, 1, 2, 3).count { cache.openSnapshot("key-$it") != null })
            cache.clear()
            assertEquals(0L, cache.size)
            assertEquals(0, listOf(0, 1, 2, 3).count { cache.openSnapshot("key-$it") != null })
        } finally {
            cache.close()
        }
    }
}
