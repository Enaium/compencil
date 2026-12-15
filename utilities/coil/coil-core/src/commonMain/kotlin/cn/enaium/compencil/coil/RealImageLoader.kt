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

import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.ImageFetchResult
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.intercept.Interceptor
import cn.enaium.compencil.coil.memory.MemoryCache
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.request.NullRequestData
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.util.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CACHE_IS_SAMPLED = "cn.enaium.compencil.coil.isSampled"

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

    override fun enqueue(request: ImageRequest): cn.enaium.compencil.coil.request.Disposable {
        val requestJob = scope.launch { execute(request) }
        return cn.enaium.compencil.coil.request.Disposable { requestJob.cancel() }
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

        val fetchedDiskCacheKey = fetched.diskCacheKey
        val result = when (fetched) {
            is ImageFetchResult -> fetched.image to fetched.isSampled
            is SourceFetchResult -> {
                var decoderIndex = 0
                var decoded: cn.enaium.compencil.coil.decode.DecodeResult? = null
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
            diskCacheKey = fetchedDiskCacheKey,
            isSampled = result.second,
        )
    }

    private fun optionsOf(request: ImageRequest, size: Size): cn.enaium.compencil.coil.request.Options =
        cn.enaium.compencil.coil.request.Options(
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
