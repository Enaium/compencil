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

import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.request.ErrorResult
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class NetworkFetcherTest {

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun fetchesAndDecodesThroughNetworkClient() = runBlocking {
        val client = FakeNetworkClient(
            NetworkResponse(
                code = 200,
                headers = NetworkHeaders.Builder().set("Content-Type", "image/png").build(),
                body = NetworkResponseBody(Base64.decode(DATA_URI)),
            ),
        )
        val loader = ImageLoader.Builder(PlatformContext())
            .networkFetcher { client }
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("https://example.com/image.png")
                    .httpMethod("POST")
                    .httpHeaders(NetworkHeaders.Builder().set("X-Request", "1").build())
                    .httpBody(NetworkRequestBody(byteArrayOf(1, 2, 3)))
                    .build(),
            )
            assertIs<SuccessResult>(result)
            assertEquals(4, result.image.width)
            assertEquals(4, result.image.height)
            assertEquals("POST", client.lastRequest?.method)
            assertEquals("1", client.lastRequest?.headers?.get("x-request"))
            assertEquals(listOf<Byte>(1, 2, 3), client.lastRequest?.body?.bytes()?.toList())
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun nonSuccessfulResponseBecomesHttpException() = runBlocking<Unit> {
        val client = FakeNetworkClient(
            NetworkResponse(code = 404, headers = NetworkHeaders.EMPTY),
        )
        val loader = ImageLoader.Builder(PlatformContext())
            .networkFetcher { client }
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("https://example.com/missing.png")
                    .build(),
            )
            assertIs<ErrorResult>(result)
            assertIs<HttpException>(result.throwable)
        } finally {
            loader.shutdown()
        }
    }

    private class FakeNetworkClient(
        private val response: NetworkResponse,
    ) : NetworkClient {
        var lastRequest: NetworkRequest? = null

        override suspend fun <T> executeRequest(
            request: NetworkRequest,
            block: suspend (NetworkResponse) -> T,
        ): T {
            lastRequest = request
            return block(response)
        }
    }

    private companion object {
        const val DATA_URI =
            "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAANklEQVR4nA3IQQEAMAwCMZRUCUqqBCVTgr9b84wkYQ2RqRbJg23ipc5FjLMkoXkXXdyQPtryAbjxINHKk4IyAAAAAElFTkSuQmCC"
    }
}
