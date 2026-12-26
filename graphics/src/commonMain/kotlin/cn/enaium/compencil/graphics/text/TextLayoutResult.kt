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

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.Path
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A half-open UTF-16 offset range used by [TextLayoutResult] queries. */
data class TextRange(val start: Int, val end: Int = start) {
    val min: Int get() = minOf(start, end)
    val max: Int get() = maxOf(start, end)
    val length: Int get() = max - min
    val collapsed: Boolean get() = start == end

    companion object {
        val Zero: TextRange = TextRange(0, 0)
    }
}

/**
 * One visual cluster on a laid-out line.
 *
 * [start] and [end] are absolute source UTF-16 offsets. [left] and [right]
 * are layout pixels and may be reversed for right-to-left clusters; [rtl]
 * tells query code which edge is the logical leading edge.
 */
class TextCluster(
    val start: Int,
    val end: Int,
    val left: Float,
    val right: Float,
    val rtl: Boolean = false,
)

/**
 * Optional shaping and constraint metadata supplied by a [TextEngine].
 *
 * Engines that omit metadata still get query support through grapheme-based
 * fallbacks, but supplying [sourceText] and [lineClusters] gives exact offsets
 * and advances for shaped scripts.
 */
class TextLayoutMetadata(
    val sourceText: String = "",
    val style: TextStyle? = null,
    val maxWidth: Int = Int.MAX_VALUE,
    val maxHeight: Int = Int.MAX_VALUE,
    val isRtl: Boolean = false,
    val ellipsizedLines: Set<Int> = emptySet(),
    lineClusters: List<List<TextCluster>>? = null,
    val didOverflowWidth: Boolean? = null,
    val didOverflowHeight: Boolean? = null,
) {
    private var suppliedLineClusters: List<List<TextCluster>>? = lineClusters
    private var lineClustersLoader: (() -> List<List<TextCluster>>)? = null

    /**
     * Per-line shaped cluster bounds, or null when the engine did not supply
     * them. Engines may provide these lazily so drawing-only layouts do not pay
     * for query metadata until a [TextLayoutResult] is requested.
     */
    val lineClusters: List<List<TextCluster>>?
        get() {
            suppliedLineClusters?.let { return it }
            val loader = lineClustersLoader ?: return null
            val computed = loader()
            suppliedLineClusters = computed
            lineClustersLoader = null
            return computed
        }

    /**
     * Creates metadata whose [lineClusters] are computed on first access.
     * Useful for engines that otherwise only need to render glyphs.
     */
    constructor(
        sourceText: String,
        style: TextStyle?,
        maxWidth: Int,
        maxHeight: Int,
        isRtl: Boolean,
        ellipsizedLines: Set<Int>,
        didOverflowWidth: Boolean?,
        didOverflowHeight: Boolean?,
        lineClustersProvider: () -> List<List<TextCluster>>,
    ) : this(
        sourceText = sourceText,
        style = style,
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        isRtl = isRtl,
        ellipsizedLines = ellipsizedLines,
        lineClusters = null,
        didOverflowWidth = didOverflowWidth,
        didOverflowHeight = didOverflowHeight,
    ) {
        lineClustersLoader = lineClustersProvider
    }
}

/**
 * Compose-compatible query adapter over a [TextLayout].
 *
 * All offsets are UTF-16 source offsets, all geometry is in layout pixels, and
 * every method clamps out-of-range input rather than throwing.
 */
class TextLayoutResult(val layout: TextLayout) {

    /** Convenience view of the laid-out lines. */
    val lines: List<TextLine> get() = layout.lines

    val width: Int get() = layout.width

    val height: Int get() = layout.height

    val size: IntSize get() = layout.size

    val lineCount: Int get() = lines.size

    /** Source text resolved from engine metadata or reconstructed from the laid-out lines. */
    val sourceText: String

    private val lineStarts: IntArray

    private val lineVisibleEnds: IntArray

    private val lineEnds: IntArray

    private val lineClusters: List<List<TextCluster>>

