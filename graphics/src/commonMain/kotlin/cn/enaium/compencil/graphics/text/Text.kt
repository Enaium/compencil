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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.concurrent.Volatile
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

val Int.sp: Sp get() = Sp(toFloat())
val Float.sp: Sp get() = Sp(this)
val Double.sp: Sp get() = Sp(toFloat())

enum class FontWeight(val value: Int) {
    Thin(100),
    ExtraLight(200),
    Light(300),
    Normal(400),
    Medium(500),
    SemiBold(600),
    Bold(700),
    ExtraBold(800),
    Black(900),
    ;

    val isBold: Boolean get() = value >= 600
}

enum class FontStyle {
    Normal,
    Italic,
}

/** Controls whether text is laid out for static display or animated content. */
enum class TextMotion {
    Static,
    Animated,
}

/**
 * Platform text layout hints. Compencil's common implementation preserves the
 * same knobs as Compose so platform text engines can honor them without
 * branching on a concrete backend.
 */
data class PlatformTextStyle(
    val includeFontPadding: Boolean? = null,
    val emojiSupport: Boolean? = null,
)

enum class TextAlign {
    Start,
    End,
    Center,
    Justify,
}

enum class TextOverflow {
    Clip,
    Ellipsis,
}

enum class TextDecoration {
    None,
    Underline,
    LineThrough,
}

/**
 * Controls whether an engine may synthesize a missing bold or italic face.
 * Engines that resolve a real face with the requested weight/style still use it;
 * this only gates decorative synthesis (for example emboldening or slanting
 * outlines) when the requested face is unavailable.
 */
enum class FontSynthesis {
    All,
    Weight,
    Style,
    None,
    ;

    val allowsWeight: Boolean get() = this == All || this == Weight

    val allowsStyle: Boolean get() = this == All || this == Style
}

/** Controls how the requested line height is distributed across a paragraph. */
class LineHeightStyle(
    val alignment: Alignment = Alignment.Proportional,
    val trim: Trim = Trim.None,
    val mode: Mode = Mode.Fixed,
) {
    override fun equals(other: Any?): Boolean =
        other is LineHeightStyle && other.alignment == alignment && other.trim == trim && other.mode == mode

    override fun hashCode(): Int = (alignment.hashCode() * 31 + trim.hashCode()) * 31 + mode.hashCode()

    /** A mode that describes which lines participate in line-height calculation. */
    class Mode private constructor(private val value: Int) {
        override fun equals(other: Any?): Boolean = other is Mode && other.value == value
        override fun hashCode(): Int = value
        override fun toString(): String = when (value) {
            0 -> "Fixed"
            1 -> "Minimum"
            2 -> "PerLine"
            3 -> "Tight"
            else -> "Mode($value)"
        }

        companion object {
            val Fixed: Mode = Mode(0)
            val Minimum: Mode = Mode(1)
            val PerLine: Mode = Mode(2)
            val Tight: Mode = Mode(3)
        }
    }

    enum class Alignment { Top, Center, Bottom, Proportional }
    enum class Trim { None, Top, Bottom, Both }

    companion object {
        fun Default(): LineHeightStyle = LineHeightStyle()
    }
}

/** Variable-font axis settings that can be merged without rebuilding the whole list. */
object FontVariation {

    class Setting internal constructor(val axisName: String, val value: Float) {
        override fun equals(other: Any?): Boolean = other is Setting && other.axisName == axisName && other.value == value
        override fun hashCode(): Int = 31 * axisName.hashCode() + value.hashCode()
        override fun toString(): String = "FontVariation.Setting($axisName=$value)"
    }

    class Settings(vararg settings: Setting) {
        private val map = LinkedHashMap<String, Setting>()
        val settings: List<Setting>

        init {
            settings.forEach { setting ->
                require(!map.containsKey(setting.axisName)) { "Duplicate font variation axis ${setting.axisName}" }
                map[setting.axisName] = setting
            }
            this.settings = map.values.toList()
        }

        fun merge(other: Settings?): Settings {
            if (other == null) return this
            val merged = LinkedHashMap(map)
            other.settings.forEach { merged[it.axisName] = it }
            return Settings(*merged.values.toTypedArray())
        }

        fun merge(vararg overrides: Setting): Settings = merge(Settings(*overrides))

        override fun equals(other: Any?): Boolean = other is Settings && other.settings == settings
        override fun hashCode(): Int = settings.hashCode()
        override fun toString(): String = "FontVariation.Settings(${settings.joinToString()})"
    }

