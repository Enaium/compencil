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

/** One dimension of a requested image [Size]. */
sealed interface Dimension {

    /** A fixed positive number of pixels. */
    data class Pixels(val px: Int) : Dimension {
        init {
            require(px > 0) { "px must be > 0." }
        }
    }

    /**
     * The dimension is unbounded.
     *
     * When either dimension is [Undefined], the image is scaled with [Scale.FIT]
     * using the other dimension.
     */
    data object Undefined : Dimension
}

/** Create a pixel [Dimension]. */
fun Dimension(px: Int): Dimension = Dimension.Pixels(px)

/** Return the pixel value or [block]'s result when this dimension is undefined. */
inline fun Dimension.pxOrElse(block: () -> Int): Int =
    if (this is Dimension.Pixels) px else block()