    private val lineRtl: BooleanArray

    private val ellipsized: BooleanArray

    private val hasSourceMetadata: Boolean

    init {
        val lineTotal = lines.size
        hasSourceMetadata = layout.metadata?.sourceText?.isNotEmpty() == true
        sourceText = layout.metadata?.sourceText?.takeIf { it.isNotEmpty() } ?: synthesizeSource(lines)
        lineStarts = IntArray(lineTotal)
        lineVisibleEnds = IntArray(lineTotal)
        lineEnds = IntArray(lineTotal)
        var cursor = 0
        for (index in 0 until lineTotal) {
            val line = lines[index]
            var start = line.sourceStart
            if (start < 0) {
                val found = sourceText.indexOf(line.text, cursor)
                start = if (found >= 0) found else cursor.coerceIn(0, sourceText.length)
            }
            start = start.coerceIn(0, sourceText.length)
            var visibleEnd = line.sourceEnd
            if (visibleEnd < start) visibleEnd = start + line.text.length
            visibleEnd = visibleEnd.coerceIn(start, sourceText.length)
            lineStarts[index] = start
            lineVisibleEnds[index] = visibleEnd
            cursor = visibleEnd
        }
        for (index in 0 until lineTotal) {
            lineEnds[index] = if (index + 1 < lineTotal) {
                val nextStart = lineStarts[index + 1]
                if (nextStart >= lineVisibleEnds[index]) max(nextStart, lineVisibleEnds[index]) else lineVisibleEnds[index]
            } else {
                max(lineVisibleEnds[index], sourceText.length)
            }
        }
        val suppliedClusters = layout.metadata?.lineClusters
        lineClusters = ArrayList<List<TextCluster>>(lineTotal).also { destination ->
            for (index in 0 until lineTotal) {
                val supplied = suppliedClusters?.getOrNull(index)
                destination.add(if (supplied != null && supplied.isNotEmpty()) supplied else fallbackClusters(index))
            }
        }
        lineRtl = BooleanArray(lineTotal) { index -> resolveLineRtl(index) }
        ellipsized = BooleanArray(lineTotal) { index -> resolveEllipsized(index) }
    }

    val hasVisualOverflow: Boolean
        get() = didOverflowWidth || didOverflowHeight || ellipsized.any { it }

    val didOverflowWidth: Boolean
        get() = layout.metadata?.didOverflowWidth ?: run {
            val maxWidth = layout.metadata?.maxWidth ?: Int.MAX_VALUE
            maxWidth in 1 until Int.MAX_VALUE && (layout.maxLineWidth > maxWidth || layout.width > maxWidth)
        }

    val didOverflowHeight: Boolean
        get() = layout.metadata?.didOverflowHeight ?: run {
            val maxHeight = layout.metadata?.maxHeight ?: Int.MAX_VALUE
            val contentBottom = if (lines.isEmpty()) 0f else lineBottom(lines.lastIndex)
            (maxHeight in 1 until Int.MAX_VALUE && contentBottom > maxHeight) || ellipsized.any { it }
        }

    val isRtl: Boolean get() = layout.metadata?.isRtl == true || lineRtl.any { it }

    fun getLineForOffset(offset: Int): Int {
        if (lines.isEmpty()) return 0
        val target = offset.coerceIn(0, sourceText.length)
        for (index in 0 until lines.lastIndex) {
            if (target < lineEnds[index]) return index
        }
        return lines.lastIndex
    }

    fun getLineForVerticalPosition(vertical: Float): Int {
        if (lines.isEmpty()) return 0
        for (index in lines.indices) {
            if (vertical < lineBottom(index)) return index
        }
        return lines.lastIndex
    }

    fun getLineStart(lineIndex: Int): Int {
        if (lines.isEmpty()) return 0
        return lineStarts[lineIndex.coerceIn(0, lines.lastIndex)]
    }

    fun getLineEnd(lineIndex: Int, visibleEnd: Boolean = false): Int {
        if (lines.isEmpty()) return 0
        val index = lineIndex.coerceIn(0, lines.lastIndex)
        return if (visibleEnd) lineVisibleEnds[index] else lineEnds[index]
    }

