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

package cn.enaium.compencil.graphics

import cn.enaium.compencil.geometry.IntSize
import kotlin.math.roundToInt

/**
 * An encoded image or vector document, independent of any decoder backend.
 *
 * Core graphics never links a decoding library; formats are resolved through
 * [ImageDecoders]. [format] and [mimeType] are hints, [width]/[height] are
 * optional target or intrinsic dimensions.
 */
class ImageSource(
    val bytes: ByteArray,
    val mimeType: String? = null,
    val format: String? = null,
    val width: Int? = null,
    val height: Int? = null,
) {

    /** Normalized format name resolved from [format], [mimeType] or magic bytes. */
    val formatName: String?
        get() {
            val explicitFormat = normalizeImageFormat(format)
            val explicitMime = normalizeImageFormat(mimeType)
            val known = explicitFormat?.takeIf { it in knownImageFormats }
                ?: explicitMime?.takeIf { it in knownImageFormats }
            return known ?: detectImageFormat(bytes) ?: explicitFormat ?: explicitMime
        }

    /** Returns a copy of this source carrying explicit target dimensions. */
    fun withSize(width: Int, height: Int): ImageSource =
        ImageSource(bytes, mimeType, format, width, height)

    /** Returns the intrinsic dimensions when known or discoverable from the payload. */
    fun intrinsicSize(): IntSize? {
        val explicitWidth = width
        val explicitHeight = height
        if (explicitWidth != null && explicitHeight != null) return IntSize(explicitWidth, explicitHeight)
        val detected = detectIntrinsicSize(bytes, formatName)
        if (detected != null) {
            return when {
                explicitWidth != null -> IntSize(
                    explicitWidth,
                    if (detected.width > 0) {
                        (explicitWidth.toFloat() * detected.height / detected.width).roundToInt().coerceAtLeast(1)
                    } else {
                        detected.height
                    },
                )
                explicitHeight != null -> IntSize(
                    if (detected.height > 0) {
                        (explicitHeight.toFloat() * detected.width / detected.height).roundToInt().coerceAtLeast(1)
                    } else {
                        detected.width
                    },
                    explicitHeight,
                )
                else -> detected
            }
        }
        if (explicitWidth != null || explicitHeight != null) {
            return IntSize(explicitWidth ?: 0, explicitHeight ?: 0)
        }
        return null
    }

    override fun equals(other: Any?): Boolean = other is ImageSource &&
        bytes.contentEquals(other.bytes) &&
        mimeType == other.mimeType &&
        format == other.format &&
        width == other.width &&
        height == other.height

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + (mimeType?.hashCode() ?: 0)
        result = 31 * result + (format?.hashCode() ?: 0)
        result = 31 * result + (width ?: 0)
        result = 31 * result + (height ?: 0)
        return result
    }

    override fun toString(): String =
        "ImageSource(${formatName ?: "unknown"}, ${bytes.size} bytes, ${width ?: "?"}x${height ?: "?"})"

    companion object {

        /** Wraps SVG markup as a source. */
        fun svg(svg: String, width: Int? = null, height: Int? = null): ImageSource =
            ImageSource(svg.encodeToByteArray(), "image/svg+xml", "svg", width, height)

        fun svg(bytes: ByteArray, width: Int? = null, height: Int? = null): ImageSource =
            ImageSource(bytes, "image/svg+xml", "svg", width, height)

        fun png(bytes: ByteArray, width: Int? = null, height: Int? = null): ImageSource =
            ImageSource(bytes, "image/png", "png", width, height)

        fun jpeg(bytes: ByteArray, width: Int? = null, height: Int? = null): ImageSource =
            ImageSource(bytes, "image/jpeg", "jpg", width, height)

        fun lottie(bytes: ByteArray, width: Int? = null, height: Int? = null): ImageSource =
            ImageSource(bytes, "application/json", "lottie", width, height)

        fun of(
            bytes: ByteArray,
            format: String? = null,
            width: Int? = null,
            height: Int? = null,
        ): ImageSource = ImageSource(bytes, mimeTypeForFormat(normalizeImageFormat(format) ?: format), format, width, height)
    }
}

private val knownImageFormats = setOf("svg", "png", "jpg", "webp", "gif", "lottie")

/** Normalizes format aliases and MIME types to canonical loader names. */
fun normalizeImageFormat(format: String?): String? {
    val trimmed = format?.trim()?.lowercase()?.substringBefore(';')?.trim() ?: return null
    if (trimmed.isEmpty()) return null
    return when (trimmed) {
        "svg", "image/svg+xml", "svg+xml", "image/svg" -> "svg"
        "png", "image/png" -> "png"
        "jpg", "jpeg", "image/jpeg", "image/jpg" -> "jpg"
        "webp", "image/webp" -> "webp"
        "gif", "image/gif" -> "gif"
        "lottie", "json", "application/json", "application/x-lottie" -> "lottie"
        else -> if ('/' in trimmed) null else trimmed
    }
}

/** Returns the MIME type for a canonical format name, when known. */
fun mimeTypeForFormat(format: String?): String? = when (normalizeImageFormat(format)) {
    "svg" -> "image/svg+xml"
    "png" -> "image/png"
    "jpg" -> "image/jpeg"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "lottie" -> "application/json"
    else -> null
}

