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

package cn.enaium.compencil.coil.size

import kotlin.jvm.JvmField

/** Resolves the target size for an image request. */
fun interface SizeResolver {

    suspend fun size(): Size

    companion object {
        /** Resolve to the source image's original dimensions. */
        @JvmField
        val ORIGINAL: SizeResolver = SizeResolver { Size.ORIGINAL }
    }
}

/** Create a [SizeResolver] that always returns [size]. */
fun SizeResolver(size: Size): SizeResolver = RealSizeResolver(size)

/** A [SizeResolver] that always returns [size]. */
class RealSizeResolver(
    private val size: Size,
) : SizeResolver {

    override suspend fun size(): Size = size
}