    fun weight(value: Int): Setting = Setting("wght", value.toFloat())
    fun width(value: Float): Setting = Setting("wdth", value)
    fun italic(value: Float): Setting = Setting("ital", value)
    fun slant(value: Float): Setting = Setting("slnt", value)
    fun opticalSize(value: Float): Setting = Setting("opsz", value)
}

/**
 * The visual and layout attributes of a text run.
 */
data class TextStyle(
    val fontSize: Sp = 14.sp,
    val fontWeight: FontWeight = FontWeight.Normal,
    val fontStyle: FontStyle = FontStyle.Normal,
    val letterSpacing: Sp = Sp.Zero,
    val lineHeight: Sp = Sp.Unspecified,
    val textAlign: TextAlign = TextAlign.Start,
    val overflow: TextOverflow = TextOverflow.Clip,
    val maxLines: Int = Int.MAX_VALUE,
    val decoration: TextDecoration = TextDecoration.None,
    val lineHeightStyle: LineHeightStyle = LineHeightStyle(),
    val fontVariationSettings: FontVariation.Settings? = null,
    val fontFamily: FontFamily? = null,
    val color: cn.enaium.compencil.geometry.Color? = null,
    val fontSynthesis: FontSynthesis = FontSynthesis.All,
    val fontFeatureSettings: String? = null,
    val platformStyle: PlatformTextStyle? = null,
    val textMotion: TextMotion? = null,
) {
    companion object {
        /** The default text style used when no explicit style is supplied. */
        val Default: TextStyle = TextStyle()
    }
}

/** One laid-out line inside a [TextLayout]. */
data class TextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val baseline: Int,
    val width: Int,
    /** Half-open UTF-16 source offsets. Synthetic ellipses and hard line breaks are excluded. */
    val sourceStart: Int = -1,
    val sourceEnd: Int = -1,
)

/**
 * Compact per-glyph masks for GPU text rendering. Parallel arrays avoid one
 * object allocation per glyph when labels are reshaped every frame.
 */
class TextGlyphRun(
    private val images: Array<ImageBitmap>,
    private val lefts: IntArray,
    private val tops: IntArray,
    val size: Int,
) {
    fun imageAt(index: Int): ImageBitmap = images[index]
    fun leftAt(index: Int): Int = lefts[index]
    fun topAt(index: Int): Int = tops[index]
}

/**
 * A rasterized text run. [mask] contains white pixels whose alpha encodes the
 * tinted glyph coverage; [colorMask] optionally carries RGBA color glyphs such
 * as emoji that must not be tinted by the text color. [glyphs] lets GPU
 * renderers draw cached per-glyph masks instead of uploading a new full-text
 * mask whenever a label changes.
 */
