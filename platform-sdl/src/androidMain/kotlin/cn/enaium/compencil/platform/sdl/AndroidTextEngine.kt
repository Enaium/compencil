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
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android's native text backend. Typeface performs system font matching and
 * CJK fallback, TextPaint applies the requested style, and StaticLayout owns
 * line breaking, bidi and ellipsis. The laid-out frame is rasterized into the
 * alpha text mask plus a separate RGBA color mask for color emoji.
 */
class AndroidTextEngine : TextEngine {

    override fun measureAdvance(request: TextMeasureRequest): Float {
        if (request.text.isEmpty()) return 0f
        val paint = paint(request)
        return paint.measureText(request.text.substringBefore('\n').substringBefore('\r'))
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        val style = request.style
        val density = request.density
        val text = request.text
        val paint = paint(request)
        val fontPx = paint.textSize
        val metrics = paint.fontMetrics
        val naturalLineHeight = max(1f, metrics.descent - metrics.ascent)
        val requestedLineHeight = if (style.lineHeight.isSpecified) {
            with(density) { style.lineHeight.toPx() }
        } else {
            naturalLineHeight
        }
        val lineHeight = max(1, requestedLineHeight.roundToInt())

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
        val lineSpacingExtra = requestedLineHeight - naturalLineHeight
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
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
            val baseline = layout.getLineBaseline(i)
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
        }

        val alignToConstraint = constrainedWidth && (
            style.textAlign != TextAlign.Start || request.layoutDirection.isRtl
        )
        val layoutWidth = if (alignToConstraint) {
            width
        } else {
            max(1, minOf(measuredMaxLine, width))
        }
        val layoutHeight = if (request.maxHeight in 1 until Int.MAX_VALUE) {
            minOf(layout.height, request.maxHeight).coerceAtLeast(1)
        } else {
            layout.height.coerceAtLeast(1)
        }

        val textBitmap = Bitmap.createBitmap(layoutWidth, layoutHeight, Bitmap.Config.ARGB_8888)
        val sentinelBitmap = Bitmap.createBitmap(layoutWidth, layoutHeight, Bitmap.Config.ARGB_8888)
        try {
            val textPixels = IntArray(layoutWidth * layoutHeight)
            val sentinelPixels = IntArray(layoutWidth * layoutHeight)
            paint.color = android.graphics.Color.WHITE
            layout.draw(Canvas(textBitmap))
            textBitmap.getPixels(textPixels, 0, layoutWidth, 0, 0, layoutWidth, layoutHeight)
            // A second pass with a sentinel fill separates text from color emoji:
            // color emoji ignore the fill color, while regular glyphs change.
            paint.color = SENTINEL_COLOR
            layout.draw(Canvas(sentinelBitmap))
            sentinelBitmap.getPixels(sentinelPixels, 0, layoutWidth, 0, 0, layoutWidth, layoutHeight)
            val pixels = IntArray(textPixels.size)
            var colorPixels: IntArray? = null
            for (index in pixels.indices) {
                val text = textPixels[index]
                val sentinel = sentinelPixels[index]
                val alpha = max(text ushr 24, sentinel ushr 24)
                if (alpha == 0) continue
                if (colorsDiffer(text, sentinel)) {
                    pixels[index] = (alpha shl 24) or 0x00FFFFFF
                } else {
                    val color = colorPixels ?: IntArray(textPixels.size).also { colorPixels = it }
                    color[index] = (alpha shl 24) or (text and 0x00FFFFFF)
                }
            }
            return TextLayout(
                width = layoutWidth,
                height = layoutHeight,
                lines = textLines,
                mask = ImageBitmap(layoutWidth, layoutHeight, pixels),
                lineHeight = if (style.lineHeight.isSpecified) lineHeight else {
                    if (lineCount > 0) max(1, layout.getLineBottom(0) - layout.getLineTop(0)) else lineHeight
                },
                decoration = style.decoration,
                maxLineWidth = measuredMaxLine,
                colorMask = colorPixels?.let { ImageBitmap(layoutWidth, layoutHeight, it) },
            )
        } finally {
            textBitmap.recycle()
            sentinelBitmap.recycle()
        }
    }
}

private const val SENTINEL_COLOR: Int = 0xFF00FF00.toInt()

private fun colorsDiffer(first: Int, second: Int): Boolean {
    val red = kotlin.math.abs(((first ushr 16) and 0xFF) - ((second ushr 16) and 0xFF))
    val green = kotlin.math.abs(((first ushr 8) and 0xFF) - ((second ushr 8) and 0xFF))
    val blue = kotlin.math.abs((first and 0xFF) - (second and 0xFF))
    return red + green + blue > 24
}

private fun paint(request: TextMeasureRequest): TextPaint {
    val style = request.style
    val density = request.density
    val fontPx = with(density) { style.fontSize.toPx() }.coerceAtLeast(1f)
    val italic = style.fontStyle == FontStyle.Italic
    val weight = style.fontWeight.value
    val typeface = if (Build.VERSION.SDK_INT >= 28) {
        Typeface.create(Typeface.DEFAULT, weight, italic)
    } else {
        Typeface.create(Typeface.DEFAULT, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
    }
    return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = fontPx
        this.typeface = typeface
        isSubpixelText = false
        textLocales = LocaleList.getDefault()
        letterSpacing = if (fontPx > 0f) with(density) { style.letterSpacing.toPx() } / fontPx else 0f
    }
}
