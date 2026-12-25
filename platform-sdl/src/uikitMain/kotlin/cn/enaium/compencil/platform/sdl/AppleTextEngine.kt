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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutMetadata
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.cValue
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFArrayGetCount
import platform.CoreFoundation.CFRange
import platform.CoreFoundation.CFArrayGetValueAtIndex
import platform.CoreFoundation.CFRelease
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGContextFlush
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGPathCreateWithRect
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.CoreGraphics.kCGBitmapByteOrder32Big
import platform.CoreText.CTFrameDraw
import platform.CoreText.CTFrameGetLines
import platform.CoreText.CTFramesetterCreateFrame
import platform.CoreText.CTFramesetterCreateWithAttributedString
import platform.CoreText.CTFramesetterSuggestFrameSizeWithConstraints
import platform.CoreText.CTLineGetStringRange
import platform.CoreText.CTLineGetTypographicBounds
import platform.CoreText.CTLineRef
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSAttributedString
import platform.Foundation.create
import platform.Foundation.NSNumber
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.NSTextAlignmentJustified
import platform.UIKit.NSTextAlignmentLeft
import platform.UIKit.NSTextAlignmentRight
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.NSKernAttributeName
import platform.UIKit.NSLineBreakByTruncatingTail
import platform.UIKit.NSLineBreakByWordWrapping
import platform.UIKit.NSWritingDirectionLeftToRight
import platform.UIKit.NSMutableParagraphStyle
import platform.UIKit.NSParagraphStyleAttributeName
import platform.UIKit.NSWritingDirectionRightToLeft
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIFontDescriptorTraitItalic
import platform.UIKit.UIFontWeightBlack
import platform.UIKit.UIFontWeightBold
import platform.UIKit.UIFontWeightHeavy
import platform.UIKit.UIFontWeightLight
import platform.UIKit.UIFontWeightMedium
import platform.UIKit.UIFontWeightRegular
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UIFontWeightThin
import platform.UIKit.UIFontWeightUltraLight
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Apple's native CoreText backend. UIFont resolves the system UI face and
 * script fallback, while CTFramesetter owns line breaking, bidi, truncation
 * and typographic metrics. The resulting frame is rasterized into the shared
 * alpha mask used by Compencil's renderers.
 */
private fun cfRange(location: Long = 0, length: Long = 0): CValue<CFRange> =
    cValue {
        this.location = location
        this.length = length
    }

class AppleTextEngine : TextEngine {

    override fun measureAdvance(request: TextMeasureRequest): Float {
        if (request.text.isEmpty()) return 0f
        val font = font(request)
        val attributes = mapOf<Any?, Any?>(
            NSFontAttributeName to font,
            NSKernAttributeName to NSNumber(with(request.density) { request.style.letterSpacing.toPx() }),
        )
        val text = NSAttributedString.create(request.text.substringBefore('\n').substringBefore('\r'), attributes)
        val retained = CFBridgingRetain(text)
        try {
            val line = platform.CoreText.CTLineCreateWithAttributedString(retained?.reinterpret())
            return try {
                CTLineGetTypographicBounds(line, null, null, null).toFloat()
            } finally {
                CFRelease(line)
            }
        } finally {
            CFRelease(retained)
        }
    }