class TextLayout(
    val width: Int,
    val height: Int,
    val lines: List<TextLine>,
    mask: ImageBitmap,
    val lineHeight: Int,
    val decoration: TextDecoration,
    val maxLineWidth: Int,
    /** Optional RGBA glyphs, such as color emoji, drawn without text tint. */
    colorMask: ImageBitmap? = null,
    /** Optional per-glyph alpha masks for GPU rendering. */
    glyphs: TextGlyphRun? = null,
    /** Optional shaping and constraint metadata used by layout query methods. */
    val metadata: TextLayoutMetadata? = null,
) {

    private var resolvedGlyphs: TextGlyphRun? = glyphs

    private var glyphLoader: (() -> TextGlyphRun?)? = null

    /** Optional per-glyph alpha masks for GPU rendering. */
    val glyphs: TextGlyphRun?
        get() {
            resolvedGlyphs?.let { return it }
            val loader = glyphLoader ?: return null
            val loaded = loader()
            resolvedGlyphs = loaded
            glyphLoader = null
            return loaded
        }

    @Volatile
    private var resolvedMask: ImageBitmap? = mask.seal()

    @Volatile
    private var resolvedColorMask: ImageBitmap? = colorMask?.seal()

    private var maskLoader: (() -> ImageBitmap)? = null

    private var colorMaskLoader: (() -> ImageBitmap)? = null

    /** Whether a lazy mask still needs to be rasterized before drawing. */
    val needsMaskWarmup: Boolean
        get() = (resolvedMask == null && maskLoader != null) ||
            (resolvedColorMask == null && colorMaskLoader != null)

    /** Whether the alpha coverage mask is ready to draw without rasterizing. */
    val isMaskReady: Boolean
        get() = resolvedMask != null || maskLoader == null

    /** Alpha coverage mask. Platform engines may rasterize it lazily on first draw. */
    val mask: ImageBitmap
        get() {
            resolvedMask?.let { return it }
            val loader = maskLoader ?: return resolvedMask ?: error("Missing text mask")
            val loaded = loader().seal()
            resolvedMask = loaded
            maskLoader = null
            return loaded
        }

    /** Optional RGBA glyphs, such as color emoji, drawn without text tint. */
    val colorMask: ImageBitmap?
        get() {
            resolvedColorMask?.let { return it }
            val loader = colorMaskLoader ?: return null
            val loaded = loader().seal()
            resolvedColorMask = loaded
            colorMaskLoader = null
            return loaded
        }

    val size: IntSize get() = IntSize(width, height)

    val baseline: Int get() = lines.firstOrNull()?.baseline ?: lineHeight

    val isEmpty: Boolean = lines.isEmpty() || lines.all { it.text.isEmpty() }

    /** Compose-compatible query adapter for this layout. */
    val result: TextLayoutResult by lazy { TextLayoutResult(this) }

    fun asTextLayoutResult(): TextLayoutResult = result

    /** Number of laid-out lines. */
    val lineCount: Int get() = result.lineCount

    val hasVisualOverflow: Boolean get() = result.hasVisualOverflow

    val didOverflowWidth: Boolean get() = result.didOverflowWidth

    val didOverflowHeight: Boolean get() = result.didOverflowHeight

    fun getLineForOffset(offset: Int): Int = result.getLineForOffset(offset)

    fun getLineForVerticalPosition(vertical: Float): Int = result.getLineForVerticalPosition(vertical)

    fun getLineStart(lineIndex: Int): Int = result.getLineStart(lineIndex)

    fun getLineEnd(lineIndex: Int, visibleEnd: Boolean = false): Int = result.getLineEnd(lineIndex, visibleEnd)

    fun getLineVisibleEnd(lineIndex: Int): Int = result.getLineVisibleEnd(lineIndex)

    fun getLineLeft(lineIndex: Int): Float = result.getLineLeft(lineIndex)

    fun getLineRight(lineIndex: Int): Float = result.getLineRight(lineIndex)

    fun getLineTop(lineIndex: Int): Float = result.getLineTop(lineIndex)

    fun getLineBottom(lineIndex: Int): Float = result.getLineBottom(lineIndex)

    fun getLineBaseline(lineIndex: Int): Float = result.getLineBaseline(lineIndex)

    fun getLineHeight(lineIndex: Int): Float = result.getLineHeight(lineIndex)

    fun getLineSize(lineIndex: Int): cn.enaium.compencil.geometry.Size = result.getLineSize(lineIndex)

    fun getLineEllipsisOffset(lineIndex: Int): Int = result.getLineEllipsisOffset(lineIndex)

    fun getLineEllipsisCount(lineIndex: Int): Int = result.getLineEllipsisCount(lineIndex)

    fun isLineEllipsized(lineIndex: Int): Boolean = result.isLineEllipsized(lineIndex)

    fun isLineRtl(lineIndex: Int): Boolean = result.isLineRtl(lineIndex)

    fun getHorizontalPosition(offset: Int, usePrimaryDirection: Boolean = true): Float =
        result.getHorizontalPosition(offset, usePrimaryDirection)

    fun getOffsetForPosition(position: cn.enaium.compencil.geometry.Offset): Int = result.getOffsetForPosition(position)

    fun getBoundingBox(offset: Int): cn.enaium.compencil.geometry.Rect = result.getBoundingBox(offset)

    fun getCursorRect(offset: Int): cn.enaium.compencil.geometry.Rect = result.getCursorRect(offset)

    fun getWordBoundary(offset: Int): TextRange = result.getWordBoundary(offset)

    fun getPathForRange(start: Int, end: Int): cn.enaium.compencil.graphics.Path = result.getPathForRange(start, end)

    fun getSelectionPath(
        startOffset: Int,
        endOffset: Int,
        path: cn.enaium.compencil.graphics.Path = cn.enaium.compencil.graphics.Path(),
    ): cn.enaium.compencil.graphics.Path = result.getSelectionPath(startOffset, endOffset, path)

    companion object {
        private val PlaceholderMask = ImageBitmap(1, 1, IntArray(1))

        /**
         * Creates a layout whose coverage mask is rasterized on first access.
         * Renderers can warm masks off the UI thread before drawing.
         */
        fun lazy(
            width: Int,
            height: Int,
            lines: List<TextLine>,
            lineHeight: Int,
            decoration: TextDecoration,
            maxLineWidth: Int,
            mask: () -> ImageBitmap,
            colorMask: (() -> ImageBitmap)? = null,
            glyphs: TextGlyphRun? = null,
            metadata: TextLayoutMetadata? = null,
            glyphLoader: (() -> TextGlyphRun?)? = null,
        ): TextLayout {
            val layout = TextLayout(
                width = width,
                height = height,
                lines = lines,
                mask = PlaceholderMask,
                lineHeight = lineHeight,
                decoration = decoration,
                maxLineWidth = maxLineWidth,
                glyphs = glyphs,
                metadata = metadata,
            )
            layout.resolvedMask = null
            layout.maskLoader = mask
            layout.resolvedColorMask = null
            layout.colorMaskLoader = colorMask
            layout.resolvedGlyphs = glyphs
            layout.glyphLoader = glyphLoader
            return layout
        }
    }
}

