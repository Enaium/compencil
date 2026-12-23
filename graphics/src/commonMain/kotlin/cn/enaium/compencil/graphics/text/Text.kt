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
)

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
    val glyphs: TextGlyphRun? = null,
) {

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

    val isEmpty: Boolean get() = lines.isEmpty() || lines.all { it.text.isEmpty() }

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
            )
            layout.resolvedMask = null
            layout.maskLoader = mask
            layout.resolvedColorMask = null
            layout.colorMaskLoader = colorMask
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
}

/** Text color is applied when tinting the coverage mask, never in glyph shaping. */
internal fun TextStyle.layoutNormalized(): TextStyle =
    if (color == null) this else copy(color = null)

private data class GlyphKey(
    val character: Char,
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
 * It is intentionally small and deterministic so CPU screenshots are stable on
 * every platform; higher-fidelity backends can replace it.
 */
object BitmapTextEngine : TextEngine {

    private val glyphCache = LinkedHashMap<GlyphKey, GlyphMask>()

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
        val lines = wrapText(
            text = request.text,
            style = style,
            maxWidth = maxWidth,
            advance = advance,
        )
        val measuredMaxLine = lines.maxOfOrNull { lineWidth(it.display, advance, letterSpacingPx) } ?: 0
        val alignWidth = when {
            style.textAlign == TextAlign.Start -> measuredMaxLine
            maxWidth in 1 until Int.MAX_VALUE / 2 -> maxWidth
            else -> measuredMaxLine
        }
        val layoutWidth = max(1, alignWidth)
        val layoutHeight = max(1, max(lines.size, 1) * lineHeight)
        val mask = ImageBitmap.transparent(layoutWidth, layoutHeight)
        val textLines = ArrayList<TextLine>(lines.size)
        val bold = style.fontWeight.isBold
        val italic = style.fontStyle == FontStyle.Italic

        lines.forEachIndexed { lineIndex, source ->
            val line = source.display
            val width = lineWidth(line, advance, letterSpacingPx)
            val lineLeft = when (style.textAlign) {
                TextAlign.Start -> 0
                TextAlign.Center -> ((layoutWidth - width) * 0.5f).roundToInt()
                TextAlign.End -> layoutWidth - width
                TextAlign.Justify -> 0
            }.coerceAtLeast(0)
            val top = lineIndex * lineHeight
            val textTop = top + max(0, (lineHeight - fontPx) / 2)
            val baseline = textTop + (fontPx * 0.8f).roundToInt()
            textLines.add(TextLine(line, lineLeft, top, baseline, width, source.start, source.end))
            var penX = lineLeft
            for (character in line) {
                if (character != ' ') {
                    val glyph = glyph(
                        character = character,
                        pixelHeight = fontPx,
                        widthPixels = glyphWidth,
                        bold = bold,
                        italic = italic,
                    )
                    blitGlyph(mask, glyph, penX, textTop)
                }
                penX += advance.roundToInt()
            }
        }

        return TextLayout(
            width = layoutWidth,
            height = layoutHeight,
            lines = textLines,
            mask = mask,
            lineHeight = lineHeight,
            decoration = style.decoration,
            maxLineWidth = measuredMaxLine,
        )
    }

    private fun glyph(
        character: Char,
        pixelHeight: Int,
        widthPixels: Int,
        bold: Boolean,
        italic: Boolean,
    ): GlyphMask {
        val key = GlyphKey(character, pixelHeight, widthPixels, bold, italic)
        glyphCache[key]?.let { return it }
        val result = rasterizeGlyph(
            codePoint = if (character.code in 32..126) character.code else '?'.code,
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
        if (codePoint !in 0..127) return 0f
        val bits = FONT8X8_BASIC[codePoint * 8 + row]
        return if ((bits shr column) and 1 == 1) 1f else 0f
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
        return (line.length * advance - letterSpacing).coerceAtLeast(0f).roundToInt()
    }

    private data class SourceLine(val display: String, val start: Int, val end: Int)

    private fun wrapText(text: String, style: TextStyle, maxWidth: Int, advance: Float): List<SourceLine> {
        val limit = if (maxWidth > 0) maxWidth else 0
        val maxLines = style.maxLines.coerceAtLeast(1)
        val result = ArrayList<SourceLine>()
        fun scalarEnd(at: Int): Int = at + if (text[at].isHighSurrogate() && text.getOrNull(at + 1)?.isLowSurrogate() == true) 2 else 1
        var start = 0
        while (true) {
            var paragraphEnd = start
            while (paragraphEnd < text.length && text[paragraphEnd] != '\n' && text[paragraphEnd] != '\r') paragraphEnd++
            do {
                if (result.size == maxLines) {
                    if (style.overflow == TextOverflow.Ellipsis) {
                        val last = result.last()
                        var end = last.end
                        while (end > last.start && ((end - last.start + 3) * advance).roundToInt() > limit) {
                            end--
                            if (end > last.start && text[end].isLowSurrogate()) end--
                        }
                        result[result.lastIndex] = SourceLine(text.substring(last.start, end) + "...", last.start, end)
                    }
                    return result
                }
                var fit = start
                var lastSpace = -1
                while (fit < paragraphEnd) {
                    val next = scalarEnd(fit)
                    if (fit > start && ((next - start) * advance).roundToInt() > limit) break
                    if (text[fit] == ' ') lastSpace = fit
                    fit = next
                }
                val end = if (fit < paragraphEnd && lastSpace > start) lastSpace else fit
                result.add(SourceLine(text.substring(start, end), start, end))
                start = if (end < fit) end + 1 else fit
            } while (start < paragraphEnd)
            if (paragraphEnd == text.length) return result
            start = paragraphEnd + if (text[paragraphEnd] == '\r' && text.getOrNull(paragraphEnd + 1) == '\n') 2 else 1
        }
    }
}
