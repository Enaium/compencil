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

package cn.enaium.compencil.platform.sdl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.os.LocaleList
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextCluster
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutMetadata
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextSegmentation
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android's native text backend. Typeface performs system font matching and
 * CJK fallback, TextPaint applies the requested style, and StaticLayout owns
 * line breaking, bidi and ellipsis. The laid-out frame is rasterized into the
 * alpha text mask plus a separate RGBA color mask for color emoji.
 */
class AndroidTextEngine : TextEngine, AutoCloseable {

    private val cache = java.util.LinkedHashMap<TextMeasureRequest, TextLayout>(256, 0.75f, true)
    private var cachedPixels = 0L
    private val advanceCache = java.util.LinkedHashMap<TextMeasureRequest, Float>(128, 0.75f, true)
    private val paints = HashMap<PaintKey, TextPaint>()
    private val typefaces = HashMap<TypefaceKey, Typeface>()
    private val scratch = ScratchBitmap(Bitmap.Config.ARGB_8888)
    private val emojiScratch = ScratchBitmap(Bitmap.Config.ARGB_8888)
    private val rasterScratch = ThreadLocal.withInitial {
        ScratchBitmap(Bitmap.Config.ALPHA_8).also { workerScratch.add(it) }
    }
    private val workerScratch = java.util.concurrent.ConcurrentLinkedQueue<ScratchBitmap>()

    override fun measureAdvance(request: TextMeasureRequest): Float {
        if (request.text.isEmpty()) return 0f
        advanceCache[request]?.let { return it }
        val paint = paintFor(request)
        val result = paint.measureText(request.text.substringBefore('\n').substringBefore('\r'))
        if (advanceCache.size >= 1024) {
            advanceCache.keys.firstOrNull()?.let(advanceCache::remove)
        }
        advanceCache[request] = result
        return result
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        cache[request]?.let { return it }
        val result = layoutUncached(request)
        val pixels = result.width.toLong() * result.height
        cache[request] = result
        cachedPixels += pixels
        while (cache.size > 1024 || cachedPixels > 16_000_000L) {
            val eldest = cache.keys.firstOrNull() ?: break
            val removed = cache.remove(eldest) ?: break
            cachedPixels -= removed.width.toLong() * removed.height
        }
        return result
    }

    override fun close() {
        cache.clear()
        advanceCache.clear()
        paints.clear()
        typefaces.clear()
        scratch.close()
        emojiScratch.close()
        // Worker-thread scratch buffers may still be used by warm-up tasks that
        // already captured a layout. Let them be collected with their threads
        // instead of recycling bitmaps underneath an in-flight rasterization.
        workerScratch.clear()
    }