/** Everything a [TextEngine] needs to lay out text. */
data class TextMeasureRequest(
    val text: String,
    val style: TextStyle,
    val maxWidth: Int,
    val maxHeight: Int,
    val density: Density,
    val layoutDirection: LayoutDirection,
)

/**
 * Converts text and style into measurable, drawable glyph masks.
 *
 * Compencil ships a deterministic bitmap engine for all targets. Platform or
 * vector backends (ThorVG, HarfBuzz/FreeType) implement the same interface and
 * can be injected through the UI's text measurer.
 *
 * Implementations should honor [TextStyle] line height, letter spacing,
 * decoration, max lines and ellipsis, break on grapheme boundaries, resolve
 * [TextStyle.fontFamily] with a safe fallback, and avoid splitting bidi runs.
 * Engines that can report exact glyph positions should supply a
 * [TextLayoutMetadata] so [TextLayout] query methods are pixel accurate;
 * engines without one still get grapheme-based fallback queries.
 */
interface TextEngine {

    fun layout(request: TextMeasureRequest): TextLayout

    /** Logical advance of a single line. Shaping engines may measure it without producing a mask. */
    fun measureAdvance(request: TextMeasureRequest): Float = layout(request).lines.firstOrNull()?.width?.toFloat() ?: 0f
}

/** A text engine bound to a density and layout direction. */
class TextMeasurer(
    val engine: TextEngine = BitmapTextEngine,
    val density: Density = Density.Default,
    val layoutDirection: LayoutDirection = LayoutDirection.Ltr,
) {

    fun measureAdvance(text: String, style: TextStyle = TextStyle()): Float =
        if (text.isEmpty()) 0f else engine.measureAdvance(
            TextMeasureRequest(
                text,
                style.layoutNormalized(),
                Int.MAX_VALUE,
                Int.MAX_VALUE,
                density,
                layoutDirection,
            ),
        )

    fun measure(
        text: String,
        style: TextStyle = TextStyle(),
        maxWidth: Int = Int.MAX_VALUE,
        maxHeight: Int = Int.MAX_VALUE,
    ): TextLayout = engine.layout(
        TextMeasureRequest(
            text = text,
            style = style.layoutNormalized(),
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            density = density,
            layoutDirection = layoutDirection,
        ),
    )

    /** Measures text and exposes the Compose-compatible layout query result. */
    fun measureResult(
        text: String,
        style: TextStyle = TextStyle(),
        maxWidth: Int = Int.MAX_VALUE,
        maxHeight: Int = Int.MAX_VALUE,
    ): TextLayoutResult = measure(text, style, maxWidth, maxHeight).result
}

/** Text color is applied when tinting the coverage mask, never in glyph shaping. */
internal fun TextStyle.layoutNormalized(): TextStyle =
    if (color == null) this else copy(color = null)

private data class GlyphKey(
    val codePoint: Int,
    val pixelHeight: Int,
    val widthPixels: Int,
    val bold: Boolean,
    val italic: Boolean,
)

private class GlyphMask(
    val width: Int,
    val height: Int,
    val alpha: IntArray,
)

