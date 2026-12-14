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

import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.thorvg.ThorVg
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.size.Dimension

/** Decodes PNG, JPEG, WebP, GIF, SVG and Lottie data through ThorVG. */
internal class ThorVgImageDecoder(
    private val result: SourceFetchResult,
    private val options: Options,
) : Decoder {

    override suspend fun decode(): DecodeResult? {
        val bytes = result.source.bytes
        val format = detectImageFormat(bytes, result.mimeType ?: result.source.mimeType)
            ?: return null
        val intrinsic = readImageSize(bytes, format)
        val requestedWidth = (options.size.width as? Dimension.Pixels)?.px
        val requestedHeight = (options.size.height as? Dimension.Pixels)?.px
        val sourceWidth = intrinsic?.width ?: requestedWidth ?: 512
        val sourceHeight = intrinsic?.height ?: requestedHeight ?: 512
        val target = computeTargetSize(
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight,
            requested = options.size,
            scale = options.scale,
            precision = options.precision,
        )
        val bitmap = when (format) {
            ImageFormat.SVG -> ThorVg.renderSvg(bytes, target.width, target.height)
            ImageFormat.LOTTIE -> ThorVg.renderLottie(bytes, target.width, target.height)
            else -> ThorVg.renderImage(
                data = bytes,
                width = target.width,
                height = target.height,
                format = format.thorvgName,
            )
        }
        return DecodeResult(
            image = bitmap.asImage(),
            isSampled = target.width != sourceWidth || target.height != sourceHeight,
        )
    }

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader,
        ): Decoder? {
            val format = detectImageFormat(result.source.bytes, result.mimeType ?: result.source.mimeType)
            if (format == null) return null
            return ThorVgImageDecoder(result, options)
        }
    }
}

private fun ImageBitmap.asImage(): cn.enaium.compencil.coil.BitmapImage = cn.enaium.compencil.coil.BitmapImage(this)
