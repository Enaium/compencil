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

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.coil.asImage
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.request.Options

/** Returns already decoded Compencil bitmaps without a round trip through a decoder. */
internal class BitmapFetcher(
    private val image: Image,
) : Fetcher {

    override suspend fun fetch(): FetchResult = ImageFetchResult(
        image = image,
        isSampled = false,
        dataSource = DataSource.MEMORY,
    )

    class Factory : Fetcher.Factory<ImageBitmap> {
        override fun create(
            data: ImageBitmap,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = BitmapFetcher(data.asImage())
    }

    class ImageFactory : Fetcher.Factory<Image> {
        override fun create(
            data: Image,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = BitmapFetcher(data)
    }
}