/**
 * A monospace bitmap text engine backed by the public-domain font8x8 table.
 *
 * The engine is intentionally deterministic so CPU screenshots are identical
 * on every platform: layout ignores font families and system fallback, advances
 * one cell per Unicode code point, and never shapes or reorders bidi runs.
 * Supported ASCII glyphs come from `font8x8_basic`; common punctuation such as
 * the ellipsis is drawn from built-in patterns, and every other code point is
 * rendered as a hollow tofu box instead of a question mark.
 */
object BitmapTextEngine : TextEngine {

    private val glyphCache = LinkedHashMap<GlyphKey, GlyphMask>()

    /** Ellipsis pattern: three dots on the baseline row of the 8x8 cell. */
    private val ellipsisPattern = intArrayOf(
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x6C,
    )

    /** Bullet pattern used by password fields. */
    private val bulletPattern = intArrayOf(
        0x00, 0x00, 0x00, 0x18, 0x3C, 0x3C, 0x18, 0x00,
    )

    /** Hollow box used for code points without a built-in bitmap glyph. */
    private val replacementPattern = intArrayOf(
        0xFF, 0x81, 0x81, 0xA5, 0x81, 0x81, 0x81, 0xFF,
    )

    override fun measureAdvance(request: TextMeasureRequest): Float {
        if (request.text.isEmpty()) return 0f
        val fontPx = max(1, with(request.density) { request.style.fontSize.toPx().roundToInt() })
        val letterSpacingPx = with(request.density) { request.style.letterSpacing.toPx() }
        val glyphWidth = max(1, (fontPx * 0.7f).roundToInt())
        val advance = glyphWidth + letterSpacingPx
        val line = request.text.substringBefore('\n').substringBefore('\r')
        return lineWidth(line, advance, letterSpacingPx).toFloat()
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        val style = request.style
        val rtl = request.layoutDirection.isRtl
        val fontPx = max(1, with(request.density) { style.fontSize.toPx().roundToInt() })
        val letterSpacingPx = with(request.density) { style.letterSpacing.toPx() }
        val glyphWidth = max(1, (fontPx * 0.7f).roundToInt())
        val advance = glyphWidth + letterSpacingPx
        val lineHeight = if (style.lineHeight.isSpecified) {
            max(fontPx, with(request.density) { style.lineHeight.toPx().roundToInt() })
        } else {
            max(fontPx, (fontPx * 1.3f).roundToInt())
        }
        val maxWidth = request.maxWidth
        val maxHeight = request.maxHeight
        val heightLines = if (maxHeight in 1 until Int.MAX_VALUE) {
            (maxHeight / lineHeight).coerceAtLeast(1)
        } else {
            Int.MAX_VALUE
        }
        val lineLimit = minOf(style.maxLines.coerceAtLeast(1), heightLines)
        val wrap = wrapText(
            text = request.text,
            style = style,
            maxWidth = maxWidth,
            advance = advance,
            letterSpacing = letterSpacingPx,
            maxLines = lineLimit,
        )
        val lines = wrap.lines
        val measuredMaxLine = lines.maxOfOrNull { lineWidth(it.display, advance, letterSpacingPx) } ?: 0
        val alignmentBox = style.textAlign != TextAlign.Start
        val alignWidth = when {
            alignmentBox && maxWidth in 1 until Int.MAX_VALUE / 2 -> maxWidth
            else -> measuredMaxLine
        }
        val layoutWidth = max(1, alignWidth)
        val contentHeight = max(1, max(lines.size, 1) * lineHeight)
        val layoutHeight = if (maxHeight in 1 until Int.MAX_VALUE) {
            minOf(contentHeight, maxHeight).coerceAtLeast(1)
        } else {
            contentHeight
        }
        val mask = ImageBitmap.transparent(layoutWidth, layoutHeight)
        val textLines = ArrayList<TextLine>(lines.size)
        val clusters = ArrayList<List<TextCluster>>(lines.size)
        val bold = style.fontWeight.isBold && style.fontSynthesis.allowsWeight
        val italic = style.fontStyle == FontStyle.Italic && style.fontSynthesis.allowsStyle

        lines.forEachIndexed { lineIndex, source ->
            val line = source.display
            val width = lineWidth(line, advance, letterSpacingPx)
            val lineLeft = when (style.textAlign) {
                TextAlign.Start -> 0
                TextAlign.Center -> ((layoutWidth - width) * 0.5f).roundToInt()
                TextAlign.End -> if (rtl) 0 else layoutWidth - width
                TextAlign.Justify -> 0
            }.coerceAtLeast(0)
            val top = lineIndex * lineHeight
            val textTop = top + max(0, (lineHeight - fontPx) / 2)
            val baseline = textTop + (fontPx * 0.8f).roundToInt()
            textLines.add(TextLine(line, lineLeft, top, baseline, width, source.start, source.end))
            var penX = if (rtl) lineLeft + width else lineLeft
            var cursor = 0
            while (cursor < line.length) {
                val codePoint = TextSegmentation.codePointAt(line, cursor)
                if (codePoint != ' '.code) {
                    val glyph = glyph(
                        codePoint = codePoint,
                        pixelHeight = fontPx,
                        widthPixels = glyphWidth,
                        bold = bold,
                        italic = italic,
                    )
                    val drawX = if (rtl) penX - glyph.width else penX
                    blitGlyph(mask, glyph, drawX, textTop)
                }
                penX += if (rtl) -advance.roundToInt() else advance.roundToInt()
                cursor += TextSegmentation.codePointSize(codePoint)
            }
            val sourceSegment = if (source.start >= 0 && source.end >= source.start && source.end <= request.text.length) {
                request.text.substring(source.start, source.end)
            } else {
                line
            }
            clusters.add(
                bitmapClusters(
                    sourceSegment = sourceSegment,
                    sourceStart = source.start.coerceAtLeast(0),
                    lineLeft = lineLeft,
                    advance = advance,
                    letterSpacing = letterSpacingPx,
                    rtl = rtl,
                ),
            )
        }

        return TextLayout(
            width = layoutWidth,
            height = layoutHeight,
            lines = textLines,
            mask = mask,
            lineHeight = lineHeight,
            decoration = style.decoration,
            maxLineWidth = measuredMaxLine,
            metadata = TextLayoutMetadata(
                sourceText = request.text,
                style = style,
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                isRtl = rtl,
                ellipsizedLines = wrap.ellipsizedLines,
                lineClusters = clusters,
                didOverflowWidth = maxWidth in 1 until Int.MAX_VALUE && measuredMaxLine > maxWidth,
                didOverflowHeight = wrap.truncated || (maxHeight in 1 until Int.MAX_VALUE && contentHeight > maxHeight),
            ),
        )
    }