    fun getLineVisibleEnd(lineIndex: Int): Int = getLineEnd(lineIndex, visibleEnd = true)

    fun getLineLeft(lineIndex: Int): Float {
        if (lines.isEmpty()) return 0f
        return lines[lineIndex.coerceIn(0, lines.lastIndex)].left.toFloat()
    }

    fun getLineRight(lineIndex: Int): Float {
        if (lines.isEmpty()) return 0f
        val line = lines[lineIndex.coerceIn(0, lines.lastIndex)]
        return line.left + line.width.toFloat()
    }

    fun getLineTop(lineIndex: Int): Float {
        if (lines.isEmpty()) return 0f
        return lines[lineIndex.coerceIn(0, lines.lastIndex)].top.toFloat()
    }

    fun getLineBottom(lineIndex: Int): Float {
        if (lines.isEmpty()) return 0f
        return lineBottom(lineIndex.coerceIn(0, lines.lastIndex))
    }

    fun getLineBaseline(lineIndex: Int): Float {
        if (lines.isEmpty()) return 0f
        return lines[lineIndex.coerceIn(0, lines.lastIndex)].baseline.toFloat()
    }

    fun getLineHeight(lineIndex: Int): Float = getLineBottom(lineIndex) - getLineTop(lineIndex)

    fun getLineSize(lineIndex: Int): Size {
        if (lines.isEmpty()) return Size.Zero
        val index = lineIndex.coerceIn(0, lines.lastIndex)
        return Size(lines[index].width.toFloat(), getLineHeight(index))
    }

    fun getLineEllipsisOffset(lineIndex: Int): Int {
        if (lines.isEmpty()) return -1
        val index = lineIndex.coerceIn(0, lines.lastIndex)
        if (!ellipsized[index]) return -1
        val visibleLength = (lineVisibleEnds[index] - lineStarts[index]).coerceAtLeast(0)
        return visibleLength.coerceAtMost(lines[index].text.length)
    }

    fun getLineEllipsisCount(lineIndex: Int): Int {
        if (lines.isEmpty()) return 0
        val index = lineIndex.coerceIn(0, lines.lastIndex)
        if (!ellipsized[index]) return 0
        return when {
            lines[index].text.endsWith("…") -> 1
            lines[index].text.endsWith("...") -> 3
            else -> 1
        }
    }

    fun isLineEllipsized(lineIndex: Int): Boolean {
        if (lines.isEmpty()) return false
        return ellipsized[lineIndex.coerceIn(0, lines.lastIndex)]
    }

    fun isLineRtl(lineIndex: Int): Boolean {
        if (lines.isEmpty()) return layout.metadata?.isRtl == true
        return lineRtl[lineIndex.coerceIn(0, lines.lastIndex)]
    }

    fun getHorizontalPosition(offset: Int, usePrimaryDirection: Boolean): Float = horizontalPosition(offset)

    fun getOffsetForPosition(position: Offset): Int {
        if (lines.isEmpty()) return 0
        val lineIndex = getLineForVerticalPosition(position.y)
        val clusters = lineClusters[lineIndex]
        if (clusters.isEmpty()) return lineStarts[lineIndex]
        var bestOffset = lineStarts[lineIndex]
        var bestDistance = Float.POSITIVE_INFINITY
        var bestX = Float.NEGATIVE_INFINITY
        fun consider(offset: Int, boundaryX: Float) {
            val distance = abs(position.x - boundaryX)
            if (distance < bestDistance || (distance == bestDistance && boundaryX > bestX)) {
                bestDistance = distance
                bestOffset = offset
                bestX = boundaryX
            }
        }
        for (cluster in clusters) {
            val left = min(cluster.left, cluster.right)
            val right = max(cluster.left, cluster.right)
            val startX = if (cluster.rtl) right else left
            val endX = if (cluster.rtl) left else right
            consider(cluster.start, startX)
            consider(cluster.end, endX)
        }
        return bestOffset.coerceIn(0, sourceText.length)
    }

