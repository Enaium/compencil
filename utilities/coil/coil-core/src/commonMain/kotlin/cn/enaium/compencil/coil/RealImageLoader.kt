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

package cn.enaium.compencil.coil

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.DecodeResult
import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.fetch.ImageFetchResult
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.intercept.Interceptor
import cn.enaium.compencil.coil.memory.MemoryCache
import cn.enaium.compencil.coil.request.Disposable
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.request.NullRequestData
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.OneShotDisposable
import cn.enaium.compencil.coil.request.Options as RequestOptions
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.request.transformations
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.util.Logger
import cn.enaium.compencil.coil.util.log
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext

private const val CACHE_IS_SAMPLED = "cn.enaium.compencil.coil.isSampled"
private const val CACHE_DISK_CACHE_KEY = "cn.enaium.compencil.coil.diskCacheKey"
private const val TAG = "RealImageLoader"

internal class RealImageLoader(
    internal val options: Options,
) : ImageLoader {

    internal data class Options(
        val context: PlatformContext,
        val defaults: ImageRequest.Defaults,
        val mainCoroutineContextLazy: Lazy<CoroutineContext>,
        val memoryCacheLazy: Lazy<MemoryCache?>,
        val diskCacheLazy: Lazy<DiskCache?>,
        val eventListenerFactory: EventListener.Factory,
        val componentRegistry: ComponentRegistry,
        val logger: Logger,
    )

    private val job = SupervisorJob()
    private val scope = CoroutineScope(options.mainCoroutineContextLazy.value + job)

    override val defaults: ImageRequest.Defaults get() = options.defaults

    override val components: ComponentRegistry get() = options.componentRegistry

    override val memoryCache: MemoryCache? get() = options.memoryCacheLazy.value

    override val diskCache: DiskCache? get() = options.diskCacheLazy.value

    override fun enqueue(request: ImageRequest): Disposable {
        val deferred = scope.async { execute(request) }
        return OneShotDisposable(deferred)
    }

    override suspend fun execute(request: ImageRequest): ImageResult {
        val effectiveRequest = request.withDefaults(options.defaults)
        val eventListener = options.eventListenerFactory.create(effectiveRequest)
        return try {
            if (effectiveRequest.data == NullRequestData) {
                throw NullRequestDataException()
            }
            val cachedPlaceholder = effectiveRequest.placeholderMemoryCacheKey?.let { memoryCache?.get(it)?.image }
            effectiveRequest.target?.onStart(cachedPlaceholder ?: effectiveRequest.placeholder())
            eventListener.onStart(effectiveRequest)
            effectiveRequest.listener?.onStart(effectiveRequest)
            val sizeResolver = effectiveRequest.sizeResolver
            eventListener.resolveSizeStart(effectiveRequest, sizeResolver)
            val size = sizeResolver.size()
            eventListener.resolveSizeEnd(effectiveRequest, size)
            val result = withContextIf(effectiveRequest.interceptorCoroutineContext) {
                intercept(effectiveRequest, size, 0, eventListener, cachedPlaceholder != null)
            }
            notifyResult(result, effectiveRequest, eventListener)
            result
        } catch (cancel: CancellationException) {
            options.logger.log(TAG, Logger.Level.Info) {
                "Cancelled - ${effectiveRequest.data}"
            }
            eventListener.onCancel(effectiveRequest)
            effectiveRequest.listener?.onCancel(effectiveRequest)
            throw cancel
        } catch (error: Throwable) {
            val result = ErrorResult(
                image = if (error is NullRequestDataException) {
                    effectiveRequest.fallback() ?: effectiveRequest.error()
                } else {
                    effectiveRequest.error()
                },
                request = effectiveRequest,
                throwable = error,
            )
            notifyResult(result, effectiveRequest, eventListener)
            result
        }
    }

    private fun notifyResult(
        result: ImageResult,
        request: ImageRequest,
        eventListener: EventListener,
    ) {
        when (result) {
            is SuccessResult -> {
                options.logger.log(TAG, Logger.Level.Info) {
                    "${result.dataSource.name} Successful - ${request.data}"
                }
                request.target?.onSuccess(result.image)
                eventListener.onSuccess(request, result)
                request.listener?.onSuccess(request, result)
            }
            is ErrorResult -> {
                options.logger.log(TAG, result.throwable) {
                    "Failed - ${request.data}"
                }
                request.target?.onError(result.image)
                eventListener.onError(request, result)
                request.listener?.onError(request, result)
            }
        }
    }

    private suspend fun intercept(
        request: ImageRequest,
        size: Size,
        index: Int,
        eventListener: EventListener,
        isPlaceholderCached: Boolean,
    ): ImageResult {
        val interceptors = components.interceptors
        if (index >= interceptors.size) {
            return load(request, size, eventListener, isPlaceholderCached)
        }
        val interceptor = interceptors[index]
        val chain = chain(request, size, index, eventListener, isPlaceholderCached)
        return interceptor.intercept(chain)
    }

    private fun chain(
        request: ImageRequest,
        size: Size,
        index: Int,
        eventListener: EventListener,
        isPlaceholderCached: Boolean,
    ): Interceptor.Chain = object : Interceptor.Chain {
        override val request: ImageRequest = request

        override val size: Size = size

        override fun withRequest(request: ImageRequest): Interceptor.Chain =
            chain(request, size, index, eventListener, isPlaceholderCached)

        override fun withSize(size: Size): Interceptor.Chain =
            chain(request, size, index, eventListener, isPlaceholderCached)

        override suspend fun proceed(): ImageResult =
            intercept(request, size, index + 1, eventListener, isPlaceholderCached)

        override suspend fun proceed(request: ImageRequest): ImageResult =
            intercept(request, size, index + 1, eventListener, isPlaceholderCached)
    }

    private suspend fun load(
        request: ImageRequest,
        size: Size,
        eventListener: EventListener,
        isPlaceholderCached: Boolean,
    ): ImageResult {
        val baseOptions = optionsOf(request, size)
        eventListener.mapStart(request, request.data)
        val mappedData = components.map(request.data, baseOptions)
        eventListener.mapEnd(request, mappedData)
        if (mappedData is NullRequestData) {
            return ErrorResult(
                image = request.fallback() ?: request.error(),
                request = request,
                throwable = NullRequestDataException(),
            )
        }
        val options = baseOptions.copy(
            uri = mappedData as? Uri,
            diskCacheKey = request.diskCacheKey,
        )

        eventListener.keyStart(request, mappedData)
        val keyString = request.memoryCacheKey ?: components.key(mappedData, options)
        eventListener.keyEnd(request, keyString)
        val cacheExtras = request.memoryCacheKeyExtras + mapOf(
            "cn.enaium.compencil.coil.size" to "${size.width}:${size.height}",
            "cn.enaium.compencil.coil.scale" to request.scale.name,
            "cn.enaium.compencil.coil.precision" to request.precision.name,
        )
        val key = keyString?.let { MemoryCache.Key(it, cacheExtras) }

        if (request.memoryCachePolicy.readEnabled && key != null) {
            memoryCache?.get(key)?.let { value ->
                return SuccessResult(
                    image = value.image,
                    request = request,
                    dataSource = DataSource.MEMORY_CACHE,
                    memoryCacheKey = key,
                    diskCacheKey = value.extras[CACHE_DISK_CACHE_KEY] as? String,
                    isSampled = value.extras[CACHE_IS_SAMPLED] as? Boolean ?: false,
                    isPlaceholderCached = isPlaceholderCached,
                )
            }
        }

        var fetched: FetchResult? = null
        val customFetcherFactory = request.fetcherFactory
        if (customFetcherFactory != null && customFetcherFactory.second.isInstance(mappedData)) {
            @Suppress("UNCHECKED_CAST")
            val factory = customFetcherFactory.first as Fetcher.Factory<Any>
            val fetcher = factory.create(mappedData, options, this)
            if (fetcher != null) {
                fetched = fetchWithListener(request, fetcher, options, eventListener)
            }
        }
        var fetcherIndex = 0
        while (fetched == null) {
            val next = components.newFetcher(mappedData, options, this, fetcherIndex) ?: break
            fetcherIndex = next.second + 1
            fetched = fetchWithListener(request, next.first, options, eventListener)
        }
        if (fetched == null) {
            return ErrorResult(
                request.error(),
                request,
                IllegalStateException("No fetcher for ${mappedData::class.simpleName}"),
            )
        }

        val fetchedDiskCacheKey = fetched.diskCacheKey
        var image: Image
        var isSampled: Boolean
        when (fetched) {
            is ImageFetchResult -> {
                image = fetched.image
                isSampled = fetched.isSampled
            }
            is SourceFetchResult -> {
                var decoded: DecodeResult? = null
                val customDecoderFactory = request.decoderFactory
                if (customDecoderFactory != null) {
                    val decoder = customDecoderFactory.create(fetched, options, this)
                    if (decoder != null) {
                        decoded = decodeWithListener(request, decoder, options, eventListener)
                    }
                }
                var decoderIndex = 0
                while (decoded == null) {
                    val next = components.newDecoder(fetched, options, this, decoderIndex) ?: break
                    decoderIndex = next.second + 1
                    decoded = decodeWithListener(request, next.first, options, eventListener)
                }
                if (decoded == null) {
                    return ErrorResult(
                        request.error(),
                        request,
                        IllegalStateException("No decoder for ${fetched.mimeType ?: "unknown"} image"),
                    )
                }
                image = decoded.image
                isSampled = decoded.isSampled
            }
        }

        val transformations = request.transformations
        if (transformations.isNotEmpty()) {
            val inputBitmap = (image as? BitmapImage)?.bitmap ?: image.toImageBitmap()
            if (inputBitmap != null) {
                eventListener.transformStart(request, inputBitmap)
                var bitmap: ImageBitmap = inputBitmap
                for (transformation in transformations) {
                    bitmap = transformation.transform(bitmap, size)
                }
                eventListener.transformEnd(request, bitmap)
                image = BitmapImage(bitmap)
            }
        }

        if (request.memoryCachePolicy.writeEnabled && key != null) {
            val cacheValueExtras = buildMap {
                put(CACHE_IS_SAMPLED, isSampled)
                if (fetchedDiskCacheKey != null) {
                    put(CACHE_DISK_CACHE_KEY, fetchedDiskCacheKey)
                }
            }
            memoryCache?.set(
                key,
                MemoryCache.Value(image, cacheValueExtras),
            )
        }
        return SuccessResult(
            image = image,
            request = request,
            dataSource = when (fetched) {
                is ImageFetchResult -> fetched.dataSource
                is SourceFetchResult -> fetched.dataSource
            },
            memoryCacheKey = key.takeIf { request.memoryCachePolicy.writeEnabled },
            diskCacheKey = fetchedDiskCacheKey,
            isSampled = isSampled,
            isPlaceholderCached = isPlaceholderCached,
        )
    }

    private suspend fun fetchWithListener(
        request: ImageRequest,
        fetcher: Fetcher,
        options: RequestOptions,
        eventListener: EventListener,
    ): FetchResult? {
        eventListener.fetchStart(request, fetcher, options)
        val result = withContextIf(request.fetcherCoroutineContext) { fetcher.fetch() }
        eventListener.fetchEnd(request, fetcher, options, result)
        return result
    }

    private suspend fun decodeWithListener(
        request: ImageRequest,
        decoder: Decoder,
        options: RequestOptions,
        eventListener: EventListener,
    ): DecodeResult? {
        eventListener.decodeStart(request, decoder, options)
        val result = withContextIf(request.decoderCoroutineContext) { decoder.decode() }
        eventListener.decodeEnd(request, decoder, options, result)
        return result
    }

    private fun optionsOf(request: ImageRequest, size: Size): RequestOptions =
        RequestOptions(
            context = request.context,
            size = size,
            scale = request.scale,
            precision = request.precision,
            memoryCachePolicy = request.memoryCachePolicy,
            diskCachePolicy = request.diskCachePolicy,
            networkCachePolicy = request.networkCachePolicy,
            extras = request.extras,
            diskCacheKey = request.diskCacheKey,
        )

    override fun shutdown() {
        job.cancel()
        memoryCache?.clear()
        diskCache?.close()
    }

    override fun newBuilder(): ImageLoader.Builder = ImageLoader.Builder(
        Options(
            context = options.context,
            defaults = options.defaults,
            mainCoroutineContextLazy = options.mainCoroutineContextLazy,
            memoryCacheLazy = lazyOf(memoryCache),
            diskCacheLazy = lazyOf(diskCache),
            eventListenerFactory = options.eventListenerFactory,
            componentRegistry = options.componentRegistry,
            logger = options.logger,
        ),
    )
}

private suspend inline fun <T> withContextIf(
    context: CoroutineContext,
    crossinline block: suspend () -> T,
): T = if (context === EmptyCoroutineContext) block() else withContext(context) { block() }