    private fun bitmapClusters(
        sourceSegment: String,
        sourceStart: Int,
        lineLeft: Int,
        advance: Float,
        letterSpacing: Float,
        rtl: Boolean,
    ): List<TextCluster> {
        if (sourceSegment.isEmpty()) return emptyList()
        val boundaries = TextSegmentation.graphemeBoundaries(sourceSegment)
        val clusterCount = boundaries.size - 1
        if (clusterCount <= 0) return emptyList()
        val boundaryXs = FloatArray(boundaries.size)
        for (index in 1 until boundaries.size) {
            val count = codePointCount(sourceSegment, 0, boundaries[index])
            boundaryXs[index] = (count * advance - letterSpacing).coerceAtLeast(0f).roundToInt().toFloat()
        }
        val totalWidth = boundaryXs.last()
        val result = ArrayList<TextCluster>(clusterCount)
        for (clusterIndex in 0 until clusterCount) {
            val startX = if (rtl) lineLeft + totalWidth - boundaryXs[clusterIndex] else lineLeft + boundaryXs[clusterIndex]
            val endX = if (rtl) lineLeft + totalWidth - boundaryXs[clusterIndex + 1] else lineLeft + boundaryXs[clusterIndex + 1]
            result.add(
                TextCluster(
                    start = sourceStart + boundaries[clusterIndex],
                    end = sourceStart + boundaries[clusterIndex + 1],
                    left = minOf(startX, endX),
                    right = maxOf(startX, endX),
                    rtl = rtl,
                ),
            )
        }
        return result
    }

    private fun glyph(
        codePoint: Int,
        pixelHeight: Int,
        widthPixels: Int,
        bold: Boolean,
        italic: Boolean,
    ): GlyphMask {
        val key = GlyphKey(codePoint, pixelHeight, widthPixels, bold, italic)
        glyphCache[key]?.let { return it }
        val result = rasterizeGlyph(
            codePoint = codePoint,
            pixelHeight = pixelHeight,
            widthPixels = widthPixels,
            bold = bold,
            italic = italic,
        )
        if (glyphCache.size > 4096) glyphCache.clear()
        glyphCache[key] = result
        return result
    }

