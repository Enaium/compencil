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

package cn.enaium.compencil.graphics.text

/**
 * Shared Unicode grapheme-cluster helpers for text engines and layout queries.
 *
 * The rules cover surrogate pairs, combining marks, variation selectors, emoji
 * modifiers, ZWJ sequences, regional-indicator flags and CRLF. They are a
 * deterministic subset of UAX #29 that is identical on every platform.
 */
object TextSegmentation {

    /** Returns the exclusive end offset of the grapheme cluster beginning at [index]. */
    fun nextGraphemeBoundary(text: String, index: Int): Int {
        if (index >= text.length) return text.length
        val start = index.coerceAtLeast(0)
        val first = codePointAt(text, start)
        var end = start + codePointSize(first)
        if (first == '\r'.code && end < text.length && text[end] == '\n') return end + 1
        if (first in REGIONAL_INDICATORS && end < text.length) {
            val next = codePointAt(text, end)
            if (next in REGIONAL_INDICATORS) return end + codePointSize(next)
        }
        var previousWasJoiner = first == ZERO_WIDTH_JOINER
        while (end < text.length) {
            val next = codePointAt(text, end)
            if (next == ZERO_WIDTH_JOINER) {
                end += codePointSize(next)
                previousWasJoiner = true
                continue
            }
            if (previousWasJoiner) {
                end += codePointSize(next)
                previousWasJoiner = false
                continue
            }
            if (isGraphemeExtend(next)) {
                end += codePointSize(next)
                continue
            }
            break
        }
        return end
    }

    /**
     * Returns the start offset of the grapheme cluster that contains [index].
     * When [index] is already on a boundary the boundary itself is returned.
     */
    fun previousGraphemeBoundary(text: String, index: Int): Int {
        val target = index.coerceIn(0, text.length)
        if (target == 0) return 0
        var cursor = 0
        var previous = 0
        while (cursor < target) {
            previous = cursor
            val next = nextGraphemeBoundary(text, cursor)
            if (next > target) return previous
            cursor = next
        }
        return cursor
    }

    /** Returns grapheme boundaries in `[start, end]`, including both endpoints. */
    fun graphemeBoundaries(text: String, start: Int = 0, end: Int = text.length): List<Int> {
        val from = start.coerceIn(0, text.length)
        val to = end.coerceIn(from, text.length)
        val result = ArrayList<Int>()
        result.add(from)
        var index = from
        while (index < to) {
            // Clamp the next boundary to [to]; callers slicing inside a cluster still get [to].
            val next = nextGraphemeBoundary(text, index).coerceAtMost(text.length)
            index = if (next > to) to else next
            result.add(index)
        }
        return result
    }

    /** Returns the word boundary containing [offset], falling back to the containing grapheme. */
    fun wordBoundary(text: String, offset: Int): TextRange {
        if (text.isEmpty()) return TextRange(0, 0)
        val clamped = offset.coerceIn(0, text.length)
        val boundaries = graphemeBoundaries(text)
        val clusterCount = boundaries.size - 1
        if (clusterCount <= 0) return TextRange(0, text.length)
        var cluster = clusterCount - 1
        for (index in 0 until clusterCount) {
            if (clamped < boundaries[index + 1]) {
                cluster = index
                break
            }
        }
        fun isWordCluster(index: Int): Boolean {
            if (index !in 0 until clusterCount) return false
            val start = boundaries[index]
            return isWordCodePoint(codePointAt(text, start))
        }
        if (!isWordCluster(cluster) && clamped == boundaries[cluster] && cluster > 0 && isWordCluster(cluster - 1)) {
            cluster--
        }
        if (isWordCluster(cluster)) {
            var from = cluster
            while (from > 0 && isWordCluster(from - 1)) from--
            var to = cluster + 1
            while (to < clusterCount && isWordCluster(to)) to++
            return TextRange(boundaries[from], boundaries[to])
        }
        return TextRange(boundaries[cluster], boundaries[cluster + 1])
    }

    /** True when the code point is a strong right-to-left character. */
    internal fun isRtlCodePoint(codePoint: Int): Boolean =
        codePoint in 0x0590..0x08FF ||
            codePoint in 0xFB1D..0xFDFF ||
            codePoint in 0xFE70..0xFEFF ||
            codePoint in 0x10800..0x10FFF ||
            codePoint in 0x1E800..0x1EFFF

