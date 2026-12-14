/*
 * Copyright © 2013 Square, Inc.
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

package cn.enaium.compencil.coil.network.cachecontrol

import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.annotation.ExperimentalCoilApi
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.network.NetworkClient
import cn.enaium.compencil.coil.network.NetworkFetcher
import cn.enaium.compencil.coil.network.NetworkHeaders
import cn.enaium.compencil.coil.network.NetworkRequest
import cn.enaium.compencil.coil.network.NetworkResponse
import cn.enaium.compencil.coil.network.NetworkResponseBody
import cn.enaium.compencil.coil.request.CachePolicy
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalCoilApi::class)
class CacheControlDiskCacheTest {

    @Test
    fun usesFreshCacheWithoutNetwork() = runBlocking {
        val directory = Files.createTempDirectory("compencil-cache-control").toFile()
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        var calls = 0
        val now = 1_700_000_000_000L
        val client = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                calls++
                return block(
                    NetworkResponse(
                        code = 200,
                        requestMillis = now,
                        responseMillis = now,
                        headers = NetworkHeaders.Builder()
                            .set("Content-Type", "image/png")
                            .set("Cache-Control", "max-age=60")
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
                cacheStrategy = lazyOf(CacheControlCacheStrategy { Instant.fromEpochMilliseconds(now) }),
            )
            val first = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.NETWORK, first.dataSource)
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
    fun revalidatesStaleCacheWithConditionalRequest() = runBlocking {
        val directory = Files.createTempDirectory("compencil-cache-control").toFile()
        val cache = DiskCache.Builder().directory(directory.path).maxSizeBytes(1_000_000).build()
        var calls = 0
        var lastRequest: NetworkRequest? = null
        val firstTime = 1_700_000_000_000L
        val client = object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T,
            ): T {
                calls++
                lastRequest = request
                return if (calls == 1) {
                    block(
                        NetworkResponse(
                            code = 200,
                            requestMillis = firstTime,
                            responseMillis = firstTime,
                            headers = NetworkHeaders.Builder()
                                .set("Content-Type", "image/png")
                                .set("Cache-Control", "max-age=60")
                                .set("ETag", "\"v1\"")
                                .build(),
                            body = NetworkResponseBody(PAYLOAD),
                        ),
                    )
                } else {
                    block(
                        NetworkResponse(
                            code = 304,
                            requestMillis = firstTime + 120_000L,
                            responseMillis = firstTime + 120_000L,
                        ),
                    )
                }
            }
        }
        try {
            val fetcher = NetworkFetcher(
                url = "https://example.com/image.png",
                options = options(),
                networkClient = lazyOf(client),
                diskCache = lazyOf(cache),
                cacheStrategy = lazyOf(
                    CacheControlCacheStrategy {
                        Instant.fromEpochMilliseconds(firstTime + 120_000L)
                    },
                ),
            )
            fetcher.fetch()
            val second = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.DISK, second.dataSource)
            assertContentEquals(PAYLOAD, second.source.bytes)
            assertEquals(2, calls)
            assertTrue(lastRequest?.headers?.get("If-None-Match") == "\"v1\"")

            // The 304 response refreshes the cached metadata; the next request
            // must be served without another network call.
            val third = fetcher.fetch() as SourceFetchResult
            assertEquals(DataSource.DISK, third.dataSource)
            assertEquals(2, calls)
        } finally {
            cache.close()
            directory.deleteRecursively()
        }
    }

    private fun options(): Options = Options(
        context = PlatformContext(),
        size = Size.ORIGINAL,
        scale = Scale.FIT,
        precision = Precision.EXACT,
        memoryCachePolicy = CachePolicy.ENABLED,
        diskCachePolicy = CachePolicy.ENABLED,
        networkCachePolicy = CachePolicy.ENABLED,
        extras = Extras.EMPTY,
    )

    private companion object {
        val PAYLOAD = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 9, 8, 7)
    }
}