    private fun rasterizeGlyph(
        codePoint: Int,
        pixelHeight: Int,
        widthPixels: Int,
        bold: Boolean,
        italic: Boolean,
    ): GlyphMask {
        val alpha = IntArray(widthPixels * pixelHeight)
        val scaleX = widthPixels / 8f
        val scaleY = pixelHeight / 8f
        for (y in 0 until pixelHeight) {
            val sourceY = (y + 0.5f) / scaleY
            for (x in 0 until widthPixels) {
                var sourceX = (x + 0.5f) / scaleX
                if (italic) sourceX += (7f - y / scaleY) * 0.25f
                var coverage = sampleGlyph(codePoint, sourceX, sourceY)
                if (bold) coverage = max(coverage, sampleGlyph(codePoint, sourceX - 0.45f, sourceY))
                if (coverage > 0f) {
                    alpha[y * widthPixels + x] = (coverage * 255f).roundToInt().coerceIn(0, 255)
                }
            }
        }
        return GlyphMask(widthPixels, pixelHeight, alpha)
    }

    private fun sampleGlyph(codePoint: Int, x: Float, y: Float): Float {
        val row0 = y.toInt()
        val column0 = x.toInt()
        val fractionX = x - column0
        val fractionY = y - row0
        val top = bit(codePoint, column0, row0) * (1f - fractionX) + bit(codePoint, column0 + 1, row0) * fractionX
        val bottom = bit(codePoint, column0, row0 + 1) * (1f - fractionX) +
            bit(codePoint, column0 + 1, row0 + 1) * fractionX
        return top * (1f - fractionY) + bottom * fractionY
    }

    private fun bit(codePoint: Int, column: Int, row: Int): Float {
        if (column !in 0..7 || row !in 0..7) return 0f
        val bits = glyphRow(codePoint, row)
        return if ((bits shr column) and 1 == 1) 1f else 0f
    }

    private fun glyphRow(codePoint: Int, row: Int): Int = when {
        codePoint in 32..126 -> FONT8X8_BASIC[codePoint * 8 + row]
        codePoint == 0x2026 -> ellipsisPattern[row]
        codePoint == 0x2022 -> bulletPattern[row]
        codePoint == '\n'.code || codePoint == '\r'.code || codePoint == '\t'.code -> 0
        else -> replacementPattern[row]
    }

    private fun blitGlyph(target: ImageBitmap, glyph: GlyphMask, left: Int, top: Int) {
        for (y in 0 until glyph.height) {
            val targetY = top + y
            if (targetY !in 0 until target.height) continue
            for (x in 0 until glyph.width) {
                val targetX = left + x
                if (targetX !in 0 until target.width) continue
                val a = glyph.alpha[y * glyph.width + x]
                if (a == 0) continue
                val index = targetY * target.width + targetX
                val previous = target.pixels[index]
                val previousAlpha = previous ushr 24
                val outputAlpha = max(previousAlpha, a)
                target.pixels[index] = (outputAlpha shl 24) or 0x00FFFFFF
            }
        }
    }

    private fun lineWidth(line: String, advance: Float, letterSpacing: Float): Int {
        if (line.isEmpty()) return 0
        val count = codePointCount(line)
        if (count == 0) return 0
        return (count * advance - letterSpacing).coerceAtLeast(0f).roundToInt()
    }

    private fun codePointCount(text: String, start: Int = 0, end: Int = text.length): Int {
        var count = 0
        var index = start
        while (index < end) {
            val codePoint = TextSegmentation.codePointAt(text, index)
            index += TextSegmentation.codePointSize(codePoint)
            count++
        }
        return count
    }

    private data class SourceLine(
        val display: String,
        val start: Int,
        val end: Int,
    )

    private data class WrapResult(
        val lines: List<SourceLine>,
        val ellipsizedLines: Set<Int>,
        val truncated: Boolean,
    )

