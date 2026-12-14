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

import cn.enaium.compencil.coil.annotation.DelicateCoilApi
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.updateAndGet

/** Holds the singleton [ImageLoader] used by default Compose APIs. */
object SingletonImageLoader {

    private val reference = atomic<Any?>(null)
    private val defaultCreated = atomic(false)

    fun get(context: PlatformContext): ImageLoader {
        return (reference.value as? ImageLoader) ?: newImageLoader(context)
    }

    /**
     * Set a factory that lazily creates the singleton loader.
     *
     * If a loader has already been created this is a no-op. Calling this after
     * the first [get] when the default loader was created is an error because
     * configuration would silently be ignored.
     */
    fun setSafe(factory: Factory) {
        val value = reference.value
        if (value is ImageLoader) {
            if (defaultCreated.value) {
                error(
                    "The singleton image loader has already been created. Call " +
                        "setSingletonImageLoaderFactory before any image loading.",
                )
            }
            return
        }
        reference.compareAndSet(value, factory)
    }

    @DelicateCoilApi
    fun setUnsafe(imageLoader: ImageLoader) {
        defaultCreated.value = false
        reference.value = imageLoader
    }

    @DelicateCoilApi
    fun setUnsafe(factory: Factory) {
        defaultCreated.value = false
        reference.value = factory
    }

    @DelicateCoilApi
    fun reset() {
        defaultCreated.value = false
        reference.value = null
    }

    private fun newImageLoader(context: PlatformContext): ImageLoader {
        var created: ImageLoader? = null
        return reference.updateAndGet { value ->
            when {
                value is ImageLoader -> value
                created != null -> created
                else -> {
                    val factory = value as? Factory
                    val loader = factory?.newImageLoader(context) ?: ImageLoader(context)
                    if (factory == null) defaultCreated.value = true
                    created = loader
                    loader
                }
            }
        } as ImageLoader
    }

    fun interface Factory {
        fun newImageLoader(context: PlatformContext): ImageLoader
    }
}