    private fun paintFor(request: TextMeasureRequest): TextPaint {
        val style = request.style
        val density = request.density
        val fontPx = with(density) { style.fontSize.toPx() }.coerceAtLeast(1f)
        val italic = style.fontStyle == FontStyle.Italic
        val weight = style.fontWeight.value
        val letterSpacingPx = with(density) { style.letterSpacing.toPx() }
        val family = familyName(style.fontFamily)
        val key = PaintKey(fontPx, weight, italic, letterSpacingPx, family)
        paints[key]?.let { return it }
        val typefaceKey = TypefaceKey(family, weight, italic)
        val typeface = typefaces.getOrPut(typefaceKey) {
            val base = if (family != null) {
                try {
                    Typeface.create(family, Typeface.NORMAL)
                } catch (_: RuntimeException) {
                    Typeface.DEFAULT
                }
            } else {
                Typeface.DEFAULT
            }
            if (Build.VERSION.SDK_INT >= 28) {
                Typeface.create(base, weight, italic)
            } else {
                val androidStyle = (if (weight >= 600) Typeface.BOLD else Typeface.NORMAL) or
                    (if (italic) Typeface.ITALIC else Typeface.NORMAL)
                Typeface.create(base, androidStyle)
            }
        }
        val created = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontPx
            this.typeface = typeface
            isSubpixelText = false
            textLocales = LocaleList.getDefault()
            letterSpacing = if (fontPx > 0f) letterSpacingPx / fontPx else 0f
        }
        paints[key] = created
        return created
    }

    private fun familyName(family: FontFamily?): String? = when (family) {
        null, FontFamily.Default -> null
        FontFamily.SansSerif -> "sans-serif"
        FontFamily.Serif -> "serif"
        FontFamily.Monospace -> "monospace"
        FontFamily.Cursive -> "cursive"
        is FontFamily.Custom -> family.fonts.firstOrNull { !it.identity.startsWith("font-resource:") }?.identity
    }

    private fun layoutUncached(request: TextMeasureRequest): TextLayout {
        val style = request.style
        val density = request.density
        val text = request.text
        val paint = paintFor(request)
        val fontPx = paint.textSize
        val metrics = paint.fontMetrics
        val naturalLineHeight = max(1f, metrics.descent - metrics.ascent)
        val requestedLineHeight = if (style.lineHeight.isSpecified) {
            with(density) { style.lineHeight.toPx() }
        } else {
            naturalLineHeight
        }
        val lineHeight = max(1, requestedLineHeight.roundToInt())
        val lineSpacingExtra = requestedLineHeight - naturalLineHeight
        val lineVerticalOffset = if (lineSpacingExtra > 0f) {
            (lineSpacingExtra * 0.5f).roundToInt()
        } else {
            0
        }

        val constrainedWidth = request.maxWidth in 1 until 1_000_000
        val measuredWidth = if (constrainedWidth) {
            request.maxWidth
        } else {
            // Unconstrained labels should wrap their intrinsic content instead
            // of allocating a frame as wide as Int.MAX_VALUE.
            val intrinsic = text.split('\n', '\r').maxOfOrNull { paint.measureText(it) } ?: 0f
            max(1, ceil(intrinsic).toInt() + 2)
        }
        val width = max(1, measuredWidth)

        val maxByHeight = if (request.maxHeight > 0) {
            max(1, request.maxHeight / lineHeight)
        } else {
            Int.MAX_VALUE
        }
        val maxLines = minOf(style.maxLines.coerceAtLeast(1), maxByHeight)
        val ellipsize = style.overflow == TextOverflow.Ellipsis
        val alignment = when (style.textAlign) {
            TextAlign.Start -> Layout.Alignment.ALIGN_NORMAL
            TextAlign.End -> Layout.Alignment.ALIGN_OPPOSITE
            TextAlign.Center -> Layout.Alignment.ALIGN_CENTER
            TextAlign.Justify -> Layout.Alignment.ALIGN_NORMAL
        }
        val drawPaint = TextPaint(paint).apply { color = android.graphics.Color.WHITE }
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, drawPaint, width)
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(lineSpacingExtra, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(if (ellipsize) TextUtils.TruncateAt.END else null)
            .setTextDirection(
                if (request.layoutDirection.isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR,
            )
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL)
        if (style.textAlign == TextAlign.Justify && Build.VERSION.SDK_INT >= 26) {
            builder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
        }
        val layout = builder.build()
        val lineCount = layout.lineCount
        val textLines = ArrayList<TextLine>(lineCount)
        val lineClusters = ArrayList<List<TextCluster>>(lineCount)
        val ellipsizedLines = HashSet<Int>()
        var measuredMaxLine = 0
        for (i in 0 until lineCount) {
            val lineStart = layout.getLineStart(i)
            val lineEnd = layout.getLineEnd(i)
            var displayEnd = lineEnd
            while (displayEnd > lineStart &&
                (text[displayEnd - 1] == '\n' || text[displayEnd - 1] == '\r')
            ) {
                displayEnd--
            }
            val ellipsisStart = layout.getEllipsisStart(i)
            val visibleEnd = if (layout.getEllipsisCount(i) > 0 && ellipsisStart >= 0) {
                (lineStart + ellipsisStart).coerceIn(lineStart, displayEnd)
            } else {
                displayEnd
            }
            val display = if (visibleEnd < displayEnd) {
                text.substring(lineStart, visibleEnd) + "…"
            } else {
                text.substring(lineStart, displayEnd)
            }
            val top = layout.getLineTop(i)
            val baseline = layout.getLineBaseline(i) + lineVerticalOffset
            val left = layout.getLineLeft(i).roundToInt()
            val lineWidth = max(0, ceil(layout.getLineWidth(i).toDouble()).toInt())
            measuredMaxLine = max(measuredMaxLine, lineWidth)
            textLines.add(
                TextLine(
                    text = display,
                    left = left,
                    top = top,
                    baseline = baseline,
                    width = lineWidth,
                    sourceStart = lineStart,
                    sourceEnd = visibleEnd,
                ),
            )
            if (layout.getEllipsisCount(i) > 0) ellipsizedLines.add(i)
            lineClusters.add(buildClusters(layout, i, text, lineStart, visibleEnd))
        }

        val alignToConstraint = constrainedWidth && (
            style.textAlign != TextAlign.Start || request.layoutDirection.isRtl
        )
        val layoutWidth = if (alignToConstraint) {
            width
        } else {
            max(1, minOf(measuredMaxLine, width))
        }
        val resolvedLineHeight = if (style.lineHeight.isSpecified) lineHeight else {
            if (lineCount > 0) max(1, layout.getLineBottom(0) - layout.getLineTop(0)) else lineHeight
        }
        // StaticLayout omits the trailing line-spacing adjustment from its own
        // height, so an explicit lineHeight larger than the font metrics would
        // shrink the raster frame. Reserve a full line-height band per line and
        // also cover any ink pushed down by the centering translation.
        val contentHeight = max(
            max(1, lineCount) * resolvedLineHeight,
            layout.height + lineVerticalOffset,
        ).coerceAtLeast(1)
        val layoutHeight = if (request.maxHeight in 1 until Int.MAX_VALUE) {
            minOf(contentHeight, request.maxHeight).coerceAtLeast(1)
        } else {
            contentHeight
        }
        if (containsEmoji(text)) {
            val pixelCount = layoutWidth * layoutHeight
            val textPixels = IntArray(pixelCount)
            scratch.ensure(layoutWidth, layoutHeight)
            scratch.clear(layoutWidth, layoutHeight)
            drawPaint.color = android.graphics.Color.WHITE
            drawCenteredLayout(layout, scratch.canvas, lineVerticalOffset)
            scratch.bitmap.getPixels(textPixels, 0, layoutWidth, 0, 0, layoutWidth, layoutHeight)
            // A second pass with a sentinel fill separates regular glyphs
            // (which change color) from color emoji (which keep their own).
            val sentinelPixels = IntArray(pixelCount)
            emojiScratch.ensure(layoutWidth, layoutHeight)
            emojiScratch.clear(layoutWidth, layoutHeight)
            drawPaint.color = SENTINEL_COLOR
            drawCenteredLayout(layout, emojiScratch.canvas, lineVerticalOffset)
            emojiScratch.bitmap.getPixels(sentinelPixels, 0, layoutWidth, 0, 0, layoutWidth, layoutHeight)
            var colorPixels: IntArray? = null
            for (index in textPixels.indices) {
                val textPixel = textPixels[index]
                val sentinel = sentinelPixels[index]
                val alpha = max(textPixel ushr 24, sentinel ushr 24)
                if (alpha == 0) {
                    textPixels[index] = 0
                    continue
                }
                if (colorsDiffer(textPixel, sentinel)) {
                    textPixels[index] = (alpha shl 24) or 0x00FFFFFF
                } else {
                    textPixels[index] = 0
                    val color = colorPixels ?: IntArray(pixelCount).also { colorPixels = it }
                    color[index] = (alpha shl 24) or (textPixel and 0x00FFFFFF)
                }
            }
            return TextLayout(
                width = layoutWidth,
                height = layoutHeight,
                lines = textLines,
                mask = ImageBitmap(layoutWidth, layoutHeight, textPixels),
                lineHeight = resolvedLineHeight,
                decoration = style.decoration,
                maxLineWidth = measuredMaxLine,
                colorMask = colorPixels?.let { ImageBitmap(layoutWidth, layoutHeight, it) },
                metadata = TextLayoutMetadata(
                    sourceText = text,
                    style = style,
                    maxWidth = request.maxWidth,
                    maxHeight = request.maxHeight,
                    isRtl = request.layoutDirection.isRtl,
                    ellipsizedLines = ellipsizedLines,
                    lineClusters = lineClusters,
                    didOverflowWidth = request.maxWidth in 1 until Int.MAX_VALUE && measuredMaxLine > request.maxWidth,
                    didOverflowHeight = ellipsizedLines.isNotEmpty() ||
                        (request.maxHeight in 1 until Int.MAX_VALUE && layout.height > request.maxHeight),
                ),
            )
        }
        // Rasterize the alpha mask on first draw. The mask starts warming on a
        // worker as soon as layout returns while the UI finishes the frame, and
        // the renderer waits for all remaining masks in parallel.
        val rasterState = java.util.concurrent.atomic.AtomicReference<ImageBitmap?>()
        val result = TextLayout.lazy(
            width = layoutWidth,
            height = layoutHeight,
            lines = textLines,
            lineHeight = resolvedLineHeight,
            decoration = style.decoration,
            maxLineWidth = measuredMaxLine,
            mask = {
                rasterState.get() ?: synchronized(rasterState) {
                    rasterState.get() ?: run {
                        val pixels = IntArray(layoutWidth * layoutHeight)
                        val scratchBitmap = rasterScratch.get()
                        scratchBitmap.ensure(layoutWidth, layoutHeight)
                        scratchBitmap.clear(layoutWidth, layoutHeight)
                        drawCenteredLayout(layout, scratchBitmap.canvas, lineVerticalOffset)
                        scratchBitmap.readAlpha(pixels, layoutWidth, layoutHeight)
                        ImageBitmap(layoutWidth, layoutHeight, pixels).also(rasterState::set)
                    }
                }
            },
            metadata = TextLayoutMetadata(
                sourceText = text,
                style = style,
                maxWidth = request.maxWidth,
                maxHeight = request.maxHeight,
                isRtl = request.layoutDirection.isRtl,
                ellipsizedLines = ellipsizedLines,
                lineClusters = lineClusters,
                didOverflowWidth = request.maxWidth in 1 until Int.MAX_VALUE && measuredMaxLine > request.maxWidth,
                didOverflowHeight = ellipsizedLines.isNotEmpty() ||
                    (request.maxHeight in 1 until Int.MAX_VALUE && layout.height > request.maxHeight),
            ),
        )
        enqueueTextMaskWarmup(result)
        return result
    }

    private fun drawCenteredLayout(
        layout: StaticLayout,
        canvas: android.graphics.Canvas,
        verticalOffset: Int,
    ) {
        if (verticalOffset == 0) {
            layout.draw(canvas)
            return
        }
        canvas.save()
        canvas.translate(0f, verticalOffset.toFloat())
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildClusters(
        layout: StaticLayout,
        lineIndex: Int,
        text: String,
        lineStart: Int,
        visibleEnd: Int,
    ): List<TextCluster> {
        if (visibleEnd <= lineStart) return emptyList()
        val boundaries = TextSegmentation.graphemeBoundaries(text, lineStart, visibleEnd)
        if (boundaries.size < 2) return emptyList()
        val rtlParagraph = layout.getParagraphDirection(lineIndex) == Layout.DIR_RIGHT_TO_LEFT
        val result = ArrayList<TextCluster>(boundaries.size - 1)
        for (index in 0 until boundaries.size - 1) {
            val start = boundaries[index]
            val end = boundaries[index + 1]
            val x1 = layout.getPrimaryHorizontal(start)
            val x2 = layout.getPrimaryHorizontal(end)
            result.add(
                TextCluster(
                    start = start,
                    end = end,
                    left = minOf(x1, x2),
                    right = maxOf(x1, x2),
                    rtl = when {
                        x1 > x2 -> true
                        x1 < x2 -> false
                        else -> rtlParagraph
                    },
                ),
            )
        }
        return result
    }
}

