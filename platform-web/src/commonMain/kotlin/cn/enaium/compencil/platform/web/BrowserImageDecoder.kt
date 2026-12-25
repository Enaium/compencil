/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageDecoder
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt
import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement

/**
 * Decodes images through the browser's own image codec and a 2D canvas.
 *
 * Browser decoding is inherently asynchronous (`HTMLImageElement` load and
 * `createImageBitmap` both return promises), while [ImageDecoder] also has a
 * synchronous `decode` entry point for platforms with blocking codecs. This
 * decoder implements the full path in [decodeAsync] and [ImageSource.loadImageBitmap];
 * the synchronous [decode] throws [UnsupportedOperationException] rather than
 * blocking the browser event loop. [WebApplicationHost] installs this decoder
 * as the default, so applications do not need to register their own.
 */
@OptIn(ExperimentalEncodingApi::class)
object BrowserImageDecoder : ImageDecoder {

    override val name: String = "Browser"

    private val supportedFormats = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "svg", "bmp", "ico", "avif",
    )

    override fun supports(source: ImageSource): Boolean =
        source.formatName?.lowercase() in supportedFormats

    override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap =
        throw UnsupportedOperationException(
            "Browser image decoding is asynchronous; call ImageSource.loadImageBitmap() or " +
                "ImageSource.decodeAsync() instead of the synchronous ImageSource.decode()",
        )

    override suspend fun decodeAsync(source: ImageSource, width: Int?, height: Int?): ImageBitmap {
        require(width == null || width > 0) { "width must be positive" }
        require(height == null || height > 0) { "height must be positive" }
        val bytes = source.bytes
        if (bytes.isEmpty()) throw IllegalArgumentException("ImageSource has no bytes")
        val dataUrl = "data:${mimeType(source)};base64,${Base64.encode(bytes)}"
        return suspendCancellableCoroutine { continuation ->
            val image = document.createElement("img") as HTMLImageElement
            var settled = false
            fun fail(message: String, cause: Throwable? = null) {
                if (settled) return
                settled = true
                continuation.resumeWithException(cause ?: IllegalStateException(message))
            }
            image.addEventListener("load", {
                if (settled) return@addEventListener
                try {
                    val bitmap = rasterize(image, source, width, height)
                    settled = true
                    continuation.resume(bitmap)
                } catch (error: Throwable) {
                    fail("Browser image decode failed: ${error.message}", error)
                }
            })
            image.addEventListener("error", {
                fail("Browser could not decode ${source.formatName ?: "unknown"} image")
            })
            continuation.invokeOnCancellation {
                settled = true
                image.src = ""
            }
            image.src = dataUrl
        }
    }

    private fun rasterize(
        image: HTMLImageElement,
        source: ImageSource,
        width: Int?,
        height: Int?,
    ): ImageBitmap {
        val naturalWidth = image.naturalWidth.takeIf { it > 0 } ?: source.width ?: 1
        val naturalHeight = image.naturalHeight.takeIf { it > 0 } ?: source.height ?: 1
        val targetWidth: Int
        val targetHeight: Int
        when {
            width != null && height != null -> {
                targetWidth = width
                targetHeight = height
            }
            width != null -> {
                targetWidth = width
                targetHeight = (width.toDouble() * naturalHeight / naturalWidth).roundToInt().coerceAtLeast(1)
            }
            height != null -> {
                targetHeight = height
                targetWidth = (height.toDouble() * naturalWidth / naturalHeight).roundToInt().coerceAtLeast(1)
            }
            else -> {
                targetWidth = source.width ?: naturalWidth
                targetHeight = source.height ?: naturalHeight
            }
        }
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.width = targetWidth
        canvas.height = targetHeight
        val context = canvas.getContext("2d") as? CanvasRenderingContext2D
            ?: error("CanvasRenderingContext2D is unavailable")
        context.imageSmoothingEnabled = true
        context.drawImage(image, 0.0, 0.0, targetWidth.toDouble(), targetHeight.toDouble())
        val imageData = context.getImageData(0.0, 0.0, targetWidth.toDouble(), targetHeight.toDouble())
        val rgba = Uint8Array(imageData.data.buffer)
        val pixels = IntArray(targetWidth * targetHeight)
        for (index in pixels.indices) {
            val offset = index * 4
            val red = rgba[offset].toInt() and 0xFF
            val green = rgba[offset + 1].toInt() and 0xFF
            val blue = rgba[offset + 2].toInt() and 0xFF
            val alpha = rgba[offset + 3].toInt() and 0xFF
            pixels[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
        }
        return ImageBitmap(targetWidth, targetHeight, pixels)
    }

    private fun mimeType(source: ImageSource): String {
        source.mimeType?.takeIf { it.isNotBlank() }?.let { return it }
        return when (source.formatName) {
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            "bmp" -> "image/bmp"
            "ico" -> "image/x-icon"
            "avif" -> "image/avif"
            else -> "application/octet-stream"
        }
    }
}

/**
 * Registers [BrowserImageDecoder] when no decoder with the same name is already
 * installed. Returns true when the default was installed.
 */
fun installDefaultBrowserImageDecoder(): Boolean {
    if (ImageDecoders.all().any { it.name == BrowserImageDecoder.name }) return false
    ImageDecoders.register(BrowserImageDecoder)
    return true
}
