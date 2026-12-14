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

import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.network.CacheStrategy
import cn.enaium.compencil.coil.network.NetworkHeaders
import cn.enaium.compencil.coil.network.NetworkRequest
import cn.enaium.compencil.coil.network.NetworkResponse
import cn.enaium.compencil.coil.request.CachePolicy
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.annotation.ExperimentalCoilApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoilApi::class)
class CacheControlCacheStrategyTest {

    private val now = Instant.fromEpochSeconds(1_731_052_800)

    private fun options() = Options(
        context = PlatformContext(),
        size = Size.ORIGINAL,
        scale = Scale.FIT,
        precision = Precision.INEXACT,
        memoryCachePolicy = CachePolicy.ENABLED,
        diskCachePolicy = CachePolicy.ENABLED,
        networkCachePolicy = CachePolicy.ENABLED,
        extras = cn.enaium.compencil.coil.Extras.EMPTY,
    )

    @Test
    fun freshResponseIsReadFromCache() = runTest {
        val strategy = CacheControlCacheStrategy(now = { now })
        val response = NetworkResponse(
            code = 200,
            requestMillis = now.toEpochMilliseconds() - 1_000,
            responseMillis = now.toEpochMilliseconds() - 1_000,
            headers = NetworkHeaders.Builder()
                .set("Cache-Control", "max-age=60")
                .build(),
        )
        val result = strategy.read(response, NetworkRequest("https://example.com/a.png"), options())
        assertNotNull(result.response)
        assertNull(result.request)
    }

    @Test
    fun staleResponseCreatesNetworkRequest() = runTest {
        val strategy = CacheControlCacheStrategy(now = { now })
        val response = NetworkResponse(
            code = 200,
            requestMillis = now.toEpochMilliseconds() - 120_000,
            responseMillis = now.toEpochMilliseconds() - 120_000,
            headers = NetworkHeaders.Builder()
                .set("Cache-Control", "max-age=60")
                .build(),
        )
        val request = NetworkRequest("https://example.com/a.png")
        val result = strategy.read(response, request, options())
        assertEquals(request, result.request)
        assertNull(result.response)
    }

    @Test
    fun noStoreResponseIsNotWritten() = runTest {
        val strategy = CacheControlCacheStrategy(now = { now })
        val response = NetworkResponse(
            headers = NetworkHeaders.Builder()
                .set("Cache-Control", "no-store")
                .build(),
        )
        val result = strategy.write(
            cacheResponse = null,
            networkRequest = NetworkRequest("https://example.com/a.png"),
            networkResponse = response,
            options = options(),
        )
        assertEquals(CacheStrategy.WriteResult.DISABLED, result)
    }
}