    /** True for letters and digits that establish a left-to-right paragraph direction. */
    internal fun isLtrLetter(codePoint: Int): Boolean {
        if (codePoint < 0x10000) {
            val char = codePoint.toChar()
            if (char in 'A'..'Z' || char in 'a'..'z') return true
            if (char.isLetterOrDigit() && !isRtlCodePoint(codePoint)) return true
        }
        return codePoint in 0x1D400..0x1D7FF || codePoint in 0x1E900..0x1E95F
    }

    internal fun codePointAt(text: String, index: Int): Int {
        val first = text[index].code
        if (first in 0xD800..0xDBFF && index + 1 < text.length) {
            val second = text[index + 1].code
            if (second in 0xDC00..0xDFFF) {
                return 0x10000 + ((first - 0xD800) shl 10) + (second - 0xDC00)
            }
        }
        return first
    }

    internal fun codePointSize(codePoint: Int): Int = if (codePoint > 0xFFFF) 2 else 1

    private fun isWordCodePoint(codePoint: Int): Boolean {
        if (codePoint == '_'.code || codePoint == '\''.code) return true
        if (codePoint < 0x10000) {
            val char = codePoint.toChar()
            if (char.isLetterOrDigit()) return true
        }
        // CJK ideographs and supplementary alphabetic blocks behave like letters for word selection.
        return codePoint in 0x3400..0x4DBF ||
            codePoint in 0x4E00..0x9FFF ||
            codePoint in 0xF900..0xFAFF ||
            codePoint in 0x20000..0x2FA1F ||
            codePoint in 0x1E900..0x1E95F
    }

