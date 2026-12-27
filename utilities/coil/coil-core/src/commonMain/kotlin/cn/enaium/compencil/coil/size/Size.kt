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

/** The target size of an image request. */
data class Size(
    val width: Dimension,
    val height: Dimension,
) {
    companion object {
        /** Load the image at its original dimensions. */
        @JvmField
        val ORIGINAL = Size(Dimension.Undefined, Dimension.Undefined)
    }
}

/** Create a [Size] with a pixel width. */
fun Size(width: Int, height: Dimension): Size = Size(Dimension(width), height)

/** Create a [Size] with a pixel height. */
fun Size(width: Dimension, height: Int): Size = Size(width, Dimension(height))

/** Create a [Size] with pixel dimensions. */
fun Size(width: Int, height: Int): Size = Size(Dimension(width), Dimension(height))

/** True when the request should not rescale the source. */
val Size.isOriginal: Boolean get() = this == Size.ORIGINAL