    fun getBoundingBox(offset: Int): Rect {
        if (lines.isEmpty()) return Rect.Zero
        val lineIndex = getLineForOffset(offset)
        val top = getLineTop(lineIndex)
        val bottom = getLineBottom(lineIndex)
        val clusters = lineClusters[lineIndex]
        val target = offset.coerceIn(lineStarts[lineIndex], lineVisibleEnds[lineIndex])
        val cluster = clusters.firstOrNull { target >= it.start && target < it.end }
        if (cluster != null) {
            val left = min(cluster.left, cluster.right)
            val right = max(cluster.left, cluster.right)
            return Rect(left, top, right, bottom)
        }
        val x = horizontalPosition(offset)
        return Rect(x, top, x, bottom)
    }

    fun getCursorRect(offset: Int): Rect {
        if (lines.isEmpty()) return Rect.Zero
        val lineIndex = getLineForOffset(offset)
        val x = horizontalPosition(offset)
        val top = getLineTop(lineIndex)
        val bottom = getLineBottom(lineIndex)
        return Rect(x, top, x + 1f, bottom)
    }

    fun getWordBoundary(offset: Int): TextRange = TextSegmentation.wordBoundary(sourceText, offset)

    fun getPathForRange(start: Int, end: Int): Path = getSelectionPath(start, end, Path())

    fun getSelectionPath(startOffset: Int, endOffset: Int, path: Path = Path()): Path {
        if (lines.isEmpty()) return path
        val from = minOf(startOffset, endOffset).coerceIn(0, sourceText.length)
        val to = maxOf(startOffset, endOffset).coerceIn(0, sourceText.length)
        if (from == to) return path
        for (lineIndex in lines.indices) {
            val lineStart = lineStarts[lineIndex]
            val visibleEnd = lineVisibleEnds[lineIndex]
            val lineHardEnd = lineEnds[lineIndex]
            if (to <= lineStart) break
            if (from >= lineHardEnd) continue
            val top = getLineTop(lineIndex)
            val bottom = getLineBottom(lineIndex)
            if (visibleEnd <= lineStart) {
                if (from <= lineStart && to > lineStart) {
                    val left = getLineLeft(lineIndex)
                    val right = max(left + 1f, getLineRight(lineIndex))
                    path.addRect(Rect(left, top, right, bottom))
                }
                continue
            }
            val selectionStart = max(from, lineStart)
            val selectionEnd = min(to, visibleEnd)
            if (selectionEnd <= selectionStart) {
                // A range that starts on a trailing hard line break still selects the line end.
                if (from < lineHardEnd && to > visibleEnd && selectionStart <= visibleEnd) {
                    val x = horizontalPosition(visibleEnd)
                    path.addRect(Rect(x, top, x + 1f, bottom))
                }
                continue
            }
            val clusters = lineClusters[lineIndex]
            if (clusters.isEmpty()) {
                path.addRect(Rect(getLineLeft(lineIndex), top, getLineRight(lineIndex), bottom))
                continue
            }
            val rects = ArrayList<Rect>()
            for (cluster in clusters) {
                val clusterStart = max(selectionStart, cluster.start)
                val clusterEnd = min(selectionEnd, cluster.end)
                if (clusterEnd <= clusterStart) continue
                val x1 = clusterPosition(cluster, clusterStart)
                val x2 = clusterPosition(cluster, clusterEnd)
                rects.add(Rect(min(x1, x2), top, max(x1, x2), bottom))
            }
            rects.sortBy { it.left }
            var merged: Rect? = null
            for (rect in rects) {
                val current = merged
                if (current == null) {
                    merged = rect
                } else if (rect.left <= current.right + 0.01f) {
                    merged = Rect(current.left, top, max(current.right, rect.right), bottom)
                } else {
                    path.addRect(current)
                    merged = rect
                }
            }
            merged?.let { path.addRect(it) }
        }
        return path
    }

