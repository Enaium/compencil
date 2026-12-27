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

import cn.enaium.compencil.coil.request.Options
import kotlin.jvm.JvmField

/**
 * Controls whether a cached network response can be reused.
 *
 * The default strategy uses a cached response when available. Register
 * `coil-network-cache-control` for HTTP freshness and revalidation.
 */
interface CacheStrategy {

    suspend fun read(
        cacheResponse: NetworkResponse,
        networkRequest: NetworkRequest,
        options: Options,
    ): ReadResult

    suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): WriteResult

    class ReadResult {
        val request: NetworkRequest?
        val response: NetworkResponse?

        constructor(request: NetworkRequest) {
            this.request = request
            this.response = null
        }

        constructor(response: NetworkResponse) {
            this.request = null
            this.response = response
        }

        override fun equals(other: Any?): Boolean =
            other is ReadResult && request == other.request && response == other.response

        override fun hashCode(): Int = 31 * (request?.hashCode() ?: 0) + (response?.hashCode() ?: 0)

        override fun toString(): String = "ReadResult(request=$request, response=$response)"
    }

    class WriteResult {
        val response: NetworkResponse?

        constructor(response: NetworkResponse) {
            this.response = response
        }

        private constructor() {
            this.response = null
        }

        override fun equals(other: Any?): Boolean =
            other is WriteResult && response == other.response

        override fun hashCode(): Int = response?.hashCode() ?: 0

        override fun toString(): String = "WriteResult(response=$response)"

        companion object {
            @JvmField
            val DISABLED = WriteResult()
        }
    }

    companion object {
        @JvmField
        val DEFAULT: CacheStrategy = DefaultCacheStrategy()
    }
}

private class DefaultCacheStrategy : CacheStrategy {
    override suspend fun read(
        cacheResponse: NetworkResponse,
        networkRequest: NetworkRequest,
        options: Options,
    ): CacheStrategy.ReadResult = CacheStrategy.ReadResult(cacheResponse)

    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): CacheStrategy.WriteResult {
        if (networkResponse.code == HTTP_NOT_MODIFIED && cacheResponse != null) {
            val headers = cacheResponse.headers.newBuilder()
            networkResponse.headers.asMap().forEach { (name, values) ->
                headers.set(name, values)
            }
            return CacheStrategy.WriteResult(
                networkResponse.copy(headers = headers.build(), body = null),
            )
        }
        if (networkResponse.code in 200 until 300 || networkResponse.code in CACHEABLE_STATUS_CODES) {
            return CacheStrategy.WriteResult(networkResponse)
        }
        return CacheStrategy.WriteResult.DISABLED
    }

    private companion object {
        const val HTTP_NOT_MODIFIED = 304
        val CACHEABLE_STATUS_CODES = setOf(300, 301, 404, 405, 410, 414, 501)
    }
}
