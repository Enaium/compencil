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
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.request.transformations
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.ImageFetchResult
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.intercept.Interceptor
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.coil.target.Target
import cn.enaium.compencil.coil.transform.Transformation
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class PipelineApiTest {

    @Test
    fun eventListenerReceivesPipelineCallbacks() = runBlocking<Unit> {
        val events = mutableListOf<String>()
        val listener = object : EventListener() {
            override fun onStart(request: ImageRequest) {
                events += "start"
            }

            override fun resolveSizeStart(request: ImageRequest, sizeResolver: cn.enaium.compencil.coil.size.SizeResolver) {
                events += "resolveSizeStart"
            }

            override fun resolveSizeEnd(request: ImageRequest, size: Size) {
                events += "resolveSizeEnd"
            }

            override fun mapStart(request: ImageRequest, input: Any) {
                events += "mapStart"
            }

            override fun mapEnd(request: ImageRequest, output: Any) {
                events += "mapEnd"
            }

            override fun keyStart(request: ImageRequest, input: Any) {
                events += "keyStart"
            }

            override fun keyEnd(request: ImageRequest, output: String?) {
                events += "keyEnd"
            }

            override fun fetchStart(request: ImageRequest, fetcher: Fetcher, options: cn.enaium.compencil.coil.request.Options) {
                events += "fetchStart"
            }

            override fun fetchEnd(
                request: ImageRequest,
                fetcher: Fetcher,
                options: cn.enaium.compencil.coil.request.Options,
                result: FetchResult?,
            ) {
                events += "fetchEnd"
            }

            override fun transformStart(request: ImageRequest, input: ImageBitmap) {
                events += "transformStart"
            }

            override fun transformEnd(request: ImageRequest, output: ImageBitmap) {
                events += "transformEnd"
            }

            override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                events += "success"
            }

            override fun onError(request: ImageRequest, result: ErrorResult) {
                events += "error"
            }
        }
        val transformation = object : Transformation() {
            override val cacheKey: String = "noop"
            override suspend fun transform(input: ImageBitmap, size: Size): ImageBitmap = input
        }
        val loader = ImageLoader.Builder(PlatformContext())
            .eventListener(listener)
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:image/png;base64,$DATA_URI")
                    .size(8, 8)
                    .transformations(transformation)
                    .build(),
            )
            assertIs<SuccessResult>(result)
            assertTrue(events.contains("start"))
            assertTrue(events.contains("resolveSizeStart"))
            assertTrue(events.contains("resolveSizeEnd"))
            assertTrue(events.contains("mapStart"))
            assertTrue(events.contains("mapEnd"))
            assertTrue(events.contains("keyStart"))
            assertTrue(events.contains("keyEnd"))
            assertTrue(events.contains("fetchStart"))
            assertTrue(events.contains("fetchEnd"))
            assertTrue(events.contains("transformStart"))
            assertTrue(events.contains("transformEnd"))
            assertTrue(events.contains("success"))
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun placeholderMemoryCacheKeySuppliesTargetPlaceholder() = runBlocking<Unit> {
        val loader = ImageLoader(PlatformContext())
        try {
            val first = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
                    .size(8, 8)
                    .memoryCacheKey("placeholder")
                    .build(),
            )
            assertIs<SuccessResult>(first)
            val cacheKey = assertNotNull(first.memoryCacheKey)
            var captured: Image? = null
            val target = object : Target {
                override fun onStart(placeholder: Image?) {
                    captured = placeholder
                }

                override fun onError(error: Image?) = Unit

                override fun onSuccess(result: Image) = Unit
            }
            val second = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data(ImageBitmap.filled(2, 2, 0xFF00FF00.toInt()))
                    .size(8, 8)
                    .placeholderMemoryCacheKey(cacheKey)
                    .target(target)
                    .build(),
            )
            assertIs<SuccessResult>(second)
            assertSame(first.image, captured)
            assertTrue(second.isPlaceholderCached)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun interceptorChainSupportsWithRequestAndWithSize() = runBlocking<Unit> {
        val context = PlatformContext()
        val loader = ImageLoader.Builder(context)
            .components {
                add(object : Interceptor {
                    override suspend fun intercept(chain: Interceptor.Chain): cn.enaium.compencil.coil.request.ImageResult {
                        val rewritten = chain.withRequest(
                            chain.request.newBuilder().memoryCacheKey("intercepted").build(),
                        ).withSize(Size(4, 4))
                        assertEquals(
                            4,
                            (rewritten.size.width as cn.enaium.compencil.coil.size.Dimension.Pixels).px,
                        )
                        return rewritten.proceed()
                    }
                })
            }
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(context)
                    .data(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
                    .size(8, 8)
                    .build(),
            )
            assertIs<SuccessResult>(result)
            assertEquals("intercepted", result.memoryCacheKey?.key)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun disposableExposesJobAndCancellation() = runBlocking<Unit> {
        val context = PlatformContext()
        val slowData = Any()
        val loader = ImageLoader.Builder(context)
            .components {
                add(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult {
                            delay(1_000)
                            return ImageFetchResult(
                                image = BitmapImage(ImageBitmap.filled(1, 1, 0xFFFFFFFF.toInt())),
                                isSampled = false,
                                dataSource = DataSource.NETWORK,
                            )
                        }
                    }
                })
            }
            .build()
        try {
            val request = ImageRequest.Builder(context).data(slowData).build()
            val disposable = loader.enqueue(request)
            assertFalse(disposable.isDisposed)
            assertTrue(disposable.job.isActive)
            disposable.dispose()
            assertTrue(disposable.isDisposed)
            assertFalse(disposable.job.isActive)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun customFetcherFactoryAndCoroutineContextsAreAccepted() = runBlocking<Unit> {
        val context = PlatformContext()
        val loader = ImageLoader.Builder(context).build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(context)
                    .data(BitmapImage(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt())))
                    .fetcherFactory(object : Fetcher.Factory<BitmapImage> {
                        override fun create(
                            data: BitmapImage,
                            options: cn.enaium.compencil.coil.request.Options,
                            imageLoader: ImageLoader,
                        ): Fetcher = object : Fetcher {
                            override suspend fun fetch(): FetchResult = ImageFetchResult(
                                image = data,
                                isSampled = false,
                                dataSource = DataSource.MEMORY,
                            )
                        }
                    })
                    .coroutineContext(kotlin.coroutines.EmptyCoroutineContext)
                    .precision(Precision.EXACT)
                    .scale(Scale.FIT)
                    .build(),
            )
            assertIs<SuccessResult>(result)
            assertEquals(DataSource.MEMORY, result.dataSource)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun memoryCachePreservesDiskCacheKey() = runBlocking<Unit> {
        val context = PlatformContext()
        val fetchedImage = BitmapImage(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
        var fetchCount = 0
        val loader = ImageLoader.Builder(context)
            .components {
                add(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult {
                            fetchCount++
                            return ImageFetchResult(
                                image = fetchedImage,
                                isSampled = false,
                                dataSource = DataSource.NETWORK,
                                diskCacheKey = "disk-key",
                            )
                        }
                    }
                })
            }
            .build()
        try {
            val request = ImageRequest.Builder(context)
                .data(Any())
                .memoryCacheKey("memory-cache-key")
                .build()
            val first = assertIs<SuccessResult>(loader.execute(request))
            assertEquals("disk-key", first.diskCacheKey)

            val second = assertIs<SuccessResult>(loader.execute(request))
            assertEquals(DataSource.MEMORY_CACHE, second.dataSource)
            assertEquals("disk-key", second.diskCacheKey)
            assertEquals(1, fetchCount)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun nullRequestDataUsesFallbackAndSkipsOnStart() = runBlocking<Unit> {
        val context = PlatformContext()
        val fallback = ColorImage(Color.Red)
        var started = false
        var targetError: Image? = null
        var listenerError = false
        val loader = ImageLoader(context)
        try {
            val request = ImageRequest.Builder(context)
                .fallback(fallback)
                .target(
                    onStart = { started = true },
                    onError = { targetError = it },
                )
                .listener(
                    onError = { _, _ -> listenerError = true },
                )
                .build()
            val result = assertIs<ErrorResult>(loader.execute(request))
            assertIs<NullRequestDataException>(result.throwable)
            assertSame(fallback, result.image)
            assertFalse(started)
            assertSame(fallback, targetError)
            assertTrue(listenerError)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun cancellationInvokesOnCancelWithoutTargetError() = runBlocking<Unit> {
        val context = PlatformContext()
        val data = Any()
        val started = CompletableDeferred<Unit>()
        var targetStarted = false
        var targetError = false
        var cancelled = false
        val loader = ImageLoader.Builder(context)
            .components {
                add(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult {
                            started.complete(Unit)
                            delay(10_000)
                            return ImageFetchResult(
                                image = BitmapImage(ImageBitmap.filled(1, 1, 0xFFFFFFFF.toInt())),
                                isSampled = false,
                                dataSource = DataSource.NETWORK,
                            )
                        }
                    }
                })
            }
            .build()
        try {
            val request = ImageRequest.Builder(context)
                .data(data)
                .target(
                    onStart = { targetStarted = true },
                    onError = { targetError = true },
                )
                .listener(
                    onCancel = { cancelled = true },
                )
                .build()
            val job = launch {
                try {
                    loader.execute(request)
                } catch (_: CancellationException) {
                    // Expected.
                }
            }
            started.await()
            job.cancelAndJoin()
            assertTrue(targetStarted)
            assertFalse(targetError)
            assertTrue(cancelled)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun failingSizeResolverProducesErrorResult() = runBlocking<Unit> {
        val context = PlatformContext()
        val loader = ImageLoader(context)
        try {
            val resolver = SizeResolver {
                throw IllegalStateException("size failure")
            }
            val request = ImageRequest.Builder(context)
                .data(BitmapImage(ImageBitmap.filled(1, 1, 0xFFFFFFFF.toInt())))
                .size(resolver)
                .build()
            val result = assertIs<ErrorResult>(loader.execute(request))
            assertIs<IllegalStateException>(result.throwable)
        } finally {
            loader.shutdown()
        }
    }

    private companion object {
        const val DATA_URI =
            "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAANklEQVR4nA3IQQEAMAwCMZRUCUqqBCVTgr9b84wkYQ2RqRbJg23ipc5FjLMkoXkXXdyQPtryAbjxINHKk4IyAAAAAElFTkSuQmCC"
    }
}
