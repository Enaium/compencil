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

/** An asynchronous HTTP client abstraction used by [NetworkFetcher]. */
interface NetworkClient {
    suspend fun <T> executeRequest(
        request: NetworkRequest,
        block: suspend (response: NetworkResponse) -> T,
    ): T
}

/** An HTTP request produced by [NetworkFetcher]. */
data class NetworkRequest(
    val url: String,
    val method: String = "GET",
    val headers: NetworkHeaders = NetworkHeaders.EMPTY,
    val body: NetworkRequestBody? = null,
    val extras: Extras = Extras.EMPTY,
) {
    @Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    constructor(
        url: String,
        method: String = "GET",
        headers: NetworkHeaders = NetworkHeaders.EMPTY,
        body: NetworkRequestBody? = null,
    ) : this(url, method, headers, body, Extras.EMPTY)

    @Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    fun copy(
        url: String = this.url,
        method: String = this.method,
        headers: NetworkHeaders = this.headers,
        body: NetworkRequestBody? = this.body,
    ): NetworkRequest = NetworkRequest(url, method, headers, body, extras)
}

/** A request body that can be produced without an HTTP dependency. */
interface NetworkRequestBody {
    suspend fun bytes(): ByteArray
}

/** Create a byte-array request body. */
fun NetworkRequestBody(bytes: ByteArray): NetworkRequestBody = ByteArrayRequestBody(bytes)

private class ByteArrayRequestBody(
    private val bytes: ByteArray,
) : NetworkRequestBody {
    override suspend fun bytes(): ByteArray = bytes
}

/** An HTTP response returned by a [NetworkClient]. */
data class NetworkResponse(
    val code: Int = 200,
    val requestMillis: Long = 0L,
    val responseMillis: Long = 0L,
    val headers: NetworkHeaders = NetworkHeaders.EMPTY,
    val body: NetworkResponseBody? = null,
    val delegate: Any? = null,
)

/** A response body that can be consumed without an HTTP dependency. */
interface NetworkResponseBody : AutoCloseable {
    suspend fun bytes(): ByteArray
}

/** Create a byte-array response body. */
fun NetworkResponseBody(bytes: ByteArray): NetworkResponseBody = ByteArrayResponseBody(bytes)

private class ByteArrayResponseBody(
    private val bytes: ByteArray,
) : NetworkResponseBody {
    override suspend fun bytes(): ByteArray = bytes
    override fun close() = Unit
}

/** Thrown for a non-2xx HTTP response. */
class HttpException(val response: NetworkResponse) : RuntimeException("HTTP ${response.code}")