    private fun lineBottom(index: Int): Float {
        val top = lines[index].top.toFloat()
        val nextTop = lines.getOrNull(index + 1)?.top
        return if (nextTop != null && nextTop > lines[index].top) {
            nextTop.toFloat()
        } else {
            top + max(1, layout.lineHeight).toFloat()
        }
    }

    private fun horizontalPosition(offset: Int): Float {
        if (lines.isEmpty()) return 0f
        val target = offset.coerceIn(0, sourceText.length)
        val lineIndex = getLineForOffset(target)
        val line = lines[lineIndex]
        val lineStart = lineStarts[lineIndex]
        val visibleEnd = lineVisibleEnds[lineIndex]
        val localTarget = target.coerceIn(lineStart, max(lineStart, visibleEnd))
        val rtlLine = lineRtl[lineIndex]
        val lineLeft = line.left.toFloat()
        val lineRight = lineLeft + line.width.toFloat()
        val clusters = lineClusters[lineIndex]
        if (clusters.isEmpty()) {
            return when {
                localTarget <= lineStart -> if (rtlLine) lineRight else lineLeft
                else -> if (rtlLine) lineLeft else lineRight
            }
        }
        var firstStart = Int.MAX_VALUE
        var lastEnd = Int.MIN_VALUE
        for (cluster in clusters) {
            firstStart = min(firstStart, cluster.start)
            lastEnd = max(lastEnd, cluster.end)
            if (localTarget >= cluster.start && localTarget <= cluster.end) {
                return clusterPosition(cluster, localTarget)
            }
        }
        if (localTarget <= firstStart) return if (rtlLine) lineRight else lineLeft
        if (localTarget >= lastEnd) return if (rtlLine) lineLeft else lineRight
        // The offset falls in a gap (trailing whitespace omitted from shaping): use the nearest boundary.
        var bestX = lineRight
        var bestDistance = Int.MAX_VALUE
        for (cluster in clusters) {
            val startDistance = abs(localTarget - cluster.start)
            if (startDistance < bestDistance) {
                bestDistance = startDistance
                bestX = clusterPosition(cluster, cluster.start)
            }
            val endDistance = abs(localTarget - cluster.end)
            if (endDistance < bestDistance) {
                bestDistance = endDistance
                bestX = clusterPosition(cluster, cluster.end)
            }
        }
        return bestX
    }

    private fun clusterPosition(cluster: TextCluster, offset: Int): Float {
        val left = min(cluster.left, cluster.right)
        val right = max(cluster.left, cluster.right)
        val leading = if (cluster.rtl) right else left
        val trailing = if (cluster.rtl) left else right
        val span = cluster.end - cluster.start
        if (span <= 0) return leading
        val fraction = ((offset - cluster.start).toFloat() / span).coerceIn(0f, 1f)
        return leading + (trailing - leading) * fraction
    }

    private fun resolveLineRtl(index: Int): Boolean {
        val clusters = lineClusters[index]
        if (clusters.isNotEmpty()) {
            val logical = clusters.minByOrNull { it.start }
            if (logical != null) return logical.rtl
            return layout.metadata?.isRtl == true
        }
        val line = lines[index]
        val start = lineStarts[index]
        val end = lineVisibleEnds[index]
        val content = if (end > start && end <= sourceText.length) sourceText.substring(start, end) else line.text
        var cursor = 0
        while (cursor < content.length) {
            val codePoint = TextSegmentation.codePointAt(content, cursor)
            if (TextSegmentation.isRtlCodePoint(codePoint)) return true
            if (TextSegmentation.isLtrLetter(codePoint)) return false
            cursor += TextSegmentation.codePointSize(codePoint)
        }
        return layout.metadata?.isRtl == true
    }

