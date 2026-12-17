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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.thorvg.ThorVG
import cn.enaium.thorvg.TvgCanvas
import cn.enaium.thorvg.TvgColor
import cn.enaium.thorvg.TvgColorStop
import cn.enaium.thorvg.TvgException
import cn.enaium.thorvg.TvgGradient
import cn.enaium.thorvg.TvgPixelBuffer
import cn.enaium.thorvg.TvgResult
import cn.enaium.thorvg.TvgText
import cn.enaium.thorvg.TvgTextWrap
import cn.enaium.thorvg.require
import kotlin.math.max

/** Measurements of a ThorVG-shaped text paint, in device pixels. */
data class ThorVgTextMetrics(
    val width: Float,
    val height: Float,
    val advance: Float,
    val ascent: Float,
    val descent: Float,
    val lineCount: Int,
    val bounds: Rect,
)

/**
 * Text style for the native ThorVG text wrapper.
 *
 * Sizes and spacing are in device pixels; the wrapper converts them to
 * ThorVG's 96 dpi point units.
 */
data class ThorVgTextStyle(
    val fontFamily: String,
    val fontSizePx: Float = 16f,
    val color: Color = Color.White,
    val letterSpacingPx: Float = 0f,
    val lineSpacingPx: Float = 0f,
    val italicShear: Float = 0f,
    val bold: Boolean = false,
    val outlineWidthPx: Float = 0f,
    val outlineColor: Color = Color.White,
    /** Linear gradient stops as (offset, color), applied instead of [color] when non-empty. */
    val gradient: List<Pair<Float, Color>>? = null,
    val alignX: Float = 0f,
    val alignY: Float = 0f,
    val wrapMode: TvgTextWrap = TvgTextWrap.NONE,
    val maxWidthPx: Float = 0f,
    val maxHeightPx: Float = 0f,
)

/**
 * Thin wrapper over ThorVG's native text paint supporting spacing, italic
 * shear, outlines, gradients, wrapping and alignment.
 */
object ThorVgText {

    private const val PX_TO_PT = 72f / 96f

    /** Registers a font face for use with [measure]/[render]. Requires an initialized [ThorVG] engine. */
    fun loadFontData(name: String, data: ByteArray, mimeType: String = "ttf"): TvgResult =
        ThorVG.loadFontData(name, data, mimeType)

    /** Registers a font file path; [path] is also the registered name. */
    fun loadFont(path: String): TvgResult = ThorVG.loadFont(path)

    /** Unregisters a path-registered font. */
    fun unloadFont(path: String): TvgResult = ThorVG.unloadFont(path)

    /** Measures [text] with [style]. The caller must initialize [ThorVG] first (or use [ThorVG.use]). */
    fun measure(text: String, style: ThorVgTextStyle): ThorVgTextMetrics {
        require(style.fontSizePx > 0f) { "fontSizePx must be positive" }
        return TvgText().use { paint ->
            configure(paint, style)
            paint.text = text
            val metrics = paint.metrics
            val bounds = inkBounds(paint)
            val advance = measureAdvance(paint, text)
            val lineHeight = (metrics.ascent + metrics.descent + metrics.lineGap).coerceAtLeast(metrics.advance)
            val inkWidth = bounds?.let { max(0f, it.x + it.width) } ?: 0f
            val width = max(advance, inkWidth)
            val height = max(lineHeight * max(1, paint.lineCount), bounds?.let { it.y + it.height } ?: 0f)
            ThorVgTextMetrics(
                width = width,
                height = height,
                advance = advance,
                ascent = metrics.ascent,
                descent = metrics.descent,
                lineCount = paint.lineCount,
                bounds = bounds?.let { Rect(it.x, it.y, it.x + it.width, it.y + it.height) } ?: Rect(0f, 0f, width, height),
            )
        }
    }

