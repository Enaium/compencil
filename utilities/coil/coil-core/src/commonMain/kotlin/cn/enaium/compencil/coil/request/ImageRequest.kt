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

package cn.enaium.compencil.coil.request

import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.memory.MemoryCache
import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.RealSizeResolver
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.coil.target.Target
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.jvm.JvmField
import kotlin.jvm.JvmOverloads
import kotlin.reflect.KClass

private val EMPTY_IMAGE_FACTORY: (ImageRequest) -> Image? = { null }

/** An immutable request for an image. */
class ImageRequest private constructor(
    val context: PlatformContext,
    val data: Any,
    val target: Target?,
    val listener: Listener?,
    val memoryCacheKey: String?,
    val memoryCacheKeyExtras: Map<String, String>,
    val diskCacheKey: String?,
    val fetcherFactory: Pair<Fetcher.Factory<*>, KClass<*>>?,
    val decoderFactory: Decoder.Factory?,
    val interceptorCoroutineContext: CoroutineContext,
    val fetcherCoroutineContext: CoroutineContext,
    val decoderCoroutineContext: CoroutineContext,
    val memoryCachePolicy: CachePolicy,
    val diskCachePolicy: CachePolicy,
    val networkCachePolicy: CachePolicy,
    val placeholderMemoryCacheKey: MemoryCache.Key?,
    val placeholderFactory: (ImageRequest) -> Image?,
    val errorFactory: (ImageRequest) -> Image?,
    val fallbackFactory: (ImageRequest) -> Image?,
    val sizeResolver: SizeResolver,
    val scale: Scale,
    val precision: Precision,
    val extras: Extras,
    /** The raw values explicitly set on the builder. */
    val defined: Defined,
    /** The defaults used to fill unset values. */
    val defaults: Defaults,
) {

    fun placeholder(): Image? = placeholderFactory(this) ?: defaults.placeholderFactory(this)

    fun error(): Image? = errorFactory(this) ?: defaults.errorFactory(this)

    fun fallback(): Image? = fallbackFactory(this) ?: defaults.fallbackFactory(this)

    @JvmOverloads
    fun newBuilder(context: PlatformContext = this.context): Builder = Builder(this, context)

    /** Resolve unset fields against [defaults]. */
    internal fun withDefaults(defaults: Defaults): ImageRequest {
        val mergedExtras = Extras.Builder().apply {
            setAll(defaults.extras)
            setAll(extras)
        }.build()
        return ImageRequest(
            context = context,
            data = data,
            target = target,
            listener = listener,
            memoryCacheKey = memoryCacheKey,
            memoryCacheKeyExtras = memoryCacheKeyExtras,
            diskCacheKey = diskCacheKey,
            fetcherFactory = fetcherFactory,
            decoderFactory = decoderFactory,
            interceptorCoroutineContext = defined.interceptorCoroutineContext ?: defaults.interceptorCoroutineContext,
            fetcherCoroutineContext = defined.fetcherCoroutineContext ?: defaults.fetcherCoroutineContext,
            decoderCoroutineContext = defined.decoderCoroutineContext ?: defaults.decoderCoroutineContext,
            memoryCachePolicy = defined.memoryCachePolicy ?: defaults.memoryCachePolicy,
            diskCachePolicy = defined.diskCachePolicy ?: defaults.diskCachePolicy,
            networkCachePolicy = defined.networkCachePolicy ?: defaults.networkCachePolicy,
            placeholderMemoryCacheKey = placeholderMemoryCacheKey,
            placeholderFactory = defined.placeholderFactory ?: defaults.placeholderFactory,
            errorFactory = defined.errorFactory ?: defaults.errorFactory,
            fallbackFactory = defined.fallbackFactory ?: defaults.fallbackFactory,
            sizeResolver = defined.sizeResolver ?: defaults.sizeResolver,
            scale = defined.scale ?: defaults.scale,
            precision = defined.precision ?: defaults.precision,
            extras = mergedExtras,
            defined = defined,
            defaults = defaults,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImageRequest) return false
        return context == other.context &&
            data == other.data &&
            target == other.target &&
            listener == other.listener &&
            memoryCacheKey == other.memoryCacheKey &&
            memoryCacheKeyExtras == other.memoryCacheKeyExtras &&
            diskCacheKey == other.diskCacheKey &&
            fetcherFactory == other.fetcherFactory &&
            decoderFactory == other.decoderFactory &&
            interceptorCoroutineContext == other.interceptorCoroutineContext &&
            fetcherCoroutineContext == other.fetcherCoroutineContext &&
            decoderCoroutineContext == other.decoderCoroutineContext &&
            memoryCachePolicy == other.memoryCachePolicy &&
            diskCachePolicy == other.diskCachePolicy &&
            networkCachePolicy == other.networkCachePolicy &&
            placeholderMemoryCacheKey == other.placeholderMemoryCacheKey &&
            sizeResolver == other.sizeResolver &&
            scale == other.scale &&
            precision == other.precision &&
            extras == other.extras &&
            defined == other.defined &&
            defaults == other.defaults
    }

    override fun hashCode(): Int {
        var result = context.hashCode()
        result = 31 * result + data.hashCode()
        result = 31 * result + (target?.hashCode() ?: 0)
        result = 31 * result + (listener?.hashCode() ?: 0)
        result = 31 * result + (memoryCacheKey?.hashCode() ?: 0)
        result = 31 * result + memoryCacheKeyExtras.hashCode()
        result = 31 * result + (diskCacheKey?.hashCode() ?: 0)
        result = 31 * result + (fetcherFactory?.hashCode() ?: 0)
        result = 31 * result + (decoderFactory?.hashCode() ?: 0)
        result = 31 * result + interceptorCoroutineContext.hashCode()
        result = 31 * result + fetcherCoroutineContext.hashCode()
        result = 31 * result + decoderCoroutineContext.hashCode()
        result = 31 * result + memoryCachePolicy.hashCode()
        result = 31 * result + diskCachePolicy.hashCode()
        result = 31 * result + networkCachePolicy.hashCode()
        result = 31 * result + (placeholderMemoryCacheKey?.hashCode() ?: 0)
        result = 31 * result + sizeResolver.hashCode()
        result = 31 * result + scale.hashCode()
        result = 31 * result + precision.hashCode()
        result = 31 * result + extras.hashCode()
        result = 31 * result + defined.hashCode()
        result = 31 * result + defaults.hashCode()
        return result
    }

    override fun toString(): String =
        "ImageRequest(context=$context, data=$data, target=$target, listener=$listener, " +
            "memoryCacheKey=$memoryCacheKey, memoryCacheKeyExtras=$memoryCacheKeyExtras, " +
            "diskCacheKey=$diskCacheKey, fetcherFactory=$fetcherFactory, decoderFactory=$decoderFactory, " +
            "memoryCachePolicy=$memoryCachePolicy, diskCachePolicy=$diskCachePolicy, " +
            "networkCachePolicy=$networkCachePolicy, placeholderMemoryCacheKey=$placeholderMemoryCacheKey, " +
            "sizeResolver=$sizeResolver, scale=$scale, precision=$precision, extras=$extras)"

    /** Callbacks for a request. */
    interface Listener {
        fun onStart(request: ImageRequest) = Unit

        fun onCancel(request: ImageRequest) = Unit

        fun onError(request: ImageRequest, result: ErrorResult) = Unit

        fun onSuccess(request: ImageRequest, result: SuccessResult) = Unit
    }

    /** Values explicitly set on a builder. */
    data class Defined(
        val sizeResolver: SizeResolver? = null,
        val scale: Scale? = null,
        val precision: Precision? = null,
        val memoryCachePolicy: CachePolicy? = null,
        val diskCachePolicy: CachePolicy? = null,
        val networkCachePolicy: CachePolicy? = null,
        val placeholderFactory: ((ImageRequest) -> Image?)? = null,
        val errorFactory: ((ImageRequest) -> Image?)? = null,
        val fallbackFactory: ((ImageRequest) -> Image?)? = null,
        val interceptorCoroutineContext: CoroutineContext? = null,
        val fetcherCoroutineContext: CoroutineContext? = null,
        val decoderCoroutineContext: CoroutineContext? = null,
    )

    /** Defaults applied to unset request values. */
    data class Defaults(
        val sizeResolver: SizeResolver = SizeResolver.ORIGINAL,
        val scale: Scale = Scale.FIT,
        val precision: Precision = Precision.EXACT,
        val memoryCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val diskCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val networkCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val placeholderFactory: (ImageRequest) -> Image? = EMPTY_IMAGE_FACTORY,
        val errorFactory: (ImageRequest) -> Image? = EMPTY_IMAGE_FACTORY,
        val fallbackFactory: (ImageRequest) -> Image? = EMPTY_IMAGE_FACTORY,
        val extras: Extras = Extras.EMPTY,
        val interceptorCoroutineContext: CoroutineContext = EmptyCoroutineContext,
        val fetcherCoroutineContext: CoroutineContext = EmptyCoroutineContext,
        val decoderCoroutineContext: CoroutineContext = EmptyCoroutineContext,
    ) {
        companion object {
            @JvmField
            val DEFAULT = Defaults()
        }
    }

    /** Mutable builder for [ImageRequest]. */
    class Builder {

        private var context: PlatformContext
        private var defaults: Defaults
        private var data: Any? = null
        private var target: Target? = null
        private var listener: Listener? = null
        private var memoryCacheKey: String? = null
        private var memoryCacheKeyExtras: MutableMap<String, String> = LinkedHashMap()
        private var diskCacheKey: String? = null
        private var fetcherFactory: Pair<Fetcher.Factory<*>, KClass<*>>? = null
        private var decoderFactory: Decoder.Factory? = null
        private var interceptorCoroutineContext: CoroutineContext? = null
        private var fetcherCoroutineContext: CoroutineContext? = null
        private var decoderCoroutineContext: CoroutineContext? = null
        private var memoryCachePolicy: CachePolicy? = null
        private var diskCachePolicy: CachePolicy? = null
        private var networkCachePolicy: CachePolicy? = null
        private var placeholderMemoryCacheKey: MemoryCache.Key? = null
        private var placeholderFactory: ((ImageRequest) -> Image?)? = null
        private var errorFactory: ((ImageRequest) -> Image?)? = null
        private var fallbackFactory: ((ImageRequest) -> Image?)? = null
        private var sizeResolver: SizeResolver? = null
        private var scale: Scale? = null
        private var precision: Precision? = null

        /** Builder for extra values attached to the request. */
        val extras: Extras.Builder

        @JvmOverloads
        constructor(context: PlatformContext = PlatformContext()) {
            this.context = context
            this.defaults = Defaults.DEFAULT
            this.extras = Extras.Builder()
        }

        @JvmOverloads
        constructor(
            request: ImageRequest,
            context: PlatformContext = request.context,
        ) {
            this.context = context
            this.defaults = request.defaults
            data = request.data
            target = request.target
            listener = request.listener
            memoryCacheKey = request.memoryCacheKey
            memoryCacheKeyExtras = request.memoryCacheKeyExtras.toMutableMap()
            diskCacheKey = request.diskCacheKey
            fetcherFactory = request.fetcherFactory
            decoderFactory = request.decoderFactory
            interceptorCoroutineContext = request.defined.interceptorCoroutineContext
            fetcherCoroutineContext = request.defined.fetcherCoroutineContext
            decoderCoroutineContext = request.defined.decoderCoroutineContext
            memoryCachePolicy = request.defined.memoryCachePolicy
            diskCachePolicy = request.defined.diskCachePolicy
            networkCachePolicy = request.defined.networkCachePolicy
            placeholderMemoryCacheKey = request.placeholderMemoryCacheKey
            placeholderFactory = request.defined.placeholderFactory
            errorFactory = request.defined.errorFactory
            fallbackFactory = request.defined.fallbackFactory
            sizeResolver = request.defined.sizeResolver
            scale = request.defined.scale
            precision = request.defined.precision
            this.extras = request.extras.newBuilder()
        }

        fun data(data: Any?) = apply {
            this.data = data
        }

        inline fun target(
            crossinline onStart: (placeholder: Image?) -> Unit = {},
            crossinline onError: (error: Image?) -> Unit = {},
            crossinline onSuccess: (result: Image) -> Unit = {},
        ) = target(object : Target {
            override fun onStart(placeholder: Image?) = onStart(placeholder)

            override fun onError(error: Image?) = onError(error)

            override fun onSuccess(result: Image) = onSuccess(result)
        })

        fun target(target: Target?) = apply {
            this.target = target
        }

        inline fun listener(
            crossinline onStart: (request: ImageRequest) -> Unit = {},
            crossinline onCancel: (request: ImageRequest) -> Unit = {},
            crossinline onError: (request: ImageRequest, result: ErrorResult) -> Unit = { _, _ -> },
            crossinline onSuccess: (request: ImageRequest, result: SuccessResult) -> Unit = { _, _ -> },
        ) = listener(object : Listener {
            override fun onStart(request: ImageRequest) = onStart(request)

            override fun onCancel(request: ImageRequest) = onCancel(request)

            override fun onError(request: ImageRequest, result: ErrorResult) = onError(request, result)

            override fun onSuccess(request: ImageRequest, result: SuccessResult) =
                onSuccess(request, result)
        })

        fun listener(listener: Listener?) = apply {
            this.listener = listener
        }

        fun memoryCacheKey(key: MemoryCache.Key?) = apply {
            memoryCacheKey(key?.key)
            memoryCacheKeyExtras(key?.extras.orEmpty())
        }

        fun memoryCacheKey(key: String?) = apply {
            this.memoryCacheKey = key
        }

        fun memoryCacheKeyExtras(extras: Map<String, String>) = apply {
            memoryCacheKeyExtras = extras.toMutableMap()
        }

        fun memoryCacheKeyExtra(key: String, extra: String?) = apply {
            if (extra == null) memoryCacheKeyExtras.remove(key) else memoryCacheKeyExtras[key] = extra
        }

        fun diskCacheKey(key: String?) = apply {
            diskCacheKey = key
        }

        inline fun <reified T : Any> fetcherFactory(factory: Fetcher.Factory<T>) =
            fetcherFactory(factory, T::class)

        fun <T : Any> fetcherFactory(factory: Fetcher.Factory<T>, type: KClass<T>) = apply {
            fetcherFactory = factory to type
        }

        fun decoderFactory(factory: Decoder.Factory) = apply {
            decoderFactory = factory
        }

        fun coroutineContext(context: CoroutineContext) = apply {
            interceptorCoroutineContext = context
            fetcherCoroutineContext = context
            decoderCoroutineContext = context
        }

        fun interceptorCoroutineContext(context: CoroutineContext) = apply {
            interceptorCoroutineContext = context
        }

        fun fetcherCoroutineContext(context: CoroutineContext) = apply {
            fetcherCoroutineContext = context
        }

        fun decoderCoroutineContext(context: CoroutineContext) = apply {
            decoderCoroutineContext = context
        }

        fun memoryCachePolicy(policy: CachePolicy) = apply {
            memoryCachePolicy = policy
        }

        fun diskCachePolicy(policy: CachePolicy) = apply {
            diskCachePolicy = policy
        }

        fun networkCachePolicy(policy: CachePolicy) = apply {
            networkCachePolicy = policy
        }

        fun placeholderMemoryCacheKey(key: String?) =
            placeholderMemoryCacheKey(key?.let { MemoryCache.Key(it) })

        fun placeholderMemoryCacheKey(key: MemoryCache.Key?) = apply {
            placeholderMemoryCacheKey = key
        }

        fun placeholder(image: Image?) = placeholder { image }

        fun placeholder(factory: (ImageRequest) -> Image?) = apply {
            placeholderFactory = factory
        }

        fun error(image: Image?) = error { image }

        fun error(factory: (ImageRequest) -> Image?) = apply {
            errorFactory = factory
        }

        fun fallback(image: Image?) = fallback { image }

        fun fallback(factory: (ImageRequest) -> Image?) = apply {
            fallbackFactory = factory
        }

        fun size(size: Int) = size(Size(size, size))

        fun size(size: Size) = apply {
            sizeResolver = RealSizeResolver(size)
        }

        fun size(width: Int, height: Int) = size(Size(width, height))

        fun size(width: Dimension, height: Dimension) = size(Size(width, height))

        fun size(resolver: SizeResolver) = apply {
            sizeResolver = resolver
        }

        fun sizeResolver(sizeResolver: SizeResolver) = size(sizeResolver)

        fun scale(scale: Scale) = apply {
            this.scale = scale
        }

        fun precision(precision: Precision) = apply {
            this.precision = precision
        }

        fun defaults(defaults: Defaults) = apply {
            this.defaults = defaults
        }

        /** Replace all extras on this request. */
        fun extras(extras: Extras) = apply {
            this.extras.setAll(extras)
        }

        /** Set one typed extra on this request. */
        fun <T> extra(key: Extras.Key<T>, value: T?) = apply {
            extras[key] = value
        }

        fun build(): ImageRequest = ImageRequest(
            context = context,
            data = data ?: NullRequestData,
            target = target,
            listener = listener,
            memoryCacheKey = memoryCacheKey,
            memoryCacheKeyExtras = memoryCacheKeyExtras.toMap(),
            diskCacheKey = diskCacheKey,
            fetcherFactory = fetcherFactory,
            decoderFactory = decoderFactory,
            interceptorCoroutineContext =
                interceptorCoroutineContext ?: defaults.interceptorCoroutineContext,
            fetcherCoroutineContext =
                fetcherCoroutineContext ?: defaults.fetcherCoroutineContext,
            decoderCoroutineContext =
                decoderCoroutineContext ?: defaults.decoderCoroutineContext,
            memoryCachePolicy = memoryCachePolicy ?: defaults.memoryCachePolicy,
            diskCachePolicy = diskCachePolicy ?: defaults.diskCachePolicy,
            networkCachePolicy = networkCachePolicy ?: defaults.networkCachePolicy,
            placeholderMemoryCacheKey = placeholderMemoryCacheKey,
            placeholderFactory = placeholderFactory ?: defaults.placeholderFactory,
            errorFactory = errorFactory ?: defaults.errorFactory,
            fallbackFactory = fallbackFactory ?: defaults.fallbackFactory,
            sizeResolver = sizeResolver ?: defaults.sizeResolver,
            scale = scale ?: defaults.scale,
            precision = precision ?: defaults.precision,
            extras = extras.build(),
            defined = Defined(
                sizeResolver = sizeResolver,
                scale = scale,
                precision = precision,
                memoryCachePolicy = memoryCachePolicy,
                diskCachePolicy = diskCachePolicy,
                networkCachePolicy = networkCachePolicy,
                placeholderFactory = placeholderFactory,
                errorFactory = errorFactory,
                fallbackFactory = fallbackFactory,
                interceptorCoroutineContext = interceptorCoroutineContext,
                fetcherCoroutineContext = fetcherCoroutineContext,
                decoderCoroutineContext = decoderCoroutineContext,
            ),
            defaults = defaults,
        )
    }
}
