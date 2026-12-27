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

package cn.enaium.compencil.coil.transform

import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.graphics.ImageBitmap

/**
 * A transformation that can be applied to an image's pixel data.
 *
 * Compencil uses [ImageBitmap] as the portable bitmap type in place of
 * Skia's platform bitmap.
 */
abstract class Transformation {

    /** A unique key that incorporates any parameters that affect the output. */
    abstract val cacheKey: String

    /** Apply this transformation to [input] and return the transformed bitmap. */
    abstract suspend fun transform(input: ImageBitmap, size: Size): ImageBitmap

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is Transformation && cacheKey == other.cacheKey
    }

    override fun hashCode(): Int = cacheKey.hashCode()

    override fun toString(): String = "${this::class.simpleName}(cacheKey=$cacheKey)"
}