/** Sniffs a canonical format name from the leading bytes of an encoded image. */
fun detectImageFormat(bytes: ByteArray): String? {
    if (bytes.isEmpty()) return null
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
        bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
        bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()
    ) return "png"
    if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
        return "jpg"
    }
    if (bytes.size >= 12 &&
        bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
    ) return "webp"
    if (bytes.size >= 6 &&
        bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == '8'.code.toByte()
    ) return "gif"
    if (containsAscii(bytes, "<svg", minOf(bytes.size, 1024))) return "svg"
    return null
}

private fun containsAscii(bytes: ByteArray, needle: String, limit: Int): Boolean {
    if (needle.isEmpty()) return true
    val bound = minOf(bytes.size, limit)
    if (bound < needle.length) return false
    val first = needle[0].code.toByte()
    val lastStart = bound - needle.length
    var start = 0
    while (start <= lastStart) {
        val found = indexOf(bytes, first, start, lastStart + 1)
        if (found < 0) return false
        var matched = true
        for (index in needle.indices) {
            if (bytes[found + index] != needle[index].code.toByte()) {
                matched = false
                break
            }
        }
        if (matched) return true
        start = found + 1
    }
    return false
}

private fun indexOf(bytes: ByteArray, value: Byte, start: Int, end: Int): Int {
    var index = start
    while (index < end) {
        if (bytes[index] == value) return index
        index++
    }
    return -1
}

private fun detectIntrinsicSize(bytes: ByteArray, format: String?): IntSize? = when (format) {
    "png" -> if (bytes.size >= 24) {
        val width = readBigEndianInt(bytes, 16)
        val height = readBigEndianInt(bytes, 20)
        if (width > 0 && height > 0) IntSize(width, height) else null
    } else null
    "jpg" -> jpegIntrinsicSize(bytes)
    "svg" -> svgIntrinsicSize(bytes)
    "lottie" -> lottieIntrinsicSize(bytes)
    else -> null
}

private fun lottieIntrinsicSize(bytes: ByteArray): IntSize? {
    val head = bytes.decodeToString(0, minOf(bytes.size, 4096))
    val width = Regex("""\s*"w"\s*:\s*([0-9]+(?:\.[0-9]+)?)""").find(head)?.groupValues?.get(1)?.toFloatOrNull()
    val height = Regex("""\s*"h"\s*:\s*([0-9]+(?:\.[0-9]+)?)""").find(head)?.groupValues?.get(1)?.toFloatOrNull()
    if (width == null || height == null || width <= 0f || height <= 0f) return null
    return IntSize(width.roundToInt(), height.roundToInt())
}

private fun readBigEndianInt(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

private fun readBigEndianShort(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

private fun jpegIntrinsicSize(bytes: ByteArray): IntSize? {
    if (bytes.size < 4) return null
    var index = 2
    while (index + 4 <= bytes.size) {
        if (bytes[index].toInt() and 0xFF != 0xFF) {
            index++
            continue
        }
        var marker = bytes[index + 1].toInt() and 0xFF
        while (marker == 0xFF && index + 2 < bytes.size) {
            index++
            marker = bytes[index + 1].toInt() and 0xFF
        }
        index += 2
        if (marker == 0xD8 || marker == 0xD9 || marker in 0xD0..0xD7) continue
        if (index + 2 > bytes.size) return null
        val length = readBigEndianShort(bytes, index)
        if (length < 2) return null
        if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
            if (index + 7 > bytes.size) return null
            val height = readBigEndianShort(bytes, index + 3)
            val width = readBigEndianShort(bytes, index + 5)
            if (width > 0 && height > 0) return IntSize(width, height)
        }
        index += length
    }
    return null
}

private fun svgIntrinsicSize(bytes: ByteArray): IntSize? {
    val head = bytes.decodeToString(0, minOf(bytes.size, 2048))
    val tagStart = head.indexOf("<svg", ignoreCase = true).let { if (it < 0) 0 else it }
    val tagEnd = head.indexOf('>', tagStart).let { if (it < 0) head.length else it }
    val rootTag = head.substring(tagStart, tagEnd)
    val widthMatch = Regex("""\bwidth\s*=\s*["']\s*([0-9]+(?:\.[0-9]+)?)""").find(rootTag)
    val heightMatch = Regex("""\bheight\s*=\s*["']\s*([0-9]+(?:\.[0-9]+)?)""").find(rootTag)
    var width = widthMatch?.groupValues?.get(1)?.toFloatOrNull()
    var height = heightMatch?.groupValues?.get(1)?.toFloatOrNull()
    if (width == null || height == null) {
        val viewBox = Regex("""\bviewBox\s*=\s*["']\s*[0-9.\-]+\s+[0-9.-]+\s+([0-9.]+)\s+([0-9.]+)""").find(rootTag)
        if (viewBox != null) {
            if (width == null) width = viewBox.groupValues[1].toFloatOrNull()
            if (height == null) height = viewBox.groupValues[2].toFloatOrNull()
        }
    }
    if (width == null || height == null || width <= 0f || height <= 0f) return null
    return IntSize(width.roundToInt(), height.roundToInt())
}