    private fun isGraphemeExtend(codePoint: Int): Boolean {
        if (codePoint in 0xFE00..0xFE0F || codePoint in 0xE0100..0xE01EF) return true
        if (codePoint in 0x1F3FB..0x1F3FF) return true
        if (codePoint == 0x20E3) return true
        if (codePoint in 0xE0020..0xE007F) return true
        return codePoint in 0x0300..0x036F ||
            codePoint in 0x0483..0x0489 ||
            codePoint in 0x0591..0x05BD ||
            codePoint in 0x0610..0x061A ||
            codePoint in 0x064B..0x065F ||
            codePoint in 0x06D6..0x06DC ||
            codePoint in 0x06DF..0x06E4 ||
            codePoint == 0x0711 ||
            codePoint in 0x0730..0x074A ||
            codePoint in 0x07A6..0x07B0 ||
            codePoint in 0x0816..0x082D ||
            codePoint in 0x08D3..0x0903 ||
            codePoint in 0x093A..0x094F ||
            codePoint in 0x0951..0x0957 ||
            codePoint in 0x0962..0x0963 ||
            codePoint in 0x0981..0x0983 ||
            codePoint == 0x09BC ||
            codePoint in 0x09BE..0x09CD ||
            codePoint == 0x09D7 ||
            codePoint in 0x09E2..0x09E3 ||
            codePoint in 0x0A01..0x0A03 ||
            codePoint == 0x0A3C ||
            codePoint in 0x0A3E..0x0A4D ||
            codePoint == 0x0A51 ||
            codePoint in 0x0A70..0x0A71 ||
            codePoint == 0x0A75 ||
            codePoint == 0x0ABC ||
            codePoint in 0x0ABE..0x0ACD ||
            codePoint in 0x0AE2..0x0AE3 ||
            codePoint in 0x0B01..0x0B03 ||
            codePoint == 0x0B3C ||
            codePoint in 0x0B3E..0x0B57 ||
            codePoint in 0x0B62..0x0B63 ||
            codePoint == 0x0B82 ||
            codePoint in 0x0BBE..0x0BCD ||
            codePoint == 0x0BD7 ||
            codePoint in 0x0C00..0x0C04 ||
            codePoint in 0x0C3E..0x0C56 ||
            codePoint in 0x0C62..0x0C63 ||
            codePoint in 0x0C81..0x0C83 ||
            codePoint == 0x0CBC ||
            codePoint in 0x0CBE..0x0CD6 ||
            codePoint in 0x0CE2..0x0CE3 ||
            codePoint in 0x0D00..0x0D03 ||
            codePoint in 0x0D3B..0x0D4D ||
            codePoint == 0x0D57 ||
            codePoint in 0x0D62..0x0D63 ||
            codePoint in 0x0D82..0x0D83 ||
            codePoint == 0x0DCA ||
            codePoint in 0x0DCF..0x0DDF ||
            codePoint in 0x0DF2..0x0DF3 ||
            codePoint == 0x0E31 ||
            codePoint in 0x0E34..0x0E3A ||
            codePoint in 0x0E47..0x0E4E ||
            codePoint == 0x0EB1 ||
            codePoint in 0x0EB4..0x0EBC ||
            codePoint in 0x0EC8..0x0ECD ||
            codePoint in 0x0F18..0x0F19 ||
            codePoint == 0x0F35 ||
            codePoint == 0x0F37 ||
            codePoint == 0x0F39 ||
            codePoint in 0x0F3E..0x0F3F ||
            codePoint in 0x0F71..0x0F84 ||
            codePoint in 0x0F86..0x0F87 ||
            codePoint in 0x0F8D..0x0FBC ||
            codePoint == 0x0FC6 ||
            codePoint in 0x102B..0x103E ||
            codePoint in 0x1056..0x1059 ||
            codePoint in 0x105E..0x1060 ||
            codePoint in 0x1071..0x1074 ||
            codePoint in 0x1082..0x108D ||
            codePoint == 0x108F ||
            codePoint in 0x109A..0x109D ||
            codePoint in 0x135D..0x135F ||
            codePoint in 0x1712..0x1714 ||
            codePoint in 0x1732..0x1734 ||
            codePoint in 0x1752..0x1753 ||
            codePoint in 0x1772..0x1773 ||
            codePoint in 0x17B4..0x17D3 ||
            codePoint == 0x17DD ||
            codePoint in 0x180B..0x180F ||
            codePoint in 0x1885..0x1886 ||
            codePoint == 0x18A9 ||
            codePoint in 0x1920..0x193B ||
            codePoint in 0x1A17..0x1A1B ||
            codePoint in 0x1A55..0x1A7F ||
            codePoint in 0x1AB0..0x1AFF ||
            codePoint in 0x1B00..0x1B04 ||
            codePoint in 0x1B34..0x1B44 ||
            codePoint in 0x1B6B..0x1B73 ||
            codePoint in 0x1B80..0x1B82 ||
            codePoint in 0x1BA1..0x1BAD ||
            codePoint in 0x1BE6..0x1BF3 ||
            codePoint in 0x1C24..0x1C37 ||
            codePoint in 0x1CD0..0x1CD2 ||
            codePoint in 0x1CD4..0x1CE8 ||
            codePoint == 0x1CED ||
            codePoint == 0x1CF4 ||
            codePoint in 0x1CF7..0x1CF9 ||
            codePoint in 0x1DC0..0x1DFF ||
            codePoint in 0x20D0..0x20FF ||
            codePoint in 0x2CEF..0x2CF1 ||
            codePoint == 0x2D7F ||
            codePoint in 0x2DE0..0x2DFF ||
            codePoint in 0xA66F..0xA672 ||
            codePoint in 0xA674..0xA67D ||
            codePoint in 0xA69E..0xA69F ||
            codePoint in 0xA6F0..0xA6F1 ||
            codePoint == 0xA802 ||
            codePoint == 0xA806 ||
            codePoint == 0xA80B ||
            codePoint in 0xA823..0xA827 ||
            codePoint in 0xA880..0xA881 ||
            codePoint in 0xA8B4..0xA8C5 ||
            codePoint in 0xA8E0..0xA8F1 ||
            codePoint in 0xA926..0xA92D ||
            codePoint in 0xA947..0xA953 ||
            codePoint in 0xA980..0xA983 ||
            codePoint in 0xA9B3..0xA9C0 ||
            codePoint == 0xA9E5 ||
            codePoint in 0xAA29..0xAA36 ||
            codePoint == 0xAA43 ||
            codePoint in 0xAA4C..0xAA4D ||
            codePoint in 0xAA7B..0xAA7D ||
            codePoint == 0xAAB0 ||
            codePoint in 0xAAB2..0xAAB4 ||
            codePoint in 0xAAB7..0xAAB8 ||
            codePoint in 0xAABE..0xAABF ||
            codePoint == 0xAAC1 ||
            codePoint in 0xAAEB..0xAAEF ||
            codePoint in 0xAAF5..0xAAF6 ||
            codePoint in 0xABE3..0xABEA ||
            codePoint in 0xABEC..0xABED ||
            codePoint == 0xFB1E ||
            codePoint in 0xFE20..0xFE2F
    }

    private const val ZERO_WIDTH_JOINER = 0x200D
    private val REGIONAL_INDICATORS = 0x1F1E6..0x1F1FF
}
