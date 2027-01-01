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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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

/**
 * Small OpenType/TTC name-table reader used to select a CJK face by family
 * name instead of trusting a hard-coded collection index.
 *
 * Only the `name` table (family name IDs 1/16) is inspected. Malformed or
 * truncated data returns null entries so callers can fall back to a known
 * collection index.
 */
internal fun openTypeFamilyNames(bytes: ByteArray): List<String?>? {
    if (bytes.size < 12) return null
    val faceOffsets = if (tagEquals(bytes, 0, "ttcf")) {
        val count = readU32(bytes, 8)?.coerceIn(1, 64) ?: return null
        val offsets = ArrayList<Int>(count)
        for (index in 0 until count) {
            val offset = readU32(bytes, 12 + index * 4)
            if (offset == null) return offsets.map { faceFamilyName(bytes, it) }
            offsets.add(offset)
        }
        offsets
    } else {
        listOf(0)
    }
    return faceOffsets.map { offset -> faceFamilyName(bytes, offset) }
}

/** Resolves a collection face index by family-name fragment, falling back to [fallbackIndex]. */
internal fun resolveFaceIndexByName(
    bytes: ByteArray,
    preferredFaceName: String,
    fallbackIndex: Int,
): Int {
    val names = openTypeFamilyNames(bytes) ?: return fallbackIndex
    val fragment = preferredFaceName.trim()
    if (fragment.isEmpty()) return fallbackIndex
    val matches = names.withIndex().filter { (_, name) -> name != null && name.contains(fragment, ignoreCase = true) }
    if (matches.isEmpty()) return fallbackIndex
    return (matches.firstOrNull { !it.value!!.contains("Mono", ignoreCase = true) } ?: matches.first()).index
}

private fun faceFamilyName(bytes: ByteArray, faceOffset: Int): String? {
    if (faceOffset < 0 || faceOffset + 12 > bytes.size) return null
    val tableCount = readU16(bytes, faceOffset + 4)?.coerceIn(0, 256) ?: return null
    var nameTableOffset = -1
    for (index in 0 until tableCount) {
        val record = faceOffset + 12 + index * 16
        if (record + 16 > bytes.size) break
        if (readU32(bytes, record) == TAG_NAME) {
            nameTableOffset = readU32(bytes, record + 8) ?: -1
            break
        }
    }
    if (nameTableOffset < 0 || nameTableOffset + 6 > bytes.size) return null
    val count = readU16(bytes, nameTableOffset + 2) ?: return null
    val stringBase = nameTableOffset + (readU16(bytes, nameTableOffset + 4) ?: return null)
    var best: String? = null
    var bestScore = -1
    val recordCount = count.coerceAtMost(4096)
    for (index in 0 until recordCount) {
        val record = nameTableOffset + 6 + index * 12
        if (record + 12 > bytes.size) break
        val platformId = readU16(bytes, record) ?: break
        val encodingId = readU16(bytes, record + 2) ?: break
        val nameId = readU16(bytes, record + 6) ?: break
        if (nameId != 1 && nameId != 16) continue
        val length = readU16(bytes, record + 8) ?: break
        val offset = readU16(bytes, record + 10) ?: break
        val start = stringBase + offset
        val end = start + length
        if (start < 0 || end > bytes.size || length == 0) continue
        val utf16 = platformId == 0 || (platformId == 3 && (encodingId == 0 || encodingId == 1 || encodingId == 10))
        val text = (if (utf16) decodeUtf16Be(bytes, start, end) else decodeAscii(bytes, start, end))
            .replace("\u0000", "")
            .trim()
        if (text.isEmpty()) continue
        var score = if (nameId == 16) 100 else 50
        if (utf16) score += 20
        if (platformId == 3) score += 5
        if (score > bestScore) {
            bestScore = score
            best = text
        }
    }
    return best
}

private fun decodeUtf16Be(bytes: ByteArray, start: Int, end: Int): String {
    val builder = StringBuilder((end - start) / 2)
    var index = start
    while (index + 1 < end) {
        val value = ((bytes[index].toInt() and 0xFF) shl 8) or (bytes[index + 1].toInt() and 0xFF)
        if (value != 0) builder.append(value.toChar())
        index += 2
    }
    return builder.toString()
}

private fun decodeAscii(bytes: ByteArray, start: Int, end: Int): String {
    val builder = StringBuilder(end - start)
    for (index in start until end) {
        val value = bytes[index].toInt() and 0xFF
        if (value in 0x20..0x7E) builder.append(value.toChar())
    }
    return builder.toString()
}

private fun tagEquals(bytes: ByteArray, offset: Int, value: String): Boolean {
    if (offset + 4 > bytes.size || value.length != 4) return false
    for (index in 0..3) {
        if ((bytes[offset + index].toInt() and 0xFF) != value[index].code) return false
    }
    return true
}

private fun readU16(bytes: ByteArray, offset: Int): Int? {
    if (offset < 0 || offset + 2 > bytes.size) return null
    return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}

private fun readU32(bytes: ByteArray, offset: Int): Int? {
    if (offset < 0 || offset + 4 > bytes.size) return null
    return ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)
}

private const val TAG_NAME = 0x6E616D65
