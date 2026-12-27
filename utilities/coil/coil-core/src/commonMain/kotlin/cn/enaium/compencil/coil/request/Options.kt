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

import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size

/** Resolved configuration passed to fetchers and decoders. */
data class Options(
    val context: cn.enaium.compencil.coil.PlatformContext,
    val size: Size = Size.ORIGINAL,
    val scale: Scale = Scale.FIT,
    val precision: Precision = Precision.EXACT,
    val memoryCachePolicy: CachePolicy = CachePolicy.ENABLED,
    val diskCachePolicy: CachePolicy = CachePolicy.ENABLED,
    val networkCachePolicy: CachePolicy = CachePolicy.ENABLED,
    val extras: cn.enaium.compencil.coil.Extras = cn.enaium.compencil.coil.Extras.EMPTY,
    val uri: Uri? = null,
    val diskCacheKey: String? = null,
)
