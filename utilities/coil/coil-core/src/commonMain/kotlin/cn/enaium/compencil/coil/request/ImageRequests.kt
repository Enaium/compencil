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
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.getExtra
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.transform.Transformation

private const val DEFAULT_CROSSFADE_MILLIS = 200

/** Enable a crossfade animation when a request completes successfully. */
fun ImageRequest.Builder.crossfade(enable: Boolean) =
    crossfade(if (enable) DEFAULT_CROSSFADE_MILLIS else 0)

/** Set the crossfade duration in milliseconds. */
fun ImageRequest.Builder.crossfade(durationMillis: Int) = apply {
    extras[crossfadeMillisKey] = durationMillis
}

/** Enable a crossfade animation when a request completes successfully. */
fun ImageLoader.Builder.crossfade(enable: Boolean) =
    crossfade(if (enable) DEFAULT_CROSSFADE_MILLIS else 0)

/** Set the crossfade duration in milliseconds. */
fun ImageLoader.Builder.crossfade(durationMillis: Int) = apply {
    extras[crossfadeMillisKey] = durationMillis
}

/** The crossfade duration in milliseconds for this request. */
val ImageRequest.crossfadeMillis: Int
    get() = getExtra(crossfadeMillisKey)

private val crossfadeMillisKey = Extras.Key(default = 0)

/** Set the transformations to apply to the output image. */
fun ImageRequest.Builder.transformations(vararg transformations: Transformation) =
    transformations(transformations.toList())

/** Set the transformations to apply to the output image. */
fun ImageRequest.Builder.transformations(transformations: List<Transformation>) = apply {
    extras[transformationsKey] = transformations.toList()
    var index = 0
    val memoryCacheKey = transformations.joinToString { "${index++}:${it.cacheKey}" }
    memoryCacheKeyExtra("coil#transformations", memoryCacheKey)
}

/** The transformations configured for this request. */
val ImageRequest.transformations: List<Transformation>
    get() = getExtra(transformationsKey)

/** The transformations configured for these options. */
val Options.transformations: List<Transformation>
    get() = getExtra(transformationsKey)

/** Key for the configured transformations. */
val Extras.Key.Companion.transformations: Extras.Key<List<Transformation>>
    get() = transformationsKey

private val transformationsKey = Extras.Key<List<Transformation>>(emptyList())

/** Set the maximum bitmap width and height. */
fun ImageRequest.Builder.maxBitmapSize(size: Size) = apply {
    extras[maxBitmapSizeKey] = size
}

/** Set the maximum bitmap width and height. */
fun ImageLoader.Builder.maxBitmapSize(size: Size) = apply {
    extras[maxBitmapSizeKey] = size
}

/** The configured maximum bitmap size. */
val ImageRequest.maxBitmapSize: Size
    get() = getExtra(maxBitmapSizeKey)

/** The configured maximum bitmap size. */
val Options.maxBitmapSize: Size
    get() = getExtra(maxBitmapSizeKey)

/** Key for the configured maximum bitmap size. */
val Extras.Key.Companion.maxBitmapSize: Extras.Key<Size>
    get() = maxBitmapSizeKey

private val maxBitmapSizeKey = Extras.Key(Size(4_096, 4_096))

/** Add a file's last-modified timestamp to its memory cache key. */
fun ImageRequest.Builder.addLastModifiedToFileCacheKey(enable: Boolean) = apply {
    extras[addLastModifiedToFileCacheKeyKey] = enable
}

/** Add a file's last-modified timestamp to its memory cache key. */
fun ImageLoader.Builder.addLastModifiedToFileCacheKey(enable: Boolean) = apply {
    extras[addLastModifiedToFileCacheKeyKey] = enable
}

/** Whether a file's last-modified timestamp is part of the cache key. */
val ImageRequest.addLastModifiedToFileCacheKey: Boolean
    get() = getExtra(addLastModifiedToFileCacheKeyKey)

/** Whether a file's last-modified timestamp is part of the cache key. */
val Options.addLastModifiedToFileCacheKey: Boolean
    get() = getExtra(addLastModifiedToFileCacheKeyKey)

/** Key for [addLastModifiedToFileCacheKey]. */
val Extras.Key.Companion.addLastModifiedToFileCacheKey: Extras.Key<Boolean>
    get() = addLastModifiedToFileCacheKeyKey

private val addLastModifiedToFileCacheKeyKey = Extras.Key(default = false)

/** Allow converting the decoded image for transformations. */
fun ImageRequest.Builder.allowConversionToBitmap(enable: Boolean) = apply {
    extras[allowConversionToBitmapKey] = enable
}

/** Allow converting the decoded image for transformations. */
fun ImageLoader.Builder.allowConversionToBitmap(enable: Boolean) = apply {
    extras[allowConversionToBitmapKey] = enable
}

/** Whether decoded images may be converted before transformations. */
val ImageRequest.allowConversionToBitmap: Boolean
    get() = getExtra(allowConversionToBitmapKey)

/** Whether decoded images may be converted before transformations. */
val Options.allowConversionToBitmap: Boolean
    get() = getExtra(allowConversionToBitmapKey)

/** Key for [allowConversionToBitmap]. */
val Extras.Key.Companion.allowConversionToBitmap: Extras.Key<Boolean>
    get() = allowConversionToBitmapKey

private val allowConversionToBitmapKey = Extras.Key(default = true)
