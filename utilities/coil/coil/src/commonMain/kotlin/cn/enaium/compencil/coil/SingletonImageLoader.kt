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

import cn.enaium.compencil.coil.SingletonImageLoader.Factory
import cn.enaium.compencil.coil.annotation.DelicateCoilApi
import kotlin.jvm.JvmStatic
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.updateAndGet

/** Holds the singleton [ImageLoader] instance. */
object SingletonImageLoader {
    private val reference = atomic<Any?>(null)

    /** Get the singleton [ImageLoader]. */
    @JvmStatic
    fun get(context: PlatformContext): ImageLoader {
        return (reference.value as? ImageLoader) ?: newImageLoader(context)
    }

    /**
     * Set the [Factory] that will be used to lazily create the singleton [ImageLoader].
     *
     * If a loader has already been created this is a no-op. Calling this after a
     * default loader was created is an error because configuration would be ignored.
     */
    @JvmStatic
    fun setSafe(factory: Factory) {
        val value = reference.value
        if (value is ImageLoader) {
            if (value.isDefault) {
                error(
                    "The singleton image loader has already been created. This indicates that " +
                        "'setSafe' is being called after the first 'get' call. Ensure that " +
                        "'setSafe' is called before any Coil API usages (e.g. `load`, " +
                        "`AsyncImage`, `rememberAsyncImagePainter`, etc.).",
                )
            }
            return
        }
        reference.compareAndSet(value, factory)
    }

    /** Set the singleton [ImageLoader] and overwrite any previously set value. */
    @DelicateCoilApi
    @JvmStatic
    fun setUnsafe(imageLoader: ImageLoader) {
        reference.value = imageLoader
    }

    /**
     * Set the [Factory] that will be used to lazily create the singleton
     * [ImageLoader] and overwrite any previously set value.
     */
    @DelicateCoilApi
    @JvmStatic
    fun setUnsafe(factory: Factory) {
        reference.value = factory
    }

    /** Clear the [ImageLoader] or [Factory] held by this class. */
    @DelicateCoilApi
    @JvmStatic
    fun reset() {
        reference.value = null
    }

    private fun newImageLoader(context: PlatformContext): ImageLoader {
        var imageLoader: ImageLoader? = null
        return reference.updateAndGet { value ->
            when {
                value is ImageLoader -> value
                imageLoader != null -> imageLoader
                else -> {
                    val factory = value as? Factory
                    val loader = factory?.newImageLoader(context)
                        ?: (context as? Factory)?.newImageLoader(context)
                        ?: DefaultSingletonImageLoaderFactory.newImageLoader(context)
                    imageLoader = loader
                    loader
                }
            }
        } as ImageLoader
    }

    /** A factory that creates the singleton [ImageLoader]. */
    fun interface Factory {
        fun newImageLoader(context: PlatformContext): ImageLoader
    }
}

private val DefaultSingletonImageLoaderFactory = Factory { context ->
    ImageLoader.Builder(context)
        .apply { extras[DefaultSingletonImageLoaderKey] = Unit }
        .build()
}

private val ImageLoader.isDefault: Boolean
    get() = defaults.extras[DefaultSingletonImageLoaderKey] != null

private val DefaultSingletonImageLoaderKey = Extras.Key(Unit)
