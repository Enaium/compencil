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

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.*
import kotlinx.browser.document
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.*
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Latin and CJK fallbacks used when a page does not provide its own faces. */
private const val DEFAULT_CANVAS_FONT_FAMILY =
    "system-ui, -apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, \"Noto Sans SC\", " +
        "\"Noto Sans CJK SC\", \"PingFang SC\", \"Microsoft YaHei\", sans-serif"

/** System-font shaping and glyph fallback for canvas-backed browser hosts. */
class CanvasTextEngine private constructor(
    private val context: CanvasRenderingContext2D,
    private val fontFamily: String,
) : TextEngine {
    private val canvas = context.canvas

    constructor(fontFamily: String = DEFAULT_CANVAS_FONT_FAMILY) :
        this(checkNotNull(newContext()) { "Canvas 2D font metrics are unavailable" }, fontFamily)

    companion object {
        private fun newContext() = (document.createElement("canvas") as HTMLCanvasElement)
            .getContext("2d") as? CanvasRenderingContext2D

        internal fun platformDefault(): TextEngine = newContext()?.let { CanvasTextEngine(it, DEFAULT_CANVAS_FONT_FAMILY) }
            ?: BitmapTextEngine
    }

    private fun configure(request: TextMeasureRequest) {
        val style = request.style
        val size = with(request.density) { style.fontSize.toPx().coerceAtLeast(1f) }
        val italic = if (style.fontStyle == FontStyle.Italic) "italic" else "normal"
        context.font = "$italic ${style.fontWeight.value} ${size}px ${fontStack(style.fontFamily)}"
        context.direction = if (request.layoutDirection.isRtl) CanvasDirection.RTL else CanvasDirection.LTR
        context.textAlign = CanvasTextAlign.LEFT
        setCanvasLetterSpacing(context, with(request.density) { style.letterSpacing.toPx() }.toDouble())
    }

    private fun fontStack(family: FontFamily?): String = when (family) {
        null, FontFamily.Default -> fontFamily
        FontFamily.SansSerif -> "sans-serif, $fontFamily"
        FontFamily.Serif -> "serif, $fontFamily"
        FontFamily.Monospace -> "monospace, $fontFamily"
        FontFamily.Cursive -> "cursive, $fontFamily"
        is FontFamily.Custom -> {
            val custom = family.fonts
                .map { it.identity }
                .filter { it.isNotBlank() && !it.startsWith("font-resource:") }
                .joinToString(", ") { "\"${it.replace("\"", "")}\"" }
            if (custom.isEmpty()) fontFamily else "$custom, $fontFamily"
        }
    }

    override fun measureAdvance(request: TextMeasureRequest): Float {
        configure(request)
        return context.measureText(request.text).width.toFloat()
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        val style = request.style
        val rtl = request.layoutDirection == LayoutDirection.Rtl
        configure(request)
        val metrics = context.measureText("Mg")
        val ascent = metrics.fontBoundingBoxAscent.takeIf { it.isFinite() } ?: metrics.actualBoundingBoxAscent
        val descent = metrics.fontBoundingBoxDescent.takeIf { it.isFinite() } ?: metrics.actualBoundingBoxDescent
        val lineHeight = if (style.lineHeight.isSpecified) with(request.density) { style.lineHeight.toPx().roundToInt() }
            else ceil(ascent + descent).toInt()
        val stride = lineHeight.coerceAtLeast(1)
        val widthLimit = request.maxWidth.coerceAtLeast(0)
        val lineLimit = minOf(style.maxLines.coerceAtLeast(1),
            if (request.maxHeight > 0) 1 + (request.maxHeight - 1) / stride else 0)
        data class Line(val text: String, val start: Int, val end: Int)
        val wrapped = ArrayList<Line>()
        var truncated = false
        var ellipsizedLine = -1
        fun width(text: String) = context.measureText(text).width
        fun fits(text: String) = width(text) <= widthLimit
        fun addLine(text: String, start: Int): Boolean {
            if (wrapped.size >= lineLimit) { truncated = true; return false }
            wrapped.add(Line(text, start, start + text.length))
            return true
        }
        val justify = HashSet<Int>()
        // Measure complete shaped runs and break only on grapheme boundaries.
        var sourceOffset = 0
        paragraph@ for (paragraph in request.text.lineSequence()) {
            val paragraphStart = sourceOffset
            sourceOffset += paragraph.length
            if (request.text.getOrNull(sourceOffset) == '\r') sourceOffset++
            if (request.text.getOrNull(sourceOffset) == '\n') sourceOffset++
            if (fits(paragraph)) {
                if (!addLine(paragraph, paragraphStart)) break
                continue
            }
            val ends = graphemeEnds(paragraph)
            var start = 0
            var pos = 0
            while (pos < ends.size) {
                if (wrapped.size >= lineLimit) { truncated = true; break@paragraph }
                var fit = pos
                var step = 1
                var upper: Int
                while (true) {
                    upper = fit + minOf(step, ends.size - fit)
                    if (!fits(paragraph.substring(start, ends[upper - 1]))) break
                    fit = upper
                    if (fit == ends.size) break
                    step = minOf(step, Int.MAX_VALUE / 2) * 2
                }
                while (upper - fit > 1) {
                    val middle = fit + (upper - fit) / 2
                    if (fits(paragraph.substring(start, ends[middle - 1]))) fit = middle else upper = middle
                }
                var cut = maxOf(pos + 1, fit)
                if (cut < ends.size) {
                    var word = cut
                    while (word > pos && !paragraph[ends[word - 1] - 1].isWhitespace()) word--
                    if (word > pos) cut = word
                    if (style.textAlign == TextAlign.Justify) justify.add(wrapped.size)
                }
                val end = ends[cut - 1]
                addLine(paragraph.substring(start, end), paragraphStart + start)
                pos = cut
                start = end
            }
        }
        if (truncated && style.overflow == TextOverflow.Ellipsis && wrapped.isNotEmpty()) {
            val line = wrapped.last()
            val ends = graphemeEnds(line.text)
            var count = ends.size
            while (count > 0 && !fits(line.text.substring(0, ends[count - 1]) + "…")) count--
            val kept = if (count == 0) 0 else ends[count - 1]
            wrapped[wrapped.lastIndex] = Line(line.text.substring(0, kept) + "…", line.start, line.start + kept)
            ellipsizedLine = wrapped.lastIndex
        }
        val advances = IntArray(wrapped.size) { ceil(width(wrapped[it].text)).toInt() }
        val longest = advances.maxOrNull() ?: 0
        val alignToConstraint = widthLimit < Int.MAX_VALUE && (style.textAlign != TextAlign.Start || rtl)
        val w = if (alignToConstraint) widthLimit else minOf(longest, widthLimit)
        val h = minOf(request.maxHeight.coerceAtLeast(0).toLong(), wrapped.size.toLong() * stride).toInt()
        val maskWidth = w.coerceAtLeast(1)
        val maskHeight = h.coerceAtLeast(1)
        if (canvas.width != maskWidth) canvas.width = maskWidth
        if (canvas.height != maskHeight) canvas.height = maskHeight
        // Setting the backing size resets the drawing state even though the JS context is the same object.
        configure(request)
        context.clearRect(0.0, 0.0, maskWidth.toDouble(), maskHeight.toDouble())
        val baseline = ((stride - ascent - descent) / 2 + ascent).roundToInt()
        val lines = wrapped.mapIndexed { index, line ->
            val text = line.text
            val spaces = if (index in justify && !(truncated && index == wrapped.lastIndex)) text.count { it == ' ' } else 0
            val lineWidth = if (spaces > 0) w else advances[index]
            val slack = (w - lineWidth).coerceAtLeast(0)
            val left = when (style.textAlign) {
                TextAlign.Center -> slack / 2
                TextAlign.End -> if (rtl) 0 else slack
                TextAlign.Start, TextAlign.Justify -> if (rtl) slack else 0
            }
            val top = index * stride
            if (spaces > 0) setCanvasWordSpacing(context, (w - width(text)).coerceAtLeast(0.0) / spaces)
            context.fillText(text, left.toDouble(), (top + baseline).toDouble())
            if (spaces > 0) setCanvasWordSpacing(context, 0.0)
            TextLine(text, left, top, top + baseline, lineWidth, line.start, line.end)
        }
        val rgba = Uint8Array(context.getImageData(0.0, 0.0, maskWidth.toDouble(), maskHeight.toDouble()).data.buffer)
        val pixels = IntArray(maskWidth * maskHeight)
        var colorPixels: IntArray? = null
        for (index in pixels.indices) {
            val offset = index * 4
            val red = rgba[offset].toInt() and 0xFF
            val green = rgba[offset + 1].toInt() and 0xFF
            val blue = rgba[offset + 2].toInt() and 0xFF
            val alpha = rgba[offset + 3].toInt() and 0xFF
            if (alpha == 0) continue
            val maximum = maxOf(red, green, blue)
            val minimum = minOf(red, green, blue)
            if (maximum - minimum > 6) {
                val colors = colorPixels ?: IntArray(pixels.size).also { colorPixels = it }
                colors[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
            } else {
                pixels[index] = (alpha shl 24) or 0xFFFFFF
            }
        }
        return TextLayout(
            w,
            h,
            lines,
            ImageBitmap(maskWidth, maskHeight, pixels),
            stride,
            style.decoration,
            longest,
            colorPixels?.let { ImageBitmap(maskWidth, maskHeight, it) },
            metadata = TextLayoutMetadata(
                sourceText = request.text,
                style = style,
                maxWidth = request.maxWidth,
                maxHeight = request.maxHeight,
                isRtl = rtl,
                ellipsizedLines = if (ellipsizedLine >= 0) setOf(ellipsizedLine) else emptySet(),
                didOverflowWidth = widthLimit in 1 until Int.MAX_VALUE && longest > widthLimit,
                didOverflowHeight = truncated || (request.maxHeight in 1 until Int.MAX_VALUE && wrapped.size * stride > request.maxHeight),
            ),
        )
    }
}

private external interface BrowserSegments : JsAny {
    fun containing(index: Int): BrowserSegment
}

private external interface BrowserSegment : JsAny {
    val segment: String
}

private external interface BrowserSegmenter : JsAny {
    fun segment(text: String): BrowserSegments
}

private fun newSegmenter(): BrowserSegmenter? = js("typeof Intl.Segmenter === 'function' ? new Intl.Segmenter(undefined, {granularity:'grapheme'}) : null")

private val segmenter = newSegmenter()

private fun setCanvasLetterSpacing(context: CanvasRenderingContext2D, pixels: Double): Unit = js("context.letterSpacing = pixels + 'px'")

private fun setCanvasWordSpacing(context: CanvasRenderingContext2D, pixels: Double): Unit = js("context.wordSpacing = pixels + 'px'")

private fun graphemeEnds(text: String): List<Int> {
    val result = ArrayList<Int>()
    val segments = segmenter?.segment(text)
    var index = 0
    while (index < text.length) {
        index += if (segments != null) segments.containing(index).segment.length
            else {
                val boundary = TextSegmentation.nextGraphemeBoundary(text, index)
                (boundary - index).coerceAtLeast(1)
            }
        result.add(index)
    }
    return result
}
