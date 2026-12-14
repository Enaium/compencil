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

import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size

/** Raster/vector format recognized by the default decoders. */
enum class ImageFormat(val thorvgName: String) {
    PNG("png"),
    JPEG("jpg"),
    WEBP("webp"),
    GIF("gif"),
    SVG("svg"),
    LOTTIE("lottie"),
}

/** Intrinsic pixel dimensions. */
data class ImageSize(val width: Int, val height: Int)

/** Detects an image format from a MIME type and/or magic bytes. */
fun detectImageFormat(bytes: ByteArray, mimeType: String?): ImageFormat? {
    when (mimeType?.lowercase()) {
        "image/png" -> return ImageFormat.PNG
        "image/jpeg", "image/jpg" -> return ImageFormat.JPEG
        "image/webp" -> return ImageFormat.WEBP
        "image/gif" -> return ImageFormat.GIF
        "image/svg+xml" -> return ImageFormat.SVG
        "application/json", "application/lottie+json" -> return ImageFormat.LOTTIE
    }
    if (bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() &&
        bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte()
    ) {
        return ImageFormat.PNG
    }
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
        return ImageFormat.JPEG
    }
    if (bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
    ) {
        return ImageFormat.WEBP
    }
    if (bytes.size >= 6 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte()
    ) {
        return ImageFormat.GIF
    }
    val prefix = bytes.decodeToString(0, minOf(bytes.size, 256)).trimStart()
    if (prefix.startsWith("<svg", ignoreCase = true) ||
        (prefix.startsWith("<?xml") && prefix.contains("<svg"))
    ) {
        return ImageFormat.SVG
    }
    if (prefix.startsWith("{") && prefix.contains("\"v\"")) {
        return ImageFormat.LOTTIE
    }
    return null
}

/** Reads intrinsic dimensions without decoding pixels. */
fun readImageSize(bytes: ByteArray, format: ImageFormat): ImageSize? = when (format) {
    ImageFormat.PNG -> pngSize(bytes)
    ImageFormat.JPEG -> jpegSize(bytes)
    ImageFormat.WEBP -> webpSize(bytes)
    ImageFormat.GIF -> gifSize(bytes)
    ImageFormat.SVG -> svgSize(bytes)
    ImageFormat.LOTTIE -> null
}

private fun pngSize(bytes: ByteArray): ImageSize? {
    if (bytes.size < 24) return null
    val width = readIntBE(bytes, 16)
    val height = readIntBE(bytes, 20)
    return if (width > 0 && height > 0) ImageSize(width, height) else null
}

private fun gifSize(bytes: ByteArray): ImageSize? {
    if (bytes.size < 10) return null
    val width = readShortLE(bytes, 6)
    val height = readShortLE(bytes, 8)
    return if (width > 0 && height > 0) ImageSize(width, height) else null
}

private fun jpegSize(bytes: ByteArray): ImageSize? {
    var offset = 2
    while (offset + 9 < bytes.size) {
        if (bytes[offset] != 0xFF.toByte()) {
            offset++
            continue
        }
        var marker = bytes[offset + 1].toInt() and 0xFF
        while (marker == 0xFF && offset + 2 < bytes.size) {
            offset++
            marker = bytes[offset + 1].toInt() and 0xFF
        }
        offset += 2
        if (marker == 0xD8 || marker == 0xD9 || marker in 0xD0..0xD7) continue
        if (offset + 2 > bytes.size) return null
        val length = readShortBE(bytes, offset)
        if (length < 2) return null
        if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
            if (offset + 7 > bytes.size) return null
            val height = readShortBE(bytes, offset + 3)
            val width = readShortBE(bytes, offset + 5)
            return if (width > 0 && height > 0) ImageSize(width, height) else null
        }
        offset += length
    }
    return null
}

private fun webpSize(bytes: ByteArray): ImageSize? {
    if (bytes.size < 30) return null
    val chunk = bytes.decodeToString(12, 16)
    return when (chunk) {
        "VP8X" -> {
            val width = 1 + readInt24LE(bytes, 24)
            val height = 1 + readInt24LE(bytes, 27)
            ImageSize(width, height)
        }
        "VP8L" -> {
            if (bytes.size < 25) return null
            val bits = readIntLE(bytes, 21)
            ImageSize(1 + (bits and 0x3FFF), 1 + ((bits shr 14) and 0x3FFF))
        }
        else -> null
    }
}

private fun svgSize(bytes: ByteArray): ImageSize? {
    val text = bytes.decodeToString(0, minOf(bytes.size, 4096))
    val width = SVG_WIDTH.find(text)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    val height = SVG_HEIGHT.find(text)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    if (width != null && height != null && width > 0f && height > 0f) {
        return ImageSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1))
    }
    val viewBox = SVG_VIEW_BOX.find(text)?.groupValues
    if (viewBox != null && viewBox.size >= 3) {
        val w = viewBox[1].toFloatOrNull()
        val h = viewBox[2].toFloatOrNull()
        if (w != null && h != null && w > 0f && h > 0f) {
            return ImageSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
        }
    }
    return null
}

/** Computes the output dimensions for a decoded image. */
fun computeTargetSize(
    sourceWidth: Int,
    sourceHeight: Int,
    requested: Size,
    scale: Scale,
    precision: Precision,
): ImageSize {
    if (sourceWidth <= 0 || sourceHeight <= 0) return ImageSize(1, 1)
    val requestedWidth = (requested.width as? Dimension.Pixels)?.px
    val requestedHeight = (requested.height as? Dimension.Pixels)?.px
    if (requestedWidth == null && requestedHeight == null) {
        return ImageSize(sourceWidth, sourceHeight)
    }
    var width: Int
    var height: Int
    if (requestedWidth == null) {
        height = requestedHeight!!
        width = (sourceWidth.toLong() * height / sourceHeight).toInt().coerceAtLeast(1)
    } else if (requestedHeight == null) {
        width = requestedWidth
        height = (sourceHeight.toLong() * width / sourceWidth).toInt().coerceAtLeast(1)
    } else {
        width = requestedWidth
        height = requestedHeight
        if (scale == Scale.FIT) {
            val factor = minOf(width.toDouble() / sourceWidth, height.toDouble() / sourceHeight)
            width = (sourceWidth * factor).toInt().coerceAtLeast(1)
            height = (sourceHeight * factor).toInt().coerceAtLeast(1)
        } else {
            val factor = maxOf(width.toDouble() / sourceWidth, height.toDouble() / sourceHeight)
            width = (sourceWidth * factor).toInt().coerceAtLeast(1)
            height = (sourceHeight * factor).toInt().coerceAtLeast(1)
        }
    }
    if (precision == Precision.INEXACT && width > sourceWidth && height > sourceHeight) {
        return ImageSize(sourceWidth, sourceHeight)
    }
    return ImageSize(width.coerceAtLeast(1), height.coerceAtLeast(1))
}

private fun readIntBE(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

private fun readShortBE(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

private fun readShortLE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

private fun readIntLE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)

private fun readInt24LE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16)

private val SVG_WIDTH = Regex("""(?:^|\s)width\s*=\s*["']([0-9.]+)""", RegexOption.IGNORE_CASE)
private val SVG_HEIGHT = Regex("""(?:^|\s)height\s*=\s*["']([0-9.]+)""", RegexOption.IGNORE_CASE)
private val SVG_VIEW_BOX = Regex(
    """viewBox\s*=\s*["']\s*[-0-9.]+\s+[-0-9.]+\s+([0-9.]+)\s+([0-9.]+)\s*["']""",
    RegexOption.IGNORE_CASE,
)
