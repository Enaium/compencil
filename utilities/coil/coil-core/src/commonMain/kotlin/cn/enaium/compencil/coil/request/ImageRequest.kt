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
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.RealSizeResolver
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.coil.target.Target

/** An immutable request for an image. */
class ImageRequest private constructor(
    val context: PlatformContext,
    val data: Any,
    val target: Target?,
    val listener: Listener?,
    val memoryCacheKey: String?,
    val memoryCacheKeyExtras: Map<String, String>,
    val diskCacheKey: String?,
    val memoryCachePolicy: CachePolicy,
    val diskCachePolicy: CachePolicy,
    val networkCachePolicy: CachePolicy,
    val placeholderFactory: (ImageRequest) -> Image?,
    val errorFactory: (ImageRequest) -> Image?,
    val fallbackFactory: (ImageRequest) -> Image?,
    val sizeResolver: SizeResolver,
    val scale: Scale,
    val precision: Precision,
    val extras: Extras,
    val defined: Defined,
    val defaults: Defaults,
) {

    fun placeholder(): Image? = placeholderFactory(this) ?: defaults.placeholderFactory(this)

    fun error(): Image? = errorFactory(this) ?: defaults.errorFactory(this)

    fun fallback(): Image? = fallbackFactory(this) ?: defaults.fallbackFactory(this)

    fun newBuilder(context: PlatformContext = this.context): Builder = Builder(this, context)

    /** Resolve unset fields against [defaults]. */
    internal fun withDefaults(defaults: Defaults): ImageRequest = ImageRequest(
        context = context,
        data = data,
        target = target,
        listener = listener,
        memoryCacheKey = memoryCacheKey,
        memoryCacheKeyExtras = memoryCacheKeyExtras,
        diskCacheKey = diskCacheKey,
        memoryCachePolicy = defined.memoryCachePolicy ?: defaults.memoryCachePolicy,
        diskCachePolicy = defined.diskCachePolicy ?: defaults.diskCachePolicy,
        networkCachePolicy = defined.networkCachePolicy ?: defaults.networkCachePolicy,
        placeholderFactory = defined.placeholderFactory ?: { null },
        errorFactory = defined.errorFactory ?: { null },
        fallbackFactory = defined.fallbackFactory ?: { null },
        sizeResolver = defined.sizeResolver ?: defaults.sizeResolver,
        scale = defined.scale ?: defaults.scale,
        precision = defined.precision ?: defaults.precision,
        extras = extras.ifEmpty(defaults.extras),
        defined = defined,
        defaults = defaults,
    )

    /** Callbacks for a request. */
    interface Listener {
        fun onStart(request: ImageRequest) = Unit

        fun onCancel(request: ImageRequest) = Unit

        fun onError(request: ImageRequest, result: ErrorResult) = Unit

        fun onSuccess(request: ImageRequest, result: SuccessResult) = Unit
    }

    /** Values explicitly set on a builder. */
    class Defined(
        val sizeResolver: SizeResolver? = null,
        val scale: Scale? = null,
        val precision: Precision? = null,
        val memoryCachePolicy: CachePolicy? = null,
        val diskCachePolicy: CachePolicy? = null,
        val networkCachePolicy: CachePolicy? = null,
        val placeholderFactory: ((ImageRequest) -> Image?)? = null,
        val errorFactory: ((ImageRequest) -> Image?)? = null,
        val fallbackFactory: ((ImageRequest) -> Image?)? = null,
    )

    /** Defaults applied to unset request values. */
    class Defaults(
        val sizeResolver: SizeResolver = SizeResolver.ORIGINAL,
        val scale: Scale = Scale.FIT,
        val precision: Precision = Precision.EXACT,
        val memoryCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val diskCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val networkCachePolicy: CachePolicy = CachePolicy.ENABLED,
        val placeholderFactory: (ImageRequest) -> Image? = { null },
        val errorFactory: (ImageRequest) -> Image? = { null },
        val fallbackFactory: (ImageRequest) -> Image? = { null },
        val extras: Extras = Extras.Builder().build(),
    ) {
        companion object {
            val DEFAULT = Defaults()
        }
    }

    /** Mutable builder for [ImageRequest]. */
    class Builder(
        context: PlatformContext = PlatformContext(),
    ) {

        private var context: PlatformContext = context
        private var data: Any = NullRequestData
        private var target: Target? = null
        private var listener: Listener? = null
        private var memoryCacheKey: String? = null
        private var memoryCacheKeyExtras: MutableMap<String, String> = LinkedHashMap()
        private var diskCacheKey: String? = null
        private var memoryCachePolicy: CachePolicy? = null
        private var diskCachePolicy: CachePolicy? = null
        private var networkCachePolicy: CachePolicy? = null
        private var placeholderFactory: ((ImageRequest) -> Image?)? = null
        private var errorFactory: ((ImageRequest) -> Image?)? = null
        private var fallbackFactory: ((ImageRequest) -> Image?)? = null
        private var sizeResolver: SizeResolver? = null
        private var scale: Scale? = null
        private var precision: Precision? = null
        private var extras: Extras? = null
        private var defaults: Defaults = Defaults.DEFAULT

        internal constructor(
            request: ImageRequest,
            context: PlatformContext,
        ) : this(context) {
            data = request.data
            target = request.target
            listener = request.listener
            memoryCacheKey = request.memoryCacheKey
            memoryCacheKeyExtras = request.memoryCacheKeyExtras.toMutableMap()
            diskCacheKey = request.diskCacheKey
            memoryCachePolicy = request.defined.memoryCachePolicy
            diskCachePolicy = request.defined.diskCachePolicy
            networkCachePolicy = request.defined.networkCachePolicy
            placeholderFactory = request.defined.placeholderFactory
            errorFactory = request.defined.errorFactory
            fallbackFactory = request.defined.fallbackFactory
            sizeResolver = request.defined.sizeResolver
            scale = request.defined.scale
            precision = request.defined.precision
            extras = request.extras
            defaults = request.defaults
        }

        fun data(data: Any?) = apply {
            this.data = data ?: NullRequestData
        }

        fun target(target: Target?) = apply {
            this.target = target
        }

        fun listener(listener: Listener?) = apply {
            this.listener = listener
        }

        fun memoryCacheKey(key: String?) = apply {
            memoryCacheKey = key
        }

        fun memoryCacheKeyExtra(key: String, extra: String?) = apply {
            if (extra == null) memoryCacheKeyExtras.remove(key) else memoryCacheKeyExtras[key] = extra
        }

        fun diskCacheKey(key: String?) = apply {
            diskCacheKey = key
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

        fun placeholder(image: Image?) = apply {
            placeholderFactory = { image }
        }

        fun placeholder(factory: (ImageRequest) -> Image?) = apply {
            placeholderFactory = factory
        }

        fun error(image: Image?) = apply {
            errorFactory = { image }
        }

        fun error(factory: (ImageRequest) -> Image?) = apply {
            errorFactory = factory
        }

        fun fallback(image: Image?) = apply {
            fallbackFactory = { image }
        }

        fun fallback(factory: (ImageRequest) -> Image?) = apply {
            fallbackFactory = factory
        }

        fun size(size: Size) = apply {
            sizeResolver = RealSizeResolver(size)
        }

        fun size(width: Int, height: Int) = size(Size(width, height))

        fun sizeResolver(sizeResolver: SizeResolver) = apply {
            this.sizeResolver = sizeResolver
        }

        fun scale(scale: Scale) = apply {
            this.scale = scale
        }

        fun precision(precision: Precision) = apply {
            this.precision = precision
        }

        fun extras(extras: Extras) = apply {
            this.extras = extras
        }

        /** Set one typed extra on this request. */
        fun <T> extra(key: Extras.Key<T>, value: T?) = apply {
            extras = (extras ?: Extras.EMPTY).newBuilder().apply {
                this[key] = value
            }.build()
        }

        fun defaults(defaults: Defaults) = apply {
            this.defaults = defaults
        }

        fun build(): ImageRequest = ImageRequest(
            context = context,
            data = data,
            target = target,
            listener = listener,
            memoryCacheKey = memoryCacheKey,
            memoryCacheKeyExtras = memoryCacheKeyExtras.toMap(),
            diskCacheKey = diskCacheKey,
            memoryCachePolicy = memoryCachePolicy ?: defaults.memoryCachePolicy,
            diskCachePolicy = diskCachePolicy ?: defaults.diskCachePolicy,
            networkCachePolicy = networkCachePolicy ?: defaults.networkCachePolicy,
            placeholderFactory = placeholderFactory ?: { null },
            errorFactory = errorFactory ?: { null },
            fallbackFactory = fallbackFactory ?: { null },
            sizeResolver = sizeResolver ?: defaults.sizeResolver,
            scale = scale ?: defaults.scale,
            precision = precision ?: defaults.precision,
            extras = extras ?: defaults.extras,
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
            ),
            defaults = defaults,
        )
    }
}
