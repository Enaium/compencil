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

import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutMetadata
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextSegmentation
import cn.enaium.thorvg.ThorVG
import cn.enaium.thorvg.TvgCanvas
import cn.enaium.thorvg.TvgColor
import cn.enaium.thorvg.TvgException
import cn.enaium.thorvg.TvgPaint
import cn.enaium.thorvg.TvgPixelBuffer
import cn.enaium.thorvg.TvgRect
import cn.enaium.thorvg.TvgResult
import cn.enaium.thorvg.TvgScene
import cn.enaium.thorvg.TvgText
import cn.enaium.thorvg.require
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

/** Rasterizes a supplied SFNT face. Script shaping and glyph coverage are those of the ThorVG loader. */
class ThorVgTextEngine(
    fontData: ByteArray,
    fontName: String = "compencil-default",
    threads: Int = 0,
) : TextEngine, AutoCloseable {
    // ThorVG caches memory fonts globally by name. Independent instances can have different bytes.
    private val registration = "${Uuid.random()}-$fontName"
    private var closed = false
    private val loadedFonts = HashSet<String>()
    private var loadedGeneration: Long = -1L

    init {
        require(fontData.isNotEmpty()) { "fontData must not be empty" }
        ThorVG.init(threads).require("ThorVG.init")
        try {
            ThorVG.loadFontData(registration, fontData, "ttf").require("ThorVG.loadFontData")
        } catch (error: Throwable) {
            ThorVG.term()
            throw error
        }
    }

    override fun measureAdvance(request: TextMeasureRequest): Float = withFont(request) { font ->
        font.advance(request.text.substringBefore('\n').substringBefore('\r'))
    }

    override fun layout(request: TextMeasureRequest): TextLayout = withFont(request) { font ->
        val style = request.style
        val metrics = font.probe.metrics
        val height = if (style.lineHeight.isSpecified) with(request.density) { style.lineHeight.toPx() } else metrics.advance
        val lineHeight = height.roundToInt().coerceAtLeast(1)
        val baseline = (metrics.ascent + (lineHeight - metrics.advance) / 2f).roundToInt()
        val maxWidth = request.maxWidth.coerceAtLeast(0)
        val maxHeight = request.maxHeight.coerceAtLeast(0)
        val limit = if (maxHeight == 0) 0 else minOf(style.maxLines, (maxHeight / lineHeight).coerceAtLeast(1))
        val runs = font.wrap(request.text, maxWidth, limit, style.overflow)
        val maxAdvance = runs.maxOfOrNull { it.width } ?: 0
        val rtl = request.layoutDirection == LayoutDirection.Rtl
        val alignRight = when (style.textAlign) {
            TextAlign.Start, TextAlign.Justify -> rtl
            TextAlign.End -> !rtl
            TextAlign.Center -> false
        }
        val center = style.textAlign == TextAlign.Center
        val useAlignmentBox = rtl || style.textAlign != TextAlign.Start
        val width = if (useAlignmentBox && maxWidth != Int.MAX_VALUE) maxWidth else minOf(maxAdvance, maxWidth)
        val lines = ArrayList<TextLine>(runs.size)
        val scene = TvgScene()
        // Keep our own reference while the canvas owns its reference, including during teardown.
        scene.ref()
        try {
            for ((i, run) in runs.withIndex()) {
                val space = (width - run.width).coerceAtLeast(0)
                val left = when {
                    center -> space / 2
                    alignRight -> space
                    else -> 0
                }
                val top = i * lineHeight
                lines.add(TextLine(run.text, left, top, top + baseline, run.width, run.start, run.end))
                font.addLine(scene, run.text, left.toFloat(), top + baseline - metrics.ascent)
            }
            val ink = scene.inkBounds()
            val dx = ceil(-(ink?.x ?: 0f)).toInt().coerceAtLeast(0)
            val dy = ceil(-(ink?.y ?: 0f)).toInt().coerceAtLeast(0)
            val naturalWidth = maxOf(width.toDouble(), ink?.let { (it.x + it.width).toDouble() } ?: 0.0)
            val naturalHeight = maxOf(runs.size.toDouble() * lineHeight, ink?.let { (it.y + it.height).toDouble() } ?: 0.0)
            val measuredWidth = ceil(naturalWidth + dx).toInt().coerceIn(0, maxWidth)
            val measuredHeight = ceil(naturalHeight + dy).toInt().coerceIn(0, maxHeight)
            if (dx != 0 || dy != 0) {
                scene.translate(dx.toFloat(), dy.toFloat()).require("scene.translate")
                for (i in lines.indices) {
                    val line = lines[i]
                    lines[i] = line.copy(left = line.left + dx, top = line.top + dy, baseline = line.baseline + dy)
                }
            }
            val mask = if (ink == null || measuredWidth == 0 || measuredHeight == 0) {
                ImageBitmap.transparent(1, 1)
            } else {
                require(measuredWidth.toLong() * measuredHeight <= Int.MAX_VALUE / Int.SIZE_BYTES) {
                    "Text coverage mask exceeds ThorVG's byte-buffer limit: ${measuredWidth}x$measuredHeight"
                }
                TvgPixelBuffer(measuredWidth, measuredHeight).use { buffer ->
                    TvgCanvas.sw().use { canvas ->
                        canvas.setTarget(buffer).require("canvas.setTarget")
                        canvas.add(scene).require("canvas.add")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                        ImageBitmap(measuredWidth, measuredHeight, buffer.readPixels())
                    }
                }
            }
            TextLayout(
                measuredWidth,
                measuredHeight,
                lines,
                mask,
                lineHeight,
                style.decoration,
                maxAdvance,
                metadata = TextLayoutMetadata(
                    sourceText = request.text,
                    style = style,
                    maxWidth = request.maxWidth,
                    maxHeight = request.maxHeight,
                    isRtl = rtl,
                    ellipsizedLines = runs.mapIndexedNotNull { index, run -> if (run.ellipsized) index else null }.toSet(),
                    didOverflowWidth = request.maxWidth in 1 until Int.MAX_VALUE && maxAdvance > request.maxWidth,
                ),
            )
        } finally {
            scene.unref()
        }
    }

    private fun registrationFor(style: cn.enaium.compencil.graphics.text.TextStyle): String {
        val generation = ThorVgFontRegistry.generation
        if (loadedGeneration != generation) {
            loadedGeneration = generation
            loadedFonts.clear()
        }
        val candidates = ThorVgFontRegistry.candidates(style.fontFamily, style.fontWeight, style.fontStyle)
        var fallback: String? = null
        for (candidate in candidates) {
            val bytes = candidate.data ?: candidate.face?.data
            if (bytes != null && bytes.isNotEmpty()) {
                val key = buildString {
                    append(registration)
                    append("-g").append(generation)
                    append('-').append(candidate.name)
                    append('-').append(candidate.weight.value)
                    append('-').append(candidate.style.name)
                    append('-').append(bytes.contentHashCode())
                }
                if (key !in loadedFonts) {
                    val loaded = try {
                        ThorVG.loadFontData(key, bytes, "ttf", copy = true).isSuccess
                    } catch (_: Throwable) {
                        false
                    }
                    if (!loaded) continue
                    loadedFonts.add(key)
                }
                return key
            }
            val name = candidate.face?.name ?: candidate.name
            if (fallback == null) fallback = name
        }
        return fallback ?: registration
    }

    private inline fun <T> withFont(request: TextMeasureRequest, block: (FontRun) -> T): T {
        check(!closed) { "text engine is closed" }
        val selected = registrationFor(request.style)
        return TvgText().use { probe -> block(FontRun(selected, registration, request, probe)) }
    }

    override fun close() {
        if (closed) return
        closed = true
        // The path-based unload API does not address memory registrations. The last term releases them.
        ThorVG.term().require("ThorVG.term")
    }
}

