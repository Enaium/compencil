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
import kotlin.test.assertNotNull
import kotlinx.io.files.Path
import kotlinx.io.files.SystemTemporaryDirectory

class DiskCachePlatformTest {

    @Test
    fun supportsPlatformFileSystemWhenAvailable() {
        if (!diskCachePlatformSupported()) return

        val directory = Path(SystemTemporaryDirectory, "compencil-disk-platform-${sha256Hex("platform")}")
        val cache = DiskCache.Builder()
            .directory(directory.toString())
            .maxSizeBytes(1_000_000)
            .build()
        try {
            cache.clear()
            val editor = cache.openEditor("platform-key")
            assertNotNull(editor)
            editor.metadata = byteArrayOf(3)
            editor.data = byteArrayOf(4, 5)
            editor.commit()

            cache.openSnapshot("platform-key")?.use { snapshot ->
                assertContentEquals(byteArrayOf(3), snapshot.metadata)
                assertContentEquals(byteArrayOf(4, 5), snapshot.data)
            }
        } finally {
            cache.close()
        }
    }
}
