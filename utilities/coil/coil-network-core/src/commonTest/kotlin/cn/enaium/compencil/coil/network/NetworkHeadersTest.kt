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

import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.request.CachePolicy
import cn.enaium.compencil.coil.Extras
import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkHeadersTest {

    @Test
    fun headersAreCaseInsensitiveAndPreserveValues() {
        val headers = NetworkHeaders.Builder()
            .add("Content-Type", "image/png")
            .add("X-Test", "a")
            .add("x-test", "b")
            .build()
        assertEquals("image/png", headers["content-type"])
        assertEquals(listOf("a", "b"), headers.getAll("X-Test"))
    }

    @Test
    fun httpRequestExtrasRoundTrip() {
        val body = NetworkRequestBody(byteArrayOf(1, 2, 3))
        val request = ImageRequest.Builder(PlatformContext())
            .data("https://example.com/image.png")
            .httpMethod("post")
            .httpHeaders(NetworkHeaders.Builder().set("Accept", "image/png").build())
            .httpBody(body)
            .build()
        assertEquals("POST", request.httpMethod)
        assertEquals("image/png", request.httpHeaders["accept"])
        assertEquals(body, request.httpBody)
    }

    @Test
    fun optionsExposeHttpExtras() {
        val options = Options(
            context = PlatformContext(),
            size = Size.ORIGINAL,
            scale = Scale.FIT,
            precision = Precision.INEXACT,
            memoryCachePolicy = CachePolicy.ENABLED,
            diskCachePolicy = CachePolicy.ENABLED,
            networkCachePolicy = CachePolicy.ENABLED,
            extras = Extras.EMPTY,
        )
        assertEquals("GET", options.httpMethod)
        assertEquals(NetworkHeaders.EMPTY, options.httpHeaders)
    }
}
