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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.ImageAnimationInfo
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageDecoder
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.graphics.detectImageFormat
import cn.enaium.compencil.graphics.normalizeImageFormat
import kotlin.concurrent.Volatile
import kotlin.math.roundToInt

/**
 * ThorVG-backed [ImageDecoder] for SVG, PNG, JPEG, WebP and Lottie data.
 *
 * Core graphics stays decoder-agnostic; install this decoder with
 * [installThorVgImageDecoder] (or register [ThorVgImageDecoder] directly).
 */
object ThorVgImageDecoder : ImageDecoder {

    override val name: String = "ThorVG"

    private val supported = setOf("svg", "png", "jpg", "webp", "lottie")
    @Volatile
    private var lottieCache: Map<Int, ImageAnimationInfo> = emptyMap()

    override fun animationInfo(source: ImageSource): ImageAnimationInfo? {
        val format = resolveFormat(source) ?: return null
        if (format != "lottie") return null
        val key = source.bytes.contentHashCode() * 31 + source.bytes.size
        lottieCache[key]?.let { return it }
        val info = ThorVg.lottieInfo(source.bytes)
        val current = lottieCache
        lottieCache = if (current.size >= 32) {
            mapOf(key to info)
        } else {
            current + (key to info)
        }
        return info
    }

    override fun decodeFrame(
        source: ImageSource,
        frame: Int,
        width: Int?,
        height: Int?,
    ): ImageBitmap {
        if (resolveFormat(source) != "lottie") return decode(source, width, height)
        val info = animationInfo(source) ?: return decode(source, width, height)
        val (resolvedWidth, resolvedHeight) = resolveSize(source, width, height)
        val index = frame.coerceIn(0, info.frameCount - 1)
        return ThorVg.renderLottie(
            data = source.bytes,
            width = resolvedWidth,
            height = resolvedHeight,
            frame = index.toFloat(),
        )
    }

    override fun supports(source: ImageSource): Boolean = resolveFormat(source) != null

    override fun decode(source: ImageSource, width: Int?, height: Int?): ImageBitmap {
        val format = resolveFormat(source)
            ?: throw IllegalArgumentException("ThorVG does not support ${source.formatName ?: "unknown"} images")
        val (resolvedWidth, resolvedHeight) = resolveSize(source, width, height)
        return when (format) {
            "svg" -> ThorVg.renderSvg(source.bytes, resolvedWidth, resolvedHeight)
            "lottie" -> ThorVg.renderLottie(source.bytes, resolvedWidth, resolvedHeight)
            else -> ThorVg.renderImage(source.bytes, resolvedWidth, resolvedHeight, format)
        }
    }

    private fun resolveSize(source: ImageSource, width: Int?, height: Int?): Pair<Int, Int> {
        val intrinsic = source.intrinsicSize()
        var targetWidth = width ?: source.width
        var targetHeight = height ?: source.height
        if (targetWidth == null && targetHeight == null) {
            targetWidth = intrinsic?.width
            targetHeight = intrinsic?.height
        } else if (targetWidth == null && targetHeight != null) {
            targetWidth = if (intrinsic != null && intrinsic.height > 0) {
                (targetHeight * intrinsic.width / intrinsic.height.toFloat()).roundToInt().coerceAtLeast(1)
            } else {
                intrinsic?.width
            }
        } else if (targetHeight == null && targetWidth != null) {
            targetHeight = if (intrinsic != null && intrinsic.width > 0) {
                (targetWidth * intrinsic.height / intrinsic.width.toFloat()).roundToInt().coerceAtLeast(1)
            } else {
                intrinsic?.height
            }
        }
        val resolvedWidth = targetWidth
            ?: throw IllegalArgumentException("ThorVG decoder requires width/height or intrinsic dimensions")
        val resolvedHeight = targetHeight
            ?: throw IllegalArgumentException("ThorVG decoder requires width/height or intrinsic dimensions")
        require(resolvedWidth > 0 && resolvedHeight > 0) { "Image dimensions must be positive" }
        return resolvedWidth to resolvedHeight
    }

    private fun resolveFormat(source: ImageSource): String? {
        normalizeImageFormat(source.format)?.takeIf { it in supported }?.let { return it }
        normalizeImageFormat(source.mimeType)?.takeIf { it in supported }?.let { return it }
        return detectImageFormat(source.bytes)?.takeIf { it in supported }
    }
}

/** Registers [ThorVgImageDecoder] with the shared [ImageDecoders] registry. */
fun installThorVgImageDecoder() {
    ImageDecoders.register(ThorVgImageDecoder)
}

/** Decodes an SVG document into an [ImageBitmap] using ThorVG. */
fun decodeSvgWithThorVg(svg: String, width: Int, height: Int): ImageBitmap =
    ThorVg.renderSvg(svg, width, height)

/** Decodes SVG bytes into an [ImageBitmap] using ThorVG. */
fun decodeSvgWithThorVg(data: ByteArray, width: Int, height: Int): ImageBitmap =
    ThorVg.renderSvg(data, width, height)

/** Decodes encoded image data through [ThorVgImageDecoder]. */
fun decodeWithThorVg(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap =
    ThorVgImageDecoder.decode(source, width, height)