    /** Renders [text] into an ARGB bitmap of [width] x [height] pixels. */
    fun render(
        text: String,
        style: ThorVgTextStyle,
        width: Int,
        height: Int,
        threads: Int = 0,
    ): ImageBitmap {
        require(width > 0 && height > 0) { "size must be positive" }
        require(style.fontSizePx > 0f) { "fontSizePx must be positive" }
        return ThorVG.use(threads) {
            TvgPixelBuffer(width, height).use { buffer ->
                TvgCanvas.sw().use { canvas ->
                    canvas.setTarget(buffer).require("canvas.setTarget")
                    TvgText().use { paint ->
                        configure(paint, style)
                        paint.text = text
                        val gradient = style.gradient
                        if (gradient != null && gradient.isNotEmpty()) {
                            val linear = TvgGradient.Linear(0f, 0f, width.toFloat(), 0f)
                            linear.colorStops = gradient.map { (offset, color) ->
                                TvgColorStop(offset.coerceIn(0f, 1f), color.toTvgColor())
                            }
                            paint.setGradient(linear).require("text.setGradient")
                        } else {
                            paint.setColor(style.color.toTvgColor()).require("text.setColor")
                        }
                        if (style.bold && style.outlineWidthPx <= 0f) {
                            paint.setOutline(max(0.4f, style.fontSizePx * 0.025f), style.color.toTvgColor())
                                .require("text.setOutline")
                        }
                        paint.translate(0f, 0f).require("text.translate")
                        canvas.add(paint).require("canvas.add")
                        canvas.update().require("canvas.update")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                    }
                    ImageBitmap(width, height, buffer.readPixels())
                }
            }
        }
    }

    private fun configure(paint: TvgText, style: ThorVgTextStyle) {
        paint.setFont(style.fontFamily).require("text.setFont")
        paint.setSize(style.fontSizePx * PX_TO_PT).require("text.setSize")
        if (style.letterSpacingPx != 0f || style.lineSpacingPx != 0f) {
            paint.setSpacing(style.letterSpacingPx * PX_TO_PT, style.lineSpacingPx * PX_TO_PT).require("text.setSpacing")
        }
        if (style.italicShear > 0f) {
            paint.setItalicShear(style.italicShear.coerceIn(0f, 0.5f)).require("text.setItalicShear")
        }
        if (style.alignX != 0f || style.alignY != 0f) {
            paint.setAlign(style.alignX, style.alignY).require("text.setAlign")
        } else {
            paint.setAlign(0f, 0f).require("text.setAlign")
        }
        if (style.maxWidthPx > 0f || style.maxHeightPx > 0f) {
            paint.setLayout(style.maxWidthPx, style.maxHeightPx).require("text.setLayout")
        }
        if (style.wrapMode != TvgTextWrap.NONE) {
            paint.setWrapMode(style.wrapMode).require("text.setWrapMode")
        }
        if (style.outlineWidthPx > 0f) {
            paint.setOutline(style.outlineWidthPx, style.outlineColor.toTvgColor()).require("text.setOutline")
        }
    }

    private fun measureAdvance(paint: TvgText, text: String): Float {
        if (text.isEmpty()) return 0f
        paint.setAlign(0f, 0f).require("text.setAlign")
        paint.text = text
        val left = inkBounds(paint)
        if (left != null) {
            paint.setAlign(1f, 0f).require("text.setAlign")
            paint.text = text
            val right = inkBounds(paint)
            if (right != null) {
                val advance = left.x - right.x
                paint.setAlign(0f, 0f)
                return advance.coerceAtLeast(0f)
            }
        }
        paint.setAlign(0f, 0f)
        var width = 0f
        var index = 0
        while (index < text.length) {
            val end = if (text[index].isHighSurrogate() && index + 1 < text.length &&
                text[index + 1].isLowSurrogate()
            ) index + 2 else index + 1
            try {
                width += paint.glyphMetrics(text.substring(index, end)).advance
            } catch (_: TvgException) {
                // Missing glyph metrics do not contribute an advance.
            }
            index = end
        }
        return width
    }

    private fun inkBounds(paint: TvgText): cn.enaium.thorvg.TvgRect? = try {
        paint.bounds.takeIf { it.width > 0f && it.height > 0f }
    } catch (_: TvgException) {
        null
    }
}

internal fun Color.toTvgColor(): TvgColor = TvgColor(red, green, blue, alpha)