    override fun layout(request: TextMeasureRequest): TextLayout = memScoped {
        val style = request.style
        val font = font(request)
        val fontPx = with(request.density) { style.fontSize.toPx() }.coerceAtLeast(1f)
        val naturalLineHeight = font.lineHeight
        val lineHeight = if (style.lineHeight.isSpecified) {
            with(request.density) { style.lineHeight.toPx() }.coerceAtLeast(1f).toDouble()
        } else {
            naturalLineHeight
        }
        val paragraph = NSMutableParagraphStyle().apply {
            setAlignment(
                when (style.textAlign) {
                    TextAlign.Start -> if (request.layoutDirection.isRtl) NSTextAlignmentRight else NSTextAlignmentLeft
                    TextAlign.End -> if (request.layoutDirection.isRtl) NSTextAlignmentLeft else NSTextAlignmentRight
                    TextAlign.Center -> NSTextAlignmentCenter
                    TextAlign.Justify -> NSTextAlignmentJustified
                },
            )
            setBaseWritingDirection(
                if (request.layoutDirection.isRtl) NSWritingDirectionRightToLeft else NSWritingDirectionLeftToRight,
            )
            setLineBreakMode(
                if (style.overflow == TextOverflow.Ellipsis &&
                    (style.maxLines != Int.MAX_VALUE || request.maxHeight in 1 until Int.MAX_VALUE)
                ) {
                    NSLineBreakByTruncatingTail
                } else {
                    NSLineBreakByWordWrapping
                },
            )
            setMinimumLineHeight(lineHeight.toDouble())
            setMaximumLineHeight(lineHeight.toDouble())
        }
        val attributes = mapOf<Any?, Any?>(
            NSFontAttributeName to font,
            NSForegroundColorAttributeName to UIColor.whiteColor,
            NSParagraphStyleAttributeName to paragraph,
            NSKernAttributeName to NSNumber(with(request.density) { style.letterSpacing.toPx() }),
        )
        val attributed = NSAttributedString.create(request.text, attributes)
        val retained = CFBridgingRetain(attributed)
        val framesetter = CTFramesetterCreateWithAttributedString(retained?.reinterpret())
        checkNotNull(framesetter) { "CoreText could not create a framesetter" }
        try {
            val constrainedWidth = request.maxWidth in 1 until 1_000_000
            val suggested = CTFramesetterSuggestFrameSizeWithConstraints(
                framesetter,
                cfRange(),
                null,
                CGSizeMake(
                    if (constrainedWidth) request.maxWidth.toDouble() else 1_000_000.0,
                    if (request.maxHeight in 1 until Int.MAX_VALUE) request.maxHeight.toDouble() else 1_000_000.0,
                ),
                null,
            ).useContents { width to height }
            val pathWidth = if (constrainedWidth) request.maxWidth.toDouble() else ceil(suggested.first) + 2.0
            val maxLinesHeight = if (style.maxLines == Int.MAX_VALUE) Double.MAX_VALUE
                else lineHeight.toDouble() * style.maxLines
            val pathHeight = min(
                if (request.maxHeight in 1 until Int.MAX_VALUE) {
                    min(request.maxHeight.toDouble(), suggested.second)
                } else {
                    suggested.second
                },
                maxLinesHeight,
            ).coerceAtLeast(lineHeight.toDouble())
            val path = CGPathCreateWithRect(CGRectMake(0.0, 0.0, pathWidth, pathHeight), null)
            checkNotNull(path) { "CoreText could not create a path" }
            try {
            val frame = CTFramesetterCreateFrame(framesetter, cfRange(), path, null)
            checkNotNull(frame) { "CoreText could not create a frame" }
            try {
                val lineArray = CTFrameGetLines(frame)
                val lineCount = lineArray?.let { CFArrayGetCount(it).toInt() } ?: 0
                val textLines = ArrayList<TextLine>(lineCount)
                var measuredMaxLine = 0
                for (index in 0 until lineCount) {
                    val line: CTLineRef? = CFArrayGetValueAtIndex(lineArray, index.toLong())?.reinterpret()
                    val range = CTLineGetStringRange(line).useContents { location to length }
                    val lineWidth = memScoped {
                        val ascent = alloc<DoubleVar>()
                        val descent = alloc<DoubleVar>()
                        val leading = alloc<DoubleVar>()
                        CTLineGetTypographicBounds(line, ascent.ptr, descent.ptr, leading.ptr).toFloat() to ascent.value
                    }
                    val width = ceil(lineWidth.first).toInt()
                    measuredMaxLine = max(measuredMaxLine, width)
                    val top = (index * lineHeight).roundToInt()
                    val baseline = top + font.ascender.roundToInt()
                    val start = range.first.toInt().coerceIn(0, request.text.length)
                    val end = (range.first + range.second).toInt().coerceIn(start, request.text.length)
                    var visibleEnd = end
                    while (visibleEnd > start &&
                        (request.text[visibleEnd - 1] == '\n' || request.text[visibleEnd - 1] == '\r')
                    ) visibleEnd--
                    textLines.add(
                        TextLine(
                            text = request.text.substring(start, visibleEnd),
                            left = when (style.textAlign) {
                                TextAlign.Start -> if (request.layoutDirection.isRtl) (pathWidth - width).roundToInt() else 0
                                TextAlign.End -> if (request.layoutDirection.isRtl) 0 else (pathWidth - width).roundToInt()
                                TextAlign.Center -> ((pathWidth - width) / 2).roundToInt()
                                TextAlign.Justify -> 0
                            },
                            top = top,
                            baseline = baseline,
                            width = width,
                            sourceStart = start,
                            sourceEnd = visibleEnd,
                        ),
                    )
                }
                val alignToConstraint = constrainedWidth && (
                    style.textAlign != TextAlign.Start || request.layoutDirection.isRtl
                )
                val layoutWidth = if (alignToConstraint) ceil(pathWidth).toInt() else max(1, measuredMaxLine)
                val layoutHeight = ceil(pathHeight).toInt().coerceAtLeast(1)
                val ellipsizedLines = HashSet<Int>()
                if (style.overflow == TextOverflow.Ellipsis && textLines.isNotEmpty()) {
                    val lastEnd = textLines.last().sourceEnd
                    val requestedEnd = request.text.length
                    val trimmedEnd = request.text.trimEnd('\r', '\n').length
                    val limited = style.maxLines != Int.MAX_VALUE && textLines.size >= style.maxLines
                    val shortHeight = request.maxHeight in 1 until Int.MAX_VALUE && ceil(pathHeight).toInt() >= request.maxHeight
                    if (lastEnd < trimmedEnd || (limited || shortHeight) && lastEnd < requestedEnd) {
                        ellipsizedLines.add(textLines.lastIndex)
                    }
                }
                val rasterized = rasterize(frame, layoutWidth, layoutHeight)
                TextLayout(
                    width = layoutWidth,
                    height = layoutHeight,
                    lines = textLines,
                    mask = ImageBitmap(layoutWidth, layoutHeight, rasterized.textPixels),
                    lineHeight = lineHeight.roundToInt().coerceAtLeast(1),
                    decoration = style.decoration,
                    maxLineWidth = measuredMaxLine,
                    colorMask = rasterized.colorPixels?.let { ImageBitmap(layoutWidth, layoutHeight, it) },
                    metadata = TextLayoutMetadata(
                        sourceText = request.text,
                        style = style,
                        maxWidth = request.maxWidth,
                        maxHeight = request.maxHeight,
                        isRtl = request.layoutDirection.isRtl,
                        ellipsizedLines = ellipsizedLines,
                        didOverflowWidth = request.maxWidth in 1 until Int.MAX_VALUE && measuredMaxLine > request.maxWidth,
                        didOverflowHeight = ellipsizedLines.isNotEmpty() ||
                            (request.maxHeight in 1 until Int.MAX_VALUE && ceil(pathHeight).toInt() > request.maxHeight),
                    ),
                )
            } finally {
                CFRelease(frame)
            }
            } finally {
                CFRelease(path)
            }
        } finally {
            CFRelease(framesetter)
            CFRelease(retained)
        }
    }
}