private const val SENTINEL_COLOR: Int = 0xFF00FF00.toInt()

private fun colorsDiffer(first: Int, second: Int): Boolean {
    val red = kotlin.math.abs(((first ushr 16) and 0xFF) - ((second ushr 16) and 0xFF))
    val green = kotlin.math.abs(((first ushr 8) and 0xFF) - ((second ushr 8) and 0xFF))
    val blue = kotlin.math.abs((first and 0xFF) - (second and 0xFF))
    return red + green + blue > 24
}

private data class PaintKey(
    val fontPx: Float,
    val weight: Int,
    val italic: Boolean,
    val letterSpacingPx: Float,
    val family: String?,
)

private data class TypefaceKey(
    val family: String?,
    val weight: Int,
    val italic: Boolean,
)

private class ScratchBitmap(private val config: Bitmap.Config) : AutoCloseable {
    private var scratch: Bitmap? = null
    private var scratchCanvas: Canvas? = null
    private var alphaBytes = ByteArray(0)
    private var alphaBuffer: java.nio.ByteBuffer? = null

    val bitmap: Bitmap get() = checkNotNull(scratch) { "ScratchBitmap is not initialized" }
    val canvas: Canvas get() = checkNotNull(scratchCanvas) { "ScratchBitmap is not initialized" }