    private fun wrapText(
        text: String,
        style: TextStyle,
        maxWidth: Int,
        advance: Float,
        letterSpacing: Float,
        maxLines: Int,
    ): WrapResult {
        val limit = if (maxWidth > 0) maxWidth else 0
        val result = ArrayList<SourceLine>()
        val ellipsizedLines = HashSet<Int>()
        var truncated = false
        fun widthOf(count: Int): Float =
            if (count <= 0) 0f else (count * advance - letterSpacing).coerceAtLeast(0f)

        var start = 0
        outer@ while (true) {
            var paragraphEnd = start
            while (paragraphEnd < text.length && text[paragraphEnd] != '\n' && text[paragraphEnd] != '\r') paragraphEnd++
            var localStartIndex = 0
            val boundaries = TextSegmentation.graphemeBoundaries(text, start, paragraphEnd)
            val codePoints = IntArray(boundaries.size)
            for (index in 1 until boundaries.size) {
                codePoints[index] = codePoints[index - 1] +
                    codePointCount(text, boundaries[index - 1], boundaries[index])
            }
            val clusterCount = boundaries.size - 1
            if (clusterCount == 0) {
                if (result.size >= maxLines) {
                    truncated = true
                    break@outer
                }
                result.add(SourceLine("", start, start))
            }
            while (localStartIndex < clusterCount) {
                if (result.size >= maxLines) {
                    truncated = true
                    break@outer
                }
                var fitIndex = localStartIndex
                while (fitIndex < clusterCount) {
                    val next = fitIndex + 1
                    val count = codePoints[next] - codePoints[localStartIndex]
                    val width = widthOf(count)
                    if (fitIndex > localStartIndex && width > limit + 0.001f) break
                    fitIndex = next
                    if (width > limit + 0.001f) break
                }
                if (fitIndex >= clusterCount) {
                    val lineStart = boundaries[localStartIndex]
                    val lineEnd = boundaries[clusterCount]
                    result.add(SourceLine(text.substring(lineStart, lineEnd), lineStart, lineEnd))
                    localStartIndex = clusterCount
                    break
                }
                fun isSpaceCluster(cluster: Int): Boolean {
                    if (cluster < localStartIndex || cluster >= clusterCount) return false
                    val from = boundaries[cluster]
                    val to = boundaries[cluster + 1]
                    return to - from == 1 && text[from] == ' '
                }
                var endIndex = fitIndex
                var nextStartIndex = fitIndex
                var lastSpaceCluster = -1
                for (cluster in localStartIndex until fitIndex) {
                    if (isSpaceCluster(cluster)) lastSpaceCluster = cluster
                }
                if (isSpaceCluster(fitIndex)) lastSpaceCluster = fitIndex
                if (lastSpaceCluster > localStartIndex) {
                    endIndex = lastSpaceCluster
                    nextStartIndex = lastSpaceCluster + 1
                }
                if (endIndex <= localStartIndex) {
                    endIndex = fitIndex
                    nextStartIndex = fitIndex
                }
                val lineStart = boundaries[localStartIndex]
                val lineEnd = boundaries[endIndex]
                result.add(SourceLine(text.substring(lineStart, lineEnd), lineStart, lineEnd))
                localStartIndex = nextStartIndex
            }
            if (paragraphEnd == text.length) break
            val separator = if (text[paragraphEnd] == '\r' && text.getOrNull(paragraphEnd + 1) == '\n') 2 else 1
            start = paragraphEnd + separator
            if (start >= text.length) {
                // Preserve a trailing empty paragraph line, matching newline-preserving layout engines.
                if (result.size >= maxLines) {
                    truncated = true
                    break@outer
                }
                result.add(SourceLine("", start, start))
                break
            }
            if (result.size >= maxLines) {
                truncated = true
                break@outer
            }
        }
        if (truncated && style.overflow == TextOverflow.Ellipsis && result.isNotEmpty()) {
            val lastIndex = result.lastIndex
            val last = result[lastIndex]
            val sourcePart = text.substring(last.start.coerceIn(0, text.length), last.end.coerceIn(last.start.coerceIn(0, text.length), text.length))
            val boundaries = TextSegmentation.graphemeBoundaries(sourcePart)
            var keepIndex = boundaries.size - 1
            val ellipsisCount = 1
            while (keepIndex > 0) {
                val count = codePointCount(sourcePart, 0, boundaries[keepIndex]) + ellipsisCount
                if (widthOf(count) <= limit + 0.001f) break
                keepIndex--
            }
            val keptEnd = boundaries[keepIndex]
            val suffixFits = widthOf(codePointCount(sourcePart, 0, keptEnd) + ellipsisCount) <= limit + 0.001f
            val display = sourcePart.substring(0, keptEnd) + if (suffixFits) "…" else ""
            result[lastIndex] = SourceLine(display, last.start, last.start + keptEnd)
            ellipsizedLines.add(lastIndex)
        }
        return WrapResult(result, ellipsizedLines, truncated)
    }
}
