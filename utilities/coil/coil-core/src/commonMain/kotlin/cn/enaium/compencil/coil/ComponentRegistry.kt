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

import kotlin.jvm.JvmOverloads

import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.fetch.BitmapFetcher
import cn.enaium.compencil.coil.fetch.ByteArrayFetcher
import cn.enaium.compencil.coil.fetch.DataUriFetcher
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.intercept.Interceptor
import cn.enaium.compencil.coil.key.ByteArrayKeyer
import cn.enaium.compencil.coil.key.Keyer
import cn.enaium.compencil.coil.key.UriKeyer
import cn.enaium.compencil.coil.map.Mapper
import cn.enaium.compencil.coil.map.StringMapper
import cn.enaium.compencil.coil.request.Options
import kotlin.reflect.KClass

/** Registry of interceptors, mappers, keyers, fetchers and decoders. */
class ComponentRegistry private constructor(
    val interceptors: List<Interceptor>,
    val mappers: List<Pair<Mapper<out Any, out Any>, KClass<out Any>>>,
    val keyers: List<Pair<Keyer<out Any>, KClass<out Any>>>,
    val fetcherFactories: List<Pair<Fetcher.Factory<out Any>, KClass<out Any>>>,
    val decoderFactories: List<Decoder.Factory>,
) {

    constructor() : this(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

    @Suppress("UNCHECKED_CAST")
    fun map(data: Any, options: Options): Any {
        var mapped: Any = data
        for ((mapper, type) in mappers) {
            if (!type.isInstance(mapped)) continue
            (mapper as Mapper<Any, Any>).map(mapped, options)?.let { mapped = it }
        }
        return mapped
    }

    @Suppress("UNCHECKED_CAST")
    fun key(data: Any, options: Options): String? {
        for ((keyer, type) in keyers) {
            if (!type.isInstance(data)) continue
            (keyer as Keyer<Any>).key(data, options)?.let { return it }
        }
        return null
    }

    @JvmOverloads
    @Suppress("UNCHECKED_CAST")
    fun newFetcher(
        data: Any,
        options: Options,
        imageLoader: ImageLoader,
        startIndex: Int = 0,
    ): Pair<Fetcher, Int>? {
        for (index in startIndex until fetcherFactories.size) {
            val (factory, type) = fetcherFactories[index]
            if (!type.isInstance(data)) continue
            val fetcher = (factory as Fetcher.Factory<Any>).create(data, options, imageLoader)
            if (fetcher != null) return fetcher to index
        }
        return null
    }

    @JvmOverloads
    fun newDecoder(
        result: SourceFetchResult,
        options: Options,
        imageLoader: ImageLoader,
        startIndex: Int = 0,
    ): Pair<Decoder, Int>? {
        for (index in startIndex until decoderFactories.size) {
            val decoder = decoderFactories[index].create(result, options, imageLoader)
            if (decoder != null) return decoder to index
        }
        return null
    }

    fun newBuilder(): Builder = Builder(this)

    class Builder {
        private val interceptors = mutableListOf<Interceptor>()
        private val mappers = mutableListOf<Pair<Mapper<out Any, out Any>, KClass<out Any>>>()
        private val keyers = mutableListOf<Pair<Keyer<out Any>, KClass<out Any>>>()
        private val fetcherFactories = mutableListOf<Pair<Fetcher.Factory<out Any>, KClass<out Any>>>()
        private val decoderFactories = mutableListOf<Decoder.Factory>()

        constructor()

        constructor(registry: ComponentRegistry) {
            interceptors += registry.interceptors
            mappers += registry.mappers
            keyers += registry.keyers
            fetcherFactories += registry.fetcherFactories
            decoderFactories += registry.decoderFactories
        }

        fun add(interceptor: Interceptor) = apply { interceptors += interceptor }

        inline fun <reified T : Any> add(mapper: Mapper<T, *>) = add(mapper, T::class)

        fun <T : Any> add(mapper: Mapper<T, *>, type: KClass<T>) = apply {
            mappers += mapper to type
        }

        inline fun <reified T : Any> add(keyer: Keyer<T>) = add(keyer, T::class)

        fun <T : Any> add(keyer: Keyer<T>, type: KClass<T>) = apply {
            keyers += keyer to type
        }

        inline fun <reified T : Any> add(factory: Fetcher.Factory<T>) = add(factory, T::class)

        fun <T : Any> add(factory: Fetcher.Factory<T>, type: KClass<T>) = apply {
            fetcherFactories += factory to type
        }

        fun add(factory: Decoder.Factory) = apply { decoderFactories += factory }

        fun addFetcherFactories(
            factory: () -> List<Pair<Fetcher.Factory<out Any>, KClass<out Any>>>,
        ) = apply {
            fetcherFactories += factory()
        }

        fun addDecoderFactories(factory: () -> List<Decoder.Factory>) = apply {
            decoderFactories += factory()
        }

        fun build(): ComponentRegistry = ComponentRegistry(
            interceptors = interceptors.toList(),
            mappers = mappers.toList(),
            keyers = keyers.toList(),
            fetcherFactories = fetcherFactories.toList(),
            decoderFactories = decoderFactories.toList(),
        )
    }
}

/** Adds the default mappers, keyers, fetchers and decoders. */
internal fun ComponentRegistry.Builder.addDefaultComponents() = apply {
    add(StringMapper())
    add(ByteArrayKeyer())
    add(UriKeyer())
    add(ByteArrayFetcher.Factory())
    add(DataUriFetcher.Factory())
    add(BitmapFetcher.Factory())
    add(BitmapFetcher.ImageFactory())
    defaultImageDecoders().forEach(::add)
}

/** Internal default registry used by [ImageLoader.Builder]. */
internal fun defaultComponentRegistry(): ComponentRegistry =
    ComponentRegistry.Builder().addDefaultComponents().build()
