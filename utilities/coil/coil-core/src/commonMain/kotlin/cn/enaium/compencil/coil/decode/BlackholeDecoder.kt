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

package cn.enaium.compencil.coil.decode

import kotlin.jvm.JvmField

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.annotation.ExperimentalCoilApi
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.geometry.Color

/**
 * A decoder that ignores the source and always returns a synthetic image.
 *
 * Useful for preloading data into the disk cache without decoding it.
 */
@ExperimentalCoilApi
class BlackholeDecoder(
    private val imageFactory: () -> Image,
) : Decoder {

    override suspend fun decode(): DecodeResult = DecodeResult(
        image = imageFactory(),
        isSampled = false,
    )

    class Factory(
        private val imageFactory: () -> Image = { EMPTY_IMAGE },
    ) : Decoder.Factory {

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader,
        ): BlackholeDecoder = BlackholeDecoder(imageFactory)

        companion object {
            @JvmField
            val EMPTY_IMAGE: Image = cn.enaium.compencil.coil.ColorImage(Color.Transparent)
        }
    }
}
