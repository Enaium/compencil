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

package cn.enaium.compencil.coil.compose

import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.getExtra
import cn.enaium.compencil.coil.request.ImageRequest

/** Use the currently displayed image as the placeholder for the next request. */
fun ImageRequest.Builder.useExistingImageAsPlaceholder(enable: Boolean) = apply {
    extras[useExistingImageAsPlaceholderKey] = enable
}

/** Use the currently displayed image as the placeholder for the next request. */
fun ImageLoader.Builder.useExistingImageAsPlaceholder(enable: Boolean) = apply {
    extras[useExistingImageAsPlaceholderKey] = enable
}

/** Whether the existing image should be used as a placeholder. */
val ImageRequest.useExistingImageAsPlaceholder: Boolean
    get() = getExtra(useExistingImageAsPlaceholderKey)

/** Key for [useExistingImageAsPlaceholder]. */
val Extras.Key.Companion.useExistingImageAsPlaceholder: Extras.Key<Boolean>
    get() = useExistingImageAsPlaceholderKey

private val useExistingImageAsPlaceholderKey = Extras.Key(default = false)

/** Prefer the end painter's intrinsic size for crossfade painting. */
fun ImageRequest.Builder.preferEndFirstIntrinsicSize(enable: Boolean) = apply {
    extras[preferEndFirstIntrinsicSizeKey] = enable
}

/** Prefer the end painter's intrinsic size for crossfade painting. */
fun ImageLoader.Builder.preferEndFirstIntrinsicSize(enable: Boolean) = apply {
    extras[preferEndFirstIntrinsicSizeKey] = enable
}

/** Whether the end painter's intrinsic size takes precedence. */
val ImageRequest.preferEndFirstIntrinsicSize: Boolean
    get() = getExtra(preferEndFirstIntrinsicSizeKey)

/** Key for [preferEndFirstIntrinsicSize]. */
val Extras.Key.Companion.preferEndFirstIntrinsicSize: Extras.Key<Boolean>
    get() = preferEndFirstIntrinsicSizeKey

private val preferEndFirstIntrinsicSizeKey = Extras.Key(default = false)
