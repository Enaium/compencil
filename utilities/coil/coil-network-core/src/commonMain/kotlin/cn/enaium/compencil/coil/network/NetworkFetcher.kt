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
import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.ImageSource
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.request.Options

/** A [Fetcher] that delegates HTTP transport to a [NetworkClient] and uses
 * the image loader's [DiskCache] for encoded responses. */
class NetworkFetcher(
    private val url: String,
    private val options: Options,
    private val networkClient: Lazy<NetworkClient>,
    private val diskCache: Lazy<DiskCache?> = lazyOf(null),
    private val cacheStrategy: Lazy<CacheStrategy> = lazyOf(CacheStrategy.DEFAULT),
    private val connectivityChecker: Lazy<ConnectivityChecker> = lazyOf(ConnectivityChecker.ONLINE),
    private val concurrentRequestStrategy: Lazy<ConcurrentRequestStrategy> =
        lazyOf(ConcurrentRequestStrategy.UNCOORDINATED),
) : Fetcher {

    @Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    constructor(
        url: String,
        options: Options,
        networkClient: Lazy<NetworkClient>,
        diskCache: Lazy<DiskCache?>,
        cacheStrategy: Lazy<CacheStrategy>,
        connectivityChecker: ConnectivityChecker,
    ) : this(
        url = url,
        options = options,
        networkClient = networkClient,
        diskCache = diskCache,
        cacheStrategy = cacheStrategy,
        connectivityChecker = lazyOf(connectivityChecker),
        concurrentRequestStrategy = lazyOf(ConcurrentRequestStrategy.UNCOORDINATED),
    )

    override suspend fun fetch(): FetchResult = concurrentRequestStrategy.value.apply(diskCacheKey) {
        doFetch()
    }

    private suspend fun doFetch(): FetchResult {
        var snapshot = readFromDiskCache()
        var cachedResponse: NetworkResponse? = null
        val online = connectivityChecker.value.isOnline()
        try {
            var readResult: CacheStrategy.ReadResult? = null
            if (snapshot != null) {
                val cached = CacheNetworkResponse.read(snapshot.metadata)
                cachedResponse = cached
                if (cached == null) {
                    if (snapshot.metadata.isEmpty()) {
                        // Manually populated entries have no metadata; serve the data as-is.
                        return sourceResult(snapshot.data, getMimeType(url, null), DataSource.DISK)
                    }
                    // Unknown/corrupt metadata: fall through and re-fetch.
                } else {
                    readResult = cacheStrategy.value.read(cached, newRequest(online), options)
                    val response = readResult.response
                    if (response != null) {
                        throwIfFailure(response)
                        return sourceResult(
                            snapshot.data,
                            getMimeType(url, response.headers["Content-Type"]),
                            DataSource.DISK,
                        )
                    }
                }
            }

            if (!options.networkCachePolicy.readEnabled || !online) {
                throw HttpException(NetworkResponse(code = 504))
            }

            val request = readResult?.request ?: newRequest(online)
            return networkClient.value.executeRequest(request) { response ->
                if (response.code == HTTP_NOT_MODIFIED) {
                    response.body?.close()
                    if (cachedResponse != null && snapshot != null) {
                        if (options.diskCachePolicy.writeEnabled) {
                            writeToDiskCache(
                                snapshot = snapshot,
                                cachedResponse = cachedResponse,
                                networkRequest = request,
                                networkResponse = response,
                                bytes = snapshot.data,
                                preserveData = true,
                            )
                        }
                        return@executeRequest sourceResult(
                            snapshot.data,
                            getMimeType(url, cachedResponse.headers["Content-Type"]),
                            DataSource.DISK,
                        )
                    }
                    throw HttpException(response)
                }

                val body = response.body
                if (body == null) {
                    if (response.code !in 200 until 300) throw HttpException(response)
                    error("HTTP response has no body")
                }
                val bytes = try {
                    body.bytes()
                } finally {
                    body.close()
                }
                val mimeType = getMimeType(url, response.headers["Content-Type"])

                if (options.diskCachePolicy.writeEnabled) {
                    writeToDiskCache(snapshot, cachedResponse, request, response, bytes)
                }

                if (response.code !in 200 until 300) throw HttpException(response)
                sourceResult(bytes, mimeType, DataSource.NETWORK)
            }
        } finally {
            snapshot?.close()
        }
    }

    private suspend fun writeToDiskCache(
        snapshot: DiskCache.Snapshot?,
        cachedResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        bytes: ByteArray,
        preserveData: Boolean = false,
    ) {
        val writeResult = cacheStrategy.value.write(
            cacheResponse = cachedResponse,
            networkRequest = networkRequest,
            networkResponse = networkResponse.copy(body = NetworkResponseBody(bytes)),
            options = options,
        )
        val response = writeResult.response ?: return
        if (response.body == null && !preserveData) return

        val editor = if (snapshot != null) {
            snapshot.closeAndOpenEditor()
        } else {
            diskCache.value?.openEditor(diskCacheKey)
        } ?: return

        try {
            editor.metadata = CacheNetworkResponse.write(response)
            editor.data = bytes
            editor.commit()
        } catch (_: Exception) {
            editor.abort()
        }
    }

    private fun throwIfFailure(response: NetworkResponse) {
        if (response.code !in 200 until 300 && response.code != HTTP_NOT_MODIFIED) {
            throw HttpException(response)
        }
    }

    private fun readFromDiskCache(): DiskCache.Snapshot? {
        if (!options.diskCachePolicy.readEnabled) return null
        return diskCache.value?.openSnapshot(diskCacheKey)
    }

    private fun sourceResult(bytes: ByteArray, mimeType: String?, dataSource: DataSource): SourceFetchResult =
        SourceFetchResult(
            source = ImageSource(bytes, mimeType),
            mimeType = mimeType,
            dataSource = dataSource,
            diskCacheKey = diskCacheKey,
        )

    private fun newRequest(online: Boolean): NetworkRequest {
        val headers = options.httpHeaders.newBuilder()
        val diskRead = options.diskCachePolicy.readEnabled
        val networkRead = options.networkCachePolicy.readEnabled && online
        when {
            !networkRead && diskRead -> {
                headers["Cache-Control"] = "only-if-cached, max-stale=2147483647"
            }
            networkRead && !diskRead -> {
                headers["Cache-Control"] = if (options.diskCachePolicy.writeEnabled) {
                    "no-cache"
                } else {
                    "no-cache, no-store"
                }
            }
            !networkRead && !diskRead -> {
                headers["Cache-Control"] = "no-cache, only-if-cached"
            }
        }
        return NetworkRequest(
            url = url,
            method = options.httpMethod,
            headers = headers.build(),
            body = options.httpBody,
            extras = options.extras,
        )
    }

    class Factory(
        networkClient: () -> NetworkClient,
        cacheStrategy: () -> CacheStrategy = { CacheStrategy.DEFAULT },
        connectivityChecker: (PlatformContext) -> ConnectivityChecker = ::ConnectivityChecker,
        concurrentRequestStrategy: () -> ConcurrentRequestStrategy =
            { ConcurrentRequestStrategy.UNCOORDINATED },
    ) : Fetcher.Factory<Uri> {

        /** Source-compatible constructor for callers using the old parameter order. */
        constructor(
            networkClient: () -> NetworkClient,
            connectivityChecker: (PlatformContext) -> ConnectivityChecker,
            concurrentRequestStrategy: () -> ConcurrentRequestStrategy =
                { ConcurrentRequestStrategy.UNCOORDINATED },
        ) : this(
            networkClient = networkClient,
            cacheStrategy = { CacheStrategy.DEFAULT },
            connectivityChecker = connectivityChecker,
            concurrentRequestStrategy = concurrentRequestStrategy,
        )

        private val networkClientLazy = lazy(networkClient)
        private val cacheStrategyLazy = lazy(cacheStrategy)
        private val connectivityChecker = connectivityChecker
        private val concurrentRequestStrategyLazy = lazy(concurrentRequestStrategy)

        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? {
            if (data.scheme != "http" && data.scheme != "https") return null
            return NetworkFetcher(
                url = data.toString(),
                options = options,
                networkClient = networkClientLazy,
                diskCache = lazyOf(imageLoader.diskCache),
                cacheStrategy = cacheStrategyLazy,
                connectivityChecker = lazyOf(connectivityChecker(options.context)),
                concurrentRequestStrategy = concurrentRequestStrategyLazy,
            )
        }
    }

    private val diskCacheKey: String
        get() = options.diskCacheKey ?: url
}

/** Register a network fetcher backed by [networkClient]. */
fun ImageLoader.Builder.networkFetcher(networkClient: () -> NetworkClient): ImageLoader.Builder = apply {
    components {
        add(NetworkFetcher.Factory(networkClient))
    }
}

private fun getMimeType(url: String, contentType: String?): String? {
    val normalized = contentType?.substringBefore(';')?.trim()?.ifEmpty { null }
    if (normalized != null && normalized != "text/plain") return normalized
    return when (url.substringBefore('?').substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        "json" -> "application/json"
        else -> normalized
    }
}

private const val HTTP_NOT_MODIFIED = 304
