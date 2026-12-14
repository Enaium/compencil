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

import cn.enaium.compencil.coil.disk.DiskCache
import cn.enaium.compencil.coil.memory.MemoryCache
import cn.enaium.compencil.coil.request.Disposable
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.util.EmptyLogger
import cn.enaium.compencil.coil.util.Logger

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
        private var memoryCacheLazy: Lazy<MemoryCache?>?
        private var diskCacheLazy: Lazy<DiskCache?>?
        private var eventListenerFactory: EventListener.Factory?
        private var componentRegistry: ComponentRegistry?
        private var mergeDefaultComponents: Boolean = true
        private var logger: Logger?

        constructor(context: PlatformContext) {
            this.context = context
            this.defaults = ImageRequest.Defaults.DEFAULT
            this.memoryCacheLazy = null
            this.diskCacheLazy = null
            this.eventListenerFactory = null
            this.componentRegistry = null
            this.logger = null
        }

        internal constructor(options: RealImageLoader.Options) {
            context = options.context
            defaults = options.defaults
            memoryCacheLazy = options.memoryCacheLazy
            diskCacheLazy = options.diskCacheLazy
            eventListenerFactory = options.eventListenerFactory
            componentRegistry = options.componentRegistry
            mergeDefaultComponents = false
            logger = options.logger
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

        fun eventListenerFactory(factory: EventListener.Factory?) = apply {
            eventListenerFactory = factory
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
            return RealImageLoader(
                RealImageLoader.Options(
                    context = context,
                    defaults = defaults,
                    memoryCacheLazy = memoryCacheLazy ?: lazy { MemoryCache.Builder().build() },
                    diskCacheLazy = diskCacheLazy ?: lazyOf(null),
                    eventListenerFactory = eventListenerFactory,
                    componentRegistry = registry,
                    logger = logger ?: EmptyLogger,
                ),
            )
        }
    }
}

/** Create an image loader with default configuration. */
fun ImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context).build()
