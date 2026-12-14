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

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.memory.MemoryCache

/** The result of executing an [ImageRequest]. */
sealed interface ImageResult {
    val image: Image?
    val request: ImageRequest
}

/** The request completed successfully. */
class SuccessResult(
    override val image: Image,
    override val request: ImageRequest,
    val dataSource: DataSource = DataSource.MEMORY,
    val memoryCacheKey: MemoryCache.Key? = null,
    val diskCacheKey: String? = null,
    val isSampled: Boolean = false,
    val isPlaceholderCached: Boolean = false,
) : ImageResult {

    fun copy(
        image: Image = this.image,
        request: ImageRequest = this.request,
        dataSource: DataSource = this.dataSource,
        memoryCacheKey: MemoryCache.Key? = this.memoryCacheKey,
        diskCacheKey: String? = this.diskCacheKey,
        isSampled: Boolean = this.isSampled,
        isPlaceholderCached: Boolean = this.isPlaceholderCached,
    ) = SuccessResult(
        image = image,
        request = request,
        dataSource = dataSource,
        memoryCacheKey = memoryCacheKey,
        diskCacheKey = diskCacheKey,
        isSampled = isSampled,
        isPlaceholderCached = isPlaceholderCached,
    )
}

/** The request failed. */
class ErrorResult(
    override val image: Image?,
    override val request: ImageRequest,
    val throwable: Throwable,
) : ImageResult
