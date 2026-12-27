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

import cn.enaium.compencil.coil.annotation.ExperimentalCoilApi
import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.memory.MemoryCache
import cn.enaium.compencil.coil.request.CachePolicy
import cn.enaium.compencil.coil.request.Disposable
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.util.EmptyLogger
import cn.enaium.compencil.coil.util.Logger
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers

/** Loads images and owns the request pipeline, defaults and caches. */
interface ImageLoader {

    val defaults: ImageRequest.Defaults

    val components: ComponentRegistry

    val memoryCache: MemoryCache?

    val diskCache: DiskCache?

    fun enqueue(request: ImageRequest): Disposable

    suspend fun execute(request: ImageRequest): ImageResult

    fun shutdown()

    fun newBuilder(): Builder

    class Builder {

        private var context: PlatformContext
        private var defaults: ImageRequest.Defaults
        private var mainCoroutineContextLazy: Lazy<CoroutineContext>?
        private var memoryCacheLazy: Lazy<MemoryCache?>?
        private var diskCacheLazy: Lazy<DiskCache?>?
        private var eventListenerFactory: EventListener.Factory?
        private var componentRegistry: ComponentRegistry?
        private var mergeDefaultComponents: Boolean = true
        private var logger: Logger?

        /** Build extra values applied to every request through this loader. */
        val extras: Extras.Builder

        constructor(context: PlatformContext) {
            this.context = context
            this.defaults = ImageRequest.Defaults.DEFAULT
            this.mainCoroutineContextLazy = null
            this.memoryCacheLazy = null
            this.diskCacheLazy = null
            this.eventListenerFactory = null
            this.componentRegistry = null
            this.logger = null
            this.extras = Extras.Builder()
        }

        internal constructor(options: RealImageLoader.Options) {
            context = options.context
            defaults = options.defaults
            mainCoroutineContextLazy = options.mainCoroutineContextLazy
            memoryCacheLazy = options.memoryCacheLazy
            diskCacheLazy = options.diskCacheLazy
            eventListenerFactory = options.eventListenerFactory
            componentRegistry = options.componentRegistry
            mergeDefaultComponents = false
            logger = options.logger
            extras = options.defaults.extras.newBuilder()
        }

        fun defaults(defaults: ImageRequest.Defaults) = apply {
            this.defaults = defaults
        }

        inline fun components(builder: ComponentRegistry.Builder.() -> Unit) =
            components(ComponentRegistry.Builder().apply(builder).build())

        fun components(components: ComponentRegistry) = apply {
            componentRegistry = components
            mergeDefaultComponents = true
        }

        fun memoryCache(memoryCache: MemoryCache?) = apply {
            memoryCacheLazy = lazyOf(memoryCache)
        }

        fun memoryCache(initializer: () -> MemoryCache?) = apply {
            memoryCacheLazy = lazy(initializer)
        }

        fun diskCache(diskCache: DiskCache?) = apply {
            diskCacheLazy = lazyOf(diskCache)
        }

        fun diskCache(initializer: () -> DiskCache?) = apply {
            diskCacheLazy = lazy(initializer)
        }

        /** Create a persistent disk cache in [directory]. */
        fun diskCache(
            directory: String,
            maxSizeBytes: Long = DiskCache.DEFAULT_MAX_SIZE_BYTES,
        ) = apply {
            diskCacheLazy = lazy {
                DiskCache.Builder()
                    .directory(directory)
                    .maxSizeBytes(maxSizeBytes)
                    .build()
            }
        }

        fun eventListener(listener: EventListener) = eventListenerFactory { listener }

        fun eventListenerFactory(factory: EventListener.Factory?) = apply {
            eventListenerFactory = factory
        }

        fun precision(precision: Precision) = apply {
            this.defaults = this.defaults.copy(precision = precision)
        }

        fun coroutineContext(context: CoroutineContext) = apply {
            defaults = defaults.copy(
                interceptorCoroutineContext = context,
                fetcherCoroutineContext = context,
                decoderCoroutineContext = context,
            )
        }

        @ExperimentalCoilApi
        fun mainCoroutineContext(context: CoroutineContext) = mainCoroutineContext { context }

        @ExperimentalCoilApi
        fun mainCoroutineContext(initializer: () -> CoroutineContext) = apply {
            mainCoroutineContextLazy = lazy(initializer)
        }

        fun interceptorCoroutineContext(context: CoroutineContext) = apply {
            defaults = defaults.copy(interceptorCoroutineContext = context)
        }

        fun fetcherCoroutineContext(context: CoroutineContext) = apply {
            defaults = defaults.copy(fetcherCoroutineContext = context)
        }

        fun decoderCoroutineContext(context: CoroutineContext) = apply {
            defaults = defaults.copy(decoderCoroutineContext = context)
        }

        fun placeholder(image: Image?) = placeholder { image }

        fun placeholder(factory: (ImageRequest) -> Image?) = apply {
            defaults = defaults.copy(placeholderFactory = factory)
        }

        fun error(image: Image?) = error { image }

        fun error(factory: (ImageRequest) -> Image?) = apply {
            defaults = defaults.copy(errorFactory = factory)
        }

        fun fallback(image: Image?) = fallback { image }

        fun fallback(factory: (ImageRequest) -> Image?) = apply {
            defaults = defaults.copy(fallbackFactory = factory)
        }

        fun memoryCachePolicy(policy: CachePolicy) = apply {
            defaults = defaults.copy(memoryCachePolicy = policy)
        }

        fun diskCachePolicy(policy: CachePolicy) = apply {
            defaults = defaults.copy(diskCachePolicy = policy)
        }

        fun networkCachePolicy(policy: CachePolicy) = apply {
            defaults = defaults.copy(networkCachePolicy = policy)
        }

        fun logger(logger: Logger?) = apply {
            this.logger = logger
        }

        fun build(): ImageLoader {
            val registry = when {
                componentRegistry == null -> defaultComponentRegistry()
                mergeDefaultComponents ->
                    ComponentRegistry.Builder(componentRegistry!!).addDefaultComponents().build()
                else -> componentRegistry!!
            }
            val combinedExtras = Extras.Builder().apply {
                setAll(defaults.extras)
                setAll(extras.build())
            }.build()
            return RealImageLoader(
                RealImageLoader.Options(
                    context = context,
                    defaults = defaults.copy(extras = combinedExtras),
                    mainCoroutineContextLazy = mainCoroutineContextLazy ?: lazy { Dispatchers.Default },
                    memoryCacheLazy = memoryCacheLazy ?: lazy { MemoryCache.Builder().build() },
                    diskCacheLazy = diskCacheLazy ?: lazyOf(null),
                    eventListenerFactory = eventListenerFactory ?: EventListener.Factory.NONE,
                    componentRegistry = registry,
                    logger = logger ?: EmptyLogger,
                ),
            )
        }
    }
}

/** Create an image loader with default configuration. */
fun ImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context).build()

/** Enable or disable ServiceLoader-discovered components for this loader. */
fun ImageLoader.Builder.serviceLoaderEnabled(enable: Boolean) = apply {
    extras[ServiceLoaderEnabledKey] = enable
}

private val ServiceLoaderEnabledKey = Extras.Key(default = true)