private data class Run(val text: String, val start: Int, val end: Int, val width: Int, val ellipsized: Boolean = false)

private class FontRun(
    private val name: String,
    private val fallbackName: String,
    request: TextMeasureRequest,
    val probe: TvgText,
) {
    private val fontPx = with(request.density) { request.style.fontSize.toPx() }.coerceAtLeast(1f)
    private val spacing = with(request.density) { request.style.letterSpacing.toPx() }
    private val italic = request.style.fontStyle == FontStyle.Italic && request.style.fontSynthesis.allowsStyle
    private val bold = request.style.fontWeight.isBold && request.style.fontSynthesis.allowsWeight
    private val white = TvgColor(255, 255, 255)

    init { configure(probe) }

    private fun configure(text: TvgText) {
        val selected = text.setFont(name)
        if (!selected.isSuccess) {
            text.setFont(fallbackName).require("text.setFont")
        }
        // ThorVG accepts points at 96 dpi. The UI supplies device pixels.
        text.setSize(fontPx * (72f / 96f)).require("text.setSize")
    }

    fun advance(text: String): Float {
        if (text.isEmpty()) return 0f
        val native = nativeAdvance(text)
        if (spacing == 0f) return native
        var count = 0
        var i = 0
        while (i < text.length) {
            i = text.nextScalar(i)
            count++
        }
        return (native + (count - 1) * spacing).coerceAtLeast(0f)
    }

    private fun nativeAdvance(value: String): Float {
        if (value.isEmpty()) return 0f
        val text = if ('\u0000' in value) value.replace("\u0000", "") else value
        if (text.isEmpty()) return 0f
        probe.setAlign(0f, 0f).require("text.setAlign")
        probe.text = text
        val left = probe.inkBounds()
        if (left != null) {
            // In an unbounded layout the end anchor translates the identical outlines by the
            // full pen advance, including kerning and invisible trailing spaces.
            probe.setAlign(1f, 0f).require("text.setAlign")
            probe.text = text
            return (left.x - probe.bounds.x).coerceAtLeast(0f)
        }
        var width = 0f
        var i = 0
        while (i < text.length) {
            val end = text.nextScalar(i)
            try {
                width += probe.glyphMetrics(text.substring(i, end)).advance
            } catch (e: TvgException) {
                if (e.result != TvgResult.INSUFFICIENT_CONDITION) throw e
            }
            i = end
        }
        return width
    }

    fun wrap(source: String, width: Int, limit: Int, overflow: TextOverflow): List<Run> {
        if (limit <= 0) return emptyList()
        if (width == 0) return listOf(Run("", 0, 0, 0))
        val lines = ArrayList<Run>()
        var start = 0
        var paragraphEnd = source.indexOfAny(charArrayOf('\r', '\n')).let { if (it < 0) source.length else it }
        while (lines.size < limit) {
            var end = fittingEnd(source, start, paragraphEnd, width)
            if (end < paragraphEnd) {
                if (end == start) end = source.nextScalar(start)
                else {
                    var word = end
                    while (word > start && !source[word - 1].isWhitespace()) word--
                    if (word > start) end = word
                }
            }
            var text = source.substring(start, end)
            val more = end < source.length
            val last = lines.size + 1 == limit
            val ellipsized = overflow == TextOverflow.Ellipsis && last && (more || advance(text) > width)
            if (ellipsized) {
                val suffix = if (advance("…") <= width) "…" else ""
                end = if (suffix.isEmpty()) start else fittingEnd(source, start, paragraphEnd, width, suffix)
                text = source.substring(start, end) + suffix
            }
            lines.add(Run(text, start, end, advance(text).roundToInt(), ellipsized))
            if (last || end == source.length) break
            if (end == paragraphEnd) {
                start = end + if (source[end] == '\r' && source.getOrNull(end + 1) == '\n') 2 else 1
                paragraphEnd = source.indexOfAny(charArrayOf('\r', '\n'), start).let { if (it < 0) source.length else it }
            } else start = end
        }
        return lines
    }

    /** Exponential probing limits work to the visible prefix of long, narrowly wrapped paragraphs. */
    private fun fittingEnd(source: String, start: Int, end: Int, width: Int, suffix: String = ""): Int {
        if (width == Int.MAX_VALUE || start == end) return end
        fun fits(i: Int) = advance(source.substring(start, i) + suffix) <= width
        fun align(index: Int): Int {
            if (index >= end) return end
            val clusterStart = TextSegmentation.previousGraphemeBoundary(source, index)
            if (clusterStart != index) {
                return TextSegmentation.nextGraphemeBoundary(source, clusterStart).coerceAtMost(end)
            }
            return index
        }
        var low = start
        var high = minOf(start.toLong() + 16, end.toLong()).toInt()
        while (true) {
            high = align(high)
            if (!fits(high)) break
            if (high == end) return high
            low = high
            high = minOf(end.toLong(), high + (high.toLong() - start)).toInt()
        }
        while (source.nextScalar(low) < high) {
            val mid = align(low + (high - low) / 2)
            if (mid <= low) break
            if (fits(mid)) low = mid else high = mid
        }
        return low
    }

    fun addLine(scene: TvgScene, text: String, x: Float, y: Float) {
        if (text.isEmpty()) return
        if (spacing == 0f) {
            addPaint(scene, text, x, y)
            return
        }
        // Native spacing scales advances. Apply the requested additive spacing between scalars.
        var pen = x
        var previous = ""
        var previousWidth = 0f
        var i = 0
        while (i < text.length) {
            val end = text.nextScalar(i)
            val glyph = text.substring(i, end)
            val width = nativeAdvance(glyph)
            if (i != 0) pen += spacing + nativeAdvance(previous + glyph) - previousWidth - width
            addPaint(scene, glyph, pen, y)
            pen += width
            previous = glyph
            previousWidth = width
            i = end
        }
    }

    private fun addPaint(scene: TvgScene, run: String, x: Float, y: Float) {
        TvgText().use { text ->
            configure(text)
            text.text = if ('\u0000' in run) run.replace("\u0000", "") else run
            text.setColor(white).require("text.setColor")
            if (italic) text.setItalicShear(0.22f).require("text.setItalicShear")
            if (bold) text.setOutline(maxOf(0.4f, fontPx * 0.025f), white).require("text.setOutline")
            text.translate(x, y).require("text.translate")
            scene.add(text).require("scene.add")
        }
    }
}

private fun String.nextScalar(i: Int): Int = TextSegmentation.nextGraphemeBoundary(this, i)

private fun TvgPaint.inkBounds(): TvgRect? = try {
    bounds.takeIf { it.width > 0 && it.height > 0 }
} catch (e: TvgException) {
    if (e.result != TvgResult.INSUFFICIENT_CONDITION) throw e
    null
}

