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

package cn.enaium.compencil.coil.network

import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.request.CachePolicy
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.runBlocking

class NetworkFetcherCacheTest {

    @Test
    fun writesNetworkResponseToDiskAndReusesIt() = runBlocking {
        val directory = Files.createTempDirectory("compencil-network-cache").toFile()
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        var calls = 0
        val client = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                calls++
                return block(
                    NetworkResponse(
                        code = 200,
                        headers = NetworkHeaders.Builder()
                            .set("Content-Type", "image/png")
                            .build(),
                        body = NetworkResponseBody(PAYLOAD),
                    ),
                )
            }
        }
        try {
            val fetcher = NetworkFetcher(
                url = "https://example.com/image.png",
                options = options(),
                networkClient = lazyOf(client),
                diskCache = lazyOf(cache),
            )

            val first = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.NETWORK, first.dataSource)
            assertContentEquals(PAYLOAD, first.source.bytes)
            assertEquals(1, calls)

            val second = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.DISK, second.dataSource)
            assertContentEquals(PAYLOAD, second.source.bytes)
            assertEquals(1, calls)
        } finally {
            cache.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun corruptMetadataFallsBackToNetwork() = runBlocking {
        val directory = Files.createTempDirectory("compencil-network-cache").toFile()
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        val url = "https://example.com/image.png"
        val editor = cache.openEditor(url)
        assertNotNull(editor)
        editor.metadata = byteArrayOf(1, 2, 3)
        editor.data = byteArrayOf(9, 9, 9)
        editor.commit()

        var calls = 0
        val client = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                calls++
                return block(
                    NetworkResponse(
                        code = 200,
                        headers = NetworkHeaders.Builder()
                            .set("Content-Type", "image/png")
                            .build(),
                        body = NetworkResponseBody(PAYLOAD),
                    ),
                )
            }
        }
        try {
            val fetcher = NetworkFetcher(
                url = url,
                options = options(),
                networkClient = lazyOf(client),
                diskCache = lazyOf(cache),
            )
            val result = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.NETWORK, result.dataSource)
            assertContentEquals(PAYLOAD, result.source.bytes)
            assertEquals(1, calls)
        } finally {
            cache.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun disabledDiskPolicySkipsCache() = runBlocking {
        val directory = Files.createTempDirectory("compencil-network-cache").toFile()
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        var calls = 0
        val client = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                calls++
                return block(
                    NetworkResponse(
                        code = 200,
                        body = NetworkResponseBody(PAYLOAD),
                    ),
                )
            }
        }
        try {
            val fetcher = NetworkFetcher(
                url = "https://example.com/image.png",
                options = options(diskPolicy = CachePolicy.DISABLED),
                networkClient = lazyOf(client),
                diskCache = lazyOf(cache),
            )
            fetcher.fetch()
            fetcher.fetch()
            assertEquals(2, calls)
            assertEquals(0L, cache.size)
        } finally {
            cache.close()
            directory.deleteRecursively()
        }
    }

    private fun options(diskPolicy: CachePolicy = CachePolicy.ENABLED): Options = Options(
        context = PlatformContext(),
        size = Size.ORIGINAL,
        scale = Scale.FIT,
        precision = Precision.EXACT,
        memoryCachePolicy = CachePolicy.ENABLED,
        diskCachePolicy = diskPolicy,
        networkCachePolicy = CachePolicy.ENABLED,
        extras = Extras.EMPTY,
    )

    private companion object {
        val PAYLOAD = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 1, 2, 3, 4)
    }
}
