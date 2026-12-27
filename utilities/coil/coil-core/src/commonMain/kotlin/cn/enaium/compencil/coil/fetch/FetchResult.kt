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

package cn.enaium.compencil.coil.fetch

import kotlin.jvm.JvmOverloads

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.ImageSource

/** The result of a fetcher. */
sealed interface FetchResult {
    val diskCacheKey: String?
}

/** Encoded bytes that must be passed through a [Decoder]. */
data class SourceFetchResult @JvmOverloads constructor(
    val source: ImageSource,
    val mimeType: String?,
    val dataSource: DataSource,
    override val diskCacheKey: String? = null,
) : FetchResult

/** A fetcher-produced image that does not need decoding. */
data class ImageFetchResult @JvmOverloads constructor(
    val image: Image,
    val isSampled: Boolean,
    val dataSource: DataSource,
    override val diskCacheKey: String? = null,
) : FetchResult