    fun ensure(width: Int, height: Int) {
        val existing = scratch
        if (existing != null && existing.width >= width && existing.height >= height) return
        existing?.recycle()
        val nextWidth = maxOf(width, existing?.width ?: 0).coerceAtLeast(1)
        val nextHeight = maxOf(height, existing?.height ?: 0).coerceAtLeast(1)
        val next = Bitmap.createBitmap(nextWidth, nextHeight, config)
        scratch = next
        scratchCanvas = Canvas(next)
    }

    /**
     * Copies an ALPHA_8 bitmap directly into coverage pixels. The GPU mask
     * atlas only samples the alpha channel, so an alpha-only scratch buffer
     * avoids ARGB expansion and getPixels() conversions for non-emoji text.
     */
    fun readAlpha(target: IntArray, width: Int, height: Int) {
        val bitmap = bitmap
        // copyPixelsToBuffer always copies the whole scratch bitmap, which may
        // be larger than this text. Extract the requested sub-rectangle by row.
        val totalBytes = bitmap.rowBytes * bitmap.height
        if (alphaBytes.size < totalBytes) {
            alphaBytes = ByteArray(totalBytes)
            alphaBuffer = null
        }
        val buffer = alphaBuffer ?: java.nio.ByteBuffer.wrap(alphaBytes).also { alphaBuffer = it }
        buffer.clear()
        bitmap.copyPixelsToBuffer(buffer)
        buffer.position(0)
        val rowBytes = bitmap.rowBytes
        for (y in 0 until height) {
            val sourceRow = y * rowBytes
            val targetRow = y * width
            for (x in 0 until width) {
                target[targetRow + x] = 0x00FFFFFF or ((alphaBytes[sourceRow + x].toInt() and 0xFF) shl 24)
            }
        }
    }

    fun clear(width: Int, height: Int) {
        val bitmap = scratch ?: return
        val canvas = scratchCanvas ?: return
        val right = width.coerceAtMost(bitmap.width)
        val bottom = height.coerceAtMost(bitmap.height)
        if (right == bitmap.width && bottom == bitmap.height) {
            bitmap.eraseColor(0)
        } else {
            val checkpoint = canvas.save()
            canvas.clipRect(0, 0, right, bottom)
            canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            canvas.restoreToCount(checkpoint)
        }
    }

    override fun close() {
        scratch?.recycle()
        scratch = null
        scratchCanvas = null
        alphaBuffer = null
        alphaBytes = ByteArray(0)
    }
}

private fun containsEmoji(text: String): Boolean {
    var index = 0
    while (index < text.length) {
        val cp = text.codePointAt(index)
        if (cp == 0xFE0F || cp in 0x1F000..0x1FAFF || cp in 0x1F1E6..0x1F1FF ||
            cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF
        ) {
            return true
        }
        index += Character.charCount(cp)
    }
    return false
}