    private fun resolveEllipsized(index: Int): Boolean {
        if (layout.metadata?.ellipsizedLines?.contains(index) == true) return true
        val line = lines[index]
        val suffix = when {
            line.text.endsWith("…") -> 1
            line.text.endsWith("...") -> 3
            else -> return false
        }
        val visibleLength = (lineVisibleEnds[index] - lineStarts[index]).coerceAtLeast(0)
        // Synthetic ellipses make the display text longer than the visible source range.
        if (line.text.length > visibleLength) return true
        // Without engine source metadata a trailing ellipsis cannot be distinguished from source text.
        return !hasSourceMetadata && suffix > 0
    }

    private fun fallbackClusters(index: Int): List<TextCluster> {
        val line = lines[index]
        val lineStart = lineStarts[index]
        val visibleEnd = lineVisibleEnds[index]
        val sourceLength = (visibleEnd - lineStart).coerceAtLeast(0)
        val logical = if (sourceLength > 0 && lineStart + sourceLength <= sourceText.length) {
            sourceText.substring(lineStart, lineStart + sourceLength)
        } else {
            line.text
        }
        if (logical.isEmpty()) return emptyList()
        val boundaries = TextSegmentation.graphemeBoundaries(logical)
        val clusterCount = boundaries.size - 1
        if (clusterCount <= 0) return emptyList()
        val rtl = layout.metadata?.isRtl == true || run {
            var cursor = 0
            while (cursor < logical.length) {
                val codePoint = TextSegmentation.codePointAt(logical, cursor)
                if (TextSegmentation.isRtlCodePoint(codePoint)) return@run true
                if (TextSegmentation.isLtrLetter(codePoint)) return@run false
                cursor += TextSegmentation.codePointSize(codePoint)
            }
            false
        }
        val displayBoundaries = TextSegmentation.graphemeBoundaries(line.text)
        val displayCount = (displayBoundaries.size - 1).coerceAtLeast(clusterCount)
        val hasSyntheticSuffix = line.text.endsWith("…") || line.text.endsWith("...")
        val usableWidth = if (displayCount > clusterCount && hasSyntheticSuffix) {
            line.width.toFloat() * clusterCount / displayCount
        } else {
            line.width.toFloat()
        }
        val lineLeft = line.left.toFloat()
        val lineRight = lineLeft + usableWidth
        val result = ArrayList<TextCluster>(clusterCount)
        for (clusterIndex in 0 until clusterCount) {
            val startFraction = clusterIndex.toFloat() / clusterCount
            val endFraction = (clusterIndex + 1).toFloat() / clusterCount
            val x0 = if (rtl) lineRight - usableWidth * startFraction else lineLeft + usableWidth * startFraction
            val x1 = if (rtl) lineRight - usableWidth * endFraction else lineLeft + usableWidth * endFraction
            val absoluteStart = lineStart + boundaries[clusterIndex]
            val absoluteEnd = lineStart + boundaries[clusterIndex + 1]
            result.add(
                TextCluster(
                    start = absoluteStart,
                    end = absoluteEnd,
                    left = min(x0, x1),
                    right = max(x0, x1),
                    rtl = rtl,
                ),
            )
        }
        return result
    }

    private fun synthesizeSource(sourceLines: List<TextLine>): String {
        if (sourceLines.isEmpty()) return ""
        val hasOffsets = sourceLines.any { it.sourceStart >= 0 }
        if (!hasOffsets) return sourceLines.joinToString("\n") { it.text }
        var maximum = 0
        for (line in sourceLines) {
            if (line.sourceStart >= 0) {
                val end = if (line.sourceEnd >= line.sourceStart) {
                    max(line.sourceEnd, line.sourceStart + line.text.length)
                } else {
                    line.sourceStart + line.text.length
                }
                maximum = max(maximum, end)
            }
        }
        if (maximum <= 0) return sourceLines.joinToString("\n") { it.text }
        val buffer = CharArray(maximum) { ' ' }
        for (line in sourceLines) {
            if (line.sourceStart < 0) continue
            val start = line.sourceStart.coerceIn(0, maximum)
            for (offset in line.text.indices) {
                val target = start + offset
                if (target >= maximum) break
                buffer[target] = line.text[offset]
            }
        }
        return buffer.concatToString()
    }
}
