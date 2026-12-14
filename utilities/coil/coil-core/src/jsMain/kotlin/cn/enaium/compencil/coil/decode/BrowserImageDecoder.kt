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
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.fetch.SourceFetchResult
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.size.Dimension
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement

/** Decodes images in a browser using an `HTMLImageElement` and a 2D canvas. */
internal class BrowserImageDecoder(
    private val result: SourceFetchResult,
    private val options: Options,
) : Decoder {

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun decode(): DecodeResult? {
        val bytes = result.source.bytes
        val format = detectImageFormat(bytes, result.mimeType ?: result.source.mimeType) ?: return null
        val mime = result.mimeType ?: result.source.mimeType ?: when (format) {
            ImageFormat.PNG -> "image/png"
            ImageFormat.JPEG -> "image/jpeg"
            ImageFormat.WEBP -> "image/webp"
            ImageFormat.GIF -> "image/gif"
            ImageFormat.SVG -> "image/svg+xml"
            ImageFormat.LOTTIE -> "application/json"
        }
        val base64 = Base64.encode(bytes)
        val dataUrl = "data:$mime;base64,$base64"

        return suspendCancellableCoroutine { continuation ->
            val image = document.createElement("img") as HTMLImageElement
            image.addEventListener("load", {
                try {
                    val intrinsic = readImageSize(bytes, format)
                    val requestedWidth = (options.size.width as? Dimension.Pixels)?.px
                    val requestedHeight = (options.size.height as? Dimension.Pixels)?.px
                    val sourceWidth = intrinsic?.width ?: image.naturalWidth
                    val sourceHeight = intrinsic?.height ?: image.naturalHeight
                    val target = computeTargetSize(
                        sourceWidth = sourceWidth.coerceAtLeast(requestedWidth ?: 1),
                        sourceHeight = sourceHeight.coerceAtLeast(requestedHeight ?: 1),
                        requested = options.size,
                        scale = options.scale,
                        precision = options.precision,
                    )
                    val canvas = document.createElement("canvas") as HTMLCanvasElement
                    canvas.width = target.width
                    canvas.height = target.height
                    val context = canvas.getContext("2d") as? CanvasRenderingContext2D
                        ?: error("CanvasRenderingContext2D is unavailable")
                    context.imageSmoothingEnabled = true
                    context.drawImage(
                        image,
                        0.0,
                        0.0,
                        target.width.toDouble(),
                        target.height.toDouble(),
                    )
                    val imageData = context.getImageData(
                        0.0,
                        0.0,
                        target.width.toDouble(),
                        target.height.toDouble(),
                    )
                    val source = imageData.data.asDynamic()
                    val pixels = IntArray(target.width * target.height) { index ->
                        val offset = index * 4
                        val r = (source[offset] as Number).toInt() and 0xFF
                        val g = (source[offset + 1] as Number).toInt() and 0xFF
                        val b = (source[offset + 2] as Number).toInt() and 0xFF
                        val a = (source[offset + 3] as Number).toInt() and 0xFF
                        (a shl 24) or (r shl 16) or (g shl 8) or b
                    }
                    val bitmap = ImageBitmap(target.width, target.height, pixels)
                    continuation.resume(
                        DecodeResult(
                            image = cn.enaium.compencil.coil.BitmapImage(bitmap),
                            isSampled = target.width != sourceWidth || target.height != sourceHeight,
                        ),
                    )
                } catch (error: Throwable) {
                    continuation.resumeWithException(error)
                }
            })
            image.addEventListener("error", {
                continuation.resumeWithException(IllegalStateException("Browser could not decode image"))
            })
            image.src = dataUrl
        }
    }

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader,
        ): Decoder? {
            if (detectImageFormat(result.source.bytes, result.mimeType ?: result.source.mimeType) == null) {
                return null
            }
            return BrowserImageDecoder(result, options)
        }
    }
}