private fun font(request: TextMeasureRequest): UIFont {
    val style = request.style
    val fontPx = with(request.density) { style.fontSize.toPx() }.coerceAtLeast(1f).toDouble()
    val familyFont = when (val family = style.fontFamily) {
        null, FontFamily.Default, FontFamily.SansSerif -> null
        FontFamily.Serif -> UIFont.fontWithName("TimesNewRomanPSMT", fontPx)
        FontFamily.Monospace -> UIFont.fontWithName("Menlo-Regular", fontPx)
        FontFamily.Cursive -> UIFont.fontWithName("SnellRoundhand", fontPx)
        is FontFamily.Custom -> family.fonts
            .asSequence()
            .map { it.identity }
            .filter { it.isNotBlank() && !it.startsWith("font-resource:") }
            .mapNotNull { identity -> UIFont.fontWithName(identity, fontPx) }
            .firstOrNull()
    }
    val weight = when (style.fontWeight.value) {
        in 0..149 -> UIFontWeightUltraLight
        in 150..249 -> UIFontWeightThin
        in 250..349 -> UIFontWeightLight
        in 350..449 -> UIFontWeightRegular
        in 450..549 -> UIFontWeightMedium
        in 550..649 -> UIFontWeightSemibold
        in 650..749 -> UIFontWeightBold
        in 750..849 -> UIFontWeightHeavy
        else -> UIFontWeightBlack
    }
    val base = familyFont ?: UIFont.systemFontOfSize(fontPx, weight)
    if (style.fontStyle != FontStyle.Italic || !style.fontSynthesis.allowsStyle) return base
    val descriptor = base.fontDescriptor.fontDescriptorWithSymbolicTraits(UIFontDescriptorTraitItalic) ?: return base
    return UIFont.fontWithDescriptor(descriptor, fontPx)
}

private data class RasterizedText(val textPixels: IntArray, val colorPixels: IntArray?)

private fun rasterize(frame: platform.CoreText.CTFrameRef, width: Int, height: Int): RasterizedText {
    val bytes = ByteArray(width * height * 4)
    bytes.usePinned { pinned ->
        val colorSpace = CGColorSpaceCreateDeviceRGB()
        val bitmapInfo = kCGBitmapByteOrder32Big or CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value
        val context = CGBitmapContextCreate(
            pinned.addressOf(0),
            width.toULong(),
            height.toULong(),
            8u,
            (width * 4).toULong(),
            colorSpace,
            bitmapInfo,
        )
        CFRelease(colorSpace)
        if (context != null) {
            try {
                CGContextSetRGBFillColor(context, 1.0, 1.0, 1.0, 1.0)
                CTFrameDraw(frame, context)
                CGContextFlush(context)
            } finally {
                CFRelease(context)
            }
        }
    }
    val textPixels = IntArray(width * height)
    var colorPixels: IntArray? = null
    for (y in 0 until height) {
        for (x in 0 until width) {
            val offset = (y * width + x) * 4
            val alpha = bytes[offset + 3].toInt() and 0xFF
            if (alpha == 0) continue
            val red = bytes[offset].toInt() and 0xFF
            val green = bytes[offset + 1].toInt() and 0xFF
            val blue = bytes[offset + 2].toInt() and 0xFF
            val maximum = maxOf(red, green, blue)
            val minimum = minOf(red, green, blue)
            if (maximum - minimum > 6) {
                val colors = colorPixels ?: IntArray(width * height).also { colorPixels = it }
                colors[y * width + x] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
            } else {
                textPixels[y * width + x] = (alpha shl 24) or 0x00FFFFFF
            }
        }
    }
    return RasterizedText(textPixels, colorPixels)
}
