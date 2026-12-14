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

package coil3

import coil3.decode.DataSource
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.ImageFetchResult
import coil3.fetch.SourceFetchResult
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.NullRequestData
import coil3.request.NullRequestDataException
import coil3.request.SuccessResult
import coil3.size.Size
import coil3.util.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CACHE_IS_SAMPLED = "coil3.isSampled"

internal class RealImageLoader(
    internal val options: Options,
) : ImageLoader {

    internal data class Options(
        val context: PlatformContext,
        val defaults: ImageRequest.Defaults,
        val memoryCacheLazy: Lazy<MemoryCache?>,
        val diskCacheLazy: Lazy<DiskCache?>,
        val eventListenerFactory: EventListener.Factory?,
        val componentRegistry: ComponentRegistry,
        val logger: Logger,
    )

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)

    override val defaults: ImageRequest.Defaults get() = options.defaults

    override val components: ComponentRegistry get() = options.componentRegistry

    override val memoryCache: MemoryCache? get() = options.memoryCacheLazy.value

    override val diskCache: DiskCache? get() = options.diskCacheLazy.value

    override fun enqueue(request: ImageRequest): coil3.request.Disposable {
        val requestJob = scope.launch { execute(request) }
        return coil3.request.Disposable { requestJob.cancel() }
    }

    override suspend fun execute(request: ImageRequest): ImageResult =
        withContext(Dispatchers.Default) {
            val effectiveRequest = request.withDefaults(options.defaults)
            val eventListener = options.eventListenerFactory?.create(effectiveRequest)
            effectiveRequest.target?.onStart(effectiveRequest.placeholder())
            effectiveRequest.listener?.onStart(effectiveRequest)
            eventListener?.onStart(effectiveRequest)
            try {
                val result = executeRequest(effectiveRequest)
                when (result) {
                    is SuccessResult -> {
                        effectiveRequest.target?.onSuccess(result.image)
                        effectiveRequest.listener?.onSuccess(effectiveRequest, result)
                        eventListener?.onSuccess(effectiveRequest, result)
                    }
                    is ErrorResult -> {
                        effectiveRequest.target?.onError(result.image)
                        effectiveRequest.listener?.onError(effectiveRequest, result)
                        eventListener?.onError(effectiveRequest, result)
                    }
                }
                result
            } catch (cancel: CancellationException) {
                effectiveRequest.listener?.onCancel(effectiveRequest)
                eventListener?.onCancel(effectiveRequest)
                throw cancel
            } catch (error: Throwable) {
                val result = ErrorResult(effectiveRequest.error(), effectiveRequest, error)
                effectiveRequest.target?.onError(result.image)
                effectiveRequest.listener?.onError(effectiveRequest, result)
                eventListener?.onError(effectiveRequest, result)
                result
            }
        }

    private suspend fun executeRequest(request: ImageRequest): ImageResult {
        val size = try {
            request.sizeResolver.size()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            Size.ORIGINAL
        }
        return intercept(request, size, 0)
    }

    private suspend fun intercept(request: ImageRequest, size: Size, index: Int): ImageResult {
        val interceptors = components.interceptors
        if (index >= interceptors.size) return load(request, size)
        val interceptor = interceptors[index]
        val chain = object : Interceptor.Chain {
            override val request: ImageRequest get() = request
            override val size: Size get() = size
            override suspend fun proceed(request: ImageRequest): ImageResult =
                this@RealImageLoader.intercept(request, size, index + 1)
        }
        return interceptor.intercept(chain)
    }

    private suspend fun load(request: ImageRequest, size: Size): ImageResult {
        val options = optionsOf(request, size)
        val mappedData = components.map(request.data, options)
        if (mappedData is NullRequestData) {
            return ErrorResult(request.fallback(), request, NullRequestDataException())
        }
        val keyString = request.memoryCacheKey ?: components.key(mappedData, options)
        val cacheExtras = request.memoryCacheKeyExtras + mapOf(
            "coil3.size" to "${size.width}:${size.height}",
            "coil3.scale" to request.scale.name,
            "coil3.precision" to request.precision.name,
        )
        val key = keyString?.let { MemoryCache.Key(it, cacheExtras) }

        if (request.memoryCachePolicy.readEnabled && key != null) {
            memoryCache?.get(key)?.let { value ->
                return SuccessResult(
                    image = value.image,
                    request = request,
                    dataSource = DataSource.MEMORY,
                    memoryCacheKey = key,
                    isSampled = value.extras[CACHE_IS_SAMPLED] as? Boolean ?: false,
                )
            }
        }

        var fetcherIndex = 0
        var fetched: FetchResult? = null
        while (fetched == null) {
            val next = components.newFetcher(mappedData, options, this, fetcherIndex) ?: break
            fetched = next.first.fetch()
            fetcherIndex = next.second + 1
        }
        if (fetched == null) {
            return ErrorResult(
                request.error(),
                request,
                IllegalStateException("No fetcher for ${mappedData::class.simpleName}"),
            )
        }

        val result = when (fetched) {
            is ImageFetchResult -> fetched.image to fetched.isSampled
            is SourceFetchResult -> {
                var decoderIndex = 0
                var decoded: coil3.decode.DecodeResult? = null
                while (decoded == null) {
                    val next = components.newDecoder(fetched, options, this, decoderIndex) ?: break
                    decoded = next.first.decode()
                    decoderIndex = next.second + 1
                }
                if (decoded == null) {
                    return ErrorResult(
                        request.error(),
                        request,
                        IllegalStateException("No decoder for ${fetched.mimeType ?: "unknown"} image"),
                    )
                }
                decoded.image to decoded.isSampled
            }
        }

        val image = result.first
        if (request.memoryCachePolicy.writeEnabled && key != null) {
            memoryCache?.set(
                key,
                MemoryCache.Value(image, mapOf(CACHE_IS_SAMPLED to result.second)),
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
            isSampled = result.second,
        )
    }

    private fun optionsOf(request: ImageRequest, size: Size): coil3.request.Options =
        coil3.request.Options(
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
            memoryCacheLazy = lazyOf(memoryCache),
            diskCacheLazy = lazyOf(diskCache),
            eventListenerFactory = options.eventListenerFactory,
            componentRegistry = options.componentRegistry,
            logger = options.logger,
        ),
    )
}
